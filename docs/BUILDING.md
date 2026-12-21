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

The owner's signing password is stored in Windows Credential Manager:

- Target: `DarkExcept.Release.Signing`
- User name: `darkexcept`
- Keystore: `%USERPROFILE%\DarkExcept-release.p12` (PKCS12, alias `darkexcept`)

Run:

```powershell
.\scripts\build-release.ps1
```

The script reads the password with `CredReadW` through P/Invoke, sets the
`DARKEXCEPT_*` variables only for the Gradle process, runs unit tests, lint, and
`assembleRelease` with `--no-daemon`, copies the APK to
`dist/DarkExcept-<versionName>-<versionCode>-release.apk`, prints its SHA-256, and removes
the variables in a `finally` block. The password is never written to a file, printed, or
passed as a command-line argument.

Never commit signing keys, passwords, `keystore.properties`, local SDK configuration,
APK files, or build outputs. The private key must remain under the owner's control.
