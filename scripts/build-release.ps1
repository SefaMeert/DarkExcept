#Requires -Version 5.1
<#
.SYNOPSIS
    Builds a signed DarkExcept release APK using a password stored in Windows Credential Manager.

.DESCRIPTION
    Reads the signing password with CredReadW (advapi32.dll), exposes it to Gradle only
    through environment variables for the Gradle build, and restores the previous environment
    afterwards. Verifies the APK signature before copying it to dist. The script does not
    write the password to a file, print it, or pass it as a command-line argument.

.PARAMETER KeystorePath
    Path to the PKCS12 keystore. Defaults to %USERPROFILE%\DarkExcept-release.p12.

.PARAMETER CredentialTarget
    Windows Credential Manager target name.

.PARAMETER CredentialUser
    Expected user name of the credential entry. Mismatches abort the build.

.PARAMETER KeyAlias
    Key alias inside the keystore.

.PARAMETER KeystoreType
    Keystore type. PKCS12 for .p12/.pfx files.

.PARAMETER ApkSignerPath
    Optional path to apksigner.bat from the Android SDK Build Tools.

.EXAMPLE
    .\scripts\build-release.ps1
#>
[CmdletBinding()]
param(
    [string]$KeystorePath = (Join-Path $env:USERPROFILE "DarkExcept-release.p12"),
    [string]$CredentialTarget = "DarkExcept.Release.Signing",
    [string]$CredentialUser = "darkexcept",
    [string]$KeyAlias = "darkexcept",
    [string]$KeystoreType = "PKCS12",
    [string]$ApkSignerPath
)

$ErrorActionPreference = "Stop"
$ProjectRoot = Split-Path -Parent $PSScriptRoot

if (-not (Test-Path -LiteralPath $KeystorePath -PathType Leaf)) {
    throw "Keystore not found: $KeystorePath"
}

$KeystorePath = (Resolve-Path -LiteralPath $KeystorePath).ProviderPath

function Find-ApkSigner {
    param([string]$ExplicitPath)

    if ($ExplicitPath) {
        if (-not (Test-Path -LiteralPath $ExplicitPath -PathType Leaf)) {
            throw "apksigner not found at the supplied path."
        }
        return (Resolve-Path -LiteralPath $ExplicitPath).ProviderPath
    }

    $sdkRoots = @($env:ANDROID_HOME, $env:ANDROID_SDK_ROOT)
    $localProperties = Join-Path $ProjectRoot "local.properties"
    if (Test-Path -LiteralPath $localProperties -PathType Leaf) {
        $sdkLine = Get-Content -LiteralPath $localProperties |
            Where-Object { $_ -match '^\s*sdk\.dir\s*=' } |
            Select-Object -First 1
        if ($sdkLine) {
            # Android Studio commonly writes Windows paths as C\:\\Users\\... .
            $sdkPath = ($sdkLine -split '=', 2)[1].Trim()
            $sdkPath = $sdkPath.Replace('\:', ':').Replace('\ ', ' ').Replace('\\', '\')
            $sdkRoots += $sdkPath
        }
    }
    if ($env:LOCALAPPDATA) {
        $sdkRoots += (Join-Path $env:LOCALAPPDATA "Android\Sdk")
    }

    foreach ($sdkRoot in ($sdkRoots | Where-Object { $_ } | Select-Object -Unique)) {
        $buildTools = Join-Path $sdkRoot "build-tools"
        if (-not (Test-Path -LiteralPath $buildTools -PathType Container)) {
            continue
        }

        $versions = Get-ChildItem -LiteralPath $buildTools -Directory |
            Where-Object { $_.Name -match '^\d+\.\d+\.\d+$' } |
            Sort-Object { [version]$_.Name } -Descending
        foreach ($version in $versions) {
            $candidate = Join-Path $version.FullName "apksigner.bat"
            if (Test-Path -LiteralPath $candidate -PathType Leaf) {
                return $candidate
            }
        }
    }

    $command = Get-Command apksigner.bat -CommandType Application -ErrorAction SilentlyContinue |
        Select-Object -First 1
    if ($command) {
        return $command.Source
    }
    throw "Android SDK apksigner not found. Install Build Tools or supply -ApkSignerPath."
}

$apkSigner = Find-ApkSigner -ExplicitPath $ApkSignerPath

if (-not ([System.Management.Automation.PSTypeName]'CredentialNative').Type) {
    Add-Type -TypeDefinition @"
using System;
using System.Runtime.InteropServices;

public static class CredentialNative
{
    [StructLayout(LayoutKind.Sequential, CharSet = CharSet.Unicode)]
    public struct CREDENTIAL
    {
        public uint Flags;
        public uint Type;
        [MarshalAs(UnmanagedType.LPWStr)] public string TargetName;
        [MarshalAs(UnmanagedType.LPWStr)] public string Comment;
        public System.Runtime.InteropServices.ComTypes.FILETIME LastWritten;
        public uint CredentialBlobSize;
        public IntPtr CredentialBlob;
        public uint Persist;
        public uint AttributeCount;
        public IntPtr Attributes;
        [MarshalAs(UnmanagedType.LPWStr)] public string TargetAlias;
        [MarshalAs(UnmanagedType.LPWStr)] public string UserName;
    }

    [DllImport("advapi32.dll", CharSet = CharSet.Unicode, SetLastError = true)]
    [return: MarshalAs(UnmanagedType.Bool)]
    public static extern bool CredReadW(string target, uint type, uint flags, out IntPtr credential);

    [DllImport("advapi32.dll", SetLastError = true)]
    public static extern void CredFree(IntPtr buffer);
}
"@
}

function Read-CredentialSecret {
    param(
        [Parameter(Mandatory = $true)][string]$Target,
        [string]$ExpectedUser
    )

    $credentialPtr = [IntPtr]::Zero
    $blob = $null
    try {
        # CRED_TYPE_GENERIC = 1
        if (-not [CredentialNative]::CredReadW($Target, 1, 0, [ref]$credentialPtr)) {
            $errorCode = [Runtime.InteropServices.Marshal]::GetLastWin32Error()
            throw "Could not read the Windows Credential Manager entry '$Target' (Win32 error $errorCode)."
        }

        $credential = [Runtime.InteropServices.Marshal]::PtrToStructure(
            $credentialPtr,
            [type][CredentialNative+CREDENTIAL]
        )

        if ($ExpectedUser -and $credential.UserName -ne $ExpectedUser) {
            throw "The credential entry '$Target' belongs to an unexpected user name."
        }
        if ($credential.CredentialBlobSize -eq 0) {
            throw "The credential entry '$Target' does not contain a secret."
        }

        $blob = New-Object byte[] $credential.CredentialBlobSize
        [Runtime.InteropServices.Marshal]::Copy(
            $credential.CredentialBlob,
            $blob,
            0,
            $blob.Length
        )

        # Windows stores generic credential secrets as UTF-16LE.
        return [Text.Encoding]::Unicode.GetString($blob).TrimEnd([char]0)
    }
    finally {
        if ($null -ne $blob) {
            [Array]::Clear($blob, 0, $blob.Length)
        }
        if ($credentialPtr -ne [IntPtr]::Zero) {
            [CredentialNative]::CredFree($credentialPtr)
        }
    }
}

$buildFile = Join-Path $ProjectRoot "app/build.gradle.kts"
$buildText = Get-Content -LiteralPath $buildFile -Raw
$versionName = [regex]::Match($buildText, 'versionName\s*=\s*"([^"]+)"').Groups[1].Value
$versionCode = [regex]::Match($buildText, 'versionCode\s*=\s*(\d+)').Groups[1].Value
if (-not $versionName -or -not $versionCode) {
    throw "Could not read versionName/versionCode from app/build.gradle.kts."
}
$outputApk = Join-Path $ProjectRoot "dist/DarkExcept-$versionName-$versionCode-release.apk"

$signingVariables = @(
    "DARKEXCEPT_KEYSTORE_FILE",
    "DARKEXCEPT_KEYSTORE_TYPE",
    "DARKEXCEPT_KEYSTORE_PASSWORD",
    "DARKEXCEPT_KEY_ALIAS",
    "DARKEXCEPT_KEY_PASSWORD"
)
$previousEnvironment = @{}
foreach ($name in $signingVariables) {
    $previousEnvironment[$name] = [Environment]::GetEnvironmentVariable($name, "Process")
}

$signingPassword = $null
Push-Location $ProjectRoot
try {
    Write-Host "Reading signing credential from Windows Credential Manager..."
    $signingPassword = Read-CredentialSecret -Target $CredentialTarget -ExpectedUser $CredentialUser
    if ([string]::IsNullOrWhiteSpace($signingPassword)) {
        throw "The signing credential contains no usable password."
    }

    $env:DARKEXCEPT_KEYSTORE_FILE = $KeystorePath
    $env:DARKEXCEPT_KEYSTORE_TYPE = $KeystoreType
    $env:DARKEXCEPT_KEYSTORE_PASSWORD = $signingPassword
    $env:DARKEXCEPT_KEY_ALIAS = $KeyAlias
    $env:DARKEXCEPT_KEY_PASSWORD = $signingPassword

    Write-Host "Running unit tests, lint, and the signed release build..."
    & (Join-Path $ProjectRoot "gradlew.bat") `
        :app:testDebugUnitTest `
        :app:lintDebug `
        :app:assembleRelease `
        --no-daemon `
        --no-configuration-cache `
        --console=plain

    if ($LASTEXITCODE -ne 0) {
        throw "Gradle failed with exit code $LASTEXITCODE."
    }
}
finally {
    foreach ($name in $signingVariables) {
        [Environment]::SetEnvironmentVariable($name, $previousEnvironment[$name], "Process")
    }
    $previousEnvironment.Clear()
    $signingPassword = $null
    Pop-Location
}

$releaseApk = Join-Path $ProjectRoot "app/build/outputs/apk/release/app-release.apk"
if (-not (Test-Path -LiteralPath $releaseApk -PathType Leaf)) {
    throw "Release APK was not produced."
}

if (Test-Path -LiteralPath $outputApk) {
    throw "Refusing to overwrite an existing APK: $outputApk"
}

Write-Host "Verifying the release APK signature..."
& $apkSigner verify --verbose --print-certs $releaseApk
if ($LASTEXITCODE -ne 0) {
    throw "APK signature verification failed with exit code $LASTEXITCODE."
}

New-Item -ItemType Directory -Force -Path (Split-Path -Parent $outputApk) | Out-Null
Copy-Item -LiteralPath $releaseApk -Destination $outputApk -Force

$hash = (Get-FileHash -LiteralPath $outputApk -Algorithm SHA256).Hash
Write-Host "Signed release APK: $outputApk"
Write-Host "SHA-256: $hash"
