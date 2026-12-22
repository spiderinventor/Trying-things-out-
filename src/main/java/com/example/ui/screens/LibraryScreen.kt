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
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FormaUiState
import com.example.model.WidgetPreset
import com.example.model.curatedPresets
import com.example.ui.components.Lucky3DButton
import com.example.ui.components.Lucky3DIconButton
import com.example.ui.components.Lucky3DPill
import com.example.ui.components.SquircleShape

@Composable
fun LibraryScreen(
    uiState: FormaUiState,
    onSelectCategory: (String) -> Unit,
    onApplyPreset: (WidgetPreset) -> Unit,
    onDuplicatePreset: (WidgetPreset) -> Unit,
    onDeletePreset: (String) -> Unit,
    onOpenStudio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val categories = listOf("All", "Glass", "Aurora", "Minimal", "Custom")
    val activeConfig = uiState.settings.activeWidgetConfig

    val allSavedFiltered = uiState.savedPresets.filter {
        uiState.selectedLibraryCategory == "All" ||
            uiState.selectedLibraryCategory == "Custom" ||
            it.category == uiState.selectedLibraryCategory
    }

    val curatedFiltered = curatedPresets.filter {
        uiState.selectedLibraryCategory == "All" || it.category == uiState.selectedLibraryCategory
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
                bottom = 124.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(modifier = Modifier.statusBarsPadding().padding(top = 6.dp)) {
                    Text(
                        text = stringResource(R.string.library_eyebrow),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.primary,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.library_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = scheme.onBackground,
                    )
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories) { category ->
                        val selected = category == uiState.selectedLibraryCategory
                        Lucky3DPill(
                            onClick = { onSelectCategory(category) },
                            selected = selected,
                            accentGlowColor = scheme.primary,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("library_filter_${category.lowercase()}"),
                        ) {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            // Saved by user section
            item {
                Text(
                    text = stringResource(R.string.library_saved_section).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            if (allSavedFiltered.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SquircleShape(24.dp, 0.75f))
                            .background(scheme.surfaceContainerLow.copy(alpha = 0.84f))
                            .border(
                                1.dp,
                                scheme.outlineVariant.copy(alpha = 0.4f),
                                SquircleShape(24.dp, 0.75f),
                            )
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(SquircleShape(16.dp, 0.8f))
                                .background(scheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesomeMosaic,
                                contentDescription = null,
                                tint = scheme.onPrimaryContainer,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.library_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.library_empty_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Lucky3DButton(
                            text = stringResource(R.string.library_open_studio),
                            icon = Icons.Rounded.Tune,
                            onClick = onOpenStudio,
                            selected = true,
                            modifier = Modifier.testTag("library_open_studio_button"),
                        )
                    }
                }
            } else {
                items(allSavedFiltered, key = { it.id }) { preset ->
                    PresetCard(
                        preset = preset,
                        isActive = preset.config == activeConfig,
                        onApply = { onApplyPreset(preset) },
                        onDuplicate = { onDuplicatePreset(preset) },
                        onDelete = { onDeletePreset(preset.id) },
                    )
                }
            }

            if (curatedFiltered.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.library_curated_section).uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }

                items(curatedFiltered, key = { it.id }) { preset ->
                    PresetCard(
                        preset = preset,
                        isActive = preset.config == activeConfig,
                        onApply = { onApplyPreset(preset) },
                        onDuplicate = { onDuplicatePreset(preset) },
                        onDelete = null,
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetCard(
    preset: WidgetPreset,
    isActive: Boolean,
    onApply: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    val scheme = MaterialTheme.colorScheme
    val cardShape = SquircleShape(24.dp, preset.config.squircleSmoothing)
    val previewColor = Color(preset.preferredPalette.previewHex)
    val accentColor = Color(preset.preferredPalette.accentHex)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .clickable(onClick = onApply)
            .background(
                if (isActive) {
                    scheme.primaryContainer.copy(alpha = 0.65f)
                } else {
                    scheme.surfaceContainerLow.copy(alpha = 0.90f)
                },
            )
            .border(
                width = if (isActive) 1.5.dp else 1.dp,
                color = if (isActive) scheme.primary else scheme.outlineVariant.copy(alpha = 0.42f),
                shape = cardShape,
            )
            .padding(14.dp)
            .testTag("preset_card_${preset.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Mini live squircle swatch preview
        val swatchShape = SquircleShape(
            cornerRadius = (preset.config.cornerRadiusDp * 0.62f).dp,
            smoothing = preset.config.squircleSmoothing,
        )
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(swatchShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            previewColor.copy(alpha = preset.config.glassOpacity.coerceAtLeast(0.55f)),
                            accentColor.copy(alpha = 0.78f),
                        ),
                    ),
                )
                .border(
                    width = if (preset.config.useAccentBorder) 2.dp else 1.dp,
                    color = Color.White.copy(alpha = 0.65f),
                    shape = swatchShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            val backdropRes = preset.config.backdrop.drawableRes
            if (backdropRes != null) {
                com.example.ui.components.SampledBackdropImage(
                    resId = backdropRes,
                    contentDescription = preset.config.backdrop.label,
                    maxWidthPx = 160,
                    maxHeightPx = 160,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    alpha = 0.85f,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (isActive) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.90f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Active preset",
                        tint = previewColor,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(SquircleShape(8.dp, 0.7f))
                        .background(scheme.surfaceContainerHighest)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = preset.config.surfaceStyle.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
                if (preset.config.backdrop != com.example.model.WidgetBackdrop.NONE) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(SquircleShape(8.dp, 0.7f))
                            .background(scheme.primaryContainer.copy(alpha = 0.72f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = preset.config.backdrop.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onPrimaryContainer,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = preset.description,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${preset.config.cornerRadiusDp.toInt()}dp · ${(preset.config.squircleSmoothing * 100).toInt()}% smooth",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.primary,
            )
        }

        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Lucky3DIconButton(
                onClick = onDuplicate,
                size = 38.dp,
                modifier = Modifier.testTag("duplicate_preset_${preset.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(R.string.cd_duplicate_preset),
                    tint = Color.White,
                    modifier = Modifier.size(17.dp),
                )
            }
            if (onDelete != null) {
                Lucky3DIconButton(
                    onClick = onDelete,
                    size = 38.dp,
                    modifier = Modifier.testTag("delete_preset_${preset.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_preset),
                        tint = Color(0xFFF87171),
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
    }
}
