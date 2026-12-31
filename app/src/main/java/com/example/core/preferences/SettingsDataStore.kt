package com.example.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AnimationQuality
import com.example.domain.model.AppLanguage
import com.example.domain.model.PowerMode
import com.example.domain.model.PressureUnit
import com.example.domain.model.TemperatureUnit
import com.example.domain.model.TimeFormat
import com.example.domain.model.UserSettings
import com.example.domain.model.WindUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.aetherDataStore: DataStore<Preferences> by preferencesDataStore(name = "aether_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val TEMP_UNIT = stringPreferencesKey("temp_unit")
        val WIND_UNIT = stringPreferencesKey("wind_unit")
        val PRESSURE_UNIT = stringPreferencesKey("pressure_unit")
        val TIME_FORMAT = stringPreferencesKey("time_format")
        val POWER_MODE = stringPreferencesKey("power_mode")
        val ANIMATION_QUALITY = stringPreferencesKey("animation_quality")
        val ADAPTIVE_THEME = booleanPreferencesKey("adaptive_theme")
        val AUTO_LOCATION = booleanPreferencesKey("auto_location")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_START = intPreferencesKey("quiet_start")
        val QUIET_END = intPreferencesKey("quiet_end")
        val LANGUAGE = stringPreferencesKey("language")
        val LOCATION_EXPLAINED = booleanPreferencesKey("location_explained")
        val SELECTED_LOCATION_KEY = stringPreferencesKey("selected_location_key")
    }

    val settingsFlow: Flow<UserSettings> = context.aetherDataStore.data.map { prefs ->
        UserSettings(
            temperatureUnit = prefs[Keys.TEMP_UNIT]?.let { safeEnum<TemperatureUnit>(it) } ?: TemperatureUnit.CELSIUS,
            windUnit = prefs[Keys.WIND_UNIT]?.let { safeEnum<WindUnit>(it) } ?: WindUnit.KMH,
            pressureUnit = prefs[Keys.PRESSURE_UNIT]?.let { safeEnum<PressureUnit>(it) } ?: PressureUnit.HPA,
            timeFormat = prefs[Keys.TIME_FORMAT]?.let { safeEnum<TimeFormat>(it) } ?: TimeFormat.H24,
            powerMode = prefs[Keys.POWER_MODE]?.let { safeEnum<PowerMode>(it) } ?: PowerMode.BALANCED,
            animationQuality = prefs[Keys.ANIMATION_QUALITY]?.let { safeEnum<AnimationQuality>(it) } ?: AnimationQuality.FULL,
            adaptiveTheme = prefs[Keys.ADAPTIVE_THEME] ?: true,
            autoLocationEnabled = prefs[Keys.AUTO_LOCATION] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: true,
            quietHoursStartHour = prefs[Keys.QUIET_START] ?: 22,
            quietHoursEndHour = prefs[Keys.QUIET_END] ?: 7,
            language = prefs[Keys.LANGUAGE]?.let { safeEnum<AppLanguage>(it) } ?: AppLanguage.CS,
            locationPermissionExplained = prefs[Keys.LOCATION_EXPLAINED] ?: false,
            selectedLocationKey = prefs[Keys.SELECTED_LOCATION_KEY] ?: "auto"
        )
    }

    suspend fun update(transform: (UserSettings) -> UserSettings) {
        context.aetherDataStore.edit { prefs ->
            val current = UserSettings(
                temperatureUnit = prefs[Keys.TEMP_UNIT]?.let { safeEnum<TemperatureUnit>(it) } ?: TemperatureUnit.CELSIUS,
                windUnit = prefs[Keys.WIND_UNIT]?.let { safeEnum<WindUnit>(it) } ?: WindUnit.KMH,
                pressureUnit = prefs[Keys.PRESSURE_UNIT]?.let { safeEnum<PressureUnit>(it) } ?: PressureUnit.HPA,
                timeFormat = prefs[Keys.TIME_FORMAT]?.let { safeEnum<TimeFormat>(it) } ?: TimeFormat.H24,
                powerMode = prefs[Keys.POWER_MODE]?.let { safeEnum<PowerMode>(it) } ?: PowerMode.BALANCED,
                animationQuality = prefs[Keys.ANIMATION_QUALITY]?.let { safeEnum<AnimationQuality>(it) } ?: AnimationQuality.FULL,
                adaptiveTheme = prefs[Keys.ADAPTIVE_THEME] ?: true,
                autoLocationEnabled = prefs[Keys.AUTO_LOCATION] ?: true,
                notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
                quietHoursEnabled = prefs[Keys.QUIET_HOURS_ENABLED] ?: true,
                quietHoursStartHour = prefs[Keys.QUIET_START] ?: 22,
                quietHoursEndHour = prefs[Keys.QUIET_END] ?: 7,
                language = prefs[Keys.LANGUAGE]?.let { safeEnum<AppLanguage>(it) } ?: AppLanguage.CS,
                locationPermissionExplained = prefs[Keys.LOCATION_EXPLAINED] ?: false,
                selectedLocationKey = prefs[Keys.SELECTED_LOCATION_KEY] ?: "auto"
            )
            val updated = transform(current)
            prefs[Keys.TEMP_UNIT] = updated.temperatureUnit.name
            prefs[Keys.WIND_UNIT] = updated.windUnit.name
            prefs[Keys.PRESSURE_UNIT] = updated.pressureUnit.name
            prefs[Keys.TIME_FORMAT] = updated.timeFormat.name
            prefs[Keys.POWER_MODE] = updated.powerMode.name
            prefs[Keys.ANIMATION_QUALITY] = updated.animationQuality.name
            prefs[Keys.ADAPTIVE_THEME] = updated.adaptiveTheme
            prefs[Keys.AUTO_LOCATION] = updated.autoLocationEnabled
            prefs[Keys.NOTIFICATIONS_ENABLED] = updated.notificationsEnabled
            prefs[Keys.QUIET_HOURS_ENABLED] = updated.quietHoursEnabled
            prefs[Keys.QUIET_START] = updated.quietHoursStartHour
            prefs[Keys.QUIET_END] = updated.quietHoursEndHour
            prefs[Keys.LANGUAGE] = updated.language.name
            prefs[Keys.LOCATION_EXPLAINED] = updated.locationPermissionExplained
            prefs[Keys.SELECTED_LOCATION_KEY] = updated.selectedLocationKey
        }
    }

    private inline fun <reified T : Enum<T>> safeEnum(name: String): T? =
        runCatching { enumValueOf<T>(name) }.getOrNull()
}
