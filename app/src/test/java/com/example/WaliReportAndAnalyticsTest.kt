package com.example

import com.example.data.local.LapEntity
import com.example.data.local.SessionEntity
import com.example.data.local.SessionWithLaps
import com.example.data.local.WaliRepository
import com.example.domain.ActiveLap
import com.example.domain.LapAnalyticsCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaliReportAndAnalyticsTest {

    @Test
    fun `lap analytics handles empty single and multi lap sets`() {
        val empty = LapAnalyticsCalculator.calculate(emptyList())
        assertNull(empty.fastestLapNumber)
        assertNull(empty.slowestLapNumber)
        assertNull(empty.averageLapMs)

        val single = LapAnalyticsCalculator.calculate(
            listOf(ActiveLap(number = 1, lapDurationMs = 12_000L, splitTimeMs = 12_000L))
        )
        assertEquals(1, single.fastestLapNumber)
        assertNull(single.slowestLapNumber)
        assertEquals(12_000L, single.averageLapMs)

        val equalMulti = LapAnalyticsCalculator.calculate(
            listOf(
                ActiveLap(number = 1, lapDurationMs = 10_000L, splitTimeMs = 10_000L),
                ActiveLap(number = 2, lapDurationMs = 10_000L, splitTimeMs = 20_000L)
            )
        )
        assertEquals(1, equalMulti.fastestLapNumber)
        assertNull(equalMulti.slowestLapNumber)
        assertEquals(10_000L, equalMulti.averageLapMs)
    }

    @Test
    fun `csv and formatted text reports escape quotes and include telemetry`() {
        val session = SessionWithLaps(
            session = SessionEntity(
                id = 7L,
                mode = "STOPWATCH",
                title = "Sprint \"Alpha\"",
                startedAtEpochMs = 1_700_000_000_000L,
                totalDurationMs = 35_500L,
                lapCount = 2,
                fastestLapMs = 15_000L,
                slowestLapMs = 20_500L,
                averageLapMs = 17_750L
            ),
            laps = listOf(
                LapEntity(
                    id = 1L,
                    sessionId = 7L,
                    lapNumber = 1,
                    customName = "Split \"One\"",
                    lapDurationMs = 15_000L,
                    splitTimeMs = 15_000L
                ),
                LapEntity(
                    id = 2L,
                    sessionId = 7L,
                    lapNumber = 2,
                    customName = "Finish Kick",
                    lapDurationMs = 20_500L,
                    splitTimeMs = 35_500L
                )
            )
        )

        val csv = WaliRepository.buildCsvReport(session)
        assertTrue(csv.contains("\"Sprint \"\"Alpha\"\"\""))
        assertTrue(csv.contains("\"Split \"\"One\"\"\""))
        assertTrue(csv.contains("00:00:35.50"))
        assertTrue(csv.contains("00:00:20.50"))

        val text = WaliRepository.buildFormattedTextReport(session)
        assertTrue(text.contains("WALI STOPWATCH — TELEMETRY REPORT"))
        assertTrue(text.contains("Fastest Lap: 00:00:15.00"))
        assertTrue(text.contains("Finish Kick"))
        assertTrue(text.contains("CONTROL EVERY SECOND."))
    }
}
