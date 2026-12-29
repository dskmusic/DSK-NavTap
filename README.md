<div align="center">

# DSK NavTap

### Gestures for your Android navigation buttons.

**Double tap the recents button and you are back in your last app. No root. No Internet permission. No ads.**

[🇬🇧 English](README.md) · [🇪🇸 Español](README.es.md)

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Android](https://img.shields.io/badge/Android%2011%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)
[![License](https://img.shields.io/badge/License-Apache%202.0-D22128?style=for-the-badge&logo=apache&logoColor=white)](LICENSE)

![Latest release](https://img.shields.io/github/v/release/dskmusic/DSK-NavTap?label=release&color=brightgreen)
![Last commit](https://img.shields.io/github/last-commit/dskmusic/DSK-NavTap)

**[⬇️ Download the latest APK](https://github.com/dskmusic/DSK-NavTap/releases/latest/download/DSK-NavTap.apk)**

</div>

## Why

After updating to **HyperOS 4**, anyone using a **third-party launcher** (Nova and others) loses the quick way to
jump between their last two apps. DSK NavTap fills that gap.

## Screenshots

| Menu | Gestures | Appearance | Help |
|---|---|---|---|
| ![Menu](docs/screenshots/1-menu.png) | ![Gestures](docs/screenshots/2-gestures.png) | ![Appearance](docs/screenshots/3-appearance.png) | ![Help](docs/screenshots/4-help.png) |

## Features

- **Five zones:** recents, home, back and the two empty ends of the bar.
- **Five gestures per zone:** single, double and triple tap, long press, swipe up.
- **Many actions:** last app, recents, open an app, shortcut, website or contact, torch, screenshot, lock,
  brightness, volume, media, do not disturb, phone settings and more.
- **Your look:** colour, shape, size, opacity and position, for all buttons or each one.
- **Quick settings tiles:** pause NavTap, wireless debugging, developer options.
- English and Spanish. Light, dark and OLED themes.
- Hides itself in landscape, full screen, on the lock screen and while an app is pinned.

## Install

1. Download the APK and open it.
2. Open the app and go to **Permissions**. Start with **Restricted settings** (Android blocks sideloaded apps
   until you allow it in the app info screen).
3. Turn on accessibility, usage access and unrestricted battery.
4. Go to **General position** and tap **Detect automatically**.

## Privacy

- No Internet permission: nothing can leave your phone.
- The only screen content it reads is the recents screen, to skip apps you have closed.
- It takes a screenshot only when you tap **Detect automatically**, to find the buttons, and discards it.

## Known limitations

- Made for the classic three button navigation.
- Tested on a single phone: Xiaomi with HyperOS 4 (Android 17) and Nova Launcher.
- Skipping closed apps relies on the HyperOS recents screen. If you close an app and double tap at once, it may
  still reopen it.
- HyperOS may stop the service. Turn it off and on again in Accessibility.

## Build

JDK 17 and the Android SDK are required.

```bash
./gradlew assembleRelease
```

Without a `keystore.properties` file (or the `KEYSTORE_*` environment variables) the build is signed with the
debug key. Releases are built by the **Build release APK** action.

## License

[Apache 2.0](LICENSE). See [NOTICE](NOTICE).

<div align="center">

Made with ❤️ by <a href="https://www.dskmusic.com/dsk_dev_redirect.php" target="_blank" rel="noopener noreferrer">DSK</a>

</div>
