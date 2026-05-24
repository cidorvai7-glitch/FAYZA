package com.fayza.assistant.service

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.fayza.assistant.R
import com.fayza.assistant.overlay.FloatingBubbleService
import com.fayza.assistant.utils.Constants
import com.fayza.assistant.utils.Logger

class FayzaOverlayService : Service() {

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(Constants.NOTIF_ID_OVERLAY, buildNotification())
        when (intent?.action) {
            Constants.ACTION_SHOW_OVERLAY -> startBubble()
            Constants.ACTION_HIDE_OVERLAY -> stopBubble()
        }
        return START_STICKY
    }

    private fun startBubble() {
        val intent = Intent(this, FloatingBubbleService::class.java)
        startService(intent)
        Logger.d("FayzaOverlay", "Bubble চালু হচ্ছে")
    }

    private fun stopBubble() {
        val intent = Intent(this, FloatingBubbleService::class.java)
        stopService(intent)
        Logger.d("FayzaOverlay", "Bubble বন্ধ হচ্ছে")
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, Constants.NOTIF_CHANNEL_OVERLAY)
            .setContentTitle("Fayza")
            .setContentText("Overlay সক্রিয়")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
