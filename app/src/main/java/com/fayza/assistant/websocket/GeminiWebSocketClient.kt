package com.fayza.assistant.websocket

import android.util.Base64
import android.util.Log
import kotlinx.coroutines.*
import okhttp3.*
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class GeminiWebSocketClient(
    private val apiKey: String,
    private val systemPrompt: String,
    private val toolDefinitions: List<JSONObject>,
    private val onConnected: () -> Unit,
    private val onAudioReceived: (ByteArray) -> Unit,
    private val onTextReceived: (String) -> Unit,
    private val onToolCall: (String, Map<String, Any>) -> Unit,
    private val onTurnComplete: () -> Unit,
    private val onError: (String) -> Unit
) {

    companion object {
        private const val TAG = "GeminiWS"
        private const val WS_URL =
            "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1alpha.GenerativeService.BidiGenerateContent?key="
        private const val PING_INTERVAL_MS = 20_000L
        private const val RECONNECT_DELAY_MS = 2_000L
        private const val MODEL = "models/gemini-2.5-flash-native-audio-preview-12-2025"
    }

    private var webSocket: WebSocket? = null
    private var isSetupComplete = false

    @Volatile
    private var connected = false

    @Volatile
    private var intentionalDisconnect = false

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var pingJob: Job? = null

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.SECONDS)   // streaming — no timeout
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    // ─── Public API ────────────────────────────────────────────────

    fun connect() {
        intentionalDisconnect = false
        openWebSocket()
    }

    fun disconnect() {
        intentionalDisconnect = true
        pingJob?.cancel()
        pingJob = null
        webSocket?.close(1000, "Client disconnect")
        webSocket = null
        connected = false
        isSetupComplete = false
        Log.d(TAG, "Disconnected intentionally")
    }

    fun sendAudioChunk(pcmData: ByteArray) {
        if (!connected) return
        val encoded = Base64.encodeToString(pcmData, Base64.NO_WRAP)
        val json = JSONObject().apply {
            put("realtimeInput", JSONObject().apply {
                put("mediaChunks", JSONArray().apply {
                    put(JSONObject().apply {
                        put("mimeType", "audio/pcm;rate=16000")
                        put("data", encoded)
                    })
                })
            })
        }
        sendRaw(json.toString())
    }

    fun sendTextMessage(text: String) {
        if (!connected) return
        val json = JSONObject().apply {
            put("clientContent", JSONObject().apply {
                put("turns", JSONArray().apply {
                    put(JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply {
                                put("text", text)
                            })
                        })
                    })
                })
                put("turnComplete", true)
            })
        }
        sendRaw(json.toString())
    }

    fun sendToolResult(toolCallId: String, toolName: String, resultString: String) {
        if (!connected) return
        val json = JSONObject().apply {
            put("toolResponse", JSONObject().apply {
                put("functionResponses", JSONArray().apply {
                    put(JSONObject().apply {
                        put("id", toolCallId)
                        put("name", toolName)
                        put("response", JSONObject().apply {
                            put("result", resultString)
                        })
                    })
                })
            })
        }
        sendRaw(json.toString())
    }

    // ─── Internal ──────────────────────────────────────────────────

    private fun openWebSocket() {
        val request = Request.Builder()
            .url("$WS_URL$apiKey")
            .build()

        webSocket = client.newWebSocket(request, createListener())
        Log.d(TAG, "WebSocket connecting…")
    }

    private fun createListener() = object : WebSocketListener() {

        override fun onOpen(ws: WebSocket, response: Response) {
            Log.d(TAG, "WebSocket opened")
            connected = true
            sendSetup()
            startPing()
        }

        override fun onMessage(ws: WebSocket, text: String) {
            try {
                handleResponse(text)
            } catch (e: Exception) {
                Log.e(TAG, "Error handling message", e)
            }
        }

        override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
            Log.e(TAG, "WebSocket failure: ${t.message}")
            connected = false
            isSetupComplete = false
            onError(t.message ?: "Unknown WebSocket error")

            if (!intentionalDisconnect) {
                scheduleReconnect()
            }
        }

        override fun onClosed(ws: WebSocket, code: Int, reason: String) {
            Log.d(TAG, "WebSocket closed: $code $reason")
            connected = false
            isSetupComplete = false

            if (!intentionalDisconnect) {
                scheduleReconnect()
            }
        }
    }

    private fun sendSetup() {
        val toolsArray = JSONArray().apply {
            toolDefinitions.forEach { put(it) }
        }

        val setup = JSONObject().apply {
            put("setup", JSONObject().apply {
                put("model", MODEL)
                put("generationConfig", JSONObject().apply {
                    put("responseModalities", JSONArray().apply { put("AUDIO") })
                    put("speechConfig", JSONObject().apply {
                        put("voiceConfig", JSONObject().apply {
                            put("prebuiltVoiceConfig", JSONObject().apply {
                                put("voiceName", "Aoede")
                            })
                        })
                    })
                })
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", systemPrompt)
                        })
                    })
                })
                put("tools", JSONArray().apply {
                    put(JSONObject().apply {
                        put("functionDeclarations", toolsArray)
                    })
                })
            })
        }
        sendRaw(setup.toString())
        Log.d(TAG, "Setup message sent")
    }

    private fun handleResponse(text: String) {
        val json = JSONObject(text)

        // Setup complete
        if (json.has("setupComplete")) {
            isSetupComplete = true
            Log.d(TAG, "Setup complete — Gemini ready")
            onConnected()
            return
        }

        // Server content (audio/text/turnComplete)
        if (json.has("serverContent")) {
            val serverContent = json.getJSONObject("serverContent")

            if (serverContent.has("modelTurn")) {
                val modelTurn = serverContent.getJSONObject("modelTurn")
                val parts = modelTurn.optJSONArray("parts") ?: JSONArray()

                for (i in 0 until parts.length()) {
                    val part = parts.getJSONObject(i)

                    // Audio data
                    if (part.has("inlineData")) {
                        val inlineData = part.getJSONObject("inlineData")
                        val base64Data = inlineData.getString("data")
                        val audioBytes = Base64.decode(base64Data, Base64.NO_WRAP)
                        onAudioReceived(audioBytes)
                    }

                    // Text data
                    if (part.has("text")) {
                        val textContent = part.getString("text")
                        if (textContent.isNotEmpty()) {
                            onTextReceived(textContent)
                        }
                    }
                }
            }

            // Turn complete
            if (serverContent.optBoolean("turnComplete", false)) {
                Log.d(TAG, "Turn complete")
                onTurnComplete()
            }

            return
        }

        // Tool call
        if (json.has("toolCall")) {
            val toolCall = json.getJSONObject("toolCall")
            val functionCalls = toolCall.optJSONArray("functionCalls") ?: return

            for (i in 0 until functionCalls.length()) {
                val fc = functionCalls.getJSONObject(i)
                val name = fc.getString("name")
                val id = fc.optString("id", "")
                val args = fc.optJSONObject("args")

                val argsMap = mutableMapOf<String, Any>()
                args?.keys()?.forEach { key ->
                    argsMap[key] = args.get(key)
                }

                // Include tool call ID in args so caller can respond
                argsMap["__toolCallId__"] = id

                Log.d(TAG, "Tool call: $name args=$argsMap")
                onToolCall(name, argsMap)
            }
            return
        }

        Log.d(TAG, "Unhandled message: ${text.take(200)}")
    }

    private fun startPing() {
        pingJob?.cancel()
        pingJob = scope.launch {
            while (isActive && connected) {
                delay(PING_INTERVAL_MS)
                if (connected) {
                    // Send a keep-alive empty realtimeInput
                    val ping = JSONObject().apply {
                        put("realtimeInput", JSONObject().apply {
                            put("mediaChunks", JSONArray())
                        })
                    }
                    sendRaw(ping.toString())
                    Log.v(TAG, "Ping sent")
                }
            }
        }
    }

    private fun scheduleReconnect() {
        Log.d(TAG, "Scheduling reconnect in ${RECONNECT_DELAY_MS}ms…")
        scope.launch {
            delay(RECONNECT_DELAY_MS)
            if (!intentionalDisconnect) {
                Log.d(TAG, "Reconnecting…")
                openWebSocket()
            }
        }
    }

    private fun sendRaw(json: String): Boolean {
        return try {
            webSocket?.send(json) ?: false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to send message", e)
            false
        }
    }

    fun isConnected(): Boolean = connected && isSetupComplete

    fun release() {
        disconnect()
        scope.cancel()
        client.dispatcher.executorService.shutdown()
    }
}
