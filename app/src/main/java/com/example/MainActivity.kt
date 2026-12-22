package com.example

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.NavDestination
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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: FormaViewModel = viewModel()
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
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FormaApp(viewModel: FormaViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = uiState.settings
    val destinations = remember { NavDestination.entries }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { destinations.size })
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showQuickCreate by remember { mutableStateOf(false) }

    // Records the live content (background + pager) so the floating nav bar and '+' button
    // render a genuine real-time hardware-blurred frosted glass backdrop slice on API 31+
    val backdropLayer = rememberGraphicsLayer()

    val pagerPosition by remember {
        derivedStateOf {
            (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                .coerceIn(0f, (destinations.size - 1).toFloat())
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val navigateToPage: (Int) -> Unit = { targetIndex ->
        scope.launch {
            pagerState.animateScrollToPage(
                page = targetIndex.coerceIn(0, destinations.lastIndex),
                animationSpec = spring(
                    dampingRatio = settings.squircleMotion.damping.coerceAtLeast(0.68f),
                    stiffness = settings.squircleMotion.stiffness,
                ),
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Recorded backdrop layer: AmbientMeshBackground + HorizontalPager
        Box(
            modifier = Modifier
                .fillMaxSize()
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
            // Dynamic ambient gradient mesh drifting subtly in parallax with page swipes
            AmbientMeshBackground(pagerProgress = pagerPosition)

            // Seamless horizontal pager with progressive swipe blur & depth transitions
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val rawOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                val absOffset = abs(rawOffset).coerceIn(0f, 1.2f)

                val blurRadiusDp = if (settings.progressiveBlurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val maxBlur = 18f * settings.blurIntensity
                    (absOffset * absOffset * 1.15f * maxBlur).coerceIn(0f, maxBlur).dp
                } else {
                    0.dp
                }

                val pageScale = (1f - 0.06f * absOffset).coerceIn(0.92f, 1f)
                val pageAlpha = (1f - 0.34f * absOffset * (0.5f + 0.5f * settings.blurIntensity)).coerceIn(0.50f, 1f)
                val parallaxShift = rawOffset * 38f

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = pageScale
                            scaleY = pageScale
                            alpha = pageAlpha
                            translationX = parallaxShift
                        }
                        .then(
                            if (blurRadiusDp > 0.2.dp) {
                                Modifier.blur(
                                    radius = blurRadiusDp,
                                    edgeTreatment = BlurredEdgeTreatment.Rectangle,
                                )
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    when (destinations[page]) {
                        NavDestination.GALLERY -> GalleryScreen(
                            uiState = uiState,
                            onToggleClockMode = viewModel::toggleClockMode,
                            onToggleTempUnit = viewModel::toggleTempUnit,
                            onTogglePlay = viewModel::toggleMediaPlayback,
                            onNextTrack = viewModel::nextTrack,
                            onPrevTrack = viewModel::previousTrack,
                            onAddFocusMinutes = viewModel::addFocusMinutes,
                            onToggleHabit = viewModel::toggleHabit,
                            onOpenStudio = { navigateToPage(NavDestination.STUDIO.index) },
                        )

                        NavDestination.STUDIO -> StudioScreen(
                            uiState = uiState,
                            onSelectKind = viewModel::selectStudioKind,
                            onCornerRadiusChange = viewModel::updateDraftCornerRadius,
                            onSmoothingChange = viewModel::updateDraftSmoothing,
                            onSurfaceStyleChange = viewModel::updateDraftSurfaceStyle,
                            onGlassOpacityChange = viewModel::updateDraftGlassOpacity,
                            onAccentBorderChange = viewModel::updateDraftAccentBorder,
                            onBlurStrengthChange = viewModel::setBlurIntensity,
                            onApplyLive = {
                                viewModel.applyDraftToGallery()
                                navigateToPage(NavDestination.GALLERY.index)
                            },
                            onSavePreset = viewModel::saveDraftAsPreset,
                            onToggleClockMode = viewModel::toggleClockMode,
                            onToggleTempUnit = viewModel::toggleTempUnit,
                            onTogglePlay = viewModel::toggleMediaPlayback,
                            onNextTrack = viewModel::nextTrack,
                            onPrevTrack = viewModel::previousTrack,
                            onAddFocusMinutes = viewModel::addFocusMinutes,
                            onToggleHabit = viewModel::toggleHabit,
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
                            onOpenStudio = { navigateToPage(NavDestination.STUDIO.index) },
                        )

                        NavDestination.THEME -> SettingsScreen(
                            uiState = uiState,
                            onThemeModeChange = viewModel::setThemeMode,
                            onPaletteChange = viewModel::setPalette,
                            onDynamicColorChange = viewModel::setUseDynamicColor,
                            onProgressiveBlurChange = viewModel::setProgressiveBlurEnabled,
                            onBlurIntensityChange = viewModel::setBlurIntensity,
                            onSquircleMotionChange = viewModel::setSquircleMotion,
                            onIndicatorSmoothingChange = viewModel::setIndicatorSmoothing,
                            onNavLabelModeChange = viewModel::setNavLabelMode,
                            onHapticsChange = viewModel::setHapticsEnabled,
                            onResetDefaults = viewModel::resetDefaults,
                        )
                    }
                }
            }
        }

        // Progressive mist/fade chrome veils behind top status bar and bottom floating nav bar
        ProgressiveChromeVeils(
            blurStrength = if (settings.progressiveBlurEnabled) settings.blurIntensity else 0.15f,
        )

        // Snackbar positioned above floating nav bar + center '+' button
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 114.dp, start = 20.dp, end = 20.dp),
        ) { data ->
            Snackbar(
                snackbarData = data,
                shape = SquircleShape(16.dp, 0.78f),
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            )
        }

        // Floating Figma-style frosted-blur nav bar with elevated center '+' squircle button
        FloatingSquircleNavBar(
            destinations = destinations,
            currentPage = pagerState.currentPage,
            pagerPosition = pagerPosition,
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
                onSaveCurrentStyle = {
                    showQuickCreate = false
                    viewModel.saveDraftAsPreset()
                },
                onDismiss = { showQuickCreate = false },
            )
        }
    }
}
