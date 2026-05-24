package com.fayza.assistant.utils

object Constants {
    const val GEMINI_MODEL = "models/gemini-2.5-flash-native-audio-preview-12-2025"
    const val GEMINI_WS_BASE = "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1alpha.GenerativeService.BidiGenerateContent"
    const val GEMINI_VOICE = "Aoede"
    const val SAMPLE_RATE_IN = 16000
    const val SAMPLE_RATE_OUT = 24000

    const val PREFS_NAME = "fayza_prefs"
    const val KEY_API_KEY = "api_key"
    const val KEY_USER_NAME = "user_name"
    const val KEY_PERSONALITY = "personality"
    const val KEY_WAKE_WORD = "wake_word"
    const val KEY_PRIME_NAME = "prime_name"
    const val KEY_PRIME_NUMBER = "prime_number"
    const val DEFAULT_WAKE_WORD = "ফাইজা"
    const val DEFAULT_USER_NAME = "বস"

    const val NOTIF_CHANNEL_VOICE = "fayza_voice_channel"
    const val NOTIF_CHANNEL_OVERLAY = "fayza_overlay_channel"
    const val NOTIF_ID_VOICE = 1001
    const val NOTIF_ID_OVERLAY = 1002

    const val ACTION_SHOW_OVERLAY = "SHOW_OVERLAY"
    const val ACTION_HIDE_OVERLAY = "HIDE_OVERLAY"
    const val ACTION_START_LISTENING = "START_LISTENING"
    const val ACTION_STOP_LISTENING = "STOP_LISTENING"
    const val ACTION_TOOL_RESULT = "TOOL_RESULT"

    const val STATE_IDLE = "IDLE"
    const val STATE_LISTENING = "LISTENING"
    const val STATE_THINKING = "THINKING"
    const val STATE_SPEAKING = "SPEAKING"
    const val STATE_ACTING = "ACTING"

    const val TOOL_OPEN_APP = "open_app"
    const val TOOL_MAKE_CALL = "make_call"
    const val TOOL_WHATSAPP_MSG = "send_whatsapp_message"
    const val TOOL_WHATSAPP_CALL = "make_whatsapp_call"
    const val TOOL_SEND_SMS = "send_sms"
    const val TOOL_YOUTUBE = "play_youtube"
    const val TOOL_SPOTIFY = "play_spotify"
    const val TOOL_SCREENSHOT = "take_screenshot"
    const val TOOL_VOLUME = "set_volume"
    const val TOOL_FLASHLIGHT = "toggle_flashlight"
    const val TOOL_WIFI = "toggle_wifi"
    const val TOOL_BLUETOOTH = "toggle_bluetooth"
    const val TOOL_BRIGHTNESS = "set_brightness"
    const val TOOL_SILENT = "toggle_silent_mode"
    const val TOOL_REBOOT = "reboot_device"
    const val TOOL_WEBSITE = "open_website"
    const val TOOL_PHONE_STATUS = "get_phone_status"
    const val TOOL_READ_SCREEN = "read_screen"
    const val TOOL_CLICK = "click_element"
    const val TOOL_TYPE = "type_text"
    const val TOOL_SCROLL = "scroll"
    const val TOOL_TRANSLATE = "translate_screen"
    const val TOOL_ALARM = "set_alarm"
    const val TOOL_CONTACTS = "search_contacts"
    const val TOOL_CALL_PRIME = "call_prime_contact"
}
