# Latest

## Stage 02B — Interface and crescent icon (2026-12-22)

Status: Approved Stage 02B source changes are committed. Local tests, lint, a new debug APK,
and on-device acceptance are pending.

- Compact DarkExcept header, crescent icon, and root/ROM status.
- Monet primaryContainer for the enabled master control; existing warnings, errors, and retry retained.
- Pinned search and filter row with all/excluded and system-app visibility options.
- App-name/package search and package names for duplicate app labels.
- Grouped Monet surfaces with 2dp spacing and full-row switch interaction.
- Adaptive and themed crescent launcher icon; README SVG.
- Five new AppListFilter unit tests. Root access, compatibility algorithm, settings writes,
  observers, application ID, dependencies, and signing remain unchanged.

### Last verified APK

- Version: 0.1.0-dev / versionCode 2.
- Local artifact: `dist/DarkExcept-0.1.0-dev-2-debug.apk`.
- SHA-256: `6C3BB646BF665F485B737B693959A977865F723B869B67DBBEF2DF9101933E18`.
- Previous verification: 27 unit tests passed; lint and debug build succeeded.
- Stage 02B has not yet been built or tested. The local verification step will increase the
  version code and record the new changelog entry after a successful APK build.

### Next verification

- Run `:app:testDebugUnitTest`, `:app:lintDebug`, and `:app:assembleDebug`; Build 3 on success.
- Check light/dark Monet, large fonts, landscape, keyboard/insets, pinned search and filter,
  filter combinations, empty results, duplicate app labels, grouped corners, and
  normal/round/themed launcher icons.
- Verify that the master switch and app exclusions still work.
- ROM compatibility detection remains a separate research task. No release signing or publication.

### Documentation

Public project documentation is maintained in English. README is user-facing;
build and signing instructions are in [docs/BUILDING.md](docs/BUILDING.md).
This documentation-only revision does not change APK or verification status.
