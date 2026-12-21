#Requires -Version 5.1
<#
.SYNOPSIS
    Builds a signed DarkExcept release APK using a password stored in Windows Credential Manager.

.DESCRIPTION
    Reads the signing password with CredReadW (advapi32.dll), exposes it to Gradle only
    through environment variables for the duration of the build, and always removes those
    variables afterwards. The password is never written to disk, printed, or passed as a
    command-line argument.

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

.EXAMPLE
    .\scripts\build-release.ps1
#>
[CmdletBinding()]
param(
    [string]$KeystorePath = (Join-Path $env:USERPROFILE "DarkExcept-release.p12"),
    [string]$CredentialTarget = "DarkExcept.Release.Signing",
    [string]$CredentialUser = "darkexcept",
    [string]$KeyAlias = "darkexcept",
    [string]$KeystoreType = "PKCS12"
)

$ErrorActionPreference = "Stop"
$ProjectRoot = Split-Path -Parent $PSScriptRoot

if (-not (Test-Path -LiteralPath $KeystorePath)) {
    throw "Keystore not found: $KeystorePath"
}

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

Write-Host "Reading signing credential from Windows Credential Manager..."
$signingPassword = Read-CredentialSecret -Target $CredentialTarget -ExpectedUser $CredentialUser

Push-Location $ProjectRoot
try {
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
        --console=plain

    if ($LASTEXITCODE -ne 0) {
        throw "Gradle failed with exit code $LASTEXITCODE."
    }

    $releaseApk = Join-Path $ProjectRoot "app/build/outputs/apk/release/app-release.apk"
    if (-not (Test-Path -LiteralPath $releaseApk)) {
        throw "Release APK was not produced at $releaseApk."
    }

    New-Item -ItemType Directory -Force -Path (Split-Path -Parent $outputApk) | Out-Null
    Copy-Item -LiteralPath $releaseApk -Destination $outputApk -Force

    $hash = (Get-FileHash -LiteralPath $outputApk -Algorithm SHA256).Hash
    Write-Host "Signed release APK: $outputApk"
    Write-Host "SHA-256: $hash"
}
finally {
    @(
        "DARKEXCEPT_KEYSTORE_FILE",
        "DARKEXCEPT_KEYSTORE_TYPE",
        "DARKEXCEPT_KEYSTORE_PASSWORD",
        "DARKEXCEPT_KEY_ALIAS",
        "DARKEXCEPT_KEY_PASSWORD"
    ) | ForEach-Object {
        Remove-Item "Env:$_" -ErrorAction SilentlyContinue
    }
    $signingPassword = $null
    Pop-Location
}
