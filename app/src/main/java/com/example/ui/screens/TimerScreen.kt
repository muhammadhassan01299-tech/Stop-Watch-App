package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.TimerPresetEntity
import com.example.data.preferences.UserPreferences
import com.example.domain.CountdownSnapshot
import com.example.domain.TimeFormatter
import com.example.domain.TimerRunState
import com.example.ui.components.ChronoHudDial
import com.example.ui.components.HudSectionCard
import com.example.ui.components.NeonActionButton
import com.example.ui.components.WaliTopHeader
import com.example.ui.theme.LocalWaliHudColors
import com.example.ui.theme.digitFontFamily

@Composable
fun TimerScreen(
    snapshot: CountdownSnapshot,
    presets: List<TimerPresetEntity>,
    preferences: UserPreferences,
    onToggleStartPause: () -> Unit,
    onReset: () -> Unit,
    onSetCustomDuration: (Int, Int, Int) -> Unit,
    onSelectPreset: (TimerPresetEntity) -> Unit,
    onAddPreset: (String, Long) -> Unit,
    onToggleFavorite: (TimerPresetEntity) -> Unit,
    onDeletePreset: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hud = LocalWaliHudColors.current
    val haptic = LocalHapticFeedback.current
    var showAddPresetDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { onToggleStartPause() }
    )

    fun handleStartPauseClick() {
        if (preferences.hapticsEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        val shouldStart = snapshot.runState != TimerRunState.RUNNING
        if (shouldStart &&
            preferences.timerNotificationsEnabled &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        ) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        onToggleStartPause()
    }

    val timeParts = remember(snapshot.remainingMs) {
        TimeFormatter.formatCompactCountdownParts(snapshot.remainingMs)
    }
    val statusText = when (snapshot.runState) {
        TimerRunState.READY -> "SET TIMER"
        TimerRunState.RUNNING -> "RUNNING"
        TimerRunState.PAUSED -> "PAUSED"
        TimerRunState.COMPLETED -> "COMPLETED"
    }
    val statusColor = when (snapshot.runState) {
        TimerRunState.READY -> hud.mutedText
        TimerRunState.RUNNING -> hud.ringStart
        TimerRunState.PAUSED -> hud.warningAccent
        TimerRunState.COMPLETED -> hud.fastestBadge
    }

    val totalSeconds = (snapshot.targetDurationMs / 1000L).toInt().coerceAtLeast(1)
    val currentHours = (totalSeconds / 3600).coerceIn(0, 23)
    val currentMinutes = ((totalSeconds % 3600) / 60).coerceIn(0, 59)
    val currentSeconds = (totalSeconds % 60).coerceIn(0, 59)
    val isEditable = snapshot.runState == TimerRunState.READY || snapshot.runState == TimerRunState.COMPLETED

    Column(modifier = modifier.fillMaxSize()) {
        WaliTopHeader(
            title = "TIMER",
            subtitle = "COUNTDOWN & TELEMETRY ALERTS",
            onOpenSettings = onOpenSettings
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            val isWideLandscape = maxWidth >= 600.dp || (maxWidth > maxHeight && maxWidth >= 520.dp)

            if (isWideLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        ChronoHudDial(
                            mainDigits = timeParts.mainDigits,
                            centiseconds = timeParts.centiseconds,
                            statusLabel = statusText,
                            progressFraction = snapshot.progressFraction,
                            isRunning = snapshot.runState == TimerRunState.RUNNING,
                            digitStyle = preferences.digitStyle,
                            reducedMotion = preferences.reducedMotion,
                            dimmedAod = preferences.dimmedAod,
                            secondaryCaption = snapshot.activePresetLabel,
                            statusColor = statusColor,
                            modifier = Modifier.widthIn(max = 250.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        TimerControlRow(
                            snapshot = snapshot,
                            onReset = {
                                if (preferences.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onReset()
                            },
                            onStartPause = { handleStartPauseClick() }
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TimerSetDurationCard(
                            hours = currentHours,
                            minutes = currentMinutes,
                            seconds = currentSeconds,
                            enabled = isEditable,
                            preferences = preferences,
                            onDurationChange = onSetCustomDuration
                        )
                        TimerPresetsCard(
                            presets = presets,
                            activeDurationMs = snapshot.targetDurationMs,
                            enabled = isEditable,
                            onSelectPreset = onSelectPreset,
                            onToggleFavorite = onToggleFavorite,
                            onDeletePreset = onDeletePreset,
                            onAddClick = { showAddPresetDialog = true }
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 560.dp)
                        .align(Alignment.Center)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ChronoHudDial(
                        mainDigits = timeParts.mainDigits,
                        centiseconds = timeParts.centiseconds,
                        statusLabel = statusText,
                        progressFraction = snapshot.progressFraction,
                        isRunning = snapshot.runState == TimerRunState.RUNNING,
                        digitStyle = preferences.digitStyle,
                        reducedMotion = preferences.reducedMotion,
                        dimmedAod = preferences.dimmedAod,
                        secondaryCaption = snapshot.activePresetLabel,
                        statusColor = statusColor,
                        modifier = Modifier
                            .widthIn(max = 250.dp)
                            .fillMaxWidth(0.68f)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    TimerControlRow(
                        snapshot = snapshot,
                        reducedMotion = preferences.reducedMotion,
                        onReset = {
                            if (preferences.hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onReset()
                        },
                        onStartPause = { handleStartPauseClick() }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    AnimatedVisibility(
                        visible = isEditable,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column {
                            TimerSetDurationCard(
                                hours = currentHours,
                                minutes = currentMinutes,
                                seconds = currentSeconds,
                                enabled = isEditable,
                                preferences = preferences,
                                onDurationChange = onSetCustomDuration
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }

                    TimerPresetsCard(
                        presets = presets,
                        activeDurationMs = snapshot.targetDurationMs,
                        enabled = isEditable,
                        onSelectPreset = onSelectPreset,
                        onToggleFavorite = onToggleFavorite,
                        onDeletePreset = onDeletePreset,
                        onAddClick = { showAddPresetDialog = true }
                    )
                }
            }
        }
    }

    if (showAddPresetDialog) {
        var presetLabel by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddPresetDialog = false },
            title = { Text("Save Timer Preset") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Duration: ${TimeFormatter.formatPresetDuration(snapshot.targetDurationMs)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = hud.mutedText
                    )
                    OutlinedTextField(
                        value = presetLabel,
                        onValueChange = { presetLabel = it },
                        label = { Text("Preset Name") },
                        placeholder = { Text("e.g., Pomodoro Sprint") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("preset_name_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAddPreset(presetLabel, snapshot.targetDurationMs)
                        showAddPresetDialog = false
                    },
                    modifier = Modifier.testTag("preset_save_confirm")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddPresetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun TimerControlRow(
    snapshot: CountdownSnapshot,
    reducedMotion: Boolean = false,
    onReset: () -> Unit,
    onStartPause: () -> Unit
) {
    val hud = LocalWaliHudColors.current
    val isRunning = snapshot.runState == TimerRunState.RUNNING
    val canReset = snapshot.runState != TimerRunState.READY

    Row(
        horizontalArrangement = Arrangement.spacedBy(28.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NeonActionButton(
            icon = Icons.Outlined.Refresh,
            label = "RESET",
            accentColor = hud.mutedText,
            enabled = canReset,
            onClick = onReset,
            testTag = "timer_reset_button"
        )

        NeonActionButton(
            icon = if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            label = when (snapshot.runState) {
                TimerRunState.READY, TimerRunState.COMPLETED -> "START"
                TimerRunState.RUNNING -> "PAUSE"
                TimerRunState.PAUSED -> "RESUME"
            },
            accentColor = if (isRunning) hud.warningAccent else hud.ringEnd,
            isHero = true,
            isActivePulse = isRunning,
            reducedMotion = reducedMotion,
            onClick = onStartPause,
            testTag = "timer_start_pause_button"
        )
    }
}

@Composable
private fun TimerSetDurationCard(
    hours: Int,
    minutes: Int,
    seconds: Int,
    enabled: Boolean,
    preferences: UserPreferences,
    onDurationChange: (Int, Int, Int) -> Unit
) {
    val hud = LocalWaliHudColors.current
    HudSectionCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "SET TIME",
                style = MaterialTheme.typography.labelLarge,
                color = hud.mutedText
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TimeUnitStepper(
                    label = "HOURS",
                    value = hours,
                    enabled = enabled,
                    preferences = preferences,
                    onIncrement = { onDurationChange((hours + 1) % 24, minutes, seconds) },
                    onDecrement = { onDurationChange((hours + 23) % 24, minutes, seconds) },
                    tagPrefix = "timer_hours"
                )
                Text(
                    text = ":",
                    style = MaterialTheme.typography.headlineMedium,
                    color = hud.ringStart
                )
                TimeUnitStepper(
                    label = "MINUTES",
                    value = minutes,
                    enabled = enabled,
                    preferences = preferences,
                    onIncrement = { onDurationChange(hours, (minutes + 1) % 60, seconds) },
                    onDecrement = { onDurationChange(hours, (minutes + 59) % 60, seconds) },
                    tagPrefix = "timer_minutes"
                )
                Text(
                    text = ":",
                    style = MaterialTheme.typography.headlineMedium,
                    color = hud.ringStart
                )
                TimeUnitStepper(
                    label = "SECONDS",
                    value = seconds,
                    enabled = enabled,
                    preferences = preferences,
                    onIncrement = { onDurationChange(hours, minutes, (seconds + 5) % 60) },
                    onDecrement = { onDurationChange(hours, minutes, (seconds + 55) % 60) },
                    tagPrefix = "timer_seconds"
                )
            }
        }
    }
}

@Composable
private fun TimeUnitStepper(
    label: String,
    value: Int,
    enabled: Boolean,
    preferences: UserPreferences,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    tagPrefix: String
) {
    val hud = LocalWaliHudColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onIncrement,
            enabled = enabled,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("${tagPrefix}_inc")
        ) {
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowUp,
                contentDescription = "Increase $label",
                tint = if (enabled) hud.ringStart else hud.mutedText.copy(alpha = 0.35f)
            )
        }
        AnimatedContent(
            targetState = value,
            transitionSpec = {
                if (preferences.reducedMotion) {
                    fadeIn(tween(120)) togetherWith fadeOut(tween(120))
                } else {
                    (slideInVertically(tween(160)) { it / 2 } + fadeIn(tween(160))) togetherWith
                        (slideOutVertically(tween(140)) { -it / 2 } + fadeOut(tween(140)))
                }
            },
            label = "${tagPrefix}_digit_roll"
        ) { digit ->
            Text(
                text = digit.toString().padStart(2, '0'),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = digitFontFamily(preferences.digitStyle),
                    fontFeatureSettings = "tnum",
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        IconButton(
            onClick = onDecrement,
            enabled = enabled,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("${tagPrefix}_dec")
        ) {
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = "Decrease $label",
                tint = if (enabled) hud.ringStart else hud.mutedText.copy(alpha = 0.35f)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = hud.mutedText
        )
    }
}

@Composable
private fun TimerPresetsCard(
    presets: List<TimerPresetEntity>,
    activeDurationMs: Long,
    enabled: Boolean,
    onSelectPreset: (TimerPresetEntity) -> Unit,
    onToggleFavorite: (TimerPresetEntity) -> Unit,
    onDeletePreset: (Long) -> Unit,
    onAddClick: () -> Unit
) {
    val hud = LocalWaliHudColors.current
    HudSectionCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(vertical = 12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "QUICK PRESETS",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = onAddClick,
                    modifier = Modifier.testTag("add_preset_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Save Current", style = MaterialTheme.typography.labelMedium)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(presets, key = { it.id }) { preset ->
                    val isSelected = preset.durationMs == activeDurationMs
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) hud.ringStart.copy(alpha = 0.16f) else hud.canvasBottom,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) hud.ringStart else hud.cardBorder
                        ),
                        modifier = Modifier
                            .clickable(enabled = enabled) { onSelectPreset(preset) }
                            .testTag("timer_preset_${preset.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Column {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isSelected) hud.ringStart else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = TimeFormatter.formatPresetDuration(preset.durationMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = hud.mutedText
                                )
                            }
                            IconButton(
                                onClick = { onToggleFavorite(preset) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = if (preset.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                    contentDescription = if (preset.isFavorite) "Unfavorite preset" else "Favorite preset",
                                    tint = if (preset.isFavorite) hud.warningAccent else hud.mutedText,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            if (presets.size > 1) {
                                IconButton(
                                    onClick = { onDeletePreset(preset.id) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Delete preset ${preset.label}",
                                        tint = hud.mutedText.copy(alpha = 0.65f),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
