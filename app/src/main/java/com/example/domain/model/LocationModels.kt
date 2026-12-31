package com.example.domain.model

data class SavedLocation(
    val locationKey: String,
    val name: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val isCurrentAuto: Boolean = false,
    val sortOrder: Int = 0,
    val lastUpdatedEpochMs: Long = 0L,
    val cachedTempC: Double? = null,
    val cachedWmoCode: Int? = null,
    val cachedIsDay: Boolean = true,
    val cachedPrecipProb: Int? = null,
    val isDefault: Boolean = false
)

data class GeocodingResult(
    val name: String,
    val admin1: String,
    val country: String,
    val latitude: Double,
    val longitude: Double
) {
    val locationKey: String
        get() = formatLocationKey(latitude, longitude)

    val displayRegion: String
        get() = listOf(admin1, country).filter { it.isNotBlank() }.joinToString(", ")
}

fun formatLocationKey(latitude: Double, longitude: Double): String {
    val latRounded = kotlin.math.round(latitude * 100.0) / 100.0
    val lonRounded = kotlin.math.round(longitude * 100.0) / 100.0
    return "loc_${latRounded}_${lonRounded}"
}
