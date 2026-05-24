package com.fayza.assistant.ai.agent

import org.json.JSONArray
import org.json.JSONObject

/**
 * ToolRegistry — সমস্ত Gemini Function Calling tool definition এখানে register করা আছে।
 * getAllToolDefinitions() call করলে Gemini API-তে পাঠানোর জন্য ready list পাওয়া যাবে।
 */
object ToolRegistry {

    fun getAllToolDefinitions(): List<JSONObject> {
        return listOf(
            buildTool(
                name = "open_app",
                description = "নাম দিয়ে ফোনের যেকোনো অ্যাপ খোলে",
                properties = mapOf(
                    "name" to param("string", "খুলতে চাওয়া অ্যাপের নাম, যেমন: WhatsApp, YouTube, Settings")
                ),
                required = listOf("name")
            ),

            buildTool(
                name = "make_call",
                description = "কোনো কন্ট্যাক্টকে ফোন কল করে",
                properties = mapOf(
                    "contact" to param("string", "কন্ট্যাক্টের নাম বা ফোন নম্বর")
                ),
                required = listOf("contact")
            ),

            buildTool(
                name = "send_whatsapp_message",
                description = "WhatsApp-এ কাউকে মেসেজ পাঠায়",
                properties = mapOf(
                    "contact" to param("string", "WhatsApp কন্ট্যাক্টের নাম বা নম্বর"),
                    "message" to param("string", "পাঠানোর মেসেজ টেক্সট")
                ),
                required = listOf("contact", "message")
            ),

            buildTool(
                name = "make_whatsapp_call",
                description = "WhatsApp-এর মাধ্যমে ভয়েস কল করে",
                properties = mapOf(
                    "contact" to param("string", "WhatsApp কন্ট্যাক্টের নাম বা নম্বর")
                ),
                required = listOf("contact")
            ),

            buildTool(
                name = "send_sms",
                description = "কাউকে SMS পাঠায়",
                properties = mapOf(
                    "contact" to param("string", "কন্ট্যাক্টের নাম বা ফোন নম্বর"),
                    "message" to param("string", "পাঠানোর SMS টেক্সট")
                ),
                required = listOf("contact", "message")
            ),

            buildTool(
                name = "play_youtube",
                description = "YouTube-এ কোনো ভিডিও সার্চ করে চালায়",
                properties = mapOf(
                    "query" to param("string", "YouTube-এ যা সার্চ করতে চাও, যেমন: Bangla song, tutorial")
                ),
                required = listOf("query")
            ),

            buildTool(
                name = "play_spotify",
                description = "Spotify-তে গান বা পডকাস্ট চালায়",
                properties = mapOf(
                    "query" to param("string", "Spotify-তে যা সার্চ করতে চাও, যেমন: শিলাজিৎ, Arijit Singh")
                ),
                required = listOf("query")
            ),

            buildTool(
                name = "take_screenshot",
                description = "বর্তমান স্ক্রিনের স্ক্রিনশট নেয়",
                properties = emptyMap(),
                required = emptyList()
            ),

            buildTool(
                name = "set_volume",
                description = "ফোনের ভলিউম সেট করে (0 থেকে 15 এর মধ্যে)",
                properties = mapOf(
                    "level" to param("integer", "ভলিউম লেভেল, 0 = নিঃশব্দ, 15 = সর্বোচ্চ")
                ),
                required = listOf("level")
            ),

            buildTool(
                name = "toggle_flashlight",
                description = "ফোনের ফ্ল্যাশলাইট চালু বা বন্ধ করে",
                properties = mapOf(
                    "on" to param("boolean", "true হলে চালু, false হলে বন্ধ")
                ),
                required = listOf("on")
            ),

            buildTool(
                name = "toggle_wifi",
                description = "Wi-Fi চালু বা বন্ধ করে",
                properties = mapOf(
                    "on" to param("boolean", "true হলে Wi-Fi চালু, false হলে বন্ধ")
                ),
                required = listOf("on")
            ),

            buildTool(
                name = "toggle_bluetooth",
                description = "Bluetooth চালু বা বন্ধ করে",
                properties = mapOf(
                    "on" to param("boolean", "true হলে Bluetooth চালু, false হলে বন্ধ")
                ),
                required = listOf("on")
            ),

            buildTool(
                name = "set_brightness",
                description = "স্ক্রিনের উজ্জ্বলতা সেট করে (0 থেকে 255 এর মধ্যে)",
                properties = mapOf(
                    "level" to param("integer", "উজ্জ্বলতার মাত্রা, 0 = সবচেয়ে কম, 255 = সবচেয়ে বেশি")
                ),
                required = listOf("level")
            ),

            buildTool(
                name = "toggle_silent_mode",
                description = "ফোনের সাইলেন্ট মোড চালু বা বন্ধ করে",
                properties = mapOf(
                    "on" to param("boolean", "true হলে সাইলেন্ট মোড চালু, false হলে বন্ধ")
                ),
                required = listOf("on")
            ),

            buildTool(
                name = "reboot_device",
                description = "ফোন রিস্টার্ট করে (root প্রয়োজন)",
                properties = emptyMap(),
                required = emptyList()
            ),

            buildTool(
                name = "open_website",
                description = "ব্রাউজারে একটি ওয়েবসাইট খোলে",
                properties = mapOf(
                    "url" to param("string", "ওয়েবসাইটের URL, যেমন: https://google.com")
                ),
                required = listOf("url")
            ),

            buildTool(
                name = "get_phone_status",
                description = "ফোনের বর্তমান অবস্থা জানায়: ব্যাটারি, RAM, তাপমাত্রা",
                properties = emptyMap(),
                required = emptyList()
            ),

            buildTool(
                name = "read_screen",
                description = "বর্তমান স্ক্রিনে যা লেখা আছে তা পড়ে এবং return করে",
                properties = emptyMap(),
                required = emptyList()
            ),

            buildTool(
                name = "click_element",
                description = "স্ক্রিনের কোনো UI উপাদানে (বাটন, লিঙ্ক) ক্লিক করে",
                properties = mapOf(
                    "text" to param("string", "যে উপাদানে ক্লিক করতে হবে তার টেক্সট")
                ),
                required = listOf("text")
            ),

            buildTool(
                name = "type_text",
                description = "বর্তমান ইনপুট ফিল্ডে টেক্সট টাইপ করে",
                properties = mapOf(
                    "text" to param("string", "যে টেক্সট টাইপ করতে হবে")
                ),
                required = listOf("text")
            ),

            buildTool(
                name = "scroll",
                description = "স্ক্রিন স্ক্রোল করে নির্দিষ্ট দিকে",
                properties = mapOf(
                    "direction" to param("string", "স্ক্রোলের দিক: up, down, left অথবা right")
                ),
                required = listOf("direction")
            ),

            buildTool(
                name = "translate_screen",
                description = "বর্তমান স্ক্রিনের টেক্সট বাংলায় অনুবাদ করে",
                properties = emptyMap(),
                required = emptyList()
            ),

            buildTool(
                name = "set_alarm",
                description = "নির্দিষ্ট সময়ে অ্যালার্ম সেট করে",
                properties = mapOf(
                    "time" to param("string", "অ্যালার্মের সময়, HH:mm ফরম্যাটে যেমন: 07:30")
                ),
                required = listOf("time")
            ),

            buildTool(
                name = "search_contacts",
                description = "ফোনের কন্ট্যাক্ট লিস্টে নাম দিয়ে খোঁজে",
                properties = mapOf(
                    "name" to param("string", "যে কন্ট্যাক্ট খুঁজতে হবে তার নাম")
                ),
                required = listOf("name")
            )
        )
    }

    // ─── Private Builders ─────────────────────────────────────────────────────

    private fun param(type: String, description: String): JSONObject =
        JSONObject().apply {
            put("type", type)
            put("description", description)
        }

    private fun buildTool(
        name: String,
        description: String,
        properties: Map<String, JSONObject>,
        required: List<String>
    ): JSONObject {
        val propertiesObj = JSONObject()
        properties.forEach { (key, value) -> propertiesObj.put(key, value) }

        val parametersObj = JSONObject().apply {
            put("type", "object")
            put("properties", propertiesObj)
            put("required", JSONArray(required))
        }

        return JSONObject().apply {
            put("name", name)
            put("description", description)
            put("parameters", parametersObj)
        }
    }
}
