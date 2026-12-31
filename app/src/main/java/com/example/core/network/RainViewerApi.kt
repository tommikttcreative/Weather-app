package com.example.core.network

import retrofit2.http.GET

data class RainViewerMapsResponse(
    val version: String = "2.0",
    val generated: Long = 0L,
    val host: String = "https://tilecache.rainviewer.com",
    val radar: RainViewerRadarBlock? = null
)

data class RainViewerRadarBlock(
    val past: List<RainViewerFrameDto> = emptyList(),
    val nowcast: List<RainViewerFrameDto>? = null
)

data class RainViewerFrameDto(
    val time: Long = 0L,
    val path: String = ""
)

interface RainViewerApi {
    @GET("public/weather-maps.json")
    suspend fun getWeatherMaps(): RainViewerMapsResponse
}
