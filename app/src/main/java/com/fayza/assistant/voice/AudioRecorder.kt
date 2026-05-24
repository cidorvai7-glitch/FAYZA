package com.fayza.assistant.voice

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import kotlinx.coroutines.*

class AudioRecorder {

    companion object {
        private const val TAG = "AudioRecorder"
        private const val SAMPLE_RATE = 16000
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    }

    var onChunkReady: ((ByteArray) -> Unit)? = null

    private var audioRecord: AudioRecord? = null
    private var recordingJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    @Volatile
    private var recording = false

    private val bufferSize: Int by lazy {
        val min = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
        if (min == AudioRecord.ERROR || min == AudioRecord.ERROR_BAD_VALUE) {
            Log.e(TAG, "Invalid buffer size, using fallback")
            4096
        } else {
            min * 2
        }
    }

    fun start() {
        if (recording) {
            Log.w(TAG, "Already recording")
            return
        }

        try {
            audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                CHANNEL_CONFIG,
                AUDIO_FORMAT,
                bufferSize
            ).also { ar ->
                if (ar.state != AudioRecord.STATE_INITIALIZED) {
                    Log.e(TAG, "AudioRecord initialization failed")
                    ar.release()
                    return
                }
                ar.startRecording()
            }

            recording = true

            recordingJob = scope.launch {
                val buffer = ByteArray(bufferSize)
                Log.d(TAG, "Recording started — bufferSize=$bufferSize")

                while (isActive && recording) {
                    val read = audioRecord?.read(buffer, 0, buffer.size) ?: break

                    when {
                        read > 0 -> {
                            val chunk = buffer.copyOf(read)
                            onChunkReady?.invoke(chunk)
                        }
                        read == AudioRecord.ERROR_INVALID_OPERATION ->
                            Log.e(TAG, "Read error: ERROR_INVALID_OPERATION")
                        read == AudioRecord.ERROR_BAD_VALUE ->
                            Log.e(TAG, "Read error: ERROR_BAD_VALUE")
                        read == AudioRecord.ERROR_DEAD_OBJECT -> {
                            Log.e(TAG, "AudioRecord dead object — stopping")
                            break
                        }
                    }
                }
                Log.d(TAG, "Recording loop ended")
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "RECORD_AUDIO permission denied", e)
            recording = false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start recording", e)
            recording = false
            cleanup()
        }
    }

    fun stop() {
        recording = false
        recordingJob?.cancel()
        recordingJob = null
        cleanup()
        Log.d(TAG, "Recording stopped")
    }

    fun isRecording(): Boolean = recording

    private fun cleanup() {
        try {
            audioRecord?.apply {
                if (state == AudioRecord.STATE_INITIALIZED) {
                    stop()
                }
                release()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error during AudioRecord cleanup", e)
        } finally {
            audioRecord = null
        }
    }

    fun release() {
        stop()
        scope.cancel()
    }
}
