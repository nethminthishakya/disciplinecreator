# Discipline Creator for Android

The Android app for [Discipline Creator](https://disciplinecreator.site). It shows the website full screen as an app (a Trusted Web Activity, using Chrome or the phone's browser engine), and it can block other apps while a tree grows. Phone calls, contacts and the messages app stay open, and you can choose more apps to allow.

It replaces the old Focus Guard helper app. App id: `site.disciplinecreator.app`.

How blocking works:

1. In the app, the Focus page shows **Block other apps when I plant** and **Set up blocking**.
2. When you plant, the website opens `dcguard://start?end=<time>&tree=<name>` and the app starts blocking until that time. If blocking is not set up yet, the setup screen opens first and blocking starts for that tree as soon as setup is done.
3. If another app comes to the front, it is covered until the time is up. **Back to Discipline Creator** returns to the app.
4. Giving up on the website opens `dcguard://stop`, which ends the block. `dcguard://setup` opens the setup screen.

Access it asks for:

- **Usage access**: to see which app is open.
- **Display over other apps**: to cover other apps.
- **Notifications** (Android 13 and newer): to show the time left and reminders from the website.
- **Keep running** (optional): so the phone does not close the blocking to save battery.

What the app reads about other apps stays on the phone.

## Building

Every push that changes `android-guard/` runs `.github/workflows/focus-guard.yml`. It builds:

- `DisciplineCreator.apk` to install directly, and
- `DisciplineCreator.aab` for the Play Store,

and publishes them as the latest release. The download link is always
`https://github.com/nethminthishakya/disciplinecreator/releases/latest/download/DisciplineCreator.apk`
(the old `FocusGuard.apk` link gets the same file).

Signing: add these repository secrets so every build is signed with the same upload key: `FOCUS_GUARD_KEYSTORE` (the keystore file in base64), `FOCUS_GUARD_KEYSTORE_PASSWORD` and `FOCUS_GUARD_KEY_ALIAS`. Without them the build uses a throwaway debug key: the Play Store will not accept it, and updating means uninstalling first.

Full screen without an address bar needs `/.well-known/assetlinks.json` on the website to list the SHA-256 fingerprint of every key that signs the app: the upload key, and, once the app is on the Play Store, the app signing key shown in Play Console under **Test and release → App integrity**. The build summary prints the fingerprint of the key it used.
