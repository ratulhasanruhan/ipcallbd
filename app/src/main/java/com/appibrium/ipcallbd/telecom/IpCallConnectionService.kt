package com.appibrium.ipcallbd.telecom

import android.net.Uri
import android.os.Build
import android.telecom.Connection
import android.telecom.ConnectionRequest
import android.telecom.ConnectionService
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import androidx.annotation.RequiresApi

@RequiresApi(Build.VERSION_CODES.O)
class IpCallConnectionService : ConnectionService() {

    override fun onCreateIncomingConnection(
        handle: PhoneAccountHandle?, request: ConnectionRequest?
    ): Connection = build(request, incoming = true)

    override fun onCreateOutgoingConnection(
        handle: PhoneAccountHandle?, request: ConnectionRequest?
    ): Connection = build(request, incoming = false)

    private fun build(request: ConnectionRequest?, incoming: Boolean): Connection {
        val number = request?.address?.schemeSpecificPart
            ?: request?.extras?.getString(TelecomManager.EXTRA_INCOMING_CALL_ADDRESS)
            ?: ""
        val name = request?.extras?.getString(EXTRA_CALLER_NAME)
        return IpCallConnection().apply {
            setAddress(Uri.fromParts("sip", number, null), TelecomManager.PRESENTATION_ALLOWED)
            setCallerDisplayName(name ?: number, TelecomManager.PRESENTATION_ALLOWED)
            if (incoming) setRinging() else setDialing()
            TelecomBridge.attach(this)
        }
    }

    companion object {
        const val EXTRA_CALLER_NAME = "com.appibrium.ipcallbd.CALLER_NAME"
    }
}
