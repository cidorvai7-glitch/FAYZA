package com.fayza.assistant.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.fayza.assistant.service.ForegroundVoiceService

/**
 * RestartReceiver — HADIA service kill হলে auto-restart করে।
 *
 * AndroidManifest.xml এ register করতে হবে:
 *   <receiver android:name=".receivers.RestartReceiver"
 *       android:exported="false">
 *     <intent-filter>
 *       <action android:name="com.fayza.assistant.ACTION_RESTART" />
 *       <action android:name="android.intent.action.BOOT_COMPLETED" />
 *       <action android:name="android.intent.action.MY_PACKAGE_REPLACED" />
 *     </intent-filter>
 *   </receiver>
 */
class RestartReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "RestartReceiver"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        Log.d(TAG, "Received: ${intent?.action} — HADIA restart হচ্ছে...")

        val serviceIntent = Intent(context, ForegroundVoiceService::class.java)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }
    }
}
