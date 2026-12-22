package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.WidgetKind

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickCreateWidgetSheet(
    onSelectKindToCustomize: (WidgetKind) -> Unit,
    onPinWidgetToHome: (WidgetKind) -> Unit,
    onSaveCurrentStyle: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.4f
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = SquircleShape(cornerRadius = 32.dp, smoothing = 0.78f),
        containerColor = scheme.surfaceContainerLow.copy(alpha = if (isDark) 0.94f else 0.96f),
        scrimColor = Color.Black.copy(alpha = if (isDark) 0.56f else 0.34f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.quick_create_title),
                style = MaterialTheme.typography.headlineMedium,
                color = scheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.quick_create_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(16.dp))

            val rows = WidgetKind.entries.chunked(3)
            rows.forEachIndexed { rowIdx, rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowItems.forEach { kind ->
                        QuickKindTile(
                            kind = kind,
                            sizeLabel = widgetSizeLabel(kind),
                            icon = kindIcon(kind),
                            onCustomize = { onSelectKindToCustomize(kind) },
                            onPin = { onPinWidgetToHome(kind) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                if (rowIdx < rows.lastIndex) {
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onSaveCurrentStyle,
                    shape = SquircleShape(18.dp, 0.78f),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("quick_create_save_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.studio_save_button),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                Button(
                    onClick = { onPinWidgetToHome(WidgetKind.CHRONOMETER) },
                    shape = SquircleShape(18.dp, 0.78f),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("quick_create_pin_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddToHomeScreen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.pin_to_home),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickKindTile(
    kind: WidgetKind,
    sizeLabel: String,
    icon: ImageVector,
    onCustomize: () -> Unit,
    onPin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = SquircleShape(20.dp, 0.76f)

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .clickable(onClick = onCustomize)
            .background(scheme.surfaceContainerHigh.copy(alpha = 0.85f))
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.42f), shape)
            .padding(vertical = 12.dp, horizontal = 6.dp)
            .testTag("quick_create_kind_${kind.name.lowercase()}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(SquircleShape(14.dp, 0.78f))
                .background(scheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = kind.label,
                tint = scheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = kind.label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = scheme.onSurface,
            maxLines = 1,
        )
        Text(
            text = sizeLabel,
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(SquircleShape(10.dp, 0.7f))
                .clickable(onClick = onPin)
                .background(scheme.primary.copy(alpha = 0.14f))
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .testTag("quick_pin_${kind.name.lowercase()}"),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Pin",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = scheme.primary,
            )
        }
    }
}

private fun widgetSizeLabel(kind: WidgetKind): String = when (kind) {
    WidgetKind.CHRONOMETER -> "4×2"
    WidgetKind.ATMOSPHERE -> "4×2"
    WidgetKind.SOUNDSCAPE -> "4×2"
    WidgetKind.FOCUS -> "2×2"
    WidgetKind.CALENDAR -> "2×2"
    WidgetKind.HABITS -> "4×2"
}

private fun kindIcon(kind: WidgetKind): ImageVector = when (kind) {
    WidgetKind.CHRONOMETER -> Icons.Rounded.Schedule
    WidgetKind.ATMOSPHERE -> Icons.Rounded.WbSunny
    WidgetKind.SOUNDSCAPE -> Icons.Rounded.GraphicEq
    WidgetKind.FOCUS -> Icons.Rounded.Timer
    WidgetKind.CALENDAR -> Icons.Rounded.CalendarToday
    WidgetKind.HABITS -> Icons.Rounded.CheckBox
}
