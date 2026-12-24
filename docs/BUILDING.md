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
must be signed with a persistent key controlled by the release maintainer. The build
reads signing settings from environment variables first, then from the gitignored
`keystore.properties` file.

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

Never commit signing keys, passwords, `keystore.properties`, local SDK configuration,
APK files, or build outputs. The private key must remain under the owner's control.

## Versioning

`versionName` and `versionCode` are defined in [app/build.gradle.kts](../app/build.gradle.kts).
Increment `versionCode` for each new release and set `versionName` to the corresponding
public version. Release APK file names include the version name and version code from that
file.

Keep the application ID and signing key consistent across releases so an update can install
in place over an existing version.
