# Dragon Launcher

A remote-first Android launcher prototype inspired by modern television interfaces. Designed for Amazon Fire TV devices and Android TV-style screens.

> Dragon Launcher is an independent project and is not affiliated with Sky or Amazon. It does not include TV channels, streaming subscriptions, or copyrighted programme artwork.

## Current prototype

- TV-focused featured area and horizontal app row
- D-pad / Fire TV remote navigation
- Detects launchable apps and opens the selected app
- Android TV launcher intent filters, for devices that permit home-app selection

## Compatibility

Targets Android API 35. Fire OS versions and device models differ. Some Fire TV devices restrict changing the default home app or intercept the Home button. The app cannot bypass those operating-system restrictions; it can still be opened as a normal app where launcher selection is unavailable.

## Build

Open in Android Studio, allow Gradle sync, then build the app's debug APK. GitHub Actions also builds a debug APK on pushes and pull requests.

## Roadmap

- [ ] App categories and favourites
- [ ] Editable rows and wallpaper settings
- [ ] Continue Watching integrations where supported
- [ ] TV guide using a legal, user-provided data source
- [ ] Release signing and versioned APK releases
