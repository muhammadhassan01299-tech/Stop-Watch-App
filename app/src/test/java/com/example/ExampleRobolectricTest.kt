package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.WaliDatabase
import com.example.data.local.WaliRepository
import com.example.domain.ActiveLap
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: WaliDatabase
    private lateinit var repository: WaliRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, WaliDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = WaliRepository(db.waliDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `app name matches Wali Stopwatch`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("Wali Stopwatch", appName)
    }

    @Test
    fun `presets seed and toggle favorite persists in Room`() = runBlocking {
        repository.ensureDefaultPresetsSeeded()
        val presets = repository.observePresets().first()
        assertEquals(6, presets.size)

        val first = presets.first()
        repository.togglePresetFavorite(first.id, first.isFavorite)
        val updated = repository.observePresets().first().first { it.id == first.id }
        assertEquals(!first.isFavorite, updated.isFavorite)
    }

    @Test
    fun `save stopwatch session search by lap name and export csv`() = runBlocking {
        val sessionId = repository.saveStopwatchSession(
            title = "Track Interval Session",
            startedAtEpochMs = 1_700_000_000_000L,
            totalDurationMs = 45_000L,
            laps = listOf(
                ActiveLap(number = 1, lapDurationMs = 20_000L, splitTimeMs = 20_000L, customName = "Warmup Lap"),
                ActiveLap(number = 2, lapDurationMs = 25_000L, splitTimeMs = 45_000L, customName = "Final Kick")
            )
        )
        assertTrue(sessionId > 0L)

        val searchResults = repository.searchSessions("Final Kick").first()
        assertEquals(1, searchResults.size)
        val saved = searchResults.first()
        assertEquals(20_000L, saved.session.fastestLapMs)
        assertEquals(25_000L, saved.session.slowestLapMs)
        assertEquals(22_500L, saved.session.averageLapMs)

        val csv = WaliRepository.buildCsvReport(saved)
        assertTrue(csv.contains("Track Interval Session"))
        assertTrue(csv.contains("Final Kick"))
        assertTrue(csv.contains("00:00:25.00"))

        val textReport = WaliRepository.buildFormattedTextReport(saved)
        assertTrue(textReport.contains("WALI STOPWATCH"))
        assertTrue(textReport.contains("CONTROL EVERY SECOND."))

        repository.deleteSession(sessionId)
        assertEquals(0, repository.observeAllSessions().first().size)
    }
}
