# Changelog

## 1.1.0-dev (versionCode 17) - 2026-12-22

Compatibility hint persistence.

- The verified active backend is saved to the persistent hint, so a stale value no
  longer forces the full compatibility probe on every process start.
- Startup resolution is no longer treated as a real method change; a real switch still
  forces one probe.
- A stored result is applied and saved only for the current backend and generation.
- The record is written synchronously.
- Bumped versionCode to 17.

## 1.1.0-dev (versionCode 16) - 2026-12-22

Compatibility re-check fix and app list visibility.

- A central `CompatibilityGate` no longer treats a not-yet-connected method as a lost
  privilege. A valid record is reused on a normal launch without running the full probe
  or showing a Checking state.
- Probe results are applied and stored only for the current backend and generation.
- The app list shows launcher-visible apps by default, adds an "All installed apps"
  option, and lets the excluded filter show launcher-less excluded apps.
- Bumped versionCode to 16.

## 1.1.0-dev (versionCode 15) - 2026-12-22

Compatibility record and dialog polish.

- The manufacturer and ROM name rows were removed; no ROM detection remains.
- The technical dialog gained a thin, non-overlapping scroll indicator that follows
  the real scroll position and is hidden when everything fits.
- A successful compatibility result is stored with the backend, SDK level, and build
  fingerprint. The full write probe is skipped on a normal launch while the record is
  valid; it still runs on a first privilege, a method change, a real loss and regain, a
  changed build, or a missing record.
- A failed settings read invalidates the stored result, and the write probe never starts
  while reads fail.
- Bumped versionCode to 15.

## 1.1.0-dev (versionCode 14) - 2026-12-22

Real compatibility verification.

- `settings list` was removed; only the three force-invert keys are queried directly.
- The two used keys are written back unchanged and verified; the third is read only.
  Missing keys are never created, and the exclusion list is preserved byte for byte.
- New states: access error. "Not verified" no longer blocks normal operations, and a
  successful user write counts as evidence.
- The probe runs only on the first privilege, a method change, or a regained privilege,
  under the existing mutex, with stale results discarded.
- The privilege flag is now real instead of a hardcoded `true`; Root and Shizuku share
  the same probe.
- The technical dialog adds a System section (Android version, SDK, manufacturer, ROM
  name, accesses, compatibility) and keeps the Active method, Root, and Shizuku sections.
- Bumped versionCode to 14.

## 1.1.0-dev (versionCode 13) - 2026-12-22

Conditional privilege card and Root-priority selection.

- The card hides the other method as soon as one succeeds; when both succeed, only the
  active method is shown; when neither is usable, both rows and the general error with
  the two capsule buttons are shown. No early error while checking.
- Automatic selection now prefers Root on a cold start; the working method is kept, and
  a lost method switches to the other usable one.
- Root is not probed while Shizuku is usable, to avoid a Root permission prompt. The
  technical dialog shows the active method.
- Bumped versionCode to 13.

## 1.1.0-dev (versionCode 12) - 2026-12-22

Unified privilege management.

- Removed the Root/Shizuku selector; both methods and their real status are shown in one
  card.
- Added automatic backend selection: keep the working method, use the only available one,
  prefer Shizuku on a cold start when both work, and show a general error when neither is
  usable.
- One general error with equal-width "Root access" and "Shizuku access" capsule buttons;
  no per-method error block while a method works.
- ROM compatibility is always visible and keeps its neutral/error distinction.
- Technical details dialog grouped per method.
- Bumped versionCode to 12.

## 1.1.0-dev (versionCode 11) - 2026-12-22

Privilege card layout update from the Build 11 design package.

- Access status and ROM compatibility rows now share one structure: outline icon, small
  secondary label, and a medium-weight value.
- ROM compatibility is always visible. "Not verified" stays neutral; only a real
  incompatibility is an error.
- The info icon was replaced by a clickable "Technical details" row with a chevron.
- The technical details dialog stacks labels above values, scrolls for long content, and
  has a full-width capsule Close button. Raw errors appear under a separate heading.
- Capsule action buttons stay left-aligned with the rows and appear only when needed.
- Bumped versionCode to 11.

## 1.1.0-dev (versionCode 10) - 2026-12-22

Privilege card refinement.

- Compact, equal-width, borderless capsule Root/Shizuku selector. The selected option
  uses the Monet primary role and a SemiBold label.
- Status row with a filled icon, a short status text, and a trailing info button.
- Technical information moved from an expandable section into a modal, so the card no
  longer changes height. The modal lists the method, connection status, Shizuku UIDs, ROM
  compatibility, and technical details.
- ROM "not verified" moved out of the main card; the unsupported-ROM warning remains.
- Solution actions are borderless capsule buttons, shown only when needed.
- Bumped versionCode to 10. Other cards and screens are unchanged.

## 1.1.0-dev (versionCode 9) - 2026-12-22

Interface and theme consistency update.

- Fixed the light-theme black background and invisible title text by using a day/night
  activity theme and a full-screen Compose surface with semantic Monet colors.
- Consolidated Home into four cards: Privilege method, Expanded dark theme, Apps, and About.
- Redesigned the privilege card with an equal-width Root/Shizuku selector, status icon,
  contextual actions, and collapsed technical details.
- Removed the separate Settings screen and top-right gear; added an About card and removed
  the personal website link.
- Kept the Apps screen cards, switches, search, and filters unchanged.
- Restricted the app to portrait orientation.
- Bumped versionCode to 9. The stable 1.0.0 APK is unchanged.

## 1.1.0-dev (versionCode 8) - 2026-12-22

Permanent privilege integration and interface refresh.

- Integrated the verified Shizuku UserService backend alongside root. Privilege method
  selection is manual and persisted; there is no automatic fallback between methods.
- Kept automatic Shizuku connection, permission handling, foreground refresh, service-loss
  recovery, timeout, and bounded retries. Permission is requested only by user action.
- Root probing now distinguishes "could not be obtained" from a rooted state and offers
  guidance for root managers such as KernelSU Next, plus retry.
- Split the interface into Home, Apps, and Settings screens. The app list, cards, icons,
  switches, search, and filters were preserved.
- Added shared error handling: persistent issues in the privilege card, transient errors in
  snackbars, and detailed errors in an expandable, copyable dialog.
- Unreadable system state is shown as unknown instead of an off switch or zero.
- Removed the prototype test application ID, test screen, and prototype-only configuration.
- Bumped to versionName 1.1.0-dev and versionCode 8. The stable 1.0.0 APK is unchanged.

## 1.0.0 (versionCode 5) - 2026-12-22

First stable release. No functional or interface changes from Build 4.

- Promoted the application to stable version 1.0.0.
- Signed release APK produced with the existing release signing setup.
- Requirements: Android 16, root access, and a ROM that supports expanded dark theme.
  Compatibility may vary by ROM.

## 0.1.0-dev (versionCode 4) - 2026-12-22

- Refined the overview with a shared root/ROM status card and more space between sections.
- Kept the expanded dark theme card neutral in all states.
- Reduced the launcher crescent size and improved long package name wrapping.
- Hardened the release tooling; the signed APK is verified before it is copied to `dist/`.

## 0.1.0-dev (versionCode 3) - 2026-12-22

- Redesigned the main screen with a compact header, crescent icon, dynamic Monet colors, and grouped app rows.
- Added pinned search, filters for excluded and system apps, and package names for duplicate app labels.
- Added PKCS12 signing support and a reusable Windows release build script.
- Expanded unit test coverage to 32 tests.

## 0.1.0-dev (versionCode 2) - 2026-12-22

- Fixed text visibility in light and dark themes using semantic Material colors.
- Refined the root and ROM status, master switch, search, and app rows.
- Made the standard dark theme warning contextual.
- Adopted the DarkExcept name and GPL-3.0 license.

## 0.1.0-dev (versionCode 1) - 2026-12-21

- Added root-based management of Android's expanded dark theme and per-app exclusions.
- Added app search, system-app filtering, and read-back verification for settings writes.
- Preserved unrelated exclusion entries and the explicit enable list.
- Added dynamic Monet colors, edge-to-edge layout, English and Turkish localization, and unit tests.
