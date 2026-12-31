package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.logic.WeatherFormatter
import com.example.domain.model.AppLanguage
import com.example.domain.model.DailyForecast
import com.example.domain.model.UserSettings
import com.example.domain.model.WeatherUiState
import com.example.ui.components.AetherChip
import com.example.ui.components.GlassCard
import com.example.ui.components.PrecipitationBarsChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.TemperatureCurveChart
import com.example.ui.components.ThermalRangeBar
import com.example.ui.components.WeatherGlyph
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherSolarAmber
import com.example.ui.theme.AetherTextMuted
import com.example.ui.theme.AetherTextPrimary
import com.example.ui.theme.AetherTextSecondary

@Composable
fun ForecastScreen(
    uiState: WeatherUiState,
    settings: UserSettings,
    modifier: Modifier = Modifier
) {
    val isEn = settings.language == AppLanguage.EN
    var showDailyTab by remember { mutableStateOf(true) }
    var expandedDayIdx by remember { mutableIntStateOf(-1) }

    val snapshot = (uiState as? WeatherUiState.Success)?.snapshot
    if (snapshot == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    val weekMin = snapshot.daily.minOfOrNull { it.tempMinC } ?: 0.0
    val weekMax = snapshot.daily.maxOfOrNull { it.tempMaxC } ?: 10.0

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
                Text(
                    text = if (isEn) "Forecast" else "Předpověď",
                    style = MaterialTheme.typography.headlineLarge,
                    color = AetherTextPrimary
                )
                Text(
                    text = snapshot.locationName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AetherTextSecondary
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AetherChip(
                        text = if (isEn) "16 days" else "16 dní",
                        selected = showDailyTab,
                        onClick = { showDailyTab = true },
                        icon = Icons.Rounded.CalendarMonth,
                        modifier = Modifier.testTag("forecast_tab_daily")
                    )
                    AetherChip(
                        text = if (isEn) "48 hours" else "48 hodin",
                        selected = !showDailyTab,
                        onClick = { showDailyTab = false },
                        icon = Icons.Rounded.Schedule,
                        modifier = Modifier.testTag("forecast_tab_hourly")
                    )
                }
            }
        }

        if (showDailyTab) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
                    SectionHeader(
                        title = if (isEn) "12h outlook" else "Nejbližších 12 hodin",
                        icon = Icons.Rounded.Schedule
                    )
                    Spacer(Modifier.height(10.dp))
                    TemperatureCurveChart(
                        hourly = snapshot.hourly,
                        unit = settings.temperatureUnit,
                        timeFormat = settings.timeFormat
                    )
                }
            }

            itemsIndexed(snapshot.daily) { idx, day ->
                DailyForecastCard(
                    day = day,
                    index = idx,
                    weekMin = weekMin,
                    weekMax = weekMax,
                    expanded = expandedDayIdx == idx,
                    settings = settings,
                    onClick = { expandedDayIdx = if (expandedDayIdx == idx) -1 else idx }
                )
            }
        } else {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
                    SectionHeader(
                        title = if (isEn) "Rain probability (12h)" else "Šance na srážky (12 h)",
                        icon = Icons.Rounded.WaterDrop
                    )
                    Spacer(Modifier.height(10.dp))
                    PrecipitationBarsChart(hourly = snapshot.hourly, timeFormat = settings.timeFormat)
                }
            }

            itemsIndexed(snapshot.hourly) { idx, hour ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = if (idx == 0) {
                                if (isEn) "Now" else "Teď"
                            } else {
                                WeatherFormatter.formatIsoHour(hour.timeIso, settings.timeFormat)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (idx == 0) MaterialTheme.colorScheme.primary else AetherTextPrimary,
                            modifier = Modifier.width(58.dp)
                        )
                        WeatherGlyph(category = hour.condition.category, isDay = hour.isDay, size = 26.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = hour.condition.label(settings.language),
                                style = MaterialTheme.typography.bodyMedium,
                                color = AetherTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${hour.precipitationProbPercent}% · ${
                                    String.format(java.util.Locale.US, "%.1f", hour.precipitationMm)
                                } mm · ${WeatherFormatter.formatWind(hour.windSpeedKmh, settings.windUnit)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = AetherTextMuted
                            )
                        }
                        Text(
                            text = WeatherFormatter.formatTemperature(hour.temperatureC, settings.temperatureUnit),
                            style = MaterialTheme.typography.titleLarge,
                            color = AetherTextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyForecastCard(
    day: DailyForecast,
    index: Int,
    weekMin: Double,
    weekMax: Double,
    expanded: Boolean,
    settings: UserSettings,
    onClick: () -> Unit
) {
    val isEn = settings.language == AppLanguage.EN
    GlassCard(
        modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.width(86.dp)) {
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
            WeatherGlyph(category = day.condition.category, isDay = true, size = 28.dp)
            Text(
                text = WeatherFormatter.formatTemperature(day.tempMinC, settings.temperatureUnit),
                style = MaterialTheme.typography.titleSmall,
                color = AetherTextSecondary,
                modifier = Modifier.width(34.dp)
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
                modifier = Modifier.width(34.dp)
            )
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = AetherTextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column {
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Spacer(Modifier.height(10.dp))
                Text(
                    text = day.condition.label(settings.language),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${if (isEn) "Precip" else "Srážky"}: ${String.format(java.util.Locale.US, "%.1f", day.precipitationSumMm)} mm",
                        style = MaterialTheme.typography.bodySmall,
                        color = AetherTextSecondary
                    )
                    Text(
                        text = "${if (isEn) "Wind" else "Vítr"}: ${WeatherFormatter.formatWind(day.windSpeedMaxKmh, settings.windUnit)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AetherTextSecondary
                    )
                    Text(
                        text = "UV ${String.format(java.util.Locale.US, "%.1f", day.uvIndexMax)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AetherSolarAmber
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.WbTwilight, contentDescription = null, tint = AetherSolarAmber, modifier = Modifier.size(14.dp))
                    Text(
                        text = "${if (isEn) "Sunrise" else "Východ"} ${WeatherFormatter.formatIsoHour(day.sunriseIso, settings.timeFormat)} · ${if (isEn) "Sunset" else "Západ"} ${WeatherFormatter.formatIsoHour(day.sunsetIso, settings.timeFormat)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AetherTextMuted
                    )
                }
            }
        }
    }
}
