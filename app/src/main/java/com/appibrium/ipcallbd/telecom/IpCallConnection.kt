package com.appibrium.ipcallbd.telecom

import android.os.Build
import android.telecom.CallAudioState
import android.telecom.Connection
import android.telecom.DisconnectCause
import androidx.annotation.RequiresApi
import com.appibrium.ipcallbd.IpCallApp

/**
 * One system-level connection per SIP call. The system uses this to own audio
 * focus, route Bluetooth/speaker and show the call on the lock screen.
 */
@RequiresApi(Build.VERSION_CODES.O)
class IpCallConnection : Connection() {

    private val engine get() = IpCallApp.instance.container.sip

    init {
        connectionProperties = PROPERTY_SELF_MANAGED
        audioModeIsVoip = true
        connectionCapabilities = CAPABILITY_HOLD or CAPABILITY_SUPPORT_HOLD or CAPABILITY_MUTE
    }

    override fun onAnswer() {
        engine.answer()
        setActive()
    }

    override fun onReject() {
        engine.decline()
        setDisconnected(DisconnectCause(DisconnectCause.REJECTED))
        destroy()
    }

    override fun onDisconnect() {
        engine.hangup()
        setDisconnected(DisconnectCause(DisconnectCause.LOCAL))
        destroy()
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

    override fun onCallAudioStateChanged(state: CallAudioState) {
        engine.setSpeaker(state.route == CallAudioState.ROUTE_SPEAKER)
    }
}
