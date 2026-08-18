package com.appibrium.ipcallbd.telecom

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.telecom.CallAudioState
import android.telecom.Connection
import android.telecom.DisconnectCause
import android.telecom.TelecomManager
import com.appibrium.ipcallbd.call.CallNotifications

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

    /**
     * Switches the earpiece/speaker route. When Telecom owns the call the route
     * has to be changed through the connection, not by reaching into the SIP
     * stack: the system holds audio focus and will route Bluetooth and wired
     * headsets itself, and a change made behind its back leaves its idea of the
     * route — and anything mirroring it, like a watch or a car — stale.
     *
     * Returns false when there is no system connection, leaving the caller to
     * drive the SIP stack's own audio device directly.
     */
    // Deprecated in API 34 in favour of requestCallEndpointChange, which does not
    // exist on the API 26 floor this app supports — the same trade-off already
    // made for onCallAudioStateChanged in IpCallConnection.
    @Deprecated("Superseded by requestCallEndpointChange on API 34+")
    @Suppress("DEPRECATION")
    fun setSpeaker(on: Boolean): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val c = connection ?: return false
        c.setAudioRoute(
            if (on) CallAudioState.ROUTE_SPEAKER else CallAudioState.ROUTE_EARPIECE
        )
        return true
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

    /**
     * The pre-26 path, and the escape hatch when Telecom will not take the call.
     * Goes through a full-screen-intent notification rather than a bare
     * `startActivity`, which the background activity-start rules drop from
     * Android 10 up — and this always runs from the SIP service, in the
     * background, by definition.
     */
    private fun showFullScreen(context: Context, number: String, name: String?) {
        CallNotifications.showIncoming(context, number, name)
    }
}
