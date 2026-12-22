package com.example

import android.Manifest
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.os.Build
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.HealthConnectAvailability
import com.example.data.HealthConnectStepsManager
import com.example.data.LiveStepsSensor
import com.example.data.attemptAutoSignIn
import com.example.data.onGoogleSignInClicked
import com.example.data.signOutFromGoogle
import com.example.model.NavDestination
import com.example.ui.components.AccountSheet
import com.example.ui.components.AmbientMeshBackground
import com.example.ui.components.FloatingSquircleNavBar
import com.example.ui.components.ProgressiveChromeVeils
import com.example.ui.components.QuickCreateWidgetSheet
import com.example.ui.components.SquircleShape
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.FormaTheme
import com.example.viewmodel.FormaViewModel
import kotlinx.coroutines.launch
import kotlin.math.abs

private val UltraSmoothEasing = CubicBezierEasing(0.18f, 0.96f, 0.28f, 1.0f)

class MainActivity : ComponentActivity() {
    private var activeViewModel: FormaViewModel? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableHighRefreshRate()
        enableEdgeToEdge()
        setContent {
            val viewModel: FormaViewModel = viewModel()
            activeViewModel = viewModel
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            FormaTheme(
                themeMode = uiState.settings.themeMode,
                palette = uiState.settings.palette,
                useDynamicColor = uiState.settings.useDynamicColor,
            ) {
                FormaApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        activeViewModel?.pullStateFromWidgets()
        activeViewModel?.refreshHealthSteps(force = false)
    }

    /**
     * Connects the window directly to the device display's highest hardware refresh rate
     * (e.g. 90Hz / 120Hz / 144Hz) matching the current screen resolution.
     */
    private fun enableHighRefreshRate() {
        val displayManager = getSystemService(DisplayManager::class.java) ?: return
        val display = displayManager.getDisplay(Display.DEFAULT_DISPLAY) ?: return
        val currentMode = display.mode ?: return
        val highestMode = display.supportedModes
            .filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }
            .maxByOrNull { it.refreshRate }
            ?: return

        if (highestMode.refreshRate > currentMode.refreshRate) {
            val attrs = window.attributes
            attrs.preferredDisplayModeId = highestMode.modeId
            window.attributes = attrs
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FormaApp(viewModel: FormaViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = uiState.settings
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val destinations = remember { NavDestination.entries }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { destinations.size })
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val credentialManager = remember(context) { runCatching { CredentialManager.create(context) }.getOrNull() }
    var showQuickCreate by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }
    val localDensity = LocalDensity.current
    val overlayActive = showQuickCreate || showAccountSheet
    val popupBlurPx = with(localDensity) { 6.dp.toPx() }
    val overlayBlurEffect = remember(overlayActive, popupBlurPx) {
        if (overlayActive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            BlurEffect(popupBlurPx, popupBlurPx, TileMode.Clamp)
        } else {
            null
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refreshLiveWeather(force = granted)
    }

    val healthPermissionContract = remember { HealthConnectStepsManager.createPermissionContract() }
    val healthPermissionLauncher = rememberLauncherForActivityResult(
        contract = healthPermissionContract,
    ) { granted ->
        val hasPerm = HealthConnectStepsManager.requiredPermissions().any { it in granted }
        viewModel.refreshHealthSteps(force = hasPerm)
    }

    val onSyncHealthSteps: () -> Unit = remember(context, uiState.healthStepsSnapshot, viewModel) {
        {
            when (uiState.healthStepsSnapshot.availability) {
                HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED -> {
                    val opened = HealthConnectStepsManager.openHealthConnectOnboarding(context)
                    if (!opened) {
                        viewModel.refreshHealthSteps(force = true)
                    }
                }
                HealthConnectAvailability.AVAILABLE -> {
                    if (!uiState.healthStepsSnapshot.hasReadPermission) {
                        healthPermissionLauncher.launch(HealthConnectStepsManager.requiredPermissions())
                    } else {
                        viewModel.refreshHealthSteps(force = true)
                    }
                }
                HealthConnectAvailability.UNAVAILABLE -> {
                    viewModel.refreshHealthSteps(force = true)
                }
            }
        }
    }

    LaunchedEffect(credentialManager) {
        val cm = credentialManager ?: return@LaunchedEffect
        attemptAutoSignIn(
            context = context,
            credentialManager = cm,
            onAuthSuccess = { viewModel.onSignedInFromUi() },
            onUnauthenticated = {},
            scope = scope,
        )
    }

    // Hardware step counter attached strictly while RESUMED
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            val unregister = LiveStepsSensor(context).register { delta ->
                viewModel.updateSensorStepsDelta(delta)
            }
            try {
                kotlinx.coroutines.awaitCancellation()
            } finally {
                unregister()
            }
        }
    }

    var instantSelectedTab by remember { mutableIntStateOf(0) }
    LaunchedEffect(pagerState.currentPage) {
        instantSelectedTab = pagerState.currentPage
    }

    // Clean GPU backdrop layer: zero nested blurs inside pages so recording is < 1ms!
    val backdropLayer = rememberGraphicsLayer()

    // Deferred lambda read strictly inside GPU graphicsLayer/draw phases (zero recompositions!)
    val pagerPositionProvider: () -> Float = remember(pagerState) {
        {
            (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                .coerceIn(0f, (destinations.size - 1).toFloat())
        }
    }

    val navigateToPage: (Int) -> Unit = remember(pagerState, scope) {
        { targetIndex ->
            val safeIndex = targetIndex.coerceIn(0, destinations.lastIndex)
            instantSelectedTab = safeIndex
            val distance = abs(pagerState.currentPage - safeIndex)
            scope.launch {
                pagerState.animateScrollToPage(
                    page = safeIndex,
                    animationSpec = tween(
                        durationMillis = if (distance > 1) 310 else 250,
                        easing = UltraSmoothEasing,
                    ),
                )
            }
        }
    }

    val onOpenStudio = remember(navigateToPage) { { navigateToPage(NavDestination.STUDIO.index) } }
    val onApplyAndOpenGallery = remember(viewModel, navigateToPage) {
        {
            viewModel.applyDraftToGallery()
            navigateToPage(NavDestination.GALLERY.index)
        }
    }

    BackHandler(enabled = pagerState.currentPage != NavDestination.GALLERY.index) {
        viewModel.clearStudioOpenedFromWidget()
        navigateToPage(NavDestination.GALLERY.index)
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val mistColor = MaterialTheme.colorScheme.background
    val mistPrimaryTint = MaterialTheme.colorScheme.primaryContainer
    val mistEdgeBrush = remember(mistColor, mistPrimaryTint) {
        Brush.horizontalGradient(
            0.0f to mistColor.copy(alpha = 0.85f),
            0.5f to mistPrimaryTint.copy(alpha = 0.45f),
            1.0f to mistColor.copy(alpha = 0.85f),
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Single fast GPU recording pass (no nested RenderEffect blurs inside pages!)
        // Applies a crisp 6dp blur ONLY while a modal sheet/popup is open (zero cost otherwise!)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (overlayBlurEffect != null) {
                        Modifier.graphicsLayer {
                            renderEffect = overlayBlurEffect
                            clip = true
                        }
                    } else {
                        Modifier
                    },
                )
                .drawWithContent {
                    if (!backdropLayer.isReleased) {
                        backdropLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(backdropLayer)
                    } else {
                        drawContent()
                    }
                },
        ) {
            AmbientMeshBackground(pagerProgressProvider = pagerPositionProvider)

            // Keep only adjacent tab warm to save RAM & battery while staying buttery smooth!
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                key = { destinations[it].name },
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val rawOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                            val absOffset = abs(rawOffset).coerceIn(0f, 1.2f)
                            val strength = if (settings.progressiveBlurEnabled) settings.blurIntensity else 0.25f

                            // Silky 3D-hinted GPU transform (zero shader allocation, native RenderThread!)
                            val scale = (1f - 0.045f * absOffset * (0.4f + 0.6f * strength)).coerceIn(0.93f, 1f)
                            scaleX = scale
                            scaleY = scale
                            alpha = (1f - 0.34f * absOffset * (0.35f + 0.65f * strength)).coerceIn(0.52f, 1f)
                            translationX = rawOffset * 34f
                            cameraDistance = 16f * density
                            rotationY = (-rawOffset * 3.2f * strength).coerceIn(-4f, 4f)
                        },
                ) {
                    val isPageActive = pagerState.currentPage == page
                    when (destinations[page]) {
                        NavDestination.GALLERY -> GalleryScreen(
                            uiState = uiState,
                            isPageActive = isPageActive,
                            onSelectCategory = viewModel::setGalleryCategory,
                            onSelectBackdrop = viewModel::setActiveBackdrop,
                            onWidgetPressed = { widgetId ->
                                viewModel.selectStudioWidget(widgetId, fromGalleryTap = true)
                                navigateToPage(NavDestination.STUDIO.index)
                            },
                            onOpenAccount = { showAccountSheet = true },
                            onRequestLocationPermission = {
                                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            },
                            onRefreshWeather = { viewModel.refreshLiveWeather(force = true) },
                            onToggleClockMode = viewModel::toggleClockMode,
                            onToggleTempUnit = viewModel::toggleTempUnit,
                            onTogglePlay = viewModel::toggleMediaPlayback,
                            onNextTrack = viewModel::nextTrack,
                            onPrevTrack = viewModel::previousTrack,
                            onAddFocusMinutes = viewModel::addFocusMinutes,
                            onToggleHabit = viewModel::toggleHabit,
                            onCounterDelta = viewModel::adjustCounter,
                            onCounterReset = viewModel::resetCounter,
                            onCycleDayProgress = viewModel::cycleDayProgressMode,
                            onNextQuote = viewModel::nextQuote,
                            onAddHydrationGlass = viewModel::addHydrationGlass,
                            onAddSteps = viewModel::addSteps,
                            onSyncHealthSteps = onSyncHealthSteps,
                            onSelectMood = viewModel::selectMood,
                            onNextNote = viewModel::nextNote,
                            onAdjustCountdownDays = viewModel::adjustCountdownDays,
                            onToggleStopwatch = viewModel::toggleStopwatch,
                            onTickStopwatch = viewModel::tickStopwatchSecond,
                            onResetStopwatch = viewModel::resetStopwatch,
                            onTogglePomodoroPhase = viewModel::togglePomodoroPhase,
                            onOpenStudio = onOpenStudio,
                        )

                        NavDestination.STUDIO -> StudioScreen(
                            uiState = uiState,
                            isPageActive = isPageActive,
                            onBackToGallery = {
                                viewModel.clearStudioOpenedFromWidget()
                                navigateToPage(NavDestination.GALLERY.index)
                            },
                            onSelectWidgetId = { id -> viewModel.selectStudioWidget(id, fromGalleryTap = false) },
                            onSelectEditorTab = viewModel::selectEditorTab,
                            onUndoDraft = viewModel::undoDraft,
                            onRedoDraft = viewModel::redoDraft,
                            onShuffleDraft = viewModel::shuffleDraftStyle,
                            onResetDraft = viewModel::resetDraftToActive,
                            onApplyShapePreset = viewModel::applyShapePreset,
                            onCornerRadiusChange = viewModel::updateDraftCornerRadius,
                            onSmoothingChange = viewModel::updateDraftSmoothing,
                            onSurfaceStyleChange = viewModel::updateDraftSurfaceStyle,
                            onGlassOpacityChange = viewModel::updateDraftGlassOpacity,
                            onAccentBorderChange = viewModel::updateDraftAccentBorder,
                            onWidgetBlurEnabledChange = viewModel::updateDraftWidgetBlurEnabled,
                            onWidgetBlurStrengthChange = viewModel::updateDraftWidgetBlurStrength,
                            onBackdropChange = viewModel::updateDraftBackdrop,
                            onApplyLive = onApplyAndOpenGallery,
                            onSavePreset = viewModel::saveDraftAsPreset,
                            onPinWidget = viewModel::pinWidgetToHome,
                            onToggleClockMode = viewModel::toggleClockMode,
                            onToggleTempUnit = viewModel::toggleTempUnit,
                            onTogglePlay = viewModel::toggleMediaPlayback,
                            onNextTrack = viewModel::nextTrack,
                            onPrevTrack = viewModel::previousTrack,
                            onAddFocusMinutes = viewModel::addFocusMinutes,
                            onToggleHabit = viewModel::toggleHabit,
                            onCounterDelta = viewModel::adjustCounter,
                            onCounterReset = viewModel::resetCounter,
                            onCycleDayProgress = viewModel::cycleDayProgressMode,
                            onNextQuote = viewModel::nextQuote,
                            onAddHydrationGlass = viewModel::addHydrationGlass,
                            onAddSteps = viewModel::addSteps,
                            onSyncHealthSteps = onSyncHealthSteps,
                            onSelectMood = viewModel::selectMood,
                            onNextNote = viewModel::nextNote,
                            onAdjustCountdownDays = viewModel::adjustCountdownDays,
                            onToggleStopwatch = viewModel::toggleStopwatch,
                            onTickStopwatch = viewModel::tickStopwatchSecond,
                            onResetStopwatch = viewModel::resetStopwatch,
                            onTogglePomodoroPhase = viewModel::togglePomodoroPhase,
                        )

                        NavDestination.LIBRARY -> LibraryScreen(
                            uiState = uiState,
                            onSelectCategory = viewModel::setLibraryCategory,
                            onApplyPreset = { preset ->
                                viewModel.applyPreset(preset)
                                navigateToPage(NavDestination.GALLERY.index)
                            },
                            onDuplicatePreset = viewModel::duplicatePreset,
                            onDeletePreset = viewModel::deletePreset,
                            onOpenStudio = onOpenStudio,
                        )

                        NavDestination.THEME -> SettingsScreen(
                            uiState = uiState,
                            onThemeModeChange = viewModel::setThemeMode,
                            onPaletteChange = viewModel::setPalette,
                            onDynamicColorChange = viewModel::setUseDynamicColor,
                            onProgressiveBlurChange = viewModel::setProgressiveBlurEnabled,
                            onBlurIntensityChange = viewModel::setBlurIntensity,
                            onWidgetBlurEnabledChange = viewModel::setActiveWidgetBlurEnabled,
                            onWidgetBlurStrengthChange = viewModel::setActiveWidgetBlurStrength,
                            onSquircleMotionChange = viewModel::setSquircleMotion,
                            onIndicatorSmoothingChange = viewModel::setIndicatorSmoothing,
                            onNavLabelModeChange = viewModel::setNavLabelMode,
                            onHapticsChange = viewModel::setHapticsEnabled,
                            onSyncAllHomeWidgets = viewModel::forceSyncAllHomeWidgets,
                            onResetDefaults = viewModel::resetDefaults,
                        )
                    }

                    // GPU-free progressive frosted transition mist sweep during page drag
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val rawOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                                val absOffset = abs(rawOffset).coerceIn(0f, 1f)
                                alpha = if (settings.progressiveBlurEnabled) {
                                    (absOffset * absOffset * 0.42f * settings.blurIntensity).coerceIn(0f, 0.44f)
                                } else {
                                    0f
                                }
                            }
                            .background(mistEdgeBrush),
                    )
                }
            }
        }

        // Top & bottom subtle progressive edge veils
        ProgressiveChromeVeils(
            blurStrength = if (settings.progressiveBlurEnabled) settings.blurIntensity else 0.15f,
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 100.dp, start = 20.dp, end = 20.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = SquircleShape(16.dp, 0.78f),
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            )
        }

        // Floating frosted-blur nav bar with SINGLE real cached GPU backdrop blur + center '+' button
        FloatingSquircleNavBar(
            destinations = destinations,
            selectedPage = instantSelectedTab,
            pagerPositionProvider = pagerPositionProvider,
            motionStyle = settings.squircleMotion,
            indicatorSmoothing = settings.indicatorSmoothing,
            blurEnabled = settings.progressiveBlurEnabled,
            blurIntensity = settings.blurIntensity,
            labelMode = settings.navLabelMode,
            hapticsEnabled = settings.hapticsEnabled,
            backdropLayer = backdropLayer,
            onDestinationSelected = navigateToPage,
            onAddClick = { showQuickCreate = true },
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        if (showQuickCreate) {
            QuickCreateWidgetSheet(
                onSelectKindToCustomize = { kind ->
                    showQuickCreate = false
                    viewModel.selectStudioKind(kind)
                    navigateToPage(NavDestination.STUDIO.index)
                },
                onPinWidgetToHome = { kind ->
                    showQuickCreate = false
                    viewModel.pinWidgetToHome(kind)
                },
                onSaveCurrentStyle = {
                    showQuickCreate = false
                    viewModel.saveDraftAsPreset()
                },
                onDismiss = { showQuickCreate = false },
            )
        }

        if (showAccountSheet) {
            AccountSheet(
                account = uiState.account,
                savedPresetCount = uiState.savedPresets.size,
                isAuthBusy = uiState.isAuthBusy,
                authError = uiState.authError,
                onConnectGoogle = {
                    val cm = credentialManager
                    if (cm == null) {
                        viewModel.setAuthError("Google Credential Manager unavailable on this device")
                        return@AccountSheet
                    }
                    viewModel.setAuthBusy(true)
                    viewModel.setAuthError(null)
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = cm,
                        onAuthSuccess = { viewModel.onSignedInFromUi() },
                        onAuthError = { msg -> viewModel.setAuthError(msg) },
                        onAuthCancelled = { viewModel.setAuthBusy(false) },
                        scope = scope,
                    )
                },
                onSyncNow = { viewModel.syncPresetsToCloudNow() },
                onSignOut = {
                    val cm = credentialManager ?: return@AccountSheet
                    viewModel.cancelCloudListenersBeforeSignOut()
                    signOutFromGoogle(
                        credentialManager = cm,
                        scope = scope,
                    )
                    showAccountSheet = false
                },
                onDismiss = { showAccountSheet = false },
            )
        }
    }
}
