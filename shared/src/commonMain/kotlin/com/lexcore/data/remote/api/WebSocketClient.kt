package com.lexcore.data.remote.api

import com.lexcore.domain.model.Message
import io.ktor.client.*
import io.ktor.client.plugins.websocket.*
import io.ktor.client.request.*
import io.ktor.websocket.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * WebSocket client connecting to Spring STOMP broker at /api/v1/ws.
 *
 * The Spring backend exposes:
 *   - STOMP endpoint: /api/v1/ws (SockJS fallback available on web)
 *   - Subscribe topic:  /topic/case.{caseId}.messages
 *   - Subscribe topic:  /topic/case.{caseId}.internal
 *   - Send destination: /app/case/{caseId}/send
 *
 * On mobile we use raw WebSocket (SockJS not required) with manual
 * STOMP frame encoding for simplicity. A native STOMP library
 * (e.g. StompKT) is recommended for production hardening.
 */
class ChatWebSocketClient(
    private val client: HttpClient,
    private val tokenProvider: TokenProvider
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _messages = MutableSharedFlow<Message>(replay = 0, extraBufferCapacity = 64)
    val messages: SharedFlow<Message> = _messages.asSharedFlow()

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private var wsSession: WebSocketSession? = null
    private val subscribedChannels = mutableSetOf<String>()

    enum class ConnectionState { Connecting, Connected, Disconnected, Error }

    fun connect(firmId: String, accessToken: String) {
        scope.launch {
            _connectionState.value = ConnectionState.Connecting
            try {
                client.webSocketSession {
                    url("${LexCoreConfig.wsBaseUrl}/api/v1/ws/websocket")
                    header("Authorization", "Bearer $accessToken")
                }.also { session ->
                    wsSession = session
                    // Send STOMP CONNECT frame
                    session.send(Frame.Text(buildStompConnect(accessToken)))
                    _connectionState.value = ConnectionState.Connected

                    // Re-subscribe to all channels
                    subscribedChannels.forEach { channelId ->
                        session.send(Frame.Text(buildStompSubscribe(channelId, "/topic/case.$channelId.messages")))
                    }

                    // Receive loop
                    for (frame in session.incoming) {
                        if (frame is Frame.Text) {
                            handleStompFrame(frame.readText())
                        }
                    }
                }
            } catch (e: Exception) {
                _connectionState.value = ConnectionState.Error
                // Exponential backoff reconnect
                delay(5_000)
                val tokens = tokenProvider.loadTokens()
                if (tokens != null) connect(firmId, tokens.first)
            }
        }
    }

    fun subscribeToCase(caseId: String) {
        subscribedChannels.add(caseId)
        scope.launch {
            wsSession?.let { session ->
                session.send(Frame.Text(buildStompSubscribe(
                    id = "sub-$caseId-client",
                    destination = "/topic/case.$caseId.messages"
                )))
            }
        }
    }

    fun unsubscribeFromCase(caseId: String) {
        subscribedChannels.remove(caseId)
        scope.launch {
            wsSession?.send(Frame.Text(buildStompUnsubscribe("sub-$caseId-client")))
        }
    }

    fun disconnect() {
        scope.launch {
            wsSession?.send(Frame.Text("DISCONNECT\n\n\u0000"))
            wsSession?.close()
            wsSession = null
            _connectionState.value = ConnectionState.Disconnected
        }
    }

    private fun handleStompFrame(raw: String) {
        if (!raw.startsWith("MESSAGE")) return
        val body = raw.substringAfter("\n\n").trimEnd('\u0000')
        try {
            val message = lexCoreJson.decodeFromString<Message>(body)
            scope.launch { _messages.emit(message) }
        } catch (_: Exception) { /* non-message frame */ }
    }

    // ── Minimal STOMP frame builders ──────────────────────────────────────────

    private fun buildStompConnect(token: String) = buildString {
        append("CONNECT\n")
        append("accept-version:1.1,1.2\n")
        append("heart-beat:10000,10000\n")
        append("Authorization:Bearer $token\n")
        append("\n\u0000")
    }

    private fun buildStompSubscribe(id: String, destination: String) = buildString {
        append("SUBSCRIBE\n")
        append("id:$id\n")
        append("destination:$destination\n")
        append("\n\u0000")
    }

    private fun buildStompUnsubscribe(id: String) = buildString {
        append("UNSUBSCRIBE\n")
        append("id:$id\n")
        append("\n\u0000")
    }
}
