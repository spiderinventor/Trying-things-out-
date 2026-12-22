package com.example.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DayProgressMode
import com.example.model.WidgetConfig
import com.example.model.dailyQuotes
import java.util.Calendar
import kotlin.math.roundToInt

data class BatterySnapshot(
    val levelPercent: Int = 84,
    val isCharging: Boolean = false,
    val tempCelsius: Float = 28.0f,
)

/**
 * Passive, zero-polling BroadcastReceiver listener for real Android battery stats.
 */
@Composable
fun rememberBatterySnapshot(): BatterySnapshot {
    val context = LocalContext.current
    var snapshot by remember { mutableStateOf(readBatteryIntent(context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)))) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                snapshot = readBatteryIntent(intent)
            }
        }
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }
    return snapshot
}

private fun readBatteryIntent(intent: Intent?): BatterySnapshot {
    if (intent == null) return BatterySnapshot()
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
    val pct = if (level >= 0) ((level * 100f) / scale).roundToInt().coerceIn(0, 100) else 84
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL
    val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 280)
    return BatterySnapshot(
        levelPercent = pct,
        isCharging = charging,
        tempCelsius = tempTenths / 10f,
    )
}

@Composable
fun BatteryWidgetCard(
    config: WidgetConfig,
    useFahrenheit: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val battery = rememberBatterySnapshot()
    val tempText = if (useFahrenheit) {
        "${((battery.tempCelsius * 9f / 5f) + 32f).roundToInt()}°F"
    } else {
        "${battery.tempCelsius.roundToInt()}°C"
    }
    val ringColor = when {
        battery.isCharging -> ObsidianTokens.NeonLime
        battery.levelPercent <= 20 -> ObsidianTokens.NeonPink
        else -> ObsidianTokens.NeonMint
    }

    SquircleWidgetSurface(
        config = config,
        modifier = modifier
            .height(190.dp)
            .clickable(onClick = onClick)
            .testTag("widget_battery_card"),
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
                    text = "Battery",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ObsidianTokens.TextPrimary,
                )
                Icon(
                    imageVector = if (battery.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                    contentDescription = if (battery.isCharging) "Charging" else "Battery level",
                    tint = ringColor,
                    modifier = Modifier.size(18.dp),
                )
            }

            TickedArcGauge(
                progress = battery.levelPercent / 100f,
                accentColor = ringColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
            )

            Column {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "${battery.levelPercent}%",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = ObsidianTokens.TextPrimary,
                    )
                    Text(
                        text = " / 100%",
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianTokens.TextMuted,
                        modifier = Modifier.padding(bottom = 3.dp),
                    )
                }
                Text(
                    text = if (battery.isCharging) "Charging · $tempText" else "Healthy · $tempText",
                    style = MaterialTheme.typography.bodySmall,
                    color = ObsidianTokens.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun QuickCounterWidgetCard(
    config: WidgetConfig,
    count: Int,
    onDelta: (Int) -> Unit,
    onReset: () -> Unit,
    onInspect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SquircleWidgetSurface(
        config = config,
        modifier = modifier
            .height(190.dp)
            .clickable(onClick = onInspect)
            .testTag("widget_counter_card"),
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
                    text = "Counter",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ObsidianTokens.TextPrimary,
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(ObsidianTokens.SubTileFill)
                        .border(1.dp, ObsidianTokens.RimBorder, CircleShape)
                        .clickable(onClick = onReset)
                        .testTag("counter_reset_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset counter",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }

            Column(modifier = Modifier.align(Alignment.CenterHorizontally), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Tap Count",
                    style = MaterialTheme.typography.labelMedium,
                    color = ObsidianTokens.TextMuted,
                )
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                    color = ObsidianTokens.TextPrimary,
                )
            }

            // Card Name card-inspired White Primary + Outlined Dark Glass button pair
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WhitePrimaryPill(
                    text = "",
                    icon = Icons.Rounded.Add,
                    onClick = { onDelta(1) },
                    testTag = "counter_plus_btn",
                    modifier = Modifier.weight(1f).height(38.dp),
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(ObsidianTokens.SubTileFill)
                        .border(1.dp, ObsidianTokens.RimBorder, CircleShape)
                        .clickable { onDelta(-1) }
                        .testTag("counter_minus_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Decrease count",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun DayProgressWidgetCard(
    config: WidgetConfig,
    mode: DayProgressMode,
    onCycleMode: () -> Unit,
    onCardClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val (label, fraction, detail) = remember(mode) {
        val cal = Calendar.getInstance()
        when (mode) {
            DayProgressMode.DAY -> {
                val mins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
                val f = (mins / 1440f).coerceIn(0f, 1f)
                val remH = ((1440 - mins) / 60).coerceAtLeast(0)
                Triple("Day Progress", f, "${remH}h left today")
            }
            DayProgressMode.WEEK -> {
                val dow = ((cal.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7)
                val f = ((dow + cal.get(Calendar.HOUR_OF_DAY) / 24f) / 7f).coerceIn(0f, 1f)
                Triple("Week Progress", f, "Day ${dow + 1} of 7")
            }
            DayProgressMode.MONTH -> {
                val day = cal.get(Calendar.DAY_OF_MONTH)
                val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(28)
                val f = (day.toFloat() / maxDays).coerceIn(0f, 1f)
                Triple("Month Progress", f, "Day $day of $maxDays")
            }
        }
    }
    val pct = (fraction * 100f).roundToInt()
    val animatedFrac by animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "dayProg",
    )

    SquircleWidgetSurface(
        config = config,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick ?: onCycleMode)
            .testTag("widget_day_progress_card"),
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
                Column {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ObsidianTokens.TextPrimary,
                    )
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = ObsidianTokens.TextMuted,
                    )
                }
                DarkGlassPillChip(
                    text = "Switch ⌄",
                    onClick = onCycleMode,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                    color = ObsidianTokens.TextPrimary,
                )
                Text(
                    text = " / 100%",
                    style = MaterialTheme.typography.titleSmall,
                    color = ObsidianTokens.TextMuted,
                    modifier = Modifier.padding(bottom = 5.dp),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 24 vertical capsule bars matching Transaction card
            VerticalCapsuleBarMeter(
                progress = animatedFrac,
                accentColor = ObsidianTokens.NeonCyan,
                barCount = 24,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
            )
        }
    }
}

@Composable
fun DailyQuoteWidgetCard(
    config: WidgetConfig,
    quoteIndex: Int,
    onNextQuote: () -> Unit,
    onCardClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val quote = dailyQuotes[quoteIndex.mod(dailyQuotes.size)]

    SquircleWidgetSurface(
        config = config,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick ?: onNextQuote)
            .testTag("widget_quote_card"),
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.FormatQuote,
                        contentDescription = null,
                        tint = ObsidianTokens.NeonAmber,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Daily Thought",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ObsidianTokens.TextPrimary,
                    )
                }
                DarkGlassPillChip(
                    text = "Next ⌄",
                    onClick = onNextQuote,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            AnimatedContent(
                targetState = quote,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "quoteSwap",
            ) { q ->
                Column {
                    Text(
                        text = "“${q.first}”",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontStyle = FontStyle.Italic,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 22.sp,
                        ),
                        color = ObsidianTokens.TextPrimary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "— ${q.second}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ObsidianTokens.TextMuted,
                    )
                }
            }
        }
    }
}
