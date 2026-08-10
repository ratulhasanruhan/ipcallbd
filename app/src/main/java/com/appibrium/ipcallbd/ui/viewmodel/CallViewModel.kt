package com.appibrium.ipcallbd.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.appibrium.ipcallbd.IpCallApp
import com.appibrium.ipcallbd.core.ActiveCall
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CallViewModel : ViewModel() {

    private val engine = IpCallApp.instance.container.sip

    val call: StateFlow<ActiveCall?> = engine.activeCall

    private val _elapsedSec = MutableStateFlow(0)
    val elapsedSec: StateFlow<Int> = _elapsedSec.asStateFlow()

    private val _keypadOpen = MutableStateFlow(false)
    val keypadOpen: StateFlow<Boolean> = _keypadOpen.asStateFlow()

    init {
        viewModelScope.launch {
            while (true) {
                delay(1000)
                val started = engine.activeCall.value?.startedAtMs ?: 0L
                _elapsedSec.value = if (started == 0L) 0 else ((System.currentTimeMillis() - started) / 1000).toInt()
            }
        }
    }

    fun answer() = engine.answer()
    fun decline() = engine.decline()
    fun hangup() = engine.hangup()
    fun toggleMute() = engine.setMuted(!(call.value?.muted ?: false))
    fun toggleSpeaker() = engine.setSpeaker(!(call.value?.speakerOn ?: false))
    fun toggleHold() = engine.setHold(!(call.value?.onHold ?: false))
    fun toggleKeypad() { _keypadOpen.value = !_keypadOpen.value }
    fun dtmf(c: Char) = engine.sendDtmf(c)

    companion object {
        fun formatDuration(sec: Int): String {
            val m = sec / 60
            val s = sec % 60
            return (if (m < 10) "0" else "") + m + ":" + (if (s < 10) "0" else "") + s
        }
    }
}
