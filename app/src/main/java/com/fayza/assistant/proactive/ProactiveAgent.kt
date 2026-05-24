package com.fayza.assistant.proactive

import android.content.Context
import android.content.Intent
import com.fayza.assistant.ai.agent.AgentMemory
import com.fayza.assistant.ui.main.MainActivity

data class ProactiveSuggestion(
    val message: String,
    val type: SuggestionType,
    val actionTag: String? = null
)

enum class SuggestionType {
    BATTERY,
    TEMPERATURE,
    SLEEP_REMINDER,
    HABIT_APP,
    NETWORK
}

/**
 * FIX: start() now has no required parameter — uses a default internal broadcast callback.
 * AgentMemory.init() is called here so memory is always initialized.
 */
class ProactiveAgent(private val context: Context) {

    private val contextEngine = ContextEngine(context)
    private var onSuggestion: ((ProactiveSuggestion) -> Unit)? = null

    private val lastSuggestionTime = mutableMapOf<SuggestionType, Long>()

    companion object {
        private const val COOLDOWN_MS = 30 * 60 * 1000L
        private const val BATTERY_LOW_THRESHOLD = 20
        private const val TEMP_HIGH_THRESHOLD = 45f
        private const val SLEEP_START_HOUR = 23
        private const val SLEEP_END_HOUR = 4
    }

    // ─── Public API ───────────────────────────────────────────────────────────

    /**
     * FIX: No-arg start() — broadcasts suggestion via Intent to MainActivity.
     */
    fun start() {
        // Initialize AgentMemory if not done yet
        AgentMemory.init(context)

        // Default callback: broadcast to MainActivity
        this.onSuggestion = { suggestion ->
            val intent = Intent(MainActivity.ACTION_PROACTIVE_SUGGESTION).apply {
                putExtra(MainActivity.EXTRA_TEXT, suggestion.message)
            }
            context.sendBroadcast(intent)
        }

        contextEngine.startMonitoring { ctx ->
            analyzeContext(ctx)
        }
    }

    /**
     * Overload for callers that supply their own callback.
     */
    fun start(suggestionCallback: (ProactiveSuggestion) -> Unit) {
        AgentMemory.init(context)
        this.onSuggestion = suggestionCallback
        contextEngine.startMonitoring { ctx ->
            analyzeContext(ctx)
        }
    }

    fun stop() {
        contextEngine.stopMonitoring()
        onSuggestion = null
    }

    // ─── Context Analysis ─────────────────────────────────────────────────────

    private fun analyzeContext(ctx: Map<String, Any>) {
        checkBattery(ctx)
        checkTemperature(ctx)
        checkSleepTime(ctx)
        checkHabitApps(ctx)
    }

    private fun checkBattery(ctx: Map<String, Any>) {
        val battery = ctx["battery"] as? Int ?: return
        val charging = ctx["charging"] as? Boolean ?: return
        if (battery < BATTERY_LOW_THRESHOLD && !charging) {
            suggest(
                type = SuggestionType.BATTERY,
                message = "⚠️ ব্যাটারি মাত্র $battery% আছে! এখনই চার্জে দাও।"
            )
        }
    }

    private fun checkTemperature(ctx: Map<String, Any>) {
        val temp = ctx["temperature"] as? Float ?: return
        if (temp > TEMP_HIGH_THRESHOLD) {
            suggest(
                type = SuggestionType.TEMPERATURE,
                message = "🌡️ ফোন অনেক গরম হয়ে গেছে (${temp}°C)! একটু বিশ্রাম দাও।"
            )
        }
    }

    private fun checkSleepTime(ctx: Map<String, Any>) {
        val hour = ctx["hour"] as? Int ?: return
        val isLateNight = hour >= SLEEP_START_HOUR || hour <= SLEEP_END_HOUR
        if (isLateNight) {
            val timeMsg = if (hour >= SLEEP_START_HOUR) "রাত ${hour}টা" else "ভোর ${hour}টা"
            suggest(
                type = SuggestionType.SLEEP_REMINDER,
                message = "😴 এখন $timeMsg বাজে। এত রাতে জেগে আছ? ঘুমাও!"
            )
        }
    }

    private fun checkHabitApps(ctx: Map<String, Any>) {
        val hour = ctx["hour"] as? Int ?: return
        val runningApps = (ctx["running_apps"] as? List<*>)
            ?.filterIsInstance<String>() ?: emptyList()

        val patterns = AgentMemory.getDailyPatterns()
        val habitTool = patterns[hour] ?: return
        if (!habitTool.startsWith("open_app")) return

        val frequentApps = AgentMemory.getFrequentApps()
        val targetApp = frequentApps.firstOrNull() ?: return
        val alreadyRunning = runningApps.any { it.contains(targetApp, ignoreCase = true) }
        if (alreadyRunning) return

        suggest(
            type = SuggestionType.HABIT_APP,
            message = "📱 রোজ এই সময়ে তুমি $targetApp ব্যবহার করো। এখন চালু করব?",
            actionTag = "open_app:$targetApp"
        )
    }

    // ─── Suggestion Dispatcher ────────────────────────────────────────────────

    private fun suggest(type: SuggestionType, message: String, actionTag: String? = null) {
        val now = System.currentTimeMillis()
        val lastTime = lastSuggestionTime[type] ?: 0L
        if (now - lastTime < COOLDOWN_MS) return

        lastSuggestionTime[type] = now
        val suggestion = ProactiveSuggestion(message = message, type = type, actionTag = actionTag)
        onSuggestion?.invoke(suggestion)
    }
}
