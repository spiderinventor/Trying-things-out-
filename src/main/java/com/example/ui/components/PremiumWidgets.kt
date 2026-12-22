package com.example.ui.components

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SentimentDissatisfied
import androidx.compose.material.icons.rounded.SentimentNeutral
import androidx.compose.material.icons.rounded.SentimentSatisfied
import androidx.compose.material.icons.rounded.SentimentVeryDissatisfied
import androidx.compose.material.icons.rounded.SentimentVerySatisfied
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.data.HealthConnectAvailability
import com.example.data.HealthStepsSnapshot
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.model.WidgetConfig
import com.example.model.sampleNotes
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Widget 11: World Clock (Tokyo, London, NYC) — Obsidian glass tiles.
 */
@Composable
fun WorldClockWidgetCard(
    config: WidgetConfig,
    onCardClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val nowMillis = rememberCurrentTimeMillis(tickSeconds = false)
    val zones = remember {
        listOf(
            Triple("TYO", "Tokyo", "Asia/Tokyo"),
            Triple("LDN", "London", "Europe/London"),
            Triple("NYC", "New York", "America/New_York"),
        )
    }

    SquircleWidgetSurface(
        config = config,
        modifier = modifier
            .fillMaxWidth()
            .then(if (onCardClick != null) Modifier.clickable(onClick = onCardClick) else Modifier)
            .testTag("widget_world_clock_card"),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Public, contentDescription = null, tint = ObsidianTokens.NeonCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("World Clock", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = ObsidianTokens.TextPrimary)
                }
                DarkGlassPillChip(text = "3 Zones")
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                zones.forEach { (code, city, tzId) ->
                    val tz = remember(tzId) { TimeZone.getTimeZone(tzId) }
                    val timeFmt = remember(tzId) { SimpleDateFormat("HH:mm", Locale.getDefault()).apply { timeZone = tz } }
                    val hourFmt = remember(tzId) { SimpleDateFormat("H", Locale.getDefault()).apply { timeZone = tz } }
                    val hour = remember(nowMillis, tzId) { hourFmt.format(Date(nowMillis)).toIntOrNull() ?: 12 }
                    val isDay = hour in 6..18
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(SquircleShape(16.dp, 0.76f))
                            .background(ObsidianTokens.SubTileFill)
                            .border(1.dp, ObsidianTokens.SubTileBorder, SquircleShape(16.dp, 0.76f))
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(code, style = MaterialTheme.typography.labelMedium, color = ObsidianTokens.TextMuted)
                            Icon(
                                imageVector = if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay,
                                contentDescription = if (isDay) "Daytime" else "Nighttime",
                                tint = if (isDay) ObsidianTokens.NeonAmber else ObsidianTokens.NeonCyan,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = timeFmt.format(Date(nowMillis)),
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                            color = ObsidianTokens.TextPrimary,
                            maxLines = 1,
                        )
                        Text(
                            text = city,
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianTokens.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Widget 12: Precision Stopwatch — Obsidian card with White Primary pill control.
 */
@Composable
fun StopwatchWidgetCard(
    config: WidgetConfig,
    seconds: Int,
    running: Boolean,
    onToggleRun: () -> Unit,
    onReset: () -> Unit,
    onTick: () -> Unit,
    onCardClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(running, lifecycleOwner) {
        if (!running) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(1000L)
                onTick()
            }
        }
    }
    val mm = (seconds / 60).toString().padStart(2, '0')
    val ss = (seconds % 60).toString().padStart(2, '0')

    SquircleWidgetSurface(
        config = config,
        modifier = modifier
            .height(190.dp)
            .then(if (onCardClick != null) Modifier.clickable(onClick = onCardClick) else Modifier)
            .testTag("widget_stopwatch_card"),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Stopwatch", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = ObsidianTokens.TextPrimary)
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (running) ObsidianTokens.NeonLime else ObsidianTokens.TextMuted.copy(alpha = 0.4f)),
                )
            }
            Text(
                text = "$mm:$ss",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = ObsidianTokens.TextPrimary,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WhitePrimaryPill(
                    text = if (running) "Pause" else "Start",
                    icon = if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    onClick = onToggleRun,
                    testTag = "stopwatch_toggle_btn",
                    modifier = Modifier.weight(1f).height(38.dp),
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(ObsidianTokens.SubTileFill)
                        .border(1.dp, ObsidianTokens.RimBorder, CircleShape)
                        .clickable(onClick = onReset)
                        .testTag("stopwatch_reset_btn"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset stopwatch", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

/**
 * Widget 13: Milestone Countdown — TickedArcGauge + bold day metric.
 */
@Composable
fun CountdownWidgetCard(
    config: WidgetConfig,
    daysLeft: Int,
    onAdjustDays: (Int) -> Unit,
    onCardClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val ratio = (1f - (daysLeft / 30f)).coerceIn(0.08f, 1f)

    SquircleWidgetSurface(
        config = config,
        modifier = modifier
            .height(190.dp)
            .then(if (onCardClick != null) Modifier.clickable(onClick = onCardClick) else Modifier)
            .testTag("widget_countdown_card"),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Countdown", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = ObsidianTokens.TextPrimary)
                Icon(Icons.Rounded.Event, contentDescription = null, tint = ObsidianTokens.NeonAmber, modifier = Modifier.size(16.dp))
            }

            TickedArcGauge(
                progress = ratio,
                accentColor = ObsidianTokens.NeonAmber,
                modifier = Modifier.fillMaxWidth().height(64.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("$daysLeft", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = ObsidianTokens.TextPrimary)
                    Text(" days", style = MaterialTheme.typography.bodySmall, color = ObsidianTokens.TextMuted, modifier = Modifier.padding(bottom = 3.dp))
                }
                WhitePrimaryPill(
                    text = "+1d",
                    onClick = { onAdjustDays(1) },
                    testTag = "countdown_add_btn",
                    modifier = Modifier.height(34.dp),
                )
            }
        }
    }
}

/**
 * Widget 14: Hydration Tracker — Spending Limit / Vacation hot-tip bar aesthetic.
 */
@Composable
fun HydrationWidgetCard(
    config: WidgetConfig,
    glasses: Int,
    goal: Int,
    onAddGlass: (Int) -> Unit,
    onCardClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val ml = glasses * 250
    val goalMl = goal * 250
    val progress = (glasses.toFloat() / goal.coerceAtLeast(1)).coerceIn(0f, 1f)

    SquircleWidgetSurface(
        config = config,
        modifier = modifier
            .fillMaxWidth()
            .then(if (onCardClick != null) Modifier.clickable(onClick = onCardClick) else Modifier)
            .testTag("widget_hydration_card"),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = ObsidianTokens.NeonCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Hydration", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = ObsidianTokens.TextPrimary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(ObsidianTokens.SubTileFill)
                            .border(1.dp, ObsidianTokens.RimBorder, CircleShape)
                            .clickable { onAddGlass(0) }
                            .testTag("hydration_reset_btn"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset water intake", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    WhitePrimaryPill(
                        text = "250ml",
                        icon = Icons.Rounded.Add,
                        onClick = { onAddGlass(1) },
                        testTag = "hydration_add_btn",
                        modifier = Modifier.height(36.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("${ml} ml", style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold), color = ObsidianTokens.TextPrimary)
                Text(" / $goalMl ml", style = MaterialTheme.typography.titleSmall, color = ObsidianTokens.TextMuted, modifier = Modifier.padding(bottom = 4.dp))
            }
            Spacer(modifier = Modifier.height(12.dp))
            HotTipProgressBar(
                progress = progress,
                startColor = ObsidianTokens.NeonCyan,
                endColor = Color(0xFF8BE2FF),
                height = 14.dp,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "$glasses of $goal glasses completed",
                style = MaterialTheme.typography.bodySmall,
                color = ObsidianTokens.TextMuted,
            )
        }
    }
}

/**
 * Widget 15: Steps Count — TickedArcGauge + Native Android Health Connect & hardware step counter.
 */
@Composable
fun StepsWidgetCard(
    config: WidgetConfig,
    steps: Int,
    goal: Int,
    healthSnapshot: HealthStepsSnapshot = HealthStepsSnapshot(),
    onSyncHealth: () -> Unit = {},
    onAddSteps: (Int) -> Unit,
    onCardClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val pct = (steps.toFloat() / goal.coerceAtLeast(1)).coerceIn(0f, 1f)
    val km = String.format(Locale.getDefault(), "%.1f", steps * 0.00078)
    val sourceLabel = when {
        healthSnapshot.isSyncedFromHealthConnect -> "Health"
        healthSnapshot.availability == HealthConnectAvailability.AVAILABLE -> "Sync"
        else -> "Sensor"
    }

    SquircleWidgetSurface(
        config = config,
        modifier = modifier
            .height(190.dp)
            .then(if (onCardClick != null) Modifier.clickable(onClick = onCardClick) else Modifier)
            .testTag("widget_steps_card"),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Steps Count",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ObsidianTokens.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = sourceLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (healthSnapshot.isSyncedFromHealthConnect) ObsidianTokens.NeonLime else ObsidianTokens.TextMuted,
                    )
                    Icon(
                        imageVector = Icons.Rounded.DirectionsWalk,
                        contentDescription = null,
                        tint = ObsidianTokens.NeonLime,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            TickedArcGauge(
                progress = pct,
                accentColor = ObsidianTokens.NeonLime,
                modifier = Modifier.fillMaxWidth().height(64.dp),
            )
            Column {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = String.format(Locale.getDefault(), "%,d", steps),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = ObsidianTokens.TextPrimary,
                    )
                    Text(
                        text = " / $km km",
                        style = MaterialTheme.typography.labelSmall,
                        color = ObsidianTokens.TextMuted,
                        modifier = Modifier.padding(bottom = 2.dp),
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WhitePrimaryPill(
                        text = if (healthSnapshot.isSyncedFromHealthConnect) "Synced" else "Health",
                        icon = Icons.Rounded.Sync,
                        onClick = onSyncHealth,
                        testTag = "steps_health_sync_btn",
                        modifier = Modifier.weight(1f).height(34.dp),
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(34.dp)
                            .clip(CircleShape)
                            .background(ObsidianTokens.SubTileFill)
                            .border(1.dp, ObsidianTokens.RimBorder, CircleShape)
                            .clickable { onAddSteps(500) }
                            .padding(horizontal = 10.dp)
                            .testTag("steps_add_btn"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "+500",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Widget 16: Mood Check — 5 obsidian glass tiles.
 */
@Composable
fun MoodCheckWidgetCard(
    config: WidgetConfig,
    selectedMoodIndex: Int,
    onSelectMood: (Int) -> Unit,
    onCardClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val moods = remember {
        listOf(
            Triple("Low", Icons.Rounded.SentimentVeryDissatisfied, Color(0xFFF87171)),
            Triple("Meh", Icons.Rounded.SentimentDissatisfied, Color(0xFFFB923C)),
            Triple("Okay", Icons.Rounded.SentimentNeutral, Color(0xFFFACC15)),
            Triple("Good", Icons.Rounded.SentimentSatisfied, ObsidianTokens.NeonLime),
            Triple("Great", Icons.Rounded.SentimentVerySatisfied, ObsidianTokens.NeonCyan),
        )
    }

    SquircleWidgetSurface(
        config = config,
        modifier = modifier
            .fillMaxWidth()
            .then(if (onCardClick != null) Modifier.clickable(onClick = onCardClick) else Modifier)
            .testTag("widget_mood_card"),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Mood Check", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = ObsidianTokens.TextPrimary)
                DarkGlassPillChip(text = "Feeling ${moods[selectedMoodIndex.coerceIn(0, 4)].first}")
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                moods.forEachIndexed { idx, (label, icon, tint) ->
                    val selected = idx == selectedMoodIndex
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(SquircleShape(16.dp, 0.78f))
                            .clickable { onSelectMood(idx) }
                            .background(if (selected) tint.copy(alpha = 0.22f) else ObsidianTokens.SubTileFill)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) tint else ObsidianTokens.SubTileBorder,
                                shape = SquircleShape(16.dp, 0.78f),
                            )
                            .padding(vertical = 10.dp)
                            .testTag("mood_option_$idx"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(icon, contentDescription = label, tint = if (selected) tint else ObsidianTokens.TextMuted, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = if (selected) Color.White else ObsidianTokens.TextMuted)
                    }
                }
            }
        }
    }
}

/**
 * Widget 17: Quick Note — editorial obsidian pinned card.
 */
@Composable
fun QuickNoteWidgetCard(
    config: WidgetConfig,
    noteIndex: Int,
    onNextNote: () -> Unit,
    onCardClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val note = sampleNotes[noteIndex.mod(sampleNotes.size)]

    SquircleWidgetSurface(
        config = config,
        modifier = modifier
            .fillMaxWidth()
            .then(if (onCardClick != null) Modifier.clickable(onClick = onCardClick) else Modifier)
            .testTag("widget_note_card"),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.PushPin, contentDescription = null, tint = ObsidianTokens.NeonPink, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Quick Note", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = ObsidianTokens.TextPrimary)
                }
                DarkGlassPillChip(
                    text = "Next ⌄",
                    onClick = onNextNote,
                    testTag = "note_next_btn",
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            AnimatedContent(
                targetState = note,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "noteSwap",
            ) { (title, body) ->
                Column {
                    Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = ObsidianTokens.TextPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(body, style = MaterialTheme.typography.bodyMedium, color = ObsidianTokens.TextMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
