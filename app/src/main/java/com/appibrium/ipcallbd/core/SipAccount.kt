package com.appibrium.ipcallbd.core

enum class SipTransport { UDP, TCP, TLS, WSS }

data class SipAccount(
    val username: String,
    val password: String,
    val domain: String,
    val transport: SipTransport = SipTransport.UDP,
    val port: Int = 5060,
    /** Only used when transport is WSS, e.g. wss://talk.ipcall.bd/ws */
    val wsUrl: String? = null,
    val displayName: String = username,
    val stunServer: String? = null,
    val iceEnabled: Boolean = false,
) {
    val identity: String get() = "sip:" + username + "@" + domain
    val proxy: String
        get() = when (transport) {
            SipTransport.WSS -> wsUrl ?: ("wss://" + domain + "/ws")
            else -> "sip:" + domain + ":" + port + ";transport=" + transport.name.lowercase()
        }
}
