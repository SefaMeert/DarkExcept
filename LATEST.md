# Latest

## Build 3 - signed release (2026-12-22)

Status: Signed release APK produced and verified locally. On-device acceptance is pending.

### Artifact

- Version: `0.1.0-dev` / versionCode 3.
- APK: `dist/DarkExcept-0.1.0-dev-3-release.apk`.
- SHA-256: `447489818A93B8FF14AAD62CB4CEDDE8D1FC04B00E7C5CF1CF5396910B1169A7`.
- Signer certificate: `CN=DarkExcept, O=DarkExcept`.
- APK signature: verified with `apksigner` using APK Signature Scheme v2.
- Previous APKs are preserved: `dist/DarkExcept-0.1.0-dev-2-debug.apk`,
  `dist/DarkEx-0.1.0-dev-2-debug.apk`, `dist/DarkEx-0.1.0-dev-debug.apk`.

### Verification

- 32 unit tests passed.
- `:app:lintDebug` passed.
- `:app:assembleRelease` passed with `--no-daemon`.
- The signing password was read from Windows Credential Manager
  (`DarkExcept.Release.Signing`, user `darkexcept`) by `scripts/build-release.ps1`;
  no secret was written to disk or logs.
- No GitHub Release was created and no APK was uploaded.

### Included

- Stage 02B interface: compact header and root/ROM status, crescent icon, Monet master
  control, pinned search/filter row, grouped app surfaces, and package names for duplicate
  app labels.
- `AppListFilter` with unit tests.
- PKCS12 keystore support (`DARKEXCEPT_KEYSTORE_TYPE`, auto-detected for `.p12`/`.pfx`).
- Reusable Credential Manager based release build script.
- Version code increased to 3.

### On-device checks

- Root permission, compatibility detection, master switch, and per-app exclusions.
- Persistence of exclusions after reboot.
- Light/dark Monet, large fonts, landscape, keyboard/insets, filter combinations, empty
  results, duplicate labels, and launcher icon variants.
