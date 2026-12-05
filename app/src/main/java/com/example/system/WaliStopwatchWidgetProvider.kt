package com.example.system

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.WaliStopwatchApp
import com.example.domain.ClockRunState
import com.example.domain.TimeFormatter
import kotlinx.coroutines.launch

class WaliStopwatchWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateAllWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action
        if (action != ACTION_WIDGET_START_PAUSE &&
            action != ACTION_WIDGET_RESET &&
            action != ACTION_WIDGET_LAP
        ) return
        val app = context.applicationContext as? WaliStopwatchApp ?: return
        val container = app.container

        // On a cold start the saved state loads asynchronously. Wait for it, otherwise a widget tap
        // would act on an empty stopwatch and then be overwritten by the restore.
        val pending = goAsync()
        container.applicationScope.launch {
            try {
                container.restoreComplete.await()
                val coordinator = container.timingCoordinator
                when (action) {
                    ACTION_WIDGET_START_PAUSE -> coordinator.toggleStopwatch()
                    ACTION_WIDGET_RESET -> coordinator.resetStopwatch()
                    ACTION_WIDGET_LAP -> coordinator.recordLap()
                }
                requestUpdate(context)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_START_PAUSE = "com.aistudio.walistopwatch.ACTION_WIDGET_START_PAUSE"
        const val ACTION_WIDGET_RESET = "com.aistudio.walistopwatch.ACTION_WIDGET_RESET"
        const val ACTION_WIDGET_LAP = "com.aistudio.walistopwatch.ACTION_WIDGET_LAP"

        fun requestUpdate(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context)
                val component = ComponentName(context, WaliStopwatchWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                if (ids.isNotEmpty()) {
                    updateAllWidgets(context, manager, ids)
                }
            }
        }

        private fun updateAllWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val app = context.applicationContext as? WaliStopwatchApp
            val snapshot = app?.container?.timingCoordinator?.stopwatchState?.value
            val runState = snapshot?.runState ?: ClockRunState.READY
            val elapsedMs = app?.container?.timingCoordinator?.currentStopwatchElapsedMs() ?: 0L

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_wali_stopwatch)

                if (runState == ClockRunState.RUNNING) {
                    val base = SystemClock.elapsedRealtime() - elapsedMs
                    views.setViewVisibility(R.id.widget_chronometer, View.VISIBLE)
                    views.setViewVisibility(R.id.widget_time_text, View.GONE)
                    views.setChronometer(R.id.widget_chronometer, base, "%s", true)
                    views.setTextViewText(R.id.widget_status_text, "RUNNING")
                    views.setImageViewResource(R.id.widget_btn_start_pause, android.R.drawable.ic_media_pause)
                } else {
                    views.setChronometer(R.id.widget_chronometer, SystemClock.elapsedRealtime(), "%s", false)
                    views.setViewVisibility(R.id.widget_chronometer, View.GONE)
                    views.setViewVisibility(R.id.widget_time_text, View.VISIBLE)
                    views.setTextViewText(R.id.widget_time_text, TimeFormatter.formatFullTime(elapsedMs))
                    views.setTextViewText(
                        R.id.widget_status_text,
                        if (runState == ClockRunState.PAUSED) "PAUSED" else "READY"
                    )
                    views.setImageViewResource(R.id.widget_btn_start_pause, android.R.drawable.ic_media_play)
                }

                // Launch app when tapping widget container
                val launchIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val launchPending = PendingIntent.getActivity(
                    context,
                    0,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_root, launchPending)

                views.setOnClickPendingIntent(
                    R.id.widget_btn_start_pause,
                    broadcastActionPending(context, ACTION_WIDGET_START_PAUSE, 1)
                )
                views.setOnClickPendingIntent(
                    R.id.widget_btn_reset,
                    broadcastActionPending(context, ACTION_WIDGET_RESET, 2)
                )
                views.setOnClickPendingIntent(
                    R.id.widget_btn_lap,
                    broadcastActionPending(context, ACTION_WIDGET_LAP, 3)
                )

                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }

        private fun broadcastActionPending(context: Context, action: String, requestCode: Int): PendingIntent {
            val intent = Intent(context, WaliStopwatchWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
