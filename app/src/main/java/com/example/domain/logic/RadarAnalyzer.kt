package com.example.domain.logic

import com.example.domain.model.RadarLocalInsight
import com.example.domain.model.RainIntensity
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Sampled cell from a real RainViewer Universal Blue PNG tile around the user's location.
 */
data class RadarSampleCell(
    val dxKm: Double, // positive = East
    val dyKm: Double, // positive = South (screen/mercator y)
    val intensity: RainIntensity
)

/**
 * Derives honest, human-readable Czech/English precipitation insights strictly from real
 * sampled radar cells (previous frame vs latest frame). Never fabricates fake rain or ETAs.
 */
object RadarAnalyzer {

    /**
     * Classifies a pixel ARGB value from RainViewer's Universal Blue scheme (color=2).
     */
    fun classifyUniversalBluePixel(argb: Int): RainIntensity {
        val alpha = (argb ushr 24) and 0xFF
        if (alpha < 45) return RainIntensity.NONE
        val r = (argb ushr 16) and 0xFF
        val g = (argb ushr 8) and 0xFF
        val b = argb and 0xFF
        return when {
            // Strong yellow/orange/red/magenta cores or very bright intense pixels
            r >= 170 && g < 180 -> RainIntensity.HEAVY
            r >= 200 && g >= 160 && b < 110 -> RainIntensity.HEAVY
            // Medium cyan/teal/bright blue echoes
            (g >= 145 && b >= 190) || alpha >= 195 -> RainIntensity.MODERATE
            // Light blue translucent echoes
            else -> RainIntensity.LIGHT
        }
    }

    fun analyzeSamples(
        latestSamples: List<RadarSampleCell>,
        previousSamples: List<RadarSampleCell>,
        intervalMinutes: Int = 10
    ): RadarLocalInsight {
        val wetLatest = latestSamples.filter { it.intensity != RainIntensity.NONE }
        if (wetLatest.isEmpty()) {
            return RadarLocalInsight(
                isRainingNow = false,
                nearestIntensity = RainIntensity.NONE,
                nearestDirectionCs = null,
                nearestDirectionEn = null,
                distanceKmEstimate = null,
                approachTrendCs = "V tvém okolí podle posledního radarového snímku neprší.",
                approachTrendEn = "No precipitation detected near you in the latest radar frame.",
                etaMinutesEstimate = null,
                confidenceLabelCs = "Odvozeno z posledních radarových snímků",
                confidenceLabelEn = "Derived from latest radar frames",
                derivedFromRealRadar = true
            )
        }

        val immediate = wetLatest.filter { hypot(it.dxKm, it.dyKm) <= 12.0 }
        val maxImmediate = immediate.maxByOrNull { it.intensity.ordinal }?.intensity
        val nearest = wetLatest.minByOrNull { hypot(it.dxKm, it.dyKm) }
            ?: return RadarLocalInsight(
                isRainingNow = false,
                nearestIntensity = RainIntensity.NONE,
                nearestDirectionCs = null,
                nearestDirectionEn = null,
                distanceKmEstimate = null,
                approachTrendCs = "V tvém okolí podle posledního radarového snímku neprší.",
                approachTrendEn = "No precipitation detected near you in the latest radar frame.",
                etaMinutesEstimate = null,
                confidenceLabelCs = "Odvozeno z posledních radarových snímků",
                confidenceLabelEn = "Derived from latest radar frames",
                derivedFromRealRadar = true
            )
        val nearestDist = hypot(nearest.dxKm, nearest.dyKm)
        val (dirCs, dirEn) = bearingLabel(nearest.dxKm, nearest.dyKm)

        if (maxImmediate != null && maxImmediate != RainIntensity.NONE) {
            return RadarLocalInsight(
                isRainingNow = true,
                nearestIntensity = maxImmediate,
                nearestDirectionCs = dirCs,
                nearestDirectionEn = dirEn,
                distanceKmEstimate = 0,
                approachTrendCs = "V tvé oblasti radar právě zachycuje ${maxImmediate.labelCs.lowercase()}.",
                approachTrendEn = "Radar currently detects ${maxImmediate.labelEn.lowercase()} in your area.",
                etaMinutesEstimate = 0,
                confidenceLabelCs = "Aktuální radarové pozorování",
                confidenceLabelEn = "Current radar observation",
                derivedFromRealRadar = true
            )
        }

        // Compare nearest wet cell distance between previous and latest frame to detect approach honestly
        val wetPrev = previousSamples.filter { it.intensity != RainIntensity.NONE }
        val prevNearestDist = wetPrev.minOfOrNull { hypot(it.dxKm, it.dyKm) }
        val deltaKm = if (prevNearestDist != null) prevNearestDist - nearestDist else null // positive = moving closer

        return if (deltaKm != null && deltaKm >= 4.0 && intervalMinutes > 0 && nearestDist <= 90.0) {
            val speedKmPerMin = deltaKm / intervalMinutes.toDouble()
            val etaMin = (nearestDist / speedKmPerMin).roundToInt().coerceIn(5, 120)
            RadarLocalInsight(
                isRainingNow = false,
                nearestIntensity = nearest.intensity,
                nearestDirectionCs = dirCs,
                nearestDirectionEn = dirEn,
                distanceKmEstimate = nearestDist.roundToInt(),
                approachTrendCs = "${nearest.intensity.labelCs} se nachází $dirCs od tebe (${nearestDist.roundToInt()} km) a podle posledních snímků se přibližuje.",
                approachTrendEn = "${nearest.intensity.labelEn} is $dirEn of you (${nearestDist.roundToInt()} km) and approaching.",
                etaMinutesEstimate = etaMin,
                confidenceLabelCs = "Orientační odhad ze 2 posledních snímků",
                confidenceLabelEn = "Rough estimate from last 2 radar frames",
                derivedFromRealRadar = true
            )
        } else {
            RadarLocalInsight(
                isRainingNow = false,
                nearestIntensity = nearest.intensity,
                nearestDirectionCs = dirCs,
                nearestDirectionEn = dirEn,
                distanceKmEstimate = nearestDist.roundToInt(),
                approachTrendCs = "${nearest.intensity.labelCs} se nachází $dirCs od tebe (cca ${nearestDist.roundToInt()} km). Směr pohybu nelze z těchto snímků spolehlivě určit.",
                approachTrendEn = "${nearest.intensity.labelEn} is $dirEn of you (~${nearestDist.roundToInt()} km). Movement cannot be reliably determined.",
                etaMinutesEstimate = null,
                confidenceLabelCs = "Nejistý směr – sleduj hodinovou předpověď",
                confidenceLabelEn = "Uncertain path – check hourly forecast",
                derivedFromRealRadar = true
            )
        }
    }

    private fun bearingLabel(dxEastKm: Double, dySouthKm: Double): Pair<String, String> {
        // Angle clockwise from North (dy negative is North)
        val angleDeg = ((Math.toDegrees(atan2(dxEastKm, -dySouthKm)) + 360.0) % 360.0)
        return when (((angleDeg + 22.5) / 45.0).toInt() % 8) {
            0 -> "severně" to "north"
            1 -> "severovýchodně" to "northeast"
            2 -> "východně" to "east"
            3 -> "jihovýchodně" to "southeast"
            4 -> "jižně" to "south"
            5 -> "jihozápadně" to "southwest"
            6 -> "západně" to "west"
            else -> "severozápadně" to "northwest"
        }
    }
}
