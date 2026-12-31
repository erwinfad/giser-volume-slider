# Walkthrough

How Giser works, why it is built this way, and what to set on your phone. Code comments and the app's interface are in Indonesian.

## The short version

1. `MainActivity` shows the settings and saves them through `Store`.
2. `StripService` runs as a foreground service. It places up to two transparent strips on the screen edges.
3. Touching a strip starts a hold timer. When it ends, the phone vibrates and sliding changes a volume or the brightness.
4. An invisible sensor window reports the keyboard height, so the strips can move out of its way.
5. `SensitiveWatcher` removes the strips while an app you picked is in front.

## File by file

All source files are in `app/src/main/java/io/github/giser/`.

| File | What it does |
|---|---|
| `Logic.kt` | Pure calculations: the `Side` and `Sound` lists, strip placement (`stripSpan`), vibration strength, `StepCounter`, the brightness curve and `RestartGuard`. |
| `Store.kt` | `Store` saves settings in private `SharedPreferences` and converts settings from older versions. `TestLog` keeps the last 300 log lines in a private file. |
| `StripService.kt` | The core: foreground service, overlay windows, keyboard sensor, touch gesture, volume and brightness changes, and the level bar. |
| `SensitiveWatcher.kt` | Reads usage events every 400 ms while the screen is on. It runs only if you picked apps and granted Usage Access. |
| `AutostartReceiver.kt` | Starts the service after a reboot or an app update, if both Giser and **Jalan otomatis** are on. |
| `Haptics.kt` | Plays a 25 ms vibration at the chosen strength. On motors without strength control, stronger means longer. |
| `VolumeBar.kt` | Draws the small level bar with its icon. It disappears 700 ms after you let go. |
| `MainActivity.kt` | The settings screen, built in code without layout files or UI libraries. |
| `PhonePreview.kt` | The phone picture in which you select and drag the strips. |

The tests are in `app/src/test/java/io/github/giser/`. `LogicTest.kt` covers the calculations. `AppTest.kt` runs the service and the screen with Robolectric and saves pictures of the screen to `app/build/shots`.

The package name in the code is `io.github.giser`. The installed app's ID is `io.github.erwinfad.giser`.

## Why it works this way

### Target API 36

An app that targets API 37 has its volume changes ignored on Android 17 when it was started in the background, as happens after autostart. Android reports no error. Giser therefore targets API 36 on purpose. Lint warns about this (`OldTargetApi`), which is expected.

Because such a failure is silent, Giser reads the media volume back 300 ms after the last change. If it differs, it writes a `MASALAH` ("problem") line to the log.

### Strips first, foreground service second

Android 15 and newer let an app with the overlay permission start a foreground service from the background only when it already has a visible overlay. `onStartCommand` therefore calls `render()` before `goForeground()`. If Android still refuses, Giser tries again up to three times, one second apart, and then logs the failure and stops.

### A 1-pixel keyboard sensor

The strips cannot take focus, so typing is not interrupted. To learn the keyboard height without Accessibility, Giser adds a window that is 1 pixel wide and as tall as the screen. It cannot be touched and draws nothing. It only receives window insets, which include the keyboard height. `stripSpan` then moves the strips up, or shortens them when there is not enough room.

### Hold, vibrate, slide

A strip sits where people also swipe "back" and tap buttons. A short hold separates a deliberate slide from an accidental touch:

- Moving sideways first cancels the gesture.
- When the hold ends, the strip becomes active and vibrates at the same moment, so the vibration always means "ready".
- With a hold time of 0, the strip becomes active once you move vertically past Android's normal touch threshold.
- Volume moves one step for every 18 dp. `StepCounter` keeps the remainder, so slow slides are not lost.

The "back" gesture itself is handled by Android. Giser does not block it.

### The brightness curve

Eyes notice small changes more in the dark. Brightness therefore follows a curve with exponent 2.2 instead of a straight line, which makes the dim end finer. The lowest value is 3 out of 255, so the screen should stay readable. A full sweep takes 270 dp of movement. The bar position is stored as a fraction, so rounding does not swallow slow slides.

Giser writes only `SCREEN_BRIGHTNESS`. It reads the automatic mode to log it, but never changes it.

### RestartGuard

With autostart on, Android restarts the service if it is killed. If something keeps failing, this could go on forever. `RestartGuard` allows at most 5 system restarts in 10 minutes. Turning Giser on or off with its main switch clears the count.

### No Accessibility

An Accessibility service could see the screen content and would make some things easier. It is also far more access than a volume slider needs, and some banking apps object to it. Giser uses an overlay, window insets and optional Usage Access instead.

### Pausing removes the windows

When an app you picked comes to the front, Giser removes every window it owns, including the sensor, rather than hiding them. If the app in front is not known, the last state is kept.

## Phone settings

Menu names differ between versions and languages.

### Samsung

1. If the APK is blocked, check **Auto Blocker** under Settings > Security and privacy. Turn it back on afterwards.
2. Turn on **Jalan otomatis** in Giser, then tap **Buka setelan baterai Samsung** and add Giser to **Never sleeping apps**.
3. If you use Brightness, turn off **Adaptive brightness** in the display settings.

### iQOO/vivo

1. Turn on **Jalan otomatis** in Giser.
2. Search for **Autostart** in the phone's settings and turn it on for Giser.
3. In **App info**, allow background battery use.

These steps come from the app's own guidance and have not been confirmed on an iQOO/vivo phone yet.

## Troubleshooting

Open **Lihat log uji** ("view test log") at the bottom of the app first. It often names the cause.

| Problem | What to try |
|---|---|
| A permission is greyed out | App info > three-dot menu > **Allow restricted settings**. |
| The strips do not appear | Check the main switch, the switch for that side, and the overlay permission. Check that you are not in an app you picked for pausing. |
| I cannot see the strips | They are transparent by design. They turn green while you change their settings. |
| Nothing happens when I slide | Hold until you feel the vibration, then slide up or down. Shorten **Tahan sebelum aktif** if needed. |
| Brightness changes back by itself | Turn off adaptive brightness. |
| Brightness does nothing | Tap **Izinkan ubah kecerahan**. The app in front may also set its own brightness. |
| Ringtone or notification will not go silent | Grant Do Not Disturb access. |
| Giser is gone after a reboot | Turn on **Jalan otomatis** and apply the phone settings above. Unlock the phone and wait 1–2 minutes. |
| Giser stays off | If you used Force stop, open Giser once. |
| The strip blocks a button | Make it thinner or shorter, or move it. |
| The strips do not pause in a chosen app | Check Usage Access. |
| The log shows `MASALAH` | The media volume was not what Giser had set. Include the log in a bug report. |
