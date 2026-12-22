# Latest development build

## 1.1.0-dev (versionCode 13) - 2026-12-22

Status: Signed release APK produced and verified locally. The conditional privilege card
and the Root-priority selection await on-device acceptance.

### Artifact

- APK: `dist/DarkExcept-1.1.0-dev-13-release.apk`
- SHA-256: `2EA7A4C6189068AC7E8A35FC9C5E6365392170AD01A8C994B5B94E829DA9B1B9`
- Package: `com.sefameert.darkexcept`
- Version: `1.1.0-dev` / versionCode 13
- APK signature: verified with `apksigner` using APK Signature Scheme v2
  (RSA 2048, certificate `CN=DarkExcept, O=DarkExcept`).
- An earlier draft of this build, made before the active-method row was added to the
  technical dialog, was archived instead of overwritten:
  `dist/archive/DarkExcept-1.1.0-dev-13-release-draft1.apk`
  (`AF272AAB81203E196CEFE82927990461AF22090AAF89207495C3CC34A34F4160`).
- Previous artifacts are unchanged: 1.0.0, Build 9, Build 10, Build 11 (source rebuild),
  and Build 12.

### Verification

- Unit tests were executed (not cached): 72 passed in the debug variant and 72 in the
  release variant (64 existing + 8 new visibility tests).
- `lintDebug`: 0 errors, 18 warnings. No new warnings were introduced.
- Signed `assembleRelease`: passed.

### Interface changes

- Privilege card only. The other cards, the Apps screen, and the icons, colors,
  typography, spacing, and button styles are unchanged.
- Conditional visibility (`PrivilegeVisibilityPolicy`):
  - Only Root succeeds: Root row only.
  - Only Shizuku succeeds: Shizuku row only.
  - Both succeed: only the active method's row.
  - Neither usable: both rows, the general error, and the two capsule access buttons.
  - No general error while a check or reconnection is still running.
  - Hidden rows leave no gap because they are not composed at all.
- The technical dialog still shows both methods, and now also the active method.

### Automatic method selection

`BackendSelectionPolicy` now prefers **Root** on a cold start when both methods are
usable. It keeps the active method while it stays usable, uses the only usable method,
switches to the other usable method when the active one is lost, and leaves no backend
active when neither is usable.

To avoid a Root permission prompt while Shizuku is usable, Root is not probed
automatically at startup in that case; it is probed when Shizuku becomes unavailable or
when the user taps "Root access". As a result, the cold-start Root priority applies when
the Root status is already known. A single probe is never retried while Shizuku works.

### Pending device checks

- All visibility combinations while the app is running, including a method becoming
  available again.
- Root priority on a cold start when both methods are known to work.
- Light/dark theme, TR/EN, large fonts, technical dialog with short and long content.
- Real settings read/write with the selected method.

### Known limitations

- ROM compatibility detection remains a heuristic.
- Actual per-app darkening cannot be queried.
- Shizuku may cache a granted permission.
- The "Shizuku is not installed" state cannot be distinguished from "service is not
  running" without a package query; the design's download/open actions do not exist in
  the app.
