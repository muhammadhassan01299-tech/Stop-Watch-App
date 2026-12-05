package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.ClockRunState
import com.example.domain.TimerRunState
import com.example.system.NotificationHelper
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StopwatchScreen
import com.example.ui.screens.TimerScreen
import com.example.ui.theme.LocalWaliHudColors
import com.example.ui.theme.WaliStopwatchTheme
import com.example.ui.viewmodel.WaliViewModel

object WaliRoutes {
    const val STOPWATCH = "stopwatch"
    const val TIMER = "timer"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
}

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TopLevelDestinations = listOf(
    NavDestinationItem(
        route = WaliRoutes.STOPWATCH,
        label = "Stopwatch",
        selectedIcon = Icons.Filled.Timer,
        unselectedIcon = Icons.Outlined.Timer
    ),
    NavDestinationItem(
        route = WaliRoutes.TIMER,
        label = "Timer",
        selectedIcon = Icons.Filled.HourglassBottom,
        unselectedIcon = Icons.Outlined.HourglassEmpty
    ),
    NavDestinationItem(
        route = WaliRoutes.HISTORY,
        label = "History",
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History
    ),
    NavDestinationItem(
        route = WaliRoutes.SETTINGS,
        label = "Settings",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val initialRoute = intent?.getStringExtra(NotificationHelper.EXTRA_START_ROUTE)
            ?.takeIf { it in listOf(WaliRoutes.STOPWATCH, WaliRoutes.TIMER, WaliRoutes.HISTORY, WaliRoutes.SETTINGS) }
            ?: WaliRoutes.STOPWATCH

        setContent {
            val viewModel: WaliViewModel = viewModel(factory = WaliViewModel.Factory)
            val preferences by viewModel.userPreferences.collectAsStateWithLifecycle()
            val stopwatchState by viewModel.stopwatchState.collectAsStateWithLifecycle()
            val countdownState by viewModel.countdownState.collectAsStateWithLifecycle()

            val isTimingActive = stopwatchState.runState == ClockRunState.RUNNING ||
                countdownState.runState == TimerRunState.RUNNING

            DisposableEffect(preferences.keepScreenOn, isTimingActive) {
                if (preferences.keepScreenOn && isTimingActive) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            WaliStopwatchTheme(themeMode = preferences.themeMode) {
                WaliMainShell(
                    viewModel = viewModel,
                    initialRoute = initialRoute
                )
            }
        }
    }
}

@Composable
private fun WaliMainShell(
    viewModel: WaliViewModel,
    initialRoute: String
) {
    val context = LocalContext.current
    val hud = LocalWaliHudColors.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val preferences by viewModel.userPreferences.collectAsStateWithLifecycle()
    val stopwatchState by viewModel.stopwatchState.collectAsStateWithLifecycle()
    val countdownState by viewModel.countdownState.collectAsStateWithLifecycle()
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    val sessions by viewModel.filteredSessions.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val historyFilter by viewModel.historyFilter.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.toastMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val ambientTransition = rememberInfiniteTransition(label = "ambient_backdrop")
    val driftProgress by ambientTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_drift"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(hud.canvasTop, hud.canvasBottom)
                )
            )
            .drawBehind {
                if (!hud.isLight && !preferences.reducedMotion) {
                    val primaryCenter = Offset(
                        x = size.width * (0.25f + 0.5f * driftProgress),
                        y = size.height * 0.22f
                    )
                    val secondaryCenter = Offset(
                        x = size.width * (0.75f - 0.5f * driftProgress),
                        y = size.height * 0.72f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(hud.glowPrimary.copy(alpha = 0.08f), Color.Transparent),
                            center = primaryCenter,
                            radius = size.minDimension * 0.65f
                        ),
                        radius = size.minDimension * 0.65f,
                        center = primaryCenter
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(hud.glowSecondary.copy(alpha = 0.07f), Color.Transparent),
                            center = secondaryCenter,
                            radius = size.minDimension * 0.6f
                        ),
                        radius = size.minDimension * 0.6f,
                        center = secondaryCenter
                    )
                }
            }
    ) {
        val useNavRail = maxWidth >= 600.dp

        if (useNavRail) {
            Scaffold(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                    ) {
                        TopLevelDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = hud.ringStart,
                                    selectedTextColor = hud.ringStart,
                                    indicatorColor = hud.ringStart.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        WaliNavGraph(
                            navController = navController,
                            initialRoute = initialRoute,
                            viewModel = viewModel,
                            preferences = preferences,
                            stopwatchState = stopwatchState,
                            countdownState = countdownState,
                            presets = presets,
                            sessions = sessions,
                            searchQuery = searchQuery,
                            historyFilter = historyFilter,
                            onNavigateToSettings = { navigateToTab(WaliRoutes.SETTINGS) },
                            onLaunchShareIntent = { intent -> context.startActivity(intent) }
                        )
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        TopLevelDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = hud.ringStart,
                                    selectedTextColor = hud.ringStart,
                                    indicatorColor = hud.ringStart.copy(alpha = 0.16f),
                                    unselectedIconColor = hud.mutedText,
                                    unselectedTextColor = hud.mutedText
                                ),
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    WaliNavGraph(
                        navController = navController,
                        initialRoute = initialRoute,
                        viewModel = viewModel,
                        preferences = preferences,
                        stopwatchState = stopwatchState,
                        countdownState = countdownState,
                        presets = presets,
                        sessions = sessions,
                        searchQuery = searchQuery,
                        historyFilter = historyFilter,
                        onNavigateToSettings = { navigateToTab(WaliRoutes.SETTINGS) },
                        onLaunchShareIntent = { intent -> context.startActivity(intent) }
                    )
                }
            }
        }
    }
}

@Composable
private fun WaliNavGraph(
    navController: androidx.navigation.NavHostController,
    initialRoute: String,
    viewModel: WaliViewModel,
    preferences: com.example.data.preferences.UserPreferences,
    stopwatchState: com.example.domain.StopwatchSnapshot,
    countdownState: com.example.domain.CountdownSnapshot,
    presets: List<com.example.data.local.TimerPresetEntity>,
    sessions: List<com.example.data.local.SessionWithLaps>,
    searchQuery: String,
    historyFilter: com.example.ui.viewmodel.HistoryFilter,
    onNavigateToSettings: () -> Unit,
    onLaunchShareIntent: (android.content.Intent) -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = initialRoute,
        enterTransition = {
            if (preferences.reducedMotion) fadeIn(tween(120))
            else fadeIn(tween(240)) + scaleIn(initialScale = 0.97f, animationSpec = tween(240))
        },
        exitTransition = {
            if (preferences.reducedMotion) fadeOut(tween(100))
            else fadeOut(tween(180)) + scaleOut(targetScale = 0.98f, animationSpec = tween(180))
        },
        popEnterTransition = {
            if (preferences.reducedMotion) fadeIn(tween(120))
            else fadeIn(tween(240)) + scaleIn(initialScale = 0.97f, animationSpec = tween(240))
        },
        popExitTransition = {
            if (preferences.reducedMotion) fadeOut(tween(100))
            else fadeOut(tween(180)) + scaleOut(targetScale = 0.98f, animationSpec = tween(180))
        }
    ) {
        composable(WaliRoutes.STOPWATCH) {
            StopwatchScreen(
                snapshot = stopwatchState,
                preferences = preferences,
                onToggleStartPause = viewModel::toggleStopwatch,
                onReset = viewModel::resetStopwatch,
                onLap = viewModel::recordLap,
                onRenameLap = viewModel::renameActiveLap,
                onSaveSession = viewModel::saveStopwatchSession,
                onOpenSettings = onNavigateToSettings
            )
        }
        composable(WaliRoutes.TIMER) {
            TimerScreen(
                snapshot = countdownState,
                presets = presets,
                preferences = preferences,
                onToggleStartPause = viewModel::toggleCountdown,
                onReset = viewModel::resetCountdown,
                onSetCustomDuration = viewModel::setCustomTimerDuration,
                onSelectPreset = viewModel::selectTimerPreset,
                onAddPreset = viewModel::addCustomPreset,
                onToggleFavorite = viewModel::togglePresetFavorite,
                onDeletePreset = viewModel::deletePreset,
                onOpenSettings = onNavigateToSettings
            )
        }
        composable(WaliRoutes.HISTORY) {
            HistoryScreen(
                sessions = sessions,
                searchQuery = searchQuery,
                activeFilter = historyFilter,
                preferences = preferences,
                onSearchChange = viewModel::updateSearchQuery,
                onFilterChange = viewModel::setHistoryFilter,
                onRenameSession = viewModel::renameSavedSession,
                onRenameLap = viewModel::renameSavedLap,
                onDeleteSession = viewModel::deleteSavedSession,
                onExportCsv = { session ->
                    viewModel.exportCsvAndLaunchShare(session, onLaunchShareIntent)
                },
                onShareText = { session ->
                    onLaunchShareIntent(viewModel.buildShareTextIntent(session))
                },
                onOpenSettings = onNavigateToSettings
            )
        }
        composable(WaliRoutes.SETTINGS) {
            SettingsScreen(
                preferences = preferences,
                onSelectTheme = viewModel::setThemeMode,
                onSelectDigitStyle = viewModel::setDigitStyle,
                onToggleSound = viewModel::setSoundEnabled,
                onToggleHaptics = viewModel::setHapticsEnabled,
                onToggleKeepScreenOn = viewModel::setKeepScreenOn,
                onToggleDimmedAod = viewModel::setDimmedAod,
                onSelectLapDisplayMode = viewModel::setLapDisplayMode,
                onToggleReducedMotion = viewModel::setReducedMotion,
                onToggleTimerNotifications = viewModel::setTimerNotificationsEnabled,
                onClearHistory = viewModel::clearAllHistory
            )
        }
    }
}
