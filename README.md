<p align="center">
  <img src="docs/assets/logo.svg" width="96" alt="DarkExcept logo">
</p>
<h1 align="center">DarkExcept</h1>
<p align="center">Manage Android 16's expanded dark theme, one app at a time.</p>
<p align="center"><a href="https://github.com/SefaMeert/DarkExcept/releases/latest"><img src="https://img.shields.io/badge/Download-Latest_Release-238636?style=for-the-badge&amp;logo=github&amp;logoColor=white" alt="Download latest release"></a></p>

DarkExcept is a lightweight, open-source Android utility that lets you exclude individual apps from the system's expanded dark theme without disabling it for everything else.

> **Coming soon:** Shizuku support is planned to enable rootless access on compatible devices.

## Screenshots

<p align="center">
  <img src="docs/screenshots/dark.webp" width="300" alt="DarkExcept in dark theme">
  <img src="docs/screenshots/light.webp" width="300" alt="DarkExcept in light theme">
</p>

## Features

- Enable or disable expanded dark theme globally.
- Exclude individual apps from expanded dark theme.
- Search and filter installed apps.
- Check root access and ROM compatibility.
- Material 3 interface with Monet dynamic colors and automatic light and dark themes.
- English and Turkish language support.

## Requirements

- Android 16
- Root access
- A ROM that supports expanded dark theme

## Installation and usage

1. Download `DarkExcept-1.0.0.apk` from the [latest release](https://github.com/SefaMeert/DarkExcept/releases/latest).
2. Install the APK, open DarkExcept and grant root access.
3. Check ROM compatibility and enable expanded dark theme.
4. Turn off an app's switch to exclude it. Turn it back on to remove the exclusion.

An enabled app switch means the app is not excluded; it does not guarantee that Android will force a dark appearance on it.

## Compatibility

Expanded dark theme requires the system dark theme to be active. Compatibility depends on the ROM and its implementation of expanded dark theme. Not all Android 16 ROMs are supported. DarkExcept checks for the required settings before allowing changes.

## Privacy

DarkExcept does not require internet access or background services. Root access is used to read and modify the relevant Android system settings.

## License

Licensed under GPL-3.0. Free, open-source, and always ad-free.
