package com.example.di

import android.content.Context
import com.example.core.database.AetherDatabase
import com.example.core.location.LocationTracker
import com.example.core.network.NetworkModule
import com.example.core.preferences.SettingsDataStore
import com.example.data.repository.AlertRepository
import com.example.data.repository.LocationRepository
import com.example.data.repository.OfficialAlertDataSourceUnavailable
import com.example.data.repository.OpenMeteoWeatherDataSource
import com.example.data.repository.RainViewerRadarDataSource
import com.example.data.repository.WeatherRepository
import com.example.domain.source.AlertDataSource
import com.example.domain.source.RadarDataSource
import com.example.domain.source.WeatherDataSource

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: AetherDatabase by lazy { AetherDatabase.getInstance(appContext) }
    val networkModule: NetworkModule by lazy { NetworkModule(appContext) }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(appContext) }
    val locationTracker: LocationTracker by lazy { LocationTracker(appContext) }

    val weatherDataSource: WeatherDataSource by lazy {
        OpenMeteoWeatherDataSource(
            forecastApi = networkModule.forecastApi,
            airQualityApi = networkModule.airQualityApi,
            geocodingApi = networkModule.geocodingApi
        )
    }

    val radarDataSource: RadarDataSource by lazy {
        RainViewerRadarDataSource(
            context = appContext,
            api = networkModule.rainViewerApi,
            okHttpClient = networkModule.okHttpClient
        )
    }

    val officialAlertDataSource: AlertDataSource by lazy {
        OfficialAlertDataSourceUnavailable()
    }

    val locationRepository: LocationRepository by lazy {
        LocationRepository(database.savedLocationDao())
    }

    val weatherRepository: WeatherRepository by lazy {
        WeatherRepository(
            cacheDao = database.weatherCacheDao(),
            dataSource = weatherDataSource,
            moshi = networkModule.moshi,
            onLocationSummaryUpdated = { key, tempC, wmoCode, isDay, precipProb, updatedAt ->
                locationRepository.updateWeatherSummary(key, tempC, wmoCode, isDay, precipProb, updatedAt)
            }
        )
    }

    val alertRepository: AlertRepository by lazy {
        AlertRepository(
            dao = database.alertDao(),
            officialAlertDataSource = officialAlertDataSource
        )
    }
}
