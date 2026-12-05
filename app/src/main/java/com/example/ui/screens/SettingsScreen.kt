package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.BrightnessLow
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.ScreenLockPortrait
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AppThemeMode
import com.example.data.preferences.DigitStyle
import com.example.data.preferences.LapDisplayMode
import com.example.data.preferences.UserPreferences
import com.example.ui.components.HudSectionCard
import com.example.ui.components.WaliTopHeader
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.DaylightPrimary
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalWaliHudColors
import com.example.ui.theme.NeonViolet

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onSelectTheme: (AppThemeMode) -> Unit,
    onSelectDigitStyle: (DigitStyle) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleDimmedAod: (Boolean) -> Unit,
    onSelectLapDisplayMode: (LapDisplayMode) -> Unit,
    onToggleReducedMotion: (Boolean) -> Unit,
    onToggleTimerNotifications: (Boolean) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hud = LocalWaliHudColors.current
    var showClearConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp)
    ) {
        WaliTopHeader(
            title = "SETTINGS",
            subtitle = "HUD VISUALS • AUDIO • TELEMETRY"
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Theme Selection Card
            HudSectionCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Palette, contentDescription = null, tint = hud.ringStart)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("THEME", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            val selected = preferences.themeMode == mode
                            val swatch = when (mode) {
                                AppThemeMode.NEON_BLUE -> ElectricCyan
                                AppThemeMode.COSMIC_PURPLE -> NeonViolet
                                AppThemeMode.CYBER_GREEN -> CyberEmerald
                                AppThemeMode.DAYLIGHT_LIGHT -> DaylightPrimary
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) swatch.copy(alpha = 0.18f) else hud.canvasBottom,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) swatch else hud.cardBorder
                                ),
                                modifier = Modifier
                                    .clickable { onSelectTheme(mode) }
                                    .testTag("theme_option_${mode.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                    )
                                    Text(
                                        text = mode.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (selected) swatch else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Digit Style & Lap Display Card
            HudSectionCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("DIGIT STYLE", style = MaterialTheme.typography.labelLarge, color = hud.mutedText)
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DigitStyle.entries.forEach { style ->
                            val selected = preferences.digitStyle == style
                            ChoicePill(
                                label = style.displayName,
                                selected = selected,
                                accent = hud.ringStart,
                                onClick = { onSelectDigitStyle(style) },
                                testTag = "digit_style_${style.name.lowercase()}"
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = hud.cardBorder)
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.FormatListNumbered,
                            contentDescription = null,
                            tint = hud.ringStart,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("LAP TIMES DISPLAY", style = MaterialTheme.typography.labelLarge, color = hud.mutedText)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LapDisplayMode.entries.forEach { mode ->
                            ChoicePill(
                                label = mode.displayName,
                                selected = preferences.lapDisplayMode == mode,
                                accent = hud.ringEnd,
                                onClick = { onSelectLapDisplayMode(mode) },
                                testTag = "lap_display_${mode.name.lowercase()}"
                            )
                        }
                    }
                }
            }

            // Audio, Haptics & Display Switches Card
            HudSectionCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSwitchRow(
                        icon = Icons.AutoMirrored.Outlined.VolumeUp,
                        title = "Sound Effects",
                        subtitle = "Sci-fi chimes on start, lap, pause & timer completion",
                        checked = preferences.soundEnabled,
                        onCheckedChange = onToggleSound,
                        testTag = "switch_sound"
                    )
                    HorizontalDivider(color = hud.cardBorder.copy(alpha = 0.55f))
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Vibration,
                        title = "Vibration & Haptics",
                        subtitle = "Tactile feedback on controls and timer alarm",
                        checked = preferences.hapticsEnabled,
                        onCheckedChange = onToggleHaptics,
                        testTag = "switch_haptics"
                    )
                    HorizontalDivider(color = hud.cardBorder.copy(alpha = 0.55f))
                    SettingsSwitchRow(
                        icon = Icons.Outlined.NotificationsActive,
                        title = "Countdown Notifications",
                        subtitle = "Ongoing timer alert & completion notification",
                        checked = preferences.timerNotificationsEnabled,
                        onCheckedChange = onToggleTimerNotifications,
                        testTag = "switch_notifications"
                    )
                    HorizontalDivider(color = hud.cardBorder.copy(alpha = 0.55f))
                    SettingsSwitchRow(
                        icon = Icons.Outlined.ScreenLockPortrait,
                        title = "Always On Display",
                        subtitle = "Keep screen awake while timing is active",
                        checked = preferences.keepScreenOn,
                        onCheckedChange = onToggleKeepScreenOn,
                        testTag = "switch_keep_screen_on"
                    )
                    HorizontalDivider(color = hud.cardBorder.copy(alpha = 0.55f))
                    SettingsSwitchRow(
                        icon = Icons.Outlined.BrightnessLow,
                        title = "Dimmed Low-Power HUD",
                        subtitle = "Reduce dial glow intensity to save OLED battery",
                        checked = preferences.dimmedAod,
                        onCheckedChange = onToggleDimmedAod,
                        testTag = "switch_dimmed_aod"
                    )
                    HorizontalDivider(color = hud.cardBorder.copy(alpha = 0.55f))
                    SettingsSwitchRow(
                        icon = Icons.Outlined.AccessibilityNew,
                        title = "Reduced Motion",
                        subtitle = "Disable rotating orbital HUD animations",
                        checked = preferences.reducedMotion,
                        onCheckedChange = onToggleReducedMotion,
                        testTag = "switch_reduced_motion"
                    )
                }
            }

            // Data & About Card
            HudSectionCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = hud.ringStart)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Wali Stopwatch", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "CONTROL EVERY SECOND. • 100% Offline",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = hud.mutedText
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = hud.cardBorder.copy(alpha = 0.55f))
                    Spacer(modifier = Modifier.height(8.dp))

                    TextButton(
                        onClick = { showClearConfirm = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.testTag("clear_history_button")
                    ) {
                        Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear All Saved History")
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Session History?") },
            text = { Text("All saved stopwatch runs and lap records will be permanently deleted from local storage.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ChoicePill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val hud = LocalWaliHudColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else hud.canvasBottom,
        border = BorderStroke(1.dp, if (selected) accent else hud.cardBorder),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val hud = LocalWaliHudColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = hud.ringStart,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = hud.mutedText
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
