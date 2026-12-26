package com.layeredjigsaw.app.presentation.puzzle

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.layeredjigsaw.app.core.audio.AdaptiveAudioEngine
import com.layeredjigsaw.app.core.audio.SoundEffect
import com.layeredjigsaw.app.core.ui.theme.PaperCream
import com.layeredjigsaw.app.data.bitmap.AssetPuzzleLayerLoader
import com.layeredjigsaw.app.domain.model.GeneratedPuzzle
import com.layeredjigsaw.app.domain.model.LayerId

private const val DECK_SPAWN_X_RATIO = 0.42f
private const val DECK_SPAWN_Y_RATIO = 0.55f

@Composable
fun PuzzleScreen(
    viewModel: PuzzleViewModel,
    layerLoader: AssetPuzzleLayerLoader,
    audioEngine: AdaptiveAudioEngine,
    onNavigateBack: () -> Unit,
    onNavigateToMuseum: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val camera = remember { CameraTransformState() }
    var layerBitmaps by remember { mutableStateOf<Map<LayerId, ImageBitmap>>(emptyMap()) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var cameraFitted by remember { mutableStateOf(false) }

    val level = state.level
    LaunchedEffect(level?.id) {
        if (level != null) {
            val loaded = layerLoader.loadLevel(level)
            layerBitmaps = loaded.layerBitmaps
            cameraFitted = false
            viewModel.handleIntent(
                PuzzleIntent.InitializeBoard(loaded.boardWidth, loaded.boardHeight, loaded.alphaMask)
            )
        }
    }

    LaunchedEffect(viewportSize, state.boardWidth, state.boardHeight, state.isLoading, state.rank) {
        val readyToFit = !state.isLoading && !cameraFitted
        val hasViewport = viewportSize.width > 0 && viewportSize.height > 0
        if (readyToFit && hasViewport) {
            camera.fitBoard(
                viewportWidth = viewportSize.width.toFloat(),
                viewportHeight = viewportSize.height.toFloat(),
                boardWidth = state.boardWidth,
                boardHeight = state.boardHeight,
                gridSize = state.rank.gridSize
            )
            cameraFitted = true
        }
    }

    PuzzleAudioLifecycleEffect(
        audioEngine = audioEngine,
        activeLayerIndex = state.puzzle?.activeLayer?.index ?: 0
    )

    PuzzleEventEffect(
        viewModel = viewModel,
        audioEngine = audioEngine,
        camera = camera,
        stateProvider = { state },
        viewportProvider = { viewportSize },
        onNavigateBack = onNavigateBack,
        onNavigateToMuseum = onNavigateToMuseum
    )

    val backgroundColor = rememberPuzzleBackgroundColor(level?.themeColorHex)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
            .systemBarsPadding()
    ) {
        val puzzle = state.puzzle
        if (state.isLoading || puzzle == null) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            PuzzleActiveStage(
                state = state,
                puzzle = puzzle,
                layerBitmaps = layerBitmaps,
                camera = camera,
                viewportSize = viewportSize,
                audioEngine = audioEngine,
                onViewportChanged = { viewportSize = it },
                onIntent = viewModel::handleIntent
            )
        }
    }

    if (state.showRetryDialog) {
        PuzzleRetryDialog(
            onDismiss = { viewModel.handleIntent(PuzzleIntent.DismissRetry) },
            onConfirm = { viewModel.handleIntent(PuzzleIntent.ConfirmRetry) }
        )
    }
}

@Composable
private fun PuzzleAudioLifecycleEffect(audioEngine: AdaptiveAudioEngine, activeLayerIndex: Int) {
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, audioEngine) {
        audioEngine.startAdaptiveMusic(activeLayerIndex)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> audioEngine.pauseMusic()
                Lifecycle.Event.ON_RESUME -> audioEngine.resumeMusic()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            audioEngine.stopMusic()
        }
    }

    LaunchedEffect(activeLayerIndex) {
        audioEngine.setActiveMusicLayer(activeLayerIndex)
    }
}

@Composable
private fun PuzzleEventEffect(
    viewModel: PuzzleViewModel,
    audioEngine: AdaptiveAudioEngine,
    camera: CameraTransformState,
    stateProvider: () -> PuzzleState,
    viewportProvider: () -> IntSize,
    onNavigateBack: () -> Unit,
    onNavigateToMuseum: (String) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                PuzzleEvent.HapticSnap -> {
                    withFrameNanos { }
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    audioEngine.playSfx(SoundEffect.SNAP)
                }
                PuzzleEvent.HapticMerge -> {
                    withFrameNanos { }
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    audioEngine.playSfx(SoundEffect.DROP)
                }
                PuzzleEvent.HapticReject -> {
                    withFrameNanos { }
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    audioEngine.playSfx(SoundEffect.DROP, varyPitch = false)
                }
                PuzzleEvent.LayerCompleted -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    audioEngine.playSfx(SoundEffect.BELL, varyPitch = false)
                }
                PuzzleEvent.ResetCameraView -> {
                    val viewport = viewportProvider()
                    val current = stateProvider()
                    if (viewport.width > 0 && viewport.height > 0) {
                        camera.fitBoard(
                            viewportWidth = viewport.width.toFloat(),
                            viewportHeight = viewport.height.toFloat(),
                            boardWidth = current.boardWidth,
                            boardHeight = current.boardHeight,
                            gridSize = current.rank.gridSize
                        )
                    }
                }
                is PuzzleEvent.FocusCameraOnPoint -> {
                    val viewport = viewportProvider()
                    val current = stateProvider()
                    if (viewport.width > 0 && viewport.height > 0) {
                        camera.focusOnBoardPoint(
                            viewportWidth = viewport.width.toFloat(),
                            viewportHeight = viewport.height.toFloat(),
                            boardPoint = event.boardPoint,
                            gridSize = current.rank.gridSize
                        )
                    }
                }
                is PuzzleEvent.NavigateToMuseum -> {
                    audioEngine.stopMusic()
                    audioEngine.playSfx(SoundEffect.VICTORY, varyPitch = false)
                    onNavigateToMuseum(event.levelId)
                }
                PuzzleEvent.NavigateBack -> onNavigateBack()
            }
        }
    }
}

@Composable
private fun PuzzleActiveStage(
    state: PuzzleState,
    puzzle: GeneratedPuzzle,
    layerBitmaps: Map<LayerId, ImageBitmap>,
    camera: CameraTransformState,
    viewportSize: IntSize,
    audioEngine: AdaptiveAudioEngine,
    onViewportChanged: (IntSize) -> Unit,
    onIntent: (PuzzleIntent) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        PuzzleBoardCanvas(
            state = state,
            layerBitmaps = layerBitmaps,
            camera = camera,
            onViewportChanged = onViewportChanged,
            onStartDragCluster = {
                audioEngine.playSfx(SoundEffect.GRAB)
                onIntent(PuzzleIntent.StartDragCluster(it))
            },
            onMoveDraggedCluster = { onIntent(PuzzleIntent.MoveDraggedCluster(it)) },
            onEndDragCluster = { onIntent(PuzzleIntent.EndDragCluster) }
        )

        PuzzleHudOverlays(
            state = state,
            activeLayerIndex = puzzle.activeLayer.index,
            audioEngine = audioEngine,
            onIntent = onIntent,
            modifier = Modifier.fillMaxSize()
        )

        DeckRail(
            puzzle = puzzle,
            layerBitmaps = layerBitmaps,
            highlightActiveDeck = state.aimHighlightDeck,
            onDrawPiece = { layerId ->
                audioEngine.playSfx(SoundEffect.GRAB)
                val screenPoint = Offset(
                    x = viewportSize.width * DECK_SPAWN_X_RATIO,
                    y = viewportSize.height * DECK_SPAWN_Y_RATIO
                )
                onIntent(PuzzleIntent.DrawFromDeck(layerId, camera.screenToBoard(screenPoint)))
            },
            modifier = Modifier.align(Alignment.CenterEnd)
        )
    }
}

@Composable
private fun PuzzleHudOverlays(
    state: PuzzleState,
    activeLayerIndex: Int,
    audioEngine: AdaptiveAudioEngine,
    onIntent: (PuzzleIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val hudShown = state.hudLocked || state.hudVisible
    Box(modifier = modifier) {
        AnimatedVisibility(
            visible = hudShown,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
        ) {
            PuzzleTopHud(
                levelTitle = state.level?.title.orEmpty(),
                activeLayerIndex = activeLayerIndex,
                hudLocked = state.hudLocked,
                onBack = { onIntent(PuzzleIntent.NavigateBack) },
                onToggleLock = { onIntent(PuzzleIntent.ToggleHudLock) },
                onRequestRetry = { onIntent(PuzzleIntent.RequestRetry) }
            )
        }

        AnimatedVisibility(
            visible = !hudShown,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
        ) {
            PuzzleHudRevealPill(
                onShowHud = {
                    audioEngine.playSfx(SoundEffect.UI, varyPitch = false)
                    onIntent(PuzzleIntent.SetHudVisible(true))
                }
            )
        }

        PuzzleLayerRevealBanner(
            revealedLayer = state.revealedLayerBanner,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 76.dp)
        )

        AnimatedVisibility(
            visible = hudShown,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            PuzzleAssistBar(
                state = state,
                onTriggerGhost = {
                    audioEngine.playSfx(SoundEffect.UI, varyPitch = false)
                    onIntent(PuzzleIntent.TriggerGhost)
                },
                onTriggerAim = {
                    audioEngine.playSfx(SoundEffect.UI, varyPitch = false)
                    onIntent(PuzzleIntent.TriggerAim)
                },
                onResetView = {
                    audioEngine.playSfx(SoundEffect.UI, varyPitch = false)
                    onIntent(PuzzleIntent.ResetCameraView)
                }
            )
        }
    }
}

@Composable
private fun rememberPuzzleBackgroundColor(themeColorHex: String?): Color {
    val darkTheme = isSystemInDarkTheme()
    val themeBackground = MaterialTheme.colorScheme.background
    return remember(themeColorHex, darkTheme, themeBackground) {
        if (darkTheme) {
            themeBackground
        } else {
            parseHexColorOrDefault(themeColorHex, fallback = PaperCream)
        }
    }
}

private fun parseHexColorOrDefault(hex: String?, fallback: Color): Color = hex?.takeIf { it.isNotBlank() }?.let { raw ->
    runCatching { Color(android.graphics.Color.parseColor(raw)) }.getOrNull()
} ?: fallback
