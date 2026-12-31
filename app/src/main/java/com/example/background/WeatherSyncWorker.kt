package com.example.background

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.AetherApplication
import com.example.data.repository.LocationRepository
import com.example.widget.AetherLargeWidget
import com.example.widget.AetherMediumWidget
import com.example.widget.AetherSmallWidget
import kotlinx.coroutines.flow.first

/**
 * Battery-conscious periodic sync worker.
 * Respects Android WorkManager limits (min 15 min, inexact scheduling).
 * Uses stale-while-revalidate TTL, updates Room cache, evaluates AlertEngine, and refreshes Glance widgets.
 */
class WeatherSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? AetherApplication ?: return Result.failure()
        val container = app.container

        return try {
            val settings = container.settingsDataStore.settingsFlow.first()
            val locations = container.locationRepository.getAll()
            val targetLocation = locations.firstOrNull { it.locationKey == settings.selectedLocationKey }
                ?: locations.firstOrNull { it.isCurrentAuto }
                ?: locations.firstOrNull()

            if (targetLocation == null) {
                return Result.success()
            }

            val refreshResult = container.weatherRepository.refreshWeather(
                latitude = targetLocation.latitude,
                longitude = targetLocation.longitude,
                locationKey = targetLocation.locationKey,
                locationName = targetLocation.name,
                regionName = targetLocation.region.ifBlank { targetLocation.country },
                maxCacheAgeMinutes = settings.powerMode.cacheTtlMinutes,
                forceNetwork = false,
                languageCode = settings.language.code
            )

            val snapshot = refreshResult.getOrNull() ?: container.weatherRepository.getCached(targetLocation.locationKey)
            if (snapshot != null) {
                val triggered = container.alertRepository.evaluateAndPersist(snapshot, settings)
                triggered.forEach { AlertNotificationHelper.showNotification(applicationContext, it) }

                // Update Glance widgets strictly from Room cache
                runCatching {
                    AetherSmallWidget().updateAll(applicationContext)
                    AetherMediumWidget().updateAll(applicationContext)
                    AetherLargeWidget().updateAll(applicationContext)
                }
            }

            // Housekeep old radar tiles and expired cache entries
            container.radarDataSource.clearExpiredTiles()
            container.weatherRepository.pruneOldCache()

            if (refreshResult.isSuccess || snapshot != null) {
                Result.success()
            } else {
                Result.retry()
            }
        } catch (_: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "aether_periodic_weather_sync"
    }
}
