# Latest development build

## 1.1.0-dev (versionCode 9) - 2026-12-22

Status: Signed release APK produced and verified locally. Interface and on-device
acceptance are pending.

### Artifact

- APK: `dist/DarkExcept-1.1.0-dev-9-release.apk`
- SHA-256: `0E05296BF77B780308AACD1526566434BD0666C8505275F3E4111DF82BD818E1`
- Package: `com.sefameert.darkexcept`
- Version: `1.1.0-dev` / versionCode 9
- APK signature: verified with `apksigner` using APK Signature Scheme v2
  (RSA 2048, certificate `CN=DarkExcept, O=DarkExcept`).
- The signing certificate matches the published 1.0.0 APK, so this build can update an
  existing installation.
- Stable APK unchanged: `dist/DarkExcept-1.0.0.apk`
  (`14DDA3B71DD4409A868634008C1CF3F3A6331C21D09943E364C3865C3FC34EA5`).

### Verification

- Unit tests: 58 passed in the debug variant and 58 in the release variant.
- `lintDebug` and the signed `assembleRelease`: passed.

### Interface changes

- Fixed the light-theme window background and invisible title/content colors. The app now
  uses a day/night activity theme plus a full-screen Compose `Surface` with semantic Monet
  colors. No fixed or AMOLED theme colors were added.
- Home now has four cards with a shared layout: Privilege method, Expanded dark theme,
  Apps, and About.
- Privilege card redesigned: equal-width borderless Root/Shizuku selector, status icon and
  short text, contextual help and actions, and a collapsed technical section for
  Shizuku server UID, UserService UID, and ROM compatibility.
- Root failure uses a generic explanation with a retry action. ROM incompatibility is
  warned about even when technical details are collapsed. Compatibility no longer remains
  stuck on "Checking".
- Removed the separate Settings screen and the top-right gear. The About card contains
  developer, source, issues, and version rows; the personal website link was removed.
- The Apps screen keeps its card backgrounds, shapes, icons, switches, search, and filters.
- Portrait orientation only.
- Version code 9.

### Pending device checks

- Light and dark theme: backgrounds, titles, secondary text, cards, buttons, dialogs,
  snackbar, status bar, and navigation bar contrast.
- Large system font sizes and small screens: scrollable content without clipping.
- Privilege card for Root and Shizuku: granted, unavailable, not running, permission
  required/denied, connecting, connected, error, and technical details.
- Method persistence and no automatic fallback.
- Apps screen: exclusion add/remove, read-back verification, preservation of other entries
  (including uninstalled packages), and persistence after reboot.
- Update-over-install from the published 1.0.0 build.

### Known limitations

- ROM compatibility detection remains a heuristic based on SDK version, a ready backend,
  and observed settings keys.
- Actual per-app darkening cannot be queried; an enabled switch only means "not excluded".
- Shizuku may cache a granted permission, so an externally revoked permission may not be
  detected until the binder is refreshed.
