package com.example.viewmodel

import android.app.Application
import android.content.res.Configuration
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FormaPreferencesRepository
import com.example.widget.WidgetSyncStore
import com.example.model.ColorPalette
import com.example.model.FormaSettings
import com.example.model.FormaUiState
import com.example.model.NavLabelMode
import com.example.model.SquircleMotionStyle
import com.example.model.ThemeMode
import com.example.model.WidgetConfig
import com.example.model.WidgetKind
import com.example.model.WidgetPreset
import com.example.model.WidgetSurfaceStyle
import com.example.model.sampleTracks
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class FormaViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FormaPreferencesRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(FormaUiState())
    val uiState: StateFlow<FormaUiState> = _uiState.asStateFlow()

    init {
        if (WidgetSyncStore.hasSyncedData(application)) {
            pullStateFromWidgets()
        }
        viewModelScope.launch {
            repository.settingsFlow.collect { loaded ->
                _uiState.update { state ->
                    state.copy(
                        settings = loaded,
                        studioDraftConfig = loaded.activeWidgetConfig,
                    )
                }
                syncWidgets()
            }
        }
        viewModelScope.launch {
            repository.savedPresetsFlow.collect { presets ->
                _uiState.update { it.copy(savedPresets = presets) }
            }
        }
    }

    fun pullStateFromWidgets() {
        val app = getApplication<Application>()
        if (!WidgetSyncStore.hasSyncedData(app)) return
        _uiState.update { state ->
            state.copy(
                focusMinutes = WidgetSyncStore.focusMinutes(app).coerceIn(0, state.focusGoalMinutes),
                useFahrenheit = WidgetSyncStore.useFahrenheit(app),
                isMediaPlaying = WidgetSyncStore.isMediaPlaying(app),
                currentTrackIndex = WidgetSyncStore.mediaTrackIndex(app),
            )
        }
    }

    private fun syncWidgets(configOverride: WidgetConfig? = null) {
        val app = getApplication<Application>()
        val isDark = (app.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        WidgetSyncStore.syncState(app, _uiState.value, isDark, configOverride = configOverride)
    }

    private fun persistSettings(transform: (FormaSettings) -> FormaSettings) {
        val next = transform(_uiState.value.settings)
        _uiState.update { it.copy(settings = next) }
        syncWidgets()
        viewModelScope.launch {
            repository.updateSettings(next)
        }
    }

    /**
     * Commits the current Studio draft customization (blur, aurora, backdrop, squircle, opacity, border)
     * as the active style before triggering Android's home screen pin prompt so the placed widget
     * always matches what the user just customized.
     */
    fun pinWidgetToHome(kind: WidgetKind) {
        val app = getApplication<Application>()
        val draft = _uiState.value.studioDraftConfig
        persistSettings { it.copy(activeWidgetConfig = draft) }
        syncWidgets(configOverride = draft)
        val requested = WidgetSyncStore.pinWidgetToHomeScreen(app, kind)
        showStatus(
            if (requested) {
                "Pinning ${kind.label} (${draft.surfaceStyle.label} · ${draft.backdrop.label})"
            } else {
                "Long-press home screen → Widgets → Custom Y Widgets"
            },
        )
    }

    fun setThemeMode(mode: ThemeMode) = persistSettings { it.copy(themeMode = mode) }

    fun setPalette(palette: ColorPalette) = persistSettings {
        it.copy(palette = palette, useDynamicColor = false)
    }

    fun setUseDynamicColor(enabled: Boolean) = persistSettings {
        it.copy(useDynamicColor = enabled)
    }

    fun setProgressiveBlurEnabled(enabled: Boolean) = persistSettings {
        it.copy(progressiveBlurEnabled = enabled)
    }

    fun setBlurIntensity(value: Float) = persistSettings {
        it.copy(blurIntensity = value.coerceIn(0f, 1f))
    }

    fun setSquircleMotion(style: SquircleMotionStyle) = persistSettings {
        it.copy(squircleMotion = style)
    }

    fun setIndicatorSmoothing(value: Float) = persistSettings {
        it.copy(indicatorSmoothing = value.coerceIn(0.2f, 1f))
    }

    fun setNavLabelMode(mode: NavLabelMode) = persistSettings {
        it.copy(navLabelMode = mode)
    }

    fun setHapticsEnabled(enabled: Boolean) = persistSettings {
        it.copy(hapticsEnabled = enabled)
    }

    // Studio Draft Controls
    fun selectStudioKind(kind: WidgetKind) {
        _uiState.update { it.copy(selectedStudioKind = kind) }
    }

    fun updateDraftCornerRadius(radiusDp: Float) {
        _uiState.update {
            it.copy(studioDraftConfig = it.studioDraftConfig.copy(cornerRadiusDp = radiusDp.coerceIn(10f, 42f)))
        }
    }

    fun updateDraftSmoothing(smoothing: Float) {
        _uiState.update {
            it.copy(studioDraftConfig = it.studioDraftConfig.copy(squircleSmoothing = smoothing.coerceIn(0f, 1f)))
        }
    }

    fun updateDraftSurfaceStyle(style: WidgetSurfaceStyle) {
        _uiState.update {
            it.copy(studioDraftConfig = it.studioDraftConfig.copy(surfaceStyle = style))
        }
    }

    fun updateDraftGlassOpacity(opacity: Float) {
        _uiState.update {
            it.copy(studioDraftConfig = it.studioDraftConfig.copy(glassOpacity = opacity.coerceIn(0.35f, 1f)))
        }
    }

    fun updateDraftAccentBorder(enabled: Boolean) {
        _uiState.update {
            it.copy(studioDraftConfig = it.studioDraftConfig.copy(useAccentBorder = enabled))
        }
    }

    fun updateDraftWidgetBlurEnabled(enabled: Boolean) {
        _uiState.update {
            it.copy(studioDraftConfig = it.studioDraftConfig.copy(blurEnabled = enabled))
        }
    }

    fun updateDraftWidgetBlurStrength(strength: Float) {
        _uiState.update {
            it.copy(studioDraftConfig = it.studioDraftConfig.copy(blurStrength = strength.coerceIn(0f, 1f)))
        }
    }

    fun updateDraftBackdrop(backdrop: com.example.model.WidgetBackdrop) {
        _uiState.update {
            it.copy(studioDraftConfig = it.studioDraftConfig.copy(backdrop = backdrop))
        }
    }

    fun setActiveWidgetBlurEnabled(enabled: Boolean) {
        _uiState.update {
            it.copy(studioDraftConfig = it.studioDraftConfig.copy(blurEnabled = enabled))
        }
        persistSettings {
            it.copy(activeWidgetConfig = it.activeWidgetConfig.copy(blurEnabled = enabled))
        }
    }

    fun setActiveWidgetBlurStrength(strength: Float) {
        val clamped = strength.coerceIn(0f, 1f)
        _uiState.update {
            it.copy(studioDraftConfig = it.studioDraftConfig.copy(blurStrength = clamped))
        }
        persistSettings {
            it.copy(activeWidgetConfig = it.activeWidgetConfig.copy(blurStrength = clamped))
        }
    }

    fun applyDraftToGallery() {
        val draft = _uiState.value.studioDraftConfig
        persistSettings { it.copy(activeWidgetConfig = draft) }
        showStatus("Applied ${draft.surfaceStyle.label} · ${draft.backdrop.label} to widgets")
    }

    fun forceSyncAllHomeWidgets() {
        val app = getApplication<Application>()
        val draft = _uiState.value.settings.activeWidgetConfig
        WidgetSyncStore.clearAllWidgetOverrides(app)
        syncWidgets(configOverride = draft)
        showStatus("Synced all home screen widgets")
    }

    fun saveDraftAsPreset() {
        val state = _uiState.value
        val draft = state.studioDraftConfig
        val index = state.savedPresets.size + 1
        val newPreset = WidgetPreset(
            id = "user_${UUID.randomUUID().toString().take(8)}",
            name = "${draft.surfaceStyle.label} #$index",
            category = "Custom",
            description = "${draft.cornerRadiusDp.toInt()}dp radius · ${(draft.squircleSmoothing * 100).toInt()}% squircle",
            config = draft,
            preferredPalette = state.settings.palette,
            isUserCreated = true,
        )
        val updated = listOf(newPreset) + state.savedPresets
        _uiState.update {
            it.copy(
                savedPresets = updated,
                settings = it.settings.copy(activeWidgetConfig = draft),
                statusMessage = "Saved \"${newPreset.name}\"",
            )
        }
        viewModelScope.launch {
            repository.savePresets(updated)
            repository.updateSettings(_uiState.value.settings)
        }
    }

    fun applyPreset(preset: WidgetPreset) {
        _uiState.update {
            it.copy(
                studioDraftConfig = preset.config,
                statusMessage = "Applied \"${preset.name}\"",
            )
        }
        persistSettings {
            it.copy(
                activeWidgetConfig = preset.config,
                palette = preset.preferredPalette,
            )
        }
    }

    fun duplicatePreset(preset: WidgetPreset) {
        val copy = preset.copy(
            id = "user_${UUID.randomUUID().toString().take(8)}",
            name = "${preset.name} Copy",
            isUserCreated = true,
        )
        val updated = listOf(copy) + _uiState.value.savedPresets
        _uiState.update { it.copy(savedPresets = updated, statusMessage = "Duplicated preset") }
        viewModelScope.launch {
            repository.savePresets(updated)
        }
    }

    fun deletePreset(presetId: String) {
        val updated = _uiState.value.savedPresets.filterNot { it.id == presetId }
        _uiState.update { it.copy(savedPresets = updated, statusMessage = "Removed preset") }
        viewModelScope.launch {
            repository.savePresets(updated)
        }
    }

    fun setLibraryCategory(category: String) {
        _uiState.update { it.copy(selectedLibraryCategory = category) }
    }

    // Live interactive widget actions
    fun toggleClockMode() {
        _uiState.update { it.copy(isAnalogClock = !it.isAnalogClock) }
    }

    fun toggleTempUnit() {
        _uiState.update { it.copy(useFahrenheit = !it.useFahrenheit) }
        syncWidgets()
    }

    fun toggleMediaPlayback() {
        _uiState.update { it.copy(isMediaPlaying = !it.isMediaPlaying) }
        syncWidgets()
    }

    fun nextTrack() {
        _uiState.update {
            it.copy(currentTrackIndex = (it.currentTrackIndex + 1) % sampleTracks.size)
        }
        syncWidgets()
    }

    fun previousTrack() {
        _uiState.update {
            it.copy(currentTrackIndex = (it.currentTrackIndex - 1 + sampleTracks.size) % sampleTracks.size)
        }
        syncWidgets()
    }

    fun addFocusMinutes(delta: Int) {
        _uiState.update { state ->
            val next = if (delta == 0) 0 else (state.focusMinutes + delta).coerceIn(0, state.focusGoalMinutes)
            state.copy(focusMinutes = next)
        }
        syncWidgets()
    }

    fun toggleHabit(habitId: String) {
        _uiState.update { state ->
            state.copy(
                habits = state.habits.map { item ->
                    if (item.id == habitId) {
                        val nextCompleted = !item.completed
                        item.copy(
                            completed = nextCompleted,
                            streak = if (nextCompleted) item.streak + 1 else (item.streak - 1).coerceAtLeast(0),
                        )
                    } else item
                },
            )
        }
        syncWidgets()
    }

    fun resetDefaults() {
        val defaultSettings = FormaSettings()
        _uiState.update {
            it.copy(
                settings = defaultSettings,
                studioDraftConfig = WidgetConfig(),
                statusMessage = "Studio defaults restored",
            )
        }
        syncWidgets(configOverride = WidgetConfig())
        viewModelScope.launch {
            repository.updateSettings(defaultSettings)
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun showStatus(msg: String) {
        _uiState.update { it.copy(statusMessage = msg) }
    }
}
