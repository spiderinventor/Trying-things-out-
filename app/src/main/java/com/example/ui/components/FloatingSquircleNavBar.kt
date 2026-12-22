package com.example.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.NavDestination
import com.example.model.NavLabelMode
import com.example.model.SquircleMotionStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Figma-inspired floating frosted glass navigation bar featuring:
 * - True real-time hardware backdrop blur sampled from the scrolling content layer (API 31+)
 * - Elevated frosted/blurred center Plus (+) squircle action button
 * - Live swipe-synced liquid Squircle Indicator gliding smoothly around the 4 page tabs
 */
@Composable
fun FloatingSquircleNavBar(
    destinations: List<NavDestination>,
    currentPage: Int,
    pagerPosition: Float, // Continuous: currentPage + currentPageOffsetFraction (0..3)
    motionStyle: SquircleMotionStyle,
    indicatorSmoothing: Float,
    blurEnabled: Boolean,
    blurIntensity: Float,
    labelMode: NavLabelMode,
    hapticsEnabled: Boolean,
    backdropLayer: GraphicsLayer?,
    onDestinationSelected: (Int) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.4f
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    val totalSlots = 5 // [0] [1] [+] [2] [3]
    val barShape = SquircleShape(cornerRadius = 32.dp, smoothing = 0.80f)
    val clampedPos = pagerPosition.coerceIn(0f, (destinations.size - 1).toFloat())

    // Map 4 logical pages (0..3) onto 5 physical slots skipping center slot 2
    val visualSlotPos = when {
        clampedPos <= 1f -> clampedPos
        clampedPos >= 2f -> clampedPos + 1f
        else -> 1f + (clampedPos - 1f) * 2f
    }

    // Subtle liquid stretch curve peaks midway between tabs
    val frac = abs(clampedPos - clampedPos.roundToInt())
    val stretchFactor = sin(frac * PI.toFloat()).coerceIn(0f, 1f)

    // Fade indicator softly while bridging across the center '+' button
    val crossingCenter = (1f - abs(visualSlotPos - 2f)).coerceIn(0f, 1f)
    val indicatorAlpha = (1f - crossingCenter * 0.72f).coerceIn(0.28f, 1f)

    val effectiveNavBlurDp = if (blurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (14f + 22f * blurIntensity).dp
    } else {
        0.dp
    }
    val effectiveFabBlurDp = if (blurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (10f + 16f * blurIntensity).dp
    } else {
        0.dp
    }

    var barRootOffset by remember { mutableStateOf(Offset.Zero) }
    var plusRootOffset by remember { mutableStateOf(Offset.Zero) }

    val plusInteraction = remember { MutableInteractionSource() }
    val plusPressed by plusInteraction.collectIsPressedAsState()
    val plusScale by animateFloatAsState(
        targetValue = if (plusPressed) 0.89f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "plusScale",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Outer wrapper tall enough for the gently elevated center frosted '+' button
        Box(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .height(82.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            // Main floating frosted-blur glass bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .onGloballyPositioned { barRootOffset = it.positionInRoot() }
                    .shadow(
                        elevation = 22.dp,
                        shape = barShape,
                        ambientColor = scheme.primary.copy(alpha = if (isDark) 0.36f else 0.16f),
                        spotColor = scheme.primary.copy(alpha = if (isDark) 0.30f else 0.18f),
                    )
                    .clip(barShape),
            ) {
                // Real-time blurred backdrop slice behind the nav bar
                if (backdropLayer != null &&
                    effectiveNavBlurDp > 0.dp &&
                    !backdropLayer.isReleased &&
                    backdropLayer.size.width > 0 &&
                    backdropLayer.size.height > 0
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .blur(
                                radius = effectiveNavBlurDp,
                                edgeTreatment = BlurredEdgeTreatment.Rectangle,
                            )
                            .drawWithContent {
                                if (!backdropLayer.isReleased && backdropLayer.size.width > 0) {
                                    translate(left = -barRootOffset.x, top = -barRootOffset.y) {
                                        drawLayer(backdropLayer)
                                    }
                                }
                            },
                    )
                }

                // Translucent frosted glass tint + specular border overlay
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    scheme.surfaceContainerLowest.copy(
                                        alpha = if (blurEnabled) {
                                            if (isDark) 0.44f else 0.56f
                                        } else {
                                            if (isDark) 0.88f else 0.92f
                                        },
                                    ),
                                    scheme.surfaceContainerHigh.copy(
                                        alpha = if (blurEnabled) {
                                            if (isDark) 0.54f else 0.64f
                                        } else {
                                            if (isDark) 0.86f else 0.90f
                                        },
                                    ),
                                ),
                            ),
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (isDark) 0.30f else 0.88f),
                                    scheme.outlineVariant.copy(alpha = if (isDark) 0.28f else 0.45f),
                                ),
                            ),
                            shape = barShape,
                        )
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val totalWidthPx = with(density) { maxWidth.toPx() }
                        val slotWidthPx = totalWidthPx / totalSlots.toFloat()

                        val extraStretchPx = slotWidthPx * 0.18f * stretchFactor
                        val indicatorWidthPx = slotWidthPx + extraStretchPx
                        val rawCenterPx = (visualSlotPos + 0.5f) * slotWidthPx
                        val targetLeftPx = (rawCenterPx - indicatorWidthPx / 2f)
                            .coerceIn(0f, (totalWidthPx - indicatorWidthPx).coerceAtLeast(0f))

                        val indicatorScaleY by animateFloatAsState(
                            targetValue = 1f - (stretchFactor * 0.14f),
                            animationSpec = spring(
                                dampingRatio = motionStyle.damping,
                                stiffness = motionStyle.stiffness,
                            ),
                            label = "indicatorSquash",
                        )

                        val indicatorShape = SquircleShape(
                            cornerRadius = 22.dp,
                            smoothing = indicatorSmoothing,
                        )

                        // Active sliding squircle indicator
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(targetLeftPx.roundToInt(), 0) }
                                .width(with(density) { indicatorWidthPx.toDp() })
                                .fillMaxHeight()
                                .graphicsLayer {
                                    scaleY = indicatorScaleY.coerceIn(0.75f, 1.08f)
                                }
                                .shadow(
                                    elevation = 4.dp,
                                    shape = indicatorShape,
                                    ambientColor = scheme.primary.copy(alpha = 0.22f * indicatorAlpha),
                                    spotColor = scheme.primary.copy(alpha = 0.22f * indicatorAlpha),
                                )
                                .clip(indicatorShape)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            scheme.primary.copy(alpha = (if (isDark) 0.28f else 0.18f) * indicatorAlpha),
                                            scheme.primaryContainer.copy(alpha = (if (isDark) 0.72f else 0.78f) * indicatorAlpha),
                                        ),
                                    ),
                                )
                                .border(
                                    width = 1.dp,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = (if (isDark) 0.34f else 0.78f) * indicatorAlpha),
                                            scheme.primary.copy(alpha = 0.32f * indicatorAlpha),
                                        ),
                                    ),
                                    shape = indicatorShape,
                                ),
                        )

                        // 5-slot interactive row: [0] [1] [spacer for +] [2] [3]
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // Left two tabs: Gallery, Studio
                            destinations.take(2).forEach { dest ->
                                NavTabSlot(
                                    dest = dest,
                                    isSelected = dest.index == currentPage,
                                    clampedPos = clampedPos,
                                    motionStyle = motionStyle,
                                    indicatorSmoothing = indicatorSmoothing,
                                    labelMode = labelMode,
                                    hapticsEnabled = hapticsEnabled,
                                    haptics = haptics,
                                    onClick = { onDestinationSelected(dest.index) },
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            // Center spacer reserved for elevated blurred '+' squircle button
                            Spacer(modifier = Modifier.weight(1f))

                            // Right two tabs: Library, Theme
                            destinations.drop(2).forEach { dest ->
                                NavTabSlot(
                                    dest = dest,
                                    isSelected = dest.index == currentPage,
                                    clampedPos = clampedPos,
                                    motionStyle = motionStyle,
                                    indicatorSmoothing = indicatorSmoothing,
                                    labelMode = labelMode,
                                    hapticsEnabled = hapticsEnabled,
                                    haptics = haptics,
                                    onClick = { onDestinationSelected(dest.index) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            // Elevated Center Blurred Plus (+) Squircle Button
            val plusShape = SquircleShape(cornerRadius = 22.dp, smoothing = 0.84f)
            val plusHaloShape = SquircleShape(cornerRadius = 26.dp, smoothing = 0.86f)

            // Soft glowing blurred halo behind the '+' button
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 0.dp)
                    .size(64.dp)
                    .scale(plusScale)
                    .clip(plusHaloShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                scheme.primary.copy(alpha = if (blurEnabled) 0.42f else 0.18f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 2.dp)
                    .size(58.dp)
                    .scale(plusScale)
                    .onGloballyPositioned { plusRootOffset = it.positionInRoot() }
                    .shadow(
                        elevation = 16.dp,
                        shape = plusShape,
                        ambientColor = scheme.primary.copy(alpha = 0.45f),
                        spotColor = scheme.primary.copy(alpha = 0.45f),
                    )
                    .clip(plusShape)
                    .clickable(
                        interactionSource = plusInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            if (hapticsEnabled) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            onAddClick()
                        },
                    )
                    .testTag("nav_center_plus_button"),
                contentAlignment = Alignment.Center,
            ) {
                // Real-time blurred backdrop slice behind the '+' button
                if (backdropLayer != null &&
                    effectiveFabBlurDp > 0.dp &&
                    !backdropLayer.isReleased &&
                    backdropLayer.size.width > 0 &&
                    backdropLayer.size.height > 0
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .blur(
                                radius = effectiveFabBlurDp,
                                edgeTreatment = BlurredEdgeTreatment.Rectangle,
                            )
                            .drawWithContent {
                                if (!backdropLayer.isReleased && backdropLayer.size.width > 0) {
                                    translate(left = -plusRootOffset.x, top = -plusRootOffset.y) {
                                        drawLayer(backdropLayer)
                                    }
                                }
                            },
                    )
                }

                // Luminous frosted primary tint over blurred pixels
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    scheme.primary.copy(alpha = if (blurEnabled) 0.68f else 0.94f),
                                    scheme.tertiary.copy(alpha = if (blurEnabled) 0.56f else 0.86f),
                                ),
                            ),
                        )
                        .border(
                            width = 1.25.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.78f),
                                    Color.White.copy(alpha = 0.22f),
                                ),
                            ),
                            shape = plusShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.nav_add_widget),
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun NavTabSlot(
    dest: NavDestination,
    isSelected: Boolean,
    clampedPos: Float,
    motionStyle: SquircleMotionStyle,
    indicatorSmoothing: Float,
    labelMode: NavLabelMode,
    hapticsEnabled: Boolean,
    haptics: androidx.compose.ui.hapticfeedback.HapticFeedback,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val proximity = (1f - abs(clampedPos - dest.index)).coerceIn(0f, 1f)

    val iconTint by animateColorAsState(
        targetValue = if (proximity > 0.45f) {
            scheme.onPrimaryContainer
        } else {
            scheme.onSurfaceVariant
        },
        animationSpec = tween(180),
        label = "navIconTint",
    )

    val iconScale by animateFloatAsState(
        targetValue = 0.94f + 0.14f * proximity,
        animationSpec = spring(
            dampingRatio = motionStyle.damping,
            stiffness = motionStyle.stiffness,
        ),
        label = "navIconScale",
    )

    val labelText = stringResource(dest.labelRes)
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(SquircleShape(20.dp, indicatorSmoothing))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = {
                    if (hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onClick()
                },
            )
            .testTag(dest.testTag),
        contentAlignment = Alignment.Center,
    ) {
        when (labelMode) {
            NavLabelMode.ICON_ONLY -> {
                AnimatedContent(
                    targetState = isSelected,
                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                    label = "iconSwap",
                ) { selected ->
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = labelText,
                        tint = iconTint,
                        modifier = Modifier
                            .size(24.dp)
                            .scale(iconScale),
                    )
                }
            }

            NavLabelMode.ALWAYS -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = labelText,
                        tint = iconTint,
                        modifier = Modifier
                            .size(22.dp)
                            .scale(iconScale),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = iconTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            NavLabelMode.ACTIVE_ONLY -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = if (isSelected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = labelText,
                        tint = iconTint,
                        modifier = Modifier
                            .size(22.dp)
                            .scale(iconScale),
                    )
                    AnimatedVisibility(
                        visible = isSelected,
                        enter = fadeIn(tween(160)) + expandHorizontally(expandFrom = Alignment.CenterHorizontally),
                        exit = fadeOut(tween(120)) + shrinkHorizontally(shrinkTowards = Alignment.CenterHorizontally),
                    ) {
                        Text(
                            text = labelText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = iconTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 1.dp),
                        )
                    }
                }
            }
        }
    }
}
