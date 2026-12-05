package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.preferences.LapDisplayMode
import com.example.data.preferences.UserPreferences
import com.example.domain.ActiveLap
import com.example.domain.ClockRunState
import com.example.domain.LapAnalytics
import com.example.domain.StopwatchSnapshot
import com.example.domain.TimeFormatter
import com.example.ui.components.ChronoHudDial
import com.example.ui.components.HudSectionCard
import com.example.ui.components.NeonActionButton
import com.example.ui.components.WaliTopHeader
import com.example.ui.theme.LocalWaliHudColors
import com.example.ui.theme.digitFontFamily

@Composable
fun StopwatchScreen(
    snapshot: StopwatchSnapshot,
    preferences: UserPreferences,
    onToggleStartPause: () -> Unit,
    onReset: () -> Unit,
    onLap: () -> Unit,
    onRenameLap: (Int, String) -> Unit,
    onSaveSession: (String) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hud = LocalWaliHudColors.current
    val haptic = LocalHapticFeedback.current
    var lapToRename by remember { mutableStateOf<ActiveLap?>(null) }
    var showSaveDialog by remember { mutableStateOf(false) }

    val timeParts = remember(snapshot.elapsedMs) {
        TimeFormatter.formatStopwatchParts(snapshot.elapsedMs)
    }
    val secondsSweepProgress = remember(snapshot.elapsedMs) {
        ((snapshot.elapsedMs % 60_000L).toFloat() / 60_000f)
    }
    val statusText = when (snapshot.runState) {
        ClockRunState.READY -> "READY"
        ClockRunState.RUNNING -> "RUNNING"
        ClockRunState.PAUSED -> "PAUSED"
    }
    val statusColor = when (snapshot.runState) {
        ClockRunState.READY -> hud.mutedText
        ClockRunState.RUNNING -> hud.ringStart
        ClockRunState.PAUSED -> hud.warningAccent
    }

    fun triggerHaptic() {
        if (preferences.hapticsEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        WaliTopHeader(
            title = "STOPWATCH",
            subtitle = "WALI CHRONO • CONTROL EVERY SECOND.",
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
                            progressFraction = secondsSweepProgress,
                            isRunning = snapshot.runState == ClockRunState.RUNNING,
                            digitStyle = preferences.digitStyle,
                            reducedMotion = preferences.reducedMotion,
                            dimmedAod = preferences.dimmedAod,
                            statusColor = statusColor,
                            modifier = Modifier.widthIn(max = 260.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        StopwatchControlsRow(
                            snapshot = snapshot,
                            reducedMotion = preferences.reducedMotion,
                            onReset = {
                                triggerHaptic()
                                onReset()
                            },
                            onToggleStartPause = {
                                triggerHaptic()
                                onToggleStartPause()
                            },
                            onLap = {
                                triggerHaptic()
                                onLap()
                            },
                            onSave = {
                                triggerHaptic()
                                showSaveDialog = true
                            }
                        )
                    }

                    LapsTelemetryPanel(
                        laps = snapshot.laps,
                        analytics = snapshot.analytics,
                        preferences = preferences,
                        canSave = snapshot.elapsedMs > 0L,
                        onLapClick = { lapToRename = it },
                        onSaveClick = { showSaveDialog = true },
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight()
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 560.dp)
                        .align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ChronoHudDial(
                        mainDigits = timeParts.mainDigits,
                        centiseconds = timeParts.centiseconds,
                        statusLabel = statusText,
                        progressFraction = secondsSweepProgress,
                        isRunning = snapshot.runState == ClockRunState.RUNNING,
                        digitStyle = preferences.digitStyle,
                        reducedMotion = preferences.reducedMotion,
                        dimmedAod = preferences.dimmedAod,
                        statusColor = statusColor,
                        modifier = Modifier
                            .widthIn(max = 270.dp)
                            .fillMaxWidth(0.74f)
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    StopwatchControlsRow(
                        snapshot = snapshot,
                        reducedMotion = preferences.reducedMotion,
                        onReset = {
                            triggerHaptic()
                            onReset()
                        },
                        onToggleStartPause = {
                            triggerHaptic()
                            onToggleStartPause()
                        },
                        onLap = {
                            triggerHaptic()
                            onLap()
                        },
                        onSave = {
                            triggerHaptic()
                            showSaveDialog = true
                        }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    LapsTelemetryPanel(
                        laps = snapshot.laps,
                        analytics = snapshot.analytics,
                        preferences = preferences,
                        canSave = snapshot.elapsedMs > 0L,
                        onLapClick = { lapToRename = it },
                        onSaveClick = { showSaveDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(bottom = 12.dp)
                    )
                }
            }
        }
    }

    lapToRename?.let { targetLap ->
        var text by remember(targetLap.number) { mutableStateOf(targetLap.customName) }
        AlertDialog(
            onDismissRequest = { lapToRename = null },
            title = { Text("Rename Lap ${targetLap.number.toString().padStart(2, '0')}") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Custom lap label") },
                    placeholder = { Text("e.g., Sprint Interval 1") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lap_rename_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameLap(targetLap.number, text)
                        lapToRename = null
                    },
                    modifier = Modifier.testTag("lap_rename_confirm")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { lapToRename = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showSaveDialog) {
        var sessionTitle by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Session to History") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Elapsed: ${TimeFormatter.formatFullTime(snapshot.elapsedMs)} • ${snapshot.laps.size} laps",
                        style = MaterialTheme.typography.bodyMedium,
                        color = hud.mutedText
                    )
                    OutlinedTextField(
                        value = sessionTitle,
                        onValueChange = { sessionTitle = it },
                        label = { Text("Session Title (optional)") },
                        placeholder = { Text("Morning Track Intervals") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_session_title_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveSession(sessionTitle)
                        showSaveDialog = false
                    },
                    modifier = Modifier.testTag("save_session_confirm")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun StopwatchControlsRow(
    snapshot: StopwatchSnapshot,
    reducedMotion: Boolean,
    onReset: () -> Unit,
    onToggleStartPause: () -> Unit,
    onLap: () -> Unit,
    onSave: () -> Unit
) {
    val hud = LocalWaliHudColors.current
    val isRunning = snapshot.runState == ClockRunState.RUNNING
    val isPausedWithTime = snapshot.runState == ClockRunState.PAUSED && snapshot.elapsedMs > 0L
    val canReset = snapshot.elapsedMs > 0L || snapshot.laps.isNotEmpty()

    Row(
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NeonActionButton(
            icon = Icons.Outlined.Refresh,
            label = "RESET",
            accentColor = hud.mutedText,
            enabled = canReset,
            onClick = onReset,
            testTag = "stopwatch_reset_button"
        )

        NeonActionButton(
            icon = if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            label = when (snapshot.runState) {
                ClockRunState.READY -> "START"
                ClockRunState.RUNNING -> "PAUSE"
                ClockRunState.PAUSED -> "RESUME"
            },
            accentColor = if (isRunning) hud.warningAccent else hud.ringStart,
            isHero = true,
            isActivePulse = isRunning,
            reducedMotion = reducedMotion,
            onClick = onToggleStartPause,
            testTag = "stopwatch_start_pause_button"
        )

        if (isPausedWithTime) {
            NeonActionButton(
                icon = Icons.Outlined.Save,
                label = "SAVE",
                accentColor = hud.fastestBadge,
                enabled = true,
                onClick = onSave,
                testTag = "stopwatch_save_button"
            )
        } else {
            NeonActionButton(
                icon = Icons.Outlined.Flag,
                label = "LAP",
                accentColor = hud.ringEnd,
                enabled = isRunning,
                onClick = onLap,
                testTag = "stopwatch_lap_button"
            )
        }
    }
}

@Composable
private fun LapsTelemetryPanel(
    laps: List<ActiveLap>,
    analytics: LapAnalytics,
    preferences: UserPreferences,
    canSave: Boolean,
    onLapClick: (ActiveLap) -> Unit,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hud = LocalWaliHudColors.current
    val maxLapMs = remember(laps) { (laps.maxOfOrNull { it.lapDurationMs } ?: 1L).coerceAtLeast(1L) }

    HudSectionCard(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "LAPS",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (laps.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = hud.ringStart.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "${laps.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = hud.ringStart,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = canSave, enter = fadeIn(), exit = fadeOut()) {
                    TextButton(
                        onClick = onSaveClick,
                        modifier = Modifier.testTag("laps_header_save_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Save,
                            contentDescription = "Save session",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Archive", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            AnimatedVisibility(
                visible = laps.isNotEmpty() && analytics.averageLapMs != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                analytics.averageLapMs?.let { avgMs ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .padding(bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        analytics.fastestLapMs?.let { fast ->
                            TelemetryPill(
                                label = "FAST",
                                value = TimeFormatter.formatFullTime(fast),
                                color = hud.fastestBadge,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        TelemetryPill(
                            label = "AVG",
                            value = TimeFormatter.formatFullTime(avgMs),
                            color = hud.ringStart,
                            modifier = Modifier.weight(1f)
                        )
                        analytics.slowestLapMs?.let { slow ->
                            TelemetryPill(
                                label = "SLOW",
                                value = TimeFormatter.formatFullTime(slow),
                                color = hud.slowestBadge,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = hud.cardBorder)

            if (laps.isEmpty()) {
                val emptyPulse = rememberInfiniteTransition(label = "empty_laps")
                val iconAlpha by emptyPulse.animateFloat(
                    initialValue = 0.4f,
                    targetValue = 0.85f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1600, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "empty_alpha"
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Timer,
                            contentDescription = null,
                            tint = hud.ringStart.copy(alpha = if (preferences.reducedMotion) 0.55f else iconAlpha),
                            modifier = Modifier.size(38.dp)
                        )
                        Text(
                            text = "NO LAPS RECORDED",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Start the chronometer and tap LAP to capture splits, deltas, and speed telemetry.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = hud.mutedText
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 6.dp)
                ) {
                    items(laps, key = { it.number }) { lap ->
                        val isFastest = analytics.fastestLapNumber == lap.number
                        val isSlowest = analytics.slowestLapNumber == lap.number
                        val badgeColor = when {
                            isFastest -> hud.fastestBadge
                            isSlowest -> hud.slowestBadge
                            else -> hud.ringStart
                        }
                        val targetBarFraction = (lap.lapDurationMs.toFloat() / maxLapMs.toFloat()).coerceIn(0.08f, 1f)
                        val animatedBar by animateFloatAsState(
                            targetValue = targetBarFraction,
                            animationSpec = spring(stiffness = Spring.StiffnessLow),
                            label = "lap_bar_${lap.number}"
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .clickable { onLapClick(lap) }
                                .padding(horizontal = 16.dp, vertical = 9.dp)
                                .testTag("lap_row_${lap.number}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(badgeColor)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = lap.customName.ifBlank {
                                                    "Lap ${lap.number.toString().padStart(2, '0')}"
                                                },
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (isFastest || isSlowest) {
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = if (isFastest) "FASTEST" else "SLOWEST",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = badgeColor
                                                )
                                            }
                                        }
                                        if (preferences.lapDisplayMode == LapDisplayMode.SPLIT_AND_DELTA) {
                                            Text(
                                                text = "Delta ${TimeFormatter.formatLapDelta(lap.lapDurationMs)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = hud.mutedText
                                            )
                                        }
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val displayTime = when (preferences.lapDisplayMode) {
                                        LapDisplayMode.SPLIT_AND_DELTA,
                                        LapDisplayMode.SPLIT_ONLY -> TimeFormatter.formatFullTime(lap.splitTimeMs)
                                        LapDisplayMode.COMPACT -> TimeFormatter.formatFullTime(lap.lapDurationMs)
                                    }
                                    Text(
                                        text = displayTime,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = digitFontFamily(preferences.digitStyle),
                                            fontFeatureSettings = "tnum",
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = if (isFastest || isSlowest) badgeColor else MaterialTheme.colorScheme.onSurface
                                    )
                                    IconButton(
                                        onClick = { onLapClick(lap) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "Name lap ${lap.number}",
                                            tint = hud.mutedText.copy(alpha = 0.7f),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                            if (preferences.lapDisplayMode != LapDisplayMode.COMPACT) {
                                Spacer(modifier = Modifier.height(5.dp))
                                LinearProgressIndicator(
                                    progress = { animatedBar },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    color = badgeColor,
                                    trackColor = hud.cardBorder.copy(alpha = 0.55f)
                                )
                            }
                        }
                        HorizontalDivider(color = hud.cardBorder.copy(alpha = 0.45f))
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
