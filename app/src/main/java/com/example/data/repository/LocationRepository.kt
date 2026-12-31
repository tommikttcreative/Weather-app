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
            cachedIsDay = existing?.cachedIsDay ?: true,
            cachedPrecipProb = existing?.cachedPrecipProb,
            isDefault = existing?.isDefault ?: false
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
            cachedIsDay = true,
            cachedPrecipProb = null,
            isDefault = false
        )
        dao.upsert(entity)
        return entity.toDomain()
    }

    suspend fun removeFavorite(locationKey: String) {
        dao.deleteFavoriteByKey(locationKey)
    }

    suspend fun moveFavorite(locationKey: String, moveUp: Boolean) {
        val favorites = dao.getAll().filter { !it.isCurrentAuto }.toMutableList()
        val idx = favorites.indexOfFirst { it.locationKey == locationKey }
        if (idx == -1) return
        val targetIdx = if (moveUp) idx - 1 else idx + 1
        if (targetIdx !in favorites.indices) return
        val item = favorites.removeAt(idx)
        favorites.add(targetIdx, item)
        favorites.forEachIndexed { order, loc ->
            dao.updateSortOrder(loc.locationKey, order)
        }
    }

    suspend fun setDefaultLocation(locationKey: String) {
        dao.clearDefaults()
        dao.setDefault(locationKey)
    }

    suspend fun updateWeatherSummary(
        key: String,
        tempC: Double,
        wmoCode: Int,
        isDay: Boolean,
        precipProb: Int?,
        updatedAt: Long
    ) {
        dao.updateWeatherSummary(key, tempC, wmoCode, isDay, precipProb, updatedAt)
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
        cachedIsDay = cachedIsDay,
        cachedPrecipProb = cachedPrecipProb,
        isDefault = isDefault
    )

    companion object {
        const val AUTO_LOCATION_KEY = "auto"
        val DEFAULT_PRAGUE_FALLBACK = GeocodingResult(
            name = "Praha",
            admin1 = "Hlavní město Praha",
            country = "Česko",
            latitude = 50.0755,
            longitude = 14.4378
        )
    }
}
