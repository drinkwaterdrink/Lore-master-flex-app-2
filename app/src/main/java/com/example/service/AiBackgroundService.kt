package com.example.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

/**
 * Lightweight Foreground Service that keeps network requests and coroutines alive
 * when the user minimizes LoreMaster Flex while an AI operation is running.
 */
class AiBackgroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_UPDATE -> {
                val title = intent.getStringExtra(EXTRA_TITLE)?.ifBlank { DEFAULT_TITLE } ?: DEFAULT_TITLE
                val detail = intent.getStringExtra(EXTRA_DETAIL).orEmpty()
                val notification = buildNotification(title, detail)
                val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                if (canNotify) {
                    val manager = getSystemService(NotificationManager::class.java)
                    manager?.notify(NOTIFICATION_ID, notification)
                }
                return START_NOT_STICKY
            }
            else -> {
                ensureChannel()
                val title = intent?.getStringExtra(EXTRA_TITLE)?.ifBlank { DEFAULT_TITLE } ?: DEFAULT_TITLE
                val detail = intent?.getStringExtra(EXTRA_DETAIL).orEmpty()
                val notification = buildNotification(title, detail)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }
                return START_NOT_STICKY
            }
        }
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "AI Background Tasks",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Keeps LoreMaster Flex AI requests running while the app is minimized."
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun buildNotification(title: String, detail: String): Notification {
        ensureChannel()
        val launchIntent = packageManager?.getLaunchIntentForPackage(packageName)
        val pendingIntent = if (launchIntent != null) {
            android.app.PendingIntent.getActivity(
                this,
                0,
                launchIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )
        } else null

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle(title)
            .setContentText(detail.ifBlank { "Running in background so you can switch apps safely." })
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .apply { if (pendingIntent != null) setContentIntent(pendingIntent) }
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "loremaster_ai_background"
        private const val NOTIFICATION_ID = 4107
        private const val ACTION_START = "com.example.service.ACTION_AI_START"
        private const val ACTION_UPDATE = "com.example.service.ACTION_AI_UPDATE"
        private const val ACTION_STOP = "com.example.service.ACTION_AI_STOP"
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_DETAIL = "extra_detail"
        private const val DEFAULT_TITLE = "LoreMaster Flex AI running"

        fun start(context: Context, title: String, detail: String = "") {
            runCatching {
                val intent = Intent(context, AiBackgroundService::class.java).apply {
                    action = ACTION_START
                    putExtra(EXTRA_TITLE, title)
                    putExtra(EXTRA_DETAIL, detail)
                }
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun update(context: Context, title: String, detail: String = "") {
            runCatching {
                val intent = Intent(context, AiBackgroundService::class.java).apply {
                    action = ACTION_UPDATE
                    putExtra(EXTRA_TITLE, title)
                    putExtra(EXTRA_DETAIL, detail)
                }
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, AiBackgroundService::class.java))
            }
        }
    }
}
