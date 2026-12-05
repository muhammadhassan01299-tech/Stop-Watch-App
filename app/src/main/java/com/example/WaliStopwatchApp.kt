package com.example

import android.app.Application
import com.example.data.local.WaliDatabase
import com.example.data.local.WaliRepository
import com.example.data.preferences.UserPreferencesRepository
import com.example.domain.SystemMonotonicClock
import com.example.domain.TimingCoordinator
import com.example.system.NotificationHelper
import com.example.system.SoundFeedbackManager
import com.example.system.WaliStopwatchWidgetProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AppContainer(private val application: Application) {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Completes once saved stopwatch/timer state has been loaded into the coordinator. */
    val restoreComplete = CompletableDeferred<Unit>()

    val database: WaliDatabase by lazy { WaliDatabase.create(application) }
    val repository: WaliRepository by lazy { WaliRepository(database.waliDao()) }
    val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(application)
    }
    val soundFeedbackManager: SoundFeedbackManager by lazy {
        SoundFeedbackManager(application)
    }
    val notificationHelper: NotificationHelper by lazy {
        NotificationHelper(application)
    }

    val timingCoordinator: TimingCoordinator by lazy {
        TimingCoordinator(
            clock = SystemMonotonicClock(),
            scope = applicationScope,
            onPersistSnapshot = { snapshot ->
                preferencesRepository.saveClockSnapshot(snapshot)
            },
            onExternalSync = {
                WaliStopwatchWidgetProvider.requestUpdate(application)
            }
        )
    }

    fun initialize() {
        notificationHelper.ensureChannels()
        applicationScope.launch(Dispatchers.IO) {
            try {
                repository.ensureDefaultPresetsSeeded()
                val persisted = preferencesRepository.loadClockSnapshot()
                timingCoordinator.restore(persisted)
                WaliStopwatchWidgetProvider.requestUpdate(application)
            } finally {
                restoreComplete.complete(Unit)
            }
        }
        applicationScope.launch {
            timingCoordinator.timerCompletions.collect { event ->
                val prefs = preferencesRepository.userPreferences.first()
                soundFeedbackManager.playSound(SoundFeedbackManager.Effect.TIMER_COMPLETE, prefs.soundEnabled)
                soundFeedbackManager.vibrateAlarm(prefs.hapticsEnabled)
                if (prefs.timerNotificationsEnabled) {
                    notificationHelper.showTimerCompletedNotification(event.label)
                }
                repository.saveTimerSession(
                    label = event.label,
                    startedAtEpochMs = event.startedAtEpochMs,
                    durationMs = event.durationMs
                )
            }
        }
    }
}

class WaliStopwatchApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.initialize()
    }
}
