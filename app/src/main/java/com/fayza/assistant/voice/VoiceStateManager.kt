package com.fayza.assistant.voice

import androidx.lifecycle.MutableLiveData

enum class HadiaState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    ACTING
}

object VoiceStateManager {

    val currentState: MutableLiveData<HadiaState> = MutableLiveData(HadiaState.IDLE)

    fun setIdle() {
        currentState.postValue(HadiaState.IDLE)
    }

    fun setListening() {
        currentState.postValue(HadiaState.LISTENING)
    }

    fun setThinking() {
        currentState.postValue(HadiaState.THINKING)
    }

    fun setSpeaking() {
        currentState.postValue(HadiaState.SPEAKING)
    }

    fun setActing() {
        currentState.postValue(HadiaState.ACTING)
    }

    fun isAiSpeaking(): Boolean {
        return currentState.value == HadiaState.SPEAKING
    }

    fun getStatusText(): String {
        return when (currentState.value) {
            HadiaState.IDLE      -> "অপেক্ষায় আছি..."
            HadiaState.LISTENING -> "শুনছি..."
            HadiaState.THINKING  -> "ভাবছি..."
            HadiaState.SPEAKING  -> "বলছি..."
            HadiaState.ACTING    -> "কাজ করছি..."
            null                 -> "অপেক্ষায় আছি..."
        }
    }
}
