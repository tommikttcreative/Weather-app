package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.model.AnimationQuality
import com.example.domain.model.AppLanguage
import com.example.domain.model.WeatherCategory
import com.example.domain.model.WeatherUiState
import com.example.ui.components.AetherMotion
import com.example.ui.components.AtmosphericBackground
import com.example.ui.components.FrostedGlassDrawer
import com.example.ui.screens.AboutDialog
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.FullscreenRadar
import com.example.ui.screens.SettingsPanel
import com.example.ui.screens.WeatherDashboard
import com.example.ui.theme.AetherWeatherTheme
import com.example.ui.theme.atmosphericPaletteFor
import com.example.ui.viewmodel.AetherViewModel
import com.example.ui.viewmodel.RadarViewModel

private object AetherRoutes {
    const val DASHBOARD = "dashboard"
    const val FULLSCREEN_RADAR = "fullscreen_radar"
    const val SETTINGS = "settings"
    const val ALERTS = "alerts"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AetherAppRoot()
        }
    }
}

@Composable
private fun AetherAppRoot(
    weatherViewModel: AetherViewModel = viewModel(),
    radarViewModel: RadarViewModel = viewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AetherRoutes.DASHBOARD

    val settings by weatherViewModel.settings.collectAsStateWithLifecycle()
    val weatherState by weatherViewModel.weatherState.collectAsStateWithLifecycle()
    val locations by weatherViewModel.savedLocations.collectAsStateWithLifecycle()
    val alertRules by weatherViewModel.alertRules.collectAsStateWithLifecycle()
    val alertHistory by weatherViewModel.alertHistory.collectAsStateWithLifecycle()
    val officialAlerts by weatherViewModel.officialAlerts.collectAsStateWithLifecycle()
    val searchQuery by weatherViewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by weatherViewModel.searchResults.collectAsStateWithLifecycle()
    val isSearching by weatherViewModel.isSearching.collectAsStateWithLifecycle()
    val cacheCount by weatherViewModel.cacheCount.collectAsStateWithLifecycle()
    val hasLocationPermission by weatherViewModel.hasLocationPermission.collectAsStateWithLifecycle()

    val isEn = settings.language == AppLanguage.EN
    val dashboardListState = rememberLazyListState()
    var isDrawerOpen by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    // Track foreground lifecycle so atmospheric animations pause immediately when backgrounded
    val lifecycleOwner = LocalLifecycleOwner.current
    var isAppResumed by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isAppResumed = when (event) {
                Lifecycle.Event.ON_RESUME -> true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> false
                else -> isAppResumed
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Location permission flow with transparent rationale dialog
    var showLocationRationale by remember { mutableStateOf(false) }
    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_FINE_LOCATION] == true
        weatherViewModel.onLocationPermissionResult(granted)
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Gracefully continue; rules still evaluate in-app */ }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission && !settings.locationPermissionExplained) {
            showLocationRationale = true
        }
    }

    // Close drawer cleanly when navigating away from the dashboard
    LaunchedEffect(currentRoute) {
        if (currentRoute != AetherRoutes.DASHBOARD && isDrawerOpen) {
            isDrawerOpen = false
        }
    }

    val snapshot = (weatherState as? WeatherUiState.Success)?.snapshot
    val category = snapshot?.current?.condition?.category ?: WeatherCategory.PARTLY_CLOUDY
    val isDay = snapshot?.current?.isDay ?: false
    val palette = atmosphericPaletteFor(category, isDay, settings.adaptiveTheme)

    val allowBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        settings.effectiveAnimationQuality != AnimationQuality.OFF

    val contentScale by animateFloatAsState(
        targetValue = if (isDrawerOpen) 0.94f else 1f,
        animationSpec = tween(AetherMotion.DrawerDurationMs, easing = AetherMotion.SmoothEase),
        label = "drawer_content_scale"
    )
    val contentShiftPx by animateFloatAsState(
        targetValue = if (isDrawerOpen) 96f else 0f,
        animationSpec = tween(AetherMotion.DrawerDurationMs, easing = AetherMotion.SmoothEase),
        label = "drawer_content_shift"
    )
    val contentBlurRadius by animateDpAsState(
        targetValue = if (isDrawerOpen && allowBlur) 14.dp else 0.dp,
        animationSpec = tween(AetherMotion.DrawerDurationMs, easing = AetherMotion.SmoothEase),
        label = "drawer_content_blur"
    )

    val activeLocationKey = snapshot?.locationKey ?: settings.selectedLocationKey

    AetherWeatherTheme(palette = palette) {
        Box(modifier = Modifier.fillMaxSize()) {
            AtmosphericBackground(
                palette = palette,
                category = category,
                isDay = isDay,
                animationQuality = settings.effectiveAnimationQuality,
                isActive = isAppResumed && currentRoute != AetherRoutes.FULLSCREEN_RADAR && !isDrawerOpen
            )

            NavHost(
                navController = navController,
                startDestination = AetherRoutes.DASHBOARD,
                modifier = Modifier.fillMaxSize(),
                enterTransition = { fadeIn(tween(240)) + slideInHorizontally(tween(260)) { it / 6 } },
                exitTransition = { fadeOut(tween(180)) },
                popEnterTransition = { fadeIn(tween(220)) },
                popExitTransition = { fadeOut(tween(180)) + slideOutHorizontally(tween(240)) { it / 6 } }
            ) {
                composable(AetherRoutes.DASHBOARD) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        WeatherDashboard(
                            uiState = weatherState,
                            settings = settings,
                            recentAlert = alertHistory.firstOrNull(),
                            radarViewModel = radarViewModel,
                            listState = dashboardListState,
                            isAppResumed = isAppResumed,
                            isDrawerOpen = isDrawerOpen,
                            onOpenDrawer = { isDrawerOpen = true },
                            onRefresh = { weatherViewModel.refreshWeather(forceNetwork = true) },
                            onOpenFullscreenRadar = { navController.navigate(AetherRoutes.FULLSCREEN_RADAR) },
                            onOpenAlerts = { navController.navigate(AetherRoutes.ALERTS) },
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .graphicsLayer {
                                    scaleX = contentScale
                                    scaleY = contentScale
                                    translationX = contentShiftPx
                                }
                                .then(
                                    if (isDrawerOpen) Modifier.clip(RoundedCornerShape(28.dp))
                                    else Modifier
                                )
                                .then(
                                    if (contentBlurRadius > 0.dp) Modifier.blur(contentBlurRadius)
                                    else Modifier
                                )
                        )

                        FrostedGlassDrawer(
                            visible = isDrawerOpen,
                            locations = locations,
                            activeLocationKey = activeLocationKey,
                            searchQuery = searchQuery,
                            searchResults = searchResults,
                            isSearching = isSearching,
                            hasLocationPermission = hasLocationPermission,
                            settings = settings,
                            onDismiss = { isDrawerOpen = false },
                            onSelectLocation = weatherViewModel::selectLocation,
                            onSearchQueryChange = weatherViewModel::onSearchQueryChanged,
                            onAddFavorite = { result ->
                                weatherViewModel.addFavoriteLocation(result, selectImmediately = true)
                                isDrawerOpen = false
                            },
                            onRemoveFavorite = weatherViewModel::removeFavoriteLocation,
                            onMoveFavorite = weatherViewModel::moveFavoriteLocation,
                            onSetDefault = weatherViewModel::setDefaultLocation,
                            onRequestLocationPermission = {
                                locationLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    )
                                )
                            },
                            onOpenSettings = { navController.navigate(AetherRoutes.SETTINGS) },
                            onOpenAlerts = { navController.navigate(AetherRoutes.ALERTS) },
                            onOpenAbout = { showAboutDialog = true }
                        )
                    }
                }

                composable(AetherRoutes.FULLSCREEN_RADAR) {
                    FullscreenRadar(
                        radarViewModel = radarViewModel,
                        weatherUiState = weatherState,
                        settings = settings,
                        searchQuery = searchQuery,
                        searchResults = searchResults,
                        isSearching = isSearching,
                        onSearchQueryChange = weatherViewModel::onSearchQueryChanged,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AetherRoutes.SETTINGS) {
                    SettingsPanel(
                        settings = settings,
                        cacheCount = cacheCount,
                        onUpdateSettings = weatherViewModel::updateSettings,
                        onClearCache = weatherViewModel::clearCache,
                        onOpenAbout = { showAboutDialog = true },
                        onBack = { navController.popBackStack() },
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.statusBars)
                    )
                }

                composable(AetherRoutes.ALERTS) {
                    AlertsScreen(
                        rules = alertRules,
                        history = alertHistory,
                        officialStatus = officialAlerts,
                        locations = locations,
                        settings = settings,
                        onSaveRule = weatherViewModel::saveAlertRule,
                        onToggleRule = weatherViewModel::toggleAlertRule,
                        onPauseRule = weatherViewModel::pauseAlertRule,
                        onDeleteRule = weatherViewModel::deleteAlertRule,
                        onClearHistory = weatherViewModel::clearAlertHistory,
                        onRequestNotificationPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onBack = { navController.popBackStack() },
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(top = 0.dp)
                    )
                }
            }

            if (showAboutDialog) {
                AboutDialog(
                    language = settings.language,
                    onDismiss = { showAboutDialog = false }
                )
            }

            if (showLocationRationale) {
                AlertDialog(
                    onDismissRequest = {
                        showLocationRationale = false
                        weatherViewModel.markLocationPermissionExplained()
                    },
                    title = {
                        Text(if (isEn) "Local weather" else "Automatická poloha")
                    },
                    text = {
                        Text(
                            if (isEn) {
                                "AETHER Weather uses your approximate location only while the app is open to load your local forecast and center the radar. No background location tracking is used, and you can also select cities manually."
                            } else {
                                "AETHER Weather používá přibližnou polohu pouze při používání aplikace pro zobrazení místní předpovědi a vycentrování radaru. Poloha na pozadí se nepoužívá a města můžeš kdykoliv vybrat i ručně."
                            }
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                showLocationRationale = false
                                locationLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    )
                                )
                            },
                            modifier = Modifier.testTag("permission_dialog_allow")
                        ) {
                            Text(if (isEn) "Continue" else "Pokračovat")
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                showLocationRationale = false
                                weatherViewModel.markLocationPermissionExplained()
                            }
                        ) {
                            Text(if (isEn) "Choose manually" else "Vybrat ručně")
                        }
                    }
                )
            }
        }
    }
}
