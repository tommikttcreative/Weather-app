package com.example.domain.model

enum class AlertConditionType(
    val labelCs: String,
    val labelEn: String,
    val unit: String,
    val defaultThreshold: Double,
    val isBelowComparison: Boolean = false
) {
    RAIN_PROBABILITY("Pravděpodobnost deště", "Rain probability", "%", 60.0),
    PRECIPITATION_MM("Množství srážek", "Precipitation amount", "mm", 2.0),
    TEMPERATURE_BELOW("Teplota pod prahem", "Temperature below", "°C", 0.0, isBelowComparison = true),
    TEMPERATURE_ABOVE("Teplota nad prahem", "Temperature above", "°C", 30.0),
    TEMPERATURE_DROP("Náhlý pokles teploty (6 h)", "Temperature drop (6h)", "°C", 6.0),
    FROST("Riziko mrazu", "Frost risk", "°C", 1.0, isBelowComparison = true),
    SNOW("Sněžení", "Snowfall", "mm", 0.5),
    WIND_SPEED("Rychlost větru", "Wind speed", "km/h", 35.0),
    WIND_GUSTS("Nárazy větru", "Wind gusts", "km/h", 50.0),
    UV_INDEX("Vysoký UV index", "High UV index", "UV", 6.0),
    THUNDERSTORM("Bouřková aktivita", "Thunderstorm activity", "WMO", 1.0),
    WEATHER_CHANGE("Výrazná změna počasí", "Significant weather change", "Δ", 1.0)
}

enum class AlertNotificationMode(val labelCs: String, val labelEn: String) {
    NOTIFICATION("Notifikace", "Notification"),
    SILENT("Tichá notifikace", "Silent notification"),
    IN_APP_ONLY("Pouze v aplikaci", "In-app only")
}

data class AlertRule(
    val id: Long = 0,
    val name: String,
    val conditionType: AlertConditionType,
    val threshold: Double,
    val locationKey: String,
    val locationName: String,
    val startHour: Int = 0,
    val endHour: Int = 23,
    val enabled: Boolean = true,
    val pausedUntilEpochMs: Long = 0L,
    val notificationMode: AlertNotificationMode = AlertNotificationMode.NOTIFICATION,
    val respectQuietHours: Boolean = true,
    val cooldownMinutes: Int = 180,
    val lastTriggeredEpochMs: Long = 0L,
    val lastSignature: String = ""
)

data class AlertHistoryItem(
    val id: Long = 0,
    val ruleId: Long,
    val ruleName: String,
    val locationName: String,
    val title: String,
    val message: String,
    val triggeredValue: String,
    val triggeredAtEpochMs: Long,
    val deliveredAsNotification: Boolean
)

/**
 * Official meteorological warning from a verified external provider (e.g., ČHMÚ).
 * Never fabricated from regular Open-Meteo forecasts.
 */
data class OfficialWarning(
    val id: String,
    val title: String,
    val description: String,
    val severity: String,
    val source: String,
    val validFromIso: String,
    val validToIso: String
)

sealed interface OfficialAlertsStatus {
    data class Available(val warnings: List<OfficialWarning>, val sourceName: String) : OfficialAlertsStatus
    data class Unavailable(val reasonCs: String, val reasonEn: String, val sourceNote: String) : OfficialAlertsStatus
}
