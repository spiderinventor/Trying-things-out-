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
    STEPS("Steps"),
    CALENDAR("Calendar"),
    HABITS("Habits"),
}

enum class WidgetBackdrop(val label: String, val drawableRes: Int?) {
    NONE("Pure", null),
    AURORA("Aurora", R.drawable.img_wallpaper_aurora),
    NEBULA("Nebula", R.drawable.img_backdrop_nebula),
    PRISM("Prism", R.drawable.img_backdrop_prism),
    GLACIER("Glacier", R.drawable.img_backdrop_glacier),
    OBSIDIAN("Obsidian", R.drawable.img_backdrop_obsidian),
    SAKURA("Sakura", R.drawable.img_backdrop_sakura),
    DUNE("Dune", R.drawable.img_backdrop_dune),
    SUNSET("Ember", R.drawable.img_backdrop_sunset),
    FOREST("Mint", R.drawable.img_backdrop_forest),
    PEARL("Pearl", R.drawable.img_backdrop_pearl),
    WEATHER_SKY("Sky", R.drawable.img_weather_sky),
}

enum class DayProgressMode(val label: String) {
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month"),
}

enum class EditorTab(val label: String) {
    LOOK("Look"),
    GLASS("Glass"),
    SHAPE("Shape"),
}

data class WidgetConfig(
    val cornerRadiusDp: Float = 28f,
    val squircleSmoothing: Float = 0.68f, // 0f = round rect, 1f = pronounced superellipse
    val surfaceStyle: WidgetSurfaceStyle = WidgetSurfaceStyle.FROSTED_GLASS,
    val glassOpacity: Float = 0.78f,
    val useAccentBorder: Boolean = false,
    val blurEnabled: Boolean = true,
    val blurStrength: Float = 0.28f, // Subtle crisp frost (keeps GPU smooth & cool)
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

enum class GalleryWidgetId(
    val title: String,
    val subtitle: String,
    val category: String,
    val sizeBadge: String,
    val pinKind: WidgetKind,
) {
    // 9 Redesigned Core Widgets
    CLOCK("Chronometer", "Analog dial & editorial digital time", "Time", "4×2", WidgetKind.CHRONOMETER),
    CALENDAR("Today", "Oversized bold date & week ribbon", "Time", "2×2", WidgetKind.CALENDAR),
    BATTERY("Battery Vault", "Live Android battery gauge & temp", "System", "2×2", WidgetKind.CHRONOMETER),
    COUNTER("Quick Counter", "Oversized tally with tactile controls", "Focus", "2×2", WidgetKind.STEPS),
    DAY_PROGRESS("Day Progress", "20-segment glowing day/week rail", "Time", "4×2", WidgetKind.CHRONOMETER),
    WEATHER("Atmosphere", "Scenic sky forecast & hourly curve", "Time", "4×2", WidgetKind.ATMOSPHERE),
    MEDIA("Soundscape", "Vinyl album glass player & waveform", "Media", "4×2", WidgetKind.SOUNDSCAPE),
    QUOTE("Daily Thought", "Editorial bold pull-quote banner", "Wellness", "4×2", WidgetKind.HABITS),
    HABITS("Daily Rhythm", "Interactive streak checklist & ring", "Focus", "4×2", WidgetKind.HABITS),

    // Brand-New Widgets (including Native Health Connect Steps)
    WORLD_CLOCK("World Clock", "Live Tokyo, London & NYC timezones", "Time", "4×2", WidgetKind.CHRONOMETER),
    STOPWATCH("Stopwatch", "Interactive precision timer card", "Time", "2×2", WidgetKind.CHRONOMETER),
    COUNTDOWN("Countdown", "Milestone countdown ring & days", "Time", "2×2", WidgetKind.CALENDAR),
    HYDRATION("Hydration", "Daily water tracker with 8 drops", "Wellness", "4×2", WidgetKind.HABITS),
    STEPS("Steps Count", "Native Android Health Connect & sensor steps", "Wellness", "2×2", WidgetKind.STEPS),
    MOOD("Mood Check", "5-state daily mood selector pill", "Wellness", "4×2", WidgetKind.HABITS),
    NOTE("Quick Note", "Pinned frosted reminder card", "Focus", "4×2", WidgetKind.HABITS),
    SUN_HORIZON("Sun Horizon", "Golden parabolic sunrise/sunset arc", "Time", "4×2", WidgetKind.ATMOSPHERE),
    SCREEN_BALANCE("Day Balance", "Focus vs leisure visual bar split", "Focus", "4×2", WidgetKind.STEPS),
    MEMORY("Memory RAM", "Real live Android RAM usage gauge", "System", "2×2", WidgetKind.CHRONOMETER),
    STORAGE("Storage", "Live device storage breakdown bar", "System", "2×2", WidgetKind.CHRONOMETER),
    AIR_QUALITY("Air Quality", "AQI score gauge, PM2.5 & UV pills", "System", "4×2", WidgetKind.ATMOSPHERE),
    POMODORO("Pomodoro Pro", "25/5 sprint blocks & phase toggle", "Focus", "4×2", WidgetKind.STEPS),
}

data class FormaSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val palette: ColorPalette = ColorPalette.NOCTURNE_COBALT,
    val useDynamicColor: Boolean = true,
    val progressiveBlurEnabled: Boolean = true,
    val blurIntensity: Float = 0.34f,
    val squircleMotion: SquircleMotionStyle = SquircleMotionStyle.SNAPPY,
    val indicatorSmoothing: Float = 0.78f,
    val navLabelMode: NavLabelMode = NavLabelMode.ACTIVE_ONLY,
    val hapticsEnabled: Boolean = true,
    val activeWidgetConfig: WidgetConfig = WidgetConfig(),
)

data class FormaUiState(
    val settings: FormaSettings = FormaSettings(),
    val savedPresets: List<WidgetPreset> = emptyList(),
    val account: com.example.data.AccountSummary = com.example.data.AccountSummary(),
    val isAuthBusy: Boolean = false,
    val authError: String? = null,
    val liveWeather: com.example.data.LiveWeatherState = com.example.data.LiveWeatherState(),
    val externalMedia: com.example.data.ExternalMediaState? = null,
    val healthStepsSnapshot: com.example.data.HealthStepsSnapshot = com.example.data.HealthStepsSnapshot(),
    val sensorStepsDelta: Int = 0,
    val habits: List<HabitItem> = defaultHabits(),
    val focusMinutes: Int = 35,
    val focusGoalMinutes: Int = 60,
    val isAnalogClock: Boolean = false,
    val useFahrenheit: Boolean = false,
    val isMediaPlaying: Boolean = false,
    val currentTrackIndex: Int = 0,
    val counterCount: Int = 4,
    val quoteIndex: Int = 0,
    val dayProgressMode: DayProgressMode = DayProgressMode.DAY,
    val hydrationGlasses: Int = 5,
    val hydrationGoal: Int = 8,
    val stepsCount: Int = 6420,
    val stepsGoal: Int = 10000,
    val moodIndex: Int = 3,
    val noteIndex: Int = 0,
    val countdownDays: Int = 14,
    val stopwatchSeconds: Int = 0,
    val stopwatchRunning: Boolean = false,
    val pomodoroSprintFocus: Boolean = true,
    val pomodoroBlockIndex: Int = 2,
    val selectedGalleryCategory: String = "All",
    val selectedStudioKind: WidgetKind = WidgetKind.CHRONOMETER,
    val selectedStudioWidgetId: GalleryWidgetId = GalleryWidgetId.CLOCK,
    val studioOpenedFromWidget: Boolean = false,
    val selectedEditorTab: EditorTab = EditorTab.LOOK,
    val studioDraftConfig: WidgetConfig = WidgetConfig(),
    val draftCanUndo: Boolean = false,
    val draftCanRedo: Boolean = false,
    val selectedLibraryCategory: String = "All",
    val statusMessage: String? = null,
) {
    val effectiveStepsCount: Int
        get() = (healthStepsSnapshot.todaySteps ?: stepsCount) + sensorStepsDelta
}

val sampleNotes: List<Pair<String, String>> = listOf(
    "Design Sprint" to "Ship rounded pill nav & wallpaper-matched frost widgets before Friday.",
    "Grocery List" to "Cold brew, oat milk, blueberries, sourdough loaf & matcha powder.",
    "Weekend Hike" to "Golden Ridge loop · Pack water bottle, trail mix & wind shell.",
    "Reading Queue" to "Finish Chapter 4 of The Design of Everyday Things tonight.",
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

val dailyQuotes: List<Pair<String, String>> = listOf(
    "Simplicity is the ultimate sophistication." to "Leonardo da Vinci",
    "Small steady steps beat sudden bursts every time." to "Daily Rhythm",
    "Details are not the details. They make the design." to "Charles Eames",
    "Focus is saying no to a hundred good ideas." to "Steve Jobs",
    "Calm technology respects your attention and battery." to "Amber Case",
    "Make it simple, make it memorable, make it inviting." to "Leo Burnett",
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
            blurStrength = 0.34f,
            backdrop = WidgetBackdrop.SUNSET,
        ),
        preferredPalette = ColorPalette.SOLAR_EMBER,
    ),
    WidgetPreset(
        id = "curated_glacier_ice",
        name = "Glacier Ice",
        category = "Glass",
        description = "Crisp crystalline ice ribbons with subtle cerulean frost",
        config = WidgetConfig(
            cornerRadiusDp = 28f,
            squircleSmoothing = 0.76f,
            surfaceStyle = WidgetSurfaceStyle.FROSTED_GLASS,
            glassOpacity = 0.72f,
            useAccentBorder = true,
            blurEnabled = true,
            blurStrength = 0.30f,
            backdrop = WidgetBackdrop.GLACIER,
        ),
        preferredPalette = ColorPalette.NOCTURNE_COBALT,
    ),
    WidgetPreset(
        id = "curated_obsidian_silk",
        name = "Obsidian Silk",
        category = "Minimal",
        description = "Velvet dark silk folds with quiet silver rim contrast",
        config = WidgetConfig(
            cornerRadiusDp = 26f,
            squircleSmoothing = 0.70f,
            surfaceStyle = WidgetSurfaceStyle.FROSTED_GLASS,
            glassOpacity = 0.80f,
            useAccentBorder = false,
            blurEnabled = true,
            blurStrength = 0.24f,
            backdrop = WidgetBackdrop.OBSIDIAN,
        ),
        preferredPalette = ColorPalette.NOCTURNE_COBALT,
    ),
    WidgetPreset(
        id = "curated_sakura_mist",
        name = "Sakura Mist",
        category = "Glass",
        description = "Airy blush quartz glass ribbons in soft morning light",
        config = WidgetConfig(
            cornerRadiusDp = 32f,
            squircleSmoothing = 0.84f,
            surfaceStyle = WidgetSurfaceStyle.AURORA_TINT,
            glassOpacity = 0.74f,
            useAccentBorder = true,
            blurEnabled = true,
            blurStrength = 0.28f,
            backdrop = WidgetBackdrop.SAKURA,
        ),
        preferredPalette = ColorPalette.ROSE_QUARTZ,
    ),
    WidgetPreset(
        id = "curated_prism_wave",
        name = "Prism Wave",
        category = "Aurora",
        description = "Refracted cobalt and lavender beams over midnight glass",
        config = WidgetConfig(
            cornerRadiusDp = 30f,
            squircleSmoothing = 0.82f,
            surfaceStyle = WidgetSurfaceStyle.AURORA_TINT,
            glassOpacity = 0.70f,
            useAccentBorder = true,
            blurEnabled = true,
            blurStrength = 0.32f,
            backdrop = WidgetBackdrop.PRISM,
        ),
        preferredPalette = ColorPalette.NOCTURNE_COBALT,
    ),
    WidgetPreset(
        id = "curated_twilight_dune",
        name = "Twilight Dune",
        category = "Minimal",
        description = "Sculpted champagne ridges framed with soft warm corners",
        config = WidgetConfig(
            cornerRadiusDp = 24f,
            squircleSmoothing = 0.68f,
            surfaceStyle = WidgetSurfaceStyle.FROSTED_GLASS,
            glassOpacity = 0.78f,
            useAccentBorder = false,
            blurEnabled = true,
            blurStrength = 0.22f,
            backdrop = WidgetBackdrop.DUNE,
        ),
        preferredPalette = ColorPalette.SOLAR_EMBER,
    ),
)
