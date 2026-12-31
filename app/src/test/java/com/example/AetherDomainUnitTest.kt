package com.example

import com.example.domain.logic.AlertEngine
import com.example.domain.logic.LocationChangeDetector
import com.example.domain.logic.RadarAnalyzer
import com.example.domain.logic.RadarSampleCell
import com.example.domain.logic.WeatherFormatter
import com.example.domain.model.AlertConditionType
import com.example.domain.model.AlertNotificationMode
import com.example.domain.model.AlertRule
import com.example.domain.model.AppLanguage
import com.example.domain.model.CurrentWeather
import com.example.domain.model.HourlyForecast
import com.example.domain.model.PressureUnit
import com.example.domain.model.RainIntensity
import com.example.domain.model.TemperatureUnit
import com.example.domain.model.TimeFormat
import com.example.domain.model.UserSettings
import com.example.domain.model.WeatherCategory
import com.example.domain.model.WeatherCondition
import com.example.domain.model.WeatherSnapshot
import com.example.domain.model.WindUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AetherDomainUnitTest {

    private fun sampleSnapshot(
        tempC: Double = 14.0,
        gustKmh: Double = 28.0,
        rainProb: Int = 20,
        precipMm: Double = 0.0,
        uv: Double = 3.0,
        wmo: Int = 2,
        nextTemps: List<Double> = listOf(14.0, 13.0, 12.0, 11.0, 10.0, 9.0)
    ): WeatherSnapshot {
        val hourly = nextTemps.mapIndexed { idx, t ->
            HourlyForecast(
                timeIso = "2026-12-31T${(10 + idx).toString().padStart(2, '0')}:00",
                epochSeconds = 1_767_175_200L + idx * 3600L,
                temperatureC = t,
                feelsLikeC = t - 1.0,
                precipitationProbPercent = rainProb,
                precipitationMm = precipMm,
                windSpeedKmh = 18.0,
                windGustsKmh = gustKmh,
                windDirectionDeg = 270,
                uvIndex = uv,
                humidityPercent = 68,
                pressureHpa = 1015.0,
                cloudCoverPercent = 50,
                wmoCode = wmo,
                isDay = true
            )
        }
        return WeatherSnapshot(
            locationKey = "loc_50.08_14.44",
            locationName = "Praha",
            regionName = "Hlavní město Praha",
            latitude = 50.0755,
            longitude = 14.4378,
            timezone = "Europe/Prague",
            current = CurrentWeather(
                temperatureC = tempC,
                feelsLikeC = tempC - 1.5,
                humidityPercent = 68,
                dewPointC = 8.0,
                surfacePressureHpa = 995.0,
                seaLevelPressureHpa = 1015.0,
                windSpeedKmh = 18.0,
                windGustsKmh = gustKmh,
                windDirectionDeg = 270,
                precipitationMm = precipMm,
                cloudCoverPercent = 50,
                visibilityMeters = 10_000.0,
                uvIndex = uv,
                wmoCode = wmo,
                isDay = true,
                observedTimeIso = "2026-12-31T10:00"
            ),
            hourly = hourly,
            daily = emptyList(),
            airQuality = null,
            modelComparison = emptyList(),
            fetchedAtEpochMs = 1_000_000L
        )
    }

    @Test
    fun `temperature wind pressure conversions match expected values`() {
        assertEquals(32.0, WeatherFormatter.convertTemperature(0.0, TemperatureUnit.FAHRENHEIT), 0.01)
        assertEquals(10.0, WeatherFormatter.convertWind(36.0, WindUnit.MS), 0.01)
        assertEquals(760.0, WeatherFormatter.convertPressure(1013.25, PressureUnit.MMHG), 0.5)
        assertEquals("2:30 PM", WeatherFormatter.formatIsoHour("2026-12-31T14:30", TimeFormat.H12))
        assertEquals("14:30", WeatherFormatter.formatIsoHour("2026-12-31T14:30", TimeFormat.H24))
    }

    @Test
    fun `wmo mapping covers key Czech conditions`() {
        assertEquals(WeatherCategory.CLEAR, WeatherCondition.fromWmoCode(0, true).category)
        assertEquals("Jasná noc", WeatherCondition.fromWmoCode(0, false).label(AppLanguage.CS))
        assertEquals(WeatherCategory.THUNDERSTORM, WeatherCondition.fromWmoCode(95, true).category)
        assertEquals(WeatherCategory.SNOW, WeatherCondition.fromWmoCode(73, true).category)
    }

    @Test
    fun `alert engine triggers rain and suppresses duplicates during cooldown`() {
        val snap = sampleSnapshot(rainProb = 75)
        val rule = AlertRule(
            id = 1L,
            name = "Déšť 60 %",
            conditionType = AlertConditionType.RAIN_PROBABILITY,
            threshold = 60.0,
            locationKey = "all",
            locationName = "Všechny",
            enabled = true,
            cooldownMinutes = 180
        )
        val settings = UserSettings(quietHoursEnabled = false)
        val firstRun = AlertEngine.evaluateRules(listOf(rule), snap, settings, nowEpochMs = 10_000_000L, currentHourOfDay = 12)
        assertEquals(1, firstRun.size)
        assertTrue(firstRun.first().shouldNotify)

        // Second run 30 minutes later must be suppressed by cooldown
        val updatedRule = firstRun.first().rule
        val secondRun = AlertEngine.evaluateRules(
            listOf(updatedRule),
            snap,
            settings,
            nowEpochMs = 10_000_000L + 30 * 60_000L,
            currentHourOfDay = 12
        )
        assertTrue(secondRun.isEmpty())
    }

    @Test
    fun `alert engine respects quiet hours for notification delivery`() {
        val snap = sampleSnapshot(gustKmh = 62.0)
        val rule = AlertRule(
            id = 2L,
            name = "Nárazy větru",
            conditionType = AlertConditionType.WIND_GUSTS,
            threshold = 50.0,
            locationKey = "all",
            locationName = "Všechny",
            respectQuietHours = true,
            notificationMode = AlertNotificationMode.NOTIFICATION
        )
        val settings = UserSettings(quietHoursEnabled = true, quietHoursStartHour = 22, quietHoursEndHour = 7)
        val res = AlertEngine.evaluateRules(listOf(rule), snap, settings, nowEpochMs = 5_000_000L, currentHourOfDay = 23)
        assertEquals(1, res.size)
        assertFalse(res.first().shouldNotify)
    }

    @Test
    fun `location change detector prevents redundant refreshes on small jitter`() {
        // ~0.2 km jitter inside Prague
        assertFalse(
            LocationChangeDetector.shouldRefreshForLocationChange(
                50.0755, 14.4378,
                50.0770, 14.4385,
                lastRefreshEpochMs = 100_000L,
                nowEpochMs = 120_000L
            )
        )
        // Prague -> Brno (~186 km) always refreshes immediately
        assertTrue(
            LocationChangeDetector.shouldRefreshForLocationChange(
                50.0755, 14.4378,
                49.1951, 16.6068,
                lastRefreshEpochMs = 100_000L,
                nowEpochMs = 105_000L
            )
        )
    }

    @Test
    fun `radar analyzer reports dry honestly and computes approaching eta only when trending closer`() {
        val dry = RadarAnalyzer.analyzeSamples(emptyList(), emptyList())
        assertFalse(dry.isRainingNow)
        assertNull(dry.etaMinutesEstimate)

        // Rain cell approaching from 40 km west -> 25 km west in 10 minutes
        val prev = listOf(RadarSampleCell(-40.0, 0.0, RainIntensity.MODERATE))
        val latest = listOf(RadarSampleCell(-25.0, 0.0, RainIntensity.MODERATE))
        val approaching = RadarAnalyzer.analyzeSamples(latest, prev, intervalMinutes = 10)
        assertFalse(approaching.isRainingNow)
        assertEquals("západně", approaching.nearestDirectionCs)
        assertNotNull(approaching.etaMinutesEstimate)
        assertTrue(approaching.etaMinutesEstimate!! in 10..25)

        // Stationary cell -> must NOT fabricate an ETA
        val stationary = RadarAnalyzer.analyzeSamples(latest, latest, intervalMinutes = 10)
        assertNull(stationary.etaMinutesEstimate)
    }
}
