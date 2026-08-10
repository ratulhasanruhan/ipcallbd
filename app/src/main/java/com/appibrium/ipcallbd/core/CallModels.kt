package com.appibrium.ipcallbd.core

enum class RegistrationState { NONE, PROGRESS, OK, FAILED, CLEARED }

enum class CallState { IDLE, OUTGOING, INCOMING, CONNECTED, HELD, ENDED }

enum class CallDirection { INCOMING, OUTGOING, MISSED }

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
)
