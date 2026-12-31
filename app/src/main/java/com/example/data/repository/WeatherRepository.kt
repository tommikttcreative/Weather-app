package com.example.data.repository

import com.example.core.database.WeatherCacheDao
import com.example.core.database.WeatherCacheEntity
import com.example.domain.model.AirQualitySnapshot
import com.example.domain.model.CurrentWeather
import com.example.domain.model.DailyForecast
import com.example.domain.model.GeocodingResult
import com.example.domain.model.HourlyForecast
import com.example.domain.model.Minutely15Forecast
import com.example.domain.model.ModelComparisonPoint
import com.example.domain.model.WeatherSnapshot
import com.example.domain.source.WeatherDataSource
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Single controlled coordinator for weather fetching & Room caching:
 * - Stale-while-revalidate: instantly emits cached data from Room
 * - In-flight request coalescing: concurrent calls for the same location share one network request
 * - On network failure: keeps cached data intact and surfaces honest warning
 */
class WeatherRepository(
    private val cacheDao: WeatherCacheDao,
    private val dataSource: WeatherDataSource,
    private val moshi: Moshi,
    private val onLocationSummaryUpdated: suspend (
        key: String,
        tempC: Double,
        wmoCode: Int,
        isDay: Boolean,
        precipProb: Int?,
        updatedAt: Long
    ) -> Unit = { _, _, _, _, _, _ -> }
) {
    private val inFlightMutex = Mutex()
    private val inFlightRequests = mutableMapOf<String, Deferred<Result<WeatherSnapshot>>>()
    private val memoryCache = ConcurrentHashMap<String, WeatherSnapshot>()

    private val currentAdapter = moshi.adapter(CurrentWeather::class.java)
    private val hourlyAdapter = moshi.adapter<List<HourlyForecast>>(
        Types.newParameterizedType(List::class.java, HourlyForecast::class.java)
    )
    private val dailyAdapter = moshi.adapter<List<DailyForecast>>(
        Types.newParameterizedType(List::class.java, DailyForecast::class.java)
    )
    private val aqAdapter = moshi.adapter(AirQualitySnapshot::class.java)
    private val modelAdapter = moshi.adapter<List<ModelComparisonPoint>>(
        Types.newParameterizedType(List::class.java, ModelComparisonPoint::class.java)
    )
    private val minutelyAdapter = moshi.adapter<List<Minutely15Forecast>>(
        Types.newParameterizedType(List::class.java, Minutely15Forecast::class.java)
    )

    fun observeCached(locationKey: String): Flow<WeatherSnapshot?> =
        cacheDao.observeByLocationKey(locationKey).map { it?.toDomain() }

    fun observeMostRecent(): Flow<WeatherSnapshot?> =
        cacheDao.observeMostRecent().map { it?.toDomain() }

    suspend fun getCached(locationKey: String): WeatherSnapshot? {
        memoryCache[locationKey]?.let { return it }
        return withContext(Dispatchers.Default) {
            cacheDao.getByLocationKey(locationKey)?.toDomain()?.also { snap ->
                memoryCache[locationKey] = snap
            }
        }
    }

    suspend fun getMostRecent(): WeatherSnapshot? {
        memoryCache.values.maxByOrNull { it.fetchedAtEpochMs }?.let { return it }
        return withContext(Dispatchers.Default) {
            cacheDao.getMostRecent()?.toDomain()?.also { snap ->
                memoryCache[snap.locationKey] = snap
            }
        }
    }

    suspend fun refreshWeather(
        latitude: Double,
        longitude: Double,
        locationKey: String,
        locationName: String,
        regionName: String,
        maxCacheAgeMinutes: Long,
        forceNetwork: Boolean = false,
        languageCode: String = "cs"
    ): Result<WeatherSnapshot> {
        val cached = getCached(locationKey)
        if (!forceNetwork && cached != null && !cached.isStale(maxCacheAgeMinutes)) {
            return Result.success(cached)
        }

        return coroutineScope {
            val deferred = inFlightMutex.withLock {
                inFlightRequests[locationKey]?.takeIf { it.isActive } ?: async {
                    try {
                        val result = dataSource.fetchWeather(
                            latitude = latitude,
                            longitude = longitude,
                            locationKey = locationKey,
                            locationName = locationName,
                            regionName = regionName,
                            languageCode = languageCode
                        )
                        result.onSuccess { snapshot ->
                            val newPrecip = snapshot.hourly.firstOrNull()?.precipitationProbPercent
                            val summaryChanged = cached == null ||
                                kotlin.math.abs(cached.current.temperatureC - snapshot.current.temperatureC) >= 0.4 ||
                                cached.current.wmoCode != snapshot.current.wmoCode ||
                                cached.current.isDay != snapshot.current.isDay ||
                                cached.hourly.firstOrNull()?.precipitationProbPercent != newPrecip

                            memoryCache[locationKey] = snapshot.copy(isFromCache = true)
                            val entity = withContext(Dispatchers.Default) { snapshot.toEntity() }
                            cacheDao.upsert(entity)
                            if (summaryChanged) {
                                onLocationSummaryUpdated(
                                    locationKey,
                                    snapshot.current.temperatureC,
                                    snapshot.current.wmoCode,
                                    snapshot.current.isDay,
                                    newPrecip,
                                    snapshot.fetchedAtEpochMs
                                )
                            }
                        }
                        result
                    } finally {
                        inFlightMutex.withLock { inFlightRequests.remove(locationKey) }
                    }
                }.also { created -> inFlightRequests[locationKey] = created }
            }
            deferred.await()
        }
    }

    suspend fun searchLocations(query: String, languageCode: String): Result<List<GeocodingResult>> =
        dataSource.searchLocations(query, languageCode)

    suspend fun getCacheCount(): Int = cacheDao.count()

    suspend fun clearCache() {
        memoryCache.clear()
        cacheDao.clearAll()
    }

    suspend fun pruneOldCache(maxAgeMs: Long = 7L * 24L * 60L * 60L * 1000L) {
        cacheDao.pruneOlderThan(System.currentTimeMillis() - maxAgeMs)
    }

    private fun WeatherSnapshot.toEntity(): WeatherCacheEntity = WeatherCacheEntity(
        locationKey = locationKey,
        locationName = locationName,
        regionName = regionName,
        latitude = latitude,
        longitude = longitude,
        timezone = timezone,
        currentJson = currentAdapter.toJson(current),
        hourlyJson = hourlyAdapter.toJson(hourly),
        dailyJson = dailyAdapter.toJson(daily),
        airQualityJson = airQuality?.let { aqAdapter.toJson(it) },
        modelComparisonJson = modelAdapter.toJson(modelComparison),
        fetchedAtEpochMs = fetchedAtEpochMs,
        dataSourceName = dataSourceName,
        minutely15Json = minutelyAdapter.toJson(minutely15)
    )

    private fun WeatherCacheEntity.toDomain(): WeatherSnapshot? = runCatching {
        val current = currentAdapter.fromJson(currentJson) ?: return null
        val hourly = hourlyAdapter.fromJson(hourlyJson).orEmpty()
        val daily = dailyAdapter.fromJson(dailyJson).orEmpty()
        val aq = airQualityJson?.let { runCatching { aqAdapter.fromJson(it) }.getOrNull() }
        val models = runCatching { modelAdapter.fromJson(modelComparisonJson).orEmpty() }.getOrDefault(emptyList())
        val minutely = minutely15Json?.let { runCatching { minutelyAdapter.fromJson(it).orEmpty() }.getOrNull() }.orEmpty()
        WeatherSnapshot(
            locationKey = locationKey,
            locationName = locationName,
            regionName = regionName,
            latitude = latitude,
            longitude = longitude,
            timezone = timezone,
            current = current,
            hourly = hourly,
            daily = daily,
            airQuality = aq,
            modelComparison = models,
            fetchedAtEpochMs = fetchedAtEpochMs,
            dataSourceName = dataSourceName,
            isFromCache = true,
            minutely15 = minutely
        )
    }.getOrNull()
}
