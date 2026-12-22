package com.example.viewmodel

import android.app.Application
import android.content.res.Configuration
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountSummary
import com.example.data.CloudAccountRepository
import com.example.data.FormaPreferencesRepository
import com.example.data.HealthConnectAvailability
import com.example.data.HealthConnectStepsManager
import com.example.data.LiveMediaBridge
import com.example.data.LiveWeatherFetcher
import com.example.widget.WidgetSyncStore
import com.example.model.ColorPalette
import com.example.model.DayProgressMode
import com.example.model.EditorTab
import com.example.model.FormaSettings
import com.example.model.FormaUiState
import com.example.model.NavLabelMode
import com.example.model.SquircleMotionStyle
import com.example.model.ThemeMode
import com.example.model.WidgetBackdrop
import com.example.model.WidgetConfig
import com.example.model.WidgetKind
import com.example.model.WidgetPreset
import com.example.model.WidgetSurfaceStyle
import com.example.model.dailyQuotes
import com.example.model.sampleTracks
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class FormaViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = FormaPreferencesRepository(application.applicationContext)
    private val firebaseAvailable: Boolean = runCatching {
        FirebaseApp.getApps(application).isNotEmpty() || FirebaseApp.initializeApp(application) != null
    }.getOrDefault(false)
    private val cloudRepo: CloudAccountRepository? by lazy {
        if (firebaseAvailable) runCatching { CloudAccountRepository(application.applicationContext) }.getOrNull() else null
    }

    private val _uiState = MutableStateFlow(
        FormaUiState(
            liveWeather = WidgetSyncStore.readCachedWeather(
                application,
                LiveWeatherFetcher.hasCoarseLocationPermission(application),
            ),
        ),
    )
    val uiState: StateFlow<FormaUiState> = _uiState.asStateFlow()

    private var lastSyncedSettings: FormaSettings? = null
    private val undoStack = ArrayDeque<WidgetConfig>()
    private val redoStack = ArrayDeque<WidgetConfig>()
    private val maxHistory = 15
    private var cloudSyncJob: Job? = null
    private var weatherJob: Job? = null
    private var healthStepsJob: Job? = null
    private var lastWeatherFetchMs: Long = 0L

    private val authStateListener = FirebaseAuth.AuthStateListener { auth ->
        val user = auth.currentUser
        if (user == null) {
            cloudSyncJob?.cancel()
            cloudSyncJob = null
            _uiState.update {
                it.copy(account = AccountSummary(), isAuthBusy = false)
            }
        } else {
            val summary = AccountSummary(
                uid = user.uid,
                displayName = user.displayName.orEmpty(),
                email = user.email.orEmpty(),
                photoUrl = user.photoUrl?.toString(),
                isSignedIn = true,
            )
            _uiState.update {
                it.copy(account = summary, isAuthBusy = false, authError = null)
            }
            startCloudPresetSync(user.uid)
        }
    }

    init {
        if (WidgetSyncStore.hasSyncedData(application)) {
            pullStateFromWidgets()
        }
        viewModelScope.launch {
            repository.settingsFlow.collect { loaded ->
                val changed = lastSyncedSettings != loaded
                _uiState.update { state ->
                    state.copy(
                        settings = loaded,
                        studioDraftConfig = loaded.activeWidgetConfig,
                    )
                }
                if (changed) {
                    lastSyncedSettings = loaded
                    syncWidgets()
                }
            }
        }
        viewModelScope.launch {
            repository.savedPresetsFlow.collect { presets ->
                _uiState.update { state ->
                    val merged = mergePresets(presets, state.savedPresets.filter { it.id.startsWith("cloud_") })
                    state.copy(savedPresets = merged)
                }
            }
        }
        viewModelScope.launch {
            LiveMediaBridge.externalMedia.collect { ext ->
                _uiState.update { state ->
                    state.copy(
                        externalMedia = ext,
                        isMediaPlaying = ext?.isPlaying ?: state.isMediaPlaying,
                    )
                }
                syncWidgets()
            }
        }
        if (firebaseAvailable) {
            runCatching { Firebase.auth.addAuthStateListener(authStateListener) }
        }
        refreshLiveWeather(force = false)
        refreshHealthSteps(force = false)
    }

    override fun onCleared() {
        cloudSyncJob?.cancel()
        weatherJob?.cancel()
        healthStepsJob?.cancel()
        if (firebaseAvailable) {
            runCatching { Firebase.auth.removeAuthStateListener(authStateListener) }
        }
        super.onCleared()
    }

    fun pullStateFromWidgets() {
        val app = getApplication<Application>()
        if (!WidgetSyncStore.hasSyncedData(app)) return
        val hasLocPerm = LiveWeatherFetcher.hasCoarseLocationPermission(app)
        val systemPlaying = LiveMediaBridge.isSystemMusicActive(app)
        _uiState.update { state ->
            state.copy(
                focusMinutes = WidgetSyncStore.focusMinutes(app).coerceIn(0, state.focusGoalMinutes),
                useFahrenheit = WidgetSyncStore.useFahrenheit(app),
                isMediaPlaying = state.externalMedia?.isPlaying ?: (WidgetSyncStore.isMediaPlaying(app) || systemPlaying),
                currentTrackIndex = WidgetSyncStore.mediaTrackIndex(app),
                liveWeather = state.liveWeather.copy(hasLocationPermission = hasLocPerm),
            )
        }
    }

    fun refreshLiveWeather(force: Boolean = true) {
        val app = getApplication<Application>()
        val hasPerm = LiveWeatherFetcher.hasCoarseLocationPermission(app)
        _uiState.update { it.copy(liveWeather = it.liveWeather.copy(hasLocationPermission = hasPerm)) }
        val now = System.currentTimeMillis()
        if (!force && now - lastWeatherFetchMs < 15 * 60_000L && _uiState.value.liveWeather.isLiveData) {
            return
        }
        lastWeatherFetchMs = now
        weatherJob?.cancel()
        weatherJob = viewModelScope.launch {
            val updated = LiveWeatherFetcher.fetchLiveWeather(app)
            _uiState.update { it.copy(liveWeather = updated) }
            if (force && updated.isLiveData) {
                showStatus("Updated weather · ${updated.locationName}")
            }
        }
    }

    fun refreshHealthSteps(force: Boolean = true) {
        val app = getApplication<Application>()
        healthStepsJob?.cancel()
        healthStepsJob = viewModelScope.launch {
            val snapshot = HealthConnectStepsManager.readTodayStepsSnapshot(app)
            _uiState.update { state ->
                state.copy(
                    healthStepsSnapshot = snapshot,
                    stepsCount = snapshot.todaySteps ?: state.stepsCount,
                    sensorStepsDelta = if (snapshot.isSyncedFromHealthConnect) 0 else state.sensorStepsDelta,
                )
            }
            if (snapshot.isSyncedFromHealthConnect) {
                syncWidgets()
            }
            if (force) {
                when {
                    snapshot.isSyncedFromHealthConnect && snapshot.todaySteps != null ->
                        showStatus("Synced ${snapshot.todaySteps} steps from Health Connect")
                    snapshot.availability == HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED ->
                        showStatus("Update or install Android Health Connect to sync steps")
                    snapshot.availability == HealthConnectAvailability.UNAVAILABLE ->
                        showStatus("Using device step sensor (Health Connect unavailable)")
                }
            }
        }
    }

    fun updateSensorStepsDelta(delta: Int) {
        val safeDelta = delta.coerceAtLeast(0)
        if (safeDelta != _uiState.value.sensorStepsDelta) {
            _uiState.update { it.copy(sensorStepsDelta = safeDelta) }
        }
    }

    fun setAuthBusy(busy: Boolean) {
        _uiState.update { it.copy(isAuthBusy = busy) }
    }

    fun setAuthError(error: String?) {
        _uiState.update { it.copy(authError = error, isAuthBusy = false) }
    }

    fun onSignedInFromUi() {
        val user = if (firebaseAvailable) runCatching { Firebase.auth.currentUser }.getOrNull() else null
        if (user != null) {
            _uiState.update {
                it.copy(
                    account = AccountSummary(
                        uid = user.uid,
                        displayName = user.displayName.orEmpty(),
                        email = user.email.orEmpty(),
                        photoUrl = user.photoUrl?.toString(),
                        isSignedIn = true,
                    ),
                    isAuthBusy = false,
                    authError = null,
                    statusMessage = "Connected as ${user.displayName ?: "Google User"}",
                )
            }
            startCloudPresetSync(user.uid)
        }
    }

    fun syncPresetsToCloudNow() {
        val repo = cloudRepo ?: return
        val uid = if (firebaseAvailable) runCatching { Firebase.auth.currentUser?.uid }.getOrNull() else null
        if (uid.isNullOrBlank()) return
        viewModelScope.launch {
            repo.ensureUserProfile()
            val local = _uiState.value.savedPresets
            local.forEach { preset ->
                repo.upsertPreset(preset)
            }
            showStatus("Synced ${local.size} presets to cloud vault")
        }
    }

    fun cancelCloudListenersBeforeSignOut() {
        cloudSyncJob?.cancel()
        cloudSyncJob = null
    }

    private fun startCloudPresetSync(uid: String) {
        val repo = cloudRepo ?: return
        cloudSyncJob?.cancel()
        cloudSyncJob = viewModelScope.launch {
            repo.ensureUserProfile()
            val currentLocal = _uiState.value.savedPresets
            currentLocal.forEach { preset ->
                repo.upsertPreset(preset)
            }
            repo.observePresets(uid).collect { cloudList ->
                val merged = mergePresets(cloudList, _uiState.value.savedPresets)
                _uiState.update { it.copy(savedPresets = merged) }
                repository.savePresets(merged)
            }
        }
    }

    private fun mergePresets(primary: List<WidgetPreset>, secondary: List<WidgetPreset>): List<WidgetPreset> {
        val map = LinkedHashMap<String, WidgetPreset>()
        primary.forEach { map[it.id] = it }
        secondary.forEach { if (!map.containsKey(it.id)) map[it.id] = it }
        return map.values.toList()
    }

    private fun syncWidgets(configOverride: WidgetConfig? = null) {
        val app = getApplication<Application>()
        val isDark = (app.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        WidgetSyncStore.syncState(app, _uiState.value, isDark, configOverride = configOverride)
    }

    private fun persistSettings(transform: (FormaSettings) -> FormaSettings) {
        val next = transform(_uiState.value.settings)
        lastSyncedSettings = next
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
                "Long-press home screen → Widgets → Y custom widgets"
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

    // Studio Draft Controls with real Undo / Redo / Shuffle / Shape presets
    private fun updateDraft(recordHistory: Boolean = true, transform: (WidgetConfig) -> WidgetConfig) {
        _uiState.update { state ->
            val current = state.studioDraftConfig
            val next = transform(current)
            if (next == current) return@update state
            if (recordHistory) {
                undoStack.addLast(current)
                while (undoStack.size > maxHistory) undoStack.removeFirst()
                redoStack.clear()
            }
            state.copy(
                studioDraftConfig = next,
                draftCanUndo = undoStack.isNotEmpty(),
                draftCanRedo = redoStack.isNotEmpty(),
            )
        }
    }

    fun selectStudioKind(kind: WidgetKind) {
        val matchingId = com.example.model.GalleryWidgetId.entries.firstOrNull { it.pinKind == kind }
            ?: com.example.model.GalleryWidgetId.CLOCK
        _uiState.update {
            it.copy(
                selectedStudioKind = kind,
                selectedStudioWidgetId = matchingId,
            )
        }
    }

    fun selectStudioWidget(widgetId: com.example.model.GalleryWidgetId, fromGalleryTap: Boolean = true) {
        _uiState.update {
            it.copy(
                selectedStudioWidgetId = widgetId,
                selectedStudioKind = widgetId.pinKind,
                studioOpenedFromWidget = fromGalleryTap,
            )
        }
    }

    fun clearStudioOpenedFromWidget() {
        _uiState.update { it.copy(studioOpenedFromWidget = false) }
    }

    fun selectEditorTab(tab: EditorTab) {
        _uiState.update { it.copy(selectedEditorTab = tab) }
    }

    fun undoDraft() {
        val previous = undoStack.removeLastOrNull() ?: return
        _uiState.update { state ->
            redoStack.addLast(state.studioDraftConfig)
            state.copy(
                studioDraftConfig = previous,
                draftCanUndo = undoStack.isNotEmpty(),
                draftCanRedo = redoStack.isNotEmpty(),
            )
        }
    }

    fun redoDraft() {
        val next = redoStack.removeLastOrNull() ?: return
        _uiState.update { state ->
            undoStack.addLast(state.studioDraftConfig)
            state.copy(
                studioDraftConfig = next,
                draftCanUndo = undoStack.isNotEmpty(),
                draftCanRedo = redoStack.isNotEmpty(),
            )
        }
    }

    fun resetDraftToActive() {
        val active = _uiState.value.settings.activeWidgetConfig
        updateDraft { active }
        showStatus("Reverted draft to saved style")
    }

    fun shuffleDraftStyle() {
        val backdrops = WidgetBackdrop.entries.filter { it != WidgetBackdrop.NONE }
        val styles = listOf(WidgetSurfaceStyle.FROSTED_GLASS, WidgetSurfaceStyle.AURORA_TINT, WidgetSurfaceStyle.OUTLINE_WIRE)
        val radii = listOf(18f, 24f, 28f, 32f, 36f)
        val smoothings = listOf(0.55f, 0.70f, 0.80f, 0.90f)
        val current = _uiState.value.studioDraftConfig
        val nextBackdrop = backdrops.filter { it != current.backdrop }.random()
        updateDraft {
            it.copy(
                backdrop = nextBackdrop,
                surfaceStyle = styles.random(),
                cornerRadiusDp = radii.random(),
                squircleSmoothing = smoothings.random(),
                glassOpacity = listOf(0.68f, 0.74f, 0.80f).random(),
                blurEnabled = true,
                blurStrength = listOf(0.22f, 0.28f, 0.34f).random(),
                useAccentBorder = listOf(true, false).random(),
            )
        }
        showStatus("Shuffled style: ${nextBackdrop.label}")
    }

    fun applyShapePreset(cornerRadiusDp: Float, smoothing: Float) {
        updateDraft {
            it.copy(
                cornerRadiusDp = cornerRadiusDp.coerceIn(10f, 42f),
                squircleSmoothing = smoothing.coerceIn(0f, 1f),
            )
        }
    }

    fun updateDraftCornerRadius(radiusDp: Float) {
        updateDraft(recordHistory = false) {
            it.copy(cornerRadiusDp = radiusDp.coerceIn(10f, 42f))
        }
    }

    fun updateDraftSmoothing(smoothing: Float) {
        updateDraft(recordHistory = false) {
            it.copy(squircleSmoothing = smoothing.coerceIn(0f, 1f))
        }
    }

    fun updateDraftSurfaceStyle(style: WidgetSurfaceStyle) {
        updateDraft { it.copy(surfaceStyle = style) }
    }

    fun updateDraftGlassOpacity(opacity: Float) {
        updateDraft(recordHistory = false) {
            it.copy(glassOpacity = opacity.coerceIn(0.35f, 1f))
        }
    }

    fun updateDraftAccentBorder(enabled: Boolean) {
        updateDraft { it.copy(useAccentBorder = enabled) }
    }

    fun updateDraftWidgetBlurEnabled(enabled: Boolean) {
        updateDraft { it.copy(blurEnabled = enabled) }
    }

    fun updateDraftWidgetBlurStrength(strength: Float) {
        updateDraft(recordHistory = false) {
            it.copy(blurStrength = strength.coerceIn(0f, 1f))
        }
    }

    fun updateDraftBackdrop(backdrop: WidgetBackdrop) {
        updateDraft { it.copy(backdrop = backdrop) }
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

    fun setActiveBackdrop(backdrop: com.example.model.WidgetBackdrop) {
        _uiState.update {
            it.copy(studioDraftConfig = it.studioDraftConfig.copy(backdrop = backdrop))
        }
        persistSettings {
            it.copy(activeWidgetConfig = it.activeWidgetConfig.copy(backdrop = backdrop))
        }
        showStatus("Backdrop: ${backdrop.label}")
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
            cloudRepo?.upsertPreset(newPreset)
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
            cloudRepo?.upsertPreset(copy)
        }
    }

    fun deletePreset(presetId: String) {
        val updated = _uiState.value.savedPresets.filterNot { it.id == presetId }
        _uiState.update { it.copy(savedPresets = updated, statusMessage = "Removed preset") }
        viewModelScope.launch {
            repository.savePresets(updated)
            cloudRepo?.deletePreset(presetId)
        }
    }

    fun setLibraryCategory(category: String) {
        _uiState.update { it.copy(selectedLibraryCategory = category) }
    }

    fun setGalleryCategory(category: String) {
        _uiState.update { it.copy(selectedGalleryCategory = category) }
    }

    fun adjustCounter(delta: Int) {
        _uiState.update { it.copy(counterCount = (it.counterCount + delta).coerceAtLeast(0)) }
    }

    fun resetCounter() {
        _uiState.update { it.copy(counterCount = 0) }
    }

    fun nextQuote() {
        _uiState.update { it.copy(quoteIndex = (it.quoteIndex + 1) % dailyQuotes.size) }
    }

    fun cycleDayProgressMode() {
        val modes = DayProgressMode.entries
        _uiState.update { state ->
            val next = modes[(state.dayProgressMode.ordinal + 1) % modes.size]
            state.copy(dayProgressMode = next)
        }
    }

    // 13 New Widget interactive actions
    fun addHydrationGlass(delta: Int = 1) {
        _uiState.update { state ->
            val next = if (delta == 0) 0 else (state.hydrationGlasses + delta).coerceIn(0, state.hydrationGoal)
            state.copy(hydrationGlasses = next)
        }
    }

    fun addSteps(delta: Int = 500) {
        _uiState.update { state ->
            val currentBase = state.healthStepsSnapshot.todaySteps ?: state.stepsCount
            val next = if (delta == 0) 0 else (currentBase + delta).coerceIn(0, state.stepsGoal + 10000)
            state.copy(
                stepsCount = next,
                healthStepsSnapshot = if (state.healthStepsSnapshot.todaySteps != null) {
                    state.healthStepsSnapshot.copy(todaySteps = next)
                } else {
                    state.healthStepsSnapshot
                },
            )
        }
        syncWidgets()
    }

    fun selectMood(index: Int) {
        _uiState.update { it.copy(moodIndex = index.coerceIn(0, 4)) }
    }

    fun nextNote() {
        _uiState.update {
            it.copy(noteIndex = (it.noteIndex + 1) % com.example.model.sampleNotes.size)
        }
    }

    fun adjustCountdownDays(delta: Int) {
        _uiState.update { it.copy(countdownDays = (it.countdownDays + delta).coerceIn(0, 365)) }
    }

    fun toggleStopwatch() {
        _uiState.update { it.copy(stopwatchRunning = !it.stopwatchRunning) }
    }

    fun tickStopwatchSecond() {
        _uiState.update { state ->
            if (!state.stopwatchRunning) state else state.copy(stopwatchSeconds = state.stopwatchSeconds + 1)
        }
    }

    fun resetStopwatch() {
        _uiState.update { it.copy(stopwatchRunning = false, stopwatchSeconds = 0) }
    }

    fun togglePomodoroPhase() {
        _uiState.update { state ->
            val nextFocus = !state.pomodoroSprintFocus
            val nextBlock = if (nextFocus) (state.pomodoroBlockIndex % 4) + 1 else state.pomodoroBlockIndex
            state.copy(pomodoroSprintFocus = nextFocus, pomodoroBlockIndex = nextBlock)
        }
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
        val app = getApplication<Application>()
        LiveMediaBridge.dispatchPlayPause(app)
        _uiState.update { it.copy(isMediaPlaying = !it.isMediaPlaying) }
        syncWidgets()
    }

    fun nextTrack() {
        val app = getApplication<Application>()
        LiveMediaBridge.dispatchNext(app)
        _uiState.update {
            it.copy(currentTrackIndex = (it.currentTrackIndex + 1) % sampleTracks.size)
        }
        syncWidgets()
    }

    fun previousTrack() {
        val app = getApplication<Application>()
        LiveMediaBridge.dispatchPrevious(app)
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
