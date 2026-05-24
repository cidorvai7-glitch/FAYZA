package com.fayza.assistant

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.fayza.assistant.utils.Constants
import com.fayza.assistant.utils.Logger

class FayzaApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        Logger.init(this)
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)

            val voiceChannel = NotificationChannel(
                Constants.NOTIF_CHANNEL_VOICE,
                "Fayza Voice Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Fayza voice assistant চলছে"
                setSound(null, null)
            }

            val overlayChannel = NotificationChannel(
                Constants.NOTIF_CHANNEL_OVERLAY,
                "Fayza Overlay",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Fayza floating bubble"
                setSound(null, null)
            }

            manager.createNotificationChannel(voiceChannel)
            manager.createNotificationChannel(overlayChannel)
        }
    }
}
