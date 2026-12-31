package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.AnimationQuality
import com.example.domain.model.AppLanguage
import com.example.domain.model.PowerMode
import com.example.domain.model.PressureUnit
import com.example.domain.model.TemperatureUnit
import com.example.domain.model.TimeFormat
import com.example.domain.model.UserSettings
import com.example.domain.model.WindUnit
import com.example.ui.components.AetherChip
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AetherTextMuted
import com.example.ui.theme.AetherTextPrimary
import com.example.ui.theme.AetherTextSecondary

@Composable
fun SettingsPanel(
    settings: UserSettings,
    cacheCount: Int,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onClearCache: () -> Unit,
    onOpenAbout: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val isEn = settings.language == AppLanguage.EN

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("settings_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = if (isEn) "Back" else "Zpět",
                        tint = AetherTextPrimary
                    )
                }
                Column {
                    Text(
                        text = if (isEn) "Settings" else "Nastavení",
                        style = MaterialTheme.typography.headlineLarge,
                        color = AetherTextPrimary
                    )
                    Text(
                        text = if (isEn) "Units, battery modes, alerts & privacy" else "Jednotky, úspora baterie, soukromí a zdroje dat",
                        style = MaterialTheme.typography.bodySmall,
                        color = AetherTextSecondary
                    )
                }
            }
        }

        // Units Card
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp)) {
                SectionHeader(title = if (isEn) "Units & format" else "Jednotky a formát", icon = Icons.Rounded.Straighten)
                Spacer(Modifier.height(12.dp))
                Text(if (isEn) "Temperature" else "Teplota", style = MaterialTheme.typography.labelMedium, color = AetherTextSecondary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TemperatureUnit.entries.forEach { unit ->
                        AetherChip(
                            text = unit.symbol,
                            selected = settings.temperatureUnit == unit,
                            onClick = { onUpdateSettings { it.copy(temperatureUnit = unit) } },
                            modifier = Modifier.testTag("settings_temp_${unit.name.lowercase()}")
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(if (isEn) "Wind speed" else "Rychlost větru", style = MaterialTheme.typography.labelMedium, color = AetherTextSecondary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WindUnit.entries.forEach { unit ->
                        AetherChip(
                            text = unit.symbol,
                            selected = settings.windUnit == unit,
                            onClick = { onUpdateSettings { it.copy(windUnit = unit) } }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(if (isEn) "Pressure" else "Tlak", style = MaterialTheme.typography.labelMedium, color = AetherTextSecondary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PressureUnit.entries.forEach { unit ->
                        AetherChip(
                            text = unit.symbol,
                            selected = settings.pressureUnit == unit,
                            onClick = { onUpdateSettings { it.copy(pressureUnit = unit) } }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(if (isEn) "Time format" else "Formát času", style = MaterialTheme.typography.labelMedium, color = AetherTextSecondary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AetherChip(
                        text = "24 h",
                        selected = settings.timeFormat == TimeFormat.H24,
                        onClick = { onUpdateSettings { it.copy(timeFormat = TimeFormat.H24) } }
                    )
                    AetherChip(
                        text = "12 h",
                        selected = settings.timeFormat == TimeFormat.H12,
                        onClick = { onUpdateSettings { it.copy(timeFormat = TimeFormat.H12) } }
                    )
                }
            }
        }

        // Power Mode & Performance Card
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp)) {
                SectionHeader(title = if (isEn) "Battery & sync mode" else "Režim baterie a aktualizace", icon = Icons.Rounded.BatterySaver)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (isEn) {
                        "Directly adjusts WorkManager sync interval, cache TTL, radar tile prefetching, and animation limits."
                    } else {
                        "Skutečně mění interval WorkManageru, platnost cache, přednačítání radaru a náročnost animací."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = AetherTextMuted
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PowerMode.entries.forEach { mode ->
                        AetherChip(
                            text = if (isEn) mode.labelEn else mode.labelCs,
                            selected = settings.powerMode == mode,
                            onClick = { onUpdateSettings { it.copy(powerMode = mode) } },
                            modifier = Modifier.testTag("settings_power_${mode.name.lowercase()}")
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${if (isEn) "Background interval" else "Interval na pozadí"}: ${settings.powerMode.refreshIntervalMinutes} min · " +
                        "${if (isEn) "Cache TTL" else "Cache"}: ${settings.powerMode.cacheTtlMinutes} min · " +
                        "${if (isEn) "Radar prefetch" else "Radar prefetch"}: ${settings.powerMode.radarPrefetchFrames}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Visuals & Animation Card
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp)) {
                SectionHeader(title = if (isEn) "Visuals & animations" else "Animace a vzhled", icon = Icons.Rounded.Animation)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AnimationQuality.entries.forEach { q ->
                        AetherChip(
                            text = if (isEn) q.labelEn else q.labelCs,
                            selected = settings.animationQuality == q,
                            onClick = { onUpdateSettings { it.copy(animationQuality = q) } }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                SettingsPanelSwitchRow(
                    title = if (isEn) "Adaptive atmospheric theme" else "Adaptivní motiv podle počasí",
                    subtitle = if (isEn) "Shifts deep navy palette with sky condition" else "Mění tmavé barevné tóny podle situace",
                    checked = settings.adaptiveTheme,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(adaptiveTheme = v) } }
                )
            }
        }

        // Location & Notifications Card
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp)) {
                SectionHeader(title = if (isEn) "Location & notifications" else "Poloha a upozornění", icon = Icons.Rounded.Notifications)
                Spacer(Modifier.height(8.dp))
                SettingsPanelSwitchRow(
                    title = if (isEn) "Automatic location" else "Automatická poloha",
                    subtitle = if (isEn) "Foreground only · balanced power" else "Pouze při používání aplikace",
                    checked = settings.autoLocationEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(autoLocationEnabled = v) } }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 8.dp))
                SettingsPanelSwitchRow(
                    title = if (isEn) "Weather notifications" else "Notifikace upozornění",
                    subtitle = if (isEn) "Evaluate custom alert rules" else "Vyhodnocovat vlastní pravidla",
                    checked = settings.notificationsEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(notificationsEnabled = v) } }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 8.dp))
                SettingsPanelSwitchRow(
                    title = if (isEn) "Quiet hours (${settings.quietHoursStartHour}:00–${settings.quietHoursEndHour}:00)" else "Tichý režim (${settings.quietHoursStartHour}:00–${settings.quietHoursEndHour}:00)",
                    subtitle = if (isEn) "Suppress alerts overnight" else "Potlačit notifikace přes noc",
                    checked = settings.quietHoursEnabled,
                    onCheckedChange = { v -> onUpdateSettings { it.copy(quietHoursEnabled = v) } }
                )
            }
        }

        // Language Card
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp)) {
                SectionHeader(title = if (isEn) "Language" else "Jazyk aplikace", icon = Icons.Rounded.Language)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        AetherChip(
                            text = lang.label,
                            selected = settings.language == lang,
                            onClick = { onUpdateSettings { it.copy(language = lang) } },
                            modifier = Modifier.testTag("settings_lang_${lang.code}")
                        )
                    }
                }
            }
        }

        // Cache & About Card
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp)) {
                SectionHeader(title = if (isEn) "Storage & data attribution" else "Cache, soukromí a zdroje", icon = Icons.Rounded.Info)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isEn) "Cached locations: $cacheCount" else "Uložené lokality v cache: $cacheCount",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AetherTextSecondary
                    )
                    TextButton(onClick = onClearCache) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                        Text(" " + if (isEn) "Clear" else "Smazat")
                    }
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(vertical = 8.dp))
                Text(
                    text = if (isEn) {
                        "• Forecast, Air Quality & Geocoding: Open-Meteo.com (CC BY 4.0) & CAMS\n" +
                            "• Radar tiles: RainViewer API (past ~2h, max native zoom 7)\n" +
                            "• Privacy: No account required. Coordinates are sent over HTTPS directly to Open-Meteo only to fetch forecasts."
                    } else {
                        "• Předpověď, kvalita ovzduší a geokódování: Open-Meteo.com (CC BY 4.0) & CAMS\n" +
                            "• Radarové snímky: RainViewer API (poslední ~2 h, nativní max. zoom 7)\n" +
                            "• Soukromí: Bez účtu a vlastního backendu. Souřadnice se posílají přes HTTPS přímo poskytovateli počasí."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = AetherTextMuted
                )
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = onOpenAbout,
                    modifier = Modifier.align(Alignment.End).testTag("settings_about_button")
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null)
                    Text(" " + if (isEn) "About AETHER" else "O aplikaci")
                }
            }
        }
    }
}

@Composable
private fun SettingsPanelSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = AetherTextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = AetherTextMuted)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
