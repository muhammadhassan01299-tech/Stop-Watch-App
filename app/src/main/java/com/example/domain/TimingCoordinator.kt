package com.example.domain

import com.example.data.preferences.PersistedClockState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class TimerCompletionEvent(
    val label: String,
    val durationMs: Long,
    val startedAtEpochMs: Long
)

class TimingCoordinator(
    private val clock: MonotonicClock = SystemMonotonicClock(),
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    private val onPersistSnapshot: (suspend (PersistedClockState) -> Unit)? = null,
    private val onExternalSync: (() -> Unit)? = null
) {

    // Internal stopwatch monotonic state
    private var swRunState: ClockRunState = ClockRunState.READY
    private var swAccumulatedMs: Long = 0L
    private var swStartAnchorMs: Long = 0L
    private var swStartedEpochMs: Long? = null
    private var swLaps: List<ActiveLap> = emptyList()

    // Internal countdown monotonic state
    private var tmRunState: TimerRunState = TimerRunState.READY
    private var tmTargetMs: Long = 10 * 60 * 1000L
    private var tmPausedRemainingMs: Long = 10 * 60 * 1000L
    private var tmEndAnchorMs: Long = 0L
    private var tmStartedEpochMs: Long? = null
    private var tmPresetLabel: String = "10m Focus"

    private var tickerJob: Job? = null

    // Snapshots are written by ONE consumer, newest-wins. Previously each change launched its own
    // coroutine on a multi-threaded dispatcher, so an older snapshot could be written after a newer one.
    private val persistChannel = Channel<PersistedClockState>(Channel.CONFLATED)

    init {
        val persister = onPersistSnapshot
        if (persister != null) {
            scope.launch {
                for (snapshot in persistChannel) {
                    try {
                        persister(snapshot)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        // A failed write must not kill the persistence loop; the next snapshot retries.
                    }
                }
            }
        }
    }

    private val _stopwatchState = MutableStateFlow(StopwatchSnapshot())
    val stopwatchState: StateFlow<StopwatchSnapshot> = _stopwatchState.asStateFlow()

    private val _countdownState = MutableStateFlow(CountdownSnapshot())
    val countdownState: StateFlow<CountdownSnapshot> = _countdownState.asStateFlow()

    private val _timerCompletions = MutableSharedFlow<TimerCompletionEvent>(extraBufferCapacity = 4)
    val timerCompletions: SharedFlow<TimerCompletionEvent> = _timerCompletions.asSharedFlow()

    @Synchronized
    fun restore(persisted: PersistedClockState) {
        val nowElapsed = clock.elapsedRealtimeMs()

        // Guard against device reboot where elapsedRealtime resets below persisted anchor
        if (persisted.stopwatchRunState == ClockRunState.RUNNING &&
            persisted.stopwatchStartAnchorMs > nowElapsed
        ) {
            swRunState = ClockRunState.READY
            swAccumulatedMs = 0L
            swStartAnchorMs = 0L
            swStartedEpochMs = null
            swLaps = emptyList()
        } else {
            swRunState = persisted.stopwatchRunState
            swAccumulatedMs = persisted.stopwatchAccumulatedMs.coerceAtLeast(0L)
            swStartAnchorMs = persisted.stopwatchStartAnchorMs
            swStartedEpochMs = persisted.stopwatchStartedEpochMs.takeIf { it > 0L }
            swLaps = persisted.stopwatchLaps
        }

        if (persisted.timerRunState == TimerRunState.RUNNING) {
            val target = persisted.timerTargetMs.coerceAtLeast(1000L)
            val remaining = persisted.timerEndAnchorMs - nowElapsed
            tmTargetMs = target
            tmPresetLabel = persisted.timerPresetLabel
            when {
                // Remaining can never exceed the target in the same boot session, so this means
                // elapsedRealtime was reset by a reboot (or the anchor is otherwise invalid).
                remaining > target -> {
                    tmRunState = TimerRunState.READY
                    tmPausedRemainingMs = target
                    tmEndAnchorMs = 0L
                }
                // Finished while the process was gone: show COMPLETED instead of silently resetting.
                remaining <= 0L -> {
                    tmRunState = TimerRunState.COMPLETED
                    tmPausedRemainingMs = 0L
                    tmEndAnchorMs = 0L
                }
                else -> {
                    tmRunState = TimerRunState.RUNNING
                    tmPausedRemainingMs = remaining
                    tmEndAnchorMs = persisted.timerEndAnchorMs
                }
            }
        } else {
            tmRunState = persisted.timerRunState
            tmTargetMs = persisted.timerTargetMs.coerceAtLeast(1000L)
            tmPausedRemainingMs = persisted.timerRemainingPausedMs.coerceIn(0L, tmTargetMs)
            tmEndAnchorMs = 0L
            tmPresetLabel = persisted.timerPresetLabel
        }

        emitSnapshotsLocked()
        updateTickerLocked()
    }

    @Synchronized
    fun startOrResumeStopwatch() {
        val now = clock.elapsedRealtimeMs()
        when (swRunState) {
            ClockRunState.READY -> {
                swAccumulatedMs = 0L
                swStartAnchorMs = now
                swStartedEpochMs = clock.epochNowMs()
                swLaps = emptyList()
                swRunState = ClockRunState.RUNNING
            }
            ClockRunState.PAUSED -> {
                swStartAnchorMs = now
                swRunState = ClockRunState.RUNNING
            }
            ClockRunState.RUNNING -> return
        }
        emitSnapshotsLocked()
        updateTickerLocked()
        persistAndNotifyLocked()
    }

    @Synchronized
    fun pauseStopwatch() {
        if (swRunState != ClockRunState.RUNNING) return
        val now = clock.elapsedRealtimeMs()
        swAccumulatedMs += (now - swStartAnchorMs).coerceAtLeast(0L)
        swRunState = ClockRunState.PAUSED
        emitSnapshotsLocked()
        updateTickerLocked()
        persistAndNotifyLocked()
    }

    @Synchronized
    fun toggleStopwatch() {
        if (swRunState == ClockRunState.RUNNING) pauseStopwatch() else startOrResumeStopwatch()
    }

    @Synchronized
    fun resetStopwatch() {
        swRunState = ClockRunState.READY
        swAccumulatedMs = 0L
        swStartAnchorMs = 0L
        swStartedEpochMs = null
        swLaps = emptyList()
        emitSnapshotsLocked()
        updateTickerLocked()
        persistAndNotifyLocked()
    }

    @Synchronized
    fun recordLap() {
        if (swRunState == ClockRunState.READY) return
        val split = currentStopwatchElapsedLocked()
        val prevSplit = swLaps.maxOfOrNull { it.splitTimeMs } ?: 0L
        if (swRunState == ClockRunState.PAUSED && split <= prevSplit) return
        val lapNumber = (swLaps.maxOfOrNull { it.number } ?: 0) + 1
        val lapDuration = (split - prevSplit).coerceAtLeast(0L)
        val newLap = ActiveLap(
            number = lapNumber,
            lapDurationMs = lapDuration,
            splitTimeMs = split
        )
        swLaps = listOf(newLap) + swLaps
        emitSnapshotsLocked()
        persistAndNotifyLocked()
    }

    @Synchronized
    fun renameActiveLap(lapNumber: Int, customName: String) {
        swLaps = swLaps.map { lap ->
            if (lap.number == lapNumber) lap.copy(customName = customName.trim()) else lap
        }
        emitSnapshotsLocked()
        persistAndNotifyLocked()
    }

    @Synchronized
    fun setCountdownTarget(durationMs: Long, presetLabel: String) {
        val safeTarget = durationMs.coerceAtLeast(1000L)
        tmRunState = TimerRunState.READY
        tmTargetMs = safeTarget
        tmPausedRemainingMs = safeTarget
        tmEndAnchorMs = 0L
        tmPresetLabel = presetLabel.ifBlank { TimeFormatter.formatPresetDuration(safeTarget) }
        emitSnapshotsLocked()
        updateTickerLocked()
        persistAndNotifyLocked()
    }

    @Synchronized
    fun startOrResumeCountdown() {
        val now = clock.elapsedRealtimeMs()
        when (tmRunState) {
            TimerRunState.READY, TimerRunState.COMPLETED -> {
                tmPausedRemainingMs = tmTargetMs
                tmEndAnchorMs = now + tmTargetMs
                tmStartedEpochMs = clock.epochNowMs()
                tmRunState = TimerRunState.RUNNING
            }
            TimerRunState.PAUSED -> {
                if (tmPausedRemainingMs <= 0L) {
                    tmPausedRemainingMs = tmTargetMs
                }
                tmEndAnchorMs = now + tmPausedRemainingMs
                tmRunState = TimerRunState.RUNNING
            }
            TimerRunState.RUNNING -> return
        }
        emitSnapshotsLocked()
        updateTickerLocked()
        persistAndNotifyLocked()
    }

    @Synchronized
    fun pauseCountdown() {
        if (tmRunState != TimerRunState.RUNNING) return
        val now = clock.elapsedRealtimeMs()
        tmPausedRemainingMs = (tmEndAnchorMs - now).coerceAtLeast(0L)
        tmRunState = TimerRunState.PAUSED
        emitSnapshotsLocked()
        updateTickerLocked()
        persistAndNotifyLocked()
    }

    @Synchronized
    fun resetCountdown() {
        tmRunState = TimerRunState.READY
        tmPausedRemainingMs = tmTargetMs
        tmEndAnchorMs = 0L
        emitSnapshotsLocked()
        updateTickerLocked()
        persistAndNotifyLocked()
    }

    @Synchronized
    fun syncTick() {
        val now = clock.elapsedRealtimeMs()
        if (tmRunState == TimerRunState.RUNNING) {
            val remaining = tmEndAnchorMs - now
            if (remaining <= 0L) {
                tmRunState = TimerRunState.COMPLETED
                tmPausedRemainingMs = 0L
                val startedEpoch = tmStartedEpochMs ?: clock.epochNowMs()
                _timerCompletions.tryEmit(
                    TimerCompletionEvent(
                        label = tmPresetLabel,
                        durationMs = tmTargetMs,
                        startedAtEpochMs = startedEpoch
                    )
                )
                persistAndNotifyLocked()
            }
        }
        emitSnapshotsLocked()
        updateTickerLocked()
    }

    @Synchronized
    fun currentStopwatchElapsedMs(): Long = currentStopwatchElapsedLocked()

    @Synchronized
    fun currentSnapshotForPersistence(): PersistedClockState = buildPersistedStateLocked()

    private fun currentStopwatchElapsedLocked(): Long {
        return when (swRunState) {
            ClockRunState.READY -> 0L
            ClockRunState.PAUSED -> swAccumulatedMs
            ClockRunState.RUNNING -> {
                val delta = (clock.elapsedRealtimeMs() - swStartAnchorMs).coerceAtLeast(0L)
                swAccumulatedMs + delta
            }
        }
    }

    private fun currentCountdownRemainingLocked(): Long {
        return when (tmRunState) {
            TimerRunState.READY -> tmTargetMs
            TimerRunState.PAUSED -> tmPausedRemainingMs
            TimerRunState.COMPLETED -> 0L
            TimerRunState.RUNNING -> (tmEndAnchorMs - clock.elapsedRealtimeMs()).coerceAtLeast(0L)
        }
    }

    private fun emitSnapshotsLocked() {
        val elapsed = currentStopwatchElapsedLocked()
        _stopwatchState.value = StopwatchSnapshot(
            runState = swRunState,
            elapsedMs = elapsed,
            laps = swLaps,
            analytics = LapAnalyticsCalculator.calculate(swLaps),
            startedAtEpochMs = swStartedEpochMs
        )

        _countdownState.value = CountdownSnapshot(
            runState = tmRunState,
            targetDurationMs = tmTargetMs,
            remainingMs = currentCountdownRemainingLocked(),
            activePresetLabel = tmPresetLabel
        )
    }

    private fun updateTickerLocked() {
        val needsTick = swRunState == ClockRunState.RUNNING || tmRunState == TimerRunState.RUNNING
        if (needsTick && (tickerJob == null || tickerJob?.isActive != true)) {
            tickerJob = scope.launch {
                while (isActive) {
                    delay(30L)
                    syncTick()
                }
            }
        } else if (!needsTick) {
            tickerJob?.cancel()
            tickerJob = null
        }
    }

    private fun buildPersistedStateLocked(): PersistedClockState {
        return PersistedClockState(
            stopwatchRunState = swRunState,
            stopwatchAccumulatedMs = swAccumulatedMs,
            stopwatchStartAnchorMs = swStartAnchorMs,
            stopwatchStartedEpochMs = swStartedEpochMs ?: 0L,
            stopwatchLaps = swLaps,
            timerRunState = tmRunState,
            timerTargetMs = tmTargetMs,
            timerRemainingPausedMs = tmPausedRemainingMs,
            timerEndAnchorMs = tmEndAnchorMs,
            timerPresetLabel = tmPresetLabel
        )
    }

    private fun persistAndNotifyLocked() {
        val snapshot = buildPersistedStateLocked()
        persistChannel.trySend(snapshot)
        onExternalSync?.invoke()
    }
}
