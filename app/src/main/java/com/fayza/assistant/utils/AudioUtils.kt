package com.fayza.assistant.utils

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Audio utility functions for PCM ↔ WAV conversion and amplitude analysis.
 *
 * Uses [Constants.SAMPLE_RATE_IN]  (16 000 Hz) for microphone capture.
 * Uses [Constants.SAMPLE_RATE_OUT] (24 000 Hz) for Gemini TTS playback.
 */
object AudioUtils {

    private const val BITS_PER_SAMPLE = 16
    private const val NUM_CHANNELS = 1 // mono

    // ─── PCM → WAV ────────────────────────────────────────────────────────────

    /**
     * Wraps raw 16-bit little-endian mono PCM data in a standard RIFF/WAV header.
     *
     * @param pcmData    Raw PCM bytes.
     * @param sampleRate The sample rate to embed in the WAV header.
     *                   Defaults to [Constants.SAMPLE_RATE_IN].
     * @return A complete WAV file as a [ByteArray].
     */
    fun pcmToWav(
        pcmData: ByteArray,
        sampleRate: Int = Constants.SAMPLE_RATE_IN
    ): ByteArray {
        val byteRate = sampleRate * NUM_CHANNELS * BITS_PER_SAMPLE / 8
        val blockAlign = NUM_CHANNELS * BITS_PER_SAMPLE / 8
        val dataChunkSize = pcmData.size
        val riffChunkSize = 36 + dataChunkSize // total file size − 8 bytes

        val out = ByteArrayOutputStream(44 + dataChunkSize)

        fun writeInt(value: Int) {
            out.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(value).array())
        }

        fun writeShort(value: Short) {
            out.write(ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN).putShort(value).array())
        }

        fun writeString(s: String) = out.write(s.toByteArray(Charsets.US_ASCII))

        // RIFF chunk
        writeString("RIFF")
        writeInt(riffChunkSize)
        writeString("WAVE")

        // fmt sub-chunk
        writeString("fmt ")
        writeInt(16)                        // sub-chunk size for PCM
        writeShort(1)                       // audio format: PCM
        writeShort(NUM_CHANNELS.toShort())
        writeInt(sampleRate)
        writeInt(byteRate)
        writeShort(blockAlign.toShort())
        writeShort(BITS_PER_SAMPLE.toShort())

        // data sub-chunk
        writeString("data")
        writeInt(dataChunkSize)
        out.write(pcmData)

        return out.toByteArray()
    }

    // ─── Amplitude ────────────────────────────────────────────────────────────

    /**
     * Calculates the RMS (root-mean-square) amplitude of a 16-bit PCM buffer,
     * normalised to [0.0, 1.0].
     *
     * Returns 0f for empty or null input.
     */
    fun calculateAmplitude(pcmData: ByteArray?): Float {
        if (pcmData == null || pcmData.size < 2) return 0f

        val buffer = ByteBuffer.wrap(pcmData).order(ByteOrder.LITTLE_ENDIAN)
        var sumOfSquares = 0.0
        var sampleCount = 0

        while (buffer.remaining() >= 2) {
            val sample = buffer.short.toDouble()
            sumOfSquares += sample * sample
            sampleCount++
        }

        if (sampleCount == 0) return 0f

        val rms = sqrt(sumOfSquares / sampleCount)
        // 32768 is the max absolute value for a 16-bit signed sample
        return (rms / 32768.0).toFloat().coerceIn(0f, 1f)
    }

    /**
     * Calculates a simple peak amplitude from a 16-bit PCM buffer,
     * normalised to [0.0, 1.0].
     */
    fun calculatePeakAmplitude(pcmData: ByteArray?): Float {
        if (pcmData == null || pcmData.size < 2) return 0f

        val buffer = ByteBuffer.wrap(pcmData).order(ByteOrder.LITTLE_ENDIAN)
        var peak = 0

        while (buffer.remaining() >= 2) {
            val sample = abs(buffer.short.toInt())
            if (sample > peak) peak = sample
        }

        return (peak / 32768.0).toFloat().coerceIn(0f, 1f)
    }
}
