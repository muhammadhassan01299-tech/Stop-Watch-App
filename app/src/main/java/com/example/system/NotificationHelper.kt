package com.example.system

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.TimeFormatter

class NotificationHelper(private val context: Context) {

    fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return

            val progressChannel = NotificationChannel(
                CHANNEL_PROGRESS,
                "Countdown Progress",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows active countdown timer progress"
                setShowBadge(false)
            }

            val alarmChannel = NotificationChannel(
                CHANNEL_ALARM,
                "Countdown Alarm",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when a countdown timer reaches zero"
                enableVibration(true)
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                    null
                )
            }

            manager.createNotificationChannel(progressChannel)
            manager.createNotificationChannel(alarmChannel)
        }
    }

    fun buildRunningNotification(label: String, remainingMs: Long): Notification {
        ensureChannels()
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_START_ROUTE, "timer")
        }
        val openPending = PendingIntent.getActivity(
            context,
            101,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, TimerForegroundService::class.java).apply {
            action = TimerForegroundService.ACTION_PAUSE_TIMER
        }
        val stopPending = PendingIntent.getService(
            context,
            102,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val formatted = TimeFormatter.formatCompactCountdownParts(remainingMs).mainDigits
        return NotificationCompat.Builder(context, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_qs_tile)
            .setContentTitle("Wali Stopwatch • $label")
            .setContentText("Remaining: $formatted")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPending)
            .addAction(0, "Pause", stopPending)
            .build()
    }

    fun showTimerCompletedNotification(label: String) {
        ensureChannels()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_START_ROUTE, "timer")
        }
        val openPending = PendingIntent.getActivity(
            context,
            103,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ALARM)
            .setSmallIcon(R.drawable.ic_qs_tile)
            .setContentTitle(context.getString(R.string.timer_alarm_title))
            .setContentText("$label finished • CONTROL EVERY SECOND.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_ALARM, notification)
        }
    }

    companion object {
        const val CHANNEL_PROGRESS = "timer_progress_channel"
        const val CHANNEL_ALARM = "timer_alarm_channel"
        const val NOTIF_ID_PROGRESS = 2001
        const val NOTIF_ID_ALARM = 2002
        const val EXTRA_START_ROUTE = "start_route"
    }
}
