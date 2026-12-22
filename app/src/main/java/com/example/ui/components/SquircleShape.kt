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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
 * Implements equals/hashCode so Compose skips redundant outline rebuilds.
 */
data class SquircleShape(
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

        val shoulder = min(maxSide, r * (1f + 0.36f * s))
        val handle = r * (0.448f - 0.30f * s)

        val path = Path().apply {
            moveTo(shoulder, 0f)
            lineTo(w - shoulder, 0f)
            cubicTo(w - handle, 0f, w, handle, w, shoulder)
            lineTo(w, h - shoulder)
            cubicTo(w, h - handle, w - handle, h, w - shoulder, h)
            lineTo(shoulder, h)
            cubicTo(handle, h, 0f, h - handle, 0f, h - shoulder)
            lineTo(0f, shoulder)
            cubicTo(0f, handle, handle, 0f, shoulder, 0f)
            close()
        }
        return Outline.Generic(path)
    }
}

/**
 * Ambient atmospheric gradient mesh that drifts smoothly in parallax during swipes.
 * Reads pagerProgressProvider exclusively in the Draw phase for zero recompositions!
 */
@Composable
fun AmbientMeshBackground(
    pagerProgressProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.4f
    val orbAlpha = if (isDark) 0.24f else 0.19f
    val orbAlphaSecondary = if (isDark) 0.18f else 0.14f

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(scheme.background),
    ) {
        val pagerProgress = pagerProgressProvider()
        val w = size.width
        val h = size.height
        val shiftX = (pagerProgress - 1.5f) * w * 0.16f

        val p1 = Offset(w * 0.18f - shiftX, h * 0.16f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(scheme.primary.copy(alpha = orbAlpha), Color.Transparent),
                center = p1,
                radius = w * 0.85f,
            ),
            radius = w * 0.85f,
            center = p1,
        )

        val p2 = Offset(w * 0.88f - shiftX * 0.7f, h * 0.42f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(scheme.tertiary.copy(alpha = orbAlphaSecondary), Color.Transparent),
                center = p2,
                radius = w * 0.72f,
            ),
            radius = w * 0.72f,
            center = p2,
        )

        val p3 = Offset(w * 0.50f + shiftX * 0.5f, h * 0.90f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(scheme.secondary.copy(alpha = orbAlphaSecondary), Color.Transparent),
                center = p3,
                radius = w * 0.82f,
            ),
            radius = w * 0.82f,
            center = p3,
        )
    }
}

/**
 * Lightweight progressive mist/fade chrome veils at top and bottom edges.
 */
@Composable
fun ProgressiveChromeVeils(
    blurStrength: Float,
    modifier: Modifier = Modifier,
) {
    val bg = MaterialTheme.colorScheme.background
    val topAlpha = (0.64f + 0.16f * blurStrength).coerceIn(0f, 0.82f)
    val bottomAlpha = (0.36f + 0.18f * blurStrength).coerceIn(0f, 0.56f)

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(92.dp)
                .background(
                    Brush.verticalGradient(
                        0.0f to bg.copy(alpha = topAlpha),
                        0.55f to bg.copy(alpha = topAlpha * 0.42f),
                        1.0f to Color.Transparent,
                    )
                ),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(106.dp)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.52f to bg.copy(alpha = bottomAlpha * 0.46f),
                        1.0f to bg.copy(alpha = bottomAlpha),
                    )
                ),
        )
    }
}

/**
 * Styled squircle surface wrapper shared across every custom widget card and Studio preview.
 * Avoids heavy software-tessellated Path elevation shadows for locked 60+ fps scrolling.
 */
@Composable
fun SquircleWidgetSurface(
    config: WidgetConfig,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.4f
    val shape = remember(config.cornerRadiusDp, config.squircleSmoothing) {
        SquircleShape(
            cornerRadius = config.cornerRadiusDp.dp,
            smoothing = config.squircleSmoothing,
        )
    }

    val fillBrush = remember(config.surfaceStyle, config.glassOpacity, scheme) {
        when (config.surfaceStyle) {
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
    }

    val borderBrush = remember(config.useAccentBorder, config.surfaceStyle, isDark, scheme) {
        if (config.useAccentBorder) {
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
                    scheme.outlineVariant.copy(
                        alpha = if (config.surfaceStyle == WidgetSurfaceStyle.OUTLINE_WIRE) 0.85f else 0.34f,
                    ),
                ),
            )
        }
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(fillBrush),
    ) {
        val backdropRes = config.backdrop.drawableRes
        if (backdropRes != null && config.surfaceStyle != WidgetSurfaceStyle.SOLID_TONAL) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(id = backdropRes),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                alpha = when (config.surfaceStyle) {
                    WidgetSurfaceStyle.OUTLINE_WIRE -> (0.28f * config.glassOpacity).coerceIn(0.14f, 0.36f)
                    WidgetSurfaceStyle.AURORA_TINT -> (0.34f + (1f - config.glassOpacity) * 0.28f).coerceIn(0.24f, 0.56f)
                    else -> (0.30f + (1f - config.glassOpacity) * 0.30f).coerceIn(0.22f, 0.52f)
                },
                modifier = Modifier.matchParentSize(),
            )
            // Soft glass veil over backdrop keeps text crisp and luminous
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(fillBrush),
            )
        }

        // GPU-fast Gaussian-falloff frosted blur glow (1 draw call per widget, 0 FBO stalls!)
        if (config.blurEnabled && config.blurStrength > 0.02f) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val strength = config.blurStrength.coerceIn(0f, 1f)
                val baseAlpha = (if (isDark) 0.34f else 0.24f) * (0.35f + 0.65f * strength)
                val spreadPrimary = size.maxDimension * (0.48f + 0.28f * strength)
                val spreadAccent = size.maxDimension * (0.42f + 0.24f * strength)
                val c1 = Offset(size.width * 0.14f, size.height * 0.12f)
                val c2 = Offset(size.width * 0.88f, size.height * 0.86f)
                val c3 = Offset(size.width * 0.72f, size.height * 0.16f)

                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to scheme.primary.copy(alpha = baseAlpha),
                        0.42f to scheme.primary.copy(alpha = baseAlpha * 0.48f),
                        0.75f to scheme.primary.copy(alpha = baseAlpha * 0.14f),
                        1.0f to Color.Transparent,
                        center = c1,
                        radius = spreadPrimary,
                    ),
                    radius = spreadPrimary,
                    center = c1,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to scheme.tertiary.copy(alpha = baseAlpha * 0.82f),
                        0.45f to scheme.tertiary.copy(alpha = baseAlpha * 0.34f),
                        1.0f to Color.Transparent,
                        center = c2,
                        radius = spreadAccent,
                    ),
                    radius = spreadAccent,
                    center = c2,
                )
                // Soft inner frosted glass sheen
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to Color.White.copy(alpha = (if (isDark) 0.09f else 0.34f) * strength),
                        1.0f to Color.Transparent,
                        center = c3,
                        radius = size.maxDimension * 0.52f,
                    ),
                    radius = size.maxDimension * 0.52f,
                    center = c3,
                )
            }
        }

        // Foreground widget content + crisp specular border
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(
                    width = if (config.surfaceStyle == WidgetSurfaceStyle.OUTLINE_WIRE) 1.4.dp else 1.dp,
                    brush = borderBrush,
                    shape = shape,
                ),
            content = content,
        )
    }
}
