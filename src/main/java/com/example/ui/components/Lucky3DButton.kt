package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Exact `.lucky-button` 3D frosted dark-glass tactile button style & physics:
 * - Pill shape (CircleShape)
 * - Resting border: 1.dp white @ 0.30f -> Hovered/Focused/Selected: 0.60f
 * - Gradient gloss overlay: horizontal 0.10f white -> transparent over dark midnight glass rgb(18, 26, 40) @ 0.70f
 *   (or subtly tinted when selected = true)
 * - Inner specular glow rim: 0.20f white
 * - Shadow: 10.dp resting -> 15.dp active/hovered
 * - Scale: 0.95f on press, 1.05f when hovered/focused/selected, 1.0f at rest (300ms)
 * - Outer halo pulse ONLY when hovered/focused/selected (battery-friendly!)
 * - Strictly NO floating orbiting cursors.
 */
@Composable
fun Lucky3DButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    selected: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    role: Role = Role.Button,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val isHighlighted = enabled && (hovered || focused || selected)

    val scale by animateFloatAsState(
        targetValue = when {
            !enabled -> 1f
            pressed -> 0.95f
            hovered || focused -> 1.05f
            selected -> 1.02f
            else -> 1f
        },
        animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing),
        label = "luckyScale",
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> Color.White.copy(alpha = 0.16f)
            isHighlighted -> Color.White.copy(alpha = 0.60f)
            else -> Color.White.copy(alpha = 0.30f)
        },
        animationSpec = tween(durationMillis = 300),
        label = "luckyBorder",
    )

    val elevationDp by animateDpAsState(
        targetValue = if (isHighlighted) 15.dp else 10.dp,
        animationSpec = tween(durationMillis = 300),
        label = "luckyElevation",
    )

    // Pulsing outer 2s halo strictly only when hovered/focused/selected (zero idle drain)
    val glowPulse = if (enabled && (hovered || focused)) {
        val infinite = rememberInfiniteTransition(label = "luckyGlow")
        infinite.animateFloat(
            initialValue = 0.12f,
            targetValue = 0.56f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "luckyGlowAlpha",
        ).value
    } else if (enabled && selected) {
        0.24f
    } else {
        0f
    }

    val scheme = MaterialTheme.colorScheme
    val baseFill = if (selected) {
        Color(0xCC162236)
    } else {
        Color(0xB3121A28) // rgb(18, 26, 40 / 70%)
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.50f
            }
            .drawBehind {
                if (glowPulse > 0.01f) {
                    drawRoundRect(
                        color = (if (selected) scheme.primary else Color.White).copy(alpha = glowPulse * 0.42f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f, size.height / 2f),
                        style = Stroke(width = 6.dp.toPx()),
                    )
                }
            }
            .shadow(
                elevation = if (enabled) elevationDp else 2.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = if (isHighlighted) 0.42f else 0.28f),
                spotColor = Color.Black.copy(alpha = if (isHighlighted) 0.42f else 0.28f),
            )
            .clip(CircleShape)
            .background(baseFill)
            .background(
                Brush.horizontalGradient(
                    colors = if (selected) {
                        listOf(
                            scheme.primary.copy(alpha = 0.34f),
                            Color.White.copy(alpha = 0.10f),
                            Color.Transparent,
                        )
                    } else {
                        listOf(Color.White.copy(alpha = 0.12f), Color.Transparent)
                    },
                ),
            )
            .drawBehind {
                // inset 0 0 8px rgb(255 255 255 / 20%)
                val stroke = 3.dp.toPx()
                drawRoundRect(
                    color = Color.White.copy(alpha = if (isHighlighted) 0.24f else 0.18f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f, size.height / 2f),
                    style = Stroke(width = stroke),
                )
            }
            .border(width = 1.dp, color = borderColor, shape = CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = role,
                onClick = onClick,
            )
            .padding(contentPadding),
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
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(7.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.2).sp,
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Circular / Pill 3D IconButton with identical `.lucky-button` 3D behavior (0.95x press, 1.05x hover, 3D rim).
 */
@Composable
fun Lucky3DIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    size: Dp = 44.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val isHighlighted = enabled && (hovered || focused || selected)

    val scale by animateFloatAsState(
        targetValue = when {
            !enabled -> 1f
            pressed -> 0.95f
            hovered || focused -> 1.05f
            selected -> 1.03f
            else -> 1f
        },
        animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing),
        label = "luckyIconScale",
    )

    val borderColor by animateColorAsState(
        targetValue = when {
            !enabled -> Color.White.copy(alpha = 0.14f)
            isHighlighted -> Color.White.copy(alpha = 0.60f)
            else -> Color.White.copy(alpha = 0.30f)
        },
        animationSpec = tween(durationMillis = 300),
        label = "luckyIconBorder",
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.44f
            }
            .shadow(
                elevation = if (isHighlighted) 14.dp else 9.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.32f),
                spotColor = Color.Black.copy(alpha = 0.32f),
            )
            .clip(CircleShape)
            .background(Color(0xB3121A28))
            .background(
                Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.12f), Color.Transparent)),
            )
            .border(1.dp, borderColor, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/**
 * Generic 3D surface pill/container for custom chip/tab buttons using `.lucky-button` physics.
 */
@Composable
fun Lucky3DPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    accentGlowColor: Color = Color.White,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val hovered by interactionSource.collectIsHoveredAsState()
    val focused by interactionSource.collectIsFocusedAsState()
    val isHighlighted = enabled && (hovered || focused || selected)

    val scale by animateFloatAsState(
        targetValue = when {
            !enabled -> 1f
            pressed -> 0.95f
            hovered || focused -> 1.05f
            else -> 1f
        },
        animationSpec = tween(durationMillis = 300, easing = LinearOutSlowInEasing),
        label = "luckyPillScale",
    )

    val borderColor by animateColorAsState(
        targetValue = if (isHighlighted) Color.White.copy(alpha = 0.60f) else Color.White.copy(alpha = 0.30f),
        animationSpec = tween(durationMillis = 300),
        label = "luckyPillBorder",
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.48f
            }
            .shadow(
                elevation = if (isHighlighted) 14.dp else 8.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.30f),
                spotColor = Color.Black.copy(alpha = 0.30f),
            )
            .clip(CircleShape)
            .background(if (selected) Color(0xCC172337) else Color(0xB3121A28))
            .background(
                Brush.horizontalGradient(
                    if (selected) {
                        listOf(accentGlowColor.copy(alpha = 0.34f), Color.White.copy(alpha = 0.08f), Color.Transparent)
                    } else {
                        listOf(Color.White.copy(alpha = 0.10f), Color.Transparent)
                    },
                ),
            )
            .border(1.dp, borderColor, CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
        content = content,
    )
}
