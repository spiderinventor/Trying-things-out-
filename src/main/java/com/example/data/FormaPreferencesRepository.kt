package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ColorPalette
import com.example.model.FormaSettings
import com.example.model.NavLabelMode
import com.example.model.SquircleMotionStyle
import com.example.model.ThemeMode
import com.example.model.WidgetConfig
import com.example.model.WidgetPreset
import com.example.model.WidgetSurfaceStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private val Context.formaDataStore: DataStore<Preferences> by preferencesDataStore(name = "forma_prefs")

class FormaPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PALETTE = stringPreferencesKey("palette")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val PROGRESSIVE_BLUR = booleanPreferencesKey("progressive_blur")
        val BLUR_INTENSITY = floatPreferencesKey("blur_intensity")
        val SQUIRCLE_MOTION = stringPreferencesKey("squircle_motion")
        val INDICATOR_SMOOTHING = floatPreferencesKey("indicator_smoothing")
        val NAV_LABEL_MODE = stringPreferencesKey("nav_label_mode")
        val HAPTICS = booleanPreferencesKey("haptics")
        val ACTIVE_CORNER_RADIUS = floatPreferencesKey("active_corner_radius")
        val ACTIVE_SMOOTHING = floatPreferencesKey("active_smoothing")
        val ACTIVE_SURFACE_STYLE = stringPreferencesKey("active_surface_style")
        val ACTIVE_GLASS_OPACITY = floatPreferencesKey("active_glass_opacity")
        val ACTIVE_ACCENT_BORDER = booleanPreferencesKey("active_accent_border")
        val ACTIVE_WIDGET_BLUR_ENABLED = booleanPreferencesKey("active_widget_blur_enabled")
        val ACTIVE_WIDGET_BLUR_STRENGTH = floatPreferencesKey("active_widget_blur_strength")
        val ACTIVE_WIDGET_BACKDROP = stringPreferencesKey("active_widget_backdrop")
        val SAVED_PRESETS_JSON = stringPreferencesKey("saved_presets_json")
    }

    val settingsFlow: Flow<FormaSettings> = context.formaDataStore.data
        .catch { err ->
            if (err is IOException) emit(emptyPreferences()) else throw err
        }
        .map { prefs ->
            FormaSettings(
                themeMode = prefs[Keys.THEME_MODE].toEnumOrDefault(ThemeMode.SYSTEM),
                palette = prefs[Keys.PALETTE].toEnumOrDefault(ColorPalette.NOCTURNE_COBALT),
                useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: true,
                progressiveBlurEnabled = prefs[Keys.PROGRESSIVE_BLUR] ?: true,
                blurIntensity = (prefs[Keys.BLUR_INTENSITY] ?: 0.28f).coerceIn(0f, 1f),
                squircleMotion = prefs[Keys.SQUIRCLE_MOTION].toEnumOrDefault(SquircleMotionStyle.SNAPPY),
                indicatorSmoothing = (prefs[Keys.INDICATOR_SMOOTHING] ?: 0.74f).coerceIn(0.2f, 1f),
                navLabelMode = prefs[Keys.NAV_LABEL_MODE].toEnumOrDefault(NavLabelMode.ACTIVE_ONLY),
                hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
                activeWidgetConfig = WidgetConfig(
                    cornerRadiusDp = (prefs[Keys.ACTIVE_CORNER_RADIUS] ?: 28f).coerceIn(10f, 42f),
                    squircleSmoothing = (prefs[Keys.ACTIVE_SMOOTHING] ?: 0.68f).coerceIn(0f, 1f),
                    surfaceStyle = prefs[Keys.ACTIVE_SURFACE_STYLE].toEnumOrDefault(WidgetSurfaceStyle.FROSTED_GLASS),
                    glassOpacity = (prefs[Keys.ACTIVE_GLASS_OPACITY] ?: 0.78f).coerceIn(0.35f, 1f),
                    useAccentBorder = prefs[Keys.ACTIVE_ACCENT_BORDER] ?: false,
                    blurEnabled = prefs[Keys.ACTIVE_WIDGET_BLUR_ENABLED] ?: true,
                    blurStrength = (prefs[Keys.ACTIVE_WIDGET_BLUR_STRENGTH] ?: 0.28f).coerceIn(0f, 1f),
                    backdrop = prefs[Keys.ACTIVE_WIDGET_BACKDROP].toEnumOrDefault(com.example.model.WidgetBackdrop.AURORA),
                ),
            )
        }

    val savedPresetsFlow: Flow<List<WidgetPreset>> = context.formaDataStore.data
        .catch { err ->
            if (err is IOException) emit(emptyPreferences()) else throw err
        }
        .map { prefs ->
            decodePresets(prefs[Keys.SAVED_PRESETS_JSON])
        }

    suspend fun updateSettings(settings: FormaSettings) {
        context.formaDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = settings.themeMode.name
            prefs[Keys.PALETTE] = settings.palette.name
            prefs[Keys.USE_DYNAMIC_COLOR] = settings.useDynamicColor
            prefs[Keys.PROGRESSIVE_BLUR] = settings.progressiveBlurEnabled
            prefs[Keys.BLUR_INTENSITY] = settings.blurIntensity
            prefs[Keys.SQUIRCLE_MOTION] = settings.squircleMotion.name
            prefs[Keys.INDICATOR_SMOOTHING] = settings.indicatorSmoothing
            prefs[Keys.NAV_LABEL_MODE] = settings.navLabelMode.name
            prefs[Keys.HAPTICS] = settings.hapticsEnabled
            prefs[Keys.ACTIVE_CORNER_RADIUS] = settings.activeWidgetConfig.cornerRadiusDp
            prefs[Keys.ACTIVE_SMOOTHING] = settings.activeWidgetConfig.squircleSmoothing
            prefs[Keys.ACTIVE_SURFACE_STYLE] = settings.activeWidgetConfig.surfaceStyle.name
            prefs[Keys.ACTIVE_GLASS_OPACITY] = settings.activeWidgetConfig.glassOpacity
            prefs[Keys.ACTIVE_ACCENT_BORDER] = settings.activeWidgetConfig.useAccentBorder
            prefs[Keys.ACTIVE_WIDGET_BLUR_ENABLED] = settings.activeWidgetConfig.blurEnabled
            prefs[Keys.ACTIVE_WIDGET_BLUR_STRENGTH] = settings.activeWidgetConfig.blurStrength
            prefs[Keys.ACTIVE_WIDGET_BACKDROP] = settings.activeWidgetConfig.backdrop.name
        }
    }

    suspend fun savePresets(presets: List<WidgetPreset>) {
        context.formaDataStore.edit { prefs ->
            prefs[Keys.SAVED_PRESETS_JSON] = encodePresets(presets)
        }
    }

    suspend fun resetAll() {
        context.formaDataStore.edit { it.clear() }
    }

    private fun encodePresets(presets: List<WidgetPreset>): String {
        val array = JSONArray()
        presets.forEach { preset ->
            val obj = JSONObject()
            obj.put("id", preset.id)
            obj.put("name", preset.name)
            obj.put("category", preset.category)
            obj.put("description", preset.description)
            obj.put("palette", preset.preferredPalette.name)
            obj.put("cornerRadiusDp", preset.config.cornerRadiusDp.toDouble())
            obj.put("squircleSmoothing", preset.config.squircleSmoothing.toDouble())
            obj.put("surfaceStyle", preset.config.surfaceStyle.name)
            obj.put("glassOpacity", preset.config.glassOpacity.toDouble())
            obj.put("useAccentBorder", preset.config.useAccentBorder)
            obj.put("blurEnabled", preset.config.blurEnabled)
            obj.put("blurStrength", preset.config.blurStrength.toDouble())
            obj.put("backdrop", preset.config.backdrop.name)
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodePresets(raw: String?): List<WidgetPreset> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        WidgetPreset(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            category = obj.optString("category", "Custom"),
                            description = obj.optString("description", "Custom widget style"),
                            preferredPalette = obj.optString("palette")
                                .toEnumOrDefault(ColorPalette.NOCTURNE_COBALT),
                            isUserCreated = true,
                            config = WidgetConfig(
                                cornerRadiusDp = obj.optDouble("cornerRadiusDp", 28.0).toFloat(),
                                squircleSmoothing = obj.optDouble("squircleSmoothing", 0.68).toFloat(),
                                surfaceStyle = obj.optString("surfaceStyle")
                                    .toEnumOrDefault(WidgetSurfaceStyle.FROSTED_GLASS),
                                glassOpacity = obj.optDouble("glassOpacity", 0.78).toFloat().coerceIn(0.35f, 1f),
                                useAccentBorder = obj.optBoolean("useAccentBorder", false),
                                blurEnabled = obj.optBoolean("blurEnabled", true),
                                blurStrength = obj.optDouble("blurStrength", 0.28).toFloat().coerceIn(0f, 1f),
                                backdrop = obj.optString("backdrop")
                                    .toEnumOrDefault(com.example.model.WidgetBackdrop.AURORA),
                            ),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private inline fun <reified T : Enum<T>> String?.toEnumOrDefault(default: T): T {
        if (this == null) return default
        return enumValues<T>().firstOrNull { it.name == this } ?: default
    }
}
