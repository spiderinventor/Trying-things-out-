package com.example.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.model.EditorTab
import com.example.model.ThemeMode
import com.example.model.WidgetBackdrop
import com.example.model.WidgetConfig
import com.example.model.WidgetKind
import com.example.model.WidgetSurfaceStyle
import com.example.ui.components.Lucky3DButton
import com.example.ui.components.Lucky3DIconButton
import com.example.ui.components.Lucky3DPill
import com.example.ui.components.SquircleShape
import com.example.ui.theme.FormaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Native Android AppWidget Configuration Activity.
 * Opens automatically when placing a widget on the home screen or
 * when long-pressing a placed widget -> Edit / Settings (reconfigurable).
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
        val widgetInfo = runCatching { mgr?.getAppWidgetInfo(appWidgetId) }.getOrNull()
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
    var activeTab by remember { mutableStateOf(EditorTab.LOOK) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val isSquare = widgetKind == WidgetKind.STEPS || widgetKind == WidgetKind.CALENDAR

    // Debounced, crash-safe live preview through the exact Home Screen renderer
    LaunchedEffect(config, palette, isDark, isSquare) {
        delay(45)
        val wPx = if (isSquare) 320 else 480
        val hPx = if (isSquare) 320 else 240
        val refW = if (isSquare) 160f else 260f
        val rendered = withContext(Dispatchers.Default) {
            runCatching {
                WidgetBackgroundRenderer.render(
                    context = context,
                    config = config,
                    isDark = isDark,
                    palette = palette,
                    widthPx = wPx,
                    heightPx = hPx,
                    referenceWidthDp = refW,
                )
            }.getOrNull()
        }
        if (rendered != null) {
            previewBitmap = rendered
        }
    }
    val resolvedColors = remember(config, isDark, palette, context) {
        WidgetBackgroundRenderer.resolveColors(config, isDark, palette, context = context)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 160.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Top bar with Shuffle + Close
            item(key = "cfg_header") {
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Lucky3DIconButton(
                            onClick = {
                                val nextBackdrop = WidgetBackdrop.entries
                                    .filter { it != WidgetBackdrop.NONE && it != config.backdrop }
                                    .random()
                                onConfigChange(
                                    config.copy(
                                        backdrop = nextBackdrop,
                                        surfaceStyle = listOf(WidgetSurfaceStyle.FROSTED_GLASS, WidgetSurfaceStyle.AURORA_TINT).random(),
                                        blurEnabled = true,
                                        blurStrength = listOf(0.24f, 0.28f, 0.34f).random(),
                                    ),
                                )
                            },
                            selected = true,
                            size = 42.dp,
                            modifier = Modifier.testTag("configure_shuffle_btn"),
                        ) {
                            Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle style", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        Lucky3DIconButton(
                            onClick = onClose,
                            size = 42.dp,
                            modifier = Modifier.testTag("configure_close_btn"),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Live Home Screen preview stage
            item(key = "cfg_preview") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isSquare) 216.dp else 182.dp)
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
                            .padding(20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier.then(
                                if (isSquare) Modifier.size(172.dp)
                                else Modifier.fillMaxWidth().height(136.dp),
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
                                    .padding(18.dp),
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
                                        WidgetKind.STEPS -> "6,420"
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
                                    text = "${config.surfaceStyle.label} · ${config.backdrop.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(resolvedColors.secondaryText),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SquircleShape(14.dp, 0.76f))
                            .background(scheme.surfaceContainerLow.copy(alpha = 0.85f))
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${palette.label} · ${themeMode.label}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = scheme.onSurface,
                        )
                        Text(
                            text = "${config.cornerRadiusDp.roundToInt()}dp · ${if (config.blurEnabled) "Blur ${(config.blurStrength * 100).roundToInt()}%" else "Sharp"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.primary,
                        )
                    }
                }
            }

            // Segmented Look / Glass / Shape 3D Tabs
            item(key = "cfg_tabs") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EditorTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        Lucky3DPill(
                            onClick = { activeTab = tab },
                            selected = selected,
                            accentGlowColor = scheme.primary,
                            contentPadding = PaddingValues(vertical = 10.dp, horizontal = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("configure_tab_${tab.name.lowercase()}"),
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

            // Tidy tab contents
            item(key = "cfg_tab_body") {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(130)) },
                    label = "cfgTabSwap",
                ) { tab ->
                    when (tab) {
                        EditorTab.LOOK -> {
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                ConfigCard(title = stringResource(R.string.studio_backdrop_label)) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(WidgetBackdrop.entries, key = { it.name }) { backdrop ->
                                            val selected = config.backdrop == backdrop
                                            val isLightBackdrop = backdrop == WidgetBackdrop.PEARL ||
                                                backdrop == WidgetBackdrop.GLACIER ||
                                                backdrop == WidgetBackdrop.SAKURA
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
                                                    .padding(5.dp)
                                                    .testTag("configure_backdrop_${backdrop.name.lowercase()}"),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = 70.dp, height = 46.dp)
                                                        .clip(SquircleShape(10.dp, 0.74f)),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    if (backdrop.drawableRes != null) {
                                                        com.example.ui.components.SampledBackdropImage(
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
                                                                        listOf(scheme.surfaceContainerHigh, scheme.surfaceContainerLowest),
                                                                    ),
                                                                ),
                                                        )
                                                    }
                                                    if (selected) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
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
                                                    text = backdrop.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (selected) scheme.primary else scheme.onSurface,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }

                                ConfigCard(title = "Style & Palette") {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        WidgetSurfaceStyle.entries.forEach { style ->
                                            val selected = config.surfaceStyle == style
                                            Lucky3DPill(
                                                onClick = { onConfigChange(config.copy(surfaceStyle = style)) },
                                                selected = selected,
                                                accentGlowColor = scheme.primary,
                                                contentPadding = PaddingValues(vertical = 10.dp, horizontal = 4.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("configure_surface_${style.name.lowercase()}"),
                                            ) {
                                                Text(
                                                    text = style.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White,
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ColorPalette.entries.forEach { p ->
                                            val selected = palette == p
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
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
                        }

                        EditorTab.GLASS -> {
                            ConfigCard(title = "Frost, Blur & Finish") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                        Text(stringResource(R.string.studio_widget_blur), style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                                        Text("Subtle frosted blur baked into this widget", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = config.blurEnabled,
                                        onCheckedChange = { onConfigChange(config.copy(blurEnabled = it)) },
                                        modifier = Modifier.testTag("configure_blur_switch"),
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                ConfigSlider("Blur Strength", "${(config.blurStrength * 100).roundToInt()}%", config.blurStrength, 0f..1f, enabled = config.blurEnabled) {
                                    onConfigChange(config.copy(blurStrength = it))
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                ConfigSlider("Glass Opacity", "${(config.glassOpacity * 100).roundToInt()}%", config.glassOpacity, 0.35f..1f) {
                                    onConfigChange(config.copy(glassOpacity = it))
                                }
                                Spacer(modifier = Modifier.height(12.dp))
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

                        EditorTab.SHAPE -> {
                            ConfigCard(title = "Corner Geometry") {
                                val presets = listOf(
                                    Triple("Sharp", 14f, 0.35f),
                                    Triple("Balanced", 28f, 0.68f),
                                    Triple("Soft", 34f, 0.84f),
                                    Triple("Bubble", 40f, 0.96f),
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    presets.forEach { (label, radius, smooth) ->
                                        val isMatch = abs(config.cornerRadiusDp - radius) < 2f &&
                                            abs(config.squircleSmoothing - smooth) < 0.08f
                                        Lucky3DPill(
                                            onClick = { onConfigChange(config.copy(cornerRadiusDp = radius, squircleSmoothing = smooth)) },
                                            selected = isMatch,
                                            accentGlowColor = scheme.primary,
                                            contentPadding = PaddingValues(vertical = 10.dp, horizontal = 4.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color.White,
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                ConfigSlider("Corner Radius", "${config.cornerRadiusDp.roundToInt()} dp", config.cornerRadiusDp, 10f..42f) {
                                    onConfigChange(config.copy(cornerRadiusDp = it))
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                ConfigSlider("Squircle Curve", "${(config.squircleSmoothing * 100).roundToInt()}%", config.squircleSmoothing, 0f..1f) {
                                    onConfigChange(config.copy(squircleSmoothing = it))
                                }
                            }
                        }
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
                .border(1.dp, scheme.outlineVariant.copy(alpha = 0.28f))
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Lucky3DButton(
                text = stringResource(R.string.widget_configure_save),
                icon = Icons.Rounded.Check,
                onClick = onApplySingle,
                selected = true,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 15.dp),
                modifier = Modifier.fillMaxWidth().testTag("configure_apply_single_btn"),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Lucky3DButton(
                    text = "Apply All",
                    icon = Icons.Rounded.Sync,
                    onClick = onApplyAll,
                    selected = false,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 13.dp),
                    modifier = Modifier.weight(1f).testTag("configure_apply_all_btn"),
                )
                Lucky3DButton(
                    text = "Reset Style",
                    icon = Icons.Rounded.RestartAlt,
                    onClick = onResetToGlobal,
                    selected = false,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 13.dp),
                    modifier = Modifier.weight(1f).testTag("configure_reset_btn"),
                )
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
            .clip(SquircleShape(24.dp, 0.76f))
            .background(scheme.surfaceContainerLow.copy(alpha = 0.92f))
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.40f), SquircleShape(24.dp, 0.76f))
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
            Text(label, style = MaterialTheme.typography.titleSmall, color = if (enabled) scheme.onSurface else scheme.onSurfaceVariant)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = if (enabled) scheme.primary else scheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.height(2.dp))
        Slider(value = value, onValueChange = onChange, valueRange = range, enabled = enabled)
    }
}
