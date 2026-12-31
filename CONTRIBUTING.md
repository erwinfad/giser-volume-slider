# Contributing

Thank you for helping. Bug reports from real phones are the most useful contribution right now, above all from iQOO/vivo phones, Android 16, and after a reboot.

## Build

You need JDK 17 or newer, Android SDK platform 36 and build tools 36.0.0. Set `ANDROID_HOME`, or `sdk.dir` in `local.properties`.

```bash
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/`. It has the same app ID as the release but a different signature, so uninstall the release version before you install it.

## Test

```bash
./gradlew testDebugUnitTest lintRelease
```

- The first run needs internet access, because Gradle and Robolectric download their files.
- The tests save pictures of the settings screen to `app/build/shots`. Look at them after changing the interface.
- Lint should report 0 errors. The warning about the target API is expected; see [WALKTHROUGH.md](WALKTHROUGH.md).
- For changes to touch, overlays or autostart, also test on a phone. [UJI.md](UJI.md) has the list, in Indonesian. Say which phone and Android version you used, and what you did not test.

## Report a bug

1. Open Giser, tap **Lihat log uji**, then **Salin log** to copy the log.
2. Read it before posting. It does not contain the names of the apps you open, but it does contain dates and times.
3. Include the log, your phone model, Android version, Giser version, what you did, what you expected and what happened.

## Send a change

- Keep each change small and about one thing.
- Discuss new features or design changes in an issue first.
- Add or update a test when behaviour changes. Do not weaken a test to make it pass.
- Keep the product rules: no internet permission, no Accessibility permission, no ads or trackers, and a clear reason for every permission.
- Keep the target at API 36 unless the volume problem after autostart is solved.

## Never commit keys

Never put a signing key, a password or a key properties file in the repository, an issue or a pull request. Keep them outside the project folder and pass the path with `-PgiserKeys`. `.gitignore` covers common key file names, but it is only a safety net. If a key leaks, treat it as compromised, even if you delete it afterwards.

## License

By contributing, you agree that your work is licensed under the [GNU General Public License v3.0](LICENSE).
