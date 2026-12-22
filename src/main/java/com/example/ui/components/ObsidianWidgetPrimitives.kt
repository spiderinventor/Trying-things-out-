package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object ObsidianTokens {
    val SurfaceDark = Color(0xFF05070B)
    val TextPrimary = Color.White
    val TextMuted = Color(0xFF94A0B4)
    val TrackSurface = Color.White.copy(alpha = 0.16f)
    val RimBorder = Color.White.copy(alpha = 0.22f)
    val SubTileFill = Color(0xFF0C1119).copy(alpha = 0.72f)
    val SubTileBorder = Color.White.copy(alpha = 0.14f)
    val PillActionDark = Color(0xFF080B10)

    val NeonLime = Color(0xFF9DF028)
    val NeonCyan = Color(0xFF00B4FF)
    val NeonPink = Color(0xFFE6356F)
    val NeonAmber = Color(0xFFF59E0B)
    val NeonMint = Color(0xFF34D399)
    val NeonViolet = Color(0xFF8B5CF6)
}

/**
 * Wide sweeping ticked arc gauge inspired by the "Expenses" card:
 * - Wide top arch (-148° to -32° -> 116° sweep, or 136° sweep from -158° to -22°)
 * - Radial outer tick marks hovering above the arc
 * - Bright accent fill up to progress + glowing white halo dot on the tip
 */
@Composable
fun TickedArcGauge(
    progress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
    tickCount: Int = 17,
    strokeWidth: Dp = 9.dp,
) {
    val p = progress.coerceIn(0.02f, 1f)
    Canvas(modifier = modifier) {
        val strokePx = strokeWidth.toPx()
        val padX = strokePx * 0.9f
        val padTop = 14.dp.toPx()
        val diameter = (size.width - padX * 2f).coerceAtLeast(24f)
        val radius = diameter / 2f
        val center = Offset(size.width / 2f, padTop + radius)
        val topLeft = Offset(center.x - radius, center.y - radius)
        val arcSize = Size(diameter, diameter)

        val startAngleDeg = -148f
        val totalSweepDeg = 116f
        val activeSweepDeg = totalSweepDeg * p

        // Background track arc
        drawArc(
            color = Color.White.copy(alpha = 0.16f),
            startAngle = startAngleDeg,
            sweepAngle = totalSweepDeg,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )

        // Active neon arc
        drawArc(
            brush = Brush.horizontalGradient(
                listOf(accentColor.copy(alpha = 0.88f), accentColor),
            ),
            startAngle = startAngleDeg,
            sweepAngle = activeSweepDeg,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )

        // Radial tick marks hovering just outside the arc
        val tickInnerR = radius + strokePx * 0.85f
        val tickOuterR = tickInnerR + 4.dp.toPx()
        for (i in 0 until tickCount) {
            val frac = i.toFloat() / (tickCount - 1).coerceAtLeast(1)
            val deg = startAngleDeg + totalSweepDeg * frac
            val rad = deg * PI / 180.0
            val activeTick = frac <= p
            drawLine(
                color = if (activeTick) accentColor else Color.White.copy(alpha = 0.28f),
                start = Offset(
                    center.x + (cos(rad) * tickInnerR).toFloat(),
                    center.y + (sin(rad) * tickInnerR).toFloat(),
                ),
                end = Offset(
                    center.x + (cos(rad) * tickOuterR).toFloat(),
                    center.y + (sin(rad) * tickOuterR).toFloat(),
                ),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        // White glowing indicator dot at exact tip angle
        val tipRad = (startAngleDeg + activeSweepDeg) * PI / 180.0
        val tip = Offset(
            center.x + (cos(tipRad) * radius).toFloat(),
            center.y + (sin(tipRad) * radius).toFloat(),
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.34f),
            radius = strokePx * 0.96f,
            center = tip,
        )
        drawCircle(
            color = Color.White,
            radius = strokePx * 0.56f,
            center = tip,
        )
    }
}

/**
 * Row of tall vertical capsule equalizer/progress bars inspired by the "Transaction" card.
 */
@Composable
fun VerticalCapsuleBarMeter(
    progress: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
    barCount: Int = 22,
    heights: List<Float>? = null,
) {
    val p = progress.coerceIn(0f, 1f)
    Canvas(modifier = modifier) {
        val count = barCount.coerceAtLeast(6)
        val slot = size.width / count
        val barW = (slot * 0.52f).coerceAtLeast(2.dp.toPx())
        val corner = CornerRadius(barW / 2f, barW / 2f)
        val filledBars = (p * count).roundToInt()

        for (i in 0 until count) {
            val hFrac = (heights?.getOrNull(i) ?: 1f).coerceIn(0.24f, 1f)
            val h = size.height * hFrac
            val topY = (size.height - h) / 2f
            val isActive = i < filledBars
            drawRoundRect(
                color = if (isActive) accentColor else Color.White.copy(alpha = 0.55f),
                topLeft = Offset(i * slot + (slot - barW) / 2f, topY),
                size = Size(barW, h),
                cornerRadius = corner,
            )
        }
    }
}

/**
 * Horizontal hot-tip gradient bar ending in a luminous white cap inside a translucent obsidian track,
 * inspired by the "Spending Limit" & "Expenditure" cards.
 */
@Composable
fun HotTipProgressBar(
    progress: Float,
    startColor: Color,
    endColor: Color = Color.White,
    modifier: Modifier = Modifier,
    height: Dp = 14.dp,
) {
    val p = progress.coerceIn(0.06f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(ObsidianTokens.TrackSurface),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(p)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        0.0f to startColor,
                        0.76f to endColor.copy(alpha = 0.92f),
                        1.0f to Color.White,
                    ),
                ),
        )
    }
}

/**
 * Outlined dark-glass pill chip matching "January v" / "August v" / "↗" in the reference.
 */
@Composable
fun DarkGlassPillChip(
    text: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    testTag: String? = null,
) {
    Box(
        modifier = modifier
            .then(if (onClick != null) Modifier.minimumInteractiveComponentSize() else Modifier)
            .clip(CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .background(Color(0x660B1018))
            .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
            .padding(horizontal = 13.dp, vertical = 6.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Solid white primary action pill with dark bold text/icon matching "Transfer" / "+" in the reference.
 */
@Composable
fun WhitePrimaryPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    testTag: String? = null,
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .background(Color.White)
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ObsidianTokens.PillActionDark,
                    modifier = Modifier.size(16.dp),
                )
                if (text.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(5.dp))
                }
            }
            if (text.isNotEmpty()) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                    ),
                    color = ObsidianTokens.PillActionDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
