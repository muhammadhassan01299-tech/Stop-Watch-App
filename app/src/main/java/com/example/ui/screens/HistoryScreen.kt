package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.LapEntity
import com.example.data.local.SessionWithLaps
import com.example.data.preferences.UserPreferences
import com.example.domain.TimeFormatter
import com.example.ui.components.HudSectionCard
import com.example.ui.components.WaliTopHeader
import com.example.ui.theme.LocalWaliHudColors
import com.example.ui.theme.digitFontFamily
import com.example.ui.viewmodel.HistoryFilter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    sessions: List<SessionWithLaps>,
    searchQuery: String,
    activeFilter: HistoryFilter,
    preferences: UserPreferences,
    onSearchChange: (String) -> Unit,
    onFilterChange: (HistoryFilter) -> Unit,
    onRenameSession: (Long, String) -> Unit,
    onRenameLap: (Long, String) -> Unit,
    onDeleteSession: (Long) -> Unit,
    onExportCsv: (SessionWithLaps) -> Unit,
    onShareText: (SessionWithLaps) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hud = LocalWaliHudColors.current
    var selectedSessionId by remember { mutableStateOf<Long?>(null) }
    val selectedSession = remember(sessions, selectedSessionId) {
        sessions.firstOrNull { it.session.id == selectedSessionId }
    }

    if (selectedSession != null) {
        BackHandler { selectedSessionId = null }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
    ) {
        WaliTopHeader(
            title = "HISTORY",
            subtitle = "${sessions.size} SAVED TELEMETRY SESSIONS",
            onOpenSettings = onOpenSettings
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search sessions or lap names…") },
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                HistoryFilter.entries.forEach { filter ->
                    val selected = filter == activeFilter
                    FilterChip(
                        selected = selected,
                        onClick = { onFilterChange(filter) },
                        label = { Text(filter.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = hud.ringStart.copy(alpha = 0.2f),
                            selectedLabelColor = hud.ringStart
                        ),
                        modifier = Modifier.testTag("history_filter_${filter.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (sessions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = null,
                            tint = hud.ringStart.copy(alpha = 0.55f),
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "NO SAVED SESSIONS",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Save a stopwatch run or complete a countdown timer to archive your telemetry offline.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = hud.mutedText
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(sessions, key = { it.session.id }) { item ->
                        Box(modifier = Modifier.animateItem()) {
                            HistorySessionCard(
                                sessionWithLaps = item,
                                preferences = preferences,
                                onClick = { selectedSessionId = item.session.id }
                            )
                        }
                    }
                }
            }
        }
    }

    selectedSession?.let { session ->
        SessionDetailDialog(
            sessionWithLaps = session,
            preferences = preferences,
            onDismiss = { selectedSessionId = null },
            onRenameSession = { newTitle -> onRenameSession(session.session.id, newTitle) },
            onRenameLap = onRenameLap,
            onExportCsv = { onExportCsv(session) },
            onShareText = { onShareText(session) },
            onDelete = {
                selectedSessionId = null
                onDeleteSession(session.session.id)
            }
        )
    }
}

@Composable
private fun HistorySessionCard(
    sessionWithLaps: SessionWithLaps,
    preferences: UserPreferences,
    onClick: () -> Unit
) {
    val hud = LocalWaliHudColors.current
    val s = sessionWithLaps.session
    val dateLabel = remember(s.startedAtEpochMs) {
        SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault()).format(Date(s.startedAtEpochMs))
    }
    val modeAccent = if (s.mode == "STOPWATCH") hud.ringStart else hud.ringEnd

    HudSectionCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("history_card_${s.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = modeAccent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, modeAccent.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = s.mode,
                            style = MaterialTheme.typography.labelSmall,
                            color = modeAccent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = hud.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = TimeFormatter.formatFullTime(s.totalDurationMs),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = digitFontFamily(preferences.digitStyle),
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = s.title + if (s.lapCount > 0) " • ${s.lapCount} laps" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = hud.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = "Open session details",
                tint = hud.ringStart
            )
        }
    }
}

@Composable
private fun SessionDetailDialog(
    sessionWithLaps: SessionWithLaps,
    preferences: UserPreferences,
    onDismiss: () -> Unit,
    onRenameSession: (String) -> Unit,
    onRenameLap: (Long, String) -> Unit,
    onExportCsv: () -> Unit,
    onShareText: () -> Unit,
    onDelete: () -> Unit
) {
    val hud = LocalWaliHudColors.current
    val s = sessionWithLaps.session
    val laps = remember(sessionWithLaps.laps) { sessionWithLaps.laps.sortedBy { it.lapNumber } }
    val maxLapMs = remember(laps) { (laps.maxOfOrNull { it.lapDurationMs } ?: 1L).coerceAtLeast(1L) }

    var editingSessionTitle by remember { mutableStateOf(false) }
    var lapBeingEdited by remember { mutableStateOf<LapEntity?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { editingSessionTitle = true },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Rename session")
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Total: ${TimeFormatter.formatFullTime(s.totalDurationMs)}",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = digitFontFamily(preferences.digitStyle),
                        fontFeatureSettings = "tnum"
                    ),
                    color = hud.ringStart
                )

                if (laps.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        s.fastestLapMs?.let {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("FASTEST", style = MaterialTheme.typography.labelSmall, color = hud.fastestBadge)
                                Text(TimeFormatter.formatFullTime(it), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        s.averageLapMs?.let {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("AVERAGE", style = MaterialTheme.typography.labelSmall, color = hud.ringStart)
                                Text(TimeFormatter.formatFullTime(it), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        s.slowestLapMs?.let {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("SLOWEST", style = MaterialTheme.typography.labelSmall, color = hud.slowestBadge)
                                Text(TimeFormatter.formatFullTime(it), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    HorizontalDivider(color = hud.cardBorder)

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(laps, key = { it.id }) { lap ->
                            val isFast = s.fastestLapMs != null && lap.lapDurationMs == s.fastestLapMs
                            val isSlow = s.slowestLapMs != null && lap.lapDurationMs == s.slowestLapMs && s.fastestLapMs != s.slowestLapMs
                            val barColor = when {
                                isFast -> hud.fastestBadge
                                isSlow -> hud.slowestBadge
                                else -> hud.ringStart
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { lapBeingEdited = lap }
                                    .padding(vertical = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = lap.customName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${TimeFormatter.formatFullTime(lap.lapDurationMs)}  (${TimeFormatter.formatFullTime(lap.splitTimeMs)})",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = barColor
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                LinearProgressIndicator(
                                    progress = { (lap.lapDurationMs.toFloat() / maxLapMs.toFloat()).coerceIn(0.08f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp)),
                                    color = barColor,
                                    trackColor = hud.cardBorder.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onExportCsv,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_csv_button")
                    ) {
                        Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("CSV", maxLines = 1)
                    }
                    Button(
                        onClick = onShareText,
                        colors = ButtonDefaults.buttonColors(containerColor = hud.ringStart),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_text_button")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share", maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDelete,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("delete_session_button")
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Delete")
            }
        }
    )

    if (editingSessionTitle) {
        var titleText by remember { mutableStateOf(s.title) }
        AlertDialog(
            onDismissRequest = { editingSessionTitle = false },
            title = { Text("Rename Session") },
            text = {
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameSession(titleText)
                    editingSessionTitle = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingSessionTitle = false }) { Text("Cancel") }
            }
        )
    }

    lapBeingEdited?.let { lap ->
        var lapText by remember(lap.id) { mutableStateOf(lap.customName) }
        AlertDialog(
            onDismissRequest = { lapBeingEdited = null },
            title = { Text("Rename Lap ${lap.lapNumber}") },
            text = {
                OutlinedTextField(
                    value = lapText,
                    onValueChange = { lapText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameLap(lap.id, lapText)
                    lapBeingEdited = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { lapBeingEdited = null }) { Text("Cancel") }
            }
        )
    }
}
