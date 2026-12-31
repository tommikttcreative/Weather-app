package com.example.ui.components

import android.animation.ValueAnimator
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.AnimationQuality
import com.example.domain.model.AppLanguage
import com.example.domain.model.GeocodingResult
import com.example.domain.model.SavedLocation
import com.example.domain.model.UserSettings
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherTextMuted
import com.example.ui.theme.AetherTextPrimary
import com.example.ui.theme.AetherTextSecondary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Single coordinated spring-driven state powering both the defocused background dashboard
 * and the incoming frosted sidebar layer so drag gestures and animated transitions stay 1:1 synced.
 */
@Stable
class AetherSidebarState(
    private val scope: CoroutineScope,
    initialOpen: Boolean = false
) {
    val progressAnim = Animatable(if (initialOpen) 1f else 0f)

    val progress: Float
        get() = progressAnim.value

    val isOpen: Boolean
        get() = progressAnim.value > 0.5f

    val isVisible: Boolean by derivedStateOf { progressAnim.value > 0.002f }

    private val openSpring = spring<Float>(
        dampingRatio = 0.88f,
        stiffness = 300f,
        visibilityThreshold = 0.001f
    )

    private val closeSpring = spring<Float>(
        dampingRatio = 0.92f,
        stiffness = 340f,
        visibilityThreshold = 0.001f
    )

    fun open(initialVelocity: Float = 0f) {
        scope.launch {
            progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = openSpring,
                initialVelocity = initialVelocity
            )
        }
    }

    fun close(initialVelocity: Float = 0f) {
        scope.launch {
            progressAnim.animateTo(
                targetValue = 0f,
                animationSpec = closeSpring,
                initialVelocity = initialVelocity
            )
        }
    }

    fun snapTo(fraction: Float) {
        if (!fraction.isFinite()) return
        scope.launch {
            progressAnim.snapTo(fraction.coerceIn(0f, 1f))
        }
    }

    fun settle(velocityPxPerSec: Float, drawerWidthPx: Float) {
        val normVelocity = if (drawerWidthPx > 0f) velocityPxPerSec / drawerWidthPx else 0f
        val shouldOpen = when {
            normVelocity > 0.7f -> true
            normVelocity < -0.7f -> false
            else -> progressAnim.value >= 0.38f
        }
        if (shouldOpen) open(normVelocity.coerceAtLeast(0f))
        else close(normVelocity.coerceAtMost(0f))
    }

    fun snapClosedImmediate() {
        scope.launch {
            progressAnim.snapTo(0f)
        }
    }
}

@Composable
fun rememberAetherSidebarState(initialOpen: Boolean = false): AetherSidebarState {
    val scope = rememberCoroutineScope()
    return remember(scope) { AetherSidebarState(scope, initialOpen) }
}

/**
 * Grok iOS (early 2025)-inspired layered sidebar container.
 *
 * The background content is rendered in its own GPU layer with progressive real Android RenderEffect
 * blur (API 31+), depth scale-down, right-shift, corner rounding, and fade — completely separated
 * from the translucent frosted-glass sidebar layer gliding in from the left.
 */
@Composable
fun AetherSidebarLayout(
    state: AetherSidebarState,
    isAppActive: Boolean,
    locations: List<SavedLocation>,
    activeLocationKey: String,
    searchQuery: String,
    searchResults: List<GeocodingResult>,
    isSearching: Boolean,
    hasLocationPermission: Boolean,
    settings: UserSettings,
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
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val isEn = settings.language == AppLanguage.EN
    val animQuality = settings.effectiveAnimationQuality
    val systemAnimEnabled = remember {
        runCatching { ValueAnimator.areAnimatorsEnabled() }.getOrDefault(true)
    }
    val supportsRealBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        animQuality != AnimationQuality.OFF

    var showSearch by remember { mutableStateOf(false) }
    var editMode by remember { mutableStateOf(false) }

    BackHandler(enabled = state.isVisible) {
        if (showSearch) {
            showSearch = false
            onSearchQueryChange("")
        } else {
            state.close()
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val screenWidthPx = with(density) { maxWidth.toPx() }
        val drawerWidthDp: Dp = (maxWidth * 0.84f).coerceIn(288.dp, 386.dp)
        val drawerWidthPx = with(density) { drawerWidthDp.toPx() }
        val edgeSwipeWidthPx = with(density) { 30.dp.toPx() }
        val maxCornerPx = with(density) { 32.dp.toPx() }
        val maxBlurPx = with(density) { 24.dp.toPx() }
        val p = state.progress

        // ──────────────────────────────────────────────────────────────────
        // LAYER 1: Underlying Weather Dashboard (separate GPU RenderNode)
        // Progressive true RenderEffect blur + depth scale + shift + dim
        // ──────────────────────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val easeP = if (p.isFinite()) p.coerceIn(0f, 1f) else 0f
                    val scale = 1f - (0.115f * easeP)
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                    // Shift right so a clear defocused strip remains visible on the trailing side
                    val maxShift = (screenWidthPx * 0.74f).coerceAtLeast(0f)
                    translationX = easeP * (drawerWidthPx * 0.78f).coerceIn(0f, maxShift)
                    alpha = if (supportsRealBlur) {
                        1f - (0.28f * easeP)
                    } else {
                        // Deeper fade fallback when RenderEffect blur is unavailable
                        1f - (0.50f * easeP)
                    }
                    if (easeP > 0.005f) {
                        clip = true
                        shape = RoundedCornerShape((maxCornerPx * easeP).coerceAtLeast(0f).toDp())
                    }
                    renderEffect = if (supportsRealBlur && easeP > 0.02f && maxBlurPx.isFinite() && maxBlurPx >= 1f) {
                        val blurRadius = (maxBlurPx * easeP).coerceAtLeast(1f)
                        if (blurRadius.isFinite()) {
                            RenderEffect
                                .createBlurEffect(blurRadius, blurRadius, Shader.TileMode.CLAMP)
                                .asComposeRenderEffect()
                        } else null
                    } else {
                        null
                    }
                }
        ) {
            content()

            // Progressive depth veil / fallback scrim over the underlying screen
            if (p > 0.002f) {
                val veilAlpha = if (supportsRealBlur) 0.44f * p else 0.72f * p
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to Color(0xFF020711).copy(alpha = veilAlpha * 1.15f),
                                0.65f to Color(0xFF030A18).copy(alpha = veilAlpha * 0.92f),
                                1.0f to Color(0xFF040D1E).copy(alpha = veilAlpha * 0.72f)
                            )
                        )
                )
            }
        }

        // Invisible left-edge drag zone to smoothly pull open the sidebar from anywhere on the edge
        if (!state.isVisible) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(with(density) { edgeSwipeWidthPx.toDp() })
                    .fillMaxHeight()
                    .pointerInput(drawerWidthPx) {
                        var dragAccum = 0f
                        var lastVelocity = 0f
                        detectHorizontalDragGestures(
                            onDragStart = {
                                dragAccum = 0f
                                lastVelocity = 0f
                            },
                            onDragEnd = { state.settle(lastVelocity, drawerWidthPx) },
                            onDragCancel = { state.close() },
                            onHorizontalDrag = { change, dragAmount ->
                                if (drawerWidthPx <= 0f || !dragAmount.isFinite()) return@detectHorizontalDragGestures
                                change.consume()
                                dragAccum = (dragAccum + dragAmount).coerceIn(0f, drawerWidthPx)
                                lastVelocity = dragAmount * 60f
                                state.snapTo(dragAccum / drawerWidthPx)
                            }
                        )
                    }
            )
        }

        // ──────────────────────────────────────────────────────────────────
        // LAYER 2: Interactive Scrim (tap outside on exposed edge to close)
        // ──────────────────────────────────────────────────────────────────
        if (state.isVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF01050D).copy(alpha = 0.28f * p))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            showSearch = false
                            onSearchQueryChange("")
                            state.close()
                        }
                    )
                    .pointerInput(drawerWidthPx) {
                        var lastVelocity = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { lastVelocity = 0f },
                            onDragEnd = { state.settle(lastVelocity, drawerWidthPx) },
                            onDragCancel = { state.settle(0f, drawerWidthPx) },
                            onHorizontalDrag = { change, dragAmount ->
                                if (drawerWidthPx <= 0f || !dragAmount.isFinite()) return@detectHorizontalDragGestures
                                change.consume()
                                lastVelocity = dragAmount * 60f
                                state.snapTo(state.progress + (dragAmount / drawerWidthPx))
                            }
                        )
                    }
                    .testTag("frosted_drawer_scrim")
            )
        }

        // ──────────────────────────────────────────────────────────────────
        // LAYER 3: Frosted Glass Sidebar Plane + Signature Blue Glow
        // ──────────────────────────────────────────────────────────────────
        if (state.isVisible) {
            FrostedSidebarPanel(
                drawerWidth = drawerWidthDp,
                progress = p,
                animateGlow = isAppActive && systemAnimEnabled && animQuality != AnimationQuality.OFF,
                supportsRealBlur = supportsRealBlur,
                locations = locations,
                activeLocationKey = activeLocationKey,
                searchQuery = searchQuery,
                searchResults = searchResults,
                isSearching = isSearching,
                showSearch = showSearch,
                editMode = editMode,
                hasLocationPermission = hasLocationPermission,
                settings = settings,
                onToggleSearch = {
                    showSearch = !showSearch
                    if (!showSearch) onSearchQueryChange("")
                },
                onToggleEdit = { editMode = !editMode },
                onClose = {
                    showSearch = false
                    onSearchQueryChange("")
                    state.close()
                },
                onSelectLocation = { loc ->
                    onSelectLocation(loc)
                    showSearch = false
                    onSearchQueryChange("")
                    state.close()
                },
                onSearchQueryChange = onSearchQueryChange,
                onAddFavorite = { res ->
                    onAddFavorite(res)
                    showSearch = false
                    state.close()
                },
                onRemoveFavorite = onRemoveFavorite,
                onMoveFavorite = onMoveFavorite,
                onSetDefault = onSetDefault,
                onRequestLocationPermission = onRequestLocationPermission,
                onOpenSettings = {
                    state.close()
                    onOpenSettings()
                },
                onOpenAlerts = {
                    state.close()
                    onOpenAlerts()
                },
                onOpenAbout = {
                    state.close()
                    onOpenAbout()
                },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .graphicsLayer {
                        translationX = -(1f - p) * drawerWidthPx * 0.96f
                        alpha = (0.35f + 0.65f * p).coerceIn(0f, 1f)
                    }
                    .pointerInput(drawerWidthPx) {
                        var lastVelocity = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { lastVelocity = 0f },
                            onDragEnd = { state.settle(lastVelocity, drawerWidthPx) },
                            onDragCancel = { state.settle(0f, drawerWidthPx) },
                            onHorizontalDrag = { change, dragAmount ->
                                if (drawerWidthPx <= 0f || !dragAmount.isFinite()) return@detectHorizontalDragGestures
                                change.consume()
                                lastVelocity = dragAmount * 60f
                                state.snapTo(state.progress + (dragAmount / drawerWidthPx))
                            }
                        )
                    }
            )
        }
    }
}

@Composable
private fun FrostedSidebarPanel(
    drawerWidth: Dp,
    progress: Float,
    animateGlow: Boolean,
    supportsRealBlur: Boolean,
    locations: List<SavedLocation>,
    activeLocationKey: String,
    searchQuery: String,
    searchResults: List<GeocodingResult>,
    isSearching: Boolean,
    showSearch: Boolean,
    editMode: Boolean,
    hasLocationPermission: Boolean,
    settings: UserSettings,
    onToggleSearch: () -> Unit,
    onToggleEdit: () -> Unit,
    onClose: () -> Unit,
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

    // Controlled deep navy frosted glass — translucent where RenderEffect blur shows underneath
    val glassFill = Brush.verticalGradient(
        0.0f to Color(if (supportsRealBlur) 0xBA061224 else 0xEC061122),
        0.38f to Color(if (supportsRealBlur) 0xB0071122 else 0xE8071020),
        1.0f to Color(if (supportsRealBlur) 0xC6040914 else 0xF4040914)
    )
    // Subtle reflective sheen diagonally across the frosted glass pane
    val sheenFill = Brush.linearGradient(
        0.0f to Color(0xFF38BDF8).copy(alpha = 0.08f),
        0.35f to Color.White.copy(alpha = 0.03f),
        0.75f to Color.Transparent,
        1.0f to Color(0xFF0EA5E9).copy(alpha = 0.04f)
    )
    // Delicate trailing edge highlight for physical glass depth
    val trailingRim = Brush.verticalGradient(
        0.0f to Color(0xFF7DD3FC).copy(alpha = 0.24f * progress),
        0.3f to Color.White.copy(alpha = 0.14f * progress),
        0.75f to Color.White.copy(alpha = 0.07f * progress),
        1.0f to Color(0xFF38BDF8).copy(alpha = 0.10f * progress)
    )

    Box(
        modifier = modifier
            .width(drawerWidth)
            .fillMaxHeight()
            .background(glassFill)
            .background(sheenFill)
            .testTag("frosted_glass_drawer")
    ) {
        // Signature animated deep-blue / cyan radial glow at the top of the sidebar
        SignatureBlueGlow(
            animate = animateGlow,
            intensity = progress,
            modifier = Modifier
                .fillMaxWidth()
                .height(270.dp)
                .align(Alignment.TopCenter)
        )

        // Subtle trailing 1.dp glass edge highlight fading cleanly at the seam
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(1.dp)
                .background(trailingRim)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            // Top: AETHER Branding + Close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AetherLogoMark(iconSize = 24.dp, showWordmark = true)
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("drawer_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = if (isEn) "Close menu" else "Zavřít menu",
                        tint = AetherTextSecondary.copy(alpha = 0.9f),
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Section Header: "Moje místa" + Edit + Add
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isEn) "My Places" else "Moje místa",
                    style = MaterialTheme.typography.titleLarge,
                    color = AetherTextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (locations.isNotEmpty()) {
                        IconButton(
                            onClick = onToggleEdit,
                            modifier = Modifier.testTag("drawer_edit_locations_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = if (isEn) "Reorder or delete" else "Upravit místa",
                                tint = if (editMode) AetherCyan else AetherTextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = onToggleSearch,
                        shape = CircleShape,
                        color = if (showSearch) AetherCyan.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f),
                        modifier = Modifier.size(48.dp).testTag("drawer_add_location_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (showSearch) Icons.Rounded.Close else Icons.Rounded.Add,
                                contentDescription = if (isEn) "Add location" else "Přidat lokalitu",
                                tint = if (showSearch) AetherCyan else AetherTextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Inline Search Panel
            AnimatedVisibility(
                visible = showSearch,
                enter = expandVertically(tween(240, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(200)) + fadeOut(tween(140))
            ) {
                Column(modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)) {
                    LocationSearch(
                        query = searchQuery,
                        results = searchResults,
                        isSearching = isSearching,
                        language = settings.language,
                        onQueryChange = onSearchQueryChange,
                        onResultSelected = onAddFavorite,
                        onClose = onToggleSearch
                    )
                }
            }

            if (!hasLocationPermission) {
                TextButton(
                    onClick = onRequestLocationPermission,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("drawer_enable_gps_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = null,
                        tint = AetherCyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isEn) "Enable automatic location" else "Povolit automatickou polohu",
                        style = MaterialTheme.typography.labelLarge,
                        color = AetherCyan
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Main Content: Vertically scrollable saved locations
            val favorites = locations.filter { !it.isCurrentAuto }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 14.dp)
            ) {
                if (locations.isEmpty()) {
                    item {
                        Text(
                            text = if (isEn) {
                                "Tap + to search and save your favorite locations."
                            } else {
                                "Klepni na + pro vyhledání a uložení oblíbených míst."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = AetherTextMuted,
                            modifier = Modifier.padding(vertical = 14.dp, horizontal = 4.dp)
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
                            onSelect = { onSelectLocation(loc) },
                            onSetDefault = { onSetDefault(loc.locationKey) },
                            onMoveUp = { onMoveFavorite(loc.locationKey, true) },
                            onMoveDown = { onMoveFavorite(loc.locationKey, false) },
                            onDelete = { onRemoveFavorite(loc.locationKey) }
                        )
                    }
                }
            }

            // Pinned Bottom Utility Section (always independent of scrolling location list)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color.Transparent,
                            0.18f to Color.White.copy(alpha = 0.14f),
                            0.82f to Color.White.copy(alpha = 0.14f),
                            1.0f to Color.Transparent
                        )
                    )
            )
            Spacer(Modifier.height(6.dp))

            SidebarFooterItem(
                icon = Icons.Rounded.Notifications,
                label = if (isEn) "Weather alerts" else "Upozornění",
                onClick = onOpenAlerts,
                testTag = "drawer_alerts_button"
            )
            SidebarFooterItem(
                icon = Icons.Rounded.Settings,
                label = if (isEn) "Settings" else "Nastavení",
                onClick = onOpenSettings,
                testTag = "drawer_settings_button"
            )
            SidebarFooterItem(
                icon = Icons.Rounded.Info,
                label = if (isEn) "About AETHER" else "O aplikaci",
                onClick = onOpenAbout,
                testTag = "drawer_about_button"
            )
        }
    }
}

/**
 * Signature AETHER animated blue glow anchored at the top of the frosted sidebar.
 * Uses soft, layered radial sapphire/cyan gradients with slow organic drift and gentle breathing.
 * Pauses cleanly whenever the app is inactive or reduced motion is enabled.
 */
@Composable
private fun SignatureBlueGlow(
    animate: Boolean,
    intensity: Float,
    modifier: Modifier = Modifier
) {
    val phase = if (animate) {
        val transition = rememberInfiniteTransition(label = "aether_signature_glow")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 14_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "glow_phase"
        )
        value
    } else {
        0.9f
    }

    val breathe = if (animate) {
        val transition = rememberInfiniteTransition(label = "aether_glow_breathe")
        val value by transition.animateFloat(
            initialValue = 0.84f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5_800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glow_breathe"
        )
        value
    } else {
        0.92f
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val alphaScale = intensity.coerceIn(0f, 1f) * breathe

        // Primary deep sapphire bloom drifting softly across top-left / center
        val cx1 = w * (0.34f + 0.16f * sin(phase))
        val cy1 = h * (0.14f + 0.08f * cos(phase * 0.7f))
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF1D6FE8).copy(alpha = 0.34f * alphaScale),
                    0.45f to Color(0xFF0C3E8A).copy(alpha = 0.16f * alphaScale),
                    1.0f to Color.Transparent
                ),
                center = Offset(cx1, cy1),
                radius = w * 0.88f
            ),
            radius = w * 0.88f,
            center = Offset(cx1, cy1)
        )

        // Secondary organic cyan halo drifting softly near top-right for atmospheric depth
        val cx2 = w * (0.68f - 0.18f * cos(phase * 0.85f))
        val cy2 = h * (0.08f + 0.10f * sin(phase * 1.1f))
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF22D3EE).copy(alpha = 0.22f * alphaScale),
                    0.42f to Color(0xFF0E7490).copy(alpha = 0.10f * alphaScale),
                    1.0f to Color.Transparent
                ),
                center = Offset(cx2, cy2),
                radius = w * 0.62f
            ),
            radius = w * 0.62f,
            center = Offset(cx2, cy2)
        )

        // Subtle overhead light diffusion crest
        drawRect(
            brush = Brush.verticalGradient(
                0.0f to Color(0xFF38BDF8).copy(alpha = 0.11f * alphaScale),
                0.35f to Color(0xFF0F2957).copy(alpha = 0.06f * alphaScale),
                1.0f to Color.Transparent
            )
        )
    }
}

@Composable
private fun SidebarFooterItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 13.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AetherTextSecondary.copy(alpha = 0.9f),
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = AetherTextPrimary.copy(alpha = 0.95f),
            fontWeight = FontWeight.Medium
        )
    }
}
