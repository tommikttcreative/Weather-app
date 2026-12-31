package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppLanguage
import com.example.domain.model.GeocodingResult
import com.example.domain.model.SavedLocation
import com.example.domain.model.UserSettings
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherTextMuted
import com.example.ui.theme.AetherTextPrimary
import com.example.ui.theme.AetherTextSecondary

/**
 * Custom liquid frosted glass overlay side menu (~85% phone width, capped at 380.dp on tablets).
 * Not a generic Material NavigationDrawer.
 */
@Composable
fun FrostedGlassDrawer(
    visible: Boolean,
    locations: List<SavedLocation>,
    activeLocationKey: String,
    searchQuery: String,
    searchResults: List<GeocodingResult>,
    isSearching: Boolean,
    hasLocationPermission: Boolean,
    settings: UserSettings,
    onDismiss: () -> Unit,
    onSelectLocation: (SavedLocation) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onAddFavorite: (GeocodingResult) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onMoveFavorite: (String, Boolean) -> Unit,
    onSetDefault: (String) -> Unit,
    onRequestLocationPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEn = settings.language == AppLanguage.EN
    var showSearch by remember { mutableStateOf(false) }
    var editMode by remember { mutableStateOf(false) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }

    BackHandler(enabled = visible) {
        if (showSearch) {
            showSearch = false
            onSearchQueryChange("")
        } else {
            onDismiss()
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val drawerWidth = (maxWidth * 0.85f).coerceAtMost(380.dp)

        // Dark translucent scrim
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(AetherMotion.DrawerDurationMs, easing = AetherMotion.SmoothEase)),
            exit = fadeOut(tween(240))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xA602060F))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                    .testTag("frosted_drawer_scrim")
            )
        }

        // Liquid Frosted Side Panel
        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(
                animationSpec = tween(AetherMotion.DrawerDurationMs, easing = AetherMotion.SmoothEase),
                initialOffsetX = { -it }
            ) + fadeIn(tween(260)),
            exit = slideOutHorizontally(
                animationSpec = tween(260, easing = AetherMotion.SmoothEase),
                targetOffsetX = { -it }
            ) + fadeOut(tween(200))
        ) {
            val panelShape = RoundedCornerShape(topEnd = 32.dp, bottomEnd = 32.dp)
            val glassBrush = Brush.verticalGradient(
                0.0f to Color(0xF00B162C),
                0.45f to Color(0xE8071022),
                1.0f to Color(0xF2050B16)
            )
            val borderBrush = Brush.linearGradient(
                0.0f to Color.White.copy(alpha = 0.30f),
                0.5f to AetherCyan.copy(alpha = 0.22f),
                1.0f to Color.White.copy(alpha = 0.08f)
            )

            Column(
                modifier = Modifier
                    .width(drawerWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        translationX = dragOffsetX.coerceAtMost(0f)
                    }
                    .clip(panelShape)
                    .background(glassBrush)
                    .border(width = 1.dp, brush = borderBrush, shape = panelShape)
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (dragOffsetX < -120f) onDismiss()
                                dragOffsetX = 0f
                            },
                            onDragCancel = { dragOffsetX = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                dragOffsetX = (dragOffsetX + dragAmount).coerceAtMost(0f)
                            }
                        )
                    }
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .testTag("frosted_glass_drawer")
            ) {
                // Top Brand Header + Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AetherLogoMark(iconSize = 24.dp, showWordmark = true)
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("drawer_close_button")) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (isEn) "Close menu" else "Zavřít menu",
                            tint = AetherTextSecondary
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Section header: "Moje místa" + Add button + Reorder toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isEn) "My Places" else "Moje místa",
                        style = MaterialTheme.typography.headlineMedium,
                        color = AetherTextPrimary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (locations.isNotEmpty()) {
                            IconButton(
                                onClick = { editMode = !editMode },
                                modifier = Modifier.testTag("drawer_edit_locations_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = if (isEn) "Reorder or delete" else "Upravit místa",
                                    tint = if (editMode) AetherCyan else AetherTextMuted,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Surface(
                            onClick = { showSearch = !showSearch },
                            shape = CircleShape,
                            color = AetherCyan.copy(alpha = 0.20f),
                            modifier = Modifier.size(48.dp).testTag("drawer_add_location_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = if (isEn) "Add location" else "Přidat lokalitu",
                                    tint = AetherCyan
                                )
                            }
                        }
                    }
                }

                // Inline debounced search
                AnimatedVisibility(visible = showSearch) {
                    Column(modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)) {
                        LocationSearch(
                            query = searchQuery,
                            results = searchResults,
                            isSearching = isSearching,
                            language = settings.language,
                            onQueryChange = onSearchQueryChange,
                            onResultSelected = { res ->
                                onAddFavorite(res)
                                showSearch = false
                            },
                            onClose = {
                                showSearch = false
                                onSearchQueryChange("")
                            }
                        )
                    }
                }

                if (!hasLocationPermission) {
                    TextButton(
                        onClick = onRequestLocationPermission,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("drawer_enable_gps_button")
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = AetherCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isEn) "Enable automatic location" else "Povolit automatickou polohu",
                            style = MaterialTheme.typography.labelLarge,
                            color = AetherCyan
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Saved Locations Scrollable List
                val favorites = locations.filter { !it.isCurrentAuto }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 14.dp)
                ) {
                    if (locations.isEmpty()) {
                        item {
                            Text(
                                text = if (isEn) {
                                    "Tap + above to search and save cities."
                                } else {
                                    "Klepni na + výše pro vyhledání a uložení měst."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = AetherTextMuted,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        }
                    } else {
                        itemsIndexed(locations, key = { _, loc -> loc.locationKey }) { _, loc ->
                            val favIdx = favorites.indexOfFirst { it.locationKey == loc.locationKey }
                            LocationWeatherItem(
                                location = loc,
                                isActive = loc.locationKey == activeLocationKey,
                                showEditControls = editMode,
                                canMoveUp = favIdx > 0,
                                canMoveDown = favIdx in 0 until favorites.lastIndex,
                                settings = settings,
                                onSelect = {
                                    onSelectLocation(loc)
                                    onDismiss()
                                },
                                onSetDefault = { onSetDefault(loc.locationKey) },
                                onMoveUp = { onMoveFavorite(loc.locationKey, true) },
                                onMoveDown = { onMoveFavorite(loc.locationKey, false) },
                                onDelete = { onRemoveFavorite(loc.locationKey) }
                            )
                        }
                    }
                }

                // Anchored Bottom Menu Footer (separated cleanly from locations)
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                Spacer(Modifier.height(8.dp))

                DrawerFooterAction(
                    icon = Icons.Rounded.Notifications,
                    label = if (isEn) "Alerts" else "Upozornění",
                    onClick = {
                        onDismiss()
                        onOpenAlerts()
                    },
                    testTag = "drawer_alerts_button"
                )
                DrawerFooterAction(
                    icon = Icons.Rounded.Settings,
                    label = if (isEn) "Settings" else "Nastavení",
                    onClick = {
                        onDismiss()
                        onOpenSettings()
                    },
                    testTag = "drawer_settings_button"
                )
                DrawerFooterAction(
                    icon = Icons.Rounded.Info,
                    label = if (isEn) "About AETHER" else "O aplikaci",
                    onClick = {
                        onDismiss()
                        onOpenAbout()
                    },
                    testTag = "drawer_about_button"
                )
            }
        }
    }
}

@Composable
private fun DrawerFooterAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = AetherTextSecondary, modifier = Modifier.size(20.dp))
        Text(text = label, style = MaterialTheme.typography.titleSmall, color = AetherTextPrimary, fontWeight = FontWeight.Medium)
    }
}
