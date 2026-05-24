package com.fayza.assistant.ai.agent

import android.content.Context
import com.fayza.assistant.service.AccessibilityHelperService
import com.fayza.assistant.automation.CallAutomation
import com.fayza.assistant.screenvision.ScreenTranslator
import com.fayza.assistant.system.SystemController

/**
 * AgentCore — প্রতিটি tool call receive করে এবং সঠিক system function-এ delegate করে।
 * Result সবসময় বাংলায় return করে।
 */
class AgentCore(private val context: Context) {

    private val systemController = SystemController(context)
    private val callAutomation = CallAutomation(context)
    private val screenTranslator = ScreenTranslator(context)

    fun executeTool(toolName: String, args: Map<String, Any>): String {
        return try {
            when (toolName) {

                // ── App & System ──────────────────────────────────────────────

                "open_app" -> {
                    val name = args.str("name")
                    systemController.openApp(name)
                    "\"$name\" অ্যাপ খোলা হয়েছে।"
                }

                "reboot_device" -> {
                    // FIX: reboot() now takes no extra context parameter
                    systemController.reboot()
                    "ফোন রিস্টার্ট করা হচ্ছে…"
                }

                "open_website" -> {
                    val url = args.str("url")
                    systemController.openWebsite(url)
                    "ওয়েবসাইট খোলা হয়েছে: $url"
                }

                "get_phone_status" -> {
                    // FIX: getPhoneStatus() now returns Map<String, Any>
                    val status = systemController.getPhoneStatus()
                    buildStatusMessage(status)
                }

                // ── Communication ─────────────────────────────────────────────

                "make_call" -> {
                    val contact = args.str("contact")
                    callAutomation.makeCall(contact)
                    "\"$contact\" কে ফোন করা হচ্ছে…"
                }

                "send_whatsapp_message" -> {
                    val contact = args.str("contact")
                    val message = args.str("message")
                    callAutomation.sendWhatsApp(contact, message)
                    "\"$contact\" কে WhatsApp মেসেজ পাঠানো হয়েছে।"
                }

                "make_whatsapp_call" -> {
                    val contact = args.str("contact")
                    callAutomation.whatsappCall(contact)
                    "\"$contact\" কে WhatsApp কল করা হচ্ছে…"
                }

                "send_sms" -> {
                    val contact = args.str("contact")
                    val message = args.str("message")
                    systemController.sendSMS(contact, message)
                    "\"$contact\" কে SMS পাঠানো হয়েছে।"
                }

                "search_contacts" -> {
                    val name = args.str("name")
                    // FIX: searchContacts() now returns List<String>
                    val results = systemController.searchContacts(name)
                    if (results.isEmpty()) "\"$name\" নামে কোনো কন্ট্যাক্ট পাওয়া যায়নি।"
                    else "পাওয়া কন্ট্যাক্ট:\n${results.joinToString("\n") { "• $it" }}"
                }

                // ── Media ─────────────────────────────────────────────────────

                "play_youtube" -> {
                    val query = args.str("query")
                    systemController.openApp("youtube")
                    AccessibilityHelperService.typeText(query)
                    "YouTube-এ \"$query\" সার্চ করা হচ্ছে…"
                }

                "play_spotify" -> {
                    val query = args.str("query")
                    systemController.openApp("spotify")
                    AccessibilityHelperService.typeText(query)
                    "Spotify-তে \"$query\" সার্চ করা হচ্ছে…"
                }

                // ── Hardware Controls ─────────────────────────────────────────

                "take_screenshot" -> {
                    // FIX: takeScreenshot() returns Boolean, not a path String
                    val success = systemController.takeScreenshot()
                    if (success) "স্ক্রিনশট নেওয়া হয়েছে।"
                    else "স্ক্রিনশট নিতে সমস্যা হয়েছে। Accessibility Service চালু আছে কিনা দেখুন।"
                }

                "set_volume" -> {
                    val level = args.int("level").coerceIn(0, 15)
                    systemController.setVolume(level)
                    "ভলিউম $level এ সেট করা হয়েছে।"
                }

                "toggle_flashlight" -> {
                    val on = args.bool("on")
                    systemController.setFlashlight(on)
                    if (on) "ফ্ল্যাশলাইট চালু করা হয়েছে।" else "ফ্ল্যাশলাইট বন্ধ করা হয়েছে।"
                }

                "toggle_wifi" -> {
                    val on = args.bool("on")
                    systemController.setWifi(on)
                    if (on) "Wi-Fi সেটিংস খোলা হয়েছে।" else "Wi-Fi সেটিংস খোলা হয়েছে।"
                }

                "toggle_bluetooth" -> {
                    val on = args.bool("on")
                    systemController.setBluetooth(on)
                    if (on) "Bluetooth চালু করা হয়েছে।" else "Bluetooth বন্ধ করা হয়েছে।"
                }

                "set_brightness" -> {
                    val level = args.int("level").coerceIn(0, 255)
                    systemController.setBrightness(level)
                    "স্ক্রিনের উজ্জ্বলতা $level এ সেট করা হয়েছে।"
                }

                "toggle_silent_mode" -> {
                    val on = args.bool("on")
                    systemController.setSilentMode(on)
                    if (on) "সাইলেন্ট মোড চালু করা হয়েছে।" else "সাইলেন্ট মোড বন্ধ করা হয়েছে।"
                }

                // ── Accessibility Actions ─────────────────────────────────────

                "read_screen" -> {
                    // FIX: call static companion method
                    val text = AccessibilityHelperService.getScreenText()
                    if (text.isBlank()) "স্ক্রিনে কোনো পড়ার মতো টেক্সট পাওয়া যায়নি।"
                    else "স্ক্রিনে লেখা আছে:\n$text"
                }

                "click_element" -> {
                    val text = args.str("text")
                    // FIX: call static companion method
                    val success = AccessibilityHelperService.clickElement(text)
                    if (success) "\"$text\" বাটনে ক্লিক করা হয়েছে।"
                    else "\"$text\" উপাদানটি স্ক্রিনে খুঁজে পাওয়া যায়নি।"
                }

                "type_text" -> {
                    val text = args.str("text")
                    // FIX: call static companion method
                    AccessibilityHelperService.typeText(text)
                    "টেক্সট টাইপ করা হয়েছে: \"$text\""
                }

                "scroll" -> {
                    val direction = args.str("direction").lowercase()
                    // FIX: call static companion method with direction string
                    AccessibilityHelperService.scroll(direction)
                    val dirBn = when (direction) {
                        "up"    -> "উপরে"
                        "down"  -> "নিচে"
                        "left"  -> "বামে"
                        "right" -> "ডানে"
                        else    -> direction
                    }
                    "স্ক্রিন $dirBn স্ক্রোল করা হয়েছে।"
                }

                "translate_screen" -> {
                    // FIX: call translate() synchronous wrapper
                    val translated = screenTranslator.translate()
                    "অনুবাদ:\n$translated"
                }

                // ── Utilities ─────────────────────────────────────────────────

                "set_alarm" -> {
                    val time = args.str("time")
                    systemController.setAlarm(time)
                    "$time টায় অ্যালার্ম সেট করা হয়েছে।"
                }

                else -> "\"$toolName\" নামের কোনো tool HADIA-তে নেই।"
            }
        } catch (e: IllegalArgumentException) {
            "ভুল তথ্য দেওয়া হয়েছে: ${e.message}"
        } catch (e: SecurityException) {
            "এই কাজটি করার অনুমতি নেই। দয়া করে প্রয়োজনীয় permission দিন।"
        } catch (e: Exception) {
            "\"$toolName\" চালাতে সমস্যা হয়েছে: ${e.localizedMessage ?: "অজানা ত্রুটি"}"
        }
    }

    // ─── Private Helpers ──────────────────────────────────────────────────────

    private fun buildStatusMessage(status: Map<String, Any>): String {
        val battery  = status["battery"]     ?: "অজানা"
        val ram      = status["ram"]         ?: "অজানা"
        val temp     = status["temperature"] ?: "অজানা"
        val charging = if (status["charging"] == true) "চার্জ হচ্ছে ⚡" else "চার্জ হচ্ছে না"
        return """
            📱 ফোনের অবস্থা:
            🔋 ব্যাটারি: $battery% ($charging)
            💾 RAM: $ram
            🌡️ তাপমাত্রা: $temp°C
        """.trimIndent()
    }

    private fun Map<String, Any>.str(key: String): String =
        this[key]?.toString()
            ?: throw IllegalArgumentException("\"$key\" প্যারামিটার দেওয়া হয়নি")

    private fun Map<String, Any>.int(key: String): Int =
        when (val v = this[key]) {
            is Int    -> v
            is Long   -> v.toInt()
            is Double -> v.toInt()
            is String -> v.toIntOrNull()
                ?: throw IllegalArgumentException("\"$key\" একটি সংখ্যা হওয়া উচিত")
            else -> throw IllegalArgumentException("\"$key\" প্যারামিটার পাওয়া যায়নি")
        }

    private fun Map<String, Any>.bool(key: String): Boolean =
        when (val v = this[key]) {
            is Boolean -> v
            is String  -> v.lowercase() == "true"
            else -> throw IllegalArgumentException("\"$key\" প্যারামিটার পাওয়া যায়নি")
        }
}
