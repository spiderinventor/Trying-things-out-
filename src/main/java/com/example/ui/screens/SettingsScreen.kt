package com.example.ui.screens

import android.os.Build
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ColorPalette
import com.example.model.FormaUiState
import com.example.model.NavLabelMode
import com.example.model.SquircleMotionStyle
import com.example.model.ThemeMode
import com.example.ui.components.Lucky3DButton
import com.example.ui.components.Lucky3DPill
import com.example.ui.components.SquircleShape
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    uiState: FormaUiState,
    onThemeModeChange: (ThemeMode) -> Unit,
    onPaletteChange: (ColorPalette) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onProgressiveBlurChange: (Boolean) -> Unit,
    onBlurIntensityChange: (Float) -> Unit,
    onWidgetBlurEnabledChange: (Boolean) -> Unit,
    onWidgetBlurStrengthChange: (Float) -> Unit,
    onSquircleMotionChange: (SquircleMotionStyle) -> Unit,
    onIndicatorSmoothingChange: (Float) -> Unit,
    onNavLabelModeChange: (NavLabelMode) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onSyncAllHomeWidgets: () -> Unit,
    onResetDefaults: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val settings = uiState.settings
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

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
                val context = androidx.compose.ui.platform.LocalContext.current
                val refreshHz = androidx.compose.runtime.remember {
                    val dm = context.getSystemService(android.hardware.display.DisplayManager::class.java)
                    val rate = dm?.getDisplay(android.view.Display.DEFAULT_DISPLAY)?.refreshRate ?: 60f
                    rate.roundToInt()
                }
                Column(modifier = Modifier.statusBarsPadding().padding(top = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = stringResource(R.string.settings_eyebrow),
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.primary,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.settings_title),
                                style = MaterialTheme.typography.headlineLarge,
                                color = scheme.onBackground,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(SquircleShape(14.dp, 0.78f))
                                .background(scheme.primaryContainer.copy(alpha = 0.85f))
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = "GPU · ${refreshHz} Hz",
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }

            // Live ColorScheme Swatch Hero Card
            item {
                SettingsGroupCard(title = "Active Palette Tokens") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SwatchTile(color = scheme.primary, label = "Primary", modifier = Modifier.weight(1f))
                        SwatchTile(color = scheme.secondary, label = "Second", modifier = Modifier.weight(1f))
                        SwatchTile(color = scheme.tertiary, label = "Accent", modifier = Modifier.weight(1f))
                        SwatchTile(color = scheme.primaryContainer, label = "Tint", modifier = Modifier.weight(1f))
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Material You dynamic toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(SquircleShape(12.dp, 0.78f))
                                    .background(scheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = scheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.settings_dynamic_color),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = scheme.onSurface,
                                )
                                Text(
                                    text = if (supportsDynamicColor) {
                                        stringResource(R.string.settings_dynamic_color_desc)
                                    } else {
                                        stringResource(R.string.settings_dynamic_unavailable)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        }
                        Switch(
                            checked = settings.useDynamicColor && supportsDynamicColor,
                            onCheckedChange = onDynamicColorChange,
                            enabled = supportsDynamicColor,
                            modifier = Modifier.testTag("settings_dynamic_color_switch"),
                        )
                    }
                }
            }

            // Appearance mode & curated palettes
            item {
                SettingsGroupCard(title = stringResource(R.string.settings_appearance_mode)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = mode == settings.themeMode
                            Lucky3DPill(
                                onClick = { onThemeModeChange(mode) },
                                selected = selected,
                                accentGlowColor = scheme.primary,
                                contentPadding = PaddingValues(vertical = 11.dp, horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_theme_${mode.name.lowercase()}"),
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.settings_palette_title).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ColorPalette.entries.forEach { palette ->
                            val isSelected = !settings.useDynamicColor && settings.palette == palette
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(SquircleShape(16.dp, 0.74f))
                                    .clickable { onPaletteChange(palette) }
                                    .background(
                                        if (isSelected) scheme.primaryContainer.copy(alpha = 0.7f) else scheme.surfaceContainer,
                                    )
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) scheme.primary else scheme.outlineVariant.copy(alpha = 0.35f),
                                        shape = SquircleShape(16.dp, 0.74f),
                                    )
                                    .padding(vertical = 12.dp)
                                    .testTag("settings_palette_${palette.name.lowercase()}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(SquircleShape(12.dp, 0.8f))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(palette.previewHex), Color(palette.accentHex)),
                                            ),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected palette",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = palette.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Progressive Blur & Squircle Indicator Physics
            item {
                SettingsGroupCard(title = stringResource(R.string.settings_motion_section)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(SquircleShape(12.dp, 0.78f))
                                    .background(scheme.secondaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BlurOn,
                                    contentDescription = null,
                                    tint = scheme.onSecondaryContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.settings_progressive_blur),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = scheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.settings_progressive_blur_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        }
                        Switch(
                            checked = settings.progressiveBlurEnabled,
                            onCheckedChange = onProgressiveBlurChange,
                            modifier = Modifier.testTag("settings_blur_switch"),
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Blur Intensity",
                            style = MaterialTheme.typography.titleSmall,
                            color = scheme.onSurface,
                        )
                        Text(
                            text = "${(settings.blurIntensity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.primary,
                        )
                    }
                    Slider(
                        value = settings.blurIntensity,
                        onValueChange = onBlurIntensityChange,
                        enabled = settings.progressiveBlurEnabled,
                        modifier = Modifier.testTag("settings_blur_slider"),
                    )

                    Spacer(modifier = Modifier.height(10.dp))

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
                            checked = settings.activeWidgetConfig.blurEnabled,
                            onCheckedChange = onWidgetBlurEnabledChange,
                            modifier = Modifier.testTag("settings_widget_blur_switch"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.studio_widget_blur_strength),
                            style = MaterialTheme.typography.titleSmall,
                            color = scheme.onSurface,
                        )
                        Text(
                            text = "${(settings.activeWidgetConfig.blurStrength * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.primary,
                        )
                    }
                    Slider(
                        value = settings.activeWidgetConfig.blurStrength,
                        onValueChange = onWidgetBlurStrengthChange,
                        enabled = settings.activeWidgetConfig.blurEnabled,
                        modifier = Modifier.testTag("settings_widget_blur_slider"),
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Indicator Squircle Curve",
                            style = MaterialTheme.typography.titleSmall,
                            color = scheme.onSurface,
                        )
                        Text(
                            text = "${(settings.indicatorSmoothing * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.primary,
                        )
                    }
                    Slider(
                        value = settings.indicatorSmoothing,
                        onValueChange = onIndicatorSmoothingChange,
                        valueRange = 0.2f..1f,
                        modifier = Modifier.testTag("settings_indicator_curve_slider"),
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.settings_indicator_style).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SquircleMotionStyle.entries.forEach { motion ->
                            val selected = motion == settings.squircleMotion
                            Lucky3DPill(
                                onClick = { onSquircleMotionChange(motion) },
                                selected = selected,
                                accentGlowColor = scheme.primary,
                                contentPadding = PaddingValues(vertical = 11.dp, horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_motion_${motion.name.lowercase()}"),
                            ) {
                                Text(
                                    text = motion.label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.settings_nav_labels).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NavLabelMode.entries.forEach { mode ->
                            val selected = mode == settings.navLabelMode
                            Lucky3DPill(
                                onClick = { onNavLabelModeChange(mode) },
                                selected = selected,
                                accentGlowColor = scheme.primary,
                                contentPadding = PaddingValues(vertical = 11.dp, horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_nav_label_${mode.name.lowercase()}"),
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.settings_haptics),
                            style = MaterialTheme.typography.titleSmall,
                            color = scheme.onSurface,
                        )
                        Switch(
                            checked = settings.hapticsEnabled,
                            onCheckedChange = onHapticsChange,
                            modifier = Modifier.testTag("settings_haptics_switch"),
                        )
                    }
                }
            }

            item(key = "settings_sync_widgets", contentType = "action") {
                Lucky3DButton(
                    text = "Sync Style to All Home Widgets",
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = onSyncAllHomeWidgets,
                    selected = true,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 15.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_sync_widgets_button"),
                )
            }

            item(key = "settings_reset", contentType = "action") {
                Lucky3DButton(
                    text = stringResource(R.string.settings_reset_defaults),
                    icon = Icons.Rounded.RestartAlt,
                    onClick = onResetDefaults,
                    selected = false,
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 15.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_reset_button"),
                )
            }

            item(key = "settings_about_card", contentType = "info") {
                SettingsGroupCard(title = "About Y custom widgets") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = "Version ${com.example.BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = scheme.onSurface,
                            )
                            Text(
                                text = "Build ${com.example.BuildConfig.VERSION_CODE} · Low-Power Engine",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${com.example.model.WidgetBackdrop.entries.size} Backdrops",
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.primary,
                            )
                            Text(
                                text = "${com.example.model.GalleryWidgetId.entries.size} Widgets · ${com.example.model.curatedPresets.size} Packs",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SquircleShape(24.dp, 0.76f))
            .background(scheme.surfaceContainerLow.copy(alpha = 0.88f))
            .border(
                1.dp,
                scheme.outlineVariant.copy(alpha = 0.4f),
                SquircleShape(24.dp, 0.76f),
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
private fun SwatchTile(
    color: Color,
    label: String,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(SquircleShape(14.dp, 0.78f))
                .background(color),
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = scheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}
