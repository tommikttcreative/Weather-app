package com.example.data.repository

import com.example.core.database.SavedLocationDao
import com.example.core.database.SavedLocationEntity
import com.example.domain.model.GeocodingResult
import com.example.domain.model.SavedLocation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LocationRepository(
    private val dao: SavedLocationDao
) {
    val locationsFlow: Flow<List<SavedLocation>> = dao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun getAll(): List<SavedLocation> = dao.getAll().map { it.toDomain() }

    suspend fun getCurrentAuto(): SavedLocation? = dao.getCurrentAuto()?.toDomain()

    suspend fun getByKey(key: String): SavedLocation? = dao.getByKey(key)?.toDomain()

    suspend fun saveCurrentAuto(
        name: String,
        region: String,
        country: String,
        latitude: Double,
        longitude: Double
    ): SavedLocation {
        val existing = dao.getCurrentAuto()
        val entity = SavedLocationEntity(
            locationKey = AUTO_LOCATION_KEY,
            name = name,
            region = region,
            country = country,
            latitude = latitude,
            longitude = longitude,
            isCurrentAuto = true,
            sortOrder = -1,
            lastUpdatedEpochMs = System.currentTimeMillis(),
            cachedTempC = existing?.cachedTempC,
            cachedWmoCode = existing?.cachedWmoCode,
            cachedIsDay = existing?.cachedIsDay ?: true
        )
        dao.upsert(entity)
        return entity.toDomain()
    }

    suspend fun addFavorite(result: GeocodingResult): SavedLocation {
        val all = dao.getAll()
        val nextOrder = (all.maxOfOrNull { it.sortOrder } ?: 0) + 1
        val entity = SavedLocationEntity(
            locationKey = result.locationKey,
            name = result.name,
            region = result.admin1,
            country = result.country,
            latitude = result.latitude,
            longitude = result.longitude,
            isCurrentAuto = false,
            sortOrder = nextOrder,
            lastUpdatedEpochMs = 0L,
            cachedTempC = null,
            cachedWmoCode = null,
            cachedIsDay = true
        )
        dao.upsert(entity)
        return entity.toDomain()
    }

    suspend fun removeFavorite(locationKey: String) {
        dao.deleteFavoriteByKey(locationKey)
    }

    suspend fun updateWeatherSummary(
        key: String,
        tempC: Double,
        wmoCode: Int,
        isDay: Boolean,
        updatedAt: Long
    ) {
        dao.updateWeatherSummary(key, tempC, wmoCode, isDay, updatedAt)
    }

    private fun SavedLocationEntity.toDomain() = SavedLocation(
        locationKey = locationKey,
        name = name,
        region = region,
        country = country,
        latitude = latitude,
        longitude = longitude,
        isCurrentAuto = isCurrentAuto,
        sortOrder = sortOrder,
        lastUpdatedEpochMs = lastUpdatedEpochMs,
        cachedTempC = cachedTempC,
        cachedWmoCode = cachedWmoCode,
        cachedIsDay = cachedIsDay
    )

    companion object {
        const val AUTO_LOCATION_KEY = "auto"
        // Neutral fallback ONLY used when user has neither location permission nor saved favorites yet
        val DEFAULT_PRAGUE_FALLBACK = GeocodingResult(
            name = "Praha",
            admin1 = "Hlavní město Praha",
            country = "Česko",
            latitude = 50.0755,
            longitude = 14.4378
        )
    }
}
