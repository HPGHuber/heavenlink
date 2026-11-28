# HEAVENLINK Preview 0.1

**Your universal audio connection.** An Android-first, local-first open-source companion for discovering Bluetooth devices, remembering preferred devices, opening Android's secure pairing UI, and controlling compatible active media sessions.

- **License:** GNU AGPL-3.0-or-later (see `LICENSE`)
- **Application ID:** `one.heavenlink.app`
- **Version:** `0.1.0` / versionCode `1`
- **Minimum Android:** 8.0 (API 26)
- **Target / compile SDK:** 35
- **JDK:** 17
- **Gradle:** 8.9

## What works in this preview

1. Requests the Bluetooth permissions appropriate to the Android version.
2. Lists bonded Bluetooth devices.
3. Starts classic Bluetooth discovery and lists devices that broadcast discoverable presence.
4. Saves favorite device addresses locally using Android SharedPreferences.
5. Opens Android Bluetooth settings for pairing, connection and route selection. Android remains the authority for secure pairing and audio routing.
6. Uses an optional `NotificationListenerService` to access media sessions after the user explicitly enables Notification Access. It sends play/pause, previous and next commands to the active media session.

## Explicit limitations

- This app does **not** invent a new radio protocol or replace Bluetooth.
- It does not silently pair with devices or force a Bluetooth audio route. Those operations are restricted by Android and remain in system UI.
- Media controls work only for apps exposing a controllable Android MediaSession and after Notification Access is granted.
- The current media-session selector uses the first active session; a later release should add an explicit source picker and session-change observer.
- Classic discovery does not guarantee visibility of every BLE-only device. BLE scanning, device capability profiles and manufacturer integrations are planned follow-ups.
- Seamless handover, Auracast broadcast control and synchronized multiroom are **not** claimed as implemented in 0.1.
- Favorites are local to this app installation; there is no account, cloud sync, analytics or advertising.

## Build locally

Install Android Studio (or Android SDK command-line tools), Android SDK Platform 35, Build Tools 35.x, JDK 17 and Gradle 8.9.

```bash
gradle --version
gradle :app:assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`

Install on a connected phone with USB debugging:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Or open the repository root in Android Studio and choose **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

## First-run test

1. Enable Bluetooth on the Android phone.
2. Launch HEAVENLINK and grant Nearby devices permission (and Location on Android 11 and older, where required for discovery).
3. Tap **Find devices**. Some devices must be put into pairing/discoverable mode.
4. Tap **System pairing** and complete pairing in Android settings.
5. Return to HEAVENLINK. The device should appear under Paired devices.
6. Star a device to save it as a favorite.
7. To control music, tap **Authorize** and enable HEAVENLINK under Android's Notification access settings. Start playback in a compatible music app, return to HEAVENLINK and use the media controls.

## GitHub Actions

Every push to `main` or `master` builds a debug APK and uploads it as the `heavenlink-preview-0.1-debug-apk` workflow artifact. This debug APK is for testing, not a signed Play Store release.

For a public beta, create a signed release APK/AAB using a protected upload key. Never commit keystore files or passwords. Publish release notes, known limitations and a SHA-256 checksum.

## Security and privacy

- Bluetooth permissions are requested at runtime and only used for device discovery / device metadata.
- Pairing is delegated to Android system settings.
- Media controls require the user to explicitly enable Notification Access. This is a powerful Android permission; explain it clearly to testers.
- No network permission is declared. The preview does not contact a server.
- Do not log Bluetooth addresses, notification contents or media metadata in production builds.

## Roadmap

- 0.1: discovery, bonded-device list, favorites, system pairing handoff, media-session transport controls.
- 0.2: explicit media-session picker, BLE scanning, device type/capability classification, persistent scan state and accessibility polish.
- 0.5: rules-based preferred-device recommendations and supported Android audio-route handoff.
- 1.0: interoperability tests with selected ULTRASONE and SHIFT hardware; Auracast support only where Android device and accessory APIs expose it.

## Contributing

Contributions are welcome under AGPL-3.0-or-later. Please include Android version, device model, reproduction steps and relevant sanitized logs in bug reports. Never attach personal notification contents or Bluetooth identifiers.
