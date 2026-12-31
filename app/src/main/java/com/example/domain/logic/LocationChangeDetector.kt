package com.example.domain.logic

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Determines whether a device position change warrants refreshing weather data,
 * preventing redundant API calls from GPS jitter or short walks.
 */
object LocationChangeDetector {
    private const val EARTH_RADIUS_KM = 6371.0
    const val DEFAULT_SIGNIFICANT_DISTANCE_KM = 3.0
    const val DEFAULT_MIN_REFRESH_INTERVAL_MS = 15 * 60 * 1000L

    fun haversineDistanceKm(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2.0).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2.0).pow(2)
        val c = 2.0 * asin(sqrt(a.coerceIn(0.0, 1.0)))
        return EARTH_RADIUS_KM * c
    }

    fun shouldRefreshForLocationChange(
        oldLat: Double,
        oldLon: Double,
        newLat: Double,
        newLon: Double,
        lastRefreshEpochMs: Long,
        nowEpochMs: Long,
        minDistanceKm: Double = DEFAULT_SIGNIFICANT_DISTANCE_KM,
        minIntervalMs: Long = DEFAULT_MIN_REFRESH_INTERVAL_MS
    ): Boolean {
        val distanceKm = haversineDistanceKm(oldLat, oldLon, newLat, newLon)
        val elapsedMs = (nowEpochMs - lastRefreshEpochMs).coerceAtLeast(0L)
        // Large jump (> 15 km) always refreshes immediately; smaller jump (> 3 km) respects debounce interval.
        return when {
            distanceKm >= 15.0 -> true
            distanceKm >= minDistanceKm && elapsedMs >= minIntervalMs -> true
            else -> false
        }
    }
}
