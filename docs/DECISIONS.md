# Technical Decisions

Each record describes the context, decision, and consequences.

## 0001 - Root access via `su -c`

Writing these settings requires privileged permissions or root. Root remains the primary
backend; Shizuku is evaluated separately in an isolated test build (decision 0018).
Use `ProcessBuilder("su", "-c", command)` rather than an additional library. Drain
output on a separate thread and enforce a 30-second timeout. This depends on the root
manager's behavior; writes are blocked without root.

## 0002 - Manage only the exclusion list

The framework reads both enable and disable override lists, with explicit disable entries
taking precedence. DarkExcept manages only `accessibility_force_invert_color_override_packages_to_disable`.
It never changes the enable list. An enabled app switch means "not explicitly excluded",
not "force enabled".

## 0003 - Read, modify, write, and verify

Read the system list before every operation, change only the target package, preserve the
order and all other records, including uninstalled packages, then read back the result.
Require an exact match; if writing or verification fails, restore the UI to the actual
value. Operations are serialized using a mutex. Normalization by the settings provider
may cause a conservative verification failure.

## 0004 - Preliminary ROM compatibility

Android 16 alone cannot prove support, as ROM developers may remove the mechanism.
No definitive public API has been identified.

The current heuristic reports unsupported for SDK < 36, unverified without root or
when no relevant setting key has been observed, and supported for SDK >= 36 with root
and at least one observed key. This is not definitive proof of implementation.
A compatible fresh device may be reported as unverified; writes are blocked in that case.
Strengthening this heuristic remains a task before public release.

## 0005 - Meaning of app switches

HWUI, window theme attributes, and ROM policy determine whether a specific app is
actually darkened. A switch is on when the package is not explicitly excluded.
DarkExcept does not claim to detect actual rendering.

## 0006 - Live observation

Register ContentObservers for the relevant Settings.Secure and Settings.System URI values.
Debounce changes by 250ms, then refresh through root. Refresh on activity resume as well.
The UI reflects external settings changes without a background service.

## 0007 - UI and theme

Use one screen with LazyColumn, Material 3, and dynamicDarkColorScheme/
dynamicLightColorScheme. Follow the system light/dark setting. Use enableEdgeToEdge()
and WindowInsets.safeDrawing. No custom accent colors or unnecessary decoration.
Material 3 is pinned in the build configuration; newer Expressive components may be evaluated separately.

## 0008 - Localization

English is the default resource set; Turkish translations are in values-tr.
The localeConfig declares en and tr. Follow the device language. Public project
documentation is maintained in English.

## 0010 - Framework mechanism and limitations

Device framework analysis confirmed the following native settings and behavior:

| Setting | Namespace | Purpose |
| --- | --- | --- |
| `accessibility_force_invert_color_enabled` | Secure | Expanded dark theme master switch |
| `accessibility_force_invert_color_override_packages_to_disable` | System | Comma-separated exclusion list |
| `accessibility_force_invert_color_override_packages_to_enable` | System | Explicit enable overrides (not managed) |

- The expanded mode takes effect when night mode is active (including the power-saving
  night-mode case) and the Secure switch is enabled. The stored switch can be on
  without a visible effect when night mode is inactive.
- Explicit disable entries take precedence over explicit enable entries.
- The ROM's config_forceInvertPackageBlocklist also contributes to exclusion policy;
  the UI does not know this list.
- UiModeManagerService observes changes with ContentObserver.

The native exclusion and master switch were verified on Evolution X 11.6.8
(Android 16). Behavior on other ROMs requires separate device verification.

## 0012 - Text visibility fix (Stage 02A)

Primary text was invisible on dark backgrounds, while secondary text, icons, and
switches were visible. The screen lacked a Surface providing LocalContentColor;
MaterialTheme alone did not provide the correct content color. Secondary text had
explicit semantic colors. Wrap the screen in Surface and use matching semantic
Material color roles, not hardcoded white text.

DarkExcept follows system night mode. The framework's force-invert path depends
on the app/window theme and rendering; do not automatically add DarkExcept to the
user's exclusion list.

## 0013 - Interface structure (Stage 02A)

Use a Surface and LazyColumn with safe drawing insets. Root/ROM status is compact;
provide a hint and retry only when necessary. The master switch and filled borderless
search field initially used surfaceContainerHigh and 28dp corners. Keep descriptions
short and show the dark-theme warning only when relevant. Use dynamic Monet colors.

This layout was subsequently refined in decision 0016.

## 0015 - Release signing

Read signing configuration from DARKEXCEPT_* environment variables first, then
gitignored keystore.properties. Only configure signing if all four values and the
keystore file exist. Release maintainers must control their persistent private keys. Never commit or publish them. Debug builds remain independent; an unsigned release must not be
distributed as an official release. See [BUILDING.md](BUILDING.md).

## 0016 - Compact interface and icon (Stage 02B)

Use the DarkExcept title and crescent mark, compact root/ROM status, and
primaryContainer/onPrimaryContainer for the active master control. Retain errors,
permission warnings, and retry.

Pin the search and filter row using LazyColumn stickyHeader. The filter combines
all/excluded apps and the system-app visibility option; defaults are unchanged.
Use surfaceContainerHigh for grouped app rows, 2dp row gaps, 20dp outer corners,
6dp inner corners. Show package names for duplicate app labels. The exclusion count
reflects explicit exclusions among installed apps, not ROM blocklists or actual
rendering. Do not change root or settings logic, add a theme selector, or introduce
dependencies.

The adaptive launcher icon uses a single light-blue crescent (#C3D4F3) on deep
navy (#252B38). The normal/round adaptive icon references its foreground as the
monochrome layer for system-controlled themed icons. The README SVG is at
docs/assets/logo.svg. Fixed brand colors apply only to the logo; the UI uses Monet.

## 0017 - Release build script and PKCS12 signing (Build 3)

Read the signing password from Windows Credential Manager with `CredReadW` in
`scripts/build-release.ps1` (PowerShell 5.1 compatible). Export it only as the existing
`DARKEXCEPT_*` environment variables for the Gradle invocation, run Gradle with
`--no-daemon` and `--no-configuration-cache`, and restore the previous environment in a `finally` block. Never write the password to
a file, print it, or pass it as an argument.

Keep signing keystores outside the repository. `storeType` is
configurable through `DARKEXCEPT_KEYSTORE_TYPE` and defaults to `PKCS12` for `.p12`/`.pfx`
files, otherwise `JKS`. `*.p12` and `*.pfx` are gitignored alongside the other signing material.
The script verifies the APK signature before copying it to the distribution directory.
Gradle distribution downloads are checked against the official SHA-256 checksum.

## 0018 - Overview and launcher refinements

Separate root and ROM status into a shared neutral Monet surface with labels above
values, retaining hints and retry. Stack status items on narrow displays or at large
font scales. Use 16dp between overview items and 24dp before the app section.
Keep the master card on surfaceContainerHigh in every state; express its current
state through the text and switch rather than the card background. This supersedes
the active master surface and compact status layout in decision 0016.

Keep the pinned search, filter, and grouped application list. Allow duplicate package
names to wrap at segment boundaries without changing their actual values or filtering.

Scale the launcher and README crescent to 80% around the existing viewport center.
The normal, round, and monochrome launcher layers share the same scaled vector.
Use a separate unscaled vector for the in-app header; retain the existing logo
shape, colors, and header size.

## 0018 - Shizuku test build (Stage 03A)

Evaluate Shizuku without touching the stable app. The debug build is an isolated test app:
`applicationIdSuffix = ".test"` (`com.sefameert.darkexcept.test`), `versionNameSuffix = "-test"`,
label "DarkExcept Test", and a debug-only manifest that disables `MainActivity` and launches
`ShizukuTestActivity`. The release application ID, signing, and interface remain unchanged.
The debug APK can be installed next to the stable release.

Use `dev.rikka.shizuku:api` and `:provider` 13.1.5 with a Shizuku **UserService**. The AIDL
surface is intentionally narrow: `getUid`, `getSetting`, and `putSetting`, limited to the
three force-invert keys. Values are validated and passed as separate argv entries to
`/system/bin/settings`; no shell command string is built and no generic command execution is
exposed. `ShizukuSettingsRunner` adapts the service to the existing `CommandRunner`, so
`ForceInvertRepository` read/write/verify logic is unchanged.

Backend selection is manual and authoritative. Selecting Shizuku never falls back to root.
Writes require a live binder, granted Shizuku permission, and a connected UserService. The
test screen writes only on explicit button presses, preserves existing exclusions, and shows
the server UID and UserService UID. Shell UID 2000 (Shizuku started through ADB) is the
target; a root-backed Shizuku instance (UID 0) is flagged and is not sufficient verification.

Device verification is pending. The feature is not complete until shell UID 2000, permission
handling, connection loss, and read-back writes are verified on a device. Android 16
UserService startup has had version-specific Shizuku bugs, so the Shizuku build on the test
device must be recorded.

After verification, the permanent Settings screen will offer Auto/Root/Shizuku selection,
connection and permission management, developer/GitHub/issue links, and the app version,
reached from a top-right Settings button on the main screen.

## 0019 - Permanent privilege integration and three-screen UI (1.1.0-dev)

Move the device-verified Shizuku prototype into the main app. Both root and Shizuku are
supported backends. The selected backend is persisted in SharedPreferences and is
authoritative: the app never switches methods automatically. Shizuku keeps the bounded
auto-connect loop, permission flow, foreground re-check, service-loss handling, timeout,
and duplicate-connection guards from the prototype.

Root probing is a single explicit check with a retry action. A failed probe is reported as
"could not be obtained", never as proof that the device is unrooted. The guidance mentions
granting access in the root manager and restarting the app, because privacy features such as
KernelSU Next may hide root from unauthorized apps.

Compatibility is derived from the active backend: Android 16, a ready privilege backend,
and at least one observed force-invert setting key. Unreadable state is represented as
unknown (`null`) rather than a disabled switch or zero count.

Errors use three layers: persistent privilege/connection issues in the privilege card,
transient failures in a snackbar, and detailed or actionable failures in a shared dialog
whose technical details are collapsed by default and can be copied. Technical details are
limited to sanitized status text.

The UI has Home, Apps, and Settings screens. The existing app list, card backgrounds, icons,
switches, search, and filters are preserved; only the surrounding screen structure changed.
Settings contains developer, website, GitHub, issue, and version information and does not
repeat the privilege selection.

Versioning for the development line: keep `versionName` at 1.1.0-dev and increment
`versionCode` for each build. Build 9 is the current build. The application ID and signing
key are unchanged, so the APK can update an existing 1.0.0 installation.

## 0020 - Interface consolidation (Build 9)

The light theme showed the platform window background through the home screen because the
activity theme was dark-only and Home lacked a surface. Use a day/night activity theme
(`values`/`values-night`) and a full-screen Compose `Surface` with `colorScheme.background`
and `onBackground`. Keep Monet dynamic colors; add no fixed or AMOLED palette.

Consolidate the Home screen into four cards with one shared card layout. Redesign the
privilege selector as an equal-width, borderless Root/Shizuku control. Put UIDs and ROM
compatibility in a collapsed technical section, but warn about ROM incompatibility outside
it. Remove the separate Settings screen and the top-right gear; move developer, source,
issue, and version information into an About card. Remove the personal website link. Lock
the activity to portrait orientation.

## 0021 - Privilege card refinement (Build 10)

The Build 9 card was too tall and the selected segment was hard to distinguish in the
light theme. Keep the equal-width capsule selector but remove the border: the selected
option uses the Monet `primary`/`onPrimary` roles with a SemiBold label, and the
unselected option uses `onSurfaceVariant` with a Medium label. Keep a 44 dp visual height
so the Material minimum touch target is preserved.

Show a single status row with a filled icon, a short status text, and a trailing info
button. Move all technical values into an `AlertDialog` (method, connection status,
Shizuku UIDs, ROM compatibility, root detail) so the card height no longer depends on
expanded details. Show ROM "not verified" only in the dialog; keep the real unsupported
warning in the card. Use borderless capsule buttons for solution actions, and show them
only when an action is possible. Other cards and screens are out of scope.

## 0022 - Privilege card rows and technical details dialog (Build 11)

Build 10 was reviewed on a device but not visually accepted. Keep its capsule selector
(Monet `primary`/`onPrimary`, SemiBold selected label) and rework the content below it
after the Build 11 design package.

Show two always-visible rows with one structure: a 24 dp outline icon, a small
`onSurfaceVariant` label, and a medium-weight value. The first row reports access
(access status); the second reports ROM compatibility. Use a spinner only while a real
operation runs. "Not verified" is neutral, not an error; only an unsupported ROM uses the
error color, plus a short explanation. Show a capsule action button only when an action is
possible, left-aligned with the rows.

Replace the filled info button with a full-width clickable row (document icon, "Technical
details", chevron) under a thin divider. The dialog stacks labels above values, has a
natural height with a screen-relative maximum and scrolling, and ends with a full-width
capsule Close button. A raw error appears under a separate heading in a neutral surface.
The design's download/open Shizuku actions are not implemented because they would add
new functionality; Retry is reused instead.

## 0023 - Unified privilege card and automatic backend selection (Build 12)

The Build 11 selector required the user to switch tabs to see one method at a time. Show
both methods in one card instead: an outline icon, the method name, and its real status.
ROM compatibility stays visible in the same row structure. When neither method is usable,
show a single general error with equal-width capsule buttons for Root and Shizuku access;
while at least one method works, show no per-method error or retry action. The technical
details row stays a full-width clickable row, and the dialog groups diagnostics per
method.

Select the active backend with a pure policy (`BackendSelectionPolicy`): keep the working
method, use the only available one, prefer Shizuku on a cold start when both are usable,
and leave no backend active when neither is usable. Root and Shizuku statuses are tracked
independently; the active backend only decides which one reads and writes settings. The
persisted preference is a starting hint, not an authority.

## 0024 - Conditional privilege card and Root priority (Build 13)

Build 12 was accepted visually. Change only the privilege card:

- `PrivilegeVisibilityPolicy` derives what is shown: a successful method hides the other
  row; when both succeed only the active method is shown; the general error and both
  rows appear only when neither method is usable and nothing is still checking; hidden
  rows are not composed, so no gap remains.
- `BackendSelectionPolicy` now prefers Root on a cold start. The active method is kept
  while usable, and the other usable method is used when it is lost.
- To avoid a Root permission prompt while Shizuku is usable, Root is not probed
  automatically in that case. It is probed when Shizuku becomes unavailable or when the
  user taps "Root access", so a cold-start Root priority needs a known Root status.
- The technical dialog keeps both method groups and adds the active method.

## 0025 - Real compatibility probe (Build 14)

Replace the `settings list` heuristic with a direct probe over the common
`CommandRunner` contract, so Root and Shizuku run identical commands. For the two keys
the app uses, read the value, re-read to detect a concurrent change, write the exact same
value back, and verify it. The third key is read only. Missing keys are never created, and
the exclusion list is written back byte for byte.

The privilege flag comes from the real backend state instead of a constant. States are
Checking, Supported, Not verified, Access error, and Unsupported (SDK below 36 only). "Not
verified" no longer blocks operations, and a successful user write counts as evidence.
Access errors are not treated as permanent incompatibility.

The probe runs only on the first privilege connection, a method change, or a regained
privilege, under the existing mutex; a result is applied only when its method and
generation are still current. The technical dialog gains a System section in the order
Active method, System, Root, Shizuku.

## 0026 - Compatibility record and dialog scroll indicator (Build 15)

A successful compatibility probe is persisted with the active backend, SDK level, and
`Build.FINGERPRINT`. `CompatibilityRecordPolicy` treats it as valid only for the exact
same triple, and the full write probe runs only when the record is invalid or a real
privilege loss happened. Process exit, backgrounding, and a normal relaunch do not count
as a loss. A failed normal settings read clears the record, and the probe is not started
while reads fail. The fingerprint is internal and never shown.

The manufacturer and ROM name rows were removed, and no ROM-family detection is added.
The technical dialog uses a thin scroll indicator (Monet `outline`) whose length is the
visible fraction of the content and whose position follows the scroll offset; it is
hidden when the content fits and does not overlap the content.

## 0027 - Central compatibility gate and launcher visibility (Build 16)

Build 15 re-ran the compatibility probe on every launch because the check was invoked
before the method was connected and that state was recorded as a privilege loss.
`CompatibilityGate` now owns the transitions: it considers only the active method's
readiness, marks a loss only on a ready -> not ready transition, forces one probe when the
active method changes, and deduplicates repeated callbacks. A valid record for the same
backend, SDK, and fingerprint is reused, and the initial UI state is read from it.
Results are applied and stored only if the backend and generation are still current.

The app list uses the launcher intent to mark launcher-visible apps. The default list
shows only them, an "All installed apps" option shows both groups, and the excluded filter
ignores launcher visibility so every installed excluded app can be reviewed. Launcher
visibility is independent of the system-app toggle, and filtering never changes the
system exclusion list.

## 0028 - Compatibility hint persistence (Build 17)

Device evidence showed a valid ROOT compatibility record while the persistent backend
hint was still SHIZUKU. Because the hint was never updated after automatic selection, each
process resolved SHIZUKU -> ROOT, which the gate saw as a method change and turned into a
forced probe.

`CompatibilitySession` now coordinates the record store, the hint store, and the gate.
The hint is written only for a backend whose access is verified, and it remains a starting
hint that never proves access. `CompatibilityGate` distinguishes startup resolution from a
real change: switching away from a backend forces a probe only if that backend had been
usable in this process. Probe results update the record only for the current backend and
generation, and record writes are synchronous.

## Open questions

- Definitive compatibility checks: absence of known setting keys currently blocks writes.
- Actual per-app darkening cannot be queried reliably; only explicit exclusion state is shown.
- The default settings user on multi-user devices has not been verified.
