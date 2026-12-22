# Latest development build

## 1.1.0-dev (versionCode 17) - 2026-12-22

Status: **Device acceptance completed** (2026-12-22), confirmed with ADB logcat and the
persistent XML records: normal process starts no longer re-run the compatibility probe.
Build 16 is not assumed to be accepted. Build 17 fixes the repeated compatibility probe
and keeps the Build 16 app list visibility work.

### Artifact

- APK: `dist/DarkExcept-1.1.0-dev-17-release.apk`
- SHA-256: `5800B31F40DFAFEFEBD23620B6AF53B2B459CE8721CB85363D30FE5587E699DA`
- Package: `com.sefameert.darkexcept`
- Version: `1.1.0-dev` / versionCode 17
- APK signature: verified with `apksigner` (APK Signature Scheme v2, RSA 2048,
  `CN=DarkExcept, O=DarkExcept`).
- Previous artifacts are unchanged (1.0.0 through Build 16).

### Verification

- 121 unit tests passed in the debug variant and 121 in the release variant.
- `lintDebug`: 0 errors, 18 warnings. No new warnings.
- Signed `assembleRelease`: passed.

### Compatibility hint fix

Device evidence showed `compatibility.xml` with `backend=ROOT` matching the SDK and
fingerprint, while `privilege.xml` still held `SHIZUKU` and the active method was ROOT.
The hint was never updated, so every process start resolved SHIZUKU -> ROOT and the gate
treated it as a real method change, forcing the probe.

- `CompatibilitySession` now coordinates the record, the hint, and the gate. The hint is
  saved only for a backend whose access is verified.
- `PrivilegePreferences` and `CompatibilityPreferences` implement the store interfaces.
- The gate distinguishes startup resolution from a real change: a switch away from a
  backend forces a probe only if that backend had actually been usable in this process.
- The persistent hint stays a starting hint only; it is never proof of access.
- Probe results update the record only when the backend and generation are current.
- Record writes use `commit = true` so a success survives an immediate process kill.

The Build 16 app list visibility and filtering changes are kept.

### Tests

- New `CompatibilitySessionTest` (11 tests) covering: stale SHIZUKU hint with a ROOT
  record, the reverse direction, a new process with the updated hint, upgrade from an
  older version, a real backend change, a real loss and regain, an invalid record or
  system update, a delayed old-backend result, a current successful result, repeated
  callbacks, and the hint not being saved before access is verified.
- `CompatibilityGateTest` and `AppListFilterTest` from Build 16 still pass.

### Known limitations

- The session and gate are pure and unit-tested; the full ViewModel lifecycle is
  verified on a device.
- Launcher visibility is a package-manager query without unit tests.
- The compatibility probe proves settings access, not that darkening works on every ROM.
- No Android 17 device is available.

### Pending device checks

- Two cold starts: the second must not write the force-invert settings.
- A real method switch and a real loss and regain still probe once.
- App list default, "All installed apps", and the excluded filter.
- Light/dark, TR/EN, large fonts.
