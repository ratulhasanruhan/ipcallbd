package com.appibrium.ipcallbd.core

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The proxy string is what actually reaches the PBX, and it is built by string
 * concatenation, so it is worth pinning down per transport.
 */
class SipAccountTest {

    private fun account(
        transport: SipTransport = SipTransport.UDP,
        port: Int = 5060,
        wsUrl: String? = null,
    ) = SipAccount(
        username = "99992",
        password = "secret",
        domain = "talk.ipcall.bd",
        transport = transport,
        port = port,
        wsUrl = wsUrl,
    )

    @Test
    fun `identity is a sip uri for the extension`() {
        assertEquals("sip:99992@talk.ipcall.bd", account().identity)
    }

    @Test
    fun `udp proxy carries port and transport`() {
        assertEquals("sip:talk.ipcall.bd:5060;transport=udp", account().proxy)
    }

    @Test
    fun `transport name is lowercased in the proxy`() {
        assertEquals(
            "sip:talk.ipcall.bd:5060;transport=tls",
            account(transport = SipTransport.TLS).proxy,
        )
        assertEquals(
            "sip:talk.ipcall.bd:5060;transport=tcp",
            account(transport = SipTransport.TCP).proxy,
        )
    }

    @Test
    fun `non default port is honoured`() {
        assertEquals(
            "sip:talk.ipcall.bd:5061;transport=udp",
            account(port = 5061).proxy,
        )
    }

    @Test
    fun `wss proxy uses the websocket url when given`() {
        assertEquals(
            "wss://talk.ipcall.bd/ws",
            account(transport = SipTransport.WSS, wsUrl = "wss://talk.ipcall.bd/ws").proxy,
        )
    }

    @Test
    fun `wss proxy falls back to a derived url when none is given`() {
        assertEquals(
            "wss://talk.ipcall.bd/ws",
            account(transport = SipTransport.WSS, wsUrl = null).proxy,
        )
    }

    @Test
    fun `wss ignores the udp port`() {
        assertEquals(
            "wss://talk.ipcall.bd/ws",
            account(transport = SipTransport.WSS, port = 5060).proxy,
        )
    }

    @Test
    fun `display name defaults to the extension`() {
        assertEquals("99992", account().displayName)
    }
}
