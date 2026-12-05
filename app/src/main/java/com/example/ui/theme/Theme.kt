package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.core.view.WindowCompat
import com.example.data.preferences.AppThemeMode

@Immutable
data class WaliHudColors(
    val isLight: Boolean,
    val canvasTop: Color,
    val canvasBottom: Color,
    val cardSurface: Color,
    val cardBorder: Color,
    val ringStart: Color,
    val ringEnd: Color,
    val ringTrack: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val fastestBadge: Color,
    val slowestBadge: Color,
    val warningAccent: Color,
    val mutedText: Color
)

val LocalWaliHudColors = staticCompositionLocalOf {
    WaliHudColors(
        isLight = false,
        canvasTop = DeepSpaceVoid,
        canvasBottom = HudPanelNavy,
        cardSurface = ElevatedCardNavy,
        cardBorder = InteractiveSurfaceNavy,
        ringStart = ElectricCyan,
        ringEnd = NeonViolet,
        ringTrack = InteractiveSurfaceNavy,
        glowPrimary = ElectricCyan,
        glowSecondary = NeonViolet,
        fastestBadge = CyberEmerald,
        slowestBadge = CoralAlert,
        warningAccent = AmberTelemetry,
        mutedText = SlateTelemetry
    )
}

private val NeonBlueColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = DeepSpaceVoid,
    primaryContainer = InteractiveSurfaceNavy,
    onPrimaryContainer = StarlightWhite,
    secondary = NeonViolet,
    onSecondary = StarlightWhite,
    secondaryContainer = Color(0xFF28194E),
    onSecondaryContainer = StarlightWhite,
    tertiary = HyperBlue,
    onTertiary = StarlightWhite,
    background = DeepSpaceVoid,
    onBackground = StarlightWhite,
    surface = HudPanelNavy,
    onSurface = StarlightWhite,
    surfaceVariant = ElevatedCardNavy,
    onSurfaceVariant = SlateTelemetry,
    outline = InteractiveSurfaceNavy,
    error = CoralAlert,
    onError = StarlightWhite
)

private val CosmicPurpleColorScheme = darkColorScheme(
    primary = NeonViolet,
    onPrimary = StarlightWhite,
    primaryContainer = CosmicBorder,
    onPrimaryContainer = StarlightWhite,
    secondary = ElectricCyan,
    onSecondary = DeepSpaceVoid,
    secondaryContainer = Color(0xFF153447),
    onSecondaryContainer = StarlightWhite,
    tertiary = DeepUltraviolet,
    onTertiary = StarlightWhite,
    background = CosmicVoid,
    onBackground = StarlightWhite,
    surface = CosmicPanel,
    onSurface = StarlightWhite,
    surfaceVariant = CosmicCard,
    onSurfaceVariant = SlateTelemetry,
    outline = CosmicBorder,
    error = CoralAlert,
    onError = StarlightWhite
)

private val CyberGreenColorScheme = darkColorScheme(
    primary = CyberEmerald,
    onPrimary = CyberVoid,
    primaryContainer = CyberBorder,
    onPrimaryContainer = StarlightWhite,
    secondary = ElectricCyan,
    onSecondary = CyberVoid,
    secondaryContainer = Color(0xFF133845),
    onSecondaryContainer = StarlightWhite,
    tertiary = HyperBlue,
    onTertiary = StarlightWhite,
    background = CyberVoid,
    onBackground = StarlightWhite,
    surface = CyberPanel,
    onSurface = StarlightWhite,
    surfaceVariant = CyberCard,
    onSurfaceVariant = SlateTelemetry,
    outline = CyberBorder,
    error = CoralAlert,
    onError = StarlightWhite
)

private val DaylightColorScheme = lightColorScheme(
    primary = DaylightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD2ECFA),
    onPrimaryContainer = DaylightOnSurface,
    secondary = DaylightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE0FF),
    onSecondaryContainer = DaylightOnSurface,
    tertiary = DaylightTertiary,
    onTertiary = Color.White,
    background = DaylightBackground,
    onBackground = DaylightOnSurface,
    surface = DaylightSurface,
    onSurface = DaylightOnSurface,
    surfaceVariant = DaylightCard,
    onSurfaceVariant = DaylightOnSurfaceMuted,
    outline = DaylightBorder,
    error = CoralAlert,
    onError = Color.White
)

val WaliShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun WaliStopwatchTheme(
    themeMode: AppThemeMode = AppThemeMode.NEON_BLUE,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        AppThemeMode.NEON_BLUE -> NeonBlueColorScheme
        AppThemeMode.COSMIC_PURPLE -> CosmicPurpleColorScheme
        AppThemeMode.CYBER_GREEN -> CyberGreenColorScheme
        AppThemeMode.DAYLIGHT_LIGHT -> DaylightColorScheme
    }

    val hudColors = when (themeMode) {
        AppThemeMode.NEON_BLUE -> WaliHudColors(
            isLight = false,
            canvasTop = DeepSpaceVoid,
            canvasBottom = HudPanelNavy,
            cardSurface = ElevatedCardNavy,
            cardBorder = InteractiveSurfaceNavy,
            ringStart = ElectricCyan,
            ringEnd = NeonViolet,
            ringTrack = InteractiveSurfaceNavy,
            glowPrimary = ElectricCyan,
            glowSecondary = NeonViolet,
            fastestBadge = CyberEmerald,
            slowestBadge = CoralAlert,
            warningAccent = AmberTelemetry,
            mutedText = SlateTelemetry
        )
        AppThemeMode.COSMIC_PURPLE -> WaliHudColors(
            isLight = false,
            canvasTop = CosmicVoid,
            canvasBottom = CosmicPanel,
            cardSurface = CosmicCard,
            cardBorder = CosmicBorder,
            ringStart = NeonViolet,
            ringEnd = ElectricCyan,
            ringTrack = CosmicBorder,
            glowPrimary = NeonViolet,
            glowSecondary = ElectricCyan,
            fastestBadge = CyberEmerald,
            slowestBadge = CoralAlert,
            warningAccent = AmberTelemetry,
            mutedText = SlateTelemetry
        )
        AppThemeMode.CYBER_GREEN -> WaliHudColors(
            isLight = false,
            canvasTop = CyberVoid,
            canvasBottom = CyberPanel,
            cardSurface = CyberCard,
            cardBorder = CyberBorder,
            ringStart = CyberEmerald,
            ringEnd = ElectricCyan,
            ringTrack = CyberBorder,
            glowPrimary = CyberEmerald,
            glowSecondary = ElectricCyan,
            fastestBadge = CyberEmerald,
            slowestBadge = CoralAlert,
            warningAccent = AmberTelemetry,
            mutedText = SlateTelemetry
        )
        AppThemeMode.DAYLIGHT_LIGHT -> WaliHudColors(
            isLight = true,
            canvasTop = DaylightBackground,
            canvasBottom = DaylightCard,
            cardSurface = DaylightSurface,
            cardBorder = DaylightBorder,
            ringStart = DaylightPrimary,
            ringEnd = DaylightSecondary,
            ringTrack = DaylightBorder,
            glowPrimary = DaylightPrimary,
            glowSecondary = DaylightSecondary,
            fastestBadge = Color(0xFF009966),
            slowestBadge = CoralAlert,
            warningAccent = Color(0xFFD97706),
            mutedText = DaylightOnSurfaceMuted
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = hudColors.isLight
                    isAppearanceLightNavigationBars = hudColors.isLight
                }
            }
        }
    }

    CompositionLocalProvider(LocalWaliHudColors provides hudColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WaliTypography,
            shapes = WaliShapes,
            content = content
        )
    }
}
