package com.layeredjigsaw.app.presentation.puzzle

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.layeredjigsaw.app.R
import com.layeredjigsaw.app.core.ads.AdPlacement
import com.layeredjigsaw.app.core.audio.AdaptiveAudioEngine
import com.layeredjigsaw.app.core.audio.SoundEffect
import com.layeredjigsaw.app.core.ui.theme.PaperCream
import com.layeredjigsaw.app.data.bitmap.AssetPuzzleLayerLoader
import com.layeredjigsaw.app.domain.model.GeneratedPuzzle
import com.layeredjigsaw.app.domain.model.LayerId

private const val DECK_SPAWN_X_RATIO = 0.50f
private val BOARD_TOP_INSET = 76.dp
private val BOARD_BOTTOM_INSET = 148.dp
private val DECK_SPAWN_BOTTOM_OFFSET = 180.dp

private data class BoardViewportInsets(val topPx: Float, val bottomPx: Float)

@Composable
private fun rememberBoardViewportInsets(): BoardViewportInsets {
    val density = LocalDensity.current
    return remember(density) {
        BoardViewportInsets(
            topPx = with(density) { BOARD_TOP_INSET.toPx() },
            bottomPx = with(density) { BOARD_BOTTOM_INSET.toPx() }
        )
    }
}

@Composable
fun PuzzleScreen(
    viewModel: PuzzleViewModel,
    layerLoader: AssetPuzzleLayerLoader,
    audioEngine: AdaptiveAudioEngine,
    onNavigateBack: () -> Unit,
    onNavigateToMuseum: (String, com.layeredjigsaw.app.domain.model.DifficultyRank) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val camera = remember { CameraTransformState() }
    val insets = rememberBoardViewportInsets()
    val snackbarHostState = remember { SnackbarHostState() }
    val adUnavailableText = stringResource(id = R.string.puzzle_ad_unavailable)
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

    PuzzleAutoFitCameraEffect(
        state = state,
        viewportSize = viewportSize,
        cameraFitted = cameraFitted,
        camera = camera,
        insets = insets,
        onFitted = { cameraFitted = true }
    )

    PuzzleAudioLifecycleEffect(audioEngine, state.puzzle?.activeLayer?.index ?: 0)
    PuzzleEventEffect(
        viewModel = viewModel,
        audioEngine = audioEngine,
        camera = camera,
        stateProvider = { state },
        viewportProvider = { viewportSize },
        insets = insets,
        onShowAdUnavailable = { snackbarHostState.showSnackbar(adUnavailableText) },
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
                insets = insets,
                audioEngine = audioEngine,
                onViewportChanged = { viewportSize = it },
                onIntent = viewModel::handleIntent
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = BOARD_TOP_INSET)
        )
    }

    PuzzleScreenDialogs(state = state, onIntent = viewModel::handleIntent)
}

@Suppress("LongParameterList")
@Composable
private fun PuzzleAutoFitCameraEffect(
    state: PuzzleState,
    viewportSize: IntSize,
    cameraFitted: Boolean,
    camera: CameraTransformState,
    insets: BoardViewportInsets,
    onFitted: () -> Unit
) {
    LaunchedEffect(viewportSize, state.boardWidth, state.boardHeight, state.isLoading, state.rank) {
        val ready = !state.isLoading && !cameraFitted
        val hasSize = viewportSize.width > 0 && viewportSize.height > 0
        if (ready && hasSize) {
            camera.fitBoard(
                viewportWidth = viewportSize.width.toFloat(),
                viewportHeight = viewportSize.height.toFloat(),
                boardWidth = state.boardWidth,
                boardHeight = state.boardHeight,
                gridSize = state.rank.gridSize,
                topInsetPx = insets.topPx,
                bottomInsetPx = insets.bottomPx
            )
            onFitted()
        }
    }
}

@Composable
private fun PuzzleScreenDialogs(state: PuzzleState, onIntent: (PuzzleIntent) -> Unit) {
    if (state.showRetryDialog) {
        PuzzleRetryDialog(
            onDismiss = { onIntent(PuzzleIntent.DismissRetry) },
            onConfirm = { onIntent(PuzzleIntent.ConfirmRetry) }
        )
    }

    val pendingPlacement = state.pendingRechargePlacement
    if (pendingPlacement != null) {
        val rechargesUsed = if (pendingPlacement == AdPlacement.RECHARGE_GHOST) {
            state.ghostRechargesUsed
        } else {
            state.aimRechargesUsed
        }
        PuzzleRechargeAssistDialog(
            placement = pendingPlacement,
            rank = state.rank,
            rechargesUsed = rechargesUsed,
            onDismiss = { onIntent(PuzzleIntent.DismissRechargeDialog) },
            onConfirmWatch = { onIntent(PuzzleIntent.RechargeAssist(pendingPlacement)) }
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
        }
    }

    LaunchedEffect(activeLayerIndex) {
        audioEngine.setActiveMusicLayer(activeLayerIndex)
    }
}

@Suppress("LongParameterList")
@Composable
private fun PuzzleEventEffect(
    viewModel: PuzzleViewModel,
    audioEngine: AdaptiveAudioEngine,
    camera: CameraTransformState,
    stateProvider: () -> PuzzleState,
    viewportProvider: () -> IntSize,
    insets: BoardViewportInsets,
    onShowAdUnavailable: suspend () -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToMuseum: (String, com.layeredjigsaw.app.domain.model.DifficultyRank) -> Unit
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
                            gridSize = current.rank.gridSize,
                            topInsetPx = insets.topPx,
                            bottomInsetPx = insets.bottomPx
                        )
                    }
                }
                PuzzleEvent.ShowAdUnavailable -> onShowAdUnavailable()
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
                    audioEngine.playMuseumUnderscore()
                    audioEngine.playSfx(SoundEffect.VICTORY, varyPitch = false)
                    onNavigateToMuseum(event.levelId, event.rank)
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
    insets: BoardViewportInsets,
    audioEngine: AdaptiveAudioEngine,
    onViewportChanged: (IntSize) -> Unit,
    onIntent: (PuzzleIntent) -> Unit
) {
    var isMuted by remember(audioEngine) { mutableStateOf(audioEngine.isMuted()) }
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
            onEndDragCluster = { onIntent(PuzzleIntent.EndDragCluster) },
            onDoubleTapBoard = { boardPoint ->
                if (viewportSize.width > 0 && viewportSize.height > 0) {
                    camera.toggleDoubleTapZoom(
                        viewportWidth = viewportSize.width.toFloat(),
                        viewportHeight = viewportSize.height.toFloat(),
                        boardPoint = boardPoint,
                        gridSize = state.rank.gridSize,
                        topInsetPx = insets.topPx,
                        bottomInsetPx = insets.bottomPx
                    )
                }
            }
        )

        PuzzleHudOverlays(
            state = state,
            puzzle = puzzle,
            layerBitmaps = layerBitmaps,
            camera = camera,
            viewportSize = viewportSize,
            audioEngine = audioEngine,
            isMuted = isMuted,
            onToggleMute = {
                val next = !isMuted
                isMuted = next
                audioEngine.setMuted(next)
            },
            onIntent = onIntent,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun PuzzleHudOverlays(
    state: PuzzleState,
    puzzle: GeneratedPuzzle,
    layerBitmaps: Map<LayerId, ImageBitmap>,
    camera: CameraTransformState,
    viewportSize: IntSize,
    audioEngine: AdaptiveAudioEngine,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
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
                activeLayerIndex = puzzle.activeLayer.index,
                hudLocked = state.hudLocked,
                isMuted = isMuted,
                onBack = { onIntent(PuzzleIntent.NavigateBack) },
                onToggleMute = onToggleMute,
                onToggleLock = { onIntent(PuzzleIntent.ToggleHudLock) },
                onRequestRetry = { onIntent(PuzzleIntent.RequestRetry) },
                onDebugComplete = { onIntent(PuzzleIntent.DebugCompletePuzzle) }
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
                .padding(top = BOARD_TOP_INSET)
        )

        PuzzleBottomDock(
            state = state,
            puzzle = puzzle,
            layerBitmaps = layerBitmaps,
            camera = camera,
            viewportSize = viewportSize,
            audioEngine = audioEngine,
            hudShown = hudShown,
            onIntent = onIntent,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun PuzzleBottomDock(
    state: PuzzleState,
    puzzle: GeneratedPuzzle,
    layerBitmaps: Map<LayerId, ImageBitmap>,
    camera: CameraTransformState,
    viewportSize: IntSize,
    audioEngine: AdaptiveAudioEngine,
    hudShown: Boolean,
    onIntent: (PuzzleIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val spawnBottomOffsetPx = with(LocalDensity.current) { DECK_SPAWN_BOTTOM_OFFSET.toPx() }
    val backLayer = puzzle.layers[LayerId.BACK]
    val isFirstDrawPending = puzzle.activeLayer == LayerId.BACK &&
        backLayer != null &&
        backLayer.pieces.all { it.location == com.layeredjigsaw.app.domain.model.PieceLocation.IN_DECK }
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PuzzleFirstDrawHintBubble(visible = isFirstDrawPending)

        AnimatedVisibility(
            visible = hudShown,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it }
        ) {
            PuzzleAssistBar(
                state = state,
                onTriggerGhost = {
                    audioEngine.playSfx(SoundEffect.UI, varyPitch = false)
                    val intent = if (state.ghostCharges <= 0) {
                        PuzzleIntent.RequestRechargeAssist(AdPlacement.RECHARGE_GHOST)
                    } else {
                        PuzzleIntent.TriggerGhost
                    }
                    onIntent(intent)
                },
                onTriggerAim = {
                    audioEngine.playSfx(SoundEffect.UI, varyPitch = false)
                    val intent = if (state.aimCharges <= 0) {
                        PuzzleIntent.RequestRechargeAssist(AdPlacement.RECHARGE_AIM)
                    } else {
                        PuzzleIntent.TriggerAim
                    }
                    onIntent(intent)
                },
                onResetView = {
                    audioEngine.playSfx(SoundEffect.UI, varyPitch = false)
                    onIntent(PuzzleIntent.ResetCameraView)
                }
            )
        }

        DeckRail(
            puzzle = puzzle,
            layerBitmaps = layerBitmaps,
            highlightActiveDeck = state.aimHighlightDeck || isFirstDrawPending,
            onDrawPiece = { layerId ->
                audioEngine.playSfx(SoundEffect.GRAB)
                val screenPoint = Offset(
                    x = viewportSize.width * DECK_SPAWN_X_RATIO,
                    y = (viewportSize.height - spawnBottomOffsetPx).coerceAtLeast(0f)
                )
                onIntent(PuzzleIntent.DrawFromDeck(layerId, camera.screenToBoard(screenPoint)))
            }
        )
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
