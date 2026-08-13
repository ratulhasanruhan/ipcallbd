package com.appibrium.ipcallbd.sip

import android.content.Context
import com.appibrium.ipcallbd.core.ActiveCall
import com.appibrium.ipcallbd.core.CallDirection
import com.appibrium.ipcallbd.core.CallState
import com.appibrium.ipcallbd.core.RegistrationState
import com.appibrium.ipcallbd.core.SipAccount
import com.appibrium.ipcallbd.core.SipTransport
import com.appibrium.ipcallbd.data.repo.CallHistoryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.linphone.core.Account
import org.linphone.core.AccountParams
import org.linphone.core.AudioDevice
import org.linphone.core.Call
import org.linphone.core.Core
import org.linphone.core.CoreListenerStub
import org.linphone.core.Factory
import org.linphone.core.MediaEncryption
import org.linphone.core.TransportType

/**
 * Owns the liblinphone Core: registration, call control, audio routing.
 * Single instance, created by AppContainer and driven by SipService.
 *
 * Transport mapping for talk.ipcall.bd:
 *   UDP  -> sip:talk.ipcall.bd:5060;transport=udp
 *   WSS  -> wss://talk.ipcall.bd/ws  (WebRTC-compatible signalling)
 */
class SipEngine(
    private val context: Context,
    private val history: CallHistoryRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var core: Core? = null
    private var currentCall: Call? = null
    private var callStartedAt = 0L

    private val _registration = MutableStateFlow(RegistrationState.NONE)
    val registration: StateFlow<RegistrationState> = _registration.asStateFlow()

    private val _activeCall = MutableStateFlow<ActiveCall?>(null)
    val activeCall: StateFlow<ActiveCall?> = _activeCall.asStateFlow()

    /** Why the last registration failed, when the stack gave a reason worth showing. */
    private val _registrationError = MutableStateFlow<String?>(null)
    val registrationError: StateFlow<String?> = _registrationError.asStateFlow()

    /** Set by SipService so the telecom layer can be told about new calls. */
    var onIncomingCall: ((remoteNumber: String, remoteName: String?) -> Unit)? = null
    var onCallConnected: (() -> Unit)? = null
    var onCallEnded: (() -> Unit)? = null

    /** StreamsRunning repeats on every renegotiation; only the first one is a "connected" edge. */
    private var reportedConnected = false

    private val listener = object : CoreListenerStub() {
        override fun onAccountRegistrationStateChanged(
            core: Core, account: Account, state: org.linphone.core.RegistrationState?, message: String
        ) {
            _registrationError.value = when (state) {
                org.linphone.core.RegistrationState.Failed -> message.ifBlank { null }
                else -> null
            }
            _registration.value = when (state) {
                org.linphone.core.RegistrationState.Ok -> RegistrationState.OK
                org.linphone.core.RegistrationState.Progress -> RegistrationState.PROGRESS
                org.linphone.core.RegistrationState.Failed -> RegistrationState.FAILED
                org.linphone.core.RegistrationState.Cleared -> RegistrationState.CLEARED
                else -> RegistrationState.NONE
            }
        }

        override fun onCallStateChanged(core: Core, call: Call, state: Call.State?, message: String) {
            currentCall = call
            val remote = call.remoteAddress
            val number = remote?.username.orEmpty()
            val name = remote?.displayName
            val incoming = call.dir == Call.Dir.Incoming

            when (state) {
                Call.State.IncomingReceived -> {
                    callStartedAt = System.currentTimeMillis()
                    publish(call, CallState.INCOMING)
                    onIncomingCall?.invoke(number, name)
                }
                Call.State.OutgoingInit, Call.State.OutgoingProgress, Call.State.OutgoingRinging ->
                    publish(call, CallState.OUTGOING)
                Call.State.Connected, Call.State.StreamsRunning -> {
                    if (callStartedAt == 0L) callStartedAt = System.currentTimeMillis()
                    publish(call, CallState.CONNECTED)
                    if (!reportedConnected) {
                        reportedConnected = true
                        onCallConnected?.invoke()
                    }
                }
                Call.State.Paused, Call.State.PausedByRemote -> publish(call, CallState.HELD)
                // End/Error are followed by Released for the same call — only the
                // terminal Released is handled, otherwise every call is logged twice.
                Call.State.Released -> {
                    val connected = call.duration > 0
                    val direction = when {
                        incoming && !connected -> CallDirection.MISSED
                        incoming -> CallDirection.INCOMING
                        else -> CallDirection.OUTGOING
                    }
                    val started = if (callStartedAt == 0L) System.currentTimeMillis() else callStartedAt
                    scope.launch { history.record(number, name, direction, started, call.duration) }
                    callStartedAt = 0L
                    reportedConnected = false
                    currentCall = null
                    _activeCall.value = null
                    onCallEnded?.invoke()
                }
                else -> Unit
            }
        }
    }

    fun start() {
        if (core != null) return
        @Suppress("DEPRECATION") // Replacement (Factory.loggingService) is 5.4+.
        Factory.instance().setDebugMode(false, "IPCALLBD")
        val created = Factory.instance().createCore(null, null, context)
        created.addListener(listener)
        created.isPushNotificationEnabled = true
        created.isKeepAliveEnabled = true
        created.mediaEncryption = MediaEncryption.SRTP
        created.isMediaEncryptionMandatory = false
        created.isEchoCancellationEnabled = true
        created.isAdaptiveRateControlEnabled = true
        created.start()
        core = created
    }

    fun stop() {
        core?.removeListener(listener)
        core?.stop()
        core = null
    }

    fun register(account: SipAccount) {
        // Fail fast and say why. Letting a WSS account through would sit in
        // PROGRESS until the sign-in timeout, which reads as a network problem
        // rather than a missing transport in the SDK build.
        if (account.transport == SipTransport.WSS && !SipCapabilities.WSS_SUPPORTED) {
            _registrationError.value = SipCapabilities.WSS_UNSUPPORTED_REASON
            _registration.value = RegistrationState.FAILED
            return
        }

        val core = core ?: return
        core.clearAccounts()
        core.clearAllAuthInfo()

        val auth = Factory.instance().createAuthInfo(
            account.username, null, account.password, null, null, account.domain
        )
        core.addAuthInfo(auth)

        val identity = Factory.instance().createAddress(account.identity)
        val params: AccountParams = core.createAccountParams()
        params.identityAddress = identity

        val proxy = Factory.instance().createAddress(
            if (account.transport == SipTransport.WSS) account.proxy else "sip:" + account.domain
        )
        if (account.transport != SipTransport.WSS) {
            proxy?.port = account.port
            proxy?.transport = when (account.transport) {
                SipTransport.TCP -> TransportType.Tcp
                SipTransport.TLS -> TransportType.Tls
                else -> TransportType.Udp
            }
        }
        params.serverAddress = proxy
        params.isRegisterEnabled = true
        params.isOutboundProxyEnabled = false
        params.expires = 300
        account.stunServer?.let { params.natPolicy = core.createNatPolicy().apply { stunServer = it; isStunEnabled = true; isIceEnabled = account.iceEnabled } }

        core.addAccount(core.createAccount(params))
        core.defaultAccount = core.accountList.firstOrNull()
        core.refreshRegisters()
    }

    fun unregister() {
        core?.clearAccounts()
        core?.clearAllAuthInfo()
        _registrationError.value = null
        _registration.value = RegistrationState.CLEARED
    }

    fun call(number: String) {
        val core = core ?: return
        val domain = core.defaultAccount?.params?.identityAddress?.domain ?: return
        val address = Factory.instance().createAddress("sip:" + number + "@" + domain) ?: return
        val params = core.createCallParams(null) ?: return
        params.mediaEncryption = MediaEncryption.SRTP
        core.inviteAddressWithParams(address, params)
    }

    fun answer() {
        val call = currentCall ?: core?.currentCall ?: return
        val params = core?.createCallParams(call)
        call.acceptWithParams(params)
    }

    fun hangup() {
        (currentCall ?: core?.currentCall)?.terminate() ?: core?.terminateAllCalls()
    }

    fun decline() {
        (currentCall ?: core?.currentCall)?.decline(org.linphone.core.Reason.Declined)
    }

    fun setMuted(muted: Boolean) {
        core?.isMicEnabled = !muted
        _activeCall.value = _activeCall.value?.copy(muted = muted)
    }

    fun setSpeaker(on: Boolean) {
        val core = core ?: return
        val type = if (on) AudioDevice.Type.Speaker else AudioDevice.Type.Earpiece
        core.audioDevices.firstOrNull { it.type == type && it.hasCapability(AudioDevice.Capabilities.CapabilityPlay) }
            ?.let { core.outputAudioDevice = it }
        _activeCall.value = _activeCall.value?.copy(speakerOn = on)
    }

    fun setHold(hold: Boolean) {
        val call = currentCall ?: return
        if (hold) call.pause() else call.resume()
    }

    fun sendDtmf(digit: Char) {
        currentCall?.sendDtmf(digit)
    }

    private fun publish(call: Call, state: CallState) {
        val remote = call.remoteAddress
        _activeCall.value = ActiveCall(
            callId = call.callLog?.callId ?: remote?.asStringUriOnly().orEmpty(),
            remoteNumber = remote?.username.orEmpty(),
            remoteName = remote?.displayName,
            state = state,
            direction = if (call.dir == Call.Dir.Incoming) CallDirection.INCOMING else CallDirection.OUTGOING,
            startedAtMs = callStartedAt,
            muted = core?.isMicEnabled == false,
            speakerOn = core?.outputAudioDevice?.type == AudioDevice.Type.Speaker,
            onHold = state == CallState.HELD,
            encrypted = call.currentParams?.mediaEncryption == MediaEncryption.SRTP,
        )
    }
}
