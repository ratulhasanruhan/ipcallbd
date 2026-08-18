package com.appibrium.ipcallbd.telecom

import android.net.Uri
import android.os.Build
import android.telecom.Connection
import android.telecom.ConnectionRequest
import android.telecom.ConnectionService
import android.telecom.DisconnectCause
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import androidx.annotation.RequiresApi
import com.appibrium.ipcallbd.IpCallApp
import com.appibrium.ipcallbd.call.CallNotifications

@RequiresApi(Build.VERSION_CODES.O)
class IpCallConnectionService : ConnectionService() {

    override fun onCreateIncomingConnection(
        handle: PhoneAccountHandle?, request: ConnectionRequest?
    ): Connection = build(request, incoming = true)

    override fun onCreateOutgoingConnection(
        handle: PhoneAccountHandle?, request: ConnectionRequest?
    ): Connection = build(request, incoming = false)

    /**
     * Telecom refused the call — most often because another call already owns the
     * audio, or the phone account was disabled. The SIP dialogue is still ringing
     * either way, so fall back to presenting it ourselves rather than letting it
     * ring invisibly until it times out.
     */
    override fun onCreateIncomingConnectionFailed(
        handle: PhoneAccountHandle?, request: ConnectionRequest?
    ) {
        val (number, name) = describe(request)
        CallNotifications.showIncoming(this, number, name)
    }

    override fun onCreateOutgoingConnectionFailed(
        handle: PhoneAccountHandle?, request: ConnectionRequest?
    ) {
        // Nothing was dialled, so there is nothing to tear down — but the caller
        // is waiting on a call that will never start.
        IpCallApp.instance.container.sip.hangup()
    }

    private fun build(request: ConnectionRequest?, incoming: Boolean): Connection {
        val (number, name) = describe(request)

        // The INVITE goes out before a connection is handed back, so that a stack
        // which cannot send one is reported as a failed connection.
        //
        // It must not be reported by building a connection and disconnecting it
        // here: a Connection destroyed before Telecom has taken delivery of it
        // leaves the call wedged in CONNECTING inside system_server, where it
        // survives even an app reinstall — and while it sits there Telecom
        // silently refuses every later call on this phone account, so one failed
        // dial would take out incoming calls too.
        if (!incoming && !IpCallApp.instance.container.sip.call(number)) {
            return Connection.createFailedConnection(DisconnectCause(DisconnectCause.ERROR))
        }

        return IpCallConnection(number, name).apply {
            setAddress(Uri.fromParts("sip", number, null), TelecomManager.PRESENTATION_ALLOWED)
            setCallerDisplayName(name ?: number, TelecomManager.PRESENTATION_ALLOWED)
            TelecomBridge.attach(this)
            if (incoming) setRinging() else setDialing()
        }
    }

    private fun describe(request: ConnectionRequest?): Pair<String, String?> {
        val number = request?.address?.schemeSpecificPart
            ?: request?.extras?.getString(TelecomManager.EXTRA_INCOMING_CALL_ADDRESS)
            ?: ""
        return number to request?.extras?.getString(EXTRA_CALLER_NAME)
    }

    companion object {
        const val EXTRA_CALLER_NAME = "com.appibrium.ipcallbd.CALLER_NAME"
    }
}
