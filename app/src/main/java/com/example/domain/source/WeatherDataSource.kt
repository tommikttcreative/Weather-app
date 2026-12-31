package com.example.domain.source

import com.example.domain.model.GeocodingResult
import com.example.domain.model.WeatherSnapshot

interface WeatherDataSource {
    val providerName: String
    val attributionText: String

    suspend fun fetchWeather(
        latitude: Double,
        longitude: Double,
        locationKey: String,
        locationName: String,
        regionName: String,
        languageCode: String = "cs"
    ): Result<WeatherSnapshot>

    suspend fun searchLocations(
        query: String,
        languageCode: String = "cs"
    ): Result<List<GeocodingResult>>
}
