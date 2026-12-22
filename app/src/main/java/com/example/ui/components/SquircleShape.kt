package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.model.WidgetConfig
import com.example.model.WidgetSurfaceStyle
import kotlin.math.min

/**
 * True continuous-corner squircle (superellipse-inspired cubic Bezier path).
 * smoothing = 0f approximates a circular rounded rect; smoothing = 1f creates a
 * lush Figma/iOS-style continuous squircle curvature.
 */
class SquircleShape(
    private val cornerRadius: Dp,
    private val smoothing: Float = 0.72f,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val w = size.width
        val h = size.height
        val s = smoothing.coerceIn(0f, 1f)
        val rawRadius = with(density) { cornerRadius.toPx() }
        val maxSide = min(w, h) / 2f
        val r = rawRadius.coerceIn(0f, maxSide)

        // Extend shoulder distance slightly for continuous curvature transition
        val shoulder = min(maxSide, r * (1f + 0.36f * s))
        // Bezier control handle pulls closer to the corner vertex as smoothing rises
        val handle = r * (0.448f - 0.30f * s)

        val path = Path().apply {
            // Start top-left edge after shoulder
            moveTo(shoulder, 0f)
            // Top edge
            lineTo(w - shoulder, 0f)
            // Top-right squircle corner
            cubicTo(
                w - handle, 0f,
                w, handle,
                w, shoulder,
            )
            // Right edge
            lineTo(w, h - shoulder)
            // Bottom-right squircle corner
            cubicTo(
                w, h - handle,
                w - handle, h,
                w - shoulder, h,
            )
            // Bottom edge
            lineTo(shoulder, h)
            // Bottom-left squircle corner
            cubicTo(
                handle, h,
                0f, h - handle,
                0f, h - shoulder,
            )
            // Left edge
            lineTo(0f, shoulder)
            // Top-left squircle corner
            cubicTo(
                0f, handle,
                handle, 0f,
                shoulder, 0f,
            )
            close()
        }
        return Outline.Generic(path)
    }
}

/**
 * Ambient atmospheric gradient mesh that subtly drifts in parallax as you swipe pages
 * and shifts color dynamically with MaterialTheme.colorScheme.
 */
@Composable
fun AmbientMeshBackground(
    pagerProgress: Float,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.4f

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(scheme.background),
    ) {
        val w = size.width
        val h = size.height
        val shiftX = (pagerProgress - 1.5f) * w * 0.18f
        val orbAlpha = if (isDark) 0.24f else 0.19f
        val orbAlphaSecondary = if (isDark) 0.18f else 0.14f

        // Primary luminous orb
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(scheme.primary.copy(alpha = orbAlpha), Color.Transparent),
                center = Offset(w * 0.18f - shiftX, h * 0.16f),
                radius = w * 0.85f,
            ),
            radius = w * 0.85f,
            center = Offset(w * 0.18f - shiftX, h * 0.16f),
        )

        // Tertiary warm accent orb
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(scheme.tertiary.copy(alpha = orbAlphaSecondary), Color.Transparent),
                center = Offset(w * 0.88f - shiftX * 0.7f, h * 0.42f),
                radius = w * 0.72f,
            ),
            radius = w * 0.72f,
            center = Offset(w * 0.88f - shiftX * 0.7f, h * 0.42f),
        )

        // Secondary grounding orb behind the floating nav bar
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(scheme.secondary.copy(alpha = orbAlphaSecondary), Color.Transparent),
                center = Offset(w * 0.50f + shiftX * 0.5f, h * 0.90f),
                radius = w * 0.82f,
            ),
            radius = w * 0.82f,
            center = Offset(w * 0.50f + shiftX * 0.5f, h * 0.90f),
        )
    }
}

/**
 * Progressive edge blur/scrim veil at the top and bottom of scrollable content
 * so widgets smoothly melt beneath the floating header and squircle nav bar.
 */
@Composable
fun ProgressiveChromeVeils(
    blurStrength: Float,
    modifier: Modifier = Modifier,
) {
    val bg = MaterialTheme.colorScheme.background
    val topAlpha = (0.68f + 0.16f * blurStrength).coerceIn(0f, 0.86f)
    val bottomAlpha = (0.34f + 0.18f * blurStrength).coerceIn(0f, 0.56f)

    Box(modifier = modifier.fillMaxSize()) {
        // Top progressive mist veil
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(96.dp)
                .background(
                    Brush.verticalGradient(
                        0.0f to bg.copy(alpha = topAlpha),
                        0.55f to bg.copy(alpha = topAlpha * 0.45f),
                        1.0f to Color.Transparent,
                    )
                ),
        )
        // Subtle bottom veil so blurred glass nav bar & '+' button catch vibrant live content
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(110.dp)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.55f to bg.copy(alpha = bottomAlpha * 0.48f),
                        1.0f to bg.copy(alpha = bottomAlpha),
                    )
                ),
        )
    }
}

/**
 * Styled squircle surface wrapper shared across every custom widget card and Studio preview.
 */
@Composable
fun SquircleWidgetSurface(
    config: WidgetConfig,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.4f
    val shape = SquircleShape(
        cornerRadius = config.cornerRadiusDp.dp,
        smoothing = config.squircleSmoothing,
    )

    val fillBrush = when (config.surfaceStyle) {
        WidgetSurfaceStyle.FROSTED_GLASS -> Brush.linearGradient(
            colors = listOf(
                scheme.surfaceContainerLowest.copy(alpha = config.glassOpacity),
                scheme.surfaceContainer.copy(alpha = (config.glassOpacity - 0.12f).coerceAtLeast(0.28f)),
            ),
            start = Offset.Zero,
            end = Offset(600f, 800f),
        )

        WidgetSurfaceStyle.SOLID_TONAL -> Brush.verticalGradient(
            colors = listOf(
                scheme.surfaceContainerHigh.copy(alpha = config.glassOpacity.coerceAtLeast(0.86f)),
                scheme.surfaceContainer.copy(alpha = config.glassOpacity.coerceAtLeast(0.86f)),
            ),
        )

        WidgetSurfaceStyle.OUTLINE_WIRE -> Brush.verticalGradient(
            colors = listOf(
                scheme.surface.copy(alpha = (config.glassOpacity * 0.34f).coerceAtLeast(0.12f)),
                scheme.surface.copy(alpha = (config.glassOpacity * 0.22f).coerceAtLeast(0.08f)),
            ),
        )

        WidgetSurfaceStyle.AURORA_TINT -> Brush.linearGradient(
            colors = listOf(
                scheme.primaryContainer.copy(alpha = (config.glassOpacity * 0.78f).coerceAtLeast(0.35f)),
                scheme.secondaryContainer.copy(alpha = (config.glassOpacity * 0.65f).coerceAtLeast(0.30f)),
                scheme.surfaceContainerLow.copy(alpha = (config.glassOpacity * 0.80f).coerceAtLeast(0.35f)),
            ),
            start = Offset(0f, 0f),
            end = Offset(800f, 600f),
        )
    }

    val borderBrush = if (config.useAccentBorder) {
        Brush.linearGradient(
            colors = listOf(
                scheme.primary.copy(alpha = 0.72f),
                scheme.tertiary.copy(alpha = 0.38f),
                scheme.outlineVariant.copy(alpha = 0.30f),
            ),
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isDark) 0.20f else 0.78f),
                scheme.outlineVariant.copy(alpha = if (config.surfaceStyle == WidgetSurfaceStyle.OUTLINE_WIRE) 0.85f else 0.34f),
            ),
        )
    }

    val shadowElevation = if (config.surfaceStyle == WidgetSurfaceStyle.OUTLINE_WIRE) 0.dp else 10.dp

    Box(
        modifier = modifier
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                ambientColor = scheme.primary.copy(alpha = if (isDark) 0.28f else 0.12f),
                spotColor = scheme.primary.copy(alpha = if (isDark) 0.24f else 0.10f),
            )
            .clip(shape)
            .background(fillBrush)
            .border(width = if (config.surfaceStyle == WidgetSurfaceStyle.OUTLINE_WIRE) 1.4.dp else 1.dp, brush = borderBrush, shape = shape),
        content = content,
    )
}
