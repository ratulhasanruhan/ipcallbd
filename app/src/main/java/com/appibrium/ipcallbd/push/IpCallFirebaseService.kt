package com.appibrium.ipcallbd.push

import com.appibrium.ipcallbd.IpCallApp
import com.appibrium.ipcallbd.sip.SipService
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * The PBX sends a data-only high-priority push when a call is inbound. That wakes
 * the app so the SIP stack can re-register in time to receive the INVITE — the
 * registration socket does not survive Doze on its own, so without this an
 * incoming call reaches a handset that has been asleep for a while and finds
 * nothing listening.
 *
 * Payload contract (agree with the PortaSwitch/PBX team):
 *   { "type": "incoming_call", "caller": "8801XXXXXXXXX", "callee": "99992",
 *     "call-id": "<optional SIP Call-ID>" }
 *
 * The token the PBX pushes to is the one liblinphone advertises in the REGISTER
 * Contact header as `pn-prid`, so no separate token upload is needed — see
 * [com.appibrium.ipcallbd.sip.SipEngine.setPushToken].
 */
class IpCallFirebaseService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        val engine = IpCallApp.instance.container.sip
        engine.setPushToken(token)
        // A token can rotate while the app is not running. Starting the service
        // brings the Core up so the new token actually reaches the registrar
        // instead of sitting in memory until the next launch.
        if (!engine.isRunning) SipService.start(this)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val callId = message.data["call-id"] ?: message.data["call_id"]
        when (message.data["type"]) {
            "incoming_call" -> SipService.start(this, SipService.ACTION_PUSH, callId)
            else -> SipService.start(this, SipService.ACTION_REFRESH)
        }
    }
}
