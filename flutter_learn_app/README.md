# Learning Tracker Flutter app

An Android Flutter companion to the existing React Native learning tracker. This project is
separate from `mobile/`; it uses its own local SQLite database and does not modify the React
Native app.

## Features

- Today dashboard, learning-plan tree, search, unread short reads, and profile/settings tabs.
- Import and export Learning Tracker plan JSON (`learning-tracker-plan`, version 1).
- Markdown and HTML notes, explicit read/done actions, spaced topic reviews, and note-derived
  `Q:`/`A:` flashcards.
- Optional daily local reminder that randomly suggests an unread Short Read note (15 minutes
  or less) at a time selected in Settings.
- Pairing by desktop QR code or address/token, with bidirectional protocol v1 sync over Wi-Fi.
- Local-first SQLite storage; imported plans and progress remain available offline.

## Build and run

Requires Flutter, Android SDK, and JDK 17. From this directory:

```powershell
flutter pub get
flutter analyze
flutter test
flutter build apk --debug
```

Connect an Android phone with USB debugging enabled, authorize the computer, then run
`flutter devices` and `flutter run`.

## Desktop sync

Start the Learning Tracker desktop app and open its phone-sync settings. Scan its pairing QR
code or enter the computer's LAN address and pairing token. Keep both devices on the same Wi-Fi
network while syncing. The Flutter app sends local plan changes and downloads desktop changes
using the existing protocol v1 endpoint.

Plan JSON import/export remains available as a manual transfer option.

## Reading reminders

Enable **Settings → Daily Short Read reminder** and choose a local time. Android asks for
notification permission when the feature is enabled. Reminders use approximate scheduling and
pause when no eligible unread note is available.

## Release readiness

The current Android release build is for local testing and is signed with the Android debug key.
Configure a private release keystore and a unique application ID before distributing the app.
