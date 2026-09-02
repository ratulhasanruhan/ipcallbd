package com.appibrium.ipcallbd.sip

import android.content.Context
import android.util.Log
import com.appibrium.ipcallbd.core.ActiveCall
import com.appibrium.ipcallbd.core.AppAudioDevice
import com.appibrium.ipcallbd.core.CallDirection
import com.appibrium.ipcallbd.core.CallQuality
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
    var onCallEnded: ((missed: Boolean, remoteNumber: String, remoteName: String?) -> Unit)? = null

    /**
     * FCM registration token, once Firebase has issued one. Held here because the
     * token usually arrives before the account does — [register] reads it back so
     * whichever lands second still produces a REGISTER carrying the pn- params.
     */
    private var pushToken: String? = null

    /** StreamsRunning repeats on every renegotiation; only the first one is a "connected" edge. */
    private var reportedConnected = false

    private val listener = object : CoreListenerStub() {
        override fun onAccountRegistrationStateChanged(
            core: Core, account: Account, state: org.linphone.core.RegistrationState?, message: String
        ) {
            // The stack's own logs are what setDebugMode(true, ...) turns on below;
            // this line is a stable, always-on summary of the one transition that
            // actually decides sign-in/offline status, independent of log level.
            Log.i(TAG, "REGISTER ${account.params.identityAddress?.asStringUriOnly()} -> $state ($message)")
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
                    onCallEnded?.invoke(direction == CallDirection.MISSED, number, name)
                }
                else -> Unit
            }
        }
    }

    /** True once [start] has built the Core, so callers can skip work that needs it. */
    val isRunning: Boolean get() = core != null

    fun start() {
        if (core != null) return
        // Debug builds get the full SIP message dump (tag "IPCALLBD") — useful for
        // chasing registration rejections like talk.ipcall.bd's 403s. Release
        // builds keep it off; the always-on Log.i in the registration listener
        // below still records the one line that matters (state + reason).
        @Suppress("DEPRECATION") // Replacement (Factory.loggingService) is 5.4+.
        Factory.instance().setDebugMode(com.appibrium.ipcallbd.BuildConfig.DEBUG, "IPCALLBD")
        val created = Factory.instance().createCore(null, null, context)
        created.addListener(listener)
        created.isPushNotificationEnabled = true
        created.isKeepAliveEnabled = true
        created.mediaEncryption = MediaEncryption.SRTP
        created.isMediaEncryptionMandatory = false
        created.isEchoCancellationEnabled = true
        created.isAdaptiveRateControlEnabled = true
        // A self-managed Telecom app gets no ringtone from the system — the system
        // only owns audio focus and the lock-screen slot, and expects the app to
        // ring. Letting the SIP stack do it keeps the ringtone tied to the actual
        // SIP dialogue, so it stops on CANCEL without any bookkeeping here.
        created.isNativeRingingEnabled = true
        created.isVibrationOnIncomingCallEnabled = true
        // Doze can stall the iterate loop; a slower background schedule is still
        // enough to answer an INVITE that a push woke us up for.
        created.isAutoIterateEnabled = true
        created.start()
        core = created
        applyPushConfig(created)
    }

    private var wsBridge: SipWsBridge? = null

    fun stop() {
        wsBridge?.close()
        wsBridge = null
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

        var wsBridgePort: Int? = null
        if (account.transport == SipTransport.WSS) {
            wsBridge?.close()
            val bridge = SipWsBridge(account.wsUrl ?: ("wss://" + account.domain + "/ws"))
            wsBridgePort = bridge.start()
            wsBridge = bridge
        }

        val auth = Factory.instance().createAuthInfo(
            account.username, null, account.password, null, null, account.domain
        )
        core.addAuthInfo(auth)

        val identity = Factory.instance().createAddress(account.identity)
        val params: AccountParams = core.createAccountParams()
        params.identityAddress = identity

        val proxy = if (account.transport == SipTransport.WSS && wsBridgePort != null) {
            Factory.instance().createAddress("sip:127.0.0.1:$wsBridgePort;transport=udp")
        } else {
            val serverAddr = Factory.instance().createAddress("sip:" + account.domain)
            serverAddr?.port = account.port
            serverAddr?.transport = when (account.transport) {
                SipTransport.TCP -> TransportType.Tcp
                SipTransport.TLS -> TransportType.Tls
                else -> TransportType.Udp
            }
            serverAddr
        }
        params.serverAddress = proxy
        params.isOutboundProxyEnabled = false
        params.isRegisterEnabled = true
        params.expires = 300
        // Let the PBX wake us through FCM. Without this the REGISTER carries no
        // pn- params, the server has no way to reach a dozing handset, and
        // incoming calls only arrive while the socket happens to still be alive.
        params.pushNotificationAllowed = true
        params.remotePushNotificationAllowed = true
        account.stunServer?.let { params.natPolicy = core.createNatPolicy().apply { stunServer = it; isStunEnabled = true; isIceEnabled = account.iceEnabled } }

        core.addAccount(core.createAccount(params))
        core.defaultAccount = core.accountList.firstOrNull()
        core.refreshRegisters()
    }

    /**
     * Hands the FCM registration token to the SIP stack, which folds it into the
     * Contact header of the next REGISTER as `pn-prid`. Safe to call before
     * [start]; the token is replayed once the Core exists.
     */
    fun setPushToken(token: String) {
        if (token == pushToken) return
        pushToken = token
        core?.let {
            applyPushConfig(it)
            it.refreshRegisters()
        }
    }

    /**
     * Wakes the stack for a push the PBX just sent. liblinphone re-establishes the
     * connection and waits for the INVITE that the push announced, rather than
     * assuming the socket survived Doze.
     */
    fun onPushReceived(callId: String?) {
        val core = core ?: return
        // Coming out of Doze the sockets are usually dead but the stack does not
        // know it yet. Bouncing reachability forces a fresh REGISTER instead of
        // waiting for the keepalive to notice.
        core.setNetworkReachable(false)
        core.setNetworkReachable(true)
        runCatching { core.processPushNotification(callId) }
    }

    private fun applyPushConfig(core: Core) {
        val token = pushToken ?: return
        core.pushNotificationConfig?.apply {
            provider = FCM_PROVIDER
            prid = token
            param = context.packageName
            remoteToken = token
        }
    }

    fun unregister() {
        wsBridge?.close()
        wsBridge = null
        core?.clearAccounts()
        core?.clearAllAuthInfo()
        _registrationError.value = null
        _registration.value = RegistrationState.CLEARED
    }

    /**
     * Sends the INVITE. Returns false when there is nothing to send it with — no
     * Core, or no registered account to derive the domain from. The caller has to
     * know: Telecom has already put a connection into DIALING by this point, and
     * an INVITE that was never sent produces no call state at all, so the
     * connection would sit there ringing out forever.
     */
    fun call(number: String): Boolean {
        val core = core ?: return false
        val domain = core.defaultAccount?.params?.identityAddress?.domain ?: return false
        val address = Factory.instance().createAddress("sip:" + number + "@" + domain) ?: return false
        val params = core.createCallParams(null) ?: return false
        params.mediaEncryption = MediaEncryption.SRTP
        return core.inviteAddressWithParams(address, params) != null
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

    /** Silences the ringtone without touching the call, for Telecom's "silence ringer". */
    fun stopRinging() {
        core?.stopRinging()
    }

    fun setMuted(muted: Boolean) {
        core?.isMicEnabled = !muted
        _activeCall.value = _activeCall.value?.copy(muted = muted)
    }

    fun setSpeaker(on: Boolean) {
        setAudioDevice(if (on) AppAudioDevice.SPEAKER else AppAudioDevice.EARPIECE)
    }

    fun setAudioDevice(device: AppAudioDevice) {
        val core = core ?: return
        val targetType = when (device) {
            AppAudioDevice.SPEAKER -> AudioDevice.Type.Speaker
            AppAudioDevice.BLUETOOTH -> AudioDevice.Type.Bluetooth
            AppAudioDevice.HEADSET -> AudioDevice.Type.Headset
            AppAudioDevice.EARPIECE -> AudioDevice.Type.Earpiece
        }
        val audioDevice = core.audioDevices.firstOrNull {
            it.type == targetType && it.hasCapability(AudioDevice.Capabilities.CapabilityPlay)
        } ?: core.audioDevices.firstOrNull { it.type == targetType }

        if (audioDevice != null) {
            core.outputAudioDevice = audioDevice
        }
        _activeCall.value = _activeCall.value?.copy(
            audioDevice = device,
            speakerOn = device == AppAudioDevice.SPEAKER
        )
    }

    fun setHold(hold: Boolean) {
        val call = currentCall ?: return
        if (hold) call.pause() else call.resume()
    }

    fun sendDtmf(digit: Char) {
        currentCall?.sendDtmf(digit)
    }

    private fun mapAudioDevice(type: AudioDevice.Type?): AppAudioDevice = when (type) {
        AudioDevice.Type.Speaker -> AppAudioDevice.SPEAKER
        AudioDevice.Type.Bluetooth -> AppAudioDevice.BLUETOOTH
        AudioDevice.Type.Headset, AudioDevice.Type.Headphones -> AppAudioDevice.HEADSET
        else -> AppAudioDevice.EARPIECE
    }

    private fun getAvailableAudioDevices(): List<AppAudioDevice> {
        val devices = core?.audioDevices.orEmpty()
        val set = mutableListOf(AppAudioDevice.EARPIECE, AppAudioDevice.SPEAKER)
        if (devices.any { it.type == AudioDevice.Type.Bluetooth }) {
            set.add(AppAudioDevice.BLUETOOTH)
        }
        if (devices.any { it.type == AudioDevice.Type.Headset || it.type == AudioDevice.Type.Headphones }) {
            set.add(AppAudioDevice.HEADSET)
        }
        return set
    }

    private fun extractQuality(call: Call): CallQuality? {
        return runCatching {
            val stats = call.audioStats
            val codec = call.currentParams?.usedAudioPayloadType?.mimeType ?: "Opus"
            val loss = stats?.receiverLossRate ?: 0f
            val jitter = stats?.jitterBufferSizeMs ?: 0f
            val mos = (4.5f - (loss * 0.05f)).coerceIn(1.0f, 4.5f)
            CallQuality(
                mos = mos,
                jitterMs = jitter,
                packetLossPercent = loss,
                codec = codec
            )
        }.getOrNull()
    }

    private fun publish(call: Call, state: CallState) {
        val remote = call.remoteAddress
        val currentDevice = mapAudioDevice(core?.outputAudioDevice?.type)
        _activeCall.value = ActiveCall(
            callId = call.callLog?.callId ?: remote?.asStringUriOnly().orEmpty(),
            remoteNumber = remote?.username.orEmpty(),
            remoteName = remote?.displayName,
            state = state,
            direction = if (call.dir == Call.Dir.Incoming) CallDirection.INCOMING else CallDirection.OUTGOING,
            startedAtMs = callStartedAt,
            muted = core?.isMicEnabled == false,
            speakerOn = currentDevice == AppAudioDevice.SPEAKER,
            onHold = state == CallState.HELD,
            encrypted = call.currentParams?.mediaEncryption == MediaEncryption.SRTP,
            audioDevice = currentDevice,
            availableAudioDevices = getAvailableAudioDevices(),
            quality = if (state == CallState.CONNECTED) extractQuality(call) else null,
        )
    }

    private companion object {
        /** The pn-provider value liblinphone and the Flexisip/PortaSwitch side agree on for Android. */
        const val FCM_PROVIDER = "fcm"
        const val TAG = "SipEngine"
    }
}
