package com.fayza.assistant.voice

import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.util.Log

class EchoCancellationManager {

    companion object {
        private const val TAG = "EchoCancellation"
    }

    private var echoCanceler: AcousticEchoCanceler? = null
    private var noiseSuppressor: NoiseSuppressor? = null

    fun setup(audioSessionId: Int) {
        setupAEC(audioSessionId)
        setupNoiseSuppressor(audioSessionId)
    }

    private fun setupAEC(audioSessionId: Int) {
        if (!AcousticEchoCanceler.isAvailable()) {
            Log.w(TAG, "AcousticEchoCanceler not available on this device")
            return
        }

        try {
            echoCanceler?.release()
            echoCanceler = AcousticEchoCanceler.create(audioSessionId)?.also { aec ->
                if (aec.setEnabled(true) == AcousticEchoCanceler.SUCCESS) {
                    Log.d(TAG, "AcousticEchoCanceler enabled (sessionId=$audioSessionId)")
                } else {
                    Log.w(TAG, "Failed to enable AcousticEchoCanceler")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error setting up AcousticEchoCanceler", e)
        }
    }

    private fun setupNoiseSuppressor(audioSessionId: Int) {
        if (!NoiseSuppressor.isAvailable()) {
            Log.w(TAG, "NoiseSuppressor not available on this device")
            return
        }

        try {
            noiseSuppressor?.release()
            noiseSuppressor = NoiseSuppressor.create(audioSessionId)?.also { ns ->
                if (ns.setEnabled(true) == NoiseSuppressor.SUCCESS) {
                    Log.d(TAG, "NoiseSuppressor enabled (sessionId=$audioSessionId)")
                } else {
                    Log.w(TAG, "Failed to enable NoiseSuppressor")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error setting up NoiseSuppressor", e)
        }
    }

    fun isAECEnabled(): Boolean = echoCanceler?.enabled == true
    fun isNSEnabled(): Boolean = noiseSuppressor?.enabled == true

    fun release() {
        try {
            echoCanceler?.apply {
                setEnabled(false)
                release()
            }
            echoCanceler = null
            Log.d(TAG, "AcousticEchoCanceler released")
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing AcousticEchoCanceler", e)
        }

        try {
            noiseSuppressor?.apply {
                setEnabled(false)
                release()
            }
            noiseSuppressor = null
            Log.d(TAG, "NoiseSuppressor released")
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing NoiseSuppressor", e)
        }
    }
}
