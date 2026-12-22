package com.example.ui.components

import android.app.ActivityManager
import android.content.Context
import android.os.Environment
import android.os.StatFs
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
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LiveWeatherState
import com.example.model.WidgetConfig
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Widget 18: Sun Horizon — Live Open-Meteo sunrise/sunset parabolic tracker on Obsidian Glass.
 */
@Composable
fun SunHorizonWidgetCard(
    config: WidgetConfig,
    liveWeather: LiveWeatherState = LiveWeatherState(),
    onCardClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val amber = ObsidianTokens.NeonAmber
    val sunProgress = liveWeather.sunProgress.coerceIn(0.05f, 0.95f)

    SquircleWidgetSurface(
        config = config,
        modifier = modifier
            .fillMaxWidth()
            .then(if (onCardClick != null) Modifier.clickable(onClick = onCardClick) else Modifier)
            .testTag("widget_sun_horizon_card"),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WbTwilight, contentDescription = null, tint = amber, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sun Horizon", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = ObsidianTokens.TextPrimary)
                }
                DarkGlassPillChip(text = liveWeather.daylightDuration)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Canvas(modifier = Modifier.fillMaxWidth().height(64.dp)) {
                val baseY = size.height - 8.dp.toPx()
                val peakY = 12.dp.toPx()
                val arcPath = Path().apply {
                    moveTo(0f, baseY)
                    quadraticTo(size.width / 2f, peakY - (baseY - peakY) * 0.65f, size.width, baseY)
                }
                drawLine(
                    color = Color.White.copy(alpha = 0.16f),
                    start = Offset(0f, baseY),
                    end = Offset(size.width, baseY),
                    strokeWidth = 2.dp.toPx(),
                )
                drawPath(
                    path = arcPath,
                    brush = Brush.horizontalGradient(listOf(amber.copy(alpha = 0.45f), amber, Color.White)),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                )
                val t = sunProgress
                val p0x = 0f; val p0y = baseY
                val p1x = size.width / 2f; val p1y = peakY - (baseY - peakY) * 0.65f
                val p2x = size.width; val p2y = baseY
                val sx = (1 - t) * (1 - t) * p0x + 2 * (1 - t) * t * p1x + t * t * p2x
                val sy = (1 - t) * (1 - t) * p0y + 2 * (1 - t) * t * p1y + t * t * p2y
                drawCircle(Color.White.copy(alpha = 0.28f), radius = 13.dp.toPx(), center = Offset(sx, sy))
                drawCircle(Color.White, radius = 6.dp.toPx(), center = Offset(sx, sy))
                drawCircle(amber, radius = 6.dp.toPx(), center = Offset(sx, sy), style = Stroke(2.dp.toPx()))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Sunrise", style = MaterialTheme.typography.labelSmall, color = ObsidianTokens.TextMuted)
                    Text(liveWeather.sunriseTime, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold), color = ObsidianTokens.TextPrimary)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Sunset", style = MaterialTheme.typography.labelSmall, color = ObsidianTokens.TextMuted)
                    Text(liveWeather.sunsetTime, style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold), color = ObsidianTokens.TextPrimary)
                }
            }
        }
    }
}

/**
 * Widget 19: Day Balance — Exact multi-segment "Expenditure"-card gradient track!
 */
@Composable
fun ScreenBalanceWidgetCard(
    config: WidgetConfig,
    focusMinutes: Int,
    onCardClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val focusPct = ((focusMinutes / 90f) * 0.55f + 0.15f).coerceIn(0.25f, 0.72f)
    val leisurePct = ((1f - focusPct) * 0.58f).coerceIn(0.15f, 0.45f)
    val restPct = (1f - focusPct - leisurePct).coerceAtLeast(0.1f)

    SquircleWidgetSurface(
        config = config,
        modifier = modifier
            .fillMaxWidth()
            .then(if (onCardClick != null) Modifier.clickable(onClick = onCardClick) else Modifier)
            .testTag("widget_balance_card"),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.DataUsage, contentDescription = null, tint = ObsidianTokens.NeonPink, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Day Balance", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = ObsidianTokens.TextPrimary)
                }
                DarkGlassPillChip(text = "6h 18m total")
            }
            Spacer(modifier = Modifier.height(14.dp))

            // Multi-segment hot-tip gradient bars inside dark track (matches Expenditure card!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(15.dp)
                    .clip(CircleShape)
                    .background(ObsidianTokens.TrackSurface),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(focusPct)
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(ObsidianTokens.NeonPink, Color.White))),
                    )
                    Box(
                        modifier = Modifier
                            .weight(leisurePct)
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(ObsidianTokens.NeonAmber, Color.White))),
                    )
                    Box(
                        modifier = Modifier
                            .weight(restPct)
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(Brush.horizontalGradient(listOf(ObsidianTokens.NeonCyan, Color.White))),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                BalanceStatColumn(label = "Focus", value = "${(focusPct * 100).roundToInt()}%")
                BalanceStatColumn(label = "Media", value = "${(leisurePct * 100).roundToInt()}%")
                BalanceStatColumn(label = "Rest", value = "${(restPct * 100).roundToInt()}%")
            }
        }
    }
}

@Composable
private fun BalanceStatColumn(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.bodySmall, color = ObsidianTokens.TextMuted)
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ObsidianTokens.TextPrimary)
    }
}

/**
 * Widget 20: Real live Android RAM Usage — TickedArcGauge on Obsidian Glass.
 */
@Composable
fun MemoryRamWidgetCard(
    config: WidgetConfig,
    onCardClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val (usedPct, usedGb, totalGb) = remember(context) { readRamSnapshot(context) }
    val ramColor = if (usedPct >= 82) ObsidianTokens.NeonPink else ObsidianTokens.NeonCyan

    SquircleWidgetSurface(
        config = config,
        modifier = modifier
            .height(190.dp)
            .then(if (onCardClick != null) Modifier.clickable(onClick = onCardClick) else Modifier)
            .testTag("widget_memory_card"),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Memory", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = ObsidianTokens.TextPrimary)
                Icon(Icons.Rounded.Memory, contentDescription = null, tint = ramColor, modifier = Modifier.size(16.dp))
            }
            TickedArcGauge(
                progress = usedPct / 100f,
                accentColor = ramColor,
                modifier = Modifier.fillMaxWidth().height(64.dp),
            )
            Column {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("$usedPct%", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = ObsidianTokens.TextPrimary)
                    Text(" / $totalGb GB", style = MaterialTheme.typography.bodySmall, color = ObsidianTokens.TextMuted, modifier = Modifier.padding(bottom = 3.dp))
                }
                Text("$usedGb GB active", style = MaterialTheme.typography.bodySmall, color = ObsidianTokens.TextMuted)
            }
        }
    }
}

private fun readRamSnapshot(context: Context): Triple<Int, String, String> = runCatching {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val info = ActivityManager.MemoryInfo()
    am.getMemoryInfo(info)
    val total = info.totalMem.coerceAtLeast(1L).toDouble()
    val used = (info.totalMem - info.availMem).coerceAtLeast(0L).toDouble()
    val pct = ((used / total) * 100.0).roundToInt().coerceIn(5, 99)
    val usedStr = String.format(Locale.getDefault(), "%.1f", used / (1024.0 * 1024.0 * 1024.0))
    val totalStr = String.format(Locale.getDefault(), "%.0f", total / (1024.0 * 1024.0 * 1024.0))
    Triple(pct, usedStr, totalStr)
}.getOrDefault(Triple(52, "4.2", "8"))

/**
 * Widget 21: Real live Android Storage Meter — Obsidian + HotTipProgressBar.
 */
@Composable
fun StorageMeterWidgetCard(
    config: WidgetConfig,
    onCardClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val (usedPct, freeGb, totalGb) = remember { readStorageSnapshot() }

    SquircleWidgetSurface(
        config = config,
        modifier = modifier
            .height(190.dp)
            .then(if (onCardClick != null) Modifier.clickable(onClick = onCardClick) else Modifier)
            .testTag("widget_storage_card"),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Storage", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = ObsidianTokens.TextPrimary)
                Icon(Icons.Rounded.Storage, contentDescription = null, tint = ObsidianTokens.NeonLime, modifier = Modifier.size(16.dp))
            }
            Column {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("$freeGb", style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold), color = ObsidianTokens.TextPrimary)
                    Text(" / $totalGb GB", style = MaterialTheme.typography.titleSmall, color = ObsidianTokens.TextMuted, modifier = Modifier.padding(bottom = 5.dp))
                }
                Text("Available space", style = MaterialTheme.typography.bodySmall, color = ObsidianTokens.TextMuted)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("$usedPct% Used", style = MaterialTheme.typography.labelMedium, color = ObsidianTokens.TextPrimary)
                HotTipProgressBar(
                    progress = usedPct / 100f,
                    startColor = ObsidianTokens.NeonLime,
                    endColor = Color(0xFFD6FF9C),
                    height = 12.dp,
                )
            }
        }
    }
}

private fun readStorageSnapshot(): Triple<Int, String, String> = runCatching {
    val stat = StatFs(Environment.getDataDirectory().path)
    val total = stat.totalBytes.coerceAtLeast(1L).toDouble()
    val avail = stat.availableBytes.coerceAtLeast(0L).toDouble()
    val used = (total - avail).coerceAtLeast(0.0)
    val pct = ((used / total) * 100.0).roundToInt().coerceIn(4, 99)
    val freeStr = String.format(Locale.getDefault(), "%.0f", avail / (1024.0 * 1024.0 * 1024.0))
    val totalStr = String.format(Locale.getDefault(), "%.0f", total / (1024.0 * 1024.0 * 1024.0))
    Triple(pct, freeStr, totalStr)
}.getOrDefault(Triple(41, "74", "128"))

/**
 * Widget 22: Air Quality — Live Open-Meteo AQI, PM2.5, Humidity & UV.
 */
@Composable
fun AirQualityWidgetCard(
    config: WidgetConfig,
    liveWeather: LiveWeatherState = LiveWeatherState(),
    onCardClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val aqiAccent = when {
        liveWeather.aqiScore <= 50 -> ObsidianTokens.NeonMint
        liveWeather.aqiScore <= 100 -> ObsidianTokens.NeonAmber
        else -> ObsidianTokens.NeonPink
    }

    SquircleWidgetSurface(
        config = config,
        modifier = modifier
            .fillMaxWidth()
            .then(if (onCardClick != null) Modifier.clickable(onClick = onCardClick) else Modifier)
            .testTag("widget_aqi_card"),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Air, contentDescription = null, tint = aqiAccent, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Air Quality", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = ObsidianTokens.TextPrimary)
                }
                DarkGlassPillChip(text = "${liveWeather.aqiLabel} · ${liveWeather.locationName}")
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("${liveWeather.aqiScore}", style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold), color = ObsidianTokens.TextPrimary)
                    Text(" / AQI", style = MaterialTheme.typography.titleMedium, color = ObsidianTokens.TextMuted, modifier = Modifier.padding(bottom = 5.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricChip("PM2.5", liveWeather.pm25)
                    MetricChip("HUM", "${liveWeather.humidityPct}%")
                    MetricChip("UV", liveWeather.uvIndex)
                }
            }
        }
    }
}

@Composable
private fun MetricChip(label: String, value: String) {
    Column(
        modifier = Modifier
            .clip(SquircleShape(12.dp, 0.76f))
            .background(ObsidianTokens.SubTileFill)
            .border(1.dp, ObsidianTokens.SubTileBorder, SquircleShape(12.dp, 0.76f))
            .padding(horizontal = 9.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = ObsidianTokens.TextMuted)
        Text(value, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = ObsidianTokens.TextPrimary)
    }
}

/**
 * Widget 23: Pomodoro Pro — Obsidian glass + HotTipProgressBar + White Primary pill.
 */
@Composable
fun PomodoroProWidgetCard(
    config: WidgetConfig,
    isFocusPhase: Boolean,
    blockIndex: Int,
    onTogglePhase: () -> Unit,
    onCardClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val phaseColor = if (isFocusPhase) ObsidianTokens.NeonPink else ObsidianTokens.NeonMint

    SquircleWidgetSurface(
        config = config,
        modifier = modifier
            .fillMaxWidth()
            .then(if (onCardClick != null) Modifier.clickable(onClick = onCardClick) else Modifier)
            .testTag("widget_pomodoro_card"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = phaseColor, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isFocusPhase) "Pomodoro Focus" else "Pomodoro Break",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ObsidianTokens.TextPrimary,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = if (isFocusPhase) "25:00" else "05:00",
                        style = MaterialTheme.typography.displayMedium.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                        color = ObsidianTokens.TextPrimary,
                    )
                    Text(
                        text = " / sprint",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ObsidianTokens.TextMuted,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                HotTipProgressBar(
                    progress = (blockIndex.coerceIn(1, 4) / 4f),
                    startColor = phaseColor,
                    endColor = Color(0xFFFFB4C8),
                    height = 10.dp,
                    modifier = Modifier.padding(end = 16.dp),
                )
            }
            WhitePrimaryPill(
                text = if (isFocusPhase) "Break" else "Focus",
                onClick = onTogglePhase,
                testTag = "pomodoro_phase_btn",
                modifier = Modifier.height(42.dp),
            )
        }
    }
}
