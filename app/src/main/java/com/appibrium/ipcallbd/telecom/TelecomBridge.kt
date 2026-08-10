package com.appibrium.ipcallbd.telecom

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.Connection
import android.telecom.DisconnectCause
import android.telecom.TelecomManager
import com.appibrium.ipcallbd.call.IncomingCallActivity

/**
 * Glue between the SIP engine and the system Telecom stack.
 *
 * On API 26+ every call is reported to TelecomManager as a self-managed call, so
 * the system owns audio focus and the lock-screen presentation. On API 24/25 we
 * fall back to our own full-screen intent activity.
 */
object TelecomBridge {

    private var connection: Connection? = null

    fun attach(c: Connection) { connection = c }

    fun detach(c: Connection) { if (connection === c) connection = null }

    fun reportIncomingCall(context: Context, number: String, name: String?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val telecom = context.getSystemService(TelecomManager::class.java)
            val extras = Bundle().apply {
                putParcelable(TelecomManager.EXTRA_INCOMING_CALL_ADDRESS, Uri.fromParts("sip", number, null))
                putString(IpCallConnectionService.EXTRA_CALLER_NAME, name)
            }
            runCatching { telecom?.addNewIncomingCall(PhoneAccountRegistrar.handle(context), extras) }
                .onFailure { showFullScreen(context, number, name) }
        } else {
            showFullScreen(context, number, name)
        }
    }

    /**
     * Places an outgoing call through Telecom so the system owns audio focus and
     * renders it as a real call. The INVITE itself is sent from
     * [IpCallConnectionService.onCreateOutgoingConnection], once the system has
     * accepted the connection.
     *
     * Returns false when Telecom refused (or is unavailable pre-API 26); the
     * caller must then dial through SipEngine directly.
     */
    fun placeOutgoingCall(context: Context, number: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val telecom = context.getSystemService(TelecomManager::class.java) ?: return false
        val extras = Bundle().apply {
            putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, PhoneAccountRegistrar.handle(context))
        }
        return runCatching { telecom.placeCall(Uri.fromParts("sip", number, null), extras) }.isSuccess
    }

    /** The SIP dialogue is up — promote the system connection out of dialing/ringing. */
    fun reportCallActive() {
        connection?.setActive()
    }

    fun reportCallEnded() {
        // Telecom logs a warning and leaks the call in the UI if a connection is
        // destroyed without a disconnect cause first.
        connection?.apply {
            setDisconnected(DisconnectCause(DisconnectCause.REMOTE))
            destroy()
        }
        connection = null
    }

    private fun showFullScreen(context: Context, number: String, name: String?) {
        val intent = Intent(context, IncomingCallActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(IncomingCallActivity.EXTRA_NUMBER, number)
            putExtra(IncomingCallActivity.EXTRA_NAME, name)
        }
        context.startActivity(intent)
    }
}
