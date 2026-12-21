# Latest development build

## 0.1.0-dev (versionCode 3) - 2026-12-22

Status: Signed release APK verified locally. On-device acceptance is pending.

- Artifact: `DarkExcept-0.1.0-dev-3-release.apk`
- SHA-256: `447489818A93B8FF14AAD62CB4CEDDE8D1FC04B00E7C5CF1CF5396910B1169A7`
- APK signature: verified using APK Signature Scheme v2.
- Unit tests: 32 passed.
- Lint and release compilation: passed.

### Changes after Build 3

- Documentation and release build tooling were refined.
- Gradle distribution checksum verification was added and the wrapper JAR checksum was checked against the official Gradle checksum.
- The release script now requires APK signature verification before copying the artifact.
- The overview now uses a separate root/ROM status card, more spacing, and a state-independent master control surface.
- The launcher and README crescent marks are 20% smaller; the in-app header mark is unchanged. Duplicate package labels prefer line breaks at segment boundaries.
- The APK above predates these changes; the updated source and tooling still require a new local build and verification.

### Pending

- Verify root permission, ROM compatibility, the master switch, and per-app exclusions.
- Check exclusion persistence after reboot.
- Review light/dark themes, large font sizes, landscape, keyboard insets, filters, duplicate labels, and launcher icons.

See [CHANGELOG.md](CHANGELOG.md) and [TODO.md](TODO.md).
