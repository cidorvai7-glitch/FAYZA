package com.fayza.assistant.voice

import android.util.Log
import kotlinx.coroutines.*

class VoiceActivityDetector {

    companion object {
        private const val TAG = "VAD"
        private const val ENERGY_THRESHOLD = 500.0
        private const val SILENCE_TIMEOUT_MS = 800L
    }

    var onSpeechStart: (() -> Unit)? = null
    var onSpeechEnd: (() -> Unit)? = null

    @Volatile
    private var speaking = false

    private var silenceJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    fun processChunk(chunk: ByteArray) {
        val energy = calculateEnergy(chunk)

        if (energy > ENERGY_THRESHOLD) {
            // Active speech detected
            silenceJob?.cancel()
            silenceJob = null

            if (!speaking) {
                speaking = true
                Log.d(TAG, "Speech started (energy=${"%.1f".format(energy)})")
                onSpeechStart?.invoke()
            }
        } else {
            // Silence detected — start/reset silence timeout
            if (speaking && silenceJob == null) {
                silenceJob = scope.launch {
                    delay(SILENCE_TIMEOUT_MS)
                    if (isActive) {
                        speaking = false
                        silenceJob = null
                        Log.d(TAG, "Speech ended (silence timeout)")
                        onSpeechEnd?.invoke()
                    }
                }
            }
        }
    }

    fun isSpeaking(): Boolean = speaking

    fun reset() {
        silenceJob?.cancel()
        silenceJob = null
        speaking = false
    }

    fun release() {
        reset()
        scope.cancel()
    }

    /**
     * Calculates RMS energy from 16-bit PCM byte array.
     * Each sample = 2 bytes (little-endian).
     */
    private fun calculateEnergy(chunk: ByteArray): Double {
        if (chunk.size < 2) return 0.0

        var sumSquares = 0.0
        val sampleCount = chunk.size / 2

        for (i in 0 until sampleCount) {
            val byteIndex = i * 2
            if (byteIndex + 1 >= chunk.size) break
            // Little-endian 16-bit PCM
            val sample = (chunk[byteIndex].toInt() and 0xFF) or
                    ((chunk[byteIndex + 1].toInt()) shl 8)
            val signedSample = sample.toShort().toDouble()
            sumSquares += signedSample * signedSample
        }

        return if (sampleCount > 0) Math.sqrt(sumSquares / sampleCount) else 0.0
    }
}
