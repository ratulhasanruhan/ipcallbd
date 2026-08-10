package com.appibrium.ipcallbd.push

import com.appibrium.ipcallbd.sip.SipService
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * The PBX sends a data-only high-priority push when a call is inbound. That wakes
 * the app so the SIP stack can re-register in time to receive the INVITE.
 *
 * Payload contract (agree with the PortaSwitch/PBX team):
 *   { "type": "incoming_call", "caller": "8801XXXXXXXXX", "callee": "99992" }
 */
class IpCallFirebaseService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        // TODO: POST the token to the PBX push gateway together with the SIP contact URI.
    }

    override fun onMessageReceived(message: RemoteMessage) {
        when (message.data["type"]) {
            "incoming_call" -> SipService.start(this, SipService.ACTION_REFRESH)
            else -> SipService.start(this)
        }
    }
}
