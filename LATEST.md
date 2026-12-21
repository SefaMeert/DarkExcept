# Latest release build

## 1.0.0 (versionCode 5) - 2026-12-22

Status: Device acceptance passed and the owner approved publication. GitHub Release
publication is in progress.

- Artifact: `dist/DarkExcept-1.0.0.apk`
  (the script output is also kept as `dist/DarkExcept-1.0.0-5-release.apk`)
- SHA-256: `14DDA3B71DD4409A868634008C1CF3F3A6331C21D09943E364C3865C3FC34EA5`
- Package: `com.sefameert.darkexcept`
- Version: `1.0.0` / versionCode 5
- APK signature: verified with `apksigner` using APK Signature Scheme v2
  (RSA 2048, certificate `CN=DarkExcept, O=DarkExcept`).
- Unit tests: 32 passed in both the debug and release variants.
- Lint and signed release compilation: passed.

### Changes

- First stable release. No functional or interface changes from Build 4.
- Requirements: Android 16, root access, and a ROM that supports expanded dark theme.
  Not all Android 16 ROMs are compatible.

### Pending

- GitHub Release publication (`v1.0.0`) and post-release verification.
- Release notes: [docs/RELEASE_NOTES_1.0.0.md](docs/RELEASE_NOTES_1.0.0.md).

See [CHANGELOG.md](CHANGELOG.md) and [TODO.md](TODO.md).
