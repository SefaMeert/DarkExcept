# Changelog

## 0.1.0-dev (versionCode 2) - 2026-12-22

Theme infrastructure, interface fixes, and project identity.

- Renamed the project to **DarkExcept** with application ID `com.sefameert.darkexcept`
  and repository `SefaMeert/DarkExcept`.
- Added the GPL-3.0 license.
- Prepared optional release signing using environment variables or a gitignored
  `keystore.properties` file; no keystore was created.
- Fixed missing text by providing Compose `Surface` and its semantic content colors.
  No hardcoded white text was introduced.
- Refined the interface with compact root/ROM status, a Monet master switch,
  a filled search field, system-app filter, and denser app rows.
- Simplified descriptions and made the standard dark theme warning contextual.
- Increased the version code to 2; existing functionality and all 27 unit tests were retained.

## 0.1.0-dev (versionCode 1) - 2026-12-21

First working development build.

- Single-screen Compose UI with root and ROM status, expanded dark theme switch,
  app list, search, and system-app filter.
- Root-shell settings access with read-back verification after each write.
- Per-app exclusion management that preserves other entries and never changes the enable list.
- Dynamic Monet colors, edge-to-edge layout, English and Turkish localization.
- Unit tests covering list parsing, package-name validation, compatibility, write verification,
  failed writes, and shell quoting.
