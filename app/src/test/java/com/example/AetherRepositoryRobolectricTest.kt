package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.database.AetherDatabase
import com.example.data.repository.LocationRepository
import com.example.data.repository.WeatherRepository
import com.example.domain.model.CurrentWeather
import com.example.domain.model.GeocodingResult
import com.example.domain.model.Minutely15Forecast
import com.example.domain.model.WeatherSnapshot
import com.example.domain.source.WeatherDataSource
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AetherRepositoryRobolectricTest {

    private lateinit var db: AetherDatabase
    private lateinit var moshi: Moshi

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AetherDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `repository caches weather and serves cached data offline when API fails`() = runTest {
        var shouldFail = false
        var fetchCalls = 0
        val fakeSource = object : WeatherDataSource {
            override val providerName = "FakeTest"
            override val attributionText = "Test"
            override suspend fun fetchWeather(
                latitude: Double,
                longitude: Double,
                locationKey: String,
                locationName: String,
                regionName: String,
                languageCode: String
            ): Result<WeatherSnapshot> {
                fetchCalls++
                if (shouldFail) return Result.failure(RuntimeException("No internet"))
                return Result.success(
                    WeatherSnapshot(
                        locationKey = locationKey,
                        locationName = locationName,
                        regionName = regionName,
                        latitude = latitude,
                        longitude = longitude,
                        timezone = "Europe/Prague",
                        current = CurrentWeather(
                            temperatureC = 11.5,
                            feelsLikeC = 10.0,
                            humidityPercent = 72,
                            dewPointC = 6.5,
                            surfacePressureHpa = 1002.0,
                            seaLevelPressureHpa = 1018.0,
                            windSpeedKmh = 14.0,
                            windGustsKmh = 26.0,
                            windDirectionDeg = 180,
                            precipitationMm = 0.0,
                            cloudCoverPercent = 40,
                            visibilityMeters = 12_000.0,
                            uvIndex = 2.5,
                            wmoCode = 2,
                            isDay = true,
                            observedTimeIso = "2026-12-31T12:00"
                        ),
                        hourly = emptyList(),
                        daily = emptyList(),
                        airQuality = null,
                        modelComparison = emptyList(),
                        fetchedAtEpochMs = System.currentTimeMillis(),
                        minutely15 = listOf(
                            Minutely15Forecast(
                                timeIso = "2026-12-31T12:15",
                                precipitationMm = 0.4,
                                wmoCode = 61
                            )
                        )
                    )
                )
            }

            override suspend fun searchLocations(query: String, languageCode: String): Result<List<GeocodingResult>> =
                Result.success(emptyList())
        }

        val repo = WeatherRepository(db.weatherCacheDao(), fakeSource, moshi)

        // First fetch hits network and stores in Room
        val first = repo.refreshWeather(50.08, 14.44, "loc_prague", "Praha", "CZ", maxCacheAgeMinutes = 30)
        assertTrue(first.isSuccess)
        assertEquals(1, fetchCalls)

        // Second fetch within TTL serves directly from Room without redundant network call
        val second = repo.refreshWeather(50.08, 14.44, "loc_prague", "Praha", "CZ", maxCacheAgeMinutes = 30)
        assertTrue(second.isSuccess)
        assertEquals(1, fetchCalls)

        // Force refresh fails offline -> cached data MUST remain intact
        shouldFail = true
        val offlineRefresh = repo.refreshWeather(50.08, 14.44, "loc_prague", "Praha", "CZ", maxCacheAgeMinutes = 0, forceNetwork = true)
        assertTrue(offlineRefresh.isFailure)

        val preservedCache = repo.getCached("loc_prague")
        assertNotNull(preservedCache)
        assertEquals("Praha", preservedCache!!.locationName)
        assertEquals(11.5, preservedCache.current.temperatureC, 0.01)
        assertEquals(1, preservedCache.minutely15.size)
        assertEquals(0.4, preservedCache.minutely15.first().precipitationMm, 0.001)
        assertTrue(preservedCache.isFromCache)
    }

    @Test
    fun `location repository supports reordering default selection and precip summary`() = runTest {
        val locRepo = LocationRepository(db.savedLocationDao())
        val prague = locRepo.addFavorite(
            GeocodingResult("Praha", "Hlavní město Praha", "Česko", 50.08, 14.44)
        )
        val brno = locRepo.addFavorite(
            GeocodingResult("Brno", "Jihomoravský kraj", "Česko", 49.20, 16.61)
        )

        locRepo.updateWeatherSummary(brno.locationKey, 9.0, 61, true, 80, 1_700_000_000L)
        locRepo.moveFavorite(brno.locationKey, moveUp = true)
        locRepo.setDefaultLocation(brno.locationKey)

        val all = locRepo.getAll()
        assertEquals(2, all.size)
        assertEquals(brno.locationKey, all.first().locationKey)
        assertTrue(all.first().isDefault)
        assertEquals(80, all.first().cachedPrecipProb)
        assertEquals(prague.locationKey, all[1].locationKey)
        assertEquals(false, all[1].isDefault)
    }

    @Test
    fun `app name matches AETHER Weather`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("AETHER Weather", context.getString(R.string.app_name))
    }
}
