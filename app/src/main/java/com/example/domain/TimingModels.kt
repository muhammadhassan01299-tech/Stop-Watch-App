package com.example.domain

enum class ClockRunState {
    READY,
    RUNNING,
    PAUSED
}

enum class TimerRunState {
    READY,
    RUNNING,
    PAUSED,
    COMPLETED
}

data class ActiveLap(
    val number: Int,
    val lapDurationMs: Long,
    val splitTimeMs: Long,
    val customName: String = ""
)

data class LapAnalytics(
    val fastestLapNumber: Int? = null,
    val slowestLapNumber: Int? = null,
    val averageLapMs: Long? = null,
    val fastestLapMs: Long? = null,
    val slowestLapMs: Long? = null
)

object LapAnalyticsCalculator {
    fun calculate(laps: List<ActiveLap>): LapAnalytics {
        if (laps.isEmpty()) return LapAnalytics()
        val avg = laps.sumOf { it.lapDurationMs } / laps.size
        if (laps.size == 1) {
            val single = laps.first()
            return LapAnalytics(
                fastestLapNumber = single.number,
                slowestLapNumber = null,
                averageLapMs = avg,
                fastestLapMs = single.lapDurationMs,
                slowestLapMs = null
            )
        }
        val fastest = laps.minByOrNull { it.lapDurationMs }
        val slowest = laps.maxByOrNull { it.lapDurationMs }
        val showSlowest = slowest != null && fastest != null && slowest.number != fastest.number
        return LapAnalytics(
            fastestLapNumber = fastest?.number,
            slowestLapNumber = if (showSlowest) slowest.number else null,
            averageLapMs = avg,
            fastestLapMs = fastest?.lapDurationMs,
            slowestLapMs = if (showSlowest) slowest.lapDurationMs else null
        )
    }
}

data class StopwatchSnapshot(
    val runState: ClockRunState = ClockRunState.READY,
    val elapsedMs: Long = 0L,
    val laps: List<ActiveLap> = emptyList(),
    val analytics: LapAnalytics = LapAnalytics(),
    val startedAtEpochMs: Long? = null
)

data class CountdownSnapshot(
    val runState: TimerRunState = TimerRunState.READY,
    val targetDurationMs: Long = 10 * 60 * 1000L,
    val remainingMs: Long = 10 * 60 * 1000L,
    val activePresetLabel: String = "10m Focus"
) {
    val progressFraction: Float
        get() = if (targetDurationMs <= 0L) 0f
        else (remainingMs.toFloat() / targetDurationMs.toFloat()).coerceIn(0f, 1f)
}
