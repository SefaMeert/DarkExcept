# AGENTS.md

Project-specific instructions for agents working on DarkExcept. User instructions take precedence.

## Project

- Purpose: Manage Android 16's native expanded dark theme (force invert).
- Stack: Kotlin, Jetpack Compose, Material 3. minSdk, targetSdk, and compileSdk: 36.
- Application ID: `com.sefameert.darkexcept`. Read the current version from `app/build.gradle.kts`.
- Repository: `https://github.com/SefaMeert/DarkExcept`, branch `main`.
- License: GPL-3.0 (`LICENSE`).

## Rules

- Do not add internet permission, ads, analytics, or background services.
- Manage only Android's native mechanism; do not implement a separate dark mode engine.
- Do not use LSPosed, code injection, or system-file modifications. Root and Shizuku are
  supported privilege backends; selection is manual and persisted, and one must never fall
  back to the other automatically.
- Never write to `accessibility_force_invert_color_override_packages_to_enable`.
- Always read the exclusion list first, change only the target package, and preserve all other entries.
- Validate package names using `PackageNames.isValid` before passing them to the shell; use POSIX single-quote escaping.
- Read back and verify every write. Restore the UI to the actual system state on failure.
- Block writes when root access or preliminary ROM compatibility cannot be established.
- Use dynamic Monet colors; fixed brand colors are permitted only in the app logo.
- Use existing dependencies before adding new ones. Dependency versions are intentionally pinned.
- Never commit keystores, passwords, local configuration, or session notes. Prefer temporary
  `DARKEXCEPT_*` environment variables for signing; a gitignored `keystore.properties` is an optional fallback.
  Verify the signed APK before distribution. Do not create a keystore without maintainer approval.
- New files must be GPL-3.0 compatible.
- Public documentation, commit messages, changelogs, source comments, and technical reports must be in English.
  Keep translated app resources in their respective locales (including Turkish).
- Keep README focused on the app, its features, requirements, usage, and downloads.
  Put technical development details in `docs/`; never include private machine paths or secrets.
- Do not publish releases or upload APKs without the owner's approval.
- Every build accepted on a device must be secured with a local Git commit before the
  next development phase begins. Commit, push, and publishing are independent operations.
- Never overwrite an existing APK in `dist/`. If the target file already exists, stop the
  archiving step, keep the existing file, and report the conflict.
- Every GitHub Release body must include the exact file name of the published APK and its
  real SHA-256 value.

## Verification

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:assembleDebug
```

See [docs/BUILDING.md](docs/BUILDING.md).

## Documentation

- `README.md`: user-facing project overview.
- `LATEST.md`: latest delivery status and verification.
- `CHANGELOG.md`: version history.
- `TODO.md`: next steps.
- `docs/DECISIONS.md`: technical decisions and limitations.
- `docs/BUILDING.md`: build, test, and signing instructions.
