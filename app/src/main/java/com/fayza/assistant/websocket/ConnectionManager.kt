package com.fayza.assistant.websocket

import android.util.Log
import com.fayza.assistant.network.NetworkMonitor
import kotlinx.coroutines.*
import org.json.JSONObject

class ConnectionManager(
    private val apiKey: String,
    private val systemPrompt: String,
    private val toolDefinitions: List<JSONObject>,
    private val networkMonitor: NetworkMonitor,
    private val onConnected: () -> Unit,
    private val onAudioReceived: (ByteArray) -> Unit,
    private val onTextReceived: (String) -> Unit,
    private val onToolCall: (String, Map<String, Any>) -> Unit,
    private val onTurnComplete: () -> Unit,
    private val onError: (String) -> Unit
) {

    companion object {
        private const val TAG = "ConnectionManager"
        private const val INITIAL_BACKOFF_MS = 1_000L
        private const val MAX_BACKOFF_MS = 30_000L
        private const val BACKOFF_MULTIPLIER = 2.0
    }

    private var client: GeminiWebSocketClient? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    @Volatile
    private var reconnectAttempts = 0

    @Volatile
    private var userDisconnected = false

    @Volatile
    private var reconnecting = false

    private var networkObserverJob: Job? = null

    init {
        observeNetwork()
    }

    // ─── Public API ────────────────────────────────────────────────

    fun connect() {
        userDisconnected = false
        reconnectAttempts = 0
        createAndConnect()
    }

    fun disconnect() {
        userDisconnected = true
        reconnecting = false
        client?.disconnect()
        client = null
        Log.d(TAG, "User disconnected")
    }

    fun reconnect() {
        if (reconnecting) return
        if (userDisconnected) return
        client?.disconnect()
        client = null
        reconnectAttempts = 0
        reconnecting = false
        createAndConnect()
    }

    fun isConnected(): Boolean = client?.isConnected() == true

    fun sendAudioChunk(pcmData: ByteArray) = client?.sendAudioChunk(pcmData)

    fun sendTextMessage(text: String) = client?.sendTextMessage(text)

    fun sendToolResult(id: String, name: String, result: String) =
        client?.sendToolResult(id, name, result)

    fun release() {
        networkObserverJob?.cancel()
        client?.release()
        client = null
        scope.cancel()
    }

    // ─── Internal ──────────────────────────────────────────────────

    private fun createAndConnect() {
        client?.disconnect()
        client = GeminiWebSocketClient(
            apiKey = apiKey,
            systemPrompt = systemPrompt,
            toolDefinitions = toolDefinitions,
            onConnected = {
                reconnectAttempts = 0
                reconnecting = false
                Log.d(TAG, "Connected successfully")
                onConnected()
            },
            onAudioReceived = onAudioReceived,
            onTextReceived = onTextReceived,
            onToolCall = onToolCall,
            onTurnComplete = onTurnComplete,
            onError = { error ->
                Log.e(TAG, "WebSocket error: $error")
                onError(error)
                if (!userDisconnected) {
                    scheduleExponentialBackoff()
                }
            }
        )
        client?.connect()
    }

    private fun scheduleExponentialBackoff() {
        if (reconnecting || userDisconnected) return
        reconnecting = true

        scope.launch {
            val backoffMs = calculateBackoff(reconnectAttempts)
            Log.d(TAG, "Reconnect attempt ${reconnectAttempts + 1} in ${backoffMs}ms")
            delay(backoffMs)

            if (!userDisconnected && isActive) {
                reconnectAttempts++
                reconnecting = false
                createAndConnect()
            }
        }
    }

    private fun calculateBackoff(attempts: Int): Long {
        val backoff = INITIAL_BACKOFF_MS * Math.pow(BACKOFF_MULTIPLIER, attempts.toDouble())
        return minOf(backoff.toLong(), MAX_BACKOFF_MS)
    }

    private fun observeNetwork() {
        networkObserverJob = scope.launch {
            networkMonitor.isConnected.observeForever { isConnected ->
                if (isConnected && !this@ConnectionManager.isConnected() && !userDisconnected) {
                    Log.d(TAG, "Network restored — reconnecting…")
                    reconnect()
                }
            }
        }
    }
}
