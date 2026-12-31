package com.example.ui.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AetherCyan
import com.example.ui.theme.AetherGoldGlow
import com.example.ui.theme.AetherSolarAmber
import com.example.ui.theme.AetherTextPrimary
import com.example.ui.theme.SpaceGroteskFontFamily

/**
 * Reusable AETHER design tokens for consistent spacing, radii, and opacity across screens.
 */
object AetherSpacing {
    val xs = 6.dp
    val sm = 10.dp
    val md = 14.dp
    val lg = 18.dp
    val xl = 24.dp
}

object AetherRadii {
    val sm = 14.dp
    val md = 20.dp
    val lg = 26.dp
    val xl = 32.dp
}

object AetherOpacity {
    const val GLASS_SUBTLE = 0.055f
    const val GLASS_DEFAULT = 0.08f
    const val GLASS_ELEVATED = 0.14f
    const val HAIRLINE = 0.10f
}

/**
 * Unified AETHER motion curves inspired by iOS liquid-glass physics.
 */
object AetherMotion {
    val SmoothEase = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
    val DrawerDurationMs = 340
    val ExpandSpring = spring<Float>(dampingRatio = 0.84f, stiffness = 360f)
    val QuickFadeMs = 200
}

/**
 * Liquid / Frosted glass surface container with subtle specular top edge highlight.
 * Brushes are remembered to avoid per-recomposition heap allocations.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(AetherRadii.lg),
    contentPadding: PaddingValues = PaddingValues(AetherSpacing.lg),
    tintAlpha: Float = AetherOpacity.GLASS_DEFAULT,
    highlightColor: Color = Color.White,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val fillBrush = remember(tintAlpha) {
        Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = tintAlpha + 0.055f),
            0.35f to Color.White.copy(alpha = tintAlpha),
            1.0f to Color(0xFF0A1426).copy(alpha = 0.36f)
        )
    }
    val borderBrush = remember(highlightColor) {
        Brush.linearGradient(
            0.0f to highlightColor.copy(alpha = 0.28f),
            0.45f to Color.White.copy(alpha = 0.11f),
            1.0f to Color.White.copy(alpha = 0.05f)
        )
    }
    Column(
        modifier = modifier
            .clip(shape)
            .background(fillBrush)
            .border(BorderStroke(1.dp, borderBrush), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Compact AETHER brand mark: geometric celestial ring + solar orb + wordmark.
 */
@Composable
fun AetherLogoMark(
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp,
    showWordmark: Boolean = true
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(modifier = Modifier.size(iconSize)) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.5f
            drawArc(
                brush = Brush.sweepGradient(listOf(AetherCyan, Color(0xFF60A5FA), AetherCyan.copy(alpha = 0.3f), AetherCyan)),
                startAngle = 210f,
                sweepAngle = 290f,
                useCenter = false,
                style = Stroke(width = w * 0.14f, cap = StrokeCap.Round)
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(AetherGoldGlow, AetherSolarAmber)),
                radius = w * 0.18f,
                center = Offset(cx + w * 0.11f, cy - h * 0.09f)
            )
        }
        if (showWordmark) {
            Text(
                text = "AETHER",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                letterSpacing = 3.2.sp,
                color = AetherTextPrimary
            )
        }
    }
}

/**
 * Battery-conscious shimmer / skeleton placeholder for cold startup without cached data.
 */
@Composable
fun DashboardShimmerSkeleton(
    animate: Boolean,
    modifier: Modifier = Modifier
) {
    val shimmerOffset = if (animate) {
        val transition = rememberInfiniteTransition(label = "aether_shimmer")
        val offset by transition.animateFloat(
            initialValue = -0.5f,
            targetValue = 1.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer_x"
        )
        offset
    } else {
        0.5f
    }

    val brush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.05f),
            Color.White.copy(alpha = 0.13f),
            Color.White.copy(alpha = 0.05f)
        ),
        start = Offset(shimmerOffset * 600f - 200f, 0f),
        end = Offset(shimmerOffset * 600f + 200f, 200f)
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(width = 148.dp, height = 74.dp).clip(RoundedCornerShape(22.dp)).background(brush))
                Box(Modifier.size(width = 110.dp, height = 22.dp).clip(CircleShape).background(brush))
            }
            Box(Modifier.size(104.dp).clip(CircleShape).background(brush))
        }
        Box(Modifier.fillMaxWidth().height(152.dp).clip(RoundedCornerShape(26.dp)).background(brush))
        Box(Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(26.dp)).background(brush))
        Box(Modifier.fillMaxWidth().height(260.dp).clip(RoundedCornerShape(26.dp)).background(brush))
    }
}
