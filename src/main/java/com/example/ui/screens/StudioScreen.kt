package com.example.ui.screens

import android.os.Build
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EditorTab
import com.example.model.FormaUiState
import com.example.model.GalleryWidgetId
import com.example.model.WidgetBackdrop
import com.example.model.WidgetKind
import com.example.model.WidgetSurfaceStyle
import com.example.model.sampleTracks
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
import com.example.ui.components.Lucky3DIconButton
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
import kotlin.math.abs
import kotlin.math.roundToInt

private data class ShapePreset(
    val label: String,
    val radiusDp: Float,
    val smoothing: Float,
)

private val shapePresets = listOf(
    ShapePreset("Sharp", 14f, 0.35f),
    ShapePreset("Balanced", 28f, 0.68f),
    ShapePreset("Soft", 34f, 0.84f),
    ShapePreset("Bubble", 40f, 0.96f),
)

@Composable
fun StudioScreen(
    uiState: FormaUiState,
    onBackToGallery: () -> Unit,
    onSelectWidgetId: (GalleryWidgetId) -> Unit,
    onSelectEditorTab: (EditorTab) -> Unit,
    onUndoDraft: () -> Unit,
    onRedoDraft: () -> Unit,
    onShuffleDraft: () -> Unit,
    onResetDraft: () -> Unit,
    onApplyShapePreset: (Float, Float) -> Unit,
    onCornerRadiusChange: (Float) -> Unit,
    onSmoothingChange: (Float) -> Unit,
    onSurfaceStyleChange: (WidgetSurfaceStyle) -> Unit,
    onGlassOpacityChange: (Float) -> Unit,
    onAccentBorderChange: (Boolean) -> Unit,
    onWidgetBlurEnabledChange: (Boolean) -> Unit,
    onWidgetBlurStrengthChange: (Float) -> Unit,
    onBackdropChange: (WidgetBackdrop) -> Unit,
    onApplyLive: () -> Unit,
    onSavePreset: () -> Unit,
    onPinWidget: (WidgetKind) -> Unit,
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
    onSyncHealthSteps: () -> Unit = {},
    onSelectMood: (Int) -> Unit,
    onNextNote: () -> Unit,
    onAdjustCountdownDays: (Int) -> Unit,
    onToggleStopwatch: () -> Unit,
    onTickStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
    onTogglePomodoroPhase: () -> Unit,
    isPageActive: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val draft = uiState.studioDraftConfig
    val selectedTab = uiState.selectedEditorTab
    val selectedWidget = uiState.selectedStudioWidgetId
    val density = LocalDensity.current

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
            // Focused Widget Edit & Apply Header (no whole-app appearance controls!)
            item(key = "studio_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (uiState.studioOpenedFromWidget) {
                            Lucky3DIconButton(
                                onClick = onBackToGallery,
                                size = 42.dp,
                                modifier = Modifier.testTag("studio_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back to home widgets",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.studio_eyebrow),
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.primary,
                            )
                            Text(
                                text = selectedWidget.title,
                                style = MaterialTheme.typography.headlineLarge,
                                color = scheme.onBackground,
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Lucky3DIconButton(
                            onClick = onUndoDraft,
                            enabled = uiState.draftCanUndo,
                            size = 40.dp,
                            modifier = Modifier.testTag("studio_undo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Undo change",
                                tint = if (uiState.draftCanUndo) Color.White else Color.White.copy(alpha = 0.45f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Lucky3DIconButton(
                            onClick = onRedoDraft,
                            enabled = uiState.draftCanRedo,
                            size = 40.dp,
                            modifier = Modifier.testTag("studio_redo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Redo,
                                contentDescription = "Redo change",
                                tint = if (uiState.draftCanRedo) Color.White else Color.White.copy(alpha = 0.45f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Lucky3DIconButton(
                            onClick = onShuffleDraft,
                            selected = true,
                            size = 40.dp,
                            modifier = Modifier.testTag("studio_shuffle_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = "Shuffle style",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Lucky3DIconButton(
                            onClick = onResetDraft,
                            size = 40.dp,
                            modifier = Modifier.testTag("studio_reset_draft_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = "Revert draft",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // Real-time wallpaper preview stage with live RenderEffect blur
            item(key = "studio_preview") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SquircleShape(30.dp, 0.78f))
                            .border(
                                1.dp,
                                scheme.outlineVariant.copy(alpha = 0.45f),
                                SquircleShape(30.dp, 0.78f),
                            ),
                    ) {
                        val previewBlurPx = with(density) { (draft.blurStrength * 10f).dp.toPx() }
                        val previewBlurEffect = remember(draft.blurEnabled, previewBlurPx) {
                            if (draft.blurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && previewBlurPx > 1f) {
                                BlurEffect(previewBlurPx, previewBlurPx, TileMode.Clamp)
                            } else {
                                null
                            }
                        }
                        val stageBackdropRes = draft.backdrop.drawableRes ?: R.drawable.img_wallpaper_aurora
                        SampledBackdropImage(
                            resId = stageBackdropRes,
                            contentDescription = stringResource(R.string.cd_studio_wallpaper),
                            maxWidthPx = 576,
                            maxHeightPx = 320,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .matchParentSize()
                                .then(
                                    if (previewBlurEffect != null) {
                                        Modifier.graphicsLayer {
                                            renderEffect = previewBlurEffect
                                            clip = true
                                            scaleX = 1.05f
                                            scaleY = 1.05f
                                        }
                                    } else {
                                        Modifier
                                    },
                                ),
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(Color.Black.copy(alpha = 0.14f)),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            when (selectedWidget) {
                                GalleryWidgetId.CLOCK -> ClockWidgetCard(
                                    config = draft,
                                    isAnalog = uiState.isAnalogClock,
                                    onToggleMode = onToggleClockMode,
                                    tickSeconds = false,
                                )
                                GalleryWidgetId.WEATHER -> WeatherWidgetCard(
                                    config = draft,
                                    useFahrenheit = uiState.useFahrenheit,
                                    liveWeather = uiState.liveWeather,
                                    onToggleUnit = onToggleTempUnit,
                                )
                                GalleryWidgetId.MEDIA -> {
                                    val ext = uiState.externalMedia
                                    val activeTrack = if (ext != null) {
                                        com.example.model.TrackPreview(
                                            id = "ext",
                                            title = ext.title,
                                            artist = ext.artist,
                                            durationSeconds = 200,
                                            bpmLabel = ext.sourceLabel.uppercase(),
                                        )
                                    } else {
                                        sampleTracks[uiState.currentTrackIndex]
                                    }
                                    MediaWidgetCard(
                                        config = draft,
                                        track = activeTrack,
                                        isPlaying = ext?.isPlaying ?: uiState.isMediaPlaying,
                                        onTogglePlay = onTogglePlay,
                                        onNext = onNextTrack,
                                        onPrev = onPrevTrack,
                                        animateWave = isPageActive && (ext?.isPlaying ?: uiState.isMediaPlaying),
                                    )
                                }
                                GalleryWidgetId.CALENDAR -> CalendarWidgetCard(
                                    config = draft,
                                    modifier = Modifier.fillMaxWidth(0.72f),
                                )
                                GalleryWidgetId.HABITS -> HabitChecklistWidgetCard(
                                    config = draft,
                                    habits = uiState.habits.take(3),
                                    onToggleHabit = onToggleHabit,
                                )
                                GalleryWidgetId.BATTERY -> BatteryWidgetCard(
                                    config = draft,
                                    useFahrenheit = uiState.useFahrenheit,
                                    onClick = onToggleTempUnit,
                                    modifier = Modifier.fillMaxWidth(0.72f),
                                )
                                GalleryWidgetId.COUNTER -> QuickCounterWidgetCard(
                                    config = draft,
                                    count = uiState.counterCount,
                                    onDelta = onCounterDelta,
                                    onReset = onCounterReset,
                                    onInspect = {},
                                    modifier = Modifier.fillMaxWidth(0.72f),
                                )
                                GalleryWidgetId.DAY_PROGRESS -> DayProgressWidgetCard(
                                    config = draft,
                                    mode = uiState.dayProgressMode,
                                    onCycleMode = onCycleDayProgress,
                                )
                                GalleryWidgetId.QUOTE -> DailyQuoteWidgetCard(
                                    config = draft,
                                    quoteIndex = uiState.quoteIndex,
                                    onNextQuote = onNextQuote,
                                )
                                GalleryWidgetId.WORLD_CLOCK -> WorldClockWidgetCard(config = draft)
                                GalleryWidgetId.STOPWATCH -> StopwatchWidgetCard(
                                    config = draft,
                                    seconds = uiState.stopwatchSeconds,
                                    running = uiState.stopwatchRunning,
                                    onToggleRun = onToggleStopwatch,
                                    onReset = onResetStopwatch,
                                    onTick = onTickStopwatch,
                                    modifier = Modifier.fillMaxWidth(0.72f),
                                )
                                GalleryWidgetId.COUNTDOWN -> CountdownWidgetCard(
                                    config = draft,
                                    daysLeft = uiState.countdownDays,
                                    onAdjustDays = onAdjustCountdownDays,
                                    modifier = Modifier.fillMaxWidth(0.72f),
                                )
                                GalleryWidgetId.HYDRATION -> HydrationWidgetCard(
                                    config = draft,
                                    glasses = uiState.hydrationGlasses,
                                    goal = uiState.hydrationGoal,
                                    onAddGlass = onAddHydrationGlass,
                                )
                                GalleryWidgetId.STEPS -> StepsWidgetCard(
                                    config = draft,
                                    steps = uiState.effectiveStepsCount,
                                    goal = uiState.stepsGoal,
                                    healthSnapshot = uiState.healthStepsSnapshot,
                                    onSyncHealth = onSyncHealthSteps,
                                    onAddSteps = onAddSteps,
                                    modifier = Modifier.fillMaxWidth(0.72f),
                                )
                                GalleryWidgetId.MOOD -> MoodCheckWidgetCard(
                                    config = draft,
                                    selectedMoodIndex = uiState.moodIndex,
                                    onSelectMood = onSelectMood,
                                )
                                GalleryWidgetId.NOTE -> QuickNoteWidgetCard(
                                    config = draft,
                                    noteIndex = uiState.noteIndex,
                                    onNextNote = onNextNote,
                                )
                                GalleryWidgetId.SUN_HORIZON -> SunHorizonWidgetCard(
                                    config = draft,
                                    liveWeather = uiState.liveWeather,
                                )
                                GalleryWidgetId.SCREEN_BALANCE -> ScreenBalanceWidgetCard(
                                    config = draft,
                                    focusMinutes = uiState.focusMinutes,
                                )
                                GalleryWidgetId.MEMORY -> MemoryRamWidgetCard(
                                    config = draft,
                                    modifier = Modifier.fillMaxWidth(0.72f),
                                )
                                GalleryWidgetId.STORAGE -> StorageMeterWidgetCard(
                                    config = draft,
                                    modifier = Modifier.fillMaxWidth(0.72f),
                                )
                                GalleryWidgetId.AIR_QUALITY -> AirQualityWidgetCard(
                                    config = draft,
                                    liveWeather = uiState.liveWeather,
                                )
                                GalleryWidgetId.POMODORO -> PomodoroProWidgetCard(
                                    config = draft,
                                    isFocusPhase = uiState.pomodoroSprintFocus,
                                    blockIndex = uiState.pomodoroBlockIndex,
                                    onTogglePhase = onTogglePomodoroPhase,
                                )
                            }
                        }
                    }

                    // Spec bar showing real matched blur & wallpaper info
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(scheme.surfaceContainerLow.copy(alpha = 0.80f))
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${draft.surfaceStyle.label} · ${if (draft.backdrop == WidgetBackdrop.NONE) "System Wallpaper" else draft.backdrop.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurface,
                        )
                        Text(
                            text = "${draft.cornerRadiusDp.roundToInt()}dp · ${if (draft.blurEnabled) "Blur ${(draft.blurStrength * 100).roundToInt()}%" else "Sharp"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.primary,
                        )
                    }
                }
            }

            // Direct Apply & Pin Bar front-and-center right under the preview!
            item(key = "studio_apply_cta") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Lucky3DButton(
                            text = stringResource(R.string.studio_apply_button),
                            icon = Icons.Rounded.CheckCircle,
                            onClick = onApplyLive,
                            selected = true,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("studio_apply_live_button"),
                        )
                        Lucky3DButton(
                            text = stringResource(R.string.pin_to_home),
                            icon = Icons.Rounded.AddToHomeScreen,
                            onClick = { onPinWidget(selectedWidget.pinKind) },
                            selected = false,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("studio_pin_home_button"),
                        )
                    }
                }
            }

            // Widget switcher strip (all 23 widgets!)
            item(key = "studio_kind_strip") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GalleryWidgetId.entries, key = { it.name }) { widgetId ->
                        val selected = widgetId == selectedWidget
                        Lucky3DPill(
                            onClick = { onSelectWidgetId(widgetId) },
                            selected = selected,
                            accentGlowColor = scheme.primary,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("studio_kind_${widgetId.name.lowercase()}"),
                        ) {
                            Text(
                                text = widgetId.title,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            // Clean rounded 3D segmented editor tabs (Look / Glass / Shape)
            item(key = "studio_editor_tabs") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EditorTab.entries.forEach { tab ->
                        val selected = tab == selectedTab
                        Lucky3DPill(
                            onClick = { onSelectEditorTab(tab) },
                            selected = selected,
                            accentGlowColor = scheme.primary,
                            contentPadding = PaddingValues(vertical = 11.dp, horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("studio_tab_${tab.name.lowercase()}"),
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            // Strictly widget-only editing controls (NO whole-app appearance sliders!)
            item(key = "studio_tab_content") {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(130)) },
                    label = "studioTabSwap",
                ) { tab ->
                    when (tab) {
                        EditorTab.LOOK -> {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                StudioControlCard(title = stringResource(R.string.studio_surface_style)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        WidgetSurfaceStyle.entries.forEach { style ->
                                            val selected = style == draft.surfaceStyle
                                            Lucky3DPill(
                                                onClick = { onSurfaceStyleChange(style) },
                                                selected = selected,
                                                accentGlowColor = scheme.primary,
                                                contentPadding = PaddingValues(vertical = 11.dp, horizontal = 4.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("studio_surface_${style.name.lowercase()}"),
                                            ) {
                                                Text(
                                                    text = style.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                    ),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = draft.surfaceStyle.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant,
                                    )
                                }

                                StudioControlCard(title = "Widget Wallpaper & Color Match") {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(WidgetBackdrop.entries, key = { it.name }) { backdrop ->
                                            val selected = backdrop == draft.backdrop
                                            val isLightBackdrop = backdrop == WidgetBackdrop.PEARL ||
                                                backdrop == WidgetBackdrop.GLACIER ||
                                                backdrop == WidgetBackdrop.SAKURA
                                            Column(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(SquircleShape(14.dp, 0.78f))
                                                    .clickable { onBackdropChange(backdrop) }
                                                    .border(
                                                        width = if (selected) 2.dp else 1.dp,
                                                        color = if (selected) scheme.primary else scheme.outlineVariant.copy(alpha = 0.38f),
                                                        shape = SquircleShape(14.dp, 0.78f),
                                                    )
                                                    .background(scheme.surfaceContainer)
                                                    .padding(5.dp)
                                                    .testTag("studio_backdrop_${backdrop.name.lowercase()}"),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = 74.dp, height = 48.dp)
                                                        .clip(SquircleShape(10.dp, 0.78f)),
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
                                                    if (selected) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.CheckCircle,
                                                            contentDescription = null,
                                                            tint = if (isLightBackdrop || backdrop == WidgetBackdrop.NONE) {
                                                                Color(0xFF111722)
                                                            } else {
                                                                Color.White
                                                            },
                                                            modifier = Modifier.size(18.dp),
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = if (backdrop == WidgetBackdrop.NONE) "System" else backdrop.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (selected) scheme.primary else scheme.onSurface,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        EditorTab.GLASS -> {
                            StudioControlCard(title = "Widget Frost & Live Blur") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                        Text(
                                            text = stringResource(R.string.studio_widget_blur),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = scheme.onSurface,
                                        )
                                        Text(
                                            text = stringResource(R.string.studio_widget_blur_desc),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onSurfaceVariant,
                                        )
                                    }
                                    Switch(
                                        checked = draft.blurEnabled,
                                        onCheckedChange = onWidgetBlurEnabledChange,
                                        modifier = Modifier.testTag("studio_widget_blur_switch"),
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                LabeledSlider(
                                    label = stringResource(R.string.studio_widget_blur_strength),
                                    valueText = "${(draft.blurStrength * 100).roundToInt()}%",
                                    value = draft.blurStrength,
                                    valueRange = 0f..1f,
                                    enabled = draft.blurEnabled,
                                    onValueChange = onWidgetBlurStrengthChange,
                                    testTag = "studio_widget_blur_slider",
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                LabeledSlider(
                                    label = stringResource(R.string.studio_glass_opacity),
                                    valueText = "${(draft.glassOpacity * 100).roundToInt()}%",
                                    value = draft.glassOpacity,
                                    valueRange = 0.35f..1f,
                                    onValueChange = onGlassOpacityChange,
                                    testTag = "studio_opacity_slider",
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                        Text(
                                            text = "Accent Rim Border",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = scheme.onSurface,
                                        )
                                        Text(
                                            text = "Tint widget rim with matched wallpaper hue",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = scheme.onSurfaceVariant,
                                        )
                                    }
                                    Switch(
                                        checked = draft.useAccentBorder,
                                        onCheckedChange = onAccentBorderChange,
                                        modifier = Modifier.testTag("studio_accent_border_switch"),
                                    )
                                }
                            }
                        }

                        EditorTab.SHAPE -> {
                            StudioControlCard(title = "Widget Corner Geometry") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    shapePresets.forEach { preset ->
                                        val isMatch = abs(draft.cornerRadiusDp - preset.radiusDp) < 2f &&
                                            abs(draft.squircleSmoothing - preset.smoothing) < 0.08f
                                        Lucky3DPill(
                                            onClick = { onApplyShapePreset(preset.radiusDp, preset.smoothing) },
                                            selected = isMatch,
                                            accentGlowColor = scheme.primary,
                                            contentPadding = PaddingValues(vertical = 10.dp, horizontal = 4.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("studio_shape_${preset.label.lowercase()}"),
                                        ) {
                                            Text(
                                                text = preset.label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = Color.White,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                LabeledSlider(
                                    label = stringResource(R.string.studio_corner_radius),
                                    valueText = "${draft.cornerRadiusDp.roundToInt()} dp",
                                    value = draft.cornerRadiusDp,
                                    valueRange = 10f..42f,
                                    onValueChange = onCornerRadiusChange,
                                    testTag = "studio_radius_slider",
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                LabeledSlider(
                                    label = stringResource(R.string.studio_squircle_curve),
                                    valueText = "${(draft.squircleSmoothing * 100).roundToInt()}%",
                                    value = draft.squircleSmoothing,
                                    valueRange = 0f..1f,
                                    onValueChange = onSmoothingChange,
                                    testTag = "studio_smoothing_slider",
                                )
                            }
                        }
                    }
                }
            }

            // Secondary Save Preset button at bottom
            item(key = "studio_save_preset_footer") {
                Lucky3DButton(
                    text = stringResource(R.string.studio_save_button),
                    icon = Icons.Rounded.BookmarkAdd,
                    onClick = onSavePreset,
                    selected = false,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_save_preset_button"),
                )
            }
        }
    }
}

@Composable
private fun StudioControlCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SquircleShape(24.dp, 0.78f))
            .background(scheme.surfaceContainerLow.copy(alpha = 0.90f))
            .border(
                1.dp,
                scheme.outlineVariant.copy(alpha = 0.40f),
                SquircleShape(24.dp, 0.78f),
            )
            .padding(20.dp),
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = scheme.primary,
        )
        Spacer(modifier = Modifier.height(14.dp))
        content()
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    testTag: String,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) scheme.onSurface else scheme.onSurfaceVariant,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) scheme.primary else scheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = scheme.primary,
                activeTrackColor = scheme.primary,
                inactiveTrackColor = scheme.surfaceVariant,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}
