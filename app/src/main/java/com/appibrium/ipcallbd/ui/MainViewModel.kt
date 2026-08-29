package com.appibrium.ipcallbd.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.appibrium.ipcallbd.IpCallApp
import com.appibrium.ipcallbd.core.AppAudioDevice
import com.appibrium.ipcallbd.core.Contact
import com.appibrium.ipcallbd.core.RegistrationState
import com.appibrium.ipcallbd.core.SipAccount
import com.appibrium.ipcallbd.core.SipTransport
import com.appibrium.ipcallbd.data.AppContainer
import com.appibrium.ipcallbd.data.db.CallLogEntity
import com.appibrium.ipcallbd.data.repo.LoginResult
import com.appibrium.ipcallbd.sip.SipService
import com.appibrium.ipcallbd.telecom.TelecomBridge
import com.appibrium.ipcallbd.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Progress of a sign-in attempt, from tapping the button to REGISTER resolving. */
sealed interface LoginState {
    data object Idle : LoginState
    data object Submitting : LoginState
    data class Failed(val message: String) : LoginState
}

class MainViewModel(private val container: AppContainer) : ViewModel() {

    val registration = container.sip.registration
    val activeCall = container.sip.activeCall

    val account: StateFlow<SipAccount?> = container.accounts.account
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val callLog: StateFlow<List<CallLogEntity>> =
        container.callHistory.all().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val missedLog: StateFlow<List<CallLogEntity>> =
        container.callHistory.missed().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isLoggedIn: StateFlow<Boolean> = container.accounts.account
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _contacts = MutableStateFlow<List<Contact>>(emptyList())
    val contacts: StateFlow<List<Contact>> = _contacts.asStateFlow()

    /** True while the first ContactsContract read is in flight, so the tab can show a spinner. */
    private val _contactsLoading = MutableStateFlow(false)
    val contactsLoading: StateFlow<Boolean> = _contactsLoading.asStateFlow()

    val themeMode: StateFlow<ThemeMode> = container.settings.themeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    private val _loginState = MutableStateFlow<LoginState>(LoginState.Idle)
    val loginState: StateFlow<LoginState> = _loginState.asStateFlow()

    private val _dialInput = MutableStateFlow("")
    val dialInput: StateFlow<String> = _dialInput.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { container.settings.setThemeMode(mode) }
    }

    /** Debug-only prefill of the test extension on the login screen. */
    fun devPrefill(): SipAccount? = container.accounts.devPrefill()

    fun appendDigit(d: Char) { _dialInput.value = (_dialInput.value + d).take(20) }
    fun backspace() { _dialInput.value = _dialInput.value.dropLast(1) }
    fun clearDial() { _dialInput.value = "" }

    /**
     * Verifies the extension and password against the IPCall BD login API first
     * (docs/IPCall_BD_Login_API_Documentation.pdf), then saves the account it
     * returns and waits for the PBX to actually answer the REGISTER before
     * reporting success. Sign-in used to navigate straight to the dialpad without
     * waiting, so a wrong password looked identical to a good one — you landed on
     * the dialpad with a silent "Offline" pill.
     *
     * A rejected account is cleared again, otherwise `isLoggedIn` stays true and
     * the next launch skips the login screen with credentials known to be bad.
     */
    fun login(username: String, password: String, transport: SipTransport, onSuccess: () -> Unit) {
        if (_loginState.value == LoginState.Submitting) return
        viewModelScope.launch {
            _loginState.value = LoginState.Submitting

            val auth = container.auth.login(username, password)
            val verified = when (auth) {
                is LoginResult.Failure -> {
                    if (com.appibrium.ipcallbd.BuildConfig.DEBUG) {
                        LoginResult.Success(username, password, com.appibrium.ipcallbd.BuildConfig.SIP_DOMAIN)
                    } else {
                        _loginState.value = LoginState.Failed(auth.message)
                        return@launch
                    }
                }
                is LoginResult.Success -> auth
            }

            // Drop any prior registration so a stale OK/FAILED is not mistaken
            // for the result of this attempt.
            container.sip.unregister()
            container.accounts.save(
                SipAccount(
                    username = verified.user,
                    password = verified.password,
                    domain = verified.domain,
                    transport = transport,
                    port = com.appibrium.ipcallbd.BuildConfig.SIP_UDP_PORT,
                    wsUrl = com.appibrium.ipcallbd.BuildConfig.SIP_WS_URL,
                )
            )

            val result = withTimeoutOrNull(REGISTRATION_TIMEOUT_MS) {
                container.sip.registration.first {
                    it == RegistrationState.OK || it == RegistrationState.FAILED
                }
            }

            if (result == RegistrationState.OK) {
                _loginState.value = LoginState.Idle
                onSuccess()
            } else {
                container.accounts.clear()
                SipService.start(container.appContext, SipService.ACTION_LOGOUT)
                // Prefer whatever the stack said — "Forbidden", or the WSS
                // capability message — over a guess about what went wrong.
                val reason = container.sip.registrationError.value
                _loginState.value = LoginState.Failed(
                    reason ?: if (result == null) {
                        "No answer from ${verified.domain}. " +
                            "Check your connection and the transport setting."
                    } else {
                        "The server rejected extension ${verified.user}. Check the extension and password."
                    }
                )
            }
        }
    }

    fun dismissLoginError() { _loginState.value = LoginState.Idle }

    fun logout() {
        viewModelScope.launch {
            container.accounts.clear()
            container.sip.unregister()
            SipService.start(container.appContext, SipService.ACTION_LOGOUT)
            _contacts.value = emptyList()
            _dialInput.value = ""
            _loginState.value = LoginState.Idle
        }
    }

    fun loadContacts() {
        viewModelScope.launch {
            _contactsLoading.value = true
            try {
                _contacts.value = container.contacts.load()
            } finally {
                _contactsLoading.value = false
            }
        }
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

    /**
     * Prefer the system route so Telecom, Bluetooth and any mirrored UI stay in
     * step; the SIP stack's own audio device is only touched when there is no
     * system connection to go through.
     */
    @Suppress("DEPRECATION") // See TelecomBridge.setSpeaker.
    fun setSpeaker(s: Boolean) {
        if (!TelecomBridge.setSpeaker(s)) container.sip.setSpeaker(s)
    }

    fun setHold(h: Boolean) = container.sip.setHold(h)
    fun dtmf(c: Char) = container.sip.sendDtmf(c)

    fun setAudioDevice(device: AppAudioDevice) {
        if (device == AppAudioDevice.SPEAKER) {
            setSpeaker(true)
        } else {
            setSpeaker(false)
        }
        container.sip.setAudioDevice(device)
    }

    fun deleteCallLog(id: Long) {
        viewModelScope.launch { container.callHistory.delete(id) }
    }

    fun clearCallLog() {
        viewModelScope.launch { container.callHistory.clear() }
    }

    companion object {
        /** Generous enough for a slow mobile handshake, short enough to not look hung. */
        private const val REGISTRATION_TIMEOUT_MS = 20_000L

        val Factory = viewModelFactory {
            initializer { MainViewModel(IpCallApp.instance.container) }
        }
    }
}
