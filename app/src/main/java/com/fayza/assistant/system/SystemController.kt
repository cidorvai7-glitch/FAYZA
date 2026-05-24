package com.fayza.assistant.system

import android.app.ActivityManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.Cursor
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.Settings
import android.telephony.SmsManager
import android.util.Log
import com.fayza.assistant.apps.InstalledAppsManager
import java.util.Calendar

class SystemController(private val context: Context) {

    companion object {
        private const val TAG = "SystemController"
    }

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val appsManager = InstalledAppsManager(context)
    private var torchCameraId: String? = null

    init {
        torchCameraId = cameraManager.cameraIdList.firstOrNull { id ->
            cameraManager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }

    // ─── App & Web ────────────────────────────────────────────────────────────

    fun openApp(name: String): Boolean {
        return try {
            val app = appsManager.findApp(name)
                ?: run {
                    Log.w(TAG, "অ্যাপ পাওয়া যায়নি: $name")
                    return false
                }
            appsManager.launchApp(app.packageName)
        } catch (e: Exception) {
            Log.e(TAG, "openApp ত্রুটি: ${e.message}")
            false
        }
    }

    fun openWebsite(url: String): Boolean {
        return try {
            val formattedUrl = if (url.startsWith("http")) url else "https://$url"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(formattedUrl)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "openWebsite ত্রুটি: ${e.message}")
            false
        }
    }

    // ─── Flashlight ───────────────────────────────────────────────────────────

    fun setFlashlight(on: Boolean): Boolean {
        return try {
            val cameraId = torchCameraId ?: return false
            cameraManager.setTorchMode(cameraId, on)
            true
        } catch (e: Exception) {
            Log.e(TAG, "setFlashlight ত্রুটি: ${e.message}")
            false
        }
    }

    // ─── Volume ───────────────────────────────────────────────────────────────

    fun setVolume(level: Int): Boolean {
        return try {
            val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val clampedLevel = level.coerceIn(0, maxVolume)
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, clampedLevel, AudioManager.FLAG_SHOW_UI)
            true
        } catch (e: Exception) {
            Log.e(TAG, "setVolume ত্রুটি: ${e.message}")
            false
        }
    }

    fun volumeUp(): Boolean {
        return try {
            audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                AudioManager.ADJUST_RAISE,
                AudioManager.FLAG_SHOW_UI,
            )
            true
        } catch (e: Exception) {
            Log.e(TAG, "volumeUp ত্রুটি: ${e.message}")
            false
        }
    }

    fun volumeDown(): Boolean {
        return try {
            audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                AudioManager.ADJUST_LOWER,
                AudioManager.FLAG_SHOW_UI,
            )
            true
        } catch (e: Exception) {
            Log.e(TAG, "volumeDown ত্রুটি: ${e.message}")
            false
        }
    }

    // ─── Wi-Fi ────────────────────────────────────────────────────────────────

    fun setWifi(on: Boolean): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "setWifi ত্রুটি: ${e.message}")
            false
        }
    }

    // ─── Bluetooth ────────────────────────────────────────────────────────────

    @Suppress("MissingPermission", "DEPRECATION")
    fun setBluetooth(on: Boolean): Boolean {
        return try {
            val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
            val adapter: BluetoothAdapter = bluetoothManager.adapter ?: return false
            if (on) adapter.enable() else adapter.disable()
            true
        } catch (e: Exception) {
            Log.e(TAG, "setBluetooth ত্রুটি: ${e.message}")
            false
        }
    }

    // ─── Silent Mode ──────────────────────────────────────────────────────────

    fun setSilentMode(on: Boolean): Boolean {
        return try {
            audioManager.ringerMode = if (on) AudioManager.RINGER_MODE_SILENT
            else AudioManager.RINGER_MODE_NORMAL
            true
        } catch (e: Exception) {
            Log.e(TAG, "setSilentMode ত্রুটি: ${e.message}")
            false
        }
    }

    // ─── Brightness ───────────────────────────────────────────────────────────

    fun setBrightness(level: Int): Boolean {
        return try {
            val clampedLevel = level.coerceIn(0, 255)
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                clampedLevel,
            )
            true
        } catch (e: Exception) {
            Log.e(TAG, "setBrightness ত্রুটি: ${e.message}")
            false
        }
    }

    // ─── Screenshot ───────────────────────────────────────────────────────────

    fun takeScreenshot(): Boolean {
        return try {
            val service = com.fayza.assistant.service.AccessibilityHelperService.instance
            if (service != null) {
                service.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
            } else {
                Log.w(TAG, "AccessibilityService চালু নেই")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "takeScreenshot ত্রুটি: ${e.message}")
            false
        }
    }

    // ─── Reboot ───────────────────────────────────────────────────────────────

    // FIX: removed extra Context parameter — class already holds context
    fun reboot(): Boolean {
        return try {
            Runtime.getRuntime().exec(arrayOf("su", "-c", "reboot"))
            true
        } catch (e: Exception) {
            Log.e(TAG, "reboot ত্রুটি (root প্রয়োজন): ${e.message}")
            false
        }
    }

    // ─── Phone Status ─────────────────────────────────────────────────────────

    // FIX: return Map<String, Any> to match AgentCore.buildStatusMessage() expectation
    fun getPhoneStatus(): Map<String, Any> {
        return try {
            val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val batteryLevel = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            val isCharging = batteryManager.isCharging

            val tempIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val temperature = (tempIntent?.getIntExtra("temperature", 0) ?: 0) / 10.0

            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            activityManager.getMemoryInfo(memInfo)
            val availableRam = memInfo.availMem / (1024 * 1024)
            val totalRam = memInfo.totalMem / (1024 * 1024)
            val usedRam = totalRam - availableRam

            mapOf(
                "battery" to batteryLevel,
                "charging" to isCharging,
                "temperature" to temperature,
                "ram" to "${usedRam}MB / ${totalRam}MB"
            )
        } catch (e: Exception) {
            Log.e(TAG, "getPhoneStatus ত্রুটি: ${e.message}")
            mapOf(
                "battery" to 0,
                "charging" to false,
                "temperature" to 0.0,
                "ram" to "অজানা"
            )
        }
    }

    // ─── Alarm ───────────────────────────────────────────────────────────────

    fun setAlarm(time: String): Boolean {
        return try {
            val parts = time.split(":").map { it.trim().toIntOrNull() ?: 0 }
            val hour = parts.getOrNull(0) ?: 0
            val minute = parts.getOrNull(1) ?: 0
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour)
                putExtra(AlarmClock.EXTRA_MINUTES, minute)
                putExtra(AlarmClock.EXTRA_MESSAGE, "HADIA অ্যালার্ম")
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            Log.e(TAG, "setAlarm ত্রুটি: ${e.message}")
            false
        }
    }

    // ─── Contacts Search ──────────────────────────────────────────────────────

    // FIX: return List<String> to match AgentCore expectation
    fun searchContacts(name: String): List<String> {
        var cursor: Cursor? = null
        return try {
            cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                ),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%$name%"),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC",
            ) ?: return emptyList()

            if (!cursor.moveToFirst()) return emptyList()

            val results = mutableListOf<String>()
            var count = 0
            do {
                val contactName = cursor.getString(
                    cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME),
                )
                val number = cursor.getString(
                    cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER),
                )
                results.add("$contactName — $number")
                count++
            } while (cursor.moveToNext() && count < 3)

            results
        } catch (e: SecurityException) {
            Log.e(TAG, "READ_CONTACTS permission নেই")
            emptyList()
        } catch (e: Exception) {
            Log.e(TAG, "searchContacts ত্রুটি: ${e.message}")
            emptyList()
        } finally {
            cursor?.close()
        }
    }

    // ─── SMS ─────────────────────────────────────────────────────────────────

    fun sendSMS(contact: String, message: String): Boolean {
        return try {
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%$contact%"),
                null,
            )
            val number = cursor?.use {
                if (it.moveToFirst()) {
                    it.getString(it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER))
                } else null
            } ?: run {
                Log.w(TAG, "SMS কন্টাক্ট পাওয়া যায়নি: $contact")
                return false
            }
            val smsManager: SmsManager = context.getSystemService(SmsManager::class.java)
            val parts = smsManager.divideMessage(message)
            smsManager.sendMultipartTextMessage(number, null, parts, null, null)
            true
        } catch (e: Exception) {
            Log.e(TAG, "sendSMS ত্রুটি: ${e.message}")
            false
        }
    }
}
