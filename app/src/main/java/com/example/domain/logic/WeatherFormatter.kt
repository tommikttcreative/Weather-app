package com.example.domain.logic

import com.example.domain.model.AppLanguage
import com.example.domain.model.PressureUnit
import com.example.domain.model.TemperatureUnit
import com.example.domain.model.TimeFormat
import com.example.domain.model.UserSettings
import com.example.domain.model.WindUnit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object WeatherFormatter {

    fun convertTemperature(tempC: Double, unit: TemperatureUnit): Double =
        when (unit) {
            TemperatureUnit.CELSIUS -> tempC
            TemperatureUnit.FAHRENHEIT -> (tempC * 9.0 / 5.0) + 32.0
        }

    fun formatTemperature(tempC: Double, unit: TemperatureUnit, withUnit: Boolean = false): String {
        val value = convertTemperature(tempC, unit).roundToInt()
        return if (withUnit) "$value${unit.symbol}" else "$value°"
    }

    fun convertWind(kmh: Double, unit: WindUnit): Double =
        when (unit) {
            WindUnit.KMH -> kmh
            WindUnit.MS -> kmh / 3.6
            WindUnit.MPH -> kmh * 0.621371
        }

    fun formatWind(kmh: Double, unit: WindUnit): String {
        val value = convertWind(kmh, unit)
        val formatted = if (unit == WindUnit.MS) {
            String.format(Locale.US, "%.1f", value)
        } else {
            value.roundToInt().toString()
        }
        return "$formatted ${unit.symbol}"
    }

    fun convertPressure(hpa: Double, unit: PressureUnit): Double =
        when (unit) {
            PressureUnit.HPA -> hpa
            PressureUnit.MMHG -> hpa * 0.75006168
            PressureUnit.INHG -> hpa * 0.02952998
        }

    fun formatPressure(hpa: Double, unit: PressureUnit): String {
        val value = convertPressure(hpa, unit)
        val formatted = if (unit == PressureUnit.INHG) {
            String.format(Locale.US, "%.2f", value)
        } else {
            value.roundToInt().toString()
        }
        return "$formatted ${unit.symbol}"
    }

    fun formatVisibility(meters: Double, language: AppLanguage): String {
        return if (meters >= 1000.0) {
            val km = meters / 1000.0
            if (km >= 10.0) "${km.roundToInt()} km" else String.format(Locale.US, "%.1f km", km)
        } else {
            "${meters.roundToInt()} m"
        }
    }

    fun windCompassLabel(degrees: Int, language: AppLanguage): String {
        val dirsCs = arrayOf("S", "SV", "V", "JV", "J", "JZ", "Z", "SZ")
        val dirsEn = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val normalized = ((degrees % 360) + 360) % 360
        val idx = ((normalized + 22.5) / 45.0).toInt() % 8
        return if (language == AppLanguage.EN) dirsEn[idx] else dirsCs[idx]
    }

    fun uvCategoryLabel(uv: Double, language: AppLanguage): String = when {
        uv < 3.0 -> if (language == AppLanguage.EN) "Low" else "Nízký"
        uv < 6.0 -> if (language == AppLanguage.EN) "Moderate" else "Střední"
        uv < 8.0 -> if (language == AppLanguage.EN) "High" else "Vysoký"
        uv < 11.0 -> if (language == AppLanguage.EN) "Very high" else "Velmi vysoký"
        else -> if (language == AppLanguage.EN) "Extreme" else "Extrémní"
    }

    fun aqiCategoryLabel(aqi: Int, language: AppLanguage): String = when {
        aqi <= 20 -> if (language == AppLanguage.EN) "Good" else "Výborná"
        aqi <= 40 -> if (language == AppLanguage.EN) "Fair" else "Dobrá"
        aqi <= 60 -> if (language == AppLanguage.EN) "Moderate" else "Přijatelná"
        aqi <= 80 -> if (language == AppLanguage.EN) "Poor" else "Zhoršená"
        aqi <= 100 -> if (language == AppLanguage.EN) "Very poor" else "Špatná"
        else -> if (language == AppLanguage.EN) "Extremely poor" else "Velmi špatná"
    }

    fun formatIsoHour(isoTime: String, timeFormat: TimeFormat): String {
        // Expects "2026-12-31T14:00"
        val timePart = isoTime.substringAfter('T', isoTime).take(5)
        val hour = timePart.substringBefore(':').toIntOrNull() ?: return timePart
        val minute = timePart.substringAfter(':', "00").take(2)
        return if (timeFormat == TimeFormat.H24) {
            String.format(Locale.US, "%02d:%s", hour, minute)
        } else {
            val h12 = when {
                hour == 0 -> 12
                hour > 12 -> hour - 12
                else -> hour
            }
            val suffix = if (hour < 12) "AM" else "PM"
            "$h12:$minute $suffix"
        }
    }

    fun formatEpochTime(epochSeconds: Long, settings: UserSettings): String {
        val pattern = if (settings.timeFormat == TimeFormat.H24) "HH:mm" else "h:mm a"
        val locale = if (settings.language == AppLanguage.EN) Locale.ENGLISH else Locale.forLanguageTag("cs-CZ")
        return SimpleDateFormat(pattern, locale).format(Date(epochSeconds * 1000L))
    }

    fun formatDayLabel(isoDate: String, index: Int, language: AppLanguage): String {
        if (index == 0) return if (language == AppLanguage.EN) "Today" else "Dnes"
        if (index == 1) return if (language == AppLanguage.EN) "Tomorrow" else "Zítra"
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = parser.parse(isoDate) ?: return isoDate
            val locale = if (language == AppLanguage.EN) Locale.ENGLISH else Locale.forLanguageTag("cs-CZ")
            val formatter = SimpleDateFormat("EEE d. M.", locale)
            formatter.format(date).replaceFirstChar { it.titlecase(locale) }
        } catch (_: Exception) {
            isoDate
        }
    }

    fun formatAgeLabel(ageMinutes: Long, language: AppLanguage): String {
        return when {
            ageMinutes < 1 -> if (language == AppLanguage.EN) "Just now" else "Právě aktualizováno"
            ageMinutes < 60 -> if (language == AppLanguage.EN) "${ageMinutes}m ago" else "před $ageMinutes min"
            else -> {
                val hours = ageMinutes / 60
                if (language == AppLanguage.EN) "${hours}h ago" else "před $hours h"
            }
        }
    }
}
