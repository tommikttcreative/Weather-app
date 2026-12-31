package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.domain.model.AppLanguage
import com.example.domain.model.WeatherCategory
import com.example.domain.model.WeatherUiState
import com.example.ui.components.AtmosphericBackground
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.DetailsScreen
import com.example.ui.screens.ForecastScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LocationsScreen
import com.example.ui.screens.RadarScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.AetherTextMuted
import com.example.ui.theme.AetherTextPrimary
import com.example.ui.theme.AetherWeatherTheme
import com.example.ui.theme.atmosphericPaletteFor
import com.example.ui.viewmodel.AetherViewModel
import com.example.ui.viewmodel.RadarViewModel

private object AetherRoutes {
    const val HOME = "home"
    const val FORECAST = "forecast"
    const val RADAR = "radar"
    const val ALERTS = "alerts"
    const val SETTINGS = "settings"
    const val DETAILS = "details"
    const val LOCATIONS = "locations"
}

private data class BottomNavTab(
    val route: String,
    val labelCs: String,
    val labelEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val BOTTOM_TABS = listOf(
    BottomNavTab(AetherRoutes.HOME, "Domů", "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    BottomNavTab(AetherRoutes.FORECAST, "Předpověď", "Forecast", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_forecast"),
    BottomNavTab(AetherRoutes.RADAR, "Radar", "Radar", Icons.Rounded.Radar, Icons.Outlined.Radar, "nav_radar"),
    BottomNavTab(AetherRoutes.ALERTS, "Výstrahy", "Alerts", Icons.Rounded.Notifications, Icons.Outlined.Notifications, "nav_alerts"),
    BottomNavTab(AetherRoutes.SETTINGS, "Nastavení", "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
)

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
    val currentRoute = backStackEntry?.destination?.route ?: AetherRoutes.HOME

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
    val locationNote by weatherViewModel.locationStatusNote.collectAsStateWithLifecycle()

    val isEn = settings.language == AppLanguage.EN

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

    val snapshot = (weatherState as? WeatherUiState.Success)?.snapshot
    val category = snapshot?.current?.condition?.category ?: WeatherCategory.PARTLY_CLOUDY
    val isDay = snapshot?.current?.isDay ?: false
    val palette = atmosphericPaletteFor(category, isDay, settings.adaptiveTheme)

    val showBottomBar = currentRoute in BOTTOM_TABS.map { it.route }

    AetherWeatherTheme(palette = palette) {
        Box(modifier = Modifier.fillMaxSize()) {
            AtmosphericBackground(
                palette = palette,
                category = category,
                isDay = isDay,
                animationQuality = settings.effectiveAnimationQuality,
                isActive = isAppResumed && currentRoute != AetherRoutes.RADAR
            )

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (showBottomBar) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .navigationBarsPadding()
                        ) {
                            NavigationBar(
                                containerColor = Color(0xD6080F1E),
                                tonalElevation = 0.dp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(28.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(28.dp))
                            ) {
                                BOTTOM_TABS.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = {
                                            if (currentRoute != tab.route) {
                                                navController.navigate(tab.route) {
                                                    popUpTo(AetherRoutes.HOME) { saveState = true }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            }
                                        },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = if (isEn) tab.labelEn else tab.labelCs
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = if (isEn) tab.labelEn else tab.labelCs,
                                                maxLines = 1,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = palette.accent,
                                            selectedTextColor = AetherTextPrimary,
                                            unselectedIconColor = AetherTextMuted,
                                            unselectedTextColor = AetherTextMuted,
                                            indicatorColor = palette.accent.copy(alpha = 0.18f)
                                        ),
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = AetherRoutes.HOME,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = innerPadding.calculateTopPadding())
                ) {
                    composable(AetherRoutes.HOME) {
                        HomeScreen(
                            uiState = weatherState,
                            settings = settings,
                            recentAlert = alertHistory.firstOrNull(),
                            onOpenLocations = { navController.navigate(AetherRoutes.LOCATIONS) },
                            onOpenDetails = { navController.navigate(AetherRoutes.DETAILS) },
                            onOpenForecast = { navController.navigate(AetherRoutes.FORECAST) },
                            onOpenRadar = { navController.navigate(AetherRoutes.RADAR) },
                            onOpenAlerts = { navController.navigate(AetherRoutes.ALERTS) },
                            onRefresh = { weatherViewModel.refreshWeather(forceNetwork = true) }
                        )
                    }
                    composable(AetherRoutes.FORECAST) {
                        ForecastScreen(
                            uiState = weatherState,
                            settings = settings
                        )
                    }
                    composable(AetherRoutes.RADAR) {
                        RadarScreen(
                            radarViewModel = radarViewModel,
                            weatherUiState = weatherState,
                            settings = settings,
                            onOpenLocations = { navController.navigate(AetherRoutes.LOCATIONS) }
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
                            }
                        )
                    }
                    composable(AetherRoutes.SETTINGS) {
                        SettingsScreen(
                            settings = settings,
                            cacheCount = cacheCount,
                            onUpdateSettings = weatherViewModel::updateSettings,
                            onOpenLocations = { navController.navigate(AetherRoutes.LOCATIONS) },
                            onClearCache = weatherViewModel::clearCache
                        )
                    }
                    composable(AetherRoutes.DETAILS) {
                        DetailsScreen(
                            uiState = weatherState,
                            settings = settings,
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(AetherRoutes.LOCATIONS) {
                        LocationsScreen(
                            locations = locations,
                            selectedLocationKey = settings.selectedLocationKey,
                            searchQuery = searchQuery,
                            searchResults = searchResults,
                            isSearching = isSearching,
                            hasLocationPermission = hasLocationPermission,
                            locationStatusNote = locationNote,
                            settings = settings,
                            onSearchQueryChange = weatherViewModel::onSearchQueryChanged,
                            onAddFavorite = { result ->
                                weatherViewModel.addFavoriteLocation(result, selectImmediately = true)
                                navController.popBackStack()
                            },
                            onSelectLocation = { loc ->
                                weatherViewModel.selectLocation(loc)
                                navController.popBackStack()
                            },
                            onRemoveFavorite = weatherViewModel::removeFavoriteLocation,
                            onRequestLocationPermission = {
                                locationLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    )
                                )
                            },
                            onRefreshCurrentLocation = { weatherViewModel.refreshCurrentLocation(forceFreshGps = true) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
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
