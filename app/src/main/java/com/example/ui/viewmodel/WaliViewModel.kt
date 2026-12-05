package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.WaliStopwatchApp
import com.example.data.local.SessionWithLaps
import com.example.data.local.TimerPresetEntity
import com.example.data.local.WaliRepository
import com.example.data.preferences.AppThemeMode
import com.example.data.preferences.DigitStyle
import com.example.data.preferences.LapDisplayMode
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.domain.CountdownSnapshot
import com.example.domain.StopwatchSnapshot
import com.example.domain.TimeFormatter
import com.example.domain.TimingCoordinator
import com.example.system.SoundFeedbackManager
import com.example.system.TimerForegroundService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class HistoryFilter(val label: String) {
    ALL("All"),
    STOPWATCH("Stopwatch"),
    TIMER("Timer")
}

class WaliViewModel(
    application: Application,
    private val coordinator: TimingCoordinator,
    private val repository: WaliRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val soundFeedbackManager: SoundFeedbackManager
) : AndroidViewModel(application) {

    val stopwatchState: StateFlow<StopwatchSnapshot> = coordinator.stopwatchState
    val countdownState: StateFlow<CountdownSnapshot> = coordinator.countdownState

    val userPreferences: StateFlow<UserPreferences> = preferencesRepository.userPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferences()
        )

    val presets: StateFlow<List<TimerPresetEntity>> = repository.observePresets()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _historyFilter = MutableStateFlow(HistoryFilter.ALL)
    val historyFilter: StateFlow<HistoryFilter> = _historyFilter.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val filteredSessions: StateFlow<List<SessionWithLaps>> = combine(
        _searchQuery.flatMapLatest { query -> repository.searchSessions(query) },
        _historyFilter
    ) { sessions, filter ->
        when (filter) {
            HistoryFilter.ALL -> sessions
            HistoryFilter.STOPWATCH -> sessions.filter { it.session.mode == "STOPWATCH" }
            HistoryFilter.TIMER -> sessions.filter { it.session.mode == "TIMER" }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    // --- Stopwatch Actions ---
    fun toggleStopwatch() {
        val wasRunning = stopwatchState.value.runState == com.example.domain.ClockRunState.RUNNING
        coordinator.toggleStopwatch()
        soundFeedbackManager.playSound(
            if (wasRunning) SoundFeedbackManager.Effect.PAUSE else SoundFeedbackManager.Effect.START,
            userPreferences.value.soundEnabled
        )
    }

    fun resetStopwatch() {
        coordinator.resetStopwatch()
        soundFeedbackManager.playSound(SoundFeedbackManager.Effect.RESET, userPreferences.value.soundEnabled)
    }

    fun recordLap() {
        coordinator.recordLap()
        soundFeedbackManager.playSound(SoundFeedbackManager.Effect.LAP, userPreferences.value.soundEnabled)
    }

    fun renameActiveLap(lapNumber: Int, customName: String) {
        coordinator.renameActiveLap(lapNumber, customName)
    }

    fun saveStopwatchSession(customTitle: String = "") {
        val snap = stopwatchState.value
        if (snap.elapsedMs <= 0L && snap.laps.isEmpty()) return
        val startedAt = snap.startedAtEpochMs ?: System.currentTimeMillis()
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveStopwatchSession(
                title = customTitle,
                startedAtEpochMs = startedAt,
                totalDurationMs = snap.elapsedMs,
                laps = snap.laps
            )
            _toastMessages.tryEmit("Session saved to History")
        }
    }

    // --- Countdown Timer Actions ---
    fun selectTimerPreset(preset: TimerPresetEntity) {
        coordinator.setCountdownTarget(preset.durationMs, preset.label)
        TimerForegroundService.stopService(getApplication())
    }

    fun setCustomTimerDuration(hours: Int, minutes: Int, seconds: Int) {
        val totalMs = ((hours.coerceAtLeast(0) * 3600L) +
            (minutes.coerceIn(0, 59) * 60L) +
            seconds.coerceIn(0, 59)) * 1000L
        val safeMs = totalMs.coerceAtLeast(1000L)
        coordinator.setCountdownTarget(safeMs, TimeFormatter.formatPresetDuration(safeMs))
        TimerForegroundService.stopService(getApplication())
    }

    fun toggleCountdown() {
        val snap = countdownState.value
        val wasRunning = snap.runState == com.example.domain.TimerRunState.RUNNING
        if (wasRunning) {
            coordinator.pauseCountdown()
            TimerForegroundService.stopService(getApplication())
            soundFeedbackManager.playSound(SoundFeedbackManager.Effect.PAUSE, userPreferences.value.soundEnabled)
        } else {
            coordinator.startOrResumeCountdown()
            if (userPreferences.value.timerNotificationsEnabled) {
                TimerForegroundService.startService(getApplication(), countdownState.value.activePresetLabel)
            }
            soundFeedbackManager.playSound(SoundFeedbackManager.Effect.START, userPreferences.value.soundEnabled)
        }
    }

    fun resetCountdown() {
        coordinator.resetCountdown()
        TimerForegroundService.stopService(getApplication())
        soundFeedbackManager.playSound(SoundFeedbackManager.Effect.RESET, userPreferences.value.soundEnabled)
    }

    fun addCustomPreset(label: String, durationMs: Long) {
        if (durationMs <= 0L) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.addPreset(label, durationMs, isFavorite = true)
            _toastMessages.tryEmit("Preset saved")
        }
    }

    fun togglePresetFavorite(preset: TimerPresetEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.togglePresetFavorite(preset.id, preset.isFavorite)
        }
    }

    fun deletePreset(presetId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deletePreset(presetId)
        }
    }

    // --- History & Export Actions ---
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setHistoryFilter(filter: HistoryFilter) {
        _historyFilter.value = filter
    }

    fun renameSavedLap(lapId: Long, newName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.renameLap(lapId, newName)
        }
    }

    fun renameSavedSession(sessionId: Long, newTitle: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.renameSession(sessionId, newTitle)
        }
    }

    fun deleteSavedSession(sessionId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSession(sessionId)
            _toastMessages.tryEmit("Session deleted")
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAllSessions()
            _toastMessages.tryEmit("History cleared")
        }
    }

    fun buildShareTextIntent(session: SessionWithLaps): Intent {
        val text = WaliRepository.buildFormattedTextReport(session)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Wali Stopwatch: ${session.session.title}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        return Intent.createChooser(sendIntent, "Share Session Report")
    }

    fun exportCsvAndLaunchShare(session: SessionWithLaps, onIntentReady: (Intent) -> Unit) {
        viewModelScope.launch {
            val intent = withContext(Dispatchers.IO) {
                val app = getApplication<Application>()
                val exportDir = File(app.cacheDir, "exports").apply { mkdirs() }
                val safeName = session.session.title
                    .replace(Regex("[^A-Za-z0-9_-]"), "_")
                    .take(32)
                    .ifBlank { "session" }
                val file = File(exportDir, "wali_${safeName}_${session.session.id}.csv")
                file.writeText(WaliRepository.buildCsvReport(session))
                val uri = FileProvider.getUriForFile(
                    app,
                    "${app.packageName}.fileprovider",
                    file
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_SUBJECT, "Wali Stopwatch CSV: ${session.session.title}")
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                Intent.createChooser(shareIntent, "Export CSV Report")
            }
            onIntentReady(intent)
        }
    }

    // --- Settings Actions ---
    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setDigitStyle(style: DigitStyle) {
        viewModelScope.launch { preferencesRepository.setDigitStyle(style) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setSoundEnabled(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setHapticsEnabled(enabled) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setKeepScreenOn(enabled) }
    }

    fun setDimmedAod(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setDimmedAod(enabled) }
    }

    fun setLapDisplayMode(mode: LapDisplayMode) {
        viewModelScope.launch { preferencesRepository.setLapDisplayMode(mode) }
    }

    fun setReducedMotion(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setReducedMotion(enabled) }
    }

    fun setTimerNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setTimerNotificationsEnabled(enabled) }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as WaliStopwatchApp)
                val container = app.container
                WaliViewModel(
                    application = app,
                    coordinator = container.timingCoordinator,
                    repository = container.repository,
                    preferencesRepository = container.preferencesRepository,
                    soundFeedbackManager = container.soundFeedbackManager
                )
            }
        }
    }
}
