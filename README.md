<p align="center">
  <img src="docs/assets/logo.svg" width="96" alt="DarkExcept logo">
</p>
<h1 align="center">DarkExcept</h1>
<p align="center">Manage Android 16's expanded dark theme, one app at a time.</p>
<p align="center"><a href="https://github.com/SefaMeert/DarkExcept/releases/latest"><img src="https://img.shields.io/badge/Download-Latest_Release-238636?style=for-the-badge&amp;logo=github&amp;logoColor=white" alt="Download latest release"></a></p>

DarkExcept is a lightweight, open-source Android utility that lets you exclude individual apps from the system's expanded dark theme without disabling it for everything else. It works with root or Shizuku.

## Screenshots

<p align="center">
  <img src="docs/screenshots/dark.webp" width="300" alt="DarkExcept in dark theme">
  <img src="docs/screenshots/light.webp" width="300" alt="DarkExcept in light theme">
</p>

## Features

- Enable or disable expanded dark theme globally.
- Exclude individual apps from expanded dark theme.
- Search and filter installed apps.
- Choose between Root and Shizuku privilege methods, with automatic Shizuku connection.
- Check privilege access and ROM compatibility.
- Home and Apps screens.
- Material 3 interface with Monet dynamic colors and automatic light and dark themes.
- English and Turkish language support.

## Requirements

- Android 16
- Root access, or Shizuku running on the device
- A ROM that supports expanded dark theme

## Installation and usage

1. Download the latest release from the [Releases page](https://github.com/SefaMeert/DarkExcept/releases/latest).
2. Install the APK and open DarkExcept.
3. Select Root or Shizuku as the privilege method. For Shizuku, start Shizuku and grant DarkExcept permission when asked.
4. Check ROM compatibility and enable expanded dark theme.
5. Turn off an app's switch to exclude it. Turn it back on to remove the exclusion.

An enabled app switch means the app is not excluded; it does not guarantee that Android will force a dark appearance on it.

## Compatibility

Expanded dark theme requires the system dark theme to be active. Compatibility depends on the ROM and its implementation of expanded dark theme. Not all Android 16 ROMs are supported. DarkExcept checks for the required settings before allowing changes.

## Privacy

DarkExcept does not require internet access or background services. Root or Shizuku is used to read and modify the relevant Android system settings.

## License

Licensed under GPL-3.0. Free, open-source, and always ad-free.
