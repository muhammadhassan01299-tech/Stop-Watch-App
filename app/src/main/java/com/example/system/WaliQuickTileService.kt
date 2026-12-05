package com.example.system

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.service.quicksettings.PendingIntentActivityWrapper
import androidx.core.service.quicksettings.TileServiceCompat
import com.example.MainActivity
import com.example.WaliStopwatchApp
import com.example.domain.ClockRunState
import com.example.domain.TimeFormatter

class WaliQuickTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val tile = qsTile ?: return
        val coordinator = (applicationContext as? WaliStopwatchApp)?.container?.timingCoordinator
        val snap = coordinator?.stopwatchState?.value
        val isRunning = snap?.runState == ClockRunState.RUNNING

        tile.state = if (isRunning) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = when {
                snap == null || snap.runState == ClockRunState.READY -> "Ready"
                isRunning -> "Running • ${TimeFormatter.formatStopwatchParts(coordinator.currentStopwatchElapsedMs()).mainDigits}"
                else -> "Paused • ${TimeFormatter.formatStopwatchParts(snap.elapsedMs).mainDigits}"
            }
        }
        tile.updateTile()
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val wrapper = PendingIntentActivityWrapper(
            this,
            401,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT,
            false
        )
        TileServiceCompat.startActivityAndCollapse(this, wrapper)
    }
}
