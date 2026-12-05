package com.example.system

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.example.WaliStopwatchApp
import com.example.domain.TimerRunState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class TimerForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var monitorJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = applicationContext as? WaliStopwatchApp
        val coordinator = app?.container?.timingCoordinator
        val notificationHelper = app?.container?.notificationHelper ?: NotificationHelper(this)

        if (intent?.action == ACTION_PAUSE_TIMER) {
            coordinator?.pauseCountdown()
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        val label = intent?.getStringExtra(EXTRA_TIMER_LABEL)
            ?: coordinator?.countdownState?.value?.activePresetLabel
            ?: "Timer"
        val remaining = coordinator?.countdownState?.value?.remainingMs ?: 0L

        val initialNotification = notificationHelper.buildRunningNotification(label, remaining)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NotificationHelper.NOTIF_ID_PROGRESS,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NotificationHelper.NOTIF_ID_PROGRESS, initialNotification)
        }

        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            while (isActive) {
                val snap = coordinator?.countdownState?.value
                if (snap == null || snap.runState != TimerRunState.RUNNING) {
                    stopSelfCleanly()
                    break
                }
                manager?.notify(
                    NotificationHelper.NOTIF_ID_PROGRESS,
                    notificationHelper.buildRunningNotification(snap.activePresetLabel, snap.remainingMs)
                )
                delay(1000L)
            }
        }

        return START_NOT_STICKY
    }

    private fun stopSelfCleanly() {
        monitorJob?.cancel()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PAUSE_TIMER = "com.aistudio.walistopwatch.ACTION_PAUSE_TIMER"
        const val EXTRA_TIMER_LABEL = "extra_timer_label"

        fun startService(context: Context, label: String) {
            runCatching {
                val intent = Intent(context, TimerForegroundService::class.java).apply {
                    putExtra(EXTRA_TIMER_LABEL, label)
                }
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stopService(context: Context) {
            runCatching {
                context.stopService(Intent(context, TimerForegroundService::class.java))
            }
        }
    }
}
