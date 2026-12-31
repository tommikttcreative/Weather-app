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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.logic.WeatherFormatter
import com.example.domain.model.AlertConditionType
import com.example.domain.model.AlertHistoryItem
import com.example.domain.model.AlertNotificationMode
import com.example.domain.model.AlertRule
import com.example.domain.model.AppLanguage
import com.example.domain.model.OfficialAlertsStatus
import com.example.domain.model.SavedLocation
import com.example.domain.model.UserSettings
import com.example.ui.components.AetherChip
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherDangerCoral
import com.example.ui.theme.AetherSurface
import com.example.ui.theme.AetherTextMuted
import com.example.ui.theme.AetherTextPrimary
import com.example.ui.theme.AetherTextSecondary
import com.example.ui.theme.AetherWarningAmber
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertsScreen(
    rules: List<AlertRule>,
    history: List<AlertHistoryItem>,
    officialStatus: OfficialAlertsStatus,
    locations: List<SavedLocation>,
    settings: UserSettings,
    onSaveRule: (AlertRule) -> Unit,
    onToggleRule: (Long, Boolean) -> Unit,
    onPauseRule: (Long, Int) -> Unit,
    onDeleteRule: (Long) -> Unit,
    onClearHistory: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }
    val isEn = settings.language == AppLanguage.EN
    var showCreateSheet by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color(0xFF050811),
                modifier = Modifier.navigationBarsPadding().padding(bottom = 12.dp).testTag("alerts_add_rule_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = if (isEn) "Add rule" else "Přidat pravidlo")
            }
        }
    ) { _ ->
        LazyColumn(
            modifier = modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (onBack != null) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("alerts_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = if (isEn) "Back" else "Zpět",
                                tint = AetherTextPrimary
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (isEn) "Alerts" else "Upozornění",
                            style = MaterialTheme.typography.headlineLarge,
                            color = AetherTextPrimary
                        )
                        Text(
                            text = if (isEn) {
                                "Custom rules evaluated locally via WorkManager"
                            } else {
                                "Vlastní pravidla s deduplikací, cooldownem a tichým režimem"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AetherTextSecondary
                        )
                    }
                }
            }

            // Honest Official Warnings Provenance Banner (ČHMÚ separation)
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                    borderColor = AetherWarningAmber.copy(alpha = 0.35f)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = AetherWarningAmber, modifier = Modifier.size(20.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isEn) "Official warnings (ČHMÚ)" else "Oficiální výstrahy (ČHMÚ)",
                                style = MaterialTheme.typography.titleSmall,
                                color = AetherTextPrimary
                            )
                            val desc = when (officialStatus) {
                                is OfficialAlertsStatus.Unavailable -> if (isEn) officialStatus.reasonEn else officialStatus.reasonCs
                                is OfficialAlertsStatus.Available -> "${officialStatus.warnings.size} aktivních výstrah"
                            }
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = AetherTextSecondary)
                            Text(
                                text = if (isEn) {
                                    "Background checks rely on Android WorkManager (min 15 min, not exact-minute push)."
                                } else {
                                    "Poznámka: Kontrola na pozadí běží přes WorkManager (min. 15 min, bez garantovaného času)."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = AetherTextMuted
                            )
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = if (isEn) "My alert rules" else "Moje pravidla",
                    icon = Icons.Rounded.NotificationsActive,
                    modifier = Modifier.widthIn(max = 600.dp)
                )
            }

            items(rules, key = { it.id }) { rule ->
                val isPaused = rule.pausedUntilEpochMs > System.currentTimeMillis()
                GlassCard(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rule.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = AetherTextPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${if (isEn) rule.conditionType.labelEn else rule.conditionType.labelCs} · ${
                                    if (rule.conditionType.isBelowComparison) "≤" else "≥"
                                } ${rule.threshold.roundToInt()} ${rule.conditionType.unit} · ${rule.locationName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = AetherTextSecondary
                            )
                        }
                        Switch(
                            checked = rule.enabled,
                            onCheckedChange = { onToggleRule(rule.id, it) }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = if (isPaused) {
                                if (isEn) "Paused" else "Pozastaveno"
                            } else {
                                "${rule.startHour}:00–${rule.endHour}:00 · ${if (isEn) rule.notificationMode.labelEn else rule.notificationMode.labelCs}"
                            },
                            tint = if (isPaused) AetherWarningAmber else AetherCyan
                        )
                        Row {
                            IconButton(
                                onClick = { onPauseRule(rule.id, if (isPaused) 0 else 6) }
                            ) {
                                Icon(
                                    Icons.Rounded.PauseCircleOutline,
                                    contentDescription = if (isPaused) "Obnovit" else "Pozastavit na 6 h",
                                    tint = if (isPaused) AetherWarningAmber else AetherTextMuted
                                )
                            }
                            IconButton(onClick = { onDeleteRule(rule.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = if (isEn) "Delete rule" else "Smazat pravidlo",
                                    tint = AetherDangerCoral.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

            // History section
            item {
                SectionHeader(
                    title = if (isEn) "Trigger history" else "Historie upozornění",
                    icon = Icons.Rounded.History,
                    modifier = Modifier.widthIn(max = 600.dp),
                    trailing = {
                        if (history.isNotEmpty()) {
                            TextButton(onClick = onClearHistory) {
                                Text(if (isEn) "Clear" else "Vymazat")
                            }
                        }
                    }
                )
            }

            if (history.isEmpty()) {
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
                        Text(
                            text = if (isEn) {
                                "No triggered alerts yet. Rules evaluate automatically when weather refreshes."
                            } else {
                                "Zatím žádná spuštěná upozornění. Pravidla se vyhodnocují automaticky při aktualizaci počasí."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AetherTextMuted
                        )
                    }
                }
            } else {
                items(history, key = { it.id }) { item ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall, color = AetherTextPrimary)
                            Text(
                                WeatherFormatter.formatEpochTime(item.triggeredAtEpochMs / 1000L, settings),
                                style = MaterialTheme.typography.labelSmall,
                                color = AetherTextMuted
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(item.message, style = MaterialTheme.typography.bodySmall, color = AetherTextSecondary)
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        CreateAlertRuleSheet(
            locations = locations,
            settings = settings,
            onDismiss = { showCreateSheet = false },
            onSave = { rule ->
                onRequestNotificationPermission()
                onSaveRule(rule)
                showCreateSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateAlertRuleSheet(
    locations: List<SavedLocation>,
    settings: UserSettings,
    onDismiss: () -> Unit,
    onSave: (AlertRule) -> Unit
) {
    val isEn = settings.language == AppLanguage.EN
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedType by remember { mutableStateOf(AlertConditionType.RAIN_PROBABILITY) }
    var threshold by remember { mutableDoubleStateOf(selectedType.defaultThreshold) }
    var selectedMode by remember { mutableStateOf(AlertNotificationMode.NOTIFICATION) }
    var selectedLocationKey by remember { mutableStateOf("all") }
    var selectedLocationName by remember { mutableStateOf(if (isEn) "All locations" else "Všechny lokality") }
    var customName by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AetherSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isEn) "New alert rule" else "Nové pravidlo upozornění",
                style = MaterialTheme.typography.headlineMedium,
                color = AetherTextPrimary
            )
            Text(if (isEn) "Condition" else "Podmínka", style = MaterialTheme.typography.labelMedium, color = AetherTextSecondary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AlertConditionType.entries) { type ->
                    AetherChip(
                        text = if (isEn) type.labelEn else type.labelCs,
                        selected = selectedType == type,
                        onClick = {
                            selectedType = type
                            threshold = type.defaultThreshold
                        }
                    )
                }
            }

            if (selectedType != AlertConditionType.THUNDERSTORM && selectedType != AlertConditionType.WEATHER_CHANGE) {
                val (minVal, maxVal) = when (selectedType) {
                    AlertConditionType.RAIN_PROBABILITY -> 10f to 100f
                    AlertConditionType.PRECIPITATION_MM, AlertConditionType.SNOW -> 0.5f to 25f
                    AlertConditionType.TEMPERATURE_BELOW, AlertConditionType.FROST -> -20f to 10f
                    AlertConditionType.TEMPERATURE_ABOVE -> 15f to 45f
                    AlertConditionType.TEMPERATURE_DROP -> 2f to 15f
                    AlertConditionType.WIND_SPEED, AlertConditionType.WIND_GUSTS -> 15f to 120f
                    AlertConditionType.UV_INDEX -> 2f to 12f
                    else -> 0f to 10f
                }
                Text(
                    text = "${if (isEn) "Threshold" else "Prahová hodnota"}: ${threshold.roundToInt()} ${selectedType.unit}",
                    style = MaterialTheme.typography.titleSmall,
                    color = AetherCyan
                )
                Slider(
                    value = threshold.toFloat().coerceIn(minVal, maxVal),
                    onValueChange = { threshold = it.toDouble() },
                    valueRange = minVal..maxVal
                )
            }

            OutlinedTextField(
                value = customName,
                onValueChange = { customName = it },
                label = { Text(if (isEn) "Rule name (optional)" else "Název pravidla (volitelné)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Text(if (isEn) "Location" else "Lokalita", style = MaterialTheme.typography.labelMedium, color = AetherTextSecondary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    AetherChip(
                        text = if (isEn) "All" else "Všechny",
                        selected = selectedLocationKey == "all",
                        onClick = {
                            selectedLocationKey = "all"
                            selectedLocationName = if (isEn) "All locations" else "Všechny lokality"
                        }
                    )
                }
                items(locations) { loc ->
                    AetherChip(
                        text = loc.name,
                        selected = selectedLocationKey == loc.locationKey,
                        onClick = {
                            selectedLocationKey = loc.locationKey
                            selectedLocationName = loc.name
                        }
                    )
                }
            }

            Text(if (isEn) "Delivery" else "Způsob upozornění", style = MaterialTheme.typography.labelMedium, color = AetherTextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AlertNotificationMode.entries.forEach { mode ->
                    AetherChip(
                        text = if (isEn) mode.labelEn else mode.labelCs,
                        selected = selectedMode == mode,
                        onClick = { selectedMode = mode }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text(if (isEn) "Cancel" else "Zrušit")
                }
                Button(
                    onClick = {
                        val fallbackTitle = "${if (isEn) selectedType.labelEn else selectedType.labelCs} (${threshold.roundToInt()} ${selectedType.unit})"
                        onSave(
                            AlertRule(
                                name = customName.ifBlank { fallbackTitle },
                                conditionType = selectedType,
                                threshold = threshold,
                                locationKey = selectedLocationKey,
                                locationName = selectedLocationName,
                                notificationMode = selectedMode
                            )
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("alerts_save_rule_button")
                ) {
                    Text(if (isEn) "Save rule" else "Uložit")
                }
            }
        }
    }
}
