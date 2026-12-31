<p align="center"><img src="docs/logo.png" width="128" alt="Giser logo"></p>

# Giser – Edge Volume Control

[Bahasa Indonesia](README.id.md)

Slide along the edge of your screen to change the volume or the screen brightness.

Giser is pronounced *giser* or *gyser*. It comes from the Indonesian word **"geser"**, which means "to slide".

You set it up once and it then runs by itself. There are no ads, no paywall, no internet permission and no Accessibility permission. The app's own interface is in Indonesian; this guide gives the Indonesian labels where you need them.

<p align="center">
  <img src="docs/screenshot-light.png" width="270" alt="Giser settings in light mode">
  <img src="docs/screenshot-dark.png" width="270" alt="Giser settings in dark mode">
</p>

*Both pictures are rendered by the project's own tests, not captured on a phone.*

## Features

- **Two strips, left and right.** Each has its own function, thickness (4–40 dp), length (10–80% of the screen) and position.
- **Six functions:** Media, Ringtone, Notification, Brightness, System and Call.
- **Hold, feel, slide.** Hold the strip (0–600 ms), feel a vibration, then slide. A sideways swipe is ignored so the "back" gesture keeps working.
- **Adjustable vibration**, from off to 100%.
- **Moves out of the way of the keyboard.** The strips shift up, or get shorter, while a keyboard is open.
- **Pauses in the apps you choose**, such as banking apps. The strips are removed while those apps are open.
- **Starts by itself** after a reboot or an app update, if you turn that on.
- **Light, dark or follow the phone.**
- **A local test log** that you can read, copy and delete.

## Requirements

Android 16 (API 36) or newer. Read [LIMITATIONS.md](LIMITATIONS.md) for what has and has not been tested on real phones.

## Install

Giser is not on the Play Store. Download the APK here: **[Giser-1.0.apk](https://github.com/erwinfad/giser-volume-slider/raw/main/download/Giser-1.0.apk)**.

This 1.0 APK itself has not been run on a phone yet; version 0.3, which has the same app code, has been used on Android 17.

1. Download the APK on your phone, or copy it there, and open it. Allow your file manager or browser to install apps if Android asks.
2. **Samsung:** if the installation is blocked, look for **Auto Blocker** under Settings > Security and privacy. If you turn it off, turn it back on after installing.
3. If a permission is greyed out, open the **App info** page for Giser, tap the three-dot menu and choose **Allow restricted settings** ("Izinkan setelan terbatas"). Then try the permission again.

To check the file against the [published SHA-256 value](download/Giser-1.0.apk.sha256), run `shasum -a 256 Giser-1.0.apk` on macOS or `sha256sum Giser-1.0.apk` on Linux.

## First setup

1. Open Giser and tap **Beri izin** to allow it to display over other apps.
2. Turn on the switch at the top right.
3. Choose a side, then its function, thickness, length and position. You can also drag the strip in the phone picture. By default only the right strip is on, and it controls Media.
4. For Brightness, tap **Izinkan ubah kecerahan** and allow Giser to modify system settings. Turn off your phone's adaptive brightness if it keeps overriding the value.
5. Turn on **Jalan otomatis** if you want Giser to come back after a reboot.
   - **Samsung:** add Giser to **Never sleeping apps**.
   - **iQOO/vivo:** turn on **Autostart** for Giser and allow background battery use.
6. Optional: under **Jeda di aplikasi bank**, grant Usage Access and pick the apps in which the strips should disappear.

## Permissions

| Permission | Why | Needed? |
|---|---|---|
| Display over other apps (`SYSTEM_ALERT_WINDOW`) | Draws the strips and the small level bar | Yes |
| Foreground service (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`) | Keeps the strips alive when Giser is not open | Yes, granted automatically |
| Run at startup (`RECEIVE_BOOT_COMPLETED`) | Starts Giser after a reboot, only if you turn on **Jalan otomatis** | Granted automatically |
| Vibrate (`VIBRATE`) | Tells you when the strip is ready | Granted automatically |
| Notifications (`POST_NOTIFICATIONS`) | Shows a silent status notification | Optional |
| Do Not Disturb access (`ACCESS_NOTIFICATION_POLICY`) | Lets Ringtone, Notification and System go all the way to silent | Optional |
| Modify system settings (`WRITE_SETTINGS`) | Changes the screen brightness. Android's permission covers more settings, but Giser only writes the brightness value | Only for Brightness |
| Usage Access (`PACKAGE_USAGE_STATS`) | Detects when an app you picked is in front | Only for pausing in chosen apps |

Giser can also see the apps that have a launcher icon, so that it can show the list you pick from.

## Privacy

- Giser has no internet permission, so it cannot send anything by itself.
- There are no ads, trackers or analytics. The only library inside the app is Kotlin's standard library.
- Settings and the log stay in the app's private storage and are excluded from Android backup and device transfer.
- The app in front is compared with your list in memory. Its name is never written to the log. The list you pick is saved as part of your settings.
- The log keeps at most 300 lines and leaves the phone only if you copy it yourself.

## Build

You need JDK 17 or newer (JDK 21 was used for 1.0), Android SDK platform 36 and build tools 36.0.0. Point `ANDROID_HOME` at your SDK, or set `sdk.dir` in `local.properties`.

```bash
./gradlew testDebugUnitTest
```

```bash
./gradlew assembleDebug
```

To sign a release build with your own key, create a properties file **outside** the repository:

```properties
storeFile=/absolute/path/to/your.jks
storePassword=...
keyAlias=...
keyPassword=...
```

```bash
./gradlew assembleRelease -PgiserKeys=/absolute/path/to/your.properties
```

Without `-PgiserKeys` the release APK is unsigned. Android will not install a build signed with your key over one signed with a different key; uninstall the other one first.

## Known limitations

- Giser cannot override Samsung's adaptive brightness. Turn adaptive brightness off yourself.
- Starting after a reboot has not been confirmed on any phone yet.
- Nothing has been tested on iQOO/vivo or on Android 16 yet.
- Force stop keeps Giser off until you open it again.
- A strip catches the touches in the area it covers.

Details and ideas for fixes are in [LIMITATIONS.md](LIMITATIONS.md).

## More documents

- [WALKTHROUGH.md](WALKTHROUGH.md): how the code works, phone settings and troubleshooting
- [CONTRIBUTING.md](CONTRIBUTING.md): how to build, test and report bugs
- [UJI.md](UJI.md): the manual phone test list, in Indonesian

## License

Copyright (C) 2026 erwinfad. Licensed under the [GNU General Public License v3.0](LICENSE). Giser comes with no warranty.
