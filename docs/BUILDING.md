# Building DarkExcept

## Prerequisites

- JDK 17 or later (development builds have been tested with JDK 21).
- Android SDK 36.
- The included Gradle wrapper (Gradle 8.11.1).

Set the SDK location through your local Android SDK environment or an untracked
`local.properties` file containing `sdk.dir`.

## Debug builds and checks

On Windows (PowerShell):

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:assembleDebug
```

On Linux or macOS:

```sh
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
The latest verified development artifact and its checksum are recorded in [LATEST.md](../LATEST.md).

### Isolated Shizuku test build

The debug variant is the isolated Shizuku test app. It uses application ID
`com.sefameert.darkexcept.test`, version name `1.0.0-test`, and the label
"DarkExcept Test", so it can be installed next to the stable release.

```powershell
.\gradlew.bat :app:assembleDebug
```

Install `app/build/outputs/apk/debug/app-debug.apk` on a device with Shizuku installed
and running. To verify shell UID 2000, start Shizuku through ADB rather than root. The test
screen never falls back to root when Shizuku is selected.
The wrapper validates the Gradle distribution using its pinned SHA-256 checksum.

## Release signing

Release signing is optional for local development. A release intended for distribution
must be signed using the owner's persistent key. The build reads signing settings from
environment variables first, then from the gitignored `keystore.properties` file.

| Setting | Property | Environment variable |
| --- | --- | --- |
| Keystore path | `storeFile` | `DARKEXCEPT_KEYSTORE_FILE` |
| Keystore password | `storePassword` | `DARKEXCEPT_KEYSTORE_PASSWORD` |
| Key alias | `keyAlias` | `DARKEXCEPT_KEY_ALIAS` |
| Key password | `keyPassword` | `DARKEXCEPT_KEY_PASSWORD` |
| Keystore type (optional) | `storeType` | `DARKEXCEPT_KEYSTORE_TYPE` |

The keystore type is inferred from the file extension when omitted: `PKCS12` for `.p12`
and `.pfx`, otherwise `JKS`.

Release signing is enabled only if all four required values are configured and the keystore
exists. Debug builds are not affected. Without signing configuration, the release
build is unsigned and must not be distributed as an official release.

### Signed release on Windows (Credential Manager)

Create a Generic Credential in Windows Credential Manager for your signing password.
The included script uses these configurable defaults:

- Credential target: `DarkExcept.Release.Signing`
- Credential user name: `darkexcept`
- Keystore: `%USERPROFILE%\DarkExcept-release.p12` (PKCS12, alias `darkexcept`)

Use `Get-Help .\scripts\build-release.ps1 -Full` for parameter overrides. The Android SDK
Build Tools must be installed. If `apksigner` cannot be located automatically, supply
its full path using `-ApkSignerPath`. The script expects the same password for the keystore and key.

Run:

```powershell
.\scripts\build-release.ps1
```

The script reads the credential with `CredReadW`, temporarily sets the `DARKEXCEPT_*`
process environment variables, and runs unit tests, lint, and `assembleRelease` with
`--no-daemon` and `--no-configuration-cache`. It restores the previous environment even
if Gradle fails. It then runs `apksigner verify --verbose --print-certs` and only copies
a successfully verified APK to `dist/DarkExcept-<versionName>-<versionCode>-release.apk`.
The script prints the APK SHA-256 and does not write the password to a file, print it,
or pass it as a command-line argument.

Never commit signing keys, passwords, `keystore.properties`, local SDK configuration,
APK files, or build outputs. The private key must remain under the owner's control.

## Versioning

For the 1.1.0 development line, keep `versionName = "1.1.0-dev"` and increment
`versionCode` for every build (`8` for the first one). APK names include both the version
name and version code, for example `DarkExcept-1.1.0-dev-8-release.apk`.

The application ID and signing key are unchanged from 1.0.0, so a newer build can update an
existing installation in place.
