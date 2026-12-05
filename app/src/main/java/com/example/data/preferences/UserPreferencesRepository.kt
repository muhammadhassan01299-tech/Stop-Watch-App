package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.ActiveLap
import com.example.domain.ClockRunState
import com.example.domain.TimerRunState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "wali_prefs")

enum class AppThemeMode(val displayName: String) {
    NEON_BLUE("Neon Blue"),
    COSMIC_PURPLE("Cosmic Purple"),
    CYBER_GREEN("Cyber Green"),
    DAYLIGHT_LIGHT("Daylight HUD")
}

enum class DigitStyle(val displayName: String) {
    ORBITRON("Futuristic"),
    DIGITAL_MONO("Digital Mono"),
    CLEAN_SANS("Clean Geometric")
}

enum class LapDisplayMode(val displayName: String) {
    SPLIT_AND_DELTA("Split & Delta"),
    SPLIT_ONLY("Split Only"),
    COMPACT("Compact")
}

data class UserPreferences(
    val themeMode: AppThemeMode = AppThemeMode.NEON_BLUE,
    val digitStyle: DigitStyle = DigitStyle.DIGITAL_MONO,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val keepScreenOn: Boolean = true,
    val dimmedAod: Boolean = false,
    val lapDisplayMode: LapDisplayMode = LapDisplayMode.SPLIT_AND_DELTA,
    val reducedMotion: Boolean = false,
    val timerNotificationsEnabled: Boolean = true
)

data class PersistedClockState(
    val stopwatchRunState: ClockRunState = ClockRunState.READY,
    val stopwatchAccumulatedMs: Long = 0L,
    val stopwatchStartAnchorMs: Long = 0L,
    val stopwatchStartedEpochMs: Long = 0L,
    val stopwatchLaps: List<ActiveLap> = emptyList(),
    val timerRunState: TimerRunState = TimerRunState.READY,
    val timerTargetMs: Long = 10 * 60 * 1000L,
    val timerRemainingPausedMs: Long = 10 * 60 * 1000L,
    val timerEndAnchorMs: Long = 0L,
    val timerPresetLabel: String = "10m Focus"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DIGIT_STYLE = stringPreferencesKey("digit_style")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val DIMMED_AOD = booleanPreferencesKey("dimmed_aod")
        val LAP_DISPLAY_MODE = stringPreferencesKey("lap_display_mode")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val TIMER_NOTIFICATIONS = booleanPreferencesKey("timer_notifications")

        // Active monotonic snapshot keys
        val SW_STATE = stringPreferencesKey("sw_state")
        val SW_ACCUMULATED_MS = longPreferencesKey("sw_accumulated_ms")
        val SW_START_ANCHOR_MS = longPreferencesKey("sw_start_anchor_ms")
        val SW_STARTED_EPOCH_MS = longPreferencesKey("sw_started_epoch_ms")
        val SW_LAPS_JSON = stringPreferencesKey("sw_laps_json")

        val TM_STATE = stringPreferencesKey("tm_state")
        val TM_TARGET_MS = longPreferencesKey("tm_target_ms")
        val TM_PAUSED_REMAINING_MS = longPreferencesKey("tm_paused_remaining_ms")
        val TM_END_ANCHOR_MS = longPreferencesKey("tm_end_anchor_ms")
        val TM_LABEL = stringPreferencesKey("tm_label")
    }

    val userPreferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                ?: AppThemeMode.NEON_BLUE,
            digitStyle = prefs[Keys.DIGIT_STYLE]?.let { runCatching { DigitStyle.valueOf(it) }.getOrNull() }
                ?: DigitStyle.DIGITAL_MONO,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            dimmedAod = prefs[Keys.DIMMED_AOD] ?: false,
            lapDisplayMode = prefs[Keys.LAP_DISPLAY_MODE]?.let { runCatching { LapDisplayMode.valueOf(it) }.getOrNull() }
                ?: LapDisplayMode.SPLIT_AND_DELTA,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            timerNotificationsEnabled = prefs[Keys.TIMER_NOTIFICATIONS] ?: true
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDigitStyle(style: DigitStyle) {
        context.dataStore.edit { it[Keys.DIGIT_STYLE] = style.name }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setDimmedAod(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DIMMED_AOD] = enabled }
    }

    suspend fun setLapDisplayMode(mode: LapDisplayMode) {
        context.dataStore.edit { it[Keys.LAP_DISPLAY_MODE] = mode.name }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    suspend fun setTimerNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TIMER_NOTIFICATIONS] = enabled }
    }

    suspend fun saveClockSnapshot(state: PersistedClockState) {
        val lapsArray = JSONArray()
        state.stopwatchLaps.forEach { lap ->
            lapsArray.put(
                JSONObject().apply {
                    put("n", lap.number)
                    put("d", lap.lapDurationMs)
                    put("s", lap.splitTimeMs)
                    put("c", lap.customName)
                }
            )
        }
        context.dataStore.edit { prefs ->
            prefs[Keys.SW_STATE] = state.stopwatchRunState.name
            prefs[Keys.SW_ACCUMULATED_MS] = state.stopwatchAccumulatedMs
            prefs[Keys.SW_START_ANCHOR_MS] = state.stopwatchStartAnchorMs
            prefs[Keys.SW_STARTED_EPOCH_MS] = state.stopwatchStartedEpochMs
            prefs[Keys.SW_LAPS_JSON] = lapsArray.toString()

            prefs[Keys.TM_STATE] = state.timerRunState.name
            prefs[Keys.TM_TARGET_MS] = state.timerTargetMs
            prefs[Keys.TM_PAUSED_REMAINING_MS] = state.timerRemainingPausedMs
            prefs[Keys.TM_END_ANCHOR_MS] = state.timerEndAnchorMs
            prefs[Keys.TM_LABEL] = state.timerPresetLabel
        }
    }

    suspend fun loadClockSnapshot(): PersistedClockState {
        val prefs = context.dataStore.data.first()
        val laps = mutableListOf<ActiveLap>()
        val rawLaps = prefs[Keys.SW_LAPS_JSON]
        if (!rawLaps.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(rawLaps)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    laps.add(
                        ActiveLap(
                            number = obj.getInt("n"),
                            lapDurationMs = obj.getLong("d"),
                            splitTimeMs = obj.getLong("s"),
                            customName = obj.optString("c", "")
                        )
                    )
                }
            }
        }
        return PersistedClockState(
            stopwatchRunState = prefs[Keys.SW_STATE]?.let { runCatching { ClockRunState.valueOf(it) }.getOrNull() }
                ?: ClockRunState.READY,
            stopwatchAccumulatedMs = prefs[Keys.SW_ACCUMULATED_MS] ?: 0L,
            stopwatchStartAnchorMs = prefs[Keys.SW_START_ANCHOR_MS] ?: 0L,
            stopwatchStartedEpochMs = prefs[Keys.SW_STARTED_EPOCH_MS] ?: 0L,
            stopwatchLaps = laps,
            timerRunState = prefs[Keys.TM_STATE]?.let { runCatching { TimerRunState.valueOf(it) }.getOrNull() }
                ?: TimerRunState.READY,
            timerTargetMs = prefs[Keys.TM_TARGET_MS] ?: (10 * 60 * 1000L),
            timerRemainingPausedMs = prefs[Keys.TM_PAUSED_REMAINING_MS] ?: (10 * 60 * 1000L),
            timerEndAnchorMs = prefs[Keys.TM_END_ANCHOR_MS] ?: 0L,
            timerPresetLabel = prefs[Keys.TM_LABEL] ?: "10m Focus"
        )
    }
}
