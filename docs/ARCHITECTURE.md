# HEAVENLINK Preview 0.1 architecture

```text
Compose UI (MainActivity)
  ├── Permission coordinator (Android runtime permissions)
  ├── BluetoothManager / BluetoothAdapter
  │     ├── bondedDevices -> paired-device list
  │     ├── startDiscovery() -> ACTION_FOUND receiver
  │     └── Android Bluetooth Settings -> pairing / connect / route
  ├── Local preferences (SharedPreferences)
  │     └── favorite Bluetooth device addresses
  └── Media controls
        └── NotificationListenerService
              └── MediaSessionManager -> active MediaController
                    └── TransportControls (play/pause/previous/next)
```

## Trust boundaries

Android owns radio pairing, bonding, system audio routing and permission prompts. HEAVENLINK does not store link keys, impersonate accessories or bypass system authorization. The Notification Listener is opt-in and is used only to discover active media sessions and send user-requested transport commands.

## 0.1 components

- `MainActivity.kt`: permission request, classic discovery receiver, Compose screen, bonded-device display and media controls.
- `HeavenNotificationListener.kt`: opt-in Android notification listener and active media session access.
- `AndroidManifest.xml`: least-privilege Bluetooth declarations and listener service registration.

## Next architectural increments

1. Move Bluetooth discovery and state into a lifecycle-aware repository with `StateFlow`.
2. Add BLE scanning using `BluetoothLeScanner`, with service UUID filters and explicit scan lifecycle.
3. Add a user-selectable media-session list and `MediaController.Callback` updates.
4. Add a device capability model; never infer codecs or Auracast support solely from a device name.
5. Add route selection only through public Android APIs supported by the target OS; never promise universal programmatic switching.
