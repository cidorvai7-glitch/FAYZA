package com.fayza.assistant.ai.agent

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/**
 * AgentMemory — ব্যবহারকারীর অভ্যাস এবং প্যাটার্ন SharedPreferences-এ JSON হিসেবে সংরক্ষণ করে।
 * এটি HADIA-কে ব্যক্তিগতকৃত পরামর্শ দিতে সাহায্য করে।
 *
 * ব্যবহার:
 *   AgentMemory.init(context)
 *   AgentMemory.recordTaskCompletion("open_app", mapOf("name" to "YouTube"))
 */
object AgentMemory {

    private const val PREF_NAME = "hadia_agent_memory"
    private const val KEY_APP_USAGE = "app_usage_counts"       // JSONObject: {appName: count}
    private const val KEY_CONTACT_USAGE = "contact_call_counts" // JSONObject: {contact: count}
    private const val KEY_HOURLY_PATTERNS = "hourly_patterns"   // JSONObject: {hour: mostCommonTask}
    private const val KEY_TASK_LOG = "task_log"                 // JSONArray of task records

    private const val MAX_LOG_SIZE = 500 // সর্বোচ্চ কতটি task সংরক্ষণ করব

    private lateinit var prefs: SharedPreferences

    // ─── Init ─────────────────────────────────────────────────────────────────

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    // ─── Public API ───────────────────────────────────────────────────────────

    /**
     * সফলভাবে সম্পন্ন হওয়া একটি task record করে।
     * @param tool  tool এর নাম, যেমন "open_app"
     * @param args  tool-এর arguments
     */
    fun recordTaskCompletion(tool: String, args: Map<String, Any>) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

        // App usage track
        if (tool == "open_app") {
            val appName = args["name"]?.toString() ?: return
            incrementCount(KEY_APP_USAGE, appName)
        }

        // Contact call/message track
        if (tool in listOf("make_call", "make_whatsapp_call", "send_whatsapp_message", "send_sms")) {
            val contact = args["contact"]?.toString() ?: return
            incrementCount(KEY_CONTACT_USAGE, contact)
        }

        // Hourly pattern: এই ঘণ্টায় সবচেয়ে বেশি কোন tool চলে?
        updateHourlyPattern(hour, tool)

        // Full task log
        appendTaskLog(tool, args, hour)
    }

    /**
     * সবচেয়ে বেশি ব্যবহার করা Apps-এর তালিকা (সর্বোচ্চ → নিম্ন ক্রমে)।
     */
    fun getFrequentApps(): List<String> {
        return getSortedKeys(KEY_APP_USAGE)
    }

    /**
     * সবচেয়ে বেশি call/message করা contacts-এর তালিকা।
     */
    fun getFrequentContacts(): List<String> {
        return getSortedKeys(KEY_CONTACT_USAGE)
    }

    /**
     * ঘণ্টা অনুযায়ী সাধারণ tasks এর map।
     * Key = ঘণ্টা (0-23), Value = সেই ঘণ্টায় সবচেয়ে বেশি করা tool নাম।
     */
    fun getDailyPatterns(): Map<Int, String> {
        val json = getJsonObject(KEY_HOURLY_PATTERNS)
        val result = mutableMapOf<Int, String>()
        json.keys().forEach { key ->
            val hour = key.toIntOrNull() ?: return@forEach
            result[hour] = json.optString(key, "")
        }
        return result
    }

    /**
     * সমস্ত সংরক্ষিত memory মুছে দেয়।
     */
    fun clearMemory() {
        prefs.edit().clear().apply()
    }

    // ─── Private Helpers ──────────────────────────────────────────────────────

    /** কোনো key-এর count এক বাড়ায় */
    private fun incrementCount(storeKey: String, itemKey: String) {
        val json = getJsonObject(storeKey)
        val current = json.optInt(itemKey, 0)
        json.put(itemKey, current + 1)
        saveJsonObject(storeKey, json)
    }

    /** এই ঘণ্টায় কোন tool বেশি হচ্ছে তা update করে */
    private fun updateHourlyPattern(hour: Int, tool: String) {
        // hourly_detail: ঘণ্টার tool frequency রাখি একটি nested JSON-এ
        val detailKey = "hourly_detail_$hour"
        val detail = getJsonObject(detailKey)
        val count = detail.optInt(tool, 0) + 1
        detail.put(tool, count)
        saveJsonObject(detailKey, detail)

        // সবচেয়ে বেশি count-এর tool টি hourly_patterns-এ save করি
        var maxTool = tool
        var maxCount = count
        detail.keys().forEach { t ->
            val c = detail.optInt(t, 0)
            if (c > maxCount) { maxCount = c; maxTool = t }
        }
        val patterns = getJsonObject(KEY_HOURLY_PATTERNS)
        patterns.put(hour.toString(), maxTool)
        saveJsonObject(KEY_HOURLY_PATTERNS, patterns)
    }

    /** সম্পূর্ণ task log-এ একটি entry যোগ করে */
    private fun appendTaskLog(tool: String, args: Map<String, Any>, hour: Int) {
        val log = getJsonArray(KEY_TASK_LOG)

        // MAX_LOG_SIZE পূর্ণ হলে পুরনো entry সরাই
        while (log.length() >= MAX_LOG_SIZE) {
            // প্রথমটি সরানোর জন্য নতুন array তৈরি (JSONArray remove API-21+)
            val temp = JSONArray()
            for (i in 1 until log.length()) temp.put(log.get(i))
            prefs.edit().putString(KEY_TASK_LOG, temp.toString()).apply()
            break
        }

        val entry = JSONObject().apply {
            put("tool", tool)
            put("args", JSONObject(args.mapValues { it.value.toString() }))
            put("hour", hour)
            put("timestamp", System.currentTimeMillis())
        }
        log.put(entry)
        prefs.edit().putString(KEY_TASK_LOG, log.toString()).apply()
    }

    /** Count অনুযায়ী sorted key list */
    private fun getSortedKeys(storeKey: String): List<String> {
        val json = getJsonObject(storeKey)
        return json.keys().asSequence()
            .sortedByDescending { json.optInt(it, 0) }
            .toList()
    }

    private fun getJsonObject(key: String): JSONObject {
        val raw = prefs.getString(key, null) ?: return JSONObject()
        return try { JSONObject(raw) } catch (e: Exception) { JSONObject() }
    }

    private fun getJsonArray(key: String): JSONArray {
        val raw = prefs.getString(key, null) ?: return JSONArray()
        return try { JSONArray(raw) } catch (e: Exception) { JSONArray() }
    }

    private fun saveJsonObject(key: String, obj: JSONObject) {
        prefs.edit().putString(key, obj.toString()).apply()
    }
}
