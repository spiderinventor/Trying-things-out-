package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.HabitItem
import com.example.model.TrackPreview
import com.example.model.WidgetConfig
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun rememberCurrentTimeMillis(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            val current = System.currentTimeMillis()
            now = current
            val delayMs = (1000L - (current % 1000L)).coerceIn(250L, 1000L)
            delay(delayMs)
        }
    }
    return now
}

@Composable
fun ClockWidgetCard(
    config: WidgetConfig,
    isAnalog: Boolean,
    onToggleMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val nowMillis = rememberCurrentTimeMillis()
    val date = remember(nowMillis) { Date(nowMillis) }
    val cal = remember(nowMillis) { Calendar.getInstance().apply { timeInMillis = nowMillis } }

    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val secFormat = remember { SimpleDateFormat(":ss", Locale.getDefault()) }
    val dayFormat = remember { SimpleDateFormat("EEEE · MMM d", Locale.getDefault()) }

    SquircleWidgetSurface(
        config = config,
        modifier = modifier
            .fillMaxWidth()
            .height(178.dp),
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(scheme.primary),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.widget_clock_label).uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    AnimatedContent(
                        targetState = isAnalog,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                        label = "clockModeSwap",
                    ) { analog ->
                        if (analog) {
                            Column {
                                Text(
                                    text = timeFormat.format(date),
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = scheme.onSurface,
                                )
                                Text(
                                    text = dayFormat.format(date),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = timeFormat.format(date),
                                    style = MaterialTheme.typography.displayLarge,
                                    color = scheme.onSurface,
                                )
                                Text(
                                    text = secFormat.format(date),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                    ),
                                    color = scheme.primary,
                                    modifier = Modifier.padding(bottom = 8.dp, start = 2.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    if (!isAnalog) {
                        Text(
                            text = dayFormat.format(date),
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = "Analog sweep dial",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.primary,
                        )
                    }
                }

                // Right visual: Analog dial or geometric accent ring
                Box(
                    modifier = Modifier.size(112.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val seconds = cal.get(Calendar.SECOND)
                    val minutes = cal.get(Calendar.MINUTE)
                    val hours = cal.get(Calendar.HOUR)

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = size.minDimension / 2f - 4.dp.toPx()

                        // Dial base
                        drawCircle(
                            color = scheme.primaryContainer.copy(alpha = if (isAnalog) 0.55f else 0.30f),
                            radius = radius,
                            center = center,
                        )
                        // Tick marks
                        for (i in 0 until 12) {
                            val angle = (i * 30.0 - 90.0) * PI / 180.0
                            val major = i % 3 == 0
                            val inner = radius * if (major) 0.78f else 0.85f
                            val outer = radius * 0.94f
                            drawLine(
                                color = if (major) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.35f),
                                start = Offset(
                                    center.x + (cos(angle) * inner).toFloat(),
                                    center.y + (sin(angle) * inner).toFloat(),
                                ),
                                end = Offset(
                                    center.x + (cos(angle) * outer).toFloat(),
                                    center.y + (sin(angle) * outer).toFloat(),
                                ),
                                strokeWidth = if (major) 3.dp.toPx() else 1.5.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                        // Hour hand
                        val hourAngle = ((hours + minutes / 60f) * 30.0 - 90.0) * PI / 180.0
                        drawLine(
                            color = scheme.onSurface,
                            start = center,
                            end = Offset(
                                center.x + (cos(hourAngle) * radius * 0.48f).toFloat(),
                                center.y + (sin(hourAngle) * radius * 0.48f).toFloat(),
                            ),
                            strokeWidth = 4.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                        // Minute hand
                        val minAngle = ((minutes + seconds / 60f) * 6.0 - 90.0) * PI / 180.0
                        drawLine(
                            color = scheme.onSurface,
                            start = center,
                            end = Offset(
                                center.x + (cos(minAngle) * radius * 0.68f).toFloat(),
                                center.y + (sin(minAngle) * radius * 0.68f).toFloat(),
                            ),
                            strokeWidth = 2.6.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                        // Second hand
                        val secAngle = (seconds * 6.0 - 90.0) * PI / 180.0
                        drawLine(
                            color = scheme.tertiary,
                            start = center,
                            end = Offset(
                                center.x + (cos(secAngle) * radius * 0.78f).toFloat(),
                                center.y + (sin(secAngle) * radius * 0.78f).toFloat(),
                            ),
                            strokeWidth = 1.6.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                        drawCircle(
                            color = scheme.tertiary,
                            radius = 4.dp.toPx(),
                            center = center,
                        )
                    }
                }
            }

            // Toggle mode button
            IconButton(
                onClick = onToggleMode,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .testTag("clock_mode_toggle"),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(SquircleShape(10.dp, 0.7f))
                        .background(scheme.surface.copy(alpha = 0.7f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = stringResource(R.string.cd_toggle_clock_mode),
                        tint = scheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun WeatherWidgetCard(
    config: WidgetConfig,
    useFahrenheit: Boolean,
    onToggleUnit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val tempValue = if (useFahrenheit) "66°" else "19°"
    val highLow = if (useFahrenheit) "H 71° · L 54°" else "H 22° · L 12°"
    val unitLabel = if (useFahrenheit) "°F" else "°C"

    SquircleWidgetSurface(
        config = config,
        modifier = modifier
            .fillMaxWidth()
            .height(178.dp),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Scenic backdrop
            Image(
                painter = painterResource(id = R.drawable.img_weather_sky),
                contentDescription = stringResource(R.string.cd_weather_backdrop),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Contrast gradient scrim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.28f),
                            0.55f to Color.Black.copy(alpha = 0.42f),
                            1.0f to Color.Black.copy(alpha = 0.72f),
                        )
                    ),
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.WbSunny,
                                contentDescription = null,
                                tint = Color(0xFFFFD599),
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "GOLDEN RIDGE · ${stringResource(R.string.widget_weather_label).uppercase()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.88f),
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = tempValue,
                                style = MaterialTheme.typography.displayLarge,
                                color = Color.White,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.padding(bottom = 8.dp)) {
                                Text(
                                    text = "Partly Clear",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                )
                                Text(
                                    text = highLow,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.80f),
                                )
                            }
                        }
                    }

                    // Unit toggle pill with 48dp accessible hit target
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(SquircleShape(14.dp, 0.75f))
                            .clickable(onClick = onToggleUnit)
                            .background(Color.White.copy(alpha = 0.22f))
                            .border(
                                1.dp,
                                Color.White.copy(alpha = 0.35f),
                                SquircleShape(14.dp, 0.75f),
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("weather_unit_toggle"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = unitLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                        )
                    }
                }

                // Smooth hourly curve sparkline
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp),
                ) {
                    val points = listOf(0.55f, 0.38f, 0.22f, 0.28f, 0.48f, 0.72f, 0.84f)
                    val step = size.width / (points.size - 1)
                    val path = Path()
                    points.forEachIndexed { idx, v ->
                        val x = idx * step
                        val y = v * size.height
                        if (idx == 0) path.moveTo(x, y) else {
                            val prevX = (idx - 1) * step
                            val prevY = points[idx - 1] * size.height
                            val midX = (prevX + x) / 2f
                            path.cubicTo(midX, prevY, midX, y, x, y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = Color.White.copy(alpha = 0.88f),
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
                    )
                    points.forEachIndexed { idx, v ->
                        val x = idx * step
                        val y = v * size.height
                        drawCircle(
                            color = if (idx == 2) scheme.tertiaryContainer else Color.White,
                            radius = if (idx == 2) 4.5.dp.toPx() else 2.5.dp.toPx(),
                            center = Offset(x, y),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MediaWidgetCard(
    config: WidgetConfig,
    track: TrackPreview,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val wavePhase = if (isPlaying) {
        val infinite = rememberInfiniteTransition(label = "eqAnim")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(1600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "wavePhase",
        ).value
    } else {
        0f
    }

    val artScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.90f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "artScale",
    )

    SquircleWidgetSurface(
        config = config,
        modifier = modifier
            .fillMaxWidth()
            .height(142.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Album artwork in squircle
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .scale(artScale)
                    .clip(SquircleShape(22.dp, config.squircleSmoothing)),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_album_vinyl),
                    contentDescription = stringResource(R.string.cd_album_art),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.widget_media_label).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.primary,
                    )
                    Text(
                        text = track.bpmLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${track.artist} · ${stringResource(R.string.widget_media_note)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Equalizer + controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(24.dp)
                            .padding(end = 8.dp),
                    ) {
                        val bars = 12
                        val spacing = size.width / bars
                        val barW = spacing * 0.50f
                        for (i in 0 until bars) {
                            val amp = if (isPlaying) {
                                0.30f + 0.65f * ((sin(wavePhase + i * 0.7f) + 1f) / 2f)
                            } else {
                                0.22f
                            }
                            val barH = size.height * amp
                            drawRoundRect(
                                color = if (i % 3 == 0) scheme.primary else scheme.secondary.copy(alpha = 0.65f),
                                topLeft = Offset(i * spacing, (size.height - barH) / 2f),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onPrev,
                            modifier = Modifier.testTag("media_prev_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = stringResource(R.string.cd_prev_track),
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }

                        IconButton(
                            onClick = onTogglePlay,
                            modifier = Modifier.testTag("media_play_button"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(SquircleShape(14.dp, 0.8f))
                                    .background(scheme.primary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.cd_play_pause),
                                    tint = scheme.onPrimary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }

                        IconButton(
                            onClick = onNext,
                            modifier = Modifier.testTag("media_next_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = stringResource(R.string.cd_next_track),
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FocusRingWidgetCard(
    config: WidgetConfig,
    focusMinutes: Int,
    goalMinutes: Int,
    onAddMinutes: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val targetProgress = (focusMinutes.toFloat() / goalMinutes.toFloat()).coerceIn(0f, 1f)
    val animatedSweep by animateFloatAsState(
        targetValue = targetProgress * 360f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "focusSweep",
    )

    SquircleWidgetSurface(
        config = config,
        modifier = modifier.height(176.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.widget_focus_label).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box(
                modifier = Modifier.size(84.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 9.dp.toPx()
                    val inset = strokeW / 2f
                    val arcSize = Size(size.width - strokeW, size.height - strokeW)
                    drawArc(
                        color = scheme.primaryContainer.copy(alpha = 0.55f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(strokeW, cap = StrokeCap.Round),
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(scheme.primary, scheme.tertiary, scheme.primary),
                        ),
                        startAngle = -90f,
                        sweepAngle = animatedSweep,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(strokeW, cap = StrokeCap.Round),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${focusMinutes}m",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = scheme.onSurface,
                    )
                    Text(
                        text = "/${goalMinutes}m",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                        color = scheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = { onAddMinutes(10) },
                    shape = SquircleShape(12.dp, 0.72f),
                    color = scheme.primaryContainer,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("focus_add_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add 10 focus minutes",
                            tint = scheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "10m",
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.onPrimaryContainer,
                        )
                    }
                }
                IconButton(
                    onClick = { onAddMinutes(0) },
                    modifier = Modifier.testTag("focus_reset_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset focus timer",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun CalendarWidgetCard(
    config: WidgetConfig,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val cal = remember { Calendar.getInstance() }
    val monthFormat = remember { SimpleDateFormat("MMMM", Locale.getDefault()) }
    val weekdayFormat = remember { SimpleDateFormat("EEE", Locale.getDefault()) }
    val todayDay = cal.get(Calendar.DAY_OF_MONTH)

    val weekDays = remember {
        val list = mutableListOf<Pair<String, Int>>()
        val start = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -2) }
        for (i in 0 until 5) {
            list.add(weekdayFormat.format(start.time).take(2).uppercase() to start.get(Calendar.DAY_OF_MONTH))
            start.add(Calendar.DAY_OF_YEAR, 1)
        }
        list
    }

    SquircleWidgetSurface(
        config = config,
        modifier = modifier.height(176.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = monthFormat.format(cal.time).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = scheme.tertiary,
            )

            Column {
                Text(
                    text = todayDay.toString(),
                    style = MaterialTheme.typography.displayMedium,
                    color = scheme.onSurface,
                )
                Text(
                    text = SimpleDateFormat("EEEE", Locale.getDefault()).format(cal.time),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                weekDays.forEach { (label, num) ->
                    val isToday = num == todayDay
                    Column(
                        modifier = Modifier
                            .clip(SquircleShape(10.dp, 0.72f))
                            .background(if (isToday) scheme.primary else Color.Transparent)
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = if (isToday) scheme.onPrimary.copy(alpha = 0.85f) else scheme.onSurfaceVariant,
                        )
                        Text(
                            text = num.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (isToday) scheme.onPrimary else scheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HabitChecklistWidgetCard(
    config: WidgetConfig,
    habits: List<HabitItem>,
    onToggleHabit: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val completedCount = habits.count { it.completed }
    val ratio by animateFloatAsState(
        targetValue = if (habits.isEmpty()) 0f else completedCount.toFloat() / habits.size.toFloat(),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "habitProgress",
    )

    SquircleWidgetSurface(
        config = config,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.widget_habits_label).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                Text(
                    text = "$completedCount / ${habits.size} done",
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.primary,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Smooth progress rail
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(scheme.surfaceVariant),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio.coerceIn(0f, 1f))
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(listOf(scheme.primary, scheme.tertiary)),
                        ),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            habits.forEach { habit ->
                val checkBg by animateColorAsState(
                    targetValue = if (habit.completed) scheme.primary else scheme.surfaceContainerHighest,
                    animationSpec = tween(180),
                    label = "habitBg",
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(SquircleShape(14.dp, 0.7f))
                        .clickable { onToggleHabit(habit.id) }
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                        .testTag("habit_row_${habit.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(SquircleShape(8.dp, 0.78f))
                            .background(checkBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (habit.completed) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Completed",
                                tint = scheme.onPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = habit.title,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            textDecoration = if (habit.completed) TextDecoration.LineThrough else TextDecoration.None,
                        ),
                        color = if (habit.completed) scheme.onSurfaceVariant else scheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )

                    Text(
                        text = "${habit.streak}d",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.tertiary,
                    )
                }
            }
        }
    }
}
