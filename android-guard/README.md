# Focus Guard (Android)

A small helper app for [Discipline Creator](https://disciplinecreator.site). While a tree grows, it blocks other apps on the phone. Phone calls, contacts and the messages app stay open, and you can choose more apps to allow.

How it works:

1. On the Focus page of the website, tick **Use Focus Guard when I plant** and plant a tree.
2. The website opens Focus Guard with `dcguard://start?end=<time>`.
3. Focus Guard shows your tree and a countdown. If any other app comes to the front, it is covered until the time is up.
4. **Give up** in Focus Guard stops the block and opens `https://disciplinecreator.site/#focus-giveup`, so the tree withers on the website too.

Access it asks for:

- **Usage access**: to see which app is open.
- **Display over other apps**: to cover other apps.
- **Notifications** (Android 13 and newer): to show the time left.
- **Keep running** (optional): so the phone does not close it to save battery.

Focus Guard has no internet permission. It cannot send anything anywhere.

Building: every push that changes `android-guard/` runs `.github/workflows/focus-guard.yml`, which builds the APK and publishes it as the latest release. The download link is always
`https://github.com/nethminthishakya/disciplinecreator/releases/latest/download/FocusGuard.apk`.

To keep the same signature between versions, add these repository secrets: `FOCUS_GUARD_KEYSTORE` (the keystore file in base64), `FOCUS_GUARD_KEYSTORE_PASSWORD` and `FOCUS_GUARD_KEY_ALIAS`. Without them the APK is signed with a new debug key on every build, so updating means uninstalling the old Focus Guard first.
