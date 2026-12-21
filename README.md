# DarkExcept

![DarkExcept logo](docs/assets/logo.svg)

Per-app control for Android's expanded dark theme.

DarkExcept is a free, open-source Android app that lets you keep expanded dark theme enabled while excluding individual apps that do not render correctly with it. It uses Android's built-in mechanism rather than a separate dark mode engine.

## Features

- Enable or disable expanded dark theme.
- Exclude individual apps without affecting the rest of the system.
- Search by app name or package name and filter excluded or system apps.
- Check root access and preliminary ROM compatibility.
- Material 3 with dynamic Monet colors and automatic light/dark theme switching.
- English and Turkish localization.

No ads, analytics, internet permission, or background service.

## Requirements

- Android 16 (API 36). Newer Android versions have not been verified.
- Root access.
- A ROM that implements expanded dark theme and its per-app exclusion mechanism.

The system must be using dark theme for expanded dark theme to have its usual visual effect. Compatibility varies between ROMs; Android version alone is not sufficient, and not all Android 16 ROMs are supported. The underlying controls have been tested on Evolution X 11.6.8 (Android 16). Other ROMs have not yet been verified.

## Usage

1. Open DarkExcept and grant root access.
2. Check the ROM compatibility status.
3. Enable expanded dark theme.
4. Turn off the switch next to any app you want to exclude. Turn it back on to remove that exclusion.

An enabled app switch means that the app is not explicitly excluded; it does not guarantee that Android will darken the app. Exclusions are stored in system settings and are retained when expanded dark theme is disabled.

## Download

Version 1.0.0 is the first stable release and is awaiting final approval. After approval, `DarkExcept-1.0.0.apk` will be available on the [Releases page](https://github.com/SefaMeert/DarkExcept/releases).

To build the app from source, see the [build guide](docs/BUILDING.md).

## Contributing

Report bugs or suggest improvements through [Issues](https://github.com/SefaMeert/DarkExcept/issues). Contributions are welcome through [Pull Requests](https://github.com/SefaMeert/DarkExcept/pulls). See the [build guide](docs/BUILDING.md) for development instructions.

## License

Licensed under the [GNU General Public License v3.0](LICENSE).
