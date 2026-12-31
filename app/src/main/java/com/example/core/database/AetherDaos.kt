package com.example.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WeatherCacheDao {
    @Query("SELECT * FROM weather_cache WHERE locationKey = :locationKey LIMIT 1")
    fun observeByLocationKey(locationKey: String): Flow<WeatherCacheEntity?>

    @Query("SELECT * FROM weather_cache WHERE locationKey = :locationKey LIMIT 1")
    suspend fun getByLocationKey(locationKey: String): WeatherCacheEntity?

    @Query("SELECT * FROM weather_cache ORDER BY fetchedAtEpochMs DESC LIMIT 1")
    suspend fun getMostRecent(): WeatherCacheEntity?

    @Query("SELECT * FROM weather_cache ORDER BY fetchedAtEpochMs DESC LIMIT 1")
    fun observeMostRecent(): Flow<WeatherCacheEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WeatherCacheEntity)

    @Query("DELETE FROM weather_cache WHERE fetchedAtEpochMs < :olderThanEpochMs")
    suspend fun pruneOlderThan(olderThanEpochMs: Long)

    @Query("DELETE FROM weather_cache")
    suspend fun clearAll()

    @Query("SELECT COUNT(*) FROM weather_cache")
    suspend fun count(): Int
}

@Dao
interface SavedLocationDao {
    @Query("SELECT * FROM saved_locations ORDER BY isCurrentAuto DESC, sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<SavedLocationEntity>>

    @Query("SELECT * FROM saved_locations ORDER BY isCurrentAuto DESC, sortOrder ASC, name ASC")
    suspend fun getAll(): List<SavedLocationEntity>

    @Query("SELECT * FROM saved_locations WHERE isCurrentAuto = 1 LIMIT 1")
    suspend fun getCurrentAuto(): SavedLocationEntity?

    @Query("SELECT * FROM saved_locations WHERE locationKey = :key LIMIT 1")
    suspend fun getByKey(key: String): SavedLocationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SavedLocationEntity)

    @Query("DELETE FROM saved_locations WHERE locationKey = :key AND isCurrentAuto = 0")
    suspend fun deleteFavoriteByKey(key: String)

    @Query("DELETE FROM saved_locations WHERE isCurrentAuto = 1")
    suspend fun deleteCurrentAuto()

    @Query("UPDATE saved_locations SET cachedTempC = :tempC, cachedWmoCode = :wmoCode, cachedIsDay = :isDay, cachedPrecipProb = :precipProb, lastUpdatedEpochMs = :updatedAt WHERE locationKey = :key")
    suspend fun updateWeatherSummary(key: String, tempC: Double, wmoCode: Int, isDay: Boolean, precipProb: Int?, updatedAt: Long)

    @Query("UPDATE saved_locations SET sortOrder = :sortOrder WHERE locationKey = :key")
    suspend fun updateSortOrder(key: String, sortOrder: Int)

    @Query("UPDATE saved_locations SET isDefault = 0")
    suspend fun clearDefaults()

    @Query("UPDATE saved_locations SET isDefault = 1 WHERE locationKey = :key")
    suspend fun setDefault(key: String)
}

@Dao
interface AlertDao {
    @Query("SELECT * FROM alert_rules ORDER BY enabled DESC, id DESC")
    fun observeRules(): Flow<List<AlertRuleEntity>>

    @Query("SELECT * FROM alert_rules WHERE enabled = 1")
    suspend fun getEnabledRules(): List<AlertRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: AlertRuleEntity): Long

    @Update
    suspend fun updateRule(rule: AlertRuleEntity)

    @Query("DELETE FROM alert_rules WHERE id = :id")
    suspend fun deleteRuleById(id: Long)

    @Query("UPDATE alert_rules SET enabled = :enabled WHERE id = :id")
    suspend fun setRuleEnabled(id: Long, enabled: Boolean)

    @Query("UPDATE alert_rules SET pausedUntilEpochMs = :pausedUntil WHERE id = :id")
    suspend fun setRulePausedUntil(id: Long, pausedUntil: Long)

    @Query("UPDATE alert_rules SET lastTriggeredEpochMs = :triggeredAt, lastSignature = :signature WHERE id = :id")
    suspend fun markRuleTriggered(id: Long, triggeredAt: Long, signature: String)

    @Query("SELECT * FROM alert_history ORDER BY triggeredAtEpochMs DESC LIMIT 100")
    fun observeHistory(): Flow<List<AlertHistoryEntity>>

    @Insert
    suspend fun insertHistory(item: AlertHistoryEntity)

    @Query("DELETE FROM alert_history")
    suspend fun clearHistory()

    @Query("SELECT COUNT(*) FROM alert_rules")
    suspend fun ruleCount(): Int
}
