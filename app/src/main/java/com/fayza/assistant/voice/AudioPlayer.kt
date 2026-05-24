package com.fayza.assistant.voice

import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.util.Log
import kotlinx.coroutines.*
import java.util.concurrent.LinkedBlockingQueue

class AudioPlayer(private val audioManager: AudioManager) {

    companion object {
        private const val TAG = "AudioPlayer"
        private const val SAMPLE_RATE = 24000
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_OUT_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
    }

    var onPlaybackStarted: (() -> Unit)? = null
    var onPlaybackFinished: (() -> Unit)? = null

    private var audioTrack: AudioTrack? = null
    private val chunkQueue = LinkedBlockingQueue<ByteArray>()
    private var playbackJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    @Volatile
    private var playing = false

    @Volatile
    private var stopRequested = false

    private val audioFocusRequest: AudioFocusRequest? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setOnAudioFocusChangeListener { focusChange ->
                    handleFocusChange(focusChange)
                }
                .build()
        } else null
    }

    private val bufferSize: Int by lazy {
        val min = AudioTrack.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
        if (min <= 0) 4096 else min * 2
    }

    fun playChunk(chunk: ByteArray) {
        if (isMuted) return
        if (stopRequested) return
        chunkQueue.offer(chunk)

        if (!playing) {
            startPlayback()
        }
    }

    private fun startPlayback() {
        if (playing) return
        playing = true
        stopRequested = false

        requestAudioFocus()
        initAudioTrack()

        playbackJob = scope.launch {
            try {
                onPlaybackStarted?.invoke()
                Log.d(TAG, "Playback started")

                while (isActive && !stopRequested) {
                    val chunk = chunkQueue.poll() ?: run {
                        delay(20)
                        if (chunkQueue.isEmpty() && !stopRequested) {
                            null
                        } else {
                            chunkQueue.poll()
                        }
                    }

                    if (chunk == null) {
                        if (chunkQueue.isEmpty()) break
                        continue
                    }

                    audioTrack?.write(chunk, 0, chunk.size)
                }

                audioTrack?.stop()
                Log.d(TAG, "Playback finished")
            } catch (e: Exception) {
                Log.e(TAG, "Playback error", e)
            } finally {
                playing = false
                chunkQueue.clear()
                abandonAudioFocus()
                onPlaybackFinished?.invoke()
            }
        }
    }

    private fun initAudioTrack() {
        releaseTrack()
        try {
            audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(CHANNEL_CONFIG)
                        .setEncoding(AUDIO_FORMAT)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
                .also { it.play() }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize AudioTrack", e)
        }
    }

    fun stop() {
        stopRequested = true
        chunkQueue.clear()
        playbackJob?.cancel()
        playbackJob = null
        playing = false
        releaseTrack()
        abandonAudioFocus()
        onPlaybackFinished?.invoke()
        Log.d(TAG, "Playback stopped")
    }

    private var isMuted = false

    fun mute() { isMuted = true }
    fun unmute() { isMuted = false }

    fun release() {
        stop()
        scope.cancel()
    }

    private fun releaseTrack() {
        try {
            audioTrack?.apply {
                if (state == AudioTrack.STATE_INITIALIZED) {
                    pause()
                    flush()
                    stop()
                }
                release()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing AudioTrack", e)
        } finally {
            audioTrack = null
        }
    }

    @Suppress("DEPRECATION")
    private fun requestAudioFocus() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { audioManager.requestAudioFocus(it) }
            } else {
                audioManager.requestAudioFocus(
                    { handleFocusChange(it) },
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to request audio focus", e)
        }
    }

    @Suppress("DEPRECATION")
    private fun abandonAudioFocus() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
            } else {
                audioManager.abandonAudioFocus { handleFocusChange(it) }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to abandon audio focus", e)
        }
    }

    private fun handleFocusChange(focusChange: Int) {
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                Log.d(TAG, "Audio focus lost — stopping playback")
                stop()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                audioTrack?.setVolume(0.3f)
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                audioTrack?.setVolume(1.0f)
            }
        }
    }
}

// Extension methods for mute/unmute
