<p align="center">
  <img src="docs/assets/logo.svg" width="96" alt="DarkExcept logo">
</p>

<h1 align="center">DarkExcept</h1>

<p align="center">Manage Android 16's expanded dark theme, one app at a time.</p>

<p align="center">
  <a href="https://github.com/SefaMeert/DarkExcept/releases/latest">
    <img src="https://img.shields.io/badge/Download-Latest_Release-238636?style=for-the-badge&amp;logo=github&amp;logoColor=white" alt="Download latest release">
  </a>
</p>

DarkExcept is a lightweight, open-source Android utility that lets you exclude individual apps from the system's expanded dark theme without disabling it for everything else.

## Features

- Enable or disable expanded dark theme globally.
- Exclude individual apps from expanded dark theme.
- Root and Shizuku support.
- Automatic privilege method selection and fallback.
- Search and filter installed apps.
- English and Turkish language support.

## Requirements

- Android 16 or later
- Root access or Shizuku
- A ROM that supports expanded dark theme

## Installation and usage

1. Download the APK from the [latest release](https://github.com/SefaMeert/DarkExcept/releases/latest).
2. Install and open DarkExcept.
3. Grant root access or start Shizuku and grant the required permission. Close and reopen DarkExcept if necessary.
4. Check ROM compatibility and enable expanded dark theme.
5. Turn off an app's switch to exclude it. Turn it back on to remove the exclusion.

Android exposes the list of apps excluded from expanded dark theme, but does not provide a reliable list of apps to which it is actively applied. DarkExcept therefore treats apps that are not on the exclusion list as enabled.

An enabled switch means the app is not excluded; it does not guarantee that Android will apply expanded dark theme to that app.

## Compatibility

Expanded dark theme requires the system dark theme to be active.

Compatibility is determined by access to the required system settings, regardless of the device manufacturer or ROM.

The compatibility check verifies read and write access while preserving existing settings. Successful results are saved to avoid unnecessary repeated checks.

A compatible status does not guarantee that expanded dark theme or app exclusions will work correctly on every ROM.

## Privacy

DarkExcept does not require internet access, collect personal data, or include advertising or analytics.

Root or Shizuku access is used to read and modify the relevant Android system settings.

## License

Licensed under GPL-3.0. Free, open-source, and always ad-free.
