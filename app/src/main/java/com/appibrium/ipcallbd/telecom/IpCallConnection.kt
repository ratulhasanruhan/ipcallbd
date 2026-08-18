package com.appibrium.ipcallbd.telecom

import android.os.Build
import android.telecom.CallAudioState
import android.telecom.Connection
import android.telecom.DisconnectCause
import androidx.annotation.RequiresApi
import com.appibrium.ipcallbd.IpCallApp
import com.appibrium.ipcallbd.call.CallNotifications

/**
 * One system-level connection per SIP call. The system uses this to own audio
 * focus, route Bluetooth/speaker and show the call on the lock screen.
 */
@RequiresApi(Build.VERSION_CODES.O)
class IpCallConnection(
    private val number: String,
    private val callerName: String?,
) : Connection() {

    private val engine get() = IpCallApp.instance.container.sip
    private val context get() = IpCallApp.instance

    init {
        connectionProperties = PROPERTY_SELF_MANAGED
        audioModeIsVoip = true
        connectionCapabilities = CAPABILITY_HOLD or CAPABILITY_SUPPORT_HOLD or CAPABILITY_MUTE
    }

    // Answer/reject/hangup only drive the SIP side. The connection is promoted to
    // active by TelecomBridge.reportCallActive and torn down by
    // TelecomBridge.reportCallEnded, both fired from SipEngine's call callbacks —
    // so the system state always follows the real SIP dialogue rather than
    // optimistically assuming the request succeeded.

    /**
     * A self-managed connection draws nothing by itself — the system hands the
     * call back to the app to present. This is the point at which our incoming
     * call UI is allowed to come up, so it is where the full-screen notification
     * is posted rather than at report time.
     */
    override fun onShowIncomingCallUi() {
        CallNotifications.showIncoming(context, number, callerName)
    }

    /** "Silence ringer" from the system UI or a Bluetooth headset. */
    override fun onSilence() {
        engine.stopRinging()
    }

    override fun onAnswer() {
        CallNotifications.clearIncoming(context)
        engine.answer()
    }

    override fun onReject() {
        CallNotifications.clearIncoming(context)
        engine.decline()
        finish(DisconnectCause.REJECTED)
    }

    override fun onDisconnect() {
        engine.hangup()
        finish(DisconnectCause.LOCAL)
    }

    /** Tears the connection down and drops the bridge's reference to it. */
    private fun finish(cause: Int) {
        setDisconnected(DisconnectCause(cause))
        destroy()
        TelecomBridge.detach(this)
    }

    override fun onHold() {
        engine.setHold(true)
        setOnHold()
    }

    override fun onUnhold() {
        engine.setHold(false)
        setActive()
    }

    override fun onPlayDtmfTone(c: Char) {
        engine.sendDtmf(c)
    }

    // Deprecated in API 34 in favour of onCallEndpointChanged, which does not exist
    // on the API 26 floor this app supports. Keep it until minSdk allows the switch.
    @Deprecated("Superseded by onCallEndpointChanged on API 34+")
    @Suppress("DEPRECATION")
    override fun onCallAudioStateChanged(state: CallAudioState) {
        engine.setSpeaker(state.route == CallAudioState.ROUTE_SPEAKER)
    }
}
