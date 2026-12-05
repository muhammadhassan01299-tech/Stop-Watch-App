package com.example.data.local

import com.example.domain.ActiveLap
import com.example.domain.LapAnalyticsCalculator
import com.example.domain.TimeFormatter
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WaliRepository(private val dao: WaliDao) {

    fun observeAllSessions(): Flow<List<SessionWithLaps>> = dao.observeAllSessionsWithLaps()

    fun searchSessions(query: String): Flow<List<SessionWithLaps>> {
        val trimmed = query.trim()
        return if (trimmed.isEmpty()) {
            dao.observeAllSessionsWithLaps()
        } else {
            dao.searchSessionsWithLaps(trimmed)
        }
    }

    fun observePresets(): Flow<List<TimerPresetEntity>> = dao.observePresets()

    suspend fun ensureDefaultPresetsSeeded() {
        if (dao.getPresetCount() == 0) {
            dao.insertPresets(WaliDatabase.defaultPresets)
        }
    }

    suspend fun saveStopwatchSession(
        title: String,
        startedAtEpochMs: Long,
        totalDurationMs: Long,
        laps: List<ActiveLap>
    ): Long {
        val analytics = LapAnalyticsCalculator.calculate(laps)
        val cleanTitle = title.trim().ifEmpty {
            "Chrono Run • ${formatEpochShort(startedAtEpochMs)}"
        }
        val session = SessionEntity(
            mode = "STOPWATCH",
            title = cleanTitle,
            startedAtEpochMs = startedAtEpochMs,
            totalDurationMs = totalDurationMs,
            lapCount = laps.size,
            fastestLapMs = analytics.fastestLapMs,
            slowestLapMs = analytics.slowestLapMs,
            averageLapMs = analytics.averageLapMs
        )
        val lapEntities = laps.sortedBy { it.number }.map { lap ->
            LapEntity(
                sessionId = 0L,
                lapNumber = lap.number,
                customName = lap.customName.ifBlank { "Lap ${lap.number.toString().padStart(2, '0')}" },
                lapDurationMs = lap.lapDurationMs,
                splitTimeMs = lap.splitTimeMs
            )
        }
        return dao.insertSessionWithLaps(session, lapEntities)
    }

    suspend fun saveTimerSession(
        label: String,
        startedAtEpochMs: Long,
        durationMs: Long
    ): Long {
        val session = SessionEntity(
            mode = "TIMER",
            title = label.trim().ifEmpty { "Timer • ${TimeFormatter.formatPresetDuration(durationMs)}" },
            startedAtEpochMs = startedAtEpochMs,
            totalDurationMs = durationMs,
            lapCount = 0,
            fastestLapMs = null,
            slowestLapMs = null,
            averageLapMs = null
        )
        return dao.insertSession(session)
    }

    suspend fun renameLap(lapId: Long, newName: String) {
        dao.updateLapName(lapId, newName.trim())
    }

    suspend fun renameSession(sessionId: Long, newTitle: String) {
        if (newTitle.isNotBlank()) {
            dao.updateSessionTitle(sessionId, newTitle.trim())
        }
    }

    suspend fun deleteSession(sessionId: Long) {
        dao.deleteSessionById(sessionId)
    }

    suspend fun clearAllSessions() {
        dao.deleteAllSessions()
    }

    suspend fun addPreset(label: String, durationMs: Long, isFavorite: Boolean = true) {
        if (durationMs <= 0L) return
        val cleanLabel = label.trim().ifEmpty { TimeFormatter.formatPresetDuration(durationMs) }
        dao.insertPreset(
            TimerPresetEntity(
                label = cleanLabel,
                durationMs = durationMs,
                isFavorite = isFavorite,
                sortOrder = 99
            )
        )
    }

    suspend fun togglePresetFavorite(id: Long, currentFavorite: Boolean) {
        dao.updatePresetFavorite(id, !currentFavorite)
    }

    suspend fun deletePreset(id: Long) {
        dao.deletePresetById(id)
    }

    companion object {
        private fun formatEpochShort(epochMs: Long): String {
            val fmt = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
            return fmt.format(Date(epochMs))
        }

        fun buildCsvReport(sessionWithLaps: SessionWithLaps): String {
            val s = sessionWithLaps.session
            val laps = sessionWithLaps.laps.sortedBy { it.lapNumber }
            val sb = StringBuilder()
            sb.appendLine("Session Title,Mode,Date,Total Duration,Lap Count,Fastest Lap,Slowest Lap,Average Lap")
            val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(s.startedAtEpochMs))
            sb.appendLine(
                "${escapeCsv(s.title)},${s.mode},$dateStr,${TimeFormatter.formatFullTime(s.totalDurationMs)},${s.lapCount}," +
                    "${s.fastestLapMs?.let(TimeFormatter::formatFullTime) ?: "-"}," +
                    "${s.slowestLapMs?.let(TimeFormatter::formatFullTime) ?: "-"}," +
                    "${s.averageLapMs?.let(TimeFormatter::formatFullTime) ?: "-"}"
            )
            if (laps.isNotEmpty()) {
                sb.appendLine()
                sb.appendLine("Lap Number,Lap Name,Lap Duration,Split Time")
                for (lap in laps) {
                    sb.appendLine(
                        "${lap.lapNumber},${escapeCsv(lap.customName)},${TimeFormatter.formatFullTime(lap.lapDurationMs)},${TimeFormatter.formatFullTime(lap.splitTimeMs)}"
                    )
                }
            }
            return sb.toString()
        }

        fun buildFormattedTextReport(sessionWithLaps: SessionWithLaps): String {
            val s = sessionWithLaps.session
            val laps = sessionWithLaps.laps.sortedBy { it.lapNumber }
            val dateStr = SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault()).format(Date(s.startedAtEpochMs))
            return buildString {
                appendLine("WALI STOPWATCH — TELEMETRY REPORT")
                appendLine("Session: ${s.title}")
                appendLine("Mode: ${s.mode} | Date: $dateStr")
                appendLine("Total Time: ${TimeFormatter.formatFullTime(s.totalDurationMs)}")
                if (laps.isNotEmpty()) {
                    s.fastestLapMs?.let { appendLine("Fastest Lap: ${TimeFormatter.formatFullTime(it)}") }
                    s.slowestLapMs?.let { appendLine("Slowest Lap: ${TimeFormatter.formatFullTime(it)}") }
                    s.averageLapMs?.let { appendLine("Average Lap: ${TimeFormatter.formatFullTime(it)}") }
                    appendLine()
                    appendLine("LAPS (${laps.size}):")
                    laps.forEach { lap ->
                        val num = lap.lapNumber.toString().padStart(2, '0')
                        appendLine("#$num ${lap.customName}  |  Lap ${TimeFormatter.formatFullTime(lap.lapDurationMs)}  |  Split ${TimeFormatter.formatFullTime(lap.splitTimeMs)}")
                    }
                }
                appendLine()
                append("CONTROL EVERY SECOND.")
            }
        }

        private fun escapeCsv(value: String): String {
            val escaped = value.replace("\"", "\"\"")
            return "\"$escaped\""
        }
    }
}
