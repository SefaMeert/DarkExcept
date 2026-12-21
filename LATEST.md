# Latest development build

## 0.1.0-dev (versionCode 4) - 2026-12-22

Status: Signed release APK verified locally. On-device acceptance is pending.

- Artifact: `dist/DarkExcept-0.1.0-dev-4-release.apk`
- SHA-256: `2006A68361259B6192E35D729253E12AAE78A5327CFAF39CAD37A58D851E04AE`
- APK signature: verified with `apksigner` using APK Signature Scheme v2
  (RSA 2048, certificate `CN=DarkExcept, O=DarkExcept`).
- Unit tests: 32 passed in both the debug and release variants.
- Lint and signed release compilation: passed.

### Changes in this build

- Shared root/ROM status card, more spacing between sections, and a neutral expanded dark
  theme card in all states.
- Smaller launcher crescent and better line wrapping for long package names.
- Refined release tooling: signature verification before copying, Gradle wrapper
  checksum verification, and safer signing environment handling.

### Pending

- Verify root permission, ROM compatibility, the master switch, and per-app exclusions.
- Check exclusion persistence after reboot.
- Review the status card, spacing, master surface, package name wrapping, and launcher
  crescent.
- Review light/dark themes, large font sizes, landscape, keyboard insets, filters,
  duplicate labels, localization, and system insets.

See [CHANGELOG.md](CHANGELOG.md) and [TODO.md](TODO.md).
