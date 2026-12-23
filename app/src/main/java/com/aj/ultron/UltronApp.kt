package com.aj.ultron

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.aj.ultron.service.UltronSessionController

class UltronApp : Application() {

    lateinit var sessionController: UltronSessionController
        private set

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        sessionController = UltronSessionController(this)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    override fun onTerminate() {
        if (::sessionController.isInitialized) {
            sessionController.release()
        }
        super.onTerminate()
    }

    companion object {
        const val NOTIFICATION_CHANNEL_ID = "ultron_assistant_channel"
    }
}
