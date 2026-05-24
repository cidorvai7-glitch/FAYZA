package com.fayza.assistant.models

import android.graphics.Rect

enum class ActionType {
    CLICK_TEXT, CLICK_DESC, CLICK_COORDS,
    TYPE_TEXT, SCROLL_DOWN, SCROLL_UP,
    BACK, HOME, RECENT_APPS, LAUNCH_APP,
    FIND_TEXT, FIND_DESC, READ_SCREEN, GET_PACKAGE,
    PRESS_BACK, PRESS_HOME
}

data class ActionModel(
    val type: ActionType,
    val target: String = "",
    val value: String = "",
    val x: Int = -1,
    val y: Int = -1,
    val params: Map<String, String> = emptyMap(),
    var result: String = ""
)

data class AppModel(
    val name: String,
    val packageName: String,
    val label: String
)

data class ScreenNodeModel(
    val text: String?,
    val contentDesc: String?,
    val className: String?,
    val isClickable: Boolean,
    val isEditable: Boolean,
    val bounds: Rect?,
    val viewId: String?
)

data class AIStateModel(
    val state: String = "IDLE",
    val statusMessage: String = "প্রস্তুত",
    val isConnected: Boolean = false,
    val isMicActive: Boolean = false,
    val amplitude: Float = 0f
)

data class VoiceCommand(
    val raw: String,
    val type: CommandType,
    val args: Map<String, String> = emptyMap(),
    val timestamp: Long = System.currentTimeMillis()
)

enum class CommandType {
    OPEN_APP, CALL, WHATSAPP_CALL, WHATSAPP_MSG,
    SMS, YOUTUBE_PLAY, SPOTIFY_PLAY,
    FLASHLIGHT_ON, FLASHLIGHT_OFF,
    VOLUME_UP, VOLUME_DOWN,
    SCREEN_ACTION, NAVIGATE, CONVERSATION,
    CALL_PRIME, UNKNOWN
}
