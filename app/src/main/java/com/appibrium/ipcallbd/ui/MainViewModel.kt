package com.appibrium.ipcallbd.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.appibrium.ipcallbd.IpCallApp
import com.appibrium.ipcallbd.core.Contact
import com.appibrium.ipcallbd.core.SipAccount
import com.appibrium.ipcallbd.core.SipTransport
import com.appibrium.ipcallbd.data.AppContainer
import com.appibrium.ipcallbd.data.db.CallLogEntity
import com.appibrium.ipcallbd.telecom.TelecomBridge
import com.appibrium.ipcallbd.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(private val container: AppContainer) : ViewModel() {

    val registration = container.sip.registration
    val activeCall = container.sip.activeCall

    val callLog: StateFlow<List<CallLogEntity>> =
        container.callHistory.all().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val missedLog: StateFlow<List<CallLogEntity>> =
        container.callHistory.missed().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isLoggedIn: StateFlow<Boolean> = container.accounts.account
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _contacts = MutableStateFlow<List<Contact>>(emptyList())
    val contacts: StateFlow<List<Contact>> = _contacts.asStateFlow()

    private val _themeMode = MutableStateFlow(ThemeMode.SYSTEM)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _dialInput = MutableStateFlow("")
    val dialInput: StateFlow<String> = _dialInput.asStateFlow()

    fun setThemeMode(mode: ThemeMode) { _themeMode.value = mode }

    /** Debug-only prefill of the test extension on the login screen. */
    fun devPrefill(): SipAccount? = container.accounts.devPrefill()

    fun appendDigit(d: Char) { _dialInput.value = (_dialInput.value + d).take(20) }
    fun backspace() { _dialInput.value = _dialInput.value.dropLast(1) }
    fun clearDial() { _dialInput.value = "" }

    fun login(username: String, password: String, transport: SipTransport) {
        viewModelScope.launch {
            container.accounts.save(
                SipAccount(
                    username = username,
                    password = password,
                    domain = com.appibrium.ipcallbd.BuildConfig.SIP_DOMAIN,
                    transport = transport,
                    port = com.appibrium.ipcallbd.BuildConfig.SIP_UDP_PORT,
                    wsUrl = com.appibrium.ipcallbd.BuildConfig.SIP_WS_URL,
                )
            )
        }
    }

    fun logout() {
        viewModelScope.launch {
            container.accounts.clear()
            container.sip.unregister()
        }
    }

    fun loadContacts() {
        viewModelScope.launch { _contacts.value = container.contacts.load() }
    }

    /**
     * Outgoing calls go through Telecom first so the system owns audio focus and
     * shows a real call; the INVITE is sent from IpCallConnectionService. Only if
     * Telecom refuses (API 24/25, or the phone account is disabled) do we dial the
     * SIP stack directly.
     */
    fun call(number: String) {
        val target = number.trim()
        if (target.isEmpty()) return
        if (!TelecomBridge.placeOutgoingCall(container.appContext, target)) {
            container.sip.call(target)
        }
    }

    fun answer() = container.sip.answer()
    fun decline() = container.sip.decline()
    fun hangup() = container.sip.hangup()
    fun setMuted(m: Boolean) = container.sip.setMuted(m)
    fun setSpeaker(s: Boolean) = container.sip.setSpeaker(s)
    fun setHold(h: Boolean) = container.sip.setHold(h)
    fun dtmf(c: Char) = container.sip.sendDtmf(c)

    companion object {
        val Factory = viewModelFactory {
            initializer { MainViewModel(IpCallApp.instance.container) }
        }
    }
}
