package com.fayza.assistant.voice

import com.fayza.assistant.utils.AudioUtils
import com.fayza.assistant.websocket.GeminiWebSocketClient

/**
 * Bridges AudioRecorder chunks → GeminiWebSocketClient
 */
class AudioStreamSender(private val client: GeminiWebSocketClient) {

    fun send(pcm: ByteArray) {
        if (VoiceStateManager.isAiSpeaking()) return
        client.sendAudioChunk(pcm)
    }
}
