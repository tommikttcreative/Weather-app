package com.example.data.repository

import com.example.core.network.OpenMeteoAirQualityApi
import com.example.core.network.OpenMeteoForecastApi
import com.example.core.network.OpenMeteoGeocodingApi
import com.example.domain.model.AirQualitySnapshot
import com.example.domain.model.CurrentWeather
import com.example.domain.model.DailyForecast
import com.example.domain.model.GeocodingResult
import com.example.domain.model.HourlyForecast
import com.example.domain.model.ModelComparisonPoint
import com.example.domain.model.WeatherSnapshot
import com.example.domain.source.WeatherDataSource
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class OpenMeteoWeatherDataSource(
    private val forecastApi: OpenMeteoForecastApi,
    private val airQualityApi: OpenMeteoAirQualityApi,
    private val geocodingApi: OpenMeteoGeocodingApi
) : WeatherDataSource {

    override val providerName: String = "Open-Meteo"
    override val attributionText: String = "Weather & Air Quality data by Open-Meteo.com (CC BY 4.0) & CAMS"

    override suspend fun fetchWeather(
        latitude: Double,
        longitude: Double,
        locationKey: String,
        locationName: String,
        regionName: String,
        languageCode: String
    ): Result<WeatherSnapshot> = runCatching {
        coroutineScope {
            val forecastDeferred = async {
                forecastApi.getForecast(latitude = latitude, longitude = longitude)
            }
            val airQualityDeferred = async {
                withTimeoutOrNull(4_000L) {
                    runCatching { airQualityApi.getAirQuality(latitude = latitude, longitude = longitude) }.getOrNull()
                }
            }
            val modelsDeferred = async {
                withTimeoutOrNull(4_000L) {
                    runCatching { forecastApi.getModelComparison(latitude = latitude, longitude = longitude) }.getOrNull()
                }
            }

            val forecast = forecastDeferred.await()
            val curDto = forecast.current ?: error("Open-Meteo returned empty current block")
            val tz = forecast.timezone.ifBlank { "Europe/Prague" }
            val currentHourPrefix = curDto.time.take(13) // "2026-12-31T14"

            val hourlyDto = forecast.hourly
            val hourlyTimes = hourlyDto?.time.orEmpty()
            val startIdx = hourlyTimes.indexOfFirst { it.startsWith(currentHourPrefix) }.coerceAtLeast(0)
            val endIdx = (startIdx + 168).coerceAtMost(hourlyTimes.size)
            val isoParser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US).apply {
                timeZone = runCatching { TimeZone.getTimeZone(tz) }.getOrDefault(TimeZone.getDefault())
            }

            val hourlyList = (startIdx until endIdx).map { i ->
                val timeStr = hourlyTimes[i]
                val epochSec = runCatching { (isoParser.parse(timeStr)?.time ?: 0L) / 1000L }.getOrDefault(0L)
                HourlyForecast(
                    timeIso = timeStr,
                    epochSeconds = epochSec,
                    temperatureC = hourlyDto?.temperature2m?.getOrNull(i) ?: 0.0,
                    feelsLikeC = hourlyDto?.apparentTemperature?.getOrNull(i) ?: 0.0,
                    precipitationProbPercent = hourlyDto?.precipitationProbability?.getOrNull(i) ?: 0,
                    precipitationMm = hourlyDto?.precipitation?.getOrNull(i) ?: 0.0,
                    windSpeedKmh = hourlyDto?.windSpeed10m?.getOrNull(i) ?: 0.0,
                    windGustsKmh = hourlyDto?.windGusts10m?.getOrNull(i) ?: 0.0,
                    windDirectionDeg = hourlyDto?.windDirection10m?.getOrNull(i) ?: 0,
                    uvIndex = hourlyDto?.uvIndex?.getOrNull(i) ?: 0.0,
                    humidityPercent = hourlyDto?.relativeHumidity2m?.getOrNull(i) ?: 0,
                    pressureHpa = hourlyDto?.pressureMsl?.getOrNull(i) ?: 1013.0,
                    cloudCoverPercent = hourlyDto?.cloudCover?.getOrNull(i) ?: 0,
                    wmoCode = hourlyDto?.weatherCode?.getOrNull(i) ?: 0,
                    isDay = (hourlyDto?.isDay?.getOrNull(i) ?: 1) == 1
                )
            }

            val currentVisibility = hourlyDto?.visibility?.getOrNull(startIdx) ?: 10_000.0
            val currentUv = hourlyDto?.uvIndex?.getOrNull(startIdx) ?: 0.0
            val currentDewPoint = curDto.dewPoint2m ?: hourlyDto?.dewPoint2m?.getOrNull(startIdx) ?: 0.0

            val currentWeather = CurrentWeather(
                temperatureC = curDto.temperature2m,
                feelsLikeC = curDto.apparentTemperature,
                humidityPercent = curDto.relativeHumidity2m,
                dewPointC = currentDewPoint,
                surfacePressureHpa = curDto.surfacePressure,
                seaLevelPressureHpa = curDto.pressureMsl,
                windSpeedKmh = curDto.windSpeed10m,
                windGustsKmh = curDto.windGusts10m,
                windDirectionDeg = curDto.windDirection10m,
                precipitationMm = curDto.precipitation,
                cloudCoverPercent = curDto.cloudCover,
                visibilityMeters = currentVisibility,
                uvIndex = currentUv,
                wmoCode = curDto.weatherCode,
                isDay = curDto.isDay == 1,
                observedTimeIso = curDto.time
            )

            val dailyDto = forecast.daily
            val dailyList = dailyDto?.time.orEmpty().mapIndexed { i, dateStr ->
                DailyForecast(
                    dateIso = dateStr,
                    tempMaxC = dailyDto?.temperature2mMax?.getOrNull(i) ?: 0.0,
                    tempMinC = dailyDto?.temperature2mMin?.getOrNull(i) ?: 0.0,
                    precipitationSumMm = dailyDto?.precipitationSum?.getOrNull(i) ?: 0.0,
                    precipitationProbMaxPercent = dailyDto?.precipitationProbabilityMax?.getOrNull(i) ?: 0,
                    windSpeedMaxKmh = dailyDto?.windSpeed10mMax?.getOrNull(i) ?: 0.0,
                    windGustsMaxKmh = dailyDto?.windGusts10mMax?.getOrNull(i) ?: 0.0,
                    uvIndexMax = dailyDto?.uvIndexMax?.getOrNull(i) ?: 0.0,
                    sunriseIso = dailyDto?.sunrise?.getOrNull(i).orEmpty(),
                    sunsetIso = dailyDto?.sunset?.getOrNull(i).orEmpty(),
                    wmoCode = dailyDto?.weatherCode?.getOrNull(i) ?: 0
                )
            }

            val aqDto = airQualityDeferred.await()?.hourly
            val aqIdx = aqDto?.time?.indexOfFirst { it.startsWith(currentHourPrefix) }?.coerceAtLeast(0) ?: 0
            val airQuality = aqDto?.let {
                AirQualitySnapshot(
                    europeanAqi = it.europeanAqi.getOrNull(aqIdx) ?: 0,
                    pm25 = it.pm25.getOrNull(aqIdx) ?: 0.0,
                    pm10 = it.pm10.getOrNull(aqIdx) ?: 0.0,
                    ozone = it.ozone.getOrNull(aqIdx) ?: 0.0,
                    nitrogenDioxide = it.nitrogenDioxide.getOrNull(aqIdx) ?: 0.0,
                    sulphurDioxide = it.sulphurDioxide.getOrNull(aqIdx) ?: 0.0,
                    birchPollen = it.birchPollen.getOrNull(aqIdx),
                    grassPollen = it.grassPollen.getOrNull(aqIdx),
                    alderPollen = it.alderPollen.getOrNull(aqIdx)
                )
            }

            val modelMap = modelsDeferred.await()?.hourly.orEmpty()
            val modelComparison = parseModelComparison(modelMap)

            val minutelyDto = forecast.minutely15
            val minutelyList = minutelyDto?.time.orEmpty().mapIndexed { idx, timeStr ->
                com.example.domain.model.Minutely15Forecast(
                    timeIso = timeStr,
                    precipitationMm = minutelyDto?.precipitation?.getOrNull(idx) ?: 0.0,
                    wmoCode = minutelyDto?.weatherCode?.getOrNull(idx) ?: 0
                )
            }

            WeatherSnapshot(
                locationKey = locationKey,
                locationName = locationName,
                regionName = regionName,
                latitude = latitude,
                longitude = longitude,
                timezone = tz,
                current = currentWeather,
                hourly = hourlyList,
                daily = dailyList,
                airQuality = airQuality,
                modelComparison = modelComparison,
                fetchedAtEpochMs = System.currentTimeMillis(),
                dataSourceName = providerName,
                isFromCache = false,
                minutely15 = minutelyList
            )
        }
    }

    override suspend fun searchLocations(
        query: String,
        languageCode: String
    ): Result<List<GeocodingResult>> = runCatching {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@runCatching emptyList()
        val resp = geocodingApi.searchCity(query = trimmed, language = languageCode)
        resp.results.orEmpty().map { item ->
            GeocodingResult(
                name = item.name,
                admin1 = item.admin1.orEmpty(),
                country = item.country.orEmpty(),
                latitude = item.latitude,
                longitude = item.longitude
            )
        }
    }

    private fun parseModelComparison(hourly: Map<String, List<Any?>>): List<ModelComparisonPoint> {
        val specs = listOf(
            Triple("ecmwf_ifs025", "ECMWF IFS", "Evropské centrum"),
            Triple("icon_seamless", "DWD ICON", "Německá meteo služba"),
            Triple("gfs_seamless", "NOAA GFS", "Globální model USA")
        )
        return specs.mapNotNull { (key, display, provider) ->
            val temps = hourly["temperature_2m_$key"]?.take(24)?.mapNotNull { (it as? Number)?.toDouble() }.orEmpty()
            val precips = hourly["precipitation_$key"]?.take(24)?.mapNotNull { (it as? Number)?.toDouble() }.orEmpty()
            val winds = hourly["wind_speed_10m_$key"]?.take(24)?.mapNotNull { (it as? Number)?.toDouble() }.orEmpty()
            if (temps.isEmpty()) return@mapNotNull null
            ModelComparisonPoint(
                modelName = display,
                provider = provider,
                next24hMaxC = temps.maxOrNull() ?: 0.0,
                next24hMinC = temps.minOrNull() ?: 0.0,
                next24hPrecipMm = precips.sum(),
                maxWindKmh = winds.maxOrNull() ?: 0.0
            )
        }
    }
}
