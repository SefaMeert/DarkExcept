# Latest release candidate

## 1.1.0 (versionCode 18) - 2026-12-22

Status: **Final device acceptance completed and publishing approved** (2026-12-22).
Released as `v1.1.0` with the verified APK.

### Artifact

- APK: `dist/DarkExcept-1.1.0.apk`
- Size: 18,329,495 bytes (17.48 MB)
- SHA-256: `ABCDF5F321DA950B9AD1916451FC4276ACDAFD6706F03D96E9199AD72972629B`
- Package: `com.sefameert.darkexcept`
- Version: `1.1.0` / versionCode 18
- Signature: verified with `apksigner` (APK Signature Scheme v2, RSA 2048,
  `CN=DarkExcept, O=DarkExcept`), same certificate as 1.0.0.
- Source: the working tree on top of Build 17's acceptance commit `3aa3198`.
- Previous APKs are unchanged; the final file did not exist before the build.

### Verification

- 121 unit tests passed in the debug variant and 121 in the release variant.
- `lintDebug`: 0 errors, 18 warnings. No new warnings.
- Manifest check: `com.sefameert.darkexcept`, versionCode 18, versionName 1.1.0.

### Documentation

- README replaced with the approved release text; the screenshots section and
  `docs/screenshots/` were removed.
- CHANGELOG now has the approved public `1.1.0` section followed by the published
  history. The `1.1.0-dev` entries were moved to `docs/CHANGELOG-DEV.md`, not deleted.
- Release notes: `docs/RELEASE_NOTES_1.1.0.md` with the real APK hash.
- AGENTS.md: every GitHub Release body must include the exact APK file name and its real
  SHA-256.

### Publishing

- Final device acceptance of `DarkExcept-1.1.0.apk` completed; publishing approved.
- Release sources committed and pushed, `v1.1.0` tag created, and the GitHub Release
  published with the verified APK.

### Known limitations

- Source-level Android 17+ support is covered by the SDK check and unit tests; no
  Android 17 device was available.
- ROM compatibility remains heuristic: it proves settings access, not that darkening
  works on every ROM.
