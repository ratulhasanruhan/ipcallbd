package com.appibrium.ipcallbd.sip

import android.util.Log
import java.io.Closeable
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

/**
 * In-process bridge bridging SIP messages between a local UDP socket (for Linphone)
 * and a remote SIP WebSocket (RFC 7118) endpoint (e.g. wss://talk.ipcall.bd/ws).
 */
class SipWsBridge(
    private val wsUrl: String,
    private val httpClient: OkHttpClient = OkHttpClient.Builder().build(),
) : Closeable {

    companion object {
        private const val TAG = "SipWsBridge"
        private const val WS_HOST_PSEUDO = "df7jal23ls0d.invalid"
    }

    private val isRunning = AtomicBoolean(false)
    private val isWsConnected = AtomicBoolean(false)
    private var udpSocket: DatagramSocket? = null
    private var webSocket: WebSocket? = null
    private var linphonePort: Int = 0
    private var lastLinphoneVia: String? = null

    private val pendingWsQueue = ConcurrentLinkedQueue<String>()

    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private var listenJob: Job? = null

    val localPort: Int
        get() = udpSocket?.localPort ?: 0

    fun start(): Int {
        if (isRunning.getAndSet(true)) return localPort

        val socket = DatagramSocket(0, InetAddress.getByName("127.0.0.1"))
        udpSocket = socket
        val port = socket.localPort
        Log.i(TAG, "SipWsBridge listening on 127.0.0.1:$port, target WS: $wsUrl")

        connectWebSocket()

        listenJob = scope.launch {
            val buffer = ByteArray(65535)
            while (isRunning.get() && !socket.isClosed) {
                try {
                    val packet = DatagramPacket(buffer, buffer.size)
                    socket.receive(packet)
                    linphonePort = packet.port
                    val rawMessage = String(packet.data, packet.offset, packet.length, Charsets.UTF_8)
                    handleUdpToWs(rawMessage)
                } catch (e: Exception) {
                    if (isRunning.get()) {
                        Log.w(TAG, "UDP receive error: ${e.message}")
                    }
                }
            }
        }
        return port
    }

    private fun connectWebSocket() {
        val request = Request.Builder()
            .url(wsUrl)
            .header("Sec-WebSocket-Protocol", "sip")
            .build()

        webSocket = httpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                Log.i(TAG, "WebSocket connected to $wsUrl with subprotocol: ${response.header("Sec-WebSocket-Protocol")}")
                isWsConnected.set(true)
                // Flush any queued messages
                while (true) {
                    val queued = pendingWsQueue.poll() ?: break
                    Log.d(TAG, "Flushing queued message to WS:\n$queued")
                    webSocket.send(queued)
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handleWsToUdp(text)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Log.e(TAG, "WebSocket failure: ${t.message}")
                isWsConnected.set(false)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                Log.i(TAG, "WebSocket closed: $code $reason")
                isWsConnected.set(false)
            }
        })
    }

    private fun handleUdpToWs(rawMessage: String) {
        // Save the first Via header from Linphone to restore on incoming responses
        val lines = rawMessage.lines().toMutableList()
        val viaIndex = lines.indexOfFirst { it.startsWith("Via:", ignoreCase = true) }
        if (viaIndex != -1) {
            lastLinphoneVia = lines[viaIndex]
            val currentVia = lines[viaIndex]
            val branch = Regex("branch=([^;\\r\\n]+)").find(currentVia)?.value ?: "branch=z9hG4bK.ws"
            lines[viaIndex] = "Via: SIP/2.0/WSS $WS_HOST_PSEUDO;$branch;rport"
        }

        // Rewrite Contact transport to ws and pseudo host
        val contactIndex = lines.indexOfFirst { it.startsWith("Contact:", ignoreCase = true) }
        if (contactIndex != -1) {
            var contact = lines[contactIndex]
            contact = contact.replace(Regex("transport=udp", RegexOption.IGNORE_CASE), "transport=ws")
            if (!contact.contains("transport=ws", ignoreCase = true) && !contact.contains("transport=WSS", ignoreCase = true)) {
                contact = contact.replace(">", ";transport=ws>")
            }
            contact = contact.replace(Regex("127\\.0\\.0\\.1(:\\d+)?"), WS_HOST_PSEUDO)
            contact = contact.replace(Regex("10\\.0\\.2\\.\\d+(:\\d+)?"), WS_HOST_PSEUDO)
            lines[contactIndex] = contact
        }

        val rewritten = lines.joinToString("\r\n")
        Log.d(TAG, "Forwarding UDP -> WS:\n$rewritten")

        if (isWsConnected.get() && webSocket != null) {
            webSocket?.send(rewritten)
        } else {
            Log.d(TAG, "Queueing message while WS connects")
            pendingWsQueue.offer(rewritten)
        }
    }

    private fun handleWsToUdp(text: String) {
        val socket = udpSocket ?: return
        if (linphonePort == 0) {
            Log.w(TAG, "Cannot forward WS to UDP: linphonePort not yet known")
            return
        }

        val lines = text.lines().toMutableList()
        val viaIndex = lines.indexOfFirst { it.startsWith("Via:", ignoreCase = true) }
        if (viaIndex != -1 && lastLinphoneVia != null) {
            lines[viaIndex] = lastLinphoneVia!!
        }

        val rewritten = lines.joinToString("\r\n")
        Log.d(TAG, "Forwarding WS -> UDP (to port $linphonePort):\n$rewritten")
        val bytes = rewritten.toByteArray(Charsets.UTF_8)
        try {
            val packet = DatagramPacket(bytes, bytes.size, InetAddress.getByName("127.0.0.1"), linphonePort)
            socket.send(packet)
        } catch (e: Exception) {
            Log.e(TAG, "Failed sending packet to Linphone UDP: ${e.message}")
        }
    }

    override fun close() {
        isRunning.set(false)
        isWsConnected.set(false)
        pendingWsQueue.clear()
        listenJob?.cancel()
        runCatching { udpSocket?.close() }
        runCatching { webSocket?.close(1000, "App closed") }
        udpSocket = null
        webSocket = null
        Log.i(TAG, "SipWsBridge closed")
    }
}
