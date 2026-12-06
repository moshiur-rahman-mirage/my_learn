# Release signing

By default release builds are signed with the debug keystore (`android/app/debug.keystore`).
Real signing is opt-in and does not change the default.

## Setup
1. Create a keystore (keep it and its passwords backed up; losing it is unrecoverable):
   `keytool -genkeypair -v -storetype PKCS12 -keystore tomo-release.jks -alias tomo -keyalg RSA -keysize 2048 -validity 10000`
2. Create `android/keystore.properties` (or point env `TOMO_KEYSTORE_PROPERTIES` at a file):
   ```
   storeFile=C:/secure/tomo-release.jks
   storePassword=...
   keyAlias=tomo
   keyPassword=...
   ```
   Relative `storeFile` paths resolve against `android/app`.
3. Build release as usual. If the file is missing, the debug key is used.

`keystore.properties`, `*.jks` and `*.keystore` (except `debug.keystore`) are gitignored.

## How it survives prebuild
`plugins/withReleaseSigning.js` (registered in `app.json`) patches `android/app/build.gradle` on every
`expo prebuild`; it is idempotent (marker `@tomo-release-signing`).

## WARNING
The installed app is signed with the debug key. Android refuses to update an app with a different
signature, so switching to a real key forces an uninstall and DATA LOSS. Take a snapshot/backup of the
app data first.
