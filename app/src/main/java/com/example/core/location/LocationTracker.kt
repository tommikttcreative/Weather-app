package com.example.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

data class ResolvedDeviceLocation(
    val latitude: Double,
    val longitude: Double,
    val cityName: String,
    val regionName: String,
    val countryName: String
)

/**
 * Battery-conscious hybrid location provider:
 * - Prefers Last Known Location
 * - Falls back to single-shot BALANCED_POWER_ACCURACY fix (never continuous GPS polling)
 * - No ACCESS_BACKGROUND_LOCATION required
 */
class LocationTracker(private val context: Context) {

    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    fun hasLocationPermission(): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(
        forceFreshFix: Boolean = false,
        languageCode: String = "cs"
    ): ResolvedDeviceLocation? {
        if (!hasLocationPermission()) return null

        val lastKnown = if (!forceFreshFix) {
            withTimeoutOrNull(3_000L) {
                suspendCancellableCoroutine<android.location.Location?> { cont ->
                    try {
                        fusedClient.lastLocation
                            .addOnSuccessListener { loc ->
                                if (cont.isActive) cont.resume(loc)
                            }
                            .addOnFailureListener {
                                if (cont.isActive) cont.resume(null)
                            }
                            .addOnCanceledListener {
                                if (cont.isActive) cont.resume(null)
                            }
                    } catch (_: SecurityException) {
                        if (cont.isActive) cont.resume(null)
                    } catch (_: Exception) {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        } else null

        val chosen = if (lastKnown != null && isRecentEnough(lastKnown.time)) {
            lastKnown
        } else {
            val cts = CancellationTokenSource()
            withTimeoutOrNull(8_000L) {
                suspendCancellableCoroutine<android.location.Location?> { cont ->
                    cont.invokeOnCancellation { cts.cancel() }
                    try {
                        fusedClient.getCurrentLocation(
                            Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                            cts.token
                        )
                            .addOnSuccessListener { loc ->
                                if (cont.isActive) cont.resume(loc ?: lastKnown)
                            }
                            .addOnFailureListener {
                                if (cont.isActive) cont.resume(lastKnown)
                            }
                            .addOnCanceledListener {
                                if (cont.isActive) cont.resume(lastKnown)
                            }
                    } catch (_: SecurityException) {
                        if (cont.isActive) cont.resume(lastKnown)
                    } catch (_: Exception) {
                        if (cont.isActive) cont.resume(lastKnown)
                    }
                }
            } ?: lastKnown
        } ?: return null

        if (!chosen.latitude.isFinite() || !chosen.longitude.isFinite()) return null
        val (city, region, country) = reverseGeocode(chosen.latitude, chosen.longitude, languageCode)
        return ResolvedDeviceLocation(
            latitude = chosen.latitude,
            longitude = chosen.longitude,
            cityName = city,
            regionName = region,
            countryName = country
        )
    }

    private fun isRecentEnough(locationTimeMs: Long): Boolean {
        val ageMs = System.currentTimeMillis() - locationTimeMs
        return ageMs in 0..(20 * 60 * 1000L)
    }

    private suspend fun reverseGeocode(
        lat: Double,
        lon: Double,
        languageCode: String
    ): Triple<String, String, String> = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) {
            return@withContext Triple(formatFallbackCoords(lat, lon), "", "")
        }
        val locale = if (languageCode == "en") Locale.ENGLISH else Locale.forLanguageTag("cs-CZ")
        try {
            val geocoder = Geocoder(context, locale)
            val address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(4_000L) {
                    suspendCancellableCoroutine<android.location.Address?> { cont ->
                        try {
                            geocoder.getFromLocation(
                                lat,
                                lon,
                                1,
                                object : Geocoder.GeocodeListener {
                                    override fun onGeocode(addresses: MutableList<android.location.Address>) {
                                        if (cont.isActive) cont.resume(addresses.firstOrNull())
                                    }

                                    override fun onError(errorMessage: String?) {
                                        if (cont.isActive) cont.resume(null)
                                    }
                                }
                            )
                        } catch (_: Exception) {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
            }
            val city = address?.locality
                ?: address?.subAdminArea
                ?: address?.adminArea
                ?: formatFallbackCoords(lat, lon)
            val region = address?.adminArea.orEmpty()
            val country = address?.countryName.orEmpty()
            Triple(city, region, country)
        } catch (_: Exception) {
            Triple(formatFallbackCoords(lat, lon), "", "")
        }
    }

    private fun formatFallbackCoords(lat: Double, lon: Double): String =
        String.format(Locale.US, "%.2f°, %.2f°", lat, lon)
}
