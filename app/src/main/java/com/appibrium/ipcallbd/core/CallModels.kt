package com.appibrium.ipcallbd.core

enum class RegistrationState { NONE, PROGRESS, OK, FAILED, CLEARED }

enum class CallState { IDLE, OUTGOING, INCOMING, CONNECTED, HELD, ENDED }

enum class CallDirection { INCOMING, OUTGOING, MISSED }

enum class AppAudioDevice { EARPIECE, SPEAKER, BLUETOOTH, HEADSET }

data class CallQuality(
    val mos: Float = 4.5f,
    val jitterMs: Float = 0f,
    val packetLossPercent: Float = 0f,
    val codec: String = "Opus",
)

data class ActiveCall(
    val callId: String,
    val remoteNumber: String,
    val remoteName: String?,
    val state: CallState,
    val direction: CallDirection,
    val startedAtMs: Long = 0L,
    val muted: Boolean = false,
    val speakerOn: Boolean = false,
    val onHold: Boolean = false,
    val encrypted: Boolean = false,
    val audioDevice: AppAudioDevice = AppAudioDevice.EARPIECE,
    val availableAudioDevices: List<AppAudioDevice> = listOf(AppAudioDevice.EARPIECE, AppAudioDevice.SPEAKER),
    val quality: CallQuality? = null,
)
