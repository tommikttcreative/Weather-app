package com.example.ui.viewmodel

import android.app.Application
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AetherApplication
import com.example.background.AlertNotificationHelper
import com.example.background.WorkScheduler
import com.example.data.repository.LocationRepository
import com.example.domain.logic.LocationChangeDetector
import com.example.domain.model.AlertHistoryItem
import com.example.domain.model.AlertRule
import com.example.domain.model.GeocodingResult
import com.example.domain.model.OfficialAlertsStatus
import com.example.domain.model.PowerMode
import com.example.domain.model.SavedLocation
import com.example.domain.model.UserSettings
import com.example.domain.model.WeatherSnapshot
import com.example.domain.model.WeatherUiState
import com.example.widget.AetherLargeWidget
import com.example.widget.AetherMediumWidget
import com.example.widget.AetherSmallWidget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AetherViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as AetherApplication).container

    val settings: StateFlow<UserSettings> = container.settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val savedLocations: StateFlow<List<SavedLocation>> = container.locationRepository.locationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val alertRules: StateFlow<List<AlertRule>> = container.alertRepository.rulesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val alertHistory: StateFlow<List<AlertHistoryItem>> = container.alertRepository.historyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _weatherState = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val weatherState: StateFlow<WeatherUiState> = _weatherState.asStateFlow()

    private val _officialAlerts = MutableStateFlow<OfficialAlertsStatus>(
        OfficialAlertsStatus.Unavailable(
            reasonCs = "Oficiální výstrahy ČHMÚ nejsou v této verzi přímo napojeny.",
            reasonEn = "Official government warnings are not connected in this build.",
            sourceNote = "chmi.cz"
        )
    )
    val officialAlerts: StateFlow<OfficialAlertsStatus> = _officialAlerts.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<GeocodingResult>>(emptyList())
    val searchResults: StateFlow<List<GeocodingResult>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _cacheCount = MutableStateFlow(0)
    val cacheCount: StateFlow<Int> = _cacheCount.asStateFlow()

    private val _hasLocationPermission = MutableStateFlow(container.locationTracker.hasLocationPermission())
    val hasLocationPermission: StateFlow<Boolean> = _hasLocationPermission.asStateFlow()

    private val _locationStatusNote = MutableStateFlow<String?>(null)
    val locationStatusNote: StateFlow<String?> = _locationStatusNote.asStateFlow()

    private var searchJob: Job? = null
    private var fetchJob: Job? = null
    private var fetchRequestId: Long = 0L
    private var lastAutoLocationRefreshMs: Long = 0L

    private suspend inline fun <T> safeSuspend(block: () -> T): T? {
        return try {
            block()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        }
    }

    init {
        viewModelScope.launch {
            safeSuspend { container.alertRepository.ensureDefaultRulesIfEmpty() }
            safeSuspend { _cacheCount.value = container.weatherRepository.getCacheCount() }
            safeSuspend { bootstrapInitialWeather() }
        }
    }

    private suspend fun bootstrapInitialWeather() {
        val currentSettings = container.settingsDataStore.settingsFlow.first()

        // 1. Stale-while-revalidate: emit cached snapshot IMMEDIATELY for instant startup
        val preferredCached = container.weatherRepository.getCached(currentSettings.selectedLocationKey)
            ?: container.weatherRepository.getMostRecent()
        if (preferredCached != null) {
            _weatherState.value = WeatherUiState.Success(snapshot = preferredCached, isRefreshing = true)
        }

        // 2. Refresh location if allowed & auto-location active
        val target = resolveTargetLocation(currentSettings, forceFreshGps = false)
        fetchForLocation(target, forceNetwork = false, settingsSnapshot = currentSettings)
    }

    fun onLocationPermissionResult(granted: Boolean) {
        _hasLocationPermission.value = granted
        updateSettings { it.copy(locationPermissionExplained = true) }
        if (granted) {
            refreshCurrentLocation(forceFreshGps = true)
        }
    }

    fun markLocationPermissionExplained() {
        updateSettings { it.copy(locationPermissionExplained = true) }
    }

    fun refreshCurrentLocation(forceFreshGps: Boolean = false) {
        viewModelScope.launch {
            val s = settings.value
            val prevAuto = container.locationRepository.getCurrentAuto()
            val resolved = container.locationTracker.fetchCurrentLocation(
                forceFreshFix = forceFreshGps,
                languageCode = s.language.code
            )
            if (resolved != null) {
                val now = System.currentTimeMillis()
                val shouldFetch = prevAuto == null || forceFreshGps ||
                    LocationChangeDetector.shouldRefreshForLocationChange(
                        oldLat = prevAuto.latitude,
                        oldLon = prevAuto.longitude,
                        newLat = resolved.latitude,
                        newLon = resolved.longitude,
                        lastRefreshEpochMs = lastAutoLocationRefreshMs,
                        nowEpochMs = now
                    )
                val saved = container.locationRepository.saveCurrentAuto(
                    name = resolved.cityName,
                    region = resolved.regionName,
                    country = resolved.countryName,
                    latitude = resolved.latitude,
                    longitude = resolved.longitude
                )
                updateSettings { it.copy(selectedLocationKey = LocationRepository.AUTO_LOCATION_KEY) }
                _locationStatusNote.value = if (s.language.code == "en") {
                    "Updated location: ${resolved.cityName}"
                } else {
                    "Poloha aktualizována: ${resolved.cityName}"
                }
                if (shouldFetch) {
                    lastAutoLocationRefreshMs = now
                    fetchForLocation(saved, forceNetwork = forceFreshGps, settingsSnapshot = s)
                }
            } else {
                _locationStatusNote.value = if (s.language.code == "en") {
                    "Location unavailable – using saved or default city."
                } else {
                    "Polohu se nepodařilo získat – používám uloženou nebo výchozí lokalitu."
                }
                val fallback = resolveTargetLocation(s, forceFreshGps = false)
                fetchForLocation(fallback, forceNetwork = forceFreshGps, settingsSnapshot = s)
            }
        }
    }

    fun refreshWeather(forceNetwork: Boolean = true) {
        fetchJob?.cancel()
        val reqId = ++fetchRequestId
        fetchJob = viewModelScope.launch {
            val s = settings.value
            val target = resolveTargetLocation(s, forceFreshGps = false)
            fetchForLocation(target, forceNetwork = forceNetwork, settingsSnapshot = s, requestId = reqId)
        }
    }

    fun selectLocation(location: SavedLocation) {
        fetchJob?.cancel()
        val reqId = ++fetchRequestId
        fetchJob = viewModelScope.launch {
            updateSettings { it.copy(selectedLocationKey = location.locationKey) }
            val cached = safeSuspend { container.weatherRepository.getCached(location.locationKey) }
            if (cached != null && reqId == fetchRequestId) {
                _weatherState.value = WeatherUiState.Success(snapshot = cached, isRefreshing = true)
            }
            fetchForLocation(location, forceNetwork = false, settingsSnapshot = settings.value, requestId = reqId)
        }
    }

    fun addFavoriteLocation(result: GeocodingResult, selectImmediately: Boolean = true) {
        viewModelScope.launch {
            val saved = container.locationRepository.addFavorite(result)
            _searchQuery.value = ""
            _searchResults.value = emptyList()
            if (selectImmediately) {
                selectLocation(saved)
            } else {
                container.weatherRepository.refreshWeather(
                    latitude = saved.latitude,
                    longitude = saved.longitude,
                    locationKey = saved.locationKey,
                    locationName = saved.name,
                    regionName = saved.region.ifBlank { saved.country },
                    maxCacheAgeMinutes = settings.value.powerMode.cacheTtlMinutes,
                    forceNetwork = false,
                    languageCode = settings.value.language.code
                )
            }
        }
    }

    fun removeFavoriteLocation(locationKey: String) {
        viewModelScope.launch {
            container.locationRepository.removeFavorite(locationKey)
            if (settings.value.selectedLocationKey == locationKey) {
                val fallback = resolveTargetLocation(settings.value.copy(selectedLocationKey = "auto"), false)
                selectLocation(fallback)
            }
        }
    }

    fun moveFavoriteLocation(locationKey: String, moveUp: Boolean) {
        viewModelScope.launch {
            container.locationRepository.moveFavorite(locationKey, moveUp)
        }
    }

    fun setDefaultLocation(locationKey: String) {
        viewModelScope.launch {
            container.locationRepository.setDefaultLocation(locationKey)
            updateSettings { it.copy(selectedLocationKey = locationKey) }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _searchResults.value = emptyList()
            _isSearching.value = false
            return
        }
        searchJob = viewModelScope.launch {
            delay(320L) // debounce to avoid unnecessary geocoding requests
            _isSearching.value = true
            val res = container.weatherRepository.searchLocations(query, settings.value.language.code)
            _searchResults.value = res.getOrDefault(emptyList())
            _isSearching.value = false
        }
    }

    fun clearLocationNote() {
        _locationStatusNote.value = null
    }

    fun saveAlertRule(rule: AlertRule) {
        viewModelScope.launch {
            safeSuspend {
                container.alertRepository.saveRule(rule)
                val snap = (weatherState.value as? WeatherUiState.Success)?.snapshot
                if (snap != null) {
                    val triggered = container.alertRepository.evaluateAndPersist(snap, settings.value)
                    triggered.forEach { AlertNotificationHelper.showNotification(getApplication(), it) }
                }
            }
        }
    }

    fun toggleAlertRule(ruleId: Long, enabled: Boolean) {
        viewModelScope.launch { safeSuspend { container.alertRepository.setRuleEnabled(ruleId, enabled) } }
    }

    fun pauseAlertRule(ruleId: Long, hours: Int) {
        viewModelScope.launch { safeSuspend { container.alertRepository.pauseRuleForHours(ruleId, hours) } }
    }

    fun deleteAlertRule(ruleId: Long) {
        viewModelScope.launch { safeSuspend { container.alertRepository.deleteRule(ruleId) } }
    }

    fun clearAlertHistory() {
        viewModelScope.launch { safeSuspend { container.alertRepository.clearHistory() } }
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch {
            safeSuspend {
                val prevPower = settings.value.powerMode
                container.settingsDataStore.update(transform)
                val updated = container.settingsDataStore.settingsFlow.first()
                if (updated.powerMode != prevPower) {
                    WorkScheduler.schedulePeriodicSync(getApplication(), updated.powerMode, forceUpdate = true)
                }
            }
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            container.weatherRepository.clearCache()
            container.radarDataSource.clearExpiredTiles(0L)
            _cacheCount.value = 0
            refreshWeather(forceNetwork = true)
        }
    }

    private suspend fun resolveTargetLocation(s: UserSettings, forceFreshGps: Boolean): SavedLocation {
        val all = container.locationRepository.getAll()
        if (s.selectedLocationKey != LocationRepository.AUTO_LOCATION_KEY) {
            all.firstOrNull { it.locationKey == s.selectedLocationKey }?.let { return it }
        }

        if (s.autoLocationEnabled && container.locationTracker.hasLocationPermission()) {
            val cachedAuto = container.locationRepository.getCurrentAuto()
            if (cachedAuto != null && (!forceFreshGps || s.powerMode == PowerMode.BATTERY_SAVER)) {
                return cachedAuto
            }
            if (s.powerMode == PowerMode.BATTERY_SAVER && all.isNotEmpty() && !forceFreshGps) {
                return all.firstOrNull { it.isDefault } ?: all.first()
            }
            val resolved = container.locationTracker.fetchCurrentLocation(
                forceFreshFix = forceFreshGps,
                languageCode = s.language.code
            )
            if (resolved != null) {
                lastAutoLocationRefreshMs = System.currentTimeMillis()
                return container.locationRepository.saveCurrentAuto(
                    name = resolved.cityName,
                    region = resolved.regionName,
                    country = resolved.countryName,
                    latitude = resolved.latitude,
                    longitude = resolved.longitude
                )
            }
        }

        all.firstOrNull { it.isDefault }?.let { return it }
        all.firstOrNull { it.isCurrentAuto }?.let { return it }
        all.firstOrNull()?.let { return it }

        // Default fallback only when no permission & no favorites exist yet
        val prague = LocationRepository.DEFAULT_PRAGUE_FALLBACK
        return SavedLocation(
            locationKey = prague.locationKey,
            name = prague.name,
            region = prague.admin1,
            country = prague.country,
            latitude = prague.latitude,
            longitude = prague.longitude,
            isCurrentAuto = false
        )
    }

    private suspend fun fetchForLocation(
        location: SavedLocation,
        forceNetwork: Boolean,
        settingsSnapshot: UserSettings,
        requestId: Long = fetchRequestId
    ) {
        val currentCached = safeSuspend { container.weatherRepository.getCached(location.locationKey) }
        if (currentCached != null && requestId == fetchRequestId) {
            _weatherState.value = WeatherUiState.Success(currentCached, isRefreshing = true)
        }

        val result = container.weatherRepository.refreshWeather(
            latitude = location.latitude,
            longitude = location.longitude,
            locationKey = location.locationKey,
            locationName = location.name,
            regionName = location.region.ifBlank { location.country },
            maxCacheAgeMinutes = settingsSnapshot.powerMode.cacheTtlMinutes,
            forceNetwork = forceNetwork,
            languageCode = settingsSnapshot.language.code
        )

        if (requestId != fetchRequestId) return

        result.onSuccess { snapshot ->
            // Show fresh weather IMMEDIATELY without blocking on alerts/cache/widgets
            _weatherState.value = WeatherUiState.Success(snapshot = snapshot, isRefreshing = false)
            viewModelScope.launch {
                safeSuspend {
                    _officialAlerts.value = container.alertRepository.fetchOfficialWarnings(location.latitude, location.longitude)
                }
                safeSuspend {
                    _cacheCount.value = container.weatherRepository.getCacheCount()
                }
                safeSuspend {
                    val triggered = container.alertRepository.evaluateAndPersist(snapshot, settingsSnapshot)
                    triggered.forEach { AlertNotificationHelper.showNotification(getApplication(), it) }
                }
                refreshWidgets()
            }
            prewarmFavorites(activeKey = location.locationKey, settingsSnapshot = settingsSnapshot)
        }.onFailure { error ->
            viewModelScope.launch {
                safeSuspend {
                    _officialAlerts.value = container.alertRepository.fetchOfficialWarnings(location.latitude, location.longitude)
                }
                safeSuspend {
                    _cacheCount.value = container.weatherRepository.getCacheCount()
                }
            }
            val fallback = currentCached ?: safeSuspend { container.weatherRepository.getMostRecent() }
            if (fallback != null) {
                val warning = if (settingsSnapshot.language.code == "en") {
                    "Offline mode · showing saved data"
                } else {
                    "Offline režim · zobrazena uložená data"
                }
                _weatherState.value = WeatherUiState.Success(
                    snapshot = fallback,
                    isRefreshing = false,
                    networkWarning = warning
                )
            } else {
                val msg = if (settingsSnapshot.language.code == "en") {
                    "Could not load weather data: ${error.localizedMessage ?: "No internet connection"}"
                } else {
                    "Nepodařilo se načíst počasí: ${error.localizedMessage ?: "Bez připojení k internetu"}"
                }
                _weatherState.value = WeatherUiState.Error(message = msg)
            }
        }
    }

    private fun prewarmFavorites(activeKey: String, settingsSnapshot: UserSettings) {
        if (settingsSnapshot.powerMode == PowerMode.BATTERY_SAVER) return
        viewModelScope.launch {
            val candidates = container.locationRepository.getAll()
                .filter { it.locationKey != activeKey }
                .take(4)
            candidates.forEach { loc ->
                runCatching {
                    container.weatherRepository.refreshWeather(
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        locationKey = loc.locationKey,
                        locationName = loc.name,
                        regionName = loc.region.ifBlank { loc.country },
                        maxCacheAgeMinutes = settingsSnapshot.powerMode.cacheTtlMinutes,
                        forceNetwork = false,
                        languageCode = settingsSnapshot.language.code
                    )
                }
            }
        }
    }

    private fun refreshWidgets() {
        viewModelScope.launch {
            runCatching {
                val app = getApplication<Application>()
                AetherSmallWidget().updateAll(app)
                AetherMediumWidget().updateAll(app)
                AetherLargeWidget().updateAll(app)
            }
        }
    }

    fun formatPowerSummary(mode: PowerMode, isEn: Boolean): String = when (mode) {
        PowerMode.BATTERY_SAVER -> if (isEn) "180m sync · animations off" else "Sync 180 min · bez animací"
        PowerMode.BALANCED -> if (isEn) "60m sync · adaptive motion" else "Sync 60 min · adaptivní animace"
        PowerMode.PERFORMANCE -> if (isEn) "30m sync · full motion & radar" else "Sync 30 min · plný výkon"
    }
}
