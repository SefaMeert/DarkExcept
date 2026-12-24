# Changelog

## 1.1.1

### Added
- Added filled, colored status icons for connection and ROM compatibility indicators.
- Improved home screen layout by aligning the About card to the bottom while preserving scrolling on smaller screens.

## 1.1.0

### Added
- Rootless access through Shizuku.
- Automatic privilege method selection and fallback between Root and Shizuku.
- Detailed privilege and system compatibility information.
- Option to display all installed applications, including those without launcher icons.

### Improved
- Redesigned main screen and privilege management interface.
- Improved ROM compatibility checks with safe read/write verification.
- Persistent compatibility results to avoid unnecessary system setting writes.
- Improved application filtering and organization.
- Improved permission handling and automatic reconnection.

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
