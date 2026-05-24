package com.fayza.assistant.service

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import com.fayza.assistant.utils.Logger

class FayzaDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        Logger.d("FayzaAdmin", "Device admin সক্রিয় হয়েছে")
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        Logger.d("FayzaAdmin", "Device admin নিষ্ক্রিয় হয়েছে")
    }
}
