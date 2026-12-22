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
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.R
import com.example.data.LiveWeatherState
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
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun rememberCurrentTimeMillis(tickSeconds: Boolean = false): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner, tickSeconds) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                val current = System.currentTimeMillis()
                now = current
                val delayMs = if (tickSeconds) {
                    (1000L - (current % 1000L)).coerceIn(250L, 1000L)
                } else {
                    (60_000L - (current % 60_000L)).coerceIn(1_000L, 60_000L)
                }
                delay(delayMs)
            }
        }
    }
    return now
}

@Composable
fun ClockWidgetCard(
    config: WidgetConfig,
    isAnalog: Boolean,
    onToggleMode: () -> Unit,
    tickSeconds: Boolean = false,
    onCardClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val nowMillis = rememberCurrentTimeMillis(tickSeconds = tickSeconds)
    val date = remember(nowMillis) { Date(nowMillis) }
    val cal = remember(nowMillis) { Calendar.getInstance().apply { timeInMillis = nowMillis } }

    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val secFormat = remember { SimpleDateFormat(":ss", Locale.getDefault()) }
    val dayFormat = remember { SimpleDateFormat("EEEE, MMM d", Locale.getDefault()) }

    SquircleWidgetSurface(
        config = config,
        modifier = modifier
            .fillMaxWidth()
            .height(178.dp)
            .then(if (onCardClick != null) Modifier.clickable(onClick = onCardClick) else Modifier),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar: Chronometer label + live dot on left, mode toggle chip on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(ObsidianTokens.NeonCyan),
                    )
                    Text(
                        text = "Chronometer",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ObsidianTokens.TextPrimary,
                    )
                }
                DarkGlassPillChip(
                    text = if (isAnalog) "Analog ⌄" else "Digital ⌄",
                    onClick = onToggleMode,
                    testTag = "clock_mode_toggle",
                )
            }

            // Reversed split arrangement: Analog dial ring on the LEFT, right-aligned editorial time + date on the RIGHT
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // Sleek obsidian analog dial on the LEFT
                Box(
                    modifier = Modifier.size(92.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val seconds = cal.get(Calendar.SECOND)
                    val minutes = cal.get(Calendar.MINUTE)
                    val hours = cal.get(Calendar.HOUR)

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = size.minDimension / 2f - 3.dp.toPx()

                        drawCircle(
                            color = Color.White.copy(alpha = 0.06f),
                            radius = radius,
                            center = center,
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.18f),
                            radius = radius,
                            center = center,
                            style = Stroke(1.4.dp.toPx()),
                        )
                        for (i in 0 until 12) {
                            val angle = (i * 30.0 - 90.0) * PI / 180.0
                            val major = i % 3 == 0
                            val inner = radius * if (major) 0.77f else 0.85f
                            val outer = radius * 0.93f
                            drawLine(
                                color = if (major) ObsidianTokens.NeonCyan else Color.White.copy(alpha = 0.28f),
                                start = Offset(
                                    center.x + (cos(angle) * inner).toFloat(),
                                    center.y + (sin(angle) * inner).toFloat(),
                                ),
                                end = Offset(
                                    center.x + (cos(angle) * outer).toFloat(),
                                    center.y + (sin(angle) * outer).toFloat(),
                                ),
                                strokeWidth = if (major) 2.4.dp.toPx() else 1.3.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                        val hourAngle = ((hours + minutes / 60f) * 30.0 - 90.0) * PI / 180.0
                        drawLine(
                            color = Color.White,
                            start = center,
                            end = Offset(
                                center.x + (cos(hourAngle) * radius * 0.46f).toFloat(),
                                center.y + (sin(hourAngle) * radius * 0.46f).toFloat(),
                            ),
                            strokeWidth = 3.2.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                        val minAngle = ((minutes + seconds / 60f) * 6.0 - 90.0) * PI / 180.0
                        drawLine(
                            color = ObsidianTokens.NeonCyan,
                            start = center,
                            end = Offset(
                                center.x + (cos(minAngle) * radius * 0.68f).toFloat(),
                                center.y + (sin(minAngle) * radius * 0.68f).toFloat(),
                            ),
                            strokeWidth = 2.2.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                        drawCircle(
                            color = scheme.primary,
                            radius = 3.5.dp.toPx(),
                            center = center,
                        )
                    }
                }

                // Right-aligned editorial time + date stack
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 14.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Center,
                ) {
                    AnimatedContent(
                        targetState = isAnalog,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                        label = "clockModeSwap",
                    ) { analog ->
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = timeFormat.format(date),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = if (analog) 38.sp else 46.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = ObsidianTokens.TextPrimary,
                            )
                            if (tickSeconds && !analog) {
                                Text(
                                    text = secFormat.format(date),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                    ),
                                    color = ObsidianTokens.TextMuted,
                                    modifier = Modifier.padding(bottom = 8.dp, start = 2.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = dayFormat.format(date),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = ObsidianTokens.TextMuted,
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
    liveWeather: LiveWeatherState = LiveWeatherState(),
    onToggleUnit: () -> Unit,
    onCardClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    fun fmt(c: Int): Int = if (useFahrenheit) (c * 9f / 5f + 32f).roundToInt() else c
    val tempValue = "${fmt(liveWeather.tempCelsius)}°"
    val highVal = "${fmt(liveWeather.highCelsius)}°"
    val lowVal = "${fmt(liveWeather.lowCelsius)}°"
    val unitLabel = if (useFahrenheit) "°F ⌄" else "°C ⌄"
    val skyColor = ObsidianTokens.NeonCyan

    SquircleWidgetSurface(
        config = config,
        modifier = modifier
            .fillMaxWidth()
            .height(182.dp)
            .then(if (onCardClick != null) Modifier.clickable(onClick = onCardClick) else Modifier),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            SampledBackdropImage(
                resId = R.drawable.img_weather_sky,
                contentDescription = stringResource(R.string.cd_weather_backdrop),
                maxWidthPx = 576,
                maxHeightPx = 320,
                contentScale = ContentScale.Crop,
                alpha = 0.28f,
                modifier = Modifier.fillMaxSize(),
            )
            // Deep obsidian vignette over sky backdrop
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color(0xCC04060A),
                            0.60f to Color(0xBB05070B),
                            1.0f to Color(0xE605080E),
                        ),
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
                                tint = ObsidianTokens.NeonAmber,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = liveWeather.locationName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = ObsidianTokens.TextPrimary,
                            )
                            if (liveWeather.isLiveData) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "• Live",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ObsidianTokens.NeonMint,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = tempValue,
                                style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                                color = ObsidianTokens.TextPrimary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "/ ${liveWeather.conditionLabel}",
                                style = MaterialTheme.typography.titleMedium,
                                color = ObsidianTokens.TextMuted,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }
                    }

                    DarkGlassPillChip(
                        text = unitLabel,
                        onClick = onToggleUnit,
                        testTag = "weather_unit_toggle",
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Hourly smooth curve with white tip dot
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp),
                    ) {
                        val temps = liveWeather.hourlyTempsC
                        val minT = (temps.minOrNull() ?: 10).toFloat()
                        val maxT = (temps.maxOrNull() ?: 25).toFloat()
                        val span = (maxT - minT).coerceAtLeast(1f)
                        val pts = if (temps.size >= 2) {
                            temps.map { ((it - minT) / span * 0.76f + 0.12f).coerceIn(0.10f, 0.90f) }
                        } else {
                            listOf(0.35f, 0.55f, 0.80f, 0.72f, 0.48f, 0.30f)
                        }
                        val step = size.width / (pts.size - 1).coerceAtLeast(1)
                        val path = Path()
                        pts.forEachIndexed { idx, v ->
                            val x = idx * step
                            val y = (1f - v) * size.height
                            if (idx == 0) path.moveTo(x, y) else {
                                val prevX = (idx - 1) * step
                                val prevY = (1f - pts[idx - 1]) * size.height
                                val midX = (prevX + x) / 2f
                                path.cubicTo(midX, prevY, midX, y, x, y)
                            }
                        }
                        drawPath(
                            path = path,
                            brush = Brush.horizontalGradient(listOf(skyColor, Color.White)),
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                        )
                        val peakIdx = pts.indices.maxByOrNull { pts[it] } ?: 0
                        val px = peakIdx * step
                        val py = (1f - pts[peakIdx]) * size.height
                        drawCircle(Color.White.copy(alpha = 0.30f), radius = 8.dp.toPx(), center = Offset(px, py))
                        drawCircle(Color.White, radius = 4.dp.toPx(), center = Offset(px, py))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "High $highVal",
                            style = MaterialTheme.typography.labelMedium,
                            color = ObsidianTokens.TextMuted,
                        )
                        Text(
                            text = "Low $lowVal · Humidity ${liveWeather.humidityPct}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = ObsidianTokens.TextMuted,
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
    animateWave: Boolean = false,
    onCardClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val wavePhase = if (isPlaying && animateWave) {
        val infinite = rememberInfiniteTransition(label = "eqAnim")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(1800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "wavePhase",
        ).value
    } else {
        0f
    }

    val artScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.93f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "artScale",
    )

    val equalizerHeights = remember(wavePhase, isPlaying) {
        List(20) { i ->
            if (isPlaying) {
                0.28f + 0.68f * ((sin(wavePhase + i * 0.65f) + 1f) / 2f)
            } else {
                0.24f + ((i * 19) % 50) / 100f
            }
        }
    }

    SquircleWidgetSurface(
        config = config,
        modifier = modifier
            .fillMaxWidth()
            .height(152.dp)
            .then(if (onCardClick != null) Modifier.clickable(onClick = onCardClick) else Modifier),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(106.dp)
                    .scale(artScale)
                    .clip(SquircleShape(22.dp, config.squircleSmoothing))
                    .border(1.dp, ObsidianTokens.RimBorder, SquircleShape(22.dp, config.squircleSmoothing)),
            ) {
                SampledBackdropImage(
                    resId = R.drawable.img_album_vinyl,
                    contentDescription = stringResource(R.string.cd_album_art),
                    maxWidthPx = 256,
                    maxHeightPx = 256,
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
                        text = track.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = ObsidianTokens.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    DarkGlassPillChip(text = track.bpmLabel)
                }

                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = ObsidianTokens.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Transaction-card style 20 vertical capsule bars + sleek controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    VerticalCapsuleBarMeter(
                        progress = if (isPlaying) 0.68f else 0.35f,
                        accentColor = ObsidianTokens.NeonCyan,
                        barCount = 16,
                        heights = equalizerHeights,
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                            .padding(end = 10.dp),
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(ObsidianTokens.SubTileFill)
                                .border(1.dp, ObsidianTokens.SubTileBorder, CircleShape)
                                .clickable(onClick = onPrev)
                                .testTag("media_prev_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = stringResource(R.string.cd_prev_track),
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable(onClick = onTogglePlay)
                                .testTag("media_play_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(R.string.cd_play_pause),
                                tint = ObsidianTokens.PillActionDark,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(ObsidianTokens.SubTileFill)
                                .border(1.dp, ObsidianTokens.SubTileBorder, CircleShape)
                                .clickable(onClick = onNext)
                                .testTag("media_next_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = stringResource(R.string.cd_next_track),
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalendarWidgetCard(
    config: WidgetConfig,
    onCardClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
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
        modifier = modifier
            .height(190.dp)
            .then(if (onCardClick != null) Modifier.clickable(onClick = onCardClick) else Modifier),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = monthFormat.format(cal.time),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ObsidianTokens.TextPrimary,
                )
                DarkGlassPillChip(text = "Today")
            }

            Column {
                Text(
                    text = todayDay.toString(),
                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                    color = ObsidianTokens.TextPrimary,
                )
                Text(
                    text = SimpleDateFormat("EEEE", Locale.getDefault()).format(cal.time),
                    style = MaterialTheme.typography.bodySmall,
                    color = ObsidianTokens.TextMuted,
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
                            .clip(CircleShape)
                            .background(if (isToday) Color.White else Color.Transparent)
                            .padding(horizontal = 7.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = if (isToday) ObsidianTokens.PillActionDark.copy(alpha = 0.7f) else ObsidianTokens.TextMuted,
                        )
                        Text(
                            text = num.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isToday) ObsidianTokens.PillActionDark else ObsidianTokens.TextPrimary,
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
    onCardClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val completedCount = habits.count { it.completed }
    val ratio by animateFloatAsState(
        targetValue = if (habits.isEmpty()) 0f else completedCount.toFloat() / habits.size.toFloat(),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "habitProgress",
    )

    SquircleWidgetSurface(
        config = config,
        modifier = modifier
            .fillMaxWidth()
            .then(if (onCardClick != null) Modifier.clickable(onClick = onCardClick) else Modifier),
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
                    text = "Daily Rhythm",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ObsidianTokens.TextPrimary,
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "$completedCount",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = ObsidianTokens.TextPrimary,
                    )
                    Text(
                        text = " / ${habits.size} done",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ObsidianTokens.TextMuted,
                        modifier = Modifier.padding(bottom = 1.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            HotTipProgressBar(
                progress = ratio,
                startColor = ObsidianTokens.NeonPink,
                endColor = Color(0xFFFFB0D2),
                height = 12.dp,
            )

            Spacer(modifier = Modifier.height(14.dp))

            habits.forEach { habit ->
                val checkBg by animateColorAsState(
                    targetValue = if (habit.completed) Color.White else ObsidianTokens.SubTileFill,
                    animationSpec = tween(180),
                    label = "habitBg",
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(SquircleShape(14.dp, 0.7f))
                        .clickable { onToggleHabit(habit.id) }
                        .padding(vertical = 7.dp, horizontal = 4.dp)
                        .testTag("habit_row_${habit.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(SquircleShape(8.dp, 0.78f))
                            .background(checkBg)
                            .border(1.dp, ObsidianTokens.RimBorder, SquircleShape(8.dp, 0.78f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (habit.completed) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Completed",
                                tint = ObsidianTokens.PillActionDark,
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
                        color = if (habit.completed) ObsidianTokens.TextMuted else ObsidianTokens.TextPrimary,
                        modifier = Modifier.weight(1f),
                    )

                    Text(
                        text = "${habit.streak}d",
                        style = MaterialTheme.typography.labelMedium,
                        color = ObsidianTokens.TextMuted,
                    )
                }
            }
        }
    }
}
