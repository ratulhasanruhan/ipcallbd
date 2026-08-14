# IP CALL BD — Android softphone

Native Android SIP client (Kotlin + Jetpack Compose) built from the approved design.
Package `com.appibrium.ipcallbd`, minSdk 24, targetSdk 34.

## Getting started

```bash
cp local.defaults.properties.example local.defaults.properties   # fill in dev credentials
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest                                 # JVM unit tests
```

Open in Android Studio Ladybug or newer. JDK 17.

## PBX

| Setting | Value |
| --- | --- |
| Domain / realm | talk.ipcall.bd |
| UDP | port 5060, transport UDP |
| WSS | wss://talk.ipcall.bd/ws |
| Outbound proxy | not required |
| Media | SRTP preferred, not mandatory |
| STUN/TURN | optional, wire via `SipAccount.stunServer` |

Test extensions are in `local.defaults.properties` (gitignored) — never commit them.

## Architecture

```
core/        SipAccount, ActiveCall, CallState — pure Kotlin models
data/        Room (call_log), DataStore (account), ContactsContract reader, AppContainer (manual DI)
sip/         SipEngine (liblinphone Core), SipService (foreground registration), BootReceiver
telecom/     Self-managed ConnectionService: system call UI, audio focus, lock-screen presentation
push/        FCM data-message wake so the stack re-registers before the INVITE arrives
call/        IncomingCallActivity (over keyguard) + InCallActivity
ui/          Compose theme (dark + light) and the seven screens
util/        Battery optimization exemption, runtime permission list
```

Screen map — design file to code:

| Design | Code |
| --- | --- |
| Login | `ui/screens/LoginScreen.kt` |
| Dialpad | `ui/screens/DialpadTab.kt` |
| Recents | `ui/screens/RecentsTab.kt` |
| Contacts | `ui/screens/ContactsTab.kt` |
| Incoming (lock screen) | `ui/screens/IncomingCallScreen.kt` + `call/IncomingCallActivity.kt` |
| In-call | `ui/screens/InCallScreen.kt` |
| Battery dialog | `ui/screens/BatteryOptimizationGate.kt` |
| _(not in the design)_ | `ui/screens/SettingsScreen.kt` |

`SettingsScreen` and the top app bar that reaches it are additions, not part of the approved seven.
They exist because sign-out and the theme toggle had no entry point at all. Check both against the
design file before release — the dialpad keys are still 84dp, but the top bar does take height from
the number display above them.

## Device-level integration

- **Self-managed ConnectionService** (`telecom/`) — the system owns audio focus and Bluetooth routing, and renders the call on the lock screen. Registered at app start via `PhoneAccountRegistrar`.

  Both directions go through Telecom. Inbound: `SipEngine` → `TelecomBridge.reportIncomingCall` → `addNewIncomingCall`. Outbound: `MainViewModel.call` → `TelecomBridge.placeOutgoingCall` → `TelecomManager.placeCall`, and the INVITE is only sent from `onCreateOutgoingConnection`, once the system has accepted the connection. The connection is promoted to active and torn down by `SipEngine`'s `onCallConnected` / `onCallEnded` callbacks, so system state always follows the real SIP dialogue.

  Because `placeCall` uses our own self-managed `PhoneAccountHandle`, `MANAGE_OWN_CALLS` is the only Telecom permission needed — the app deliberately does not declare `CALL_PHONE` or `READ_PHONE_STATE`.
- **Foreground service** (`sip/SipService`) keeps the registration alive; `START_STICKY` + `BootReceiver` restore it after reboot. It enters the foreground as `phoneCall` only, and adds `microphone` just for the duration of a call: `microphone` is a while-in-use type that API 30+ refuses to grant to a background start, which is exactly what `BOOT_COMPLETED` and an FCM wake are.
- **Battery exemption** — required on most OEM builds (Xiaomi, Oppo, Vivo, Samsung) or Doze kills the registration refresh. Some OEMs additionally need a manual "Autostart" toggle; consider adding a vendor-specific hint screen.
- **FCM wake** — `push/IpCallFirebaseService` handles a data-only high-priority push. Add `app/google-services.json` and enable the `google-services` plugin in `app/build.gradle.kts`, then agree the payload contract with the PBX team.

## Before release

1. Switch the default transport to TLS; UDP 5060 is fine for lab testing only.
2. Add the CDR API client once the PortaSwitch docs land (a `data/remote/` package).
3. Add call-quality telemetry (MOS, jitter) from `Call.audioStats`.
4. Test on an OEM device with aggressive battery management, screen off, over mobile data.
5. Ship via `./gradlew :app:bundleRelease`. The release APK is limited to `arm64-v8a` +
   `armeabi-v7a`, but a bundle splits per-ABI properly; debug keeps every ABI so x86_64
   emulators still work.
6. Set up release signing — there is no `signingConfig`, so `assembleRelease` is unsigned.

### Credential storage

The SIP password is encrypted against the Android Keystore via `SecureCredentialStore`
(`EncryptedSharedPreferences`); everything else about the account sits in plain DataStore, which is
fine — an extension number and a domain are not secrets. A password written by an older build is
lifted out of DataStore at startup by `AccountRepository.migrateLegacyPassword`.

If the master key is ever unusable — a device-to-device restore copies the encrypted file but not
the hardware key — the store is discarded and rebuilt, and the user signs in again. That is
deliberate: the alternative is throwing on every launch.

## Known gaps

- **WSS cannot work with the current SIP dependency.** This is a missing capability, not a setting left switched off. `org.linphone:linphone-sdk-android:5.3.110` is built without WebSocket transport, verified against the AAR: `TransportType` declares only `Udp`/`Tcp`/`Tls`/`Dtls`; `liblinphone.so` has udp, stream (TCP) and tls listening points but no websocket one; and the string "websocket" appears zero times in any `.so` it ships. So extension 99991 cannot register no matter how the address is spelled.

  The transport is therefore disabled in the UI and rejected up front by `SipEngine.register`, rather than hanging until the sign-in timeout and looking like a network fault. Supporting it means replacing the SDK with a build that includes the transport, then flipping `SipCapabilities.WSS_SUPPORTED`. UDP/TCP/TLS all map correctly and are supported by the binary.
- No push token registration to the PBX gateway yet (TODO in `IpCallFirebaseService`).
- Multi-account (UDP + WSS simultaneously) is modelled but the UI exposes one account.
- Test coverage is JVM-only and limited to pure logic (proxy/identity strings, contact initials, dialpad
  formatting). The call state machine and the Telecom bridge have none, and both need instrumented tests.
- No video; `PhoneAccount` is audio-only by design.
