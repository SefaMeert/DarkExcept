# Technical Decisions

Each record describes the context, decision, and consequences.

## 0001 - Root access via `su -c`

Writing these settings requires privileged permissions or root. Shizuku is out of scope.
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

## Open questions

- Definitive compatibility checks: absence of known setting keys currently blocks writes.
- Actual per-app darkening cannot be queried reliably; only explicit exclusion state is shown.
- The default settings user on multi-user devices has not been verified.
