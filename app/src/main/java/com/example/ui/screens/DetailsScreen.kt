package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.logic.WeatherFormatter
import com.example.domain.model.AppLanguage
import com.example.domain.model.UserSettings
import com.example.domain.model.WeatherUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.MetricTile
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.WindCompassGauge
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherEmerald
import com.example.ui.theme.AetherSolarAmber
import com.example.ui.theme.AetherTextMuted
import com.example.ui.theme.AetherTextPrimary
import com.example.ui.theme.AetherTextSecondary
import com.example.ui.theme.AetherWarningAmber

@Composable
fun DetailsScreen(
    uiState: WeatherUiState,
    settings: UserSettings,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val isEn = settings.language == AppLanguage.EN
    val snapshot = (uiState as? WeatherUiState.Success)?.snapshot

    if (snapshot == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    val cur = snapshot.current
    val today = snapshot.daily.firstOrNull()
    val aq = snapshot.airQuality

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("details_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = if (isEn) "Back" else "Zpět",
                        tint = AetherTextPrimary
                    )
                }
                Column {
                    Text(
                        text = if (isEn) "Atmospheric details" else "Detailní meteorologie",
                        style = MaterialTheme.typography.headlineMedium,
                        color = AetherTextPrimary
                    )
                    Text(
                        text = snapshot.locationName,
                        style = MaterialTheme.typography.bodySmall,
                        color = AetherTextSecondary
                    )
                }
            }
        }

        // Wind compass card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
                SectionHeader(title = if (isEn) "Wind & gusts" else "Vítr a nárazy", icon = Icons.Rounded.Air)
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = WeatherFormatter.formatWind(cur.windSpeedKmh, settings.windUnit),
                            style = MaterialTheme.typography.displayMedium,
                            color = AetherTextPrimary
                        )
                        Text(
                            text = "${if (isEn) "Direction" else "Směr"}: ${
                                WeatherFormatter.windCompassLabel(cur.windDirectionDeg, settings.language)
                            } (${cur.windDirectionDeg}°)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AetherTextSecondary
                        )
                        Text(
                            text = "${if (isEn) "Gusts" else "Nárazy"}: ${
                                WeatherFormatter.formatWind(cur.windGustsKmh, settings.windUnit)
                            }",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AetherCyan
                        )
                    }
                    WindCompassGauge(directionDeg = cur.windDirectionDeg, modifier = Modifier.size(110.dp))
                }
            }
        }

        // Atmospheric parameters grid
        item {
            Column(
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricTile(
                        label = if (isEn) "Sea pressure" else "Tlak (MSL)",
                        value = WeatherFormatter.formatPressure(cur.seaLevelPressureHpa, settings.pressureUnit),
                        sublabel = "${if (isEn) "Surface" else "Povrch"} ${
                            WeatherFormatter.formatPressure(cur.surfacePressureHpa, settings.pressureUnit)
                        }",
                        icon = Icons.Rounded.Compress,
                        accent = AetherCyan,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = if (isEn) "Visibility" else "Viditelnost",
                        value = WeatherFormatter.formatVisibility(cur.visibilityMeters, settings.language),
                        sublabel = "${if (isEn) "Cloud cover" else "Oblačnost"} ${cur.cloudCoverPercent} %",
                        icon = Icons.Rounded.Visibility,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricTile(
                        label = if (isEn) "Dew point" else "Rosný bod",
                        value = WeatherFormatter.formatTemperature(cur.dewPointC, settings.temperatureUnit, true),
                        sublabel = "${if (isEn) "Humidity" else "Vlhkost"} ${cur.humidityPercent} %",
                        icon = Icons.Rounded.WaterDrop,
                        accent = AetherCyan,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "UV index",
                        value = String.format(java.util.Locale.US, "%.1f", cur.uvIndex),
                        sublabel = WeatherFormatter.uvCategoryLabel(cur.uvIndex, settings.language),
                        icon = Icons.Rounded.WbSunny,
                        accent = AetherSolarAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Sunrise / Sunset card
        if (today != null) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
                    SectionHeader(title = if (isEn) "Sun schedule" else "Slunce", icon = Icons.Rounded.WbTwilight)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(if (isEn) "Sunrise" else "Východ slunce", style = MaterialTheme.typography.bodySmall, color = AetherTextMuted)
                            Text(
                                WeatherFormatter.formatIsoHour(today.sunriseIso, settings.timeFormat),
                                style = MaterialTheme.typography.titleLarge,
                                color = AetherSolarAmber
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(if (isEn) "Sunset" else "Západ slunce", style = MaterialTheme.typography.bodySmall, color = AetherTextMuted)
                            Text(
                                WeatherFormatter.formatIsoHour(today.sunsetIso, settings.timeFormat),
                                style = MaterialTheme.typography.titleLarge,
                                color = AetherTextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Air Quality (CAMS via Open-Meteo)
        if (aq != null) {
            item {
                val aqiTint = when {
                    aq.europeanAqi <= 40 -> AetherEmerald
                    aq.europeanAqi <= 60 -> AetherWarningAmber
                    else -> Color(0xFFFB7185)
                }
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
                    SectionHeader(
                        title = if (isEn) "Air quality (CAMS)" else "Kvalita ovzduší (CAMS)",
                        icon = Icons.Rounded.Spa,
                        trailing = {
                            StatusPill(
                                text = "EAQI ${aq.europeanAqi} · ${WeatherFormatter.aqiCategoryLabel(aq.europeanAqi, settings.language)}",
                                tint = aqiTint
                            )
                        }
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        AqStat("PM2.5", "${String.format(java.util.Locale.US, "%.1f", aq.pm25)} µg/m³")
                        AqStat("PM10", "${String.format(java.util.Locale.US, "%.1f", aq.pm10)} µg/m³")
                        AqStat("O₃", "${String.format(java.util.Locale.US, "%.0f", aq.ozone)} µg/m³")
                        AqStat("NO₂", "${String.format(java.util.Locale.US, "%.0f", aq.nitrogenDioxide)} µg/m³")
                    }
                }
            }
        }

        // Weather Model Comparison Card (ECMWF vs DWD ICON vs NOAA GFS)
        if (snapshot.modelComparison.isNotEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
                    SectionHeader(
                        title = if (isEn) "Forecast model comparison (24h)" else "Porovnání modelů (24 h)",
                        icon = Icons.Rounded.CompareArrows
                    )
                    Spacer(Modifier.height(10.dp))
                    snapshot.modelComparison.forEachIndexed { idx, model ->
                        if (idx > 0) HorizontalDivider(color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(model.modelName, style = MaterialTheme.typography.titleSmall, color = AetherTextPrimary, fontWeight = FontWeight.SemiBold)
                                Text(model.provider, style = MaterialTheme.typography.bodySmall, color = AetherTextMuted)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                Text(
                                    "${WeatherFormatter.formatTemperature(model.next24hMinC, settings.temperatureUnit)} / ${
                                        WeatherFormatter.formatTemperature(model.next24hMaxC, settings.temperatureUnit)
                                    }",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AetherSolarAmber
                                )
                                Text(
                                    "${String.format(java.util.Locale.US, "%.1f", model.next24hPrecipMm)} mm",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AetherCyan
                                )
                            }
                        }
                    }
                }
            }
        }

        // Data Quality & Provenance Card
        item {
            GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
                SectionHeader(title = if (isEn) "Data quality & source" else "Kvalita a stáří dat", icon = Icons.Rounded.Info)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${if (isEn) "Provider" else "Poskytovatel"}: ${snapshot.dataSourceName} (CC BY 4.0)\n" +
                        "${if (isEn) "Age" else "Stáří dat"}: ${WeatherFormatter.formatAgeLabel(snapshot.ageMinutes(), settings.language)}\n" +
                        "${if (isEn) "Origin" else "Režim"}: ${if (snapshot.isFromCache) (if (isEn) "Local cache" else "Lokální cache") else (if (isEn) "Live response" else "Čerstvé načtení")}\n" +
                        "${if (isEn) "Cloud cover" else "Oblačnost"}: ${cur.cloudCoverPercent} % · ${if (isEn) "Timezone" else "Časové pásmo"}: ${snapshot.timezone}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AetherTextSecondary
                )
            }
        }
    }
}

@Composable
private fun AqStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = AetherTextMuted)
        Spacer(Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.labelLarge, color = AetherTextPrimary)
    }
}
