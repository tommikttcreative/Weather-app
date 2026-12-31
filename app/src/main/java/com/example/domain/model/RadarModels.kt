package com.example.domain.model

enum class RadarLayer(val labelCs: String, val labelEn: String, val isSupportedByRainViewer: Boolean) {
    RAIN("Déšť", "Rain", true),
    SNOW("Sníh", "Snow", false),
    STORMS("Bouřky", "Storms", false)
}

enum class RainIntensity(val labelCs: String, val labelEn: String, val symbol: String) {
    NONE("Bez deště", "No rain", "○"),
    LIGHT("Slabý déšť", "Light rain", "◔"),
    MODERATE("Střední déšť", "Moderate rain", "◑"),
    HEAVY("Silný déšť", "Heavy rain", "●")
}

data class RadarFrame(
    val epochSeconds: Long,
    val path: String,
    val isForecast: Boolean = false
)

data class RadarTimeline(
    val host: String,
    val generatedEpochSeconds: Long,
    val pastFrames: List<RadarFrame>,
    val forecastFrames: List<RadarFrame> = emptyList(),
    val attribution: String = "RainViewer API",
    val fetchedAtEpochMs: Long = System.currentTimeMillis()
) {
    val allFrames: List<RadarFrame>
        get() = pastFrames + forecastFrames

    fun ageMinutes(nowEpochMs: Long = System.currentTimeMillis()): Long {
        val newestEpochMs = (pastFrames.lastOrNull()?.epochSeconds ?: generatedEpochSeconds) * 1000L
        return ((nowEpochMs - newestEpochMs).coerceAtLeast(0L)) / 60_000L
    }
}

data class RadarLocalInsight(
    val isRainingNow: Boolean,
    val nearestIntensity: RainIntensity,
    val nearestDirectionCs: String?,
    val nearestDirectionEn: String?,
    val distanceKmEstimate: Int?,
    val approachTrendCs: String,
    val approachTrendEn: String,
    val etaMinutesEstimate: Int?,
    val confidenceLabelCs: String,
    val confidenceLabelEn: String,
    val derivedFromRealRadar: Boolean
)

sealed interface RadarUiDataState {
    data object Loading : RadarUiDataState
    data class Available(
        val timeline: RadarTimeline,
        val currentInsight: RadarLocalInsight? = null
    ) : RadarUiDataState
    data class Unavailable(
        val reasonCs: String,
        val reasonEn: String
    ) : RadarUiDataState
}
