# Handoff — what is done and what is next

## Done in this scaffold
- Gradle 8.12 / AGP 8.5.2 / Kotlin 2.0.20 build with a version catalog and a committed wrapper.
- Manifest with the permission and component set for device-level calling.
- liblinphone-backed SipEngine: registration (UDP/TCP/TLS), call control, mute/hold/speaker/DTMF, SRTP.
- Self-managed ConnectionService with lock-screen presentation and a full-screen fallback activity;
  incoming *and* outgoing calls are reported to Telecom.
- Foreground service + boot receiver keeping registration alive; FCM wake hook.
- Room call history, DataStore account store, device contacts reader.
- All seven screens in Compose, dark and light themes from the design palette.

## Fixed after the first scaffold pass
These were all latent in the initial commit and are worth knowing about before trusting the rest:
- The module did not compile: `LocalCallColors` was referenced by a second, unreachable copy of the
  dialpad/recents/contacts screens that was never written; `ThemeMode` was declared twice; the
  `lifecycle-runtime-compose` dependency backing `collectAsStateWithLifecycle` was missing; there was
  no Gradle wrapper. The duplicate screens, `DialerViewModel`, `CallViewModel` and `components/Common.kt`
  were deleted — `HomeScreen` and the README screen map both point at the `*Tab` files.
- Every call was written to the call log up to three times: `End`, `Released` and `Error` shared one
  branch, and liblinphone fires `End`→`Released` for a normal hangup. Only `Released` is handled now.
- Outgoing calls bypassed TelecomManager entirely, against the project rule. They now go
  `placeCall` → `onCreateOutgoingConnection` → INVITE.
- The registration foreground service claimed the `microphone` service type at all times, which API 30+
  refuses for a background start — i.e. it would have died on exactly the boot and FCM-wake paths it
  exists to serve. The mic type is now claimed only while a call is up.
- `RECORD_AUDIO` was never requested. `util/Permissions.kt` existed but had no caller, so calls would
  have been silent both ways; `ui/screens/RuntimePermissionGate.kt` now asks on first home-screen composition.
- `@mipmap/ic_launcher` only existed in `mipmap-anydpi-v26`, so it had no matching configuration on the
  minSdk 24/25 devices the project targets.

## Next, in order
1. `local.defaults.properties` + first run against talk.ipcall.bd on UDP; confirm 200 OK on REGISTER.
2. Verify inbound INVITE lands with the app backgrounded and the screen off.
3. WSS transport pass — liblinphone needs the ws transport enabled in the Core config.
4. FCM: add google-services.json, enable the plugin, POST the token to the PBX gateway.
5. CDR API client — the documentation is published in the PBX Portal; pull it and add `data/remote/`.
6. OEM battery-management pass (Xiaomi/Oppo/Vivo autostart).
7. Instrumented tests for the call state machine; unit tests for CallLog mapping.
8. Settings screen — nothing currently calls `MainViewModel.logout()`, and `themeMode` is held in memory
   with no control bound to it and no persistence.

## Things to decide with the PBX team
- Push payload shape and the token registration endpoint.
- Whether both extensions (99992 UDP, 99991 WSS) must be registered simultaneously. Only one account
  is registered at a time today, and only the UDP one works — see the WSS gap in the README.
- Which STUN/TURN servers to use for NAT traversal on mobile data. The PBX does not require them, and
  `SipAccount.stunServer` / `iceEnabled` are wired through to the liblinphone NAT policy but unset.

Credentials for both test extensions live in `local.defaults.properties`, which is gitignored.
Copy `local.defaults.properties.example` and ask the PBX team for the passwords — they are not in git.
