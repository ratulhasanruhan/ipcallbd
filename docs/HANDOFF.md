# Handoff — what is done and what is next

## Done in this scaffold
- Gradle 8.5 / AGP 8.5.2 / Kotlin 2.0.20 build with a version catalog.
- Manifest with the full permission and component set for device-level calling.
- liblinphone-backed SipEngine: registration (UDP + WSS), call control, mute/hold/speaker/DTMF, SRTP.
- Self-managed ConnectionService with lock-screen presentation and a full-screen fallback activity.
- Foreground service + boot receiver keeping registration alive; FCM wake hook.
- Room call history, DataStore account store, device contacts reader.
- All seven screens in Compose, dark and light themes from the design palette.

## Next, in order
1. `local.defaults.properties` + first run against talk.ipcall.bd on UDP; confirm 200 OK on REGISTER.
2. Verify inbound INVITE lands with the app backgrounded and the screen off.
3. WSS transport pass — liblinphone needs the ws transport enabled in the Core config.
4. FCM: add google-services.json, enable the plugin, POST the token to the PBX gateway.
5. CDR API client once PortaSwitch docs are available.
6. OEM battery-management pass (Xiaomi/Oppo/Vivo autostart).
7. Instrumented tests for the call state machine; unit tests for CallLog mapping.

## Things to decide with the PBX team
- Push payload shape and the token registration endpoint.
- Whether both extensions (99992 UDP, 99991 WSS) must be registered simultaneously.
- STUN/TURN servers for NAT traversal on mobile data.
