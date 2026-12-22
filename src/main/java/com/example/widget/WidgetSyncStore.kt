package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import com.example.model.ColorPalette
import com.example.model.FormaUiState
import com.example.model.ThemeMode
import com.example.model.WidgetBackdrop
import com.example.model.WidgetConfig
import com.example.model.WidgetKind
import com.example.model.WidgetSurfaceStyle
import com.example.model.sampleTracks
import org.json.JSONObject

data class ResolvedWidgetStyle(
    val config: WidgetConfig,
    val palette: ColorPalette,
    val themeMode: ThemeMode,
    val isDark: Boolean,
    val isOverridden: Boolean,
)

object WidgetSyncStore {
    private const val PREFS_NAME = "forma_home_widgets"
    private const val KEY_DARK_MODE = "dark_mode"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_PALETTE = "palette_name"
    private const val KEY_GLOBAL_CONFIG_JSON = "global_config_json"
    private const val KEY_WIDGET_OVERRIDE_PREFIX = "widget_override_"

    private const val KEY_FOCUS_MINUTES = "focus_minutes"
    private const val KEY_FOCUS_GOAL = "focus_goal"
    private const val KEY_STEPS_COUNT = "steps_count"
    private const val KEY_STEPS_GOAL = "steps_goal"
    private const val KEY_STEPS_HEALTH_SYNCED = "steps_health_synced"
    private const val KEY_USE_FAHRENHEIT = "use_fahrenheit"
    private const val KEY_MEDIA_PLAYING = "media_playing"
    private const val KEY_MEDIA_INDEX = "media_index"
    private const val KEY_HABITS_DONE = "habits_done"
    private const val KEY_HABITS_TOTAL = "habits_total"
    private const val KEY_HABITS_SUMMARY = "habits_summary"
    private const val KEY_WEATHER_TEMP_C = "weather_temp_c"
    private const val KEY_WEATHER_HIGH_C = "weather_high_c"
    private const val KEY_WEATHER_LOW_C = "weather_low_c"
    private const val KEY_WEATHER_CONDITION = "weather_condition"
    private const val KEY_WEATHER_LOCATION = "weather_location"
    private const val KEY_WEATHER_SUNRISE = "weather_sunrise"
    private const val KEY_WEATHER_SUNSET = "weather_sunset"
    private const val KEY_WEATHER_DAYLIGHT = "weather_daylight"
    private const val KEY_WEATHER_AQI = "weather_aqi"
    private const val KEY_WEATHER_AQI_LABEL = "weather_aqi_label"
    private const val KEY_WEATHER_PM25 = "weather_pm25"
    private const val KEY_WEATHER_HUM = "weather_hum"
    private const val KEY_WEATHER_UV = "weather_uv"
    private const val KEY_WEATHER_LIVE = "weather_live"

    fun allProviderClasses(): List<Class<*>> = listOf(
        ClockHomeWidgetProvider::class.java,
        FocusHomeWidgetProvider::class.java,
        CalendarHomeWidgetProvider::class.java,
        WeatherHomeWidgetProvider::class.java,
        HabitsHomeWidgetProvider::class.java,
        MediaHomeWidgetProvider::class.java,
    )

    fun syncState(
        context: Context,
        state: FormaUiState,
        isSystemDark: Boolean,
        configOverride: WidgetConfig? = null,
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val effectiveConfig = configOverride ?: state.settings.activeWidgetConfig
        val useDark = when (state.settings.themeMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> isSystemDark
        }
        val done = state.habits.count { it.completed }
        val total = state.habits.size.coerceAtLeast(1)
        val summary = state.habits.take(3).joinToString("\n") { item ->
            val mark = if (item.completed) "✓" else "○"
            "$mark ${item.title}"
        }
        prefs.edit()
            .putBoolean(KEY_DARK_MODE, useDark)
            .putString(KEY_THEME_MODE, state.settings.themeMode.name)
            .putString(KEY_PALETTE, state.settings.palette.name)
            .putString(KEY_GLOBAL_CONFIG_JSON, encodeStyle(effectiveConfig, state.settings.palette, state.settings.themeMode))
            .putInt(KEY_FOCUS_MINUTES, state.focusMinutes)
            .putInt(KEY_FOCUS_GOAL, state.focusGoalMinutes)
            .putInt(KEY_STEPS_COUNT, state.effectiveStepsCount)
            .putInt(KEY_STEPS_GOAL, state.stepsGoal)
            .putBoolean(KEY_STEPS_HEALTH_SYNCED, state.healthStepsSnapshot.isSyncedFromHealthConnect)
            .putBoolean(KEY_USE_FAHRENHEIT, state.useFahrenheit)
            .putBoolean(KEY_MEDIA_PLAYING, state.isMediaPlaying)
            .putInt(KEY_MEDIA_INDEX, state.currentTrackIndex.coerceIn(0, sampleTracks.lastIndex))
            .putInt(KEY_HABITS_DONE, done)
            .putInt(KEY_HABITS_TOTAL, total)
            .putString(KEY_HABITS_SUMMARY, summary)
            .apply()

        refreshAllWidgets(context)
    }

    fun saveGlobalStyle(
        context: Context,
        config: WidgetConfig,
        palette: ColorPalette,
        themeMode: ThemeMode,
    ) {
        val isSystemDark = isSystemNight(context)
        val useDark = resolveIsDark(themeMode, isSystemDark)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DARK_MODE, useDark)
            .putString(KEY_THEME_MODE, themeMode.name)
            .putString(KEY_PALETTE, palette.name)
            .putString(KEY_GLOBAL_CONFIG_JSON, encodeStyle(config, palette, themeMode))
            .apply()
        refreshAllWidgets(context)
    }

    fun saveWidgetOverride(
        context: Context,
        appWidgetId: Int,
        config: WidgetConfig,
        palette: ColorPalette,
        themeMode: ThemeMode,
    ) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_WIDGET_OVERRIDE_PREFIX + appWidgetId, encodeStyle(config, palette, themeMode))
            .apply()
        refreshSingleWidget(context, appWidgetId)
    }

    fun clearWidgetOverride(context: Context, appWidgetId: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_WIDGET_OVERRIDE_PREFIX + appWidgetId)
            .apply()
        refreshSingleWidget(context, appWidgetId)
    }

    fun clearAllWidgetOverrides(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        prefs.all.keys.filter { it.startsWith(KEY_WIDGET_OVERRIDE_PREFIX) }.forEach { editor.remove(it) }
        editor.apply()
    }

    fun resolveStyleForWidget(context: Context, appWidgetId: Int): ResolvedWidgetStyle {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val isSystemDark = isSystemNight(context)
        val overrideJson = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            prefs.getString(KEY_WIDGET_OVERRIDE_PREFIX + appWidgetId, null)
        } else null

        if (!overrideJson.isNullOrBlank()) {
            val decoded = decodeStyle(overrideJson, isSystemDark)
            if (decoded != null) {
                return decoded.copy(isOverridden = true)
            }
        }

        val globalJson = prefs.getString(KEY_GLOBAL_CONFIG_JSON, null)
        if (!globalJson.isNullOrBlank()) {
            val decoded = decodeStyle(globalJson, isSystemDark)
            if (decoded != null) {
                return decoded.copy(isOverridden = false)
            }
        }

        val fallbackPalette = prefs.getString(KEY_PALETTE, null).toEnumOrDefault(ColorPalette.NOCTURNE_COBALT)
        val fallbackTheme = prefs.getString(KEY_THEME_MODE, null).toEnumOrDefault(ThemeMode.SYSTEM)
        val fallbackDark = prefs.getBoolean(KEY_DARK_MODE, isSystemDark)
        return ResolvedWidgetStyle(
            config = WidgetConfig(),
            palette = fallbackPalette,
            themeMode = fallbackTheme,
            isDark = fallbackDark,
            isOverridden = false,
        )
    }

    private fun encodeStyle(
        config: WidgetConfig,
        palette: ColorPalette,
        themeMode: ThemeMode,
    ): String = JSONObject().apply {
        put("cornerRadiusDp", config.cornerRadiusDp.toDouble())
        put("squircleSmoothing", config.squircleSmoothing.toDouble())
        put("surfaceStyle", config.surfaceStyle.name)
        put("glassOpacity", config.glassOpacity.toDouble())
        put("useAccentBorder", config.useAccentBorder)
        put("blurEnabled", config.blurEnabled)
        put("blurStrength", config.blurStrength.toDouble())
        put("backdrop", config.backdrop.name)
        put("palette", palette.name)
        put("themeMode", themeMode.name)
    }.toString()

    private fun decodeStyle(raw: String, isSystemDark: Boolean): ResolvedWidgetStyle? = runCatching {
        val obj = JSONObject(raw)
        val themeMode = obj.optString("themeMode").toEnumOrDefault(ThemeMode.SYSTEM)
        val palette = obj.optString("palette").toEnumOrDefault(ColorPalette.NOCTURNE_COBALT)
        val config = WidgetConfig(
            cornerRadiusDp = obj.optDouble("cornerRadiusDp", 28.0).toFloat().coerceIn(10f, 42f),
            squircleSmoothing = obj.optDouble("squircleSmoothing", 0.68).toFloat().coerceIn(0f, 1f),
            surfaceStyle = obj.optString("surfaceStyle").toEnumOrDefault(WidgetSurfaceStyle.FROSTED_GLASS),
            glassOpacity = obj.optDouble("glassOpacity", 0.78).toFloat().coerceIn(0.35f, 1f),
            useAccentBorder = obj.optBoolean("useAccentBorder", false),
            blurEnabled = obj.optBoolean("blurEnabled", true),
            blurStrength = obj.optDouble("blurStrength", 0.28).toFloat().coerceIn(0f, 1f),
            backdrop = obj.optString("backdrop").toEnumOrDefault(WidgetBackdrop.AURORA),
        )
        ResolvedWidgetStyle(
            config = config,
            palette = palette,
            themeMode = themeMode,
            isDark = resolveIsDark(themeMode, isSystemDark),
            isOverridden = false,
        )
    }.getOrNull()

    private fun resolveIsDark(mode: ThemeMode, isSystemDark: Boolean): Boolean = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemDark
    }

    private fun isSystemNight(context: Context): Boolean =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

    fun hasSyncedData(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).contains(KEY_FOCUS_MINUTES)

    fun isDark(context: Context): Boolean =
        resolveStyleForWidget(context, AppWidgetManager.INVALID_APPWIDGET_ID).isDark

    fun accentColor(context: Context): Int =
        resolveStyleForWidget(context, AppWidgetManager.INVALID_APPWIDGET_ID).palette.previewHex.toInt()

    fun focusMinutes(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_FOCUS_MINUTES, 35)

    fun focusGoal(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_FOCUS_GOAL, 60)

    fun setFocusMinutes(context: Context, minutes: Int) {
        val goal = focusGoal(context)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_FOCUS_MINUTES, minutes.coerceIn(0, goal))
            .apply()
    }

    fun stepsCount(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_STEPS_COUNT, 6420)

    fun stepsGoal(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_STEPS_GOAL, 10000)

    fun isHealthStepsSynced(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_STEPS_HEALTH_SYNCED, false)

    fun setStepsCount(context: Context, steps: Int, syncedFromHealth: Boolean = false) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_STEPS_COUNT, steps.coerceAtLeast(0))
            .putBoolean(KEY_STEPS_HEALTH_SYNCED, syncedFromHealth)
            .apply()
    }

    fun useFahrenheit(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_USE_FAHRENHEIT, false)

    fun toggleFahrenheit(context: Context): Boolean {
        val next = !useFahrenheit(context)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_USE_FAHRENHEIT, next)
            .apply()
        return next
    }

    fun isMediaPlaying(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_MEDIA_PLAYING, false)

    fun toggleMediaPlaying(context: Context): Boolean {
        val next = !isMediaPlaying(context)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_MEDIA_PLAYING, next)
            .apply()
        return next
    }

    fun mediaTrackIndex(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_MEDIA_INDEX, 0)
            .coerceIn(0, sampleTracks.lastIndex)

    fun advanceMediaTrack(context: Context): Int {
        val next = (mediaTrackIndex(context) + 1) % sampleTracks.size
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_MEDIA_INDEX, next)
            .apply()
        return next
    }

    fun habitsDone(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_HABITS_DONE, 2)

    fun habitsTotal(context: Context): Int =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_HABITS_TOTAL, 4)

    fun habitsSummary(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(
                KEY_HABITS_SUMMARY,
                "✓ Morning sunlight walk\n✓ Deep work block (90m)\n○ Hydration check (2L)",
            ) ?: ""

    fun saveWeatherCache(context: Context, weather: com.example.data.LiveWeatherState) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_WEATHER_TEMP_C, weather.tempCelsius)
            .putInt(KEY_WEATHER_HIGH_C, weather.highCelsius)
            .putInt(KEY_WEATHER_LOW_C, weather.lowCelsius)
            .putString(KEY_WEATHER_CONDITION, weather.conditionLabel)
            .putString(KEY_WEATHER_LOCATION, weather.locationName)
            .putString(KEY_WEATHER_SUNRISE, weather.sunriseTime)
            .putString(KEY_WEATHER_SUNSET, weather.sunsetTime)
            .putString(KEY_WEATHER_DAYLIGHT, weather.daylightDuration)
            .putInt(KEY_WEATHER_AQI, weather.aqiScore)
            .putString(KEY_WEATHER_AQI_LABEL, weather.aqiLabel)
            .putString(KEY_WEATHER_PM25, weather.pm25)
            .putInt(KEY_WEATHER_HUM, weather.humidityPct)
            .putString(KEY_WEATHER_UV, weather.uvIndex)
            .putBoolean(KEY_WEATHER_LIVE, weather.isLiveData)
            .apply()
        refreshAllWidgets(context)
    }

    fun readCachedWeather(context: Context, hasLocationPermission: Boolean = false): com.example.data.LiveWeatherState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return com.example.data.LiveWeatherState(
            tempCelsius = prefs.getInt(KEY_WEATHER_TEMP_C, 19),
            highCelsius = prefs.getInt(KEY_WEATHER_HIGH_C, 22),
            lowCelsius = prefs.getInt(KEY_WEATHER_LOW_C, 12),
            conditionLabel = prefs.getString(KEY_WEATHER_CONDITION, "Partly Clear") ?: "Partly Clear",
            locationName = prefs.getString(KEY_WEATHER_LOCATION, "Local Weather") ?: "Local Weather",
            sunriseTime = prefs.getString(KEY_WEATHER_SUNRISE, "06:32") ?: "06:32",
            sunsetTime = prefs.getString(KEY_WEATHER_SUNSET, "18:36") ?: "18:36",
            daylightDuration = prefs.getString(KEY_WEATHER_DAYLIGHT, "12H 04M") ?: "12H 04M",
            aqiScore = prefs.getInt(KEY_WEATHER_AQI, 28),
            aqiLabel = prefs.getString(KEY_WEATHER_AQI_LABEL, "GOOD") ?: "GOOD",
            pm25 = prefs.getString(KEY_WEATHER_PM25, "6.2") ?: "6.2",
            humidityPct = prefs.getInt(KEY_WEATHER_HUM, 48),
            uvIndex = prefs.getString(KEY_WEATHER_UV, "3 Low") ?: "3 Low",
            isLiveData = prefs.getBoolean(KEY_WEATHER_LIVE, false),
            hasLocationPermission = hasLocationPermission,
        )
    }

    fun refreshSingleWidget(context: Context, appWidgetId: Int) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val manager = AppWidgetManager.getInstance(context) ?: return
        val info = runCatching { manager.getAppWidgetInfo(appWidgetId) }.getOrNull() ?: return
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).apply {
            component = info.provider
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(appWidgetId))
        }
        runCatching { context.sendBroadcast(intent) }
    }

    fun refreshAllWidgets(context: Context) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        allProviderClasses().forEach { cls ->
            val ids = runCatching { manager.getAppWidgetIds(ComponentName(context, cls)) }.getOrNull() ?: intArrayOf()
            if (ids.isNotEmpty()) {
                val intent = Intent(context, cls).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                runCatching { context.sendBroadcast(intent) }
            }
        }
    }

    fun kindForProviderClass(className: String?): WidgetKind = when (className) {
        FocusHomeWidgetProvider::class.java.name -> WidgetKind.STEPS
        CalendarHomeWidgetProvider::class.java.name -> WidgetKind.CALENDAR
        WeatherHomeWidgetProvider::class.java.name -> WidgetKind.ATMOSPHERE
        HabitsHomeWidgetProvider::class.java.name -> WidgetKind.HABITS
        MediaHomeWidgetProvider::class.java.name -> WidgetKind.SOUNDSCAPE
        else -> WidgetKind.CHRONOMETER
    }

    fun providerFor(kind: WidgetKind): Class<*> = when (kind) {
        WidgetKind.CHRONOMETER -> ClockHomeWidgetProvider::class.java
        WidgetKind.STEPS -> FocusHomeWidgetProvider::class.java
        WidgetKind.CALENDAR -> CalendarHomeWidgetProvider::class.java
        WidgetKind.ATMOSPHERE -> WeatherHomeWidgetProvider::class.java
        WidgetKind.HABITS -> HabitsHomeWidgetProvider::class.java
        WidgetKind.SOUNDSCAPE -> MediaHomeWidgetProvider::class.java
    }

    /**
     * Triggers Android's native "Add to Home Screen" pin prompt (Android 8.0+).
     */
    fun pinWidgetToHomeScreen(context: Context, kind: WidgetKind): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return runCatching {
            val manager = AppWidgetManager.getInstance(context) ?: return false
            if (!manager.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, providerFor(kind))
            manager.requestPinAppWidget(provider, null, null)
        }.getOrDefault(false)
    }

    private inline fun <reified T : Enum<T>> String?.toEnumOrDefault(default: T): T {
        if (this == null) return default
        return enumValues<T>().firstOrNull { it.name == this } ?: default
    }
}
