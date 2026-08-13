package com.appibrium.ipcallbd.sip

/**
 * What the bundled SIP stack can actually do.
 *
 * `org.linphone:linphone-sdk-android:5.3.110` is built **without WebSocket
 * transport**. This is not a Core setting that was left switched off — the
 * capability is absent from the shipped native libraries. Verified against the
 * AAR:
 *
 * - `TransportType` declares only `Udp`, `Tcp`, `Tls`, `Dtls` — there is no
 *   `Ws`/`Wss` constant, and `Transports` exposes only udp/tcp/tls/dtls ports.
 * - `liblinphone.so` contains `belle_sip_udp_listening_point_new`,
 *   `belle_sip_stream_listening_point_new` (TCP) and
 *   `belle_sip_tls_listening_point_new`, but no websocket listening point.
 * - The string "websocket" appears zero times in any `.so` in the AAR.
 *
 * So a WSS account can never register with this dependency, no matter how the
 * address is spelled. Selecting it would just hang until the sign-in timeout.
 *
 * To actually support WSS (extension 99991 on talk.ipcall.bd), the SDK has to be
 * replaced with a build that includes the transport — linphone-sdk compiled from
 * source with websocket support, or a different SIP stack. Once that is in place,
 * flip [WSS_SUPPORTED] to true and re-check the mapping in
 * [SipEngine.register]; nothing else in the app assumes WSS is missing.
 */
object SipCapabilities {

    const val WSS_SUPPORTED = false

    const val WSS_UNSUPPORTED_REASON =
        "This build's SIP stack has no WebSocket transport, so a WSS account cannot register. " +
            "Use UDP, or ship a liblinphone build with websocket support."
}
