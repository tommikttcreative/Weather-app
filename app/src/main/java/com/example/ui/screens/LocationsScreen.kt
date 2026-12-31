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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.logic.WeatherFormatter
import com.example.domain.model.AppLanguage
import com.example.domain.model.GeocodingResult
import com.example.domain.model.SavedLocation
import com.example.domain.model.UserSettings
import com.example.domain.model.WeatherCondition
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.WeatherGlyph
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherGlassBorder
import com.example.ui.theme.AetherTextMuted
import com.example.ui.theme.AetherTextPrimary
import com.example.ui.theme.AetherTextSecondary

@Composable
fun LocationsScreen(
    locations: List<SavedLocation>,
    selectedLocationKey: String,
    searchQuery: String,
    searchResults: List<GeocodingResult>,
    isSearching: Boolean,
    hasLocationPermission: Boolean,
    locationStatusNote: String?,
    settings: UserSettings,
    onSearchQueryChange: (String) -> Unit,
    onAddFavorite: (GeocodingResult) -> Unit,
    onSelectLocation: (SavedLocation) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRefreshCurrentLocation: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val isEn = settings.language == AppLanguage.EN
    val currentAuto = locations.firstOrNull { it.isCurrentAuto }
    val favorites = locations.filter { !it.isCurrentAuto }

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
                IconButton(onClick = onBack, modifier = Modifier.testTag("locations_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = if (isEn) "Back" else "Zpět", tint = AetherTextPrimary)
                }
                Text(
                    text = if (isEn) "Locations" else "Lokality",
                    style = MaterialTheme.typography.headlineMedium,
                    color = AetherTextPrimary
                )
            }
        }

        // City Search Box (Open-Meteo Geocoding API)
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text(if (isEn) "Search city or town…" else "Hledat město nebo obec…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (isSearching) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                },
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AetherCyan,
                    unfocusedBorderColor = AetherGlassBorder,
                    focusedContainerColor = Color.White.copy(alpha = 0.06f),
                    unfocusedContainerColor = Color.White.copy(alpha = 0.04f)
                ),
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp).testTag("locations_search_input")
            )
        }

        if (searchResults.isNotEmpty()) {
            item {
                SectionHeader(
                    title = if (isEn) "Search results" else "Výsledky hledání",
                    icon = Icons.Rounded.AddLocationAlt,
                    modifier = Modifier.widthIn(max = 600.dp)
                )
            }
            items(searchResults) { result ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                    onClick = { onAddFavorite(result) },
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(result.name, style = MaterialTheme.typography.titleMedium, color = AetherTextPrimary)
                            Text(
                                result.displayRegion,
                                style = MaterialTheme.typography.bodySmall,
                                color = AetherTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(Icons.Rounded.AddLocationAlt, contentDescription = "Přidat", tint = AetherCyan)
                    }
                }
            }
        }

        // Current Automatic Location Section (separated cleanly from favorites)
        item {
            SectionHeader(
                title = if (isEn) "Automatic location" else "Automatická poloha",
                icon = Icons.Rounded.MyLocation,
                modifier = Modifier.widthIn(max = 600.dp)
            )
        }

        item {
            GlassCard(
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                borderColor = if (selectedLocationKey == "auto") AetherCyan.copy(alpha = 0.5f) else AetherGlassBorder,
                onClick = if (currentAuto != null) ({ onSelectLocation(currentAuto) }) else null
            ) {
                if (hasLocationPermission) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentAuto?.name ?: if (isEn) "Detecting area…" else "Zjišťuji oblast…",
                                style = MaterialTheme.typography.titleLarge,
                                color = AetherTextPrimary
                            )
                            Text(
                                text = if (isEn) {
                                    "Balanced power · updates only on significant move"
                                } else {
                                    "Úsporný režim polohy · bez trvalého sledování GPS"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = AetherTextMuted
                            )
                        }
                        IconButton(
                            onClick = onRefreshCurrentLocation,
                            modifier = Modifier.testTag("locations_refresh_gps_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = if (isEn) "Refresh location" else "Obnovit polohu", tint = AetherCyan)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (isEn) "Automatic detection is off" else "Automatická poloha není povolena",
                            style = MaterialTheme.typography.titleMedium,
                            color = AetherTextPrimary
                        )
                        Text(
                            text = if (isEn) {
                                "AETHER uses approximate location only while the app is open to show local weather. You can also search cities manually."
                            } else {
                                "AETHER používá přibližnou polohu pouze při používání aplikace pro zobrazení místního počasí. Města můžeš kdykoliv vyhledat i ručně bez oprávnění."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AetherTextSecondary
                        )
                        Button(
                            onClick = onRequestLocationPermission,
                            modifier = Modifier.testTag("locations_grant_permission_button")
                        ) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(if (isEn) "Enable location" else "Povolit polohu")
                        }
                    }
                }

                if (locationStatusNote != null) {
                    Spacer(Modifier.height(8.dp))
                    StatusPill(text = locationStatusNote, tint = AetherCyan)
                }
            }
        }

        // Favorite Cities Section
        item {
            SectionHeader(
                title = if (isEn) "Favorite places" else "Oblíbená místa",
                icon = Icons.Rounded.LocationOn,
                modifier = Modifier.widthIn(max = 600.dp)
            )
        }

        if (favorites.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)) {
                    Text(
                        text = if (isEn) {
                            "Search above to save your favorite cities for instant offline access."
                        } else {
                            "Vyhledej města výše a ulož si je pro okamžitý přístup a offline režim."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = AetherTextSecondary
                    )
                }
            }
        } else {
            items(favorites, key = { it.locationKey }) { loc ->
                val isSelected = loc.locationKey == selectedLocationKey
                GlassCard(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                    borderColor = if (isSelected) AetherCyan.copy(alpha = 0.55f) else AetherGlassBorder,
                    onClick = { onSelectLocation(loc) },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (loc.cachedWmoCode != null) {
                            WeatherGlyph(
                                category = WeatherCondition.fromWmoCode(loc.cachedWmoCode, loc.cachedIsDay).category,
                                isDay = loc.cachedIsDay,
                                size = 30.dp
                            )
                        } else {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = AetherTextMuted, modifier = Modifier.size(26.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = loc.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AetherTextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (isSelected) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = AetherCyan, modifier = Modifier.size(15.dp))
                                }
                            }
                            Text(
                                text = listOf(loc.region, loc.country).filter { it.isNotBlank() }.joinToString(", "),
                                style = MaterialTheme.typography.bodySmall,
                                color = AetherTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (loc.cachedTempC != null) {
                            Text(
                                text = WeatherFormatter.formatTemperature(loc.cachedTempC, settings.temperatureUnit),
                                style = MaterialTheme.typography.titleLarge,
                                color = AetherTextPrimary
                            )
                        }
                        IconButton(onClick = { onRemoveFavorite(loc.locationKey) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = if (isEn) "Remove" else "Odstranit", tint = AetherTextMuted)
                        }
                    }
                }
            }
        }
    }
}
