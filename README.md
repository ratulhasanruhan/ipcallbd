# IP CALL BD — Android softphone

Native Android SIP client (Kotlin + Jetpack Compose) built from the approved design.
Package `com.appibrium.ipcallbd`, minSdk 24, targetSdk 34.

## Getting started

```bash
cp local.defaults.properties.example local.defaults.properties   # fill in dev credentials
./gradlew :app:assembleDebug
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

## Device-level integration

- **Self-managed ConnectionService** (`telecom/`) — the system owns audio focus and Bluetooth routing, and renders the call on the lock screen. Registered at app start via `PhoneAccountRegistrar`.
- **Foreground service** (`sip/SipService`) with `phoneCall|microphone` types keeps the registration alive; `START_STICKY` + `BootReceiver` restore it after reboot.
- **Battery exemption** — required on most OEM builds (Xiaomi, Oppo, Vivo, Samsung) or Doze kills the registration refresh. Some OEMs additionally need a manual "Autostart" toggle; consider adding a vendor-specific hint screen.
- **FCM wake** — `push/IpCallFirebaseService` handles a data-only high-priority push. Add `app/google-services.json` and enable the `google-services` plugin in `app/build.gradle.kts`, then agree the payload contract with the PBX team.

## Before release

1. Move SIP credentials out of plain DataStore into EncryptedSharedPreferences / Keystore.
2. Switch the default transport to TLS + WSS; UDP 5060 is fine for lab testing only.
3. Add the CDR API client once the PortaSwitch docs land (a `data/remote/` package).
4. Add call-quality telemetry (MOS, jitter) from `Call.audioStats`.
5. Test on an OEM device with aggressive battery management, screen off, over mobile data.

## Known gaps

- No push token registration to the PBX gateway yet (TODO in `IpCallFirebaseService`).
- Multi-account (UDP + WSS simultaneously) is modelled but the UI exposes one account.
- No video; `PhoneAccount` is audio-only by design.
