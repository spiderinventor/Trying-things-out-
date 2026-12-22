package com.example.ui.components

import android.os.Build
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
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.model.ColorPalette
import com.example.model.WidgetBackdrop
import com.example.model.WidgetConfig
import com.example.model.WidgetSurfaceStyle
import com.example.widget.WallpaperColorMatcher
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

        val p4 = Offset(w * 0.76f + shiftX * 0.35f, h * 0.14f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    scheme.primaryContainer.copy(alpha = if (isDark) 0.18f else 0.28f),
                    Color.Transparent,
                ),
                center = p4,
                radius = w * 0.54f,
            ),
            radius = w * 0.54f,
            center = p4,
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
    val context = LocalContext.current
    val density = LocalDensity.current
    val isDark = scheme.background.luminance() < 0.4f
    val shape = remember(config.cornerRadiusDp, config.squircleSmoothing) {
        SquircleShape(
            cornerRadius = config.cornerRadiusDp.dp,
            smoothing = config.squircleSmoothing,
        )
    }

    val matchedColors = remember(config.backdrop, isDark) {
        WallpaperColorMatcher.matchForBackdrop(
            context = context,
            backdrop = config.backdrop,
            fallbackPalette = ColorPalette.NOCTURNE_COBALT,
            isSystemDark = isDark,
        )
    }
    val matchedPrimary = remember(matchedColors, config.backdrop, scheme.primary) {
        if (config.backdrop == WidgetBackdrop.NONE) scheme.primary else Color(matchedColors.vibrant)
    }
    val matchedSecondary = remember(matchedColors, config.backdrop, scheme.tertiary) {
        if (config.backdrop == WidgetBackdrop.NONE) scheme.tertiary else Color(matchedColors.secondary)
    }

    // Real hardware-accelerated live blur (API 31+, lightweight cached radius)
    val blurRadiusPx = with(density) { (4f + config.blurStrength * 14f).dp.toPx() }
    val liveBlurEffect = remember(config.blurEnabled, blurRadiusPx) {
        if (config.blurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurRadiusPx > 1f) {
            BlurEffect(blurRadiusPx, blurRadiusPx, TileMode.Clamp)
        } else {
            null
        }
    }

    // Signature obsidian base matching image_3e2d1977: pure dark center with atmospheric edge glow
    val obsidianCore = Color(0xFF05070B)
    val fillBrush = remember(config.surfaceStyle, config.glassOpacity, matchedPrimary, matchedSecondary) {
        val alpha = (0.76f + 0.22f * config.glassOpacity).coerceIn(0.68f, 0.98f)
        when (config.surfaceStyle) {
            WidgetSurfaceStyle.FROSTED_GLASS -> Brush.linearGradient(
                colors = listOf(
                    obsidianCore.copy(alpha = alpha),
                    Color(0xFF080C14).copy(alpha = alpha),
                    matchedPrimary.copy(alpha = 0.22f),
                ),
                start = Offset(0f, 0f),
                end = Offset(700f, 700f),
            )

            WidgetSurfaceStyle.SOLID_TONAL -> Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF090C12),
                    Color(0xFF0E131D),
                ),
            )

            WidgetSurfaceStyle.OUTLINE_WIRE -> Brush.verticalGradient(
                colors = listOf(
                    obsidianCore.copy(alpha = (config.glassOpacity * 0.62f).coerceIn(0.32f, 0.72f)),
                    Color(0xFF090E16).copy(alpha = (config.glassOpacity * 0.54f).coerceIn(0.28f, 0.66f)),
                ),
            )

            WidgetSurfaceStyle.AURORA_TINT -> Brush.linearGradient(
                colors = listOf(
                    matchedPrimary.copy(alpha = 0.34f * config.glassOpacity.coerceAtLeast(0.6f)),
                    obsidianCore.copy(alpha = alpha),
                    matchedSecondary.copy(alpha = 0.36f * config.glassOpacity.coerceAtLeast(0.6f)),
                ),
                start = Offset(0f, 0f),
                end = Offset(800f, 600f),
            )
        }
    }

    val borderBrush = remember(config.useAccentBorder, config.surfaceStyle, matchedPrimary, matchedSecondary) {
        if (config.useAccentBorder) {
            Brush.linearGradient(
                colors = listOf(
                    matchedPrimary.copy(alpha = 0.85f),
                    matchedSecondary.copy(alpha = 0.55f),
                    Color.White.copy(alpha = 0.26f),
                ),
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (config.surfaceStyle == WidgetSurfaceStyle.OUTLINE_WIRE) 0.48f else 0.24f),
                    Color.White.copy(alpha = 0.08f),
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
            SampledBackdropImage(
                resId = backdropRes,
                contentDescription = null,
                maxWidthPx = 512,
                maxHeightPx = 288,
                contentScale = ContentScale.Crop,
                alpha = when (config.surfaceStyle) {
                    WidgetSurfaceStyle.OUTLINE_WIRE -> 0.42f
                    WidgetSurfaceStyle.AURORA_TINT -> 0.55f
                    else -> 0.46f
                },
                modifier = Modifier
                    .matchParentSize()
                    .then(
                        if (liveBlurEffect != null) {
                            Modifier.graphicsLayer {
                                renderEffect = liveBlurEffect
                                clip = true
                                scaleX = 1.08f
                                scaleY = 1.08f
                            }
                        } else {
                            Modifier
                        },
                    ),
            )
            // Deep obsidian glass veil so the blurred wallpaper blooms smoothly through dark glass
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(fillBrush),
            )
        }

        // Signature atmospheric radial corner blooms matching the selected wallpaper & blur
        if (config.surfaceStyle != WidgetSurfaceStyle.SOLID_TONAL) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val strength = if (config.blurEnabled) (0.55f + 0.45f * config.blurStrength) else 0.45f
                val cornerAlpha = (if (config.surfaceStyle == WidgetSurfaceStyle.AURORA_TINT) 0.58f else 0.42f) * strength
                val c1 = Offset(size.width * 0.92f, size.height * 0.92f)
                val c2 = Offset(size.width * 0.08f, size.height * 0.14f)
                val r1 = size.maxDimension * 0.72f
                val r2 = size.maxDimension * 0.56f

                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to matchedPrimary.copy(alpha = cornerAlpha),
                        0.50f to matchedPrimary.copy(alpha = cornerAlpha * 0.36f),
                        1.0f to Color.Transparent,
                        center = c1,
                        radius = r1,
                    ),
                    radius = r1,
                    center = c1,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to matchedSecondary.copy(alpha = cornerAlpha * 0.78f),
                        0.45f to matchedSecondary.copy(alpha = cornerAlpha * 0.25f),
                        1.0f to Color.Transparent,
                        center = c2,
                        radius = r2,
                    ),
                    radius = r2,
                    center = c2,
                )
            }
        }

        // Crisp specular obsidian glass rim border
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
