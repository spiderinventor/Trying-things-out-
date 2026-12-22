package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FormaUiState
import com.example.model.sampleTracks
import com.example.ui.components.CalendarWidgetCard
import com.example.ui.components.ClockWidgetCard
import com.example.ui.components.FocusRingWidgetCard
import com.example.ui.components.HabitChecklistWidgetCard
import com.example.ui.components.MediaWidgetCard
import com.example.ui.components.SquircleShape
import com.example.ui.components.WeatherWidgetCard
import kotlinx.coroutines.delay

@Composable
fun GalleryScreen(
    uiState: FormaUiState,
    onToggleClockMode: () -> Unit,
    onToggleTempUnit: () -> Unit,
    onTogglePlay: () -> Unit,
    onNextTrack: () -> Unit,
    onPrevTrack: () -> Unit,
    onAddFocusMinutes: (Int) -> Unit,
    onToggleHabit: (String) -> Unit,
    onOpenStudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val config = uiState.settings.activeWidgetConfig
    var revealed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(40)
        revealed = true
    }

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
                bottom = 120.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column(modifier = Modifier.statusBarsPadding().padding(top = 6.dp, bottom = 4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.gallery_eyebrow),
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.primary,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.gallery_title),
                                style = MaterialTheme.typography.headlineLarge,
                                color = scheme.onBackground,
                            )
                        }

                        // Quick Customize chip
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(SquircleShape(16.dp, 0.78f))
                                .clickable(onClick = onOpenStudio)
                                .background(scheme.primaryContainer.copy(alpha = 0.85f))
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("gallery_customize_chip"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = scheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Edit",
                                style = MaterialTheme.typography.labelLarge,
                                color = scheme.onPrimaryContainer,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Subtle status ribbon showing active style & swipe blur hint
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SquircleShape(16.dp, 0.72f))
                            .background(scheme.surfaceContainerLow.copy(alpha = 0.78f))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = scheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${config.surfaceStyle.label} · ${config.cornerRadiusDp.toInt()}dp squircle",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurface,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Swipe,
                                contentDescription = null,
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (uiState.settings.progressiveBlurEnabled) "Blur on" else "Blur off",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item {
                AnimatedVisibility(
                    visible = revealed,
                    enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                        slideInVertically(initialOffsetY = { it / 8 }),
                ) {
                    ClockWidgetCard(
                        config = config,
                        isAnalog = uiState.isAnalogClock,
                        onToggleMode = onToggleClockMode,
                    )
                }
            }

            item {
                WeatherWidgetCard(
                    config = config,
                    useFahrenheit = uiState.useFahrenheit,
                    onToggleUnit = onToggleTempUnit,
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    FocusRingWidgetCard(
                        config = config,
                        focusMinutes = uiState.focusMinutes,
                        goalMinutes = uiState.focusGoalMinutes,
                        onAddMinutes = onAddFocusMinutes,
                        modifier = Modifier.weight(1f),
                    )
                    CalendarWidgetCard(
                        config = config,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item {
                MediaWidgetCard(
                    config = config,
                    track = sampleTracks[uiState.currentTrackIndex],
                    isPlaying = uiState.isMediaPlaying,
                    onTogglePlay = onTogglePlay,
                    onNext = onNextTrack,
                    onPrev = onPrevTrack,
                )
            }

            item {
                HabitChecklistWidgetCard(
                    config = config,
                    habits = uiState.habits,
                    onToggleHabit = onToggleHabit,
                )
            }
        }
    }
}
