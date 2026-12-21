# Changelog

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
