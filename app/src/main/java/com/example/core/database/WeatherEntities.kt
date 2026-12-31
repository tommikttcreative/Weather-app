package com.example.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "weather_cache",
    indices = [Index(value = ["fetchedAtEpochMs"])]
)
data class WeatherCacheEntity(
    @PrimaryKey val locationKey: String,
    val locationName: String,
    val regionName: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: String,
    val currentJson: String,
    val hourlyJson: String,
    val dailyJson: String,
    val airQualityJson: String?,
    val modelComparisonJson: String,
    val fetchedAtEpochMs: Long,
    val dataSourceName: String,
    val minutely15Json: String? = null
)

@Entity(
    tableName = "saved_locations",
    indices = [Index(value = ["sortOrder"])]
)
data class SavedLocationEntity(
    @PrimaryKey val locationKey: String,
    val name: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val isCurrentAuto: Boolean,
    val sortOrder: Int,
    val lastUpdatedEpochMs: Long,
    val cachedTempC: Double?,
    val cachedWmoCode: Int?,
    val cachedIsDay: Boolean,
    val cachedPrecipProb: Int? = null,
    val isDefault: Boolean = false
)

@Entity(tableName = "alert_rules")
data class AlertRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val conditionType: String,
    val threshold: Double,
    val locationKey: String,
    val locationName: String,
    val startHour: Int,
    val endHour: Int,
    val enabled: Boolean,
    val pausedUntilEpochMs: Long,
    val notificationMode: String,
    val respectQuietHours: Boolean,
    val cooldownMinutes: Int,
    val lastTriggeredEpochMs: Long,
    val lastSignature: String
)

@Entity(
    tableName = "alert_history",
    indices = [Index(value = ["triggeredAtEpochMs"])]
)
data class AlertHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ruleId: Long,
    val ruleName: String,
    val locationName: String,
    val title: String,
    val message: String,
    val triggeredValue: String,
    val triggeredAtEpochMs: Long,
    val deliveredAsNotification: Boolean
)
