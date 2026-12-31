package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.logic.WeatherFormatter
import com.example.domain.model.AlertHistoryItem
import com.example.domain.model.AppLanguage
import com.example.domain.model.UserSettings
import com.example.domain.model.WeatherSnapshot
import com.example.domain.model.WeatherUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.MetricTile
import com.example.ui.components.PrecipitationBarsChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.TemperatureCurveChart
import com.example.ui.components.WeatherGlyph
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherSolarAmber
import com.example.ui.theme.AetherTextMuted
import com.example.ui.theme.AetherTextPrimary
import com.example.ui.theme.AetherTextSecondary
import com.example.ui.theme.AetherWarningAmber

@Composable
fun HomeScreen(
    uiState: WeatherUiState,
    settings: UserSettings,
    recentAlert: AlertHistoryItem?,
    onOpenLocations: () -> Unit,
    onOpenDetails: () -> Unit,
    onOpenForecast: () -> Unit,
    onOpenRadar: () -> Unit,
    onOpenAlerts: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEn = settings.language == AppLanguage.EN

    when (uiState) {
        WeatherUiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = if (isEn) "Loading weather data…" else "Načítám aktuální počasí…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AetherTextSecondary
                    )
                }
            }
        }
        is WeatherUiState.Error -> {
            Box(modifier = modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = AetherWarningAmber, modifier = Modifier.size(40.dp))
                        Text(
                            text = if (isEn) "Weather unavailable" else "Počasí není dostupné",
                            style = MaterialTheme.typography.titleLarge,
                            color = AetherTextPrimary
                        )
                        Text(
                            text = uiState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = AetherTextSecondary
                        )
                        Button(onClick = onRefresh, modifier = Modifier.testTag("home_retry_button")) {
                            Text(if (isEn) "Try again" else "Zkusit znovu")
                        }
                    }
                }
            }
        }
        is WeatherUiState.Success -> {
            HomeLoadedContent(
                snapshot = uiState.snapshot,
                isRefreshing = uiState.isRefreshing,
                networkWarning = uiState.networkWarning,
                settings = settings,
                recentAlert = recentAlert,
                onOpenLocations = onOpenLocations,
                onOpenDetails = onOpenDetails,
                onOpenForecast = onOpenForecast,
                onOpenRadar = onOpenRadar,
                onOpenAlerts = onOpenAlerts,
                onRefresh = onRefresh,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun HomeLoadedContent(
    snapshot: WeatherSnapshot,
    isRefreshing: Boolean,
    networkWarning: String?,
    settings: UserSettings,
    recentAlert: AlertHistoryItem?,
    onOpenLocations: () -> Unit,
    onOpenDetails: () -> Unit,
    onOpenForecast: () -> Unit,
    onOpenRadar: () -> Unit,
    onOpenAlerts: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEn = settings.language == AppLanguage.EN
    val cur = snapshot.current
    val today = snapshot.daily.firstOrNull()
    val ageMin = snapshot.ageMinutes()
    val isAutoLoc = snapshot.locationKey == "auto"

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top location header
        item {
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenLocations)
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                        .testTag("home_location_selector"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isAutoLoc) Icons.Rounded.MyLocation else Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = snapshot.locationName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = AetherTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                if (snapshot.regionName.isNotBlank()) {
                                    append(snapshot.regionName)
                                    append(" · ")
                                }
                                append(WeatherFormatter.formatAgeLabel(ageMin, settings.language))
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AetherTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("home_refresh_button")
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = if (isEn) "Refresh" else "Obnovit",
                            tint = AetherTextSecondary
                        )
                    }
                }
            }
        }

        // Offline / stale data banner (honest data age indicator)
        if (networkWarning != null || ageMin >= 60) {
            item {
                StatusPill(
                    text = networkWarning ?: if (isEn) {
                        "Saved data · updated ${ageMin / 60}h ago"
                    } else {
                        "Uložená data · před ${ageMin / 60} h"
                    },
                    icon = Icons.Rounded.CloudOff,
                    tint = AetherWarningAmber,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
                )
            }
        }

        // Hero Weather Block (asymmetrical celestial composition)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = WeatherFormatter.formatTemperature(cur.temperatureC, settings.temperatureUnit),
                            style = MaterialTheme.typography.displayLarge,
                            color = AetherTextPrimary
                        )
                        Text(
                            text = cur.condition.label(settings.language),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    WeatherGlyph(
                        category = cur.condition.category,
                        isDay = cur.isDay,
                        size = 86.dp
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Feels-like + Daily Min/Max + Quick Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = if (isEn) {
                            "Feels ${WeatherFormatter.formatTemperature(cur.feelsLikeC, settings.temperatureUnit)}"
                        } else {
                            "Pocitově ${WeatherFormatter.formatTemperature(cur.feelsLikeC, settings.temperatureUnit)}"
                        },
                        icon = Icons.Rounded.Thermostat,
                        tint = AetherTextPrimary
                    )
                    if (today != null) {
                        StatusPill(
                            text = "↑ ${WeatherFormatter.formatTemperature(today.tempMaxC, settings.temperatureUnit)}  ↓ ${WeatherFormatter.formatTemperature(today.tempMinC, settings.temperatureUnit)}",
                            tint = AetherSolarAmber
                        )
                    }
                }
            }
        }

        // Recent triggered alert banner
        if (recentAlert != null) {
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp).testTag("home_alert_banner"),
                    borderColor = AetherWarningAmber.copy(alpha = 0.45f),
                    containerAlpha = 0.10f,
                    onClick = onOpenAlerts
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = AetherWarningAmber,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = recentAlert.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = AetherTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = recentAlert.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = AetherTextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = AetherTextMuted
                        )
                    }
                }
            }
        }

        // Hourly Forecast Strip
        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                SectionHeader(
                    title = if (isEn) "Hourly forecast" else "Hodinová předpověď",
                    icon = Icons.Rounded.Schedule,
                    modifier = Modifier.padding(horizontal = 18.dp),
                    trailing = {
                        TextButton(onClick = onOpenForecast) {
                            Text(
                                text = if (isEn) "16 days" else "16 dní",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                )
                Spacer(Modifier.height(6.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(snapshot.hourly.take(24)) { idx, hour ->
                        val isNow = idx == 0
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = if (isNow) {
                                    if (isEn) "Now" else "Teď"
                                } else {
                                    WeatherFormatter.formatIsoHour(hour.timeIso, settings.timeFormat)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isNow) MaterialTheme.colorScheme.primary else AetherTextSecondary,
                                fontWeight = if (isNow) FontWeight.Bold else FontWeight.Medium
                            )
                            WeatherGlyph(
                                category = hour.condition.category,
                                isDay = hour.isDay,
                                size = 28.dp
                            )
                            Text(
                                text = WeatherFormatter.formatTemperature(hour.temperatureC, settings.temperatureUnit),
                                style = MaterialTheme.typography.titleMedium,
                                color = AetherTextPrimary
                            )
                            Text(
                                text = "${hour.precipitationProbPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hour.precipitationProbPercent >= 35) AetherCyan else AetherTextMuted
                            )
                        }
                    }
                }
            }
        }

        // Temperature Curve Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
                SectionHeader(
                    title = if (isEn) "12-hour temperature trend" else "Vývoj teploty (12 h)",
                    icon = Icons.Rounded.Thermostat
                )
                Spacer(Modifier.height(14.dp))
                TemperatureCurveChart(
                    hourly = snapshot.hourly,
                    unit = settings.temperatureUnit,
                    timeFormat = settings.timeFormat
                )
            }
        }

        // Quick 2x2 Key Metrics Grid (links to Details)
        item {
            Column(
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricTile(
                        label = if (isEn) "Wind" else "Vítr",
                        value = WeatherFormatter.formatWind(cur.windSpeedKmh, settings.windUnit),
                        sublabel = "${WeatherFormatter.windCompassLabel(cur.windDirectionDeg, settings.language)} · ${
                            if (isEn) "gusts" else "nárazy"
                        } ${WeatherFormatter.formatWind(cur.windGustsKmh, settings.windUnit)}",
                        icon = Icons.Rounded.Air,
                        accent = AetherCyan,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenDetails
                    )
                    MetricTile(
                        label = if (isEn) "Rain chance" else "Šance deště",
                        value = "${snapshot.hourly.firstOrNull()?.precipitationProbPercent ?: 0} %",
                        sublabel = "${String.format(java.util.Locale.US, "%.1f", cur.precipitationMm)} mm ${
                            if (isEn) "currently" else "nyní"
                        }",
                        icon = Icons.Rounded.WaterDrop,
                        accent = AetherCyan,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenDetails
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricTile(
                        label = "UV index",
                        value = String.format(java.util.Locale.US, "%.1f", cur.uvIndex),
                        sublabel = WeatherFormatter.uvCategoryLabel(cur.uvIndex, settings.language),
                        icon = Icons.Rounded.WbSunny,
                        accent = AetherSolarAmber,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenDetails
                    )
                    MetricTile(
                        label = if (isEn) "Humidity" else "Vlhkost",
                        value = "${cur.humidityPercent} %",
                        sublabel = "${if (isEn) "Dew pt" else "Rosný bod"} ${
                            WeatherFormatter.formatTemperature(cur.dewPointC, settings.temperatureUnit)
                        }",
                        icon = Icons.Rounded.Thermostat,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenDetails
                    )
                }
            }
        }

        // Precipitation Probability Chart (honest interpretation note)
        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
                SectionHeader(
                    title = if (isEn) "Precipitation probability" else "Pravděpodobnost srážek",
                    icon = Icons.Rounded.WaterDrop
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isEn) {
                        "Shows chance of precipitation — not certainty of rain."
                    } else {
                        "Hodnota udává procentuální šanci výskytu srážek, nikoli jistotu deště."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = AetherTextMuted
                )
                Spacer(Modifier.height(12.dp))
                PrecipitationBarsChart(hourly = snapshot.hourly, timeFormat = settings.timeFormat)
            }
        }

        // Quick Action Links to Details & Radar
        item {
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassCard(
                    modifier = Modifier.weight(1f).testTag("home_open_radar_card"),
                    onClick = onOpenRadar,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Radar, contentDescription = null, tint = AetherCyan, modifier = Modifier.size(22.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Radar",
                                style = MaterialTheme.typography.titleMedium,
                                color = AetherTextPrimary
                            )
                            Text(
                                text = if (isEn) "Rain movement" else "Pohyb srážek",
                                style = MaterialTheme.typography.bodySmall,
                                color = AetherTextMuted
                            )
                        }
                    }
                }
                GlassCard(
                    modifier = Modifier.weight(1f).testTag("home_open_details_card"),
                    onClick = onOpenDetails,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Air, contentDescription = null, tint = AetherSolarAmber, modifier = Modifier.size(22.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isEn) "Details" else "Detaily",
                                style = MaterialTheme.typography.titleMedium,
                                color = AetherTextPrimary
                            )
                            Text(
                                text = if (isEn) "AQI, models, pressure" else "Tlak, AQI, modely",
                                style = MaterialTheme.typography.bodySmall,
                                color = AetherTextMuted
                            )
                        }
                    }
                }
            }
        }

        // Source Attribution Footer
        item {
            Text(
                text = if (isEn) {
                    "Data: Open-Meteo.com (CC BY 4.0) · Not an official government warning."
                } else {
                    "Zdroj dat: Open-Meteo.com (CC BY 4.0) · Nejde o oficiální výstrahu ČHMÚ."
                },
                style = MaterialTheme.typography.labelSmall,
                color = AetherTextMuted
            )
        }
    }
}
