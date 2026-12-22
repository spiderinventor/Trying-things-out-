package com.example.model

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

enum class NavDestination(
    val index: Int,
    @param:StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    GALLERY(
        index = 0,
        labelRes = R.string.nav_gallery,
        selectedIcon = Icons.Rounded.GridView,
        unselectedIcon = Icons.Outlined.GridView,
        testTag = "nav_tab_gallery",
    ),
    STUDIO(
        index = 1,
        labelRes = R.string.nav_studio,
        selectedIcon = Icons.Rounded.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_tab_studio",
    ),
    LIBRARY(
        index = 2,
        labelRes = R.string.nav_library,
        selectedIcon = Icons.Rounded.AutoAwesomeMosaic,
        unselectedIcon = Icons.Outlined.AutoAwesomeMosaic,
        testTag = "nav_tab_library",
    ),
    THEME(
        index = 3,
        labelRes = R.string.nav_theme,
        selectedIcon = Icons.Rounded.Palette,
        unselectedIcon = Icons.Outlined.Palette,
        testTag = "nav_tab_theme",
    ),
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

enum class ColorPalette(val label: String, val previewHex: Long, val accentHex: Long) {
    NOCTURNE_COBALT("Cobalt", 0xFF1D56C8, 0xFFC85B37),
    SOLAR_EMBER("Ember", 0xFFC85226, 0xFF2C6E73),
    ALPINE_MINT("Mint", 0xFF0D7667, 0xFFD06A3E),
    ROSE_QUARTZ("Quartz", 0xFFB53B62, 0xFF5D5E9D),
}

enum class WidgetSurfaceStyle(val label: String, val description: String) {
    FROSTED_GLASS("Frosted", "Translucent glass & crisp rim"),
    SOLID_TONAL("Tonal", "Rich Material surface fill"),
    OUTLINE_WIRE("Outline", "Minimal hairline framing"),
    AURORA_TINT("Aurora", "Soft primary gradient wash"),
}

enum class SquircleMotionStyle(val label: String, val damping: Float, val stiffness: Float) {
    ELASTIC("Elastic", 0.58f, 320f),
    SNAPPY("Snappy", 0.85f, 540f),
    LIQUID("Liquid", 0.72f, 210f),
}

enum class NavLabelMode(val label: String) {
    ACTIVE_ONLY("Active"),
    ALWAYS("Always"),
    ICON_ONLY("Icons"),
}

enum class WidgetKind(val label: String) {
    CHRONOMETER("Clock"),
    ATMOSPHERE("Weather"),
    SOUNDSCAPE("Media"),
    FOCUS("Focus"),
    CALENDAR("Calendar"),
    HABITS("Habits"),
}

enum class WidgetBackdrop(val label: String, val drawableRes: Int?) {
    NONE("Pure", null),
    AURORA("Aurora", R.drawable.img_wallpaper_aurora),
    NEBULA("Nebula", R.drawable.img_backdrop_nebula),
    SUNSET("Ember", R.drawable.img_backdrop_sunset),
    FOREST("Mint", R.drawable.img_backdrop_forest),
    PEARL("Pearl", R.drawable.img_backdrop_pearl),
    WEATHER_SKY("Sky", R.drawable.img_weather_sky),
}

data class WidgetConfig(
    val cornerRadiusDp: Float = 28f,
    val squircleSmoothing: Float = 0.68f, // 0f = round rect, 1f = pronounced superellipse
    val surfaceStyle: WidgetSurfaceStyle = WidgetSurfaceStyle.FROSTED_GLASS,
    val glassOpacity: Float = 0.72f,
    val useAccentBorder: Boolean = false,
    val blurEnabled: Boolean = true,
    val blurStrength: Float = 0.68f, // 0f..1f frosted widget glass blur
    val backdrop: WidgetBackdrop = WidgetBackdrop.AURORA,
)

data class WidgetPreset(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val config: WidgetConfig,
    val preferredPalette: ColorPalette,
    val isUserCreated: Boolean = false,
)

data class HabitItem(
    val id: String,
    val title: String,
    val streak: Int,
    val completed: Boolean,
)

data class TrackPreview(
    val id: String,
    val title: String,
    val artist: String,
    val durationSeconds: Int,
    val bpmLabel: String,
)

data class FormaSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val palette: ColorPalette = ColorPalette.NOCTURNE_COBALT,
    val useDynamicColor: Boolean = true,
    val progressiveBlurEnabled: Boolean = true,
    val blurIntensity: Float = 0.72f, // 0f..1f
    val squircleMotion: SquircleMotionStyle = SquircleMotionStyle.ELASTIC,
    val indicatorSmoothing: Float = 0.74f,
    val navLabelMode: NavLabelMode = NavLabelMode.ACTIVE_ONLY,
    val hapticsEnabled: Boolean = true,
    val activeWidgetConfig: WidgetConfig = WidgetConfig(),
)

data class FormaUiState(
    val settings: FormaSettings = FormaSettings(),
    val savedPresets: List<WidgetPreset> = emptyList(),
    val habits: List<HabitItem> = defaultHabits(),
    val focusMinutes: Int = 35,
    val focusGoalMinutes: Int = 60,
    val isAnalogClock: Boolean = false,
    val useFahrenheit: Boolean = false,
    val isMediaPlaying: Boolean = true,
    val currentTrackIndex: Int = 0,
    val selectedStudioKind: WidgetKind = WidgetKind.CHRONOMETER,
    val studioDraftConfig: WidgetConfig = WidgetConfig(),
    val selectedLibraryCategory: String = "All",
    val statusMessage: String? = null,
)

fun defaultHabits(): List<HabitItem> = listOf(
    HabitItem("h1", "Morning sunlight walk", 12, true),
    HabitItem("h2", "Deep work block (90m)", 6, true),
    HabitItem("h3", "Hydration check (2L)", 9, false),
    HabitItem("h4", "Evening screen wind-down", 4, false),
)

val sampleTracks: List<TrackPreview> = listOf(
    TrackPreview("t1", "Glass Horizon", "Kora & Drift", 238, "96 BPM"),
    TrackPreview("t2", "Velvet Static", "Maren Sol", 194, "84 BPM"),
    TrackPreview("t3", "Soft Meridian", "Nocturne Trio", 272, "108 BPM"),
)

val curatedPresets: List<WidgetPreset> = listOf(
    WidgetPreset(
        id = "curated_figma_glass",
        name = "Figma Glass",
        category = "Glass",
        description = "Balanced continuous squircle with frosted Nebula rim",
        config = WidgetConfig(
            cornerRadiusDp = 28f,
            squircleSmoothing = 0.72f,
            surfaceStyle = WidgetSurfaceStyle.FROSTED_GLASS,
            glassOpacity = 0.68f,
            useAccentBorder = true,
            blurEnabled = true,
            blurStrength = 0.74f,
            backdrop = WidgetBackdrop.NEBULA,
        ),
        preferredPalette = ColorPalette.NOCTURNE_COBALT,
    ),
    WidgetPreset(
        id = "curated_aurora_soft",
        name = "Aurora Drift",
        category = "Aurora",
        description = "Sweeping mint tint gradient with deep soft corners",
        config = WidgetConfig(
            cornerRadiusDp = 34f,
            squircleSmoothing = 0.85f,
            surfaceStyle = WidgetSurfaceStyle.AURORA_TINT,
            glassOpacity = 0.78f,
            useAccentBorder = false,
            blurEnabled = true,
            blurStrength = 0.66f,
            backdrop = WidgetBackdrop.FOREST,
        ),
        preferredPalette = ColorPalette.ALPINE_MINT,
    ),
    WidgetPreset(
        id = "curated_editorial_tonal",
        name = "Studio Tonal",
        category = "Minimal",
        description = "Clean solid surface cards with sharp precision",
        config = WidgetConfig(
            cornerRadiusDp = 20f,
            squircleSmoothing = 0.55f,
            surfaceStyle = WidgetSurfaceStyle.SOLID_TONAL,
            glassOpacity = 0.96f,
            useAccentBorder = false,
            blurEnabled = false,
            blurStrength = 0.25f,
            backdrop = WidgetBackdrop.NONE,
        ),
        preferredPalette = ColorPalette.SOLAR_EMBER,
    ),
    WidgetPreset(
        id = "curated_wireframe",
        name = "Hairline Spec",
        category = "Minimal",
        description = "Architectural outline frame over luminous Pearl mist",
        config = WidgetConfig(
            cornerRadiusDp = 24f,
            squircleSmoothing = 0.65f,
            surfaceStyle = WidgetSurfaceStyle.OUTLINE_WIRE,
            glassOpacity = 0.44f,
            useAccentBorder = true,
            blurEnabled = true,
            blurStrength = 0.52f,
            backdrop = WidgetBackdrop.PEARL,
        ),
        preferredPalette = ColorPalette.ROSE_QUARTZ,
    ),
    WidgetPreset(
        id = "curated_pill_bubble",
        name = "Super Bubble",
        category = "Glass",
        description = "Pronounced organic superellipse pill with Aurora blur",
        config = WidgetConfig(
            cornerRadiusDp = 38f,
            squircleSmoothing = 0.95f,
            surfaceStyle = WidgetSurfaceStyle.FROSTED_GLASS,
            glassOpacity = 0.64f,
            useAccentBorder = false,
            blurEnabled = true,
            blurStrength = 0.82f,
            backdrop = WidgetBackdrop.AURORA,
        ),
        preferredPalette = ColorPalette.NOCTURNE_COBALT,
    ),
    WidgetPreset(
        id = "curated_ember_glow",
        name = "Ember Glow",
        category = "Aurora",
        description = "Warm sunset glass wash crafted for dark wallpapers",
        config = WidgetConfig(
            cornerRadiusDp = 30f,
            squircleSmoothing = 0.78f,
            surfaceStyle = WidgetSurfaceStyle.AURORA_TINT,
            glassOpacity = 0.82f,
            useAccentBorder = true,
            blurEnabled = true,
            blurStrength = 0.70f,
            backdrop = WidgetBackdrop.SUNSET,
        ),
        preferredPalette = ColorPalette.SOLAR_EMBER,
    ),
)
