package com.fayza.assistant.ai

import android.content.Context
import com.fayza.assistant.apps.AppLauncher
import com.fayza.assistant.models.CommandType
import com.fayza.assistant.models.VoiceCommand
import com.fayza.assistant.utils.Logger

object DynamicDecisionEngine {
    suspend fun execute(context: Context, command: VoiceCommand): String {
        return when (command.type) {
            CommandType.OPEN_APP -> {
                val app = command.args["app"] ?: ""
                if (AppLauncher.launch(context, app)) "$app খুলছি"
                else "অ্যাপ পাওয়া যায়নি"
            }
            else -> ""
        }
    }
}
