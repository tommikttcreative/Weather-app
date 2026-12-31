package com.example.domain.model

data class WeatherSnapshot(
    val locationKey: String,
    val locationName: String,
    val regionName: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: String,
    val current: CurrentWeather,
    val hourly: List<HourlyForecast>,
    val daily: List<DailyForecast>,
    val airQuality: AirQualitySnapshot?,
    val modelComparison: List<ModelComparisonPoint>,
    val fetchedAtEpochMs: Long,
    val dataSourceName: String = "Open-Meteo",
    val isFromCache: Boolean = false,
    val minutely15: List<Minutely15Forecast> = emptyList()
) {
    fun ageMinutes(nowEpochMs: Long = System.currentTimeMillis()): Long =
        ((nowEpochMs - fetchedAtEpochMs).coerceAtLeast(0L)) / 60_000L

    fun isStale(maxAgeMinutes: Long, nowEpochMs: Long = System.currentTimeMillis()): Boolean =
        ageMinutes(nowEpochMs) >= maxAgeMinutes
}

data class CurrentWeather(
    val temperatureC: Double,
    val feelsLikeC: Double,
    val humidityPercent: Int,
    val dewPointC: Double,
    val surfacePressureHpa: Double,
    val seaLevelPressureHpa: Double,
    val windSpeedKmh: Double,
    val windGustsKmh: Double,
    val windDirectionDeg: Int,
    val precipitationMm: Double,
    val cloudCoverPercent: Int,
    val visibilityMeters: Double,
    val uvIndex: Double,
    val wmoCode: Int,
    val isDay: Boolean,
    val observedTimeIso: String
) {
    val condition: WeatherCondition
        get() = WeatherCondition.fromWmoCode(wmoCode, isDay)
}

data class HourlyForecast(
    val timeIso: String,
    val epochSeconds: Long,
    val temperatureC: Double,
    val feelsLikeC: Double,
    val precipitationProbPercent: Int,
    val precipitationMm: Double,
    val windSpeedKmh: Double,
    val windGustsKmh: Double,
    val windDirectionDeg: Int,
    val uvIndex: Double,
    val humidityPercent: Int,
    val pressureHpa: Double,
    val cloudCoverPercent: Int,
    val wmoCode: Int,
    val isDay: Boolean
) {
    val condition: WeatherCondition
        get() = WeatherCondition.fromWmoCode(wmoCode, isDay)
}

data class DailyForecast(
    val dateIso: String,
    val tempMaxC: Double,
    val tempMinC: Double,
    val precipitationSumMm: Double,
    val precipitationProbMaxPercent: Int,
    val windSpeedMaxKmh: Double,
    val windGustsMaxKmh: Double,
    val uvIndexMax: Double,
    val sunriseIso: String,
    val sunsetIso: String,
    val wmoCode: Int
) {
    val condition: WeatherCondition
        get() = WeatherCondition.fromWmoCode(wmoCode, isDay = true)
}

data class AirQualitySnapshot(
    val europeanAqi: Int,
    val pm25: Double,
    val pm10: Double,
    val ozone: Double,
    val nitrogenDioxide: Double,
    val sulphurDioxide: Double,
    val birchPollen: Double? = null,
    val grassPollen: Double? = null,
    val alderPollen: Double? = null
)

data class ModelComparisonPoint(
    val modelName: String,
    val provider: String,
    val next24hMaxC: Double,
    val next24hMinC: Double,
    val next24hPrecipMm: Double,
    val maxWindKmh: Double
)

data class Minutely15Forecast(
    val timeIso: String,
    val precipitationMm: Double,
    val wmoCode: Int
)

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Success(
        val snapshot: WeatherSnapshot,
        val isRefreshing: Boolean = false,
        val networkWarning: String? = null
    ) : WeatherUiState
    data class Error(
        val message: String,
        val cachedFallback: WeatherSnapshot? = null
    ) : WeatherUiState
}
