package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.logic.WeatherFormatter
import com.example.domain.model.AppLanguage
import com.example.domain.model.DailyForecast
import com.example.domain.model.HourlyForecast
import com.example.domain.model.UserSettings
import com.example.domain.model.WeatherSnapshot
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherSolarAmber
import com.example.ui.theme.AetherTextMuted
import com.example.ui.theme.AetherTextPrimary
import com.example.ui.theme.AetherTextSecondary

@Composable
fun DailyForecastExpandable(
    snapshot: WeatherSnapshot,
    settings: UserSettings,
    modifier: Modifier = Modifier
) {
    val isEn = settings.language == AppLanguage.EN
    var showAll16 by remember { mutableStateOf(false) }
    var expandedIndex by remember { mutableIntStateOf(-1) }

    val displayedDays = if (showAll16) snapshot.daily else snapshot.daily.take(7)
    val weekMin = displayedDays.minOfOrNull { it.tempMinC } ?: 0.0
    val weekMax = displayedDays.maxOfOrNull { it.tempMaxC } ?: 10.0

    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 14.dp)
    ) {
        SectionHeader(
            title = if (showAll16) {
                if (isEn) "${displayedDays.size}-day forecast" else "Předpověď na ${displayedDays.size} dní"
            } else {
                if (isEn) "7-day forecast" else "Denní předpověď (7 dní)"
            },
            icon = Icons.Rounded.CalendarMonth,
            modifier = Modifier.padding(horizontal = 18.dp),
            trailing = {
                if (snapshot.daily.size > 7) {
                    TextButton(
                        onClick = { showAll16 = !showAll16 },
                        modifier = Modifier.testTag("daily_toggle_16")
                    ) {
                        Text(
                            text = if (showAll16) {
                                if (isEn) "Show 7" else "Méně (7)"
                            } else {
                                if (isEn) "All ${snapshot.daily.size}" else "Všech ${snapshot.daily.size}"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        )

        Spacer(Modifier.height(6.dp))

        displayedDays.forEachIndexed { idx, day ->
            val dayHours = snapshot.hourly.filter { it.timeIso.startsWith(day.dateIso) }
            val isExpanded = expandedIndex == idx

            if (idx > 0) {
                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.07f),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            DailyExpandableRow(
                day = day,
                index = idx,
                weekMin = weekMin,
                weekMax = weekMax,
                dayHours = dayHours,
                expanded = isExpanded,
                settings = settings,
                onClick = { expandedIndex = if (isExpanded) -1 else idx }
            )
        }
    }
}

@Composable
private fun DailyExpandableRow(
    day: DailyForecast,
    index: Int,
    weekMin: Double,
    weekMax: Double,
    dayHours: List<HourlyForecast>,
    expanded: Boolean,
    settings: UserSettings,
    onClick: () -> Unit
) {
    val isEn = settings.language == AppLanguage.EN

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("daily_row_$index")
    ) {
        // Collapsed summary line
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.width(84.dp)) {
                Text(
                    text = WeatherFormatter.formatDayLabel(day.dateIso, index, settings.language),
                    style = MaterialTheme.typography.titleSmall,
                    color = AetherTextPrimary,
                    fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
                Text(
                    text = "${day.precipitationProbMaxPercent}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (day.precipitationProbMaxPercent >= 30) AetherCyan else AetherTextMuted
                )
            }
            WeatherGlyph(category = day.condition.category, isDay = true, size = 26.dp)
            Text(
                text = WeatherFormatter.formatTemperature(day.tempMinC, settings.temperatureUnit),
                style = MaterialTheme.typography.titleSmall,
                color = AetherTextSecondary,
                modifier = Modifier.width(32.dp)
            )
            ThermalRangeBar(
                dayMin = day.tempMinC,
                dayMax = day.tempMaxC,
                weekMin = weekMin,
                weekMax = weekMax,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = WeatherFormatter.formatTemperature(day.tempMaxC, settings.temperatureUnit),
                style = MaterialTheme.typography.titleSmall,
                color = AetherTextPrimary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.width(32.dp)
            )
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = AetherTextMuted,
                modifier = Modifier.size(18.dp)
            )
        }

        // Smoothly expanded day breakdown
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(260, easing = AetherMotion.SmoothEase)) + fadeIn(tween(220)),
            exit = shrinkVertically(tween(220)) + fadeOut(tween(150))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.045f))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = day.condition.label(settings.language),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                // Quick parameter pills for the selected day
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    DayMetaItem(
                        icon = Icons.Rounded.WaterDrop,
                        tint = AetherCyan,
                        text = "${String.format(java.util.Locale.US, "%.1f", day.precipitationSumMm)} mm (${day.precipitationProbMaxPercent}%)"
                    )
                    DayMetaItem(
                        icon = Icons.Rounded.Air,
                        tint = AetherTextSecondary,
                        text = WeatherFormatter.formatWind(day.windSpeedMaxKmh, settings.windUnit)
                    )
                    DayMetaItem(
                        icon = Icons.Rounded.WbSunny,
                        tint = AetherSolarAmber,
                        text = "UV ${String.format(java.util.Locale.US, "%.1f", day.uvIndexMax)}"
                    )
                }

                // Sunrise & Sunset
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.WbTwilight, contentDescription = null, tint = AetherSolarAmber, modifier = Modifier.size(14.dp))
                    Text(
                        text = "${if (isEn) "Sunrise" else "Východ"} ${WeatherFormatter.formatIsoHour(day.sunriseIso, settings.timeFormat)}  ·  ${if (isEn) "Sunset" else "Západ"} ${WeatherFormatter.formatIsoHour(day.sunsetIso, settings.timeFormat)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AetherTextMuted
                    )
                }

                // Per-day hourly curve & strip (available for days 1-7 from 168h Open-Meteo response!)
                if (dayHours.size >= 3) {
                    TemperatureCurveChart(
                        hourly = dayHours.filterIndexed { i, _ -> i % 2 == 0 },
                        unit = settings.temperatureUnit,
                        timeFormat = settings.timeFormat,
                        language = settings.language,
                        windUnit = settings.windUnit
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(dayHours.filterIndexed { i, _ -> i % 2 == 0 }) { h ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    WeatherFormatter.formatIsoHour(h.timeIso, settings.timeFormat),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AetherTextMuted
                                )
                                WeatherGlyph(h.condition.category, h.isDay, size = 20.dp)
                                Text(
                                    WeatherFormatter.formatTemperature(h.temperatureC, settings.temperatureUnit),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AetherTextPrimary
                                )
                            }
                        }
                    }
                } else {
                    Text(
                        text = if (isEn) {
                            "Hourly breakdown is available for the first 7 days."
                        } else {
                            "Detailní hodinový průběh je dostupný pro prvních 7 dní."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = AetherTextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun DayMetaItem(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = AetherTextSecondary)
    }
}
