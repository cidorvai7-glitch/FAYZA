package com.fayza.assistant.proactive

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.app.ActivityManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * ContextEngine — প্রতি 60 সেকেন্ডে ফোনের বর্তমান অবস্থা (context) সংগ্রহ করে
 * এবং callback-এর মাধ্যমে ProactiveAgent-কে জানায়।
 *
 * Collected context keys:
 *   battery         (Int)     - ব্যাটারি শতকরা (0-100)
 *   charging        (Boolean) - চার্জ হচ্ছে কিনা
 *   temperature     (Float)   - তাপমাত্রা ডিগ্রি সেলসিয়াসে
 *   hour            (Int)     - বর্তমান ঘণ্টা (0-23)
 *   running_apps    (List)    - চলমান অ্যাপের package নাম
 *   network         (Boolean) - ইন্টারনেট সংযোগ আছে কিনা
 */
class ContextEngine(private val context: Context) {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var monitoringJob: Job? = null

    companion object {
        private const val POLL_INTERVAL_MS = 60_000L // 60 সেকেন্ড
    }

    // ─── Public API ───────────────────────────────────────────────────────────

    /**
     * Context monitoring শুরু করে।
     * @param onContext প্রতি poll-এ context map দিয়ে callback করা হয়
     */
    fun startMonitoring(onContext: (Map<String, Any>) -> Unit) {
        if (monitoringJob?.isActive == true) return // ইতিমধ্যে চলছে

        monitoringJob = scope.launch {
            while (isActive) {
                try {
                    val ctx = collectContext()
                    onContext(ctx)
                } catch (e: Exception) {
                    // Silent — monitoring নিরবচ্ছিন্ন রাখি
                }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    /**
     * Context monitoring বন্ধ করে।
     */
    fun stopMonitoring() {
        monitoringJob?.cancel()
        monitoringJob = null
    }

    // ─── Context Collectors ───────────────────────────────────────────────────

    /** ব্যাটারি শতকরা (0-100) */
    fun getBatteryLevel(): Int {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
    }

    /** ফোন চার্জ হচ্ছে কিনা */
    fun isPhoneCharging(): Boolean {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return false
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        return status == BatteryManager.BATTERY_STATUS_CHARGING ||
               status == BatteryManager.BATTERY_STATUS_FULL
    }

    /**
     * ব্যাটারির তাপমাত্রা ডিগ্রি সেলসিয়াসে।
     * Android battery temperature দেয় দশমিকের জায়গায় (270 = 27.0°C)
     */
    fun getPhoneTemperature(): Float {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return 0f
        val rawTemp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
        return rawTemp / 10f // দশমিক রূপে রূপান্তর
    }

    /** বর্তমান ঘণ্টা (0-23) */
    fun getCurrentHour(): Int {
        return Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    }

    /**
     * বর্তমানে চলমান অ্যাপগুলোর package নাম।
     * ActivityManager.getRunningAppProcesses() ব্যবহার করে।
     */
    fun getRunningApps(): List<String> {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return emptyList()
        return am.runningAppProcesses
            ?.filter { it.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND_SERVICE }
            ?.map { it.processName }
            ?: emptyList()
    }

    /** ইন্টারনেট সংযোগ আছে কিনা */
    fun isNetworkConnected(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } else {
            @Suppress("DEPRECATION")
            cm.activeNetworkInfo?.isConnected == true
        }
    }

    // ─── Private ──────────────────────────────────────────────────────────────

    private fun collectContext(): Map<String, Any> = mapOf(
        "battery"       to getBatteryLevel(),
        "charging"      to isPhoneCharging(),
        "temperature"   to getPhoneTemperature(),
        "hour"          to getCurrentHour(),
        "running_apps"  to getRunningApps(),
        "network"       to isNetworkConnected()
    )
}
