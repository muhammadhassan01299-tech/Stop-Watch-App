package com.example

import com.example.data.preferences.PersistedClockState
import com.example.domain.ClockRunState
import com.example.domain.MonotonicClock
import com.example.domain.TimeFormatter
import com.example.domain.TimerCompletionEvent
import com.example.domain.TimerRunState
import com.example.domain.TimingCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeMonotonicClock(
    var elapsedMs: Long = 10_000L,
    var epochMs: Long = 1_700_000_000_000L
) : MonotonicClock {
    override fun elapsedRealtimeMs(): Long = elapsedMs
    override fun epochNowMs(): Long = epochMs

    fun advance(deltaMs: Long) {
        elapsedMs += deltaMs
        epochMs += deltaMs
    }
}

class TimingCoordinatorTest {

    private lateinit var clock: FakeMonotonicClock
    private lateinit var scope: CoroutineScope
    private lateinit var coordinator: TimingCoordinator

    @Before
    fun setup() {
        clock = FakeMonotonicClock()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        coordinator = TimingCoordinator(clock = clock, scope = scope)
    }

    @After
    fun teardown() {
        scope.cancel()
    }

    @Test
    fun `monotonic stopwatch start pause resume reset computes exact elapsed time`() {
        assertEquals(ClockRunState.READY, coordinator.stopwatchState.value.runState)
        assertEquals(0L, coordinator.currentStopwatchElapsedMs())

        coordinator.startOrResumeStopwatch()
        assertEquals(ClockRunState.RUNNING, coordinator.stopwatchState.value.runState)

        clock.advance(12_345L)
        assertEquals(12_345L, coordinator.currentStopwatchElapsedMs())

        coordinator.pauseStopwatch()
        assertEquals(ClockRunState.PAUSED, coordinator.stopwatchState.value.runState)

        // Advancing clock while paused must NOT increase elapsed time
        clock.advance(50_000L)
        assertEquals(12_345L, coordinator.currentStopwatchElapsedMs())

        coordinator.startOrResumeStopwatch()
        clock.advance(7_655L)
        assertEquals(20_000L, coordinator.currentStopwatchElapsedMs())

        coordinator.resetStopwatch()
        assertEquals(ClockRunState.READY, coordinator.stopwatchState.value.runState)
        assertEquals(0L, coordinator.currentStopwatchElapsedMs())
        assertTrue(coordinator.stopwatchState.value.laps.isEmpty())
    }

    @Test
    fun `lap recording computes splits deltas fastest slowest average and supports rename`() {
        coordinator.startOrResumeStopwatch()

        clock.advance(15_000L)
        coordinator.recordLap()

        clock.advance(10_000L)
        coordinator.recordLap()

        clock.advance(20_000L)
        coordinator.recordLap()

        val state = coordinator.stopwatchState.value
        assertEquals(3, state.laps.size)
        // Newest lap is first
        assertEquals(3, state.laps[0].number)
        assertEquals(20_000L, state.laps[0].lapDurationMs)
        assertEquals(45_000L, state.laps[0].splitTimeMs)

        assertEquals(2, state.analytics.fastestLapNumber)
        assertEquals(10_000L, state.analytics.fastestLapMs)
        assertEquals(3, state.analytics.slowestLapNumber)
        assertEquals(20_000L, state.analytics.slowestLapMs)
        assertEquals(15_000L, state.analytics.averageLapMs)

        coordinator.renameActiveLap(2, "Sprint Peak")
        val renamed = coordinator.stopwatchState.value.laps.first { it.number == 2 }
        assertEquals("Sprint Peak", renamed.customName)
    }

    @Test
    fun `restore recovers running stopwatch across process recreation and guards reboot`() {
        val persisted = PersistedClockState(
            stopwatchRunState = ClockRunState.RUNNING,
            stopwatchAccumulatedMs = 5_000L,
            stopwatchStartAnchorMs = 8_000L,
            stopwatchStartedEpochMs = 1_699_999_000_000L
        )
        // clock.elapsedMs is 10_000L => 2_000L since anchor + 5_000L accumulated = 7_000L
        coordinator.restore(persisted)
        assertEquals(ClockRunState.RUNNING, coordinator.stopwatchState.value.runState)
        assertEquals(7_000L, coordinator.currentStopwatchElapsedMs())

        // Simulate device reboot where elapsedRealtime < persisted anchor
        val rebootedPersisted = PersistedClockState(
            stopwatchRunState = ClockRunState.RUNNING,
            stopwatchAccumulatedMs = 5_000L,
            stopwatchStartAnchorMs = 999_999L
        )
        coordinator.restore(rebootedPersisted)
        assertEquals(ClockRunState.READY, coordinator.stopwatchState.value.runState)
        assertEquals(0L, coordinator.currentStopwatchElapsedMs())
        assertNull(coordinator.stopwatchState.value.startedAtEpochMs)
    }

    @Test
    fun `countdown timer transitions and emits completion event once`() {
        val events = mutableListOf<TimerCompletionEvent>()
        val collectorJob = scope.launch {
            coordinator.timerCompletions.collect { events.add(it) }
        }

        coordinator.setCountdownTarget(60_000L, "1m Quick")
        assertEquals(TimerRunState.READY, coordinator.countdownState.value.runState)
        assertEquals(60_000L, coordinator.countdownState.value.remainingMs)

        coordinator.startOrResumeCountdown()
        clock.advance(25_000L)
        coordinator.syncTick()
        assertEquals(35_000L, coordinator.countdownState.value.remainingMs)

        coordinator.pauseCountdown()
        clock.advance(30_000L)
        coordinator.syncTick()
        assertEquals(TimerRunState.PAUSED, coordinator.countdownState.value.runState)
        assertEquals(35_000L, coordinator.countdownState.value.remainingMs)

        coordinator.startOrResumeCountdown()
        clock.advance(36_000L)
        coordinator.syncTick()

        assertEquals(TimerRunState.COMPLETED, coordinator.countdownState.value.runState)
        assertEquals(0L, coordinator.countdownState.value.remainingMs)
        assertEquals(1, events.size)
        assertEquals("1m Quick", events.first().label)
        assertEquals(60_000L, events.first().durationMs)

        collectorJob.cancel()
    }

    @Test
    fun `time formatter produces accurate padded telemetry strings`() {
        val parts = TimeFormatter.formatStopwatchParts(9_936_789L) // 2h 45m 36.78s
        assertEquals("02:45:36", parts.mainDigits)
        assertEquals(".78", parts.centiseconds)
        assertEquals("02:45:36.78", TimeFormatter.formatFullTime(9_936_789L))
        assertEquals("+01:05.50", TimeFormatter.formatLapDelta(65_500L))
        assertEquals("25m", TimeFormatter.formatPresetDuration(1_500_000L))
    }

    @Test
    fun `restore resets a running countdown whose anchor predates a reboot`() {
        // clock.elapsedMs is 10_000. An anchor far in the future (> target away) can only come from a
        // previous boot session, so the timer must not resume with a bogus huge remaining time.
        coordinator.restore(
            PersistedClockState(
                timerRunState = TimerRunState.RUNNING,
                timerTargetMs = 60_000L,
                timerEndAnchorMs = 9_000_000L,
                timerPresetLabel = "1m Quick"
            )
        )
        val state = coordinator.countdownState.value
        assertEquals(TimerRunState.READY, state.runState)
        assertEquals(60_000L, state.remainingMs)
    }

    @Test
    fun `restore marks a countdown that finished while the process was gone as completed`() {
        coordinator.restore(
            PersistedClockState(
                timerRunState = TimerRunState.RUNNING,
                timerTargetMs = 60_000L,
                timerEndAnchorMs = 9_000L, // already in the past relative to clock 10_000
                timerPresetLabel = "1m Quick"
            )
        )
        val state = coordinator.countdownState.value
        assertEquals(TimerRunState.COMPLETED, state.runState)
        assertEquals(0L, state.remainingMs)
    }

    @Test
    fun `restore resumes a running countdown with the correct remaining time`() {
        coordinator.restore(
            PersistedClockState(
                timerRunState = TimerRunState.RUNNING,
                timerTargetMs = 60_000L,
                timerEndAnchorMs = 40_000L, // 30s left at clock 10_000
                timerPresetLabel = "1m Quick"
            )
        )
        assertEquals(TimerRunState.RUNNING, coordinator.countdownState.value.runState)
        assertEquals(30_000L, coordinator.countdownState.value.remainingMs)
        clock.advance(5_000L)
        coordinator.syncTick()
        assertEquals(25_000L, coordinator.countdownState.value.remainingMs)
    }

    @Test
    fun `snapshots are persisted in order and the newest state is written last`() {
        val written = mutableListOf<PersistedClockState>()
        val localScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val persisting = TimingCoordinator(
            clock = clock,
            scope = localScope,
            onPersistSnapshot = { written.add(it) }
        )
        persisting.startOrResumeStopwatch()
        clock.advance(1_000L)
        persisting.pauseStopwatch()

        assertTrue(written.isNotEmpty())
        assertEquals(ClockRunState.PAUSED, written.last().stopwatchRunState)
        assertEquals(1_000L, written.last().stopwatchAccumulatedMs)
        localScope.cancel()
    }
}
