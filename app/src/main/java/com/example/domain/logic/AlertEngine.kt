package com.example.domain.logic

import com.example.domain.model.AlertConditionType
import com.example.domain.model.AlertHistoryItem
import com.example.domain.model.AlertNotificationMode
import com.example.domain.model.AlertRule
import com.example.domain.model.AppLanguage
import com.example.domain.model.UserSettings
import com.example.domain.model.WeatherCategory
import com.example.domain.model.WeatherSnapshot
import java.util.Calendar
import kotlin.math.roundToInt

data class EvaluatedAlert(
    val rule: AlertRule,
    val historyItem: AlertHistoryItem,
    val signature: String,
    val shouldNotify: Boolean
)

/**
 * Pure deterministic Alert Engine evaluating user rules against real cached/fetched weather data.
 * Enforces time windows, pause state, quiet hours, cooldown, and deduplication signatures.
 */
object AlertEngine {

    fun evaluateRules(
        rules: List<AlertRule>,
        snapshot: WeatherSnapshot,
        settings: UserSettings,
        nowEpochMs: Long = System.currentTimeMillis(),
        currentHourOfDay: Int = Calendar.getInstance().apply { timeInMillis = nowEpochMs }.get(Calendar.HOUR_OF_DAY)
    ): List<EvaluatedAlert> {
        val triggered = mutableListOf<EvaluatedAlert>()
        val isQuietHour = settings.quietHoursEnabled &&
            isHourInWindow(currentHourOfDay, settings.quietHoursStartHour, settings.quietHoursEndHour)

        for (rule in rules) {
            if (!rule.enabled) continue
            if (rule.pausedUntilEpochMs > nowEpochMs) continue
            if (rule.locationKey != "all" && rule.locationKey != snapshot.locationKey) continue
            if (!isHourInWindow(currentHourOfDay, rule.startHour, rule.endHour)) continue

            val match = checkCondition(rule, snapshot, settings.language) ?: continue
            val signature = "${rule.id}_${rule.conditionType.name}_${match.bucketKey}_${snapshot.locationKey}"

            val elapsedMinutes = (nowEpochMs - rule.lastTriggeredEpochMs) / 60_000L
            val inCooldown = rule.lastTriggeredEpochMs > 0L && elapsedMinutes < rule.cooldownMinutes
            val isDuplicate = rule.lastSignature == signature && elapsedMinutes < (rule.cooldownMinutes * 2L).coerceAtLeast(360L)
            if (inCooldown || isDuplicate) continue

            val notify = settings.notificationsEnabled &&
                rule.notificationMode != AlertNotificationMode.IN_APP_ONLY &&
                !(rule.respectQuietHours && isQuietHour)

            triggered.add(
                EvaluatedAlert(
                    rule = rule.copy(lastTriggeredEpochMs = nowEpochMs, lastSignature = signature),
                    historyItem = AlertHistoryItem(
                        ruleId = rule.id,
                        ruleName = rule.name,
                        locationName = snapshot.locationName,
                        title = match.title,
                        message = match.message,
                        triggeredValue = match.valueLabel,
                        triggeredAtEpochMs = nowEpochMs,
                        deliveredAsNotification = notify
                    ),
                    signature = signature,
                    shouldNotify = notify
                )
            )
        }
        return triggered
    }

    internal fun isHourInWindow(hour: Int, startHour: Int, endHour: Int): Boolean {
        if (startHour == endHour) return true
        return if (startHour < endHour) {
            hour in startHour..endHour
        } else {
            // Overnight window, e.g. 22..7
            hour >= startHour || hour <= endHour
        }
    }

    private data class ConditionMatch(
        val title: String,
        val message: String,
        val valueLabel: String,
        val bucketKey: String
    )

    private fun checkCondition(
        rule: AlertRule,
        snapshot: WeatherSnapshot,
        lang: AppLanguage
    ): ConditionMatch? {
        val next6 = snapshot.hourly.take(6)
        val next12 = snapshot.hourly.take(12)
        val cur = snapshot.current
        val loc = snapshot.locationName

        return when (rule.conditionType) {
            AlertConditionType.RAIN_PROBABILITY -> {
                val maxProb = next6.maxOfOrNull { it.precipitationProbPercent } ?: 0
                if (maxProb >= rule.threshold) {
                    ConditionMatch(
                        title = if (lang == AppLanguage.EN) "Rain probability · $loc" else "Pravděpodobnost deště · $loc",
                        message = if (lang == AppLanguage.EN)
                            "Chance of precipitation reaches $maxProb% in the next 6 hours."
                        else
                            "Šance na srážky v dalších 6 hodinách dosahuje $maxProb %.",
                        valueLabel = "$maxProb %",
                        bucketKey = "${maxProb / 10 * 10}"
                    )
                } else null
            }

            AlertConditionType.PRECIPITATION_MM -> {
                val totalMm = next6.sumOf { it.precipitationMm }
                if (totalMm >= rule.threshold) {
                    val mmText = String.format(java.util.Locale.US, "%.1f mm", totalMm)
                    ConditionMatch(
                        title = if (lang == AppLanguage.EN) "Expected rain · $loc" else "Očekávané srážky · $loc",
                        message = if (lang == AppLanguage.EN)
                            "Forecast precipitation sum is $mmText over the next 6 hours."
                        else
                            "V dalších 6 hodinách se očekává úhrn srážek $mmText.",
                        valueLabel = mmText,
                        bucketKey = "${totalMm.roundToInt()}"
                    )
                } else null
            }

            AlertConditionType.TEMPERATURE_BELOW, AlertConditionType.FROST -> {
                val minTemp = minOf(cur.temperatureC, next12.minOfOrNull { it.temperatureC } ?: cur.temperatureC)
                if (minTemp <= rule.threshold) {
                    val tempStr = "${minTemp.roundToInt()} °C"
                    val isFrost = rule.conditionType == AlertConditionType.FROST
                    ConditionMatch(
                        title = if (isFrost) {
                            if (lang == AppLanguage.EN) "Frost risk · $loc" else "Riziko mrazu · $loc"
                        } else {
                            if (lang == AppLanguage.EN) "Low temperature · $loc" else "Nízká teplota · $loc"
                        },
                        message = if (lang == AppLanguage.EN)
                            "Temperature drops to $tempStr (threshold ${rule.threshold.roundToInt()} °C)."
                        else
                            "Teplota klesá na $tempStr (práh ${rule.threshold.roundToInt()} °C).",
                        valueLabel = tempStr,
                        bucketKey = "${minTemp.roundToInt() / 2 * 2}"
                    )
                } else null
            }

            AlertConditionType.TEMPERATURE_ABOVE -> {
                val maxTemp = maxOf(cur.temperatureC, next12.maxOfOrNull { it.temperatureC } ?: cur.temperatureC)
                if (maxTemp >= rule.threshold) {
                    val tempStr = "${maxTemp.roundToInt()} °C"
                    ConditionMatch(
                        title = if (lang == AppLanguage.EN) "High temperature · $loc" else "Vysoká teplota · $loc",
                        message = if (lang == AppLanguage.EN)
                            "Temperature climbs to $tempStr."
                        else
                            "Teplota stoupá až na $tempStr.",
                        valueLabel = tempStr,
                        bucketKey = "${maxTemp.roundToInt() / 2 * 2}"
                    )
                } else null
            }

            AlertConditionType.TEMPERATURE_DROP -> {
                val minIn6 = next6.minOfOrNull { it.temperatureC } ?: cur.temperatureC
                val drop = cur.temperatureC - minIn6
                if (drop >= rule.threshold) {
                    val dropStr = "-${drop.roundToInt()} °C"
                    ConditionMatch(
                        title = if (lang == AppLanguage.EN) "Temperature drop · $loc" else "Pokles teploty · $loc",
                        message = if (lang == AppLanguage.EN)
                            "Forecast shows a drop of ${drop.roundToInt()} °C within 6 hours."
                        else
                            "V následujících 6 hodinách klesne teplota o ${drop.roundToInt()} °C.",
                        valueLabel = dropStr,
                        bucketKey = "${drop.roundToInt()}"
                    )
                } else null
            }

            AlertConditionType.SNOW -> {
                val snowHours = next12.filter { it.condition.category == WeatherCategory.SNOW }
                val snowMm = snowHours.sumOf { it.precipitationMm }
                if (snowHours.isNotEmpty() && snowMm >= rule.threshold) {
                    val mmStr = String.format(java.util.Locale.US, "%.1f mm", snowMm)
                    ConditionMatch(
                        title = if (lang == AppLanguage.EN) "Snowfall · $loc" else "Sněžení · $loc",
                        message = if (lang == AppLanguage.EN)
                            "Snow expected in the next 12 hours ($mmStr water eq.)."
                        else
                            "V následujících 12 hodinách se očekává sněžení ($mmStr).",
                        valueLabel = mmStr,
                        bucketKey = "${snowMm.roundToInt()}"
                    )
                } else null
            }

            AlertConditionType.WIND_SPEED -> {
                val maxWind = maxOf(cur.windSpeedKmh, next6.maxOfOrNull { it.windSpeedKmh } ?: 0.0)
                if (maxWind >= rule.threshold) {
                    val windStr = "${maxWind.roundToInt()} km/h"
                    ConditionMatch(
                        title = if (lang == AppLanguage.EN) "Strong wind · $loc" else "Silný vítr · $loc",
                        message = if (lang == AppLanguage.EN)
                            "Sustained wind speed reaches $windStr."
                        else
                            "Rychlost větru dosahuje $windStr.",
                        valueLabel = windStr,
                        bucketKey = "${maxWind.roundToInt() / 5 * 5}"
                    )
                } else null
            }

            AlertConditionType.WIND_GUSTS -> {
                val maxGust = maxOf(cur.windGustsKmh, next6.maxOfOrNull { it.windGustsKmh } ?: 0.0)
                if (maxGust >= rule.threshold) {
                    val gustStr = "${maxGust.roundToInt()} km/h"
                    ConditionMatch(
                        title = if (lang == AppLanguage.EN) "Wind gusts · $loc" else "Nárazy větru · $loc",
                        message = if (lang == AppLanguage.EN)
                            "Wind gusts may reach $gustStr in the next 6 hours."
                        else
                            "Nárazy větru mohou v dalších 6 hodinách dosáhnout $gustStr.",
                        valueLabel = gustStr,
                        bucketKey = "${maxGust.roundToInt() / 5 * 5}"
                    )
                } else null
            }

            AlertConditionType.UV_INDEX -> {
                val maxUv = maxOf(cur.uvIndex, next6.maxOfOrNull { it.uvIndex } ?: 0.0)
                if (maxUv >= rule.threshold) {
                    val uvStr = String.format(java.util.Locale.US, "UV %.1f", maxUv)
                    ConditionMatch(
                        title = if (lang == AppLanguage.EN) "High UV index · $loc" else "Vysoký UV index · $loc",
                        message = if (lang == AppLanguage.EN)
                            "UV index reaches ${String.format(java.util.Locale.US, "%.1f", maxUv)}. Consider sun protection."
                        else
                            "UV index dosahuje ${String.format(java.util.Locale.US, "%.1f", maxUv)}. Doporučujeme ochranu proti slunci.",
                        valueLabel = uvStr,
                        bucketKey = "${maxUv.roundToInt()}"
                    )
                } else null
            }

            AlertConditionType.THUNDERSTORM -> {
                val hasStorm = cur.condition.category == WeatherCategory.THUNDERSTORM ||
                    next12.any { it.condition.category == WeatherCategory.THUNDERSTORM }
                if (hasStorm) {
                    ConditionMatch(
                        title = if (lang == AppLanguage.EN) "Thunderstorm forecast · $loc" else "Předpověď bouřek · $loc",
                        message = if (lang == AppLanguage.EN)
                            "Forecast indicates thunderstorm activity within the next 12 hours."
                        else
                            "Předpověď naznačuje bouřkovou aktivitu v příštích 12 hodinách. (Nejde o oficiální výstrahu ČHMÚ.)",
                        valueLabel = if (lang == AppLanguage.EN) "Storm" else "Bouřka",
                        bucketKey = "storm"
                    )
                } else null
            }

            AlertConditionType.WEATHER_CHANGE -> {
                val curCat = cur.condition.category
                val changed = next6.firstOrNull { it.condition.category != curCat &&
                    (it.condition.category == WeatherCategory.RAIN ||
                        it.condition.category == WeatherCategory.SNOW ||
                        it.condition.category == WeatherCategory.THUNDERSTORM ||
                        it.condition.category == WeatherCategory.FREEZING_RAIN)
                }
                if (changed != null) {
                    val newLabel = changed.condition.label(lang)
                    ConditionMatch(
                        title = if (lang == AppLanguage.EN) "Weather change · $loc" else "Změna počasí · $loc",
                        message = if (lang == AppLanguage.EN)
                            "Condition changing to \"$newLabel\" around ${WeatherFormatter.formatIsoHour(changed.timeIso, com.example.domain.model.TimeFormat.H24)}."
                        else
                            "Počasí se mění na „$newLabel“ kolem ${WeatherFormatter.formatIsoHour(changed.timeIso, com.example.domain.model.TimeFormat.H24)}.",
                        valueLabel = newLabel,
                        bucketKey = changed.condition.category.name
                    )
                } else null
            }
        }
    }
}
