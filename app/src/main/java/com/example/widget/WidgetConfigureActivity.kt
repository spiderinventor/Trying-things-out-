package com.example.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ColorPalette
import com.example.model.ThemeMode
import com.example.model.WidgetBackdrop
import com.example.model.WidgetConfig
import com.example.model.WidgetKind
import com.example.model.WidgetSurfaceStyle
import com.example.ui.components.SquircleShape
import com.example.ui.theme.FormaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Native Android AppWidget Configuration Activity.
 * Opens automatically when placing a widget on the home screen,
 * when long-pressing a placed widget -> Edit / Settings (reconfigurable),
 * or when tapping the subtle gear icon on any widget!
 */
class WidgetConfigureActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setResult(Activity.RESULT_CANCELED)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val initialStyle = WidgetSyncStore.resolveStyleForWidget(this, appWidgetId)
        val mgr = AppWidgetManager.getInstance(this)
        val widgetInfo = mgr?.getAppWidgetInfo(appWidgetId)
        val widgetKind = WidgetSyncStore.kindForProviderClass(widgetInfo?.provider?.className)

        setContent {
            var config by remember { mutableStateOf(initialStyle.config) }
            var palette by remember { mutableStateOf(initialStyle.palette) }
            var themeMode by remember { mutableStateOf(initialStyle.themeMode) }

            FormaTheme(
                themeMode = themeMode,
                palette = palette,
                useDynamicColor = false,
            ) {
                WidgetConfigureScreen(
                    widgetKind = widgetKind,
                    config = config,
                    palette = palette,
                    themeMode = themeMode,
                    onConfigChange = { config = it },
                    onPaletteChange = { palette = it },
                    onThemeModeChange = { themeMode = it },
                    onApplySingle = {
                        WidgetSyncStore.saveWidgetOverride(this, appWidgetId, config, palette, themeMode)
                        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        setResult(Activity.RESULT_OK, result)
                        finish()
                    },
                    onApplyAll = {
                        WidgetSyncStore.clearAllWidgetOverrides(this)
                        WidgetSyncStore.saveGlobalStyle(this, config, palette, themeMode)
                        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        setResult(Activity.RESULT_OK, result)
                        finish()
                    },
                    onResetToGlobal = {
                        WidgetSyncStore.clearWidgetOverride(this, appWidgetId)
                        val globalStyle = WidgetSyncStore.resolveStyleForWidget(this, AppWidgetManager.INVALID_APPWIDGET_ID)
                        config = globalStyle.config
                        palette = globalStyle.palette
                        themeMode = globalStyle.themeMode
                    },
                    onClose = { finish() },
                )
            }
        }
    }
}

@Composable
private fun WidgetConfigureScreen(
    widgetKind: WidgetKind,
    config: WidgetConfig,
    palette: ColorPalette,
    themeMode: ThemeMode,
    onConfigChange: (WidgetConfig) -> Unit,
    onPaletteChange: (ColorPalette) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onApplySingle: () -> Unit,
    onApplyAll: () -> Unit,
    onResetToGlobal: () -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
    }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val isSquare = widgetKind == WidgetKind.FOCUS || widgetKind == WidgetKind.CALENDAR

    // Live exact-match preview rendered through the SAME WidgetBackgroundRenderer used on Home Screen!
    LaunchedEffect(config, palette, isDark, isSquare) {
        val wPx = if (isSquare) 320 else 480
        val hPx = if (isSquare) 320 else 240
        val refW = if (isSquare) 160f else 260f
        previewBitmap = withContext(Dispatchers.Default) {
            WidgetBackgroundRenderer.render(
                context = context,
                config = config,
                isDark = isDark,
                palette = palette,
                widthPx = wPx,
                heightPx = hPx,
                referenceWidthDp = refW,
            )
        }
    }
    val resolvedColors = remember(config, isDark, palette) {
        WidgetBackgroundRenderer.resolveColors(config, isDark, palette)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top bar
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${widgetKind.label.uppercase()} WIDGET",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.primary,
                        )
                        Text(
                            text = stringResource(R.string.widget_configure_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = scheme.onBackground,
                        )
                        Text(
                            text = stringResource(R.string.widget_configure_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("configure_close_btn")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = scheme.onSurface)
                    }
                }
            }

            // Live exact Home Screen preview stage
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isSquare) 210.dp else 176.dp)
                        .clip(SquircleShape(28.dp, 0.78f))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF0E1320),
                                    Color(0xFF1A2238),
                                    Color(0xFF101829),
                                ),
                            ),
                        )
                        .padding(18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .then(
                                if (isSquare) Modifier.size(168.dp)
                                else Modifier.fillMaxWidth().height(132.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        previewBitmap?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Widget live preview",
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = widgetKind.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(resolvedColors.accentText),
                            )
                            Text(
                                text = when (widgetKind) {
                                    WidgetKind.CHRONOMETER -> "9:41"
                                    WidgetKind.ATMOSPHERE -> "19°"
                                    WidgetKind.SOUNDSCAPE -> "Glass Horizon"
                                    WidgetKind.FOCUS -> "35m"
                                    WidgetKind.CALENDAR -> "22"
                                    WidgetKind.HABITS -> "2 / 4 done"
                                },
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontSize = if (widgetKind == WidgetKind.SOUNDSCAPE || widgetKind == WidgetKind.HABITS) 22.sp else 36.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = Color(resolvedColors.primaryText),
                            )
                            Text(
                                text = "${config.surfaceStyle.label} · ${if (config.blurEnabled) "Blur ${(config.blurStrength * 100).roundToInt()}%" else "Sharp"} · ${config.backdrop.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(resolvedColors.secondaryText),
                            )
                        }
                    }
                }
            }

            // Backdrop Art Strip
            item {
                ConfigCard(title = stringResource(R.string.studio_backdrop_label)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(WidgetBackdrop.entries, key = { it.name }) { backdrop ->
                            val selected = config.backdrop == backdrop
                            Column(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(SquircleShape(14.dp, 0.74f))
                                    .clickable { onConfigChange(config.copy(backdrop = backdrop)) }
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) scheme.primary else scheme.outlineVariant.copy(alpha = 0.4f),
                                        shape = SquircleShape(14.dp, 0.74f),
                                    )
                                    .background(scheme.surfaceContainer)
                                    .padding(4.dp)
                                    .testTag("configure_backdrop_${backdrop.name.lowercase()}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 64.dp, height = 42.dp)
                                        .clip(SquircleShape(10.dp, 0.74f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (backdrop.drawableRes != null) {
                                        Image(
                                            painter = painterResource(backdrop.drawableRes),
                                            contentDescription = backdrop.label,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(scheme.surfaceContainerHigh, scheme.surfaceContainerLowest),
                                                    ),
                                                ),
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = if (backdrop == WidgetBackdrop.PEARL) Color(0xFF111722) else Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = backdrop.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) scheme.primary else scheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Surface Style + Theme + Palette
            item {
                ConfigCard(title = "Style & Palette") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WidgetSurfaceStyle.entries.forEach { style ->
                            val selected = config.surfaceStyle == style
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(SquircleShape(14.dp, 0.74f))
                                    .clickable { onConfigChange(config.copy(surfaceStyle = style)) }
                                    .background(if (selected) scheme.primaryContainer else scheme.surfaceContainer)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) scheme.primary else scheme.outlineVariant.copy(alpha = 0.35f),
                                        shape = SquircleShape(14.dp, 0.74f),
                                    )
                                    .padding(vertical = 10.dp)
                                    .testTag("configure_surface_${style.name.lowercase()}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = style.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (selected) scheme.onPrimaryContainer else scheme.onSurface,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            val selected = themeMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(SquircleShape(14.dp, 0.74f))
                                    .clickable { onThemeModeChange(mode) }
                                    .background(if (selected) scheme.primary else scheme.surfaceContainer)
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) scheme.onPrimary else scheme.onSurface,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ColorPalette.entries.forEach { p ->
                            val selected = palette == p
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .clip(SquircleShape(12.dp, 0.76f))
                                    .clickable { onPaletteChange(p) }
                                    .background(
                                        Brush.linearGradient(listOf(Color(p.previewHex), Color(p.accentHex))),
                                    )
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) Color.White else Color.Transparent,
                                        shape = SquircleShape(12.dp, 0.76f),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(Icons.Rounded.Check, contentDescription = p.label, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Blur & Geometry
            item {
                ConfigCard(title = "Blur & Squircle") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.studio_widget_blur), style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                            Text("Real frosted blur baked into this widget", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = config.blurEnabled,
                            onCheckedChange = { onConfigChange(config.copy(blurEnabled = it)) },
                            modifier = Modifier.testTag("configure_blur_switch"),
                        )
                    }
                    ConfigSlider("Blur Strength", "${(config.blurStrength * 100).roundToInt()}%", config.blurStrength, 0f..1f, enabled = config.blurEnabled) {
                        onConfigChange(config.copy(blurStrength = it))
                    }
                    ConfigSlider("Glass Opacity", "${(config.glassOpacity * 100).roundToInt()}%", config.glassOpacity, 0.35f..1f) {
                        onConfigChange(config.copy(glassOpacity = it))
                    }
                    ConfigSlider("Corner Radius", "${config.cornerRadiusDp.roundToInt()} dp", config.cornerRadiusDp, 10f..42f) {
                        onConfigChange(config.copy(cornerRadiusDp = it))
                    }
                    ConfigSlider("Squircle Curve", "${(config.squircleSmoothing * 100).roundToInt()}%", config.squircleSmoothing, 0f..1f) {
                        onConfigChange(config.copy(squircleSmoothing = it))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Accent Rim Border", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                        Switch(
                            checked = config.useAccentBorder,
                            onCheckedChange = { onConfigChange(config.copy(useAccentBorder = it)) },
                        )
                    }
                }
            }
        }

        // Bottom sticky action bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(scheme.surfaceContainerLow.copy(alpha = 0.96f))
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onApplySingle,
                shape = SquircleShape(18.dp, 0.78f),
                colors = ButtonDefaults.buttonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("configure_apply_single_btn"),
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.widget_configure_save), style = MaterialTheme.typography.labelLarge)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onApplyAll,
                    shape = SquircleShape(16.dp, 0.78f),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("configure_apply_all_btn"),
                ) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Apply All", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onResetToGlobal,
                    shape = SquircleShape(16.dp, 0.78f),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("configure_reset_btn"),
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset Style", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun ConfigCard(title: String, content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SquircleShape(22.dp, 0.74f))
            .background(scheme.surfaceContainerLow.copy(alpha = 0.92f))
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.42f), SquircleShape(22.dp, 0.74f))
            .padding(16.dp),
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = scheme.primary,
        )
        Spacer(modifier = Modifier.height(10.dp))
        content()
    }
}

@Composable
private fun ConfigSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean = true,
    onChange: (Float) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = scheme.primary)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range, enabled = enabled)
    }
}
