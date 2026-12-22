package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LiveMediaBridge
import com.example.model.FormaUiState
import com.example.model.GalleryWidgetId
import com.example.model.TrackPreview
import com.example.model.WidgetBackdrop
import com.example.model.sampleTracks
import com.example.ui.components.AccountAvatarChip
import com.example.ui.components.AirQualityWidgetCard
import com.example.ui.components.BatteryWidgetCard
import com.example.ui.components.CalendarWidgetCard
import com.example.ui.components.ClockWidgetCard
import com.example.ui.components.CountdownWidgetCard
import com.example.ui.components.DailyQuoteWidgetCard
import com.example.ui.components.DayProgressWidgetCard
import com.example.ui.components.HabitChecklistWidgetCard
import com.example.ui.components.HydrationWidgetCard
import com.example.ui.components.Lucky3DButton
import com.example.ui.components.Lucky3DPill
import com.example.ui.components.MediaWidgetCard
import com.example.ui.components.MemoryRamWidgetCard
import com.example.ui.components.MoodCheckWidgetCard
import com.example.ui.components.PomodoroProWidgetCard
import com.example.ui.components.QuickCounterWidgetCard
import com.example.ui.components.QuickNoteWidgetCard
import com.example.ui.components.SampledBackdropImage
import com.example.ui.components.ScreenBalanceWidgetCard
import com.example.ui.components.SquircleShape
import com.example.ui.components.StepsWidgetCard
import com.example.ui.components.StopwatchWidgetCard
import com.example.ui.components.StorageMeterWidgetCard
import com.example.ui.components.SunHorizonWidgetCard
import com.example.ui.components.WeatherWidgetCard
import com.example.ui.components.WorldClockWidgetCard

private val galleryCategories = listOf("All", "Time", "Focus", "Wellness", "System", "Media")

@Composable
fun GalleryScreen(
    uiState: FormaUiState,
    isPageActive: Boolean,
    onSelectCategory: (String) -> Unit,
    onSelectBackdrop: (WidgetBackdrop) -> Unit,
    onWidgetPressed: (GalleryWidgetId) -> Unit,
    onOpenAccount: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRefreshWeather: () -> Unit,
    onToggleClockMode: () -> Unit,
    onToggleTempUnit: () -> Unit,
    onTogglePlay: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onAddFocusMinutes: (Int) -> Unit,
    onToggleHabit: (String) -> Unit,
    onCounterDelta: (Int) -> Unit,
    onCounterReset: () -> Unit,
    onCycleDayProgress: () -> Unit,
    onNextQuote: () -> Unit,
    onAddHydrationGlass: (Int) -> Unit,
    onAddSteps: (Int) -> Unit,
    onSyncHealthSteps: () -> Unit,
    onSelectMood: (Int) -> Unit,
    onNextNote: () -> Unit,
    onAdjustCountdownDays: (Int) -> Unit,
    onToggleStopwatch: () -> Unit,
    onTickStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
    onTogglePomodoroPhase: () -> Unit,
    onOpenStudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val config = uiState.settings.activeWidgetConfig
    val selectedCategory = uiState.selectedGalleryCategory

    fun matches(cat: String): Boolean = selectedCategory == "All" || selectedCategory == cat

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 10.dp,
                bottom = 136.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Modern Editorial Hero Header + Quick Stats + Category Filter + Wallpaper Match Strip
            item(key = "gallery_hero", contentType = "header") {
                Column(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(top = 6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.gallery_eyebrow),
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.primary,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.gallery_title),
                                style = MaterialTheme.typography.displaySmall,
                                color = scheme.onBackground,
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Lucky3DButton(
                                text = "Edit Lab",
                                icon = Icons.Rounded.Tune,
                                onClick = onOpenStudio,
                                selected = true,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("gallery_customize_chip"),
                            )
                            AccountAvatarChip(
                                account = uiState.account,
                                onClick = onOpenAccount,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Modern Hero Summary + Live Connection Strip
                    val context = LocalContext.current
                    val hasMediaListener = LiveMediaBridge.isNotificationAccessEnabled(context)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SquircleShape(22.dp, 0.78f))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        Color(0xE60B1018),
                                        scheme.primary.copy(alpha = 0.24f),
                                    ),
                                ),
                            )
                            .border(
                                1.dp,
                                Color.White.copy(alpha = 0.18f),
                                SquircleShape(22.dp, 0.78f),
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(scheme.primary.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = scheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "${GalleryWidgetId.entries.size} Obsidian Glass Widgets",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "${uiState.liveWeather.locationName} · ${uiState.liveWeather.tempCelsius}°C ${if (uiState.liveWeather.isLiveData) "Live" else "Syncing"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.68f),
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Lucky3DPill(
                                onClick = {
                                    if (uiState.liveWeather.hasLocationPermission) {
                                        onRefreshWeather()
                                    } else {
                                        onRequestLocationPermission()
                                    }
                                },
                                selected = uiState.liveWeather.hasLocationPermission,
                                accentGlowColor = scheme.primary,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                modifier = Modifier.testTag("gallery_location_sync_btn"),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (uiState.liveWeather.hasLocationPermission) Icons.Rounded.Refresh else Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (uiState.liveWeather.hasLocationPermission) "Refresh Weather" else "Use Location",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                    )
                                }
                            }
                            Lucky3DPill(
                                onClick = onSyncHealthSteps,
                                selected = uiState.healthStepsSnapshot.isSyncedFromHealthConnect,
                                accentGlowColor = scheme.primary,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                modifier = Modifier.testTag("gallery_health_sync_btn"),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.DirectionsWalk,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (uiState.healthStepsSnapshot.isSyncedFromHealthConnect) "Health Live" else "Sync Health",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                    )
                                }
                            }
                            if (!hasMediaListener) {
                                Lucky3DPill(
                                    onClick = { LiveMediaBridge.openNotificationListenerSettings(context) },
                                    selected = false,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                    modifier = Modifier.testTag("gallery_media_sync_btn"),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.MusicNote,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "Sync Player",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Rounded 3D Category Filter Pills
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(galleryCategories, key = { it }) { category ->
                            val selected = category == selectedCategory
                            Lucky3DPill(
                                onClick = { onSelectCategory(category) },
                                selected = selected,
                                accentGlowColor = scheme.primary,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
                                modifier = Modifier.testTag("gallery_filter_${category.lowercase()}"),
                            ) {
                                Text(
                                    text = category,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Wallpaper & Color Match Strip
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Wallpaper,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "MATCH WALLPAPER & BLUR",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(WidgetBackdrop.entries, key = { it.name }) { backdrop ->
                            val active = backdrop == config.backdrop
                            val thumbShape = SquircleShape(14.dp, 0.78f)
                            val isLightBackdrop = backdrop == WidgetBackdrop.PEARL ||
                                backdrop == WidgetBackdrop.GLACIER ||
                                backdrop == WidgetBackdrop.SAKURA
                            Box(
                                modifier = Modifier
                                    .size(width = 76.dp, height = 48.dp)
                                    .clip(thumbShape)
                                    .clickable { onSelectBackdrop(backdrop) }
                                    .border(
                                        width = if (active) 2.5.dp else 1.dp,
                                        color = if (active) scheme.primary else scheme.outlineVariant.copy(alpha = 0.35f),
                                        shape = thumbShape,
                                    )
                                    .testTag("gallery_backdrop_${backdrop.name.lowercase()}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (backdrop.drawableRes != null) {
                                    SampledBackdropImage(
                                        resId = backdrop.drawableRes,
                                        contentDescription = backdrop.label,
                                        maxWidthPx = 192,
                                        maxHeightPx = 128,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color.Transparent,
                                                        Color.Black.copy(alpha = if (isLightBackdrop) 0.14f else 0.48f),
                                                    ),
                                                ),
                                            ),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(scheme.primaryContainer, scheme.surfaceContainerLowest),
                                                ),
                                            ),
                                    )
                                }
                                if (active) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = if (isLightBackdrop || backdrop == WidgetBackdrop.NONE) scheme.primary else Color.White,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(14.dp),
                                    )
                                }
                                Text(
                                    text = if (backdrop == WidgetBackdrop.NONE) "System" else backdrop.label,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = when {
                                        backdrop == WidgetBackdrop.NONE -> scheme.onPrimaryContainer
                                        isLightBackdrop -> Color(0xFF141B29)
                                        else -> Color.White
                                    },
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(horizontal = 6.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 1. Chronometer (Hero Clock — minute aligned for inherently low battery)
            if (matches("Time")) {
                item(key = "w_clock") {
                    ClockWidgetCard(
                        config = config,
                        isAnalog = uiState.isAnalogClock,
                        tickSeconds = false,
                        onToggleMode = onToggleClockMode,
                        onCardClick = { onWidgetPressed(GalleryWidgetId.CLOCK) },
                    )
                }
            }

            // 2-3. Steps Count (Native Android Health Connect) + Today Calendar
            if (matches("Wellness") || matches("Time")) {
                item(key = "w_steps_calendar") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StepsWidgetCard(
                            config = config,
                            steps = uiState.effectiveStepsCount,
                            goal = uiState.stepsGoal,
                            healthSnapshot = uiState.healthStepsSnapshot,
                            onSyncHealth = onSyncHealthSteps,
                            onAddSteps = onAddSteps,
                            onCardClick = { onWidgetPressed(GalleryWidgetId.STEPS) },
                            modifier = Modifier.weight(1f),
                        )
                        CalendarWidgetCard(
                            config = config,
                            onCardClick = { onWidgetPressed(GalleryWidgetId.CALENDAR) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 4. World Clock (NEW)
            if (matches("Time")) {
                item(key = "w_world_clock") {
                    WorldClockWidgetCard(
                        config = config,
                        onCardClick = { onWidgetPressed(GalleryWidgetId.WORLD_CLOCK) },
                    )
                }
            }

            // 5. Atmosphere Weather (Live Open-Meteo + Location)
            if (matches("Time")) {
                item(key = "w_weather") {
                    WeatherWidgetCard(
                        config = config,
                        useFahrenheit = uiState.useFahrenheit,
                        liveWeather = uiState.liveWeather,
                        onToggleUnit = onToggleTempUnit,
                        onCardClick = { onWidgetPressed(GalleryWidgetId.WEATHER) },
                    )
                }
            }

            // 6. Sun Horizon (Live Open-Meteo Sunrise/Sunset)
            if (matches("Time")) {
                item(key = "w_sun_horizon") {
                    SunHorizonWidgetCard(
                        config = config,
                        liveWeather = uiState.liveWeather,
                        onCardClick = { onWidgetPressed(GalleryWidgetId.SUN_HORIZON) },
                    )
                }
            }

            // 7-8. Stopwatch (NEW) + Countdown (NEW)
            if (matches("Time")) {
                item(key = "w_stopwatch_countdown") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StopwatchWidgetCard(
                            config = config,
                            seconds = uiState.stopwatchSeconds,
                            running = uiState.stopwatchRunning,
                            onToggleRun = onToggleStopwatch,
                            onReset = onResetStopwatch,
                            onTick = onTickStopwatch,
                            onCardClick = { onWidgetPressed(GalleryWidgetId.STOPWATCH) },
                            modifier = Modifier.weight(1f),
                        )
                        CountdownWidgetCard(
                            config = config,
                            daysLeft = uiState.countdownDays,
                            onAdjustDays = onAdjustCountdownDays,
                            onCardClick = { onWidgetPressed(GalleryWidgetId.COUNTDOWN) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 9. Day Progress
            if (matches("Time") || matches("Focus")) {
                item(key = "w_day_progress") {
                    DayProgressWidgetCard(
                        config = config,
                        mode = uiState.dayProgressMode,
                        onCycleMode = onCycleDayProgress,
                        onCardClick = { onWidgetPressed(GalleryWidgetId.DAY_PROGRESS) },
                    )
                }
            }

            // 10. Soundscape Media (Connected to AudioManager + MediaSession)
            if (matches("Media")) {
                item(key = "w_media") {
                    val ext = uiState.externalMedia
                    val activeTrack = if (ext != null) {
                        TrackPreview("ext", ext.title, ext.artist, 200, ext.sourceLabel.uppercase())
                    } else {
                        sampleTracks[uiState.currentTrackIndex]
                    }
                    MediaWidgetCard(
                        config = config,
                        track = activeTrack,
                        isPlaying = ext?.isPlaying ?: uiState.isMediaPlaying,
                        animateWave = isPageActive && (ext?.isPlaying ?: uiState.isMediaPlaying),
                        onTogglePlay = onTogglePlay,
                        onNext = onNextTrack,
                        onPrev = onPrevTrack,
                        onCardClick = { onWidgetPressed(GalleryWidgetId.MEDIA) },
                    )
                }
            }

            // 11. Pomodoro Pro (NEW)
            if (matches("Focus")) {
                item(key = "w_pomodoro") {
                    PomodoroProWidgetCard(
                        config = config,
                        isFocusPhase = uiState.pomodoroSprintFocus,
                        blockIndex = uiState.pomodoroBlockIndex,
                        onTogglePhase = onTogglePomodoroPhase,
                        onCardClick = { onWidgetPressed(GalleryWidgetId.POMODORO) },
                    )
                }
            }

            // 12. Day Balance (NEW)
            if (matches("Focus")) {
                item(key = "w_balance") {
                    ScreenBalanceWidgetCard(
                        config = config,
                        focusMinutes = uiState.focusMinutes,
                        onCardClick = { onWidgetPressed(GalleryWidgetId.SCREEN_BALANCE) },
                    )
                }
            }

            // 13-14. Battery Vault + Quick Counter
            if (matches("System") || matches("Focus")) {
                item(key = "w_battery_counter") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BatteryWidgetCard(
                            config = config,
                            useFahrenheit = uiState.useFahrenheit,
                            onClick = { onWidgetPressed(GalleryWidgetId.BATTERY) },
                            modifier = Modifier.weight(1f),
                        )
                        QuickCounterWidgetCard(
                            config = config,
                            count = uiState.counterCount,
                            onDelta = onCounterDelta,
                            onReset = onCounterReset,
                            onInspect = { onWidgetPressed(GalleryWidgetId.COUNTER) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 15-16. Memory RAM (NEW live) + Storage Meter (NEW live)
            if (matches("System")) {
                item(key = "w_ram_storage") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MemoryRamWidgetCard(
                            config = config,
                            onCardClick = { onWidgetPressed(GalleryWidgetId.MEMORY) },
                            modifier = Modifier.weight(1f),
                        )
                        StorageMeterWidgetCard(
                            config = config,
                            onCardClick = { onWidgetPressed(GalleryWidgetId.STORAGE) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 17. Air Quality (Live Open-Meteo AQI & UV)
            if (matches("System")) {
                item(key = "w_aqi") {
                    AirQualityWidgetCard(
                        config = config,
                        liveWeather = uiState.liveWeather,
                        onCardClick = { onWidgetPressed(GalleryWidgetId.AIR_QUALITY) },
                    )
                }
            }

            // 18. Hydration Tracker (NEW)
            if (matches("Wellness")) {
                item(key = "w_hydration") {
                    HydrationWidgetCard(
                        config = config,
                        glasses = uiState.hydrationGlasses,
                        goal = uiState.hydrationGoal,
                        onAddGlass = onAddHydrationGlass,
                        onCardClick = { onWidgetPressed(GalleryWidgetId.HYDRATION) },
                    )
                }
            }

            // 21. Mood Check (NEW)
            if (matches("Wellness")) {
                item(key = "w_mood") {
                    MoodCheckWidgetCard(
                        config = config,
                        selectedMoodIndex = uiState.moodIndex,
                        onSelectMood = onSelectMood,
                        onCardClick = { onWidgetPressed(GalleryWidgetId.MOOD) },
                    )
                }
            }

            // 22. Quick Note (NEW)
            if (matches("Focus")) {
                item(key = "w_note") {
                    QuickNoteWidgetCard(
                        config = config,
                        noteIndex = uiState.noteIndex,
                        onNextNote = onNextNote,
                        onCardClick = { onWidgetPressed(GalleryWidgetId.NOTE) },
                    )
                }
            }

            // 23. Daily Thought + Daily Rhythm Habits
            if (matches("Wellness")) {
                item(key = "w_quote") {
                    DailyQuoteWidgetCard(
                        config = config,
                        quoteIndex = uiState.quoteIndex,
                        onNextQuote = onNextQuote,
                        onCardClick = { onWidgetPressed(GalleryWidgetId.QUOTE) },
                    )
                }
            }

            if (matches("Focus") || matches("Wellness")) {
                item(key = "w_habits") {
                    HabitChecklistWidgetCard(
                        config = config,
                        habits = uiState.habits,
                        onToggleHabit = onToggleHabit,
                        onCardClick = { onWidgetPressed(GalleryWidgetId.HABITS) },
                    )
                }
            }
        }
    }
}
