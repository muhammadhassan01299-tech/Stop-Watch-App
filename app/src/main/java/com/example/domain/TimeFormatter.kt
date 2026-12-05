package com.example.domain

import android.os.SystemClock
import java.util.Locale

interface MonotonicClock {
    fun elapsedRealtimeMs(): Long
    fun epochNowMs(): Long
}

class SystemMonotonicClock : MonotonicClock {
    override fun elapsedRealtimeMs(): Long = SystemClock.elapsedRealtime()
    override fun epochNowMs(): Long = System.currentTimeMillis()
}

data class FormattedTimeParts(
    val mainDigits: String,
    val centiseconds: String
)

object TimeFormatter {

    fun formatStopwatchParts(millis: Long): FormattedTimeParts {
        val safe = millis.coerceAtLeast(0L)
        val totalSeconds = safe / 1000L
        val centis = (safe % 1000L) / 10L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return FormattedTimeParts(
            mainDigits = String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds),
            centiseconds = String.format(Locale.US, ".%02d", centis)
        )
    }

    fun formatFullTime(millis: Long): String {
        val parts = formatStopwatchParts(millis)
        return "${parts.mainDigits}${parts.centiseconds}"
    }

    fun formatCompactCountdownParts(millis: Long): FormattedTimeParts {
        val safe = millis.coerceAtLeast(0L)
        val totalSeconds = safe / 1000L
        val centis = (safe % 1000L) / 10L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        val main = if (hours > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
        return FormattedTimeParts(
            mainDigits = main,
            centiseconds = String.format(Locale.US, ".%02d", centis)
        )
    }

    fun formatLapDelta(millis: Long): String {
        val safe = millis.coerceAtLeast(0L)
        val totalSeconds = safe / 1000L
        val centis = (safe % 1000L) / 10L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "+%02d:%02d:%02d.%02d", hours, minutes, seconds, centis)
        } else {
            String.format(Locale.US, "+%02d:%02d.%02d", minutes, seconds, centis)
        }
    }

    fun formatPresetDuration(millis: Long): String {
        val safe = millis.coerceAtLeast(0L)
        val totalSeconds = safe / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return buildString {
            if (hours > 0) append("${hours}h ")
            if (minutes > 0) append("${minutes}m ")
            if (seconds > 0 || (hours == 0L && minutes == 0L)) append("${seconds}s")
        }.trim()
    }
}
