package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FormaUiState
import com.example.model.WidgetKind
import com.example.model.WidgetSurfaceStyle
import com.example.model.sampleTracks
import com.example.ui.components.CalendarWidgetCard
import com.example.ui.components.ClockWidgetCard
import com.example.ui.components.FocusRingWidgetCard
import com.example.ui.components.HabitChecklistWidgetCard
import com.example.ui.components.MediaWidgetCard
import com.example.ui.components.SquircleShape
import com.example.ui.components.WeatherWidgetCard
import kotlin.math.roundToInt

@Composable
fun StudioScreen(
    uiState: FormaUiState,
    onSelectKind: (WidgetKind) -> Unit,
    onCornerRadiusChange: (Float) -> Unit,
    onSmoothingChange: (Float) -> Unit,
    onSurfaceStyleChange: (WidgetSurfaceStyle) -> Unit,
    onGlassOpacityChange: (Float) -> Unit,
    onAccentBorderChange: (Boolean) -> Unit,
    onWidgetBlurEnabledChange: (Boolean) -> Unit,
    onWidgetBlurStrengthChange: (Float) -> Unit,
    onBackdropChange: (com.example.model.WidgetBackdrop) -> Unit,
    onBlurStrengthChange: (Float) -> Unit,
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
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val draft = uiState.studioDraftConfig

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
                top = 12.dp,
                bottom = 124.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column(modifier = Modifier.statusBarsPadding().padding(top = 6.dp)) {
                    Text(
                        text = stringResource(R.string.studio_eyebrow),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.primary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.studio_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = scheme.onBackground,
                    )
                }
            }

            // Live wallpaper preview stage
            item {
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
                    val previewBlurPx = with(androidx.compose.ui.platform.LocalDensity.current) {
                        (draft.blurStrength * 14f).dp.toPx()
                    }
                    val previewBlurEffect = androidx.compose.runtime.remember(draft.blurEnabled, previewBlurPx) {
                        if (draft.blurEnabled && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && previewBlurPx > 1f) {
                            androidx.compose.ui.graphics.BlurEffect(
                                previewBlurPx,
                                previewBlurPx,
                                androidx.compose.ui.graphics.TileMode.Clamp,
                            )
                        } else {
                            null
                        }
                    }
                    val stageBackdropRes = draft.backdrop.drawableRes ?: R.drawable.img_wallpaper_aurora
                    Image(
                        painter = painterResource(id = stageBackdropRes),
                        contentDescription = stringResource(R.string.cd_studio_wallpaper),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .then(
                                if (previewBlurEffect != null) {
                                    Modifier.graphicsLayer {
                                        renderEffect = previewBlurEffect
                                        clip = true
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
                            .padding(18.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (uiState.selectedStudioKind) {
                            WidgetKind.CHRONOMETER -> ClockWidgetCard(
                                config = draft,
                                isAnalog = uiState.isAnalogClock,
                                onToggleMode = onToggleClockMode,
                            )

                            WidgetKind.ATMOSPHERE -> WeatherWidgetCard(
                                config = draft,
                                useFahrenheit = uiState.useFahrenheit,
                                onToggleUnit = onToggleTempUnit,
                            )

                            WidgetKind.SOUNDSCAPE -> MediaWidgetCard(
                                config = draft,
                                track = sampleTracks[uiState.currentTrackIndex],
                                isPlaying = uiState.isMediaPlaying,
                                onTogglePlay = onTogglePlay,
                                onNext = onNextTrack,
                                onPrev = onPrevTrack,
                            )

                            WidgetKind.FOCUS -> FocusRingWidgetCard(
                                config = draft,
                                focusMinutes = uiState.focusMinutes,
                                goalMinutes = uiState.focusGoalMinutes,
                                onAddMinutes = onAddFocusMinutes,
                                modifier = Modifier.fillMaxWidth(0.72f),
                            )

                            WidgetKind.CALENDAR -> CalendarWidgetCard(
                                config = draft,
                                modifier = Modifier.fillMaxWidth(0.72f),
                            )

                            WidgetKind.HABITS -> HabitChecklistWidgetCard(
                                config = draft,
                                habits = uiState.habits.take(3),
                                onToggleHabit = onToggleHabit,
                            )
                        }
                    }
                }
            }

            // Widget kind selector strip
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(WidgetKind.entries) { kind ->
                        val selected = kind == uiState.selectedStudioKind
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(SquircleShape(14.dp, 0.72f))
                                .clickable { onSelectKind(kind) }
                                .background(
                                    if (selected) scheme.primary else scheme.surfaceContainerHigh.copy(alpha = 0.85f),
                                )
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .testTag("studio_kind_${kind.name.lowercase()}"),
                        ) {
                            Text(
                                text = kind.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) scheme.onPrimary else scheme.onSurface,
                            )
                        }
                    }
                }
            }

            // Backdrop Art selector carousel
            item(key = "studio_backdrop_picker", contentType = "backdrop_picker") {
                StudioControlCard(title = stringResource(R.string.studio_backdrop_label)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(com.example.model.WidgetBackdrop.entries, key = { it.name }) { backdrop ->
                            val selected = backdrop == draft.backdrop
                            Column(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(SquircleShape(14.dp, 0.74f))
                                    .clickable { onBackdropChange(backdrop) }
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) scheme.primary else scheme.outlineVariant.copy(alpha = 0.4f),
                                        shape = SquircleShape(14.dp, 0.74f),
                                    )
                                    .background(scheme.surfaceContainer)
                                    .padding(4.dp)
                                    .testTag("studio_backdrop_${backdrop.name.lowercase()}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 68.dp, height = 44.dp)
                                        .clip(SquircleShape(10.dp, 0.74f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (backdrop.drawableRes != null) {
                                        Image(
                                            painter = painterResource(id = backdrop.drawableRes),
                                            contentDescription = backdrop.label,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    androidx.compose.ui.graphics.Brush.linearGradient(
                                                        listOf(scheme.surfaceContainerHigh, scheme.surfaceContainerLowest),
                                                    ),
                                                ),
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = if (backdrop == com.example.model.WidgetBackdrop.PEARL) Color(0xFF111722) else Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = backdrop.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (selected) scheme.primary else scheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Surface style selector card
            item(key = "studio_surface_style", contentType = "surface_style") {
                StudioControlCard(title = stringResource(R.string.studio_surface_style)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WidgetSurfaceStyle.entries.forEach { style ->
                            val selected = style == draft.surfaceStyle
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(SquircleShape(16.dp, 0.72f))
                                    .clickable { onSurfaceStyleChange(style) }
                                    .background(
                                        if (selected) scheme.primaryContainer else scheme.surfaceContainer,
                                    )
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) scheme.primary else scheme.outlineVariant.copy(alpha = 0.4f),
                                        shape = SquircleShape(16.dp, 0.72f),
                                    )
                                    .padding(vertical = 12.dp, horizontal = 6.dp)
                                    .testTag("studio_surface_${style.name.lowercase()}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = style.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Geometry & Blur sliders
            item {
                StudioControlCard(title = "Squircle Geometry & Blur") {
                    LabeledSlider(
                        label = stringResource(R.string.studio_corner_radius),
                        valueText = "${draft.cornerRadiusDp.roundToInt()} dp",
                        value = draft.cornerRadiusDp,
                        valueRange = 10f..42f,
                        onValueChange = onCornerRadiusChange,
                        testTag = "studio_radius_slider",
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LabeledSlider(
                        label = stringResource(R.string.studio_squircle_curve),
                        valueText = "${(draft.squircleSmoothing * 100).roundToInt()}%",
                        value = draft.squircleSmoothing,
                        valueRange = 0f..1f,
                        onValueChange = onSmoothingChange,
                        testTag = "studio_smoothing_slider",
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LabeledSlider(
                        label = stringResource(R.string.studio_glass_opacity),
                        valueText = "${(draft.glassOpacity * 100).roundToInt()}%",
                        value = draft.glassOpacity,
                        valueRange = 0.35f..1f,
                        onValueChange = onGlassOpacityChange,
                        testTag = "studio_opacity_slider",
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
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
                    Spacer(modifier = Modifier.height(6.dp))
                    LabeledSlider(
                        label = stringResource(R.string.studio_widget_blur_strength),
                        valueText = "${(draft.blurStrength * 100).roundToInt()}%",
                        value = draft.blurStrength,
                        valueRange = 0f..1f,
                        onValueChange = onWidgetBlurStrengthChange,
                        testTag = "studio_widget_blur_slider",
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LabeledSlider(
                        label = stringResource(R.string.studio_blur_strength),
                        valueText = "${(uiState.settings.blurIntensity * 100).roundToInt()}%",
                        value = uiState.settings.blurIntensity,
                        valueRange = 0f..1f,
                        onValueChange = onBlurStrengthChange,
                        testTag = "studio_blur_slider",
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Accent Rim Border",
                                style = MaterialTheme.typography.titleSmall,
                                color = scheme.onSurface,
                            )
                            Text(
                                text = "Highlight squircle outline with theme gradient",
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

            // Action Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = onSavePreset,
                        shape = SquircleShape(18.dp, 0.78f),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("studio_save_preset_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.studio_save_button),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    Button(
                        onClick = onApplyLive,
                        shape = SquircleShape(18.dp, 0.78f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = scheme.primary,
                            contentColor = scheme.onPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("studio_apply_live_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.studio_apply_button),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onPinWidget(uiState.selectedStudioKind) },
                    shape = SquircleShape(18.dp, 0.78f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.primaryContainer,
                        contentColor = scheme.onPrimaryContainer,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("studio_pin_home_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddToHomeScreen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${stringResource(R.string.pin_to_home)} (${uiState.selectedStudioKind.label})",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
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
            .clip(SquircleShape(24.dp, 0.74f))
            .background(scheme.surfaceContainerLow.copy(alpha = 0.88f))
            .border(
                1.dp,
                scheme.outlineVariant.copy(alpha = 0.4f),
                SquircleShape(24.dp, 0.74f),
            )
            .padding(18.dp),
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = scheme.primary,
        )
        Spacer(modifier = Modifier.height(12.dp))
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
                color = scheme.onSurface,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = scheme.primary,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = scheme.primary,
                activeTrackColor = scheme.primary,
                inactiveTrackColor = scheme.surfaceVariant,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}
