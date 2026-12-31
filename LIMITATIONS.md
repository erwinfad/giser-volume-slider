# Limitations

This page lists what does not work, what is unknown, and what could be tried next.

## Test status of 1.0

The automated tests run on a computer with Robolectric, which simulates Android. They do not prove that the app works on a phone.

| Item | Status |
|---|---|
| Samsung S23+, Android 17 (API 37) | Used by the author with version 0.3, which has the same app code as 1.0 apart from the app ID and version number. Keyboard detection was logged. Brightness works, but not against Samsung's adaptive brightness. |
| Pausing in banking apps | Reported as working in version 0.2. The phone model was not recorded. |
| Autostart after a reboot | **Not confirmed on any phone.** |
| iQOO 15R, Android 16 | **No test results yet.** |
| Other phones | Not tested. |

## Brightness

### Adaptive brightness wins on Samsung

- **Cause:** with adaptive brightness on, the phone keeps choosing its own level. On the S23+, Giser could not override it.
- **Tried:** writing the standard Android brightness value. The log shows that the write is made with adaptive mode both on and off, but it is only dependable with adaptive mode off.
- **Choice:** Giser deliberately does not switch adaptive mode off, because that would change a phone setting behind your back. Turn it off yourself if you use the brightness strip.
- **Idea:** an opt-in setting that switches to manual mode when you slide, with a clear way back.

### Some apps set their own brightness

- **Cause:** an app can set a brightness for its own window, for example a video player or a payment code screen. The system value is then ignored while that app is open.
- **Tried:** nothing yet.
- **Idea:** detect it and explain it in the app, if Android offers a reliable way.

## Running in the background

### Autostart is unconfirmed

- **Cause:** Android limits what apps may start in the background, and phone makers add their own battery rules.
- **Tried:** targeting API 36, showing the strips before starting the foreground service, retrying up to three times, and links to the relevant Samsung and iQOO/vivo settings.
- **Idea:** collect logs after reboots from more phones. Look for an `Aktif: HP menyala` line, which means "active: phone started".

### Force stop

- **Cause:** Android blocks a force-stopped app from starting until you open it again. No app can avoid this.
- **Idea:** none. Open Giser again.

### Repeated failures stop autostart

- **Cause:** `RestartGuard` stops Giser after 5 system restarts within 10 minutes, to avoid an endless loop.
- **Idea:** show this state in the app, not only in the log.

## Pausing in chosen apps

- **Cause:** Giser reads Android's usage events every 400 ms, and Android can deliver them late. The strips can stay for about a second after the app opens.
- **Tried:** reading overlapping time ranges so that late events are not missed.
- **Idea:** an Accessibility service would react faster, but Giser will not use one.

Pausing removes Giser's windows. It cannot promise that a banking app has no other objection, such as to the overlay permission itself.

## Touch

### A strip covers what is below it

- **Cause:** the strip is a real window, so it receives every touch in its area, even while it is transparent. Android does not let it pass a touch on to the app below afterwards.
- **Tried:** a thin default of 10 dp, adjustable thickness, length and position, a warning above 24 dp, and moving away from the keyboard.
- **Idea:** separate strip settings for landscape.

## Sound

### Ringtone and notification can be linked

- **Cause:** some phones tie these volumes together, so changing one changes the other.
- **Tried:** nothing; this is decided by the phone.
- **Idea:** detect it and say so in the app.

### Silent needs Do Not Disturb access

- **Cause:** Android requires this access to enter or leave silent mode.
- **Tried:** Giser offers the permission when you choose Ringtone, Notification or System, and logs a refusal. The rest of the range works without it.

### Call volume

- **Cause:** some phones may only allow call volume to change during a call.
- **Tried:** not tested on a phone.
- **Idea:** test it during a call and explain the result in the app.

### `MASALAH` lines in version 0.2

- **Cause:** version 0.2 sometimes logged `MASALAH` ("problem") for the media volume. It was most likely a false alarm caused by sliding up and down quickly, because each check compared against an outdated target.
- **Tried:** the check now waits until 300 ms after the last change. The S23+ log from 0.3 showed no such lines.
- **Idea:** if you still see one in 1.0, please report it with the log.

## Interface

- The app is available in Indonesian only, and its texts are written directly in the code. Moving them to string resources would make translation possible.
- Strips are shown on the phone's main display only.
