package com.example.core.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

data class OpenMeteoForecastResponse(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timezone: String = "auto",
    val current: OpenMeteoCurrentDto? = null,
    val hourly: OpenMeteoHourlyDto? = null,
    val daily: OpenMeteoDailyDto? = null,
    @Json(name = "minutely_15") val minutely15: OpenMeteoMinutely15Dto? = null
)

data class OpenMeteoMinutely15Dto(
    val time: List<String> = emptyList(),
    val precipitation: List<Double?> = emptyList(),
    @Json(name = "weather_code") val weatherCode: List<Int?> = emptyList()
)

data class OpenMeteoCurrentDto(
    val time: String = "",
    @Json(name = "temperature_2m") val temperature2m: Double = 0.0,
    @Json(name = "apparent_temperature") val apparentTemperature: Double = 0.0,
    @Json(name = "relative_humidity_2m") val relativeHumidity2m: Int = 0,
    @Json(name = "dew_point_2m") val dewPoint2m: Double? = null,
    @Json(name = "surface_pressure") val surfacePressure: Double = 1013.0,
    @Json(name = "pressure_msl") val pressureMsl: Double = 1013.0,
    @Json(name = "wind_speed_10m") val windSpeed10m: Double = 0.0,
    @Json(name = "wind_gusts_10m") val windGusts10m: Double = 0.0,
    @Json(name = "wind_direction_10m") val windDirection10m: Int = 0,
    val precipitation: Double = 0.0,
    @Json(name = "cloud_cover") val cloudCover: Int = 0,
    @Json(name = "weather_code") val weatherCode: Int = 0,
    @Json(name = "is_day") val isDay: Int = 1
)

data class OpenMeteoHourlyDto(
    val time: List<String> = emptyList(),
    @Json(name = "temperature_2m") val temperature2m: List<Double?> = emptyList(),
    @Json(name = "apparent_temperature") val apparentTemperature: List<Double?> = emptyList(),
    @Json(name = "relative_humidity_2m") val relativeHumidity2m: List<Int?> = emptyList(),
    @Json(name = "dew_point_2m") val dewPoint2m: List<Double?> = emptyList(),
    @Json(name = "precipitation_probability") val precipitationProbability: List<Int?> = emptyList(),
    val precipitation: List<Double?> = emptyList(),
    @Json(name = "weather_code") val weatherCode: List<Int?> = emptyList(),
    @Json(name = "wind_speed_10m") val windSpeed10m: List<Double?> = emptyList(),
    @Json(name = "wind_gusts_10m") val windGusts10m: List<Double?> = emptyList(),
    @Json(name = "wind_direction_10m") val windDirection10m: List<Int?> = emptyList(),
    @Json(name = "pressure_msl") val pressureMsl: List<Double?> = emptyList(),
    @Json(name = "cloud_cover") val cloudCover: List<Int?> = emptyList(),
    val visibility: List<Double?> = emptyList(),
    @Json(name = "uv_index") val uvIndex: List<Double?> = emptyList(),
    @Json(name = "is_day") val isDay: List<Int?> = emptyList()
)

data class OpenMeteoDailyDto(
    val time: List<String> = emptyList(),
    @Json(name = "weather_code") val weatherCode: List<Int?> = emptyList(),
    @Json(name = "temperature_2m_max") val temperature2mMax: List<Double?> = emptyList(),
    @Json(name = "temperature_2m_min") val temperature2mMin: List<Double?> = emptyList(),
    @Json(name = "precipitation_sum") val precipitationSum: List<Double?> = emptyList(),
    @Json(name = "precipitation_probability_max") val precipitationProbabilityMax: List<Int?> = emptyList(),
    @Json(name = "wind_speed_10m_max") val windSpeed10mMax: List<Double?> = emptyList(),
    @Json(name = "wind_gusts_10m_max") val windGusts10mMax: List<Double?> = emptyList(),
    @Json(name = "uv_index_max") val uvIndexMax: List<Double?> = emptyList(),
    val sunrise: List<String?> = emptyList(),
    val sunset: List<String?> = emptyList()
)

data class OpenMeteoAirQualityResponse(
    val hourly: OpenMeteoAirQualityHourlyDto? = null
)

data class OpenMeteoAirQualityHourlyDto(
    val time: List<String> = emptyList(),
    @Json(name = "european_aqi") val europeanAqi: List<Int?> = emptyList(),
    @Json(name = "pm2_5") val pm25: List<Double?> = emptyList(),
    val pm10: List<Double?> = emptyList(),
    val ozone: List<Double?> = emptyList(),
    @Json(name = "nitrogen_dioxide") val nitrogenDioxide: List<Double?> = emptyList(),
    @Json(name = "sulphur_dioxide") val sulphurDioxide: List<Double?> = emptyList(),
    @Json(name = "birch_pollen") val birchPollen: List<Double?> = emptyList(),
    @Json(name = "grass_pollen") val grassPollen: List<Double?> = emptyList(),
    @Json(name = "alder_pollen") val alderPollen: List<Double?> = emptyList()
)

data class OpenMeteoGeocodingResponse(
    val results: List<OpenMeteoGeocodingItemDto>? = null
)

data class OpenMeteoGeocodingItemDto(
    val id: Long = 0L,
    val name: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val country: String? = null,
    val admin1: String? = null
)

data class OpenMeteoModelCompareResponse(
    val hourly: Map<String, List<Any?>>? = null
)
