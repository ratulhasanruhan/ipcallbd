package com.appibrium.ipcallbd.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.appibrium.ipcallbd.IpCallApp
import com.appibrium.ipcallbd.core.RegistrationState
import com.appibrium.ipcallbd.core.SipAccount
import com.appibrium.ipcallbd.core.SipTransport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LoginUiState(
    val username: String = "",
    val password: String = "",
    val transport: SipTransport = SipTransport.UDP,
    val passwordVisible: Boolean = false,
    val submitting: Boolean = false,
    val error: String? = null,
)

class LoginViewModel : ViewModel() {

    private val container = IpCallApp.instance.container

    private val _ui = MutableStateFlow(
        container.accounts.devPrefill()?.let {
            LoginUiState(username = it.username, password = it.password, transport = it.transport)
        } ?: LoginUiState()
    )
    val ui: StateFlow<LoginUiState> = _ui.asStateFlow()

    val registration: StateFlow<RegistrationState> = container.sip.registration

    fun onUsername(value: String) { _ui.value = _ui.value.copy(username = value, error = null) }
    fun onPassword(value: String) { _ui.value = _ui.value.copy(password = value, error = null) }
    fun onTransport(value: SipTransport) { _ui.value = _ui.value.copy(transport = value) }
    fun togglePasswordVisible() { _ui.value = _ui.value.copy(passwordVisible = !_ui.value.passwordVisible) }

    fun signIn(onDone: () -> Unit) {
        val state = _ui.value
        if (state.username.isBlank() || state.password.isBlank()) {
            _ui.value = state.copy(error = "Enter your extension and password")
            return
        }
        _ui.value = state.copy(submitting = true)
        viewModelScope.launch {
            container.accounts.save(
                SipAccount(
                    username = state.username.trim(),
                    password = state.password,
                    domain = com.appibrium.ipcallbd.BuildConfig.SIP_DOMAIN,
                    transport = state.transport,
                    port = com.appibrium.ipcallbd.BuildConfig.SIP_UDP_PORT,
                    wsUrl = com.appibrium.ipcallbd.BuildConfig.SIP_WS_URL,
                )
            )
            _ui.value = _ui.value.copy(submitting = false)
            onDone()
        }
    }
}
