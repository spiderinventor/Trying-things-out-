package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FormaPreferencesRepository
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
        viewModelScope.launch {
            repository.settingsFlow.collect { loaded ->
                _uiState.update { state ->
                    state.copy(
                        settings = loaded,
                        studioDraftConfig = loaded.activeWidgetConfig,
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.savedPresetsFlow.collect { presets ->
                _uiState.update { it.copy(savedPresets = presets) }
            }
        }
    }

    private fun persistSettings(transform: (FormaSettings) -> FormaSettings) {
        val next = transform(_uiState.value.settings)
        _uiState.update { it.copy(settings = next) }
        viewModelScope.launch {
            repository.updateSettings(next)
        }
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
        showStatus("Applied to all widgets")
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
    }

    fun toggleMediaPlayback() {
        _uiState.update { it.copy(isMediaPlaying = !it.isMediaPlaying) }
    }

    fun nextTrack() {
        _uiState.update {
            it.copy(currentTrackIndex = (it.currentTrackIndex + 1) % sampleTracks.size)
        }
    }

    fun previousTrack() {
        _uiState.update {
            it.copy(currentTrackIndex = (it.currentTrackIndex - 1 + sampleTracks.size) % sampleTracks.size)
        }
    }

    fun addFocusMinutes(delta: Int) {
        _uiState.update { state ->
            val next = if (delta == 0) 0 else (state.focusMinutes + delta).coerceIn(0, state.focusGoalMinutes)
            state.copy(focusMinutes = next)
        }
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
