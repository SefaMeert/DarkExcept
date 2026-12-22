# Latest development build

## 1.1.0-dev (versionCode 11) - 2026-12-22

Status: Signed release APK produced and verified locally. The privilege card and technical
details dialog follow the Build 11 design package and await on-device acceptance.

### Artifact

- APK: `dist/DarkExcept-1.1.0-dev-11-release.apk`
- SHA-256: `4815021C7651D782DA18718DB58EB9F97A03966856A805EE7269E263EC2DB5F4`
- Package: `com.sefameert.darkexcept`
- Version: `1.1.0-dev` / versionCode 11
- APK signature: verified with `apksigner` using APK Signature Scheme v2
  (RSA 2048, certificate `CN=DarkExcept, O=DarkExcept`).
- The signing certificate matches the published 1.0.0 APK, so this build can update an
  existing installation.
- Previous artifacts are unchanged: `dist/DarkExcept-1.0.0.apk`,
  `dist/DarkExcept-1.1.0-dev-9-release.apk`, and `dist/DarkExcept-1.1.0-dev-10-release.apk`.

### Verification

- Unit tests were executed (not cached): 58 passed in the debug variant and 58 in the
  release variant.
- `lintDebug`: 0 errors, 18 warnings. No new warnings were introduced.
- Signed `assembleRelease`: passed.
- No new unit tests were added because the change is UI-only (Compose layout) and the
  project has no Compose UI test dependency; the existing suite covers the privilege,
  compatibility, and settings logic.

### Interface changes

- Privilege card only. The other Home cards, the Apps screen, and the privilege
  infrastructure are unchanged.
- The Root/Shizuku selector keeps the Build 10 equal-width, borderless capsule design with
  the Monet `primary`/`onPrimary` pair; the selected label is SemiBold.
- The access status row now uses a consistent outline icon, a small secondary label
  ("Access status"), and a medium-weight value. Success, waiting (spinner only while a real
  operation runs), and failure are distinct.
- The ROM compatibility row is always visible with the same structure (compatible, not
  verified, not supported, or checking). "Not verified" stays neutral; only a real
  incompatibility uses the error color and shows an explanation.
- When needed, a short explanation and a capsule action button are shown, left-aligned
  with the rows. No root-manager-specific branding or text.
- The filled info icon was replaced by a full-width clickable row: document icon,
  "Technical details", and a chevron, separated by a thin divider.
- The technical details dialog stacks each label above its value, keeps a natural height,
  scrolls when content is long, and ends with a full-width capsule Close button. Shizuku
  UIDs are shown only for Shizuku; a raw root error appears under a separate "Technical
  error" heading in a neutral surface.

### Pending device checks

- Light and dark theme contrast of the selected segment, rows, and capsule buttons.
- All Root and Shizuku access states (granted, checking, failed, connected, not running,
  permission required/denied, connecting, error).
- ROM states: compatible, not verified, not supported, and checking.
- Technical details dialog with short and long content, large fonts, and both languages.
- Method persistence, no automatic fallback, and exclusion persistence after reboot.

### Known limitations

- ROM compatibility detection remains a heuristic based on SDK version, a ready backend,
  and observed settings keys.
- Actual per-app darkening cannot be queried; an enabled switch only means "not excluded".
- Shizuku may cache a granted permission, so an externally revoked permission may not be
  detected until the binder is refreshed.
- The design shows "download Shizuku" and "open Shizuku" actions for the missing/stopped
  states. The app has no such intent actions, and adding them would be new functionality,
  so the existing Retry action is used for both. The "not installed" state cannot be
  distinguished without querying the Shizuku package.
