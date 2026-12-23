package com.aj.ultron.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.aj.ultron.MainActivity
import com.aj.ultron.R
import com.aj.ultron.UltronApp

/**
 * Android 14/15 compliant foreground service keeping AJ ULTRON voice listening
 * or active Gemini Live conversations alive with explicit persistent notification controls.
 */
class UltronForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                val app = application as UltronApp
                app.sessionController.stopLiveSession(resumeWakeWord = false)
                app.sessionController.setWakeWordEnabled(false)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                val statusText = intent?.getStringExtra(EXTRA_STATUS_TEXT)
                    ?: "AJ ULTRON active"
                val notification = buildNotification(statusText)
                try {
                    when {
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                            startForeground(
                                NOTIFICATION_ID,
                                notification,
                                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or
                                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                            )
                        }
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                            startForeground(
                                NOTIFICATION_ID,
                                notification,
                                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                            )
                        }
                        else -> startForeground(NOTIFICATION_ID, notification)
                    }
                } catch (_: Exception) {
                    // Android 14+ may deny microphone FGS start when launched strictly from background.
                    stopSelf()
                    return START_NOT_STICKY
                }
            }
        }
        return START_STICKY
    }

    private fun buildNotification(statusText: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, UltronForegroundService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, UltronApp.NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_ultron_notification)
            .setContentTitle("AJ ULTRON")
            .setContentText(statusText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPending)
            .addAction(0, "Stop", stopPending)
            .build()
    }

    companion object {
        private const val NOTIFICATION_ID = 4201
        private const val ACTION_START = "com.aj.ultron.action.START_SERVICE"
        private const val ACTION_STOP = "com.aj.ultron.action.STOP_SERVICE"
        private const val EXTRA_STATUS_TEXT = "extra_status_text"

        fun start(context: Context, statusText: String) {
            val intent = Intent(context, UltronForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_STATUS_TEXT, statusText)
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Exception) {
                // Safe fallback if system restricts background FGS start
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, UltronForegroundService::class.java))
            } catch (_: Exception) {
            }
        }
    }
}
