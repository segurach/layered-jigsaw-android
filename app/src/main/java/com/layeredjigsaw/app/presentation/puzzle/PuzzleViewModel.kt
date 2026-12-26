package com.layeredjigsaw.app.presentation.puzzle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.layeredjigsaw.app.core.ads.AdPlacement
import com.layeredjigsaw.app.core.ads.RewardedAdResult
import com.layeredjigsaw.app.core.ads.RewardedAdService
import com.layeredjigsaw.app.domain.model.AlphaMask
import com.layeredjigsaw.app.domain.model.BoardPoint
import com.layeredjigsaw.app.domain.model.DifficultyRank
import com.layeredjigsaw.app.domain.model.FullOpaqueAlphaMask
import com.layeredjigsaw.app.domain.model.GeneratedPuzzle
import com.layeredjigsaw.app.domain.model.LayerId
import com.layeredjigsaw.app.domain.model.LevelDefinition
import com.layeredjigsaw.app.domain.model.LevelProgress
import com.layeredjigsaw.app.domain.model.PieceLocation
import com.layeredjigsaw.app.domain.model.SavedPieceState
import com.layeredjigsaw.app.domain.model.SavedPuzzleSession
import com.layeredjigsaw.app.domain.repository.LevelRepository
import com.layeredjigsaw.app.domain.repository.ProgressRepository
import com.layeredjigsaw.app.domain.repository.SessionRepository
import com.layeredjigsaw.app.domain.usecase.ComputeUnlockStatusUseCase
import com.layeredjigsaw.app.domain.usecase.DropResult
import com.layeredjigsaw.app.domain.usecase.GeneratePuzzleUseCase
import com.layeredjigsaw.app.domain.usecase.SnapAndClusterUseCase
import com.layeredjigsaw.app.domain.usecase.ValidateLayerCompletionUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PuzzleUseCases(
    val generatePuzzle: GeneratePuzzleUseCase,
    val snapAndCluster: SnapAndClusterUseCase,
    val validateLayer: ValidateLayerCompletionUseCase,
    val computeUnlockStatus: ComputeUnlockStatusUseCase
)

@Suppress("TooManyFunctions")
class PuzzleViewModel(
    private val levelId: String,
    private val rank: DifficultyRank,
    private val levelRepository: LevelRepository,
    private val progressRepository: ProgressRepository,
    private val sessionRepository: SessionRepository,
    private val useCases: PuzzleUseCases,
    private val rewardedAdService: RewardedAdService? = null,
    private val seedProvider: () -> Long = System::currentTimeMillis,
    private val clockMillis: () -> Long = System::currentTimeMillis
) : ViewModel() {

    private val _state = MutableStateFlow(PuzzleState(isLoading = true, rank = rank))
    val state: StateFlow<PuzzleState> = _state.asStateFlow()

    private val _events = Channel<PuzzleEvent>(Channel.BUFFERED)
    val events: Flow<PuzzleEvent> = _events.receiveAsFlow()

    private var allCharacterLevels: List<LevelDefinition> = emptyList()
    private var lastAlphaMask: AlphaMask = FullOpaqueAlphaMask
    private var dragStartPositions: Map<String, BoardPoint> = emptyMap()
    private var autoSaveJob: Job? = null
    private var ghostTimerJob: Job? = null
    private var aimTimerJob: Job? = null
    private var layerBannerTimerJob: Job? = null
    private var hudAutoHideJob: Job? = null
    private var nextBurstId = 1L

    init {
        loadLevelMetadata()
    }

    fun handleIntent(intent: PuzzleIntent) {
        when (intent) {
            is PuzzleIntent.InitializeBoard -> onInitializeBoard(
                intent.boardWidth,
                intent.boardHeight,
                intent.alphaMask
            )
            is PuzzleIntent.DrawFromDeck -> onDrawFromDeck(intent.layer, intent.dropPosition)
            is PuzzleIntent.StartDragCluster -> onStartDragCluster(intent.clusterId)
            is PuzzleIntent.MoveDraggedCluster -> onMoveDraggedCluster(intent.delta)
            PuzzleIntent.EndDragCluster -> onEndDragCluster()
            else -> handleHudOrSessionIntent(intent)
        }
    }

    private fun handleHudOrSessionIntent(intent: PuzzleIntent) {
        when (intent) {
            PuzzleIntent.TriggerGhost -> onTriggerGhost()
            PuzzleIntent.TriggerAim -> onTriggerAim()
            is PuzzleIntent.RechargeAssist -> onRechargeAssist(intent.placement)
            PuzzleIntent.ResetCameraView -> {
                emitEvent(PuzzleEvent.ResetCameraView)
                revealHudTemporarily()
            }
            PuzzleIntent.ToggleHudLock -> onToggleHudLock()
            is PuzzleIntent.SetHudVisible -> onSetHudVisible(intent.visible)
            PuzzleIntent.RequestRetry -> {
                hudAutoHideJob?.cancel()
                _state.update { it.copy(showRetryDialog = true, hudVisible = true) }
            }
            PuzzleIntent.DismissRetry -> _state.update { it.copy(showRetryDialog = false) }
            PuzzleIntent.ConfirmRetry -> onConfirmRetry()
            PuzzleIntent.DebugCompletePuzzle -> onDebugCompletePuzzle()
            PuzzleIntent.NavigateBack -> emitEvent(PuzzleEvent.NavigateBack)
            else -> Unit
        }
    }

    private fun loadLevelMetadata() {
        viewModelScope.launch {
            val characters = levelRepository.loadCharacters()
            val match = characters.firstNotNullOfOrNull { character ->
                character.levels.firstOrNull { it.id == levelId }?.let { character to it }
            }
            if (match != null) {
                allCharacterLevels = match.first.levels
                _state.update { it.copy(level = match.second) }
            }
        }
    }

    private fun onInitializeBoard(boardWidth: Float, boardHeight: Float, alphaMask: AlphaMask) {
        lastAlphaMask = alphaMask
        viewModelScope.launch {
            val savedSession = sessionRepository.sessionFlow.first()
            val matchingSession = savedSession?.takeIf { it.levelId == levelId && it.rank == rank }
            val seed = matchingSession?.seed ?: seedProvider()
            val generated = useCases.generatePuzzle(
                levelId = levelId,
                rank = rank,
                boardWidth = boardWidth,
                boardHeight = boardHeight,
                seed = seed,
                alphaMask = alphaMask
            )
            val restoredPuzzle = if (matchingSession != null) {
                applySavedSession(generated, matchingSession)
            } else {
                generated
            }
            _state.update {
                it.copy(
                    isLoading = false,
                    puzzle = restoredPuzzle,
                    boardWidth = boardWidth,
                    boardHeight = boardHeight,
                    ghostCharges = matchingSession?.ghostCharges ?: PuzzleState.DEFAULT_ASSIST_CHARGES,
                    aimCharges = matchingSession?.aimCharges ?: PuzzleState.DEFAULT_ASSIST_CHARGES
                )
            }
        }
    }

    private fun onDrawFromDeck(layer: LayerId, dropPosition: BoardPoint) {
        val currentPuzzle = _state.value.puzzle
        val activeLayerState = currentPuzzle?.takeIf { layer == it.activeLayer }?.layers?.get(layer)
        val nextPieceId = activeLayerState?.deckPieceIds?.firstOrNull()
        if (currentPuzzle != null && activeLayerState != null && nextPieceId != null) {
            val spawnPos = PuzzleSpawnHelper.nextCascadeSpawn(
                basePoint = dropPosition,
                activeLayer = activeLayerState,
                drawIndex = PuzzleSpawnHelper.countOnBoardPieces(activeLayerState)
            )
            val updatedLayer = useCases.snapAndCluster.drawFromDeckToMat(
                layer = activeLayerState,
                pieceId = nextPieceId,
                spawnPosition = spawnPos
            )
            val updatedLayers = currentPuzzle.layers.toMutableMap().apply { put(updatedLayer.layer, updatedLayer) }
            _state.update { state ->
                val isAimedDeckPiece = state.aimPieceId == nextPieceId
                state.copy(
                    puzzle = currentPuzzle.copy(layers = updatedLayers),
                    lastTouchedPieceId = nextPieceId,
                    aimHighlightDeck = if (isAimedDeckPiece) false else state.aimHighlightDeck
                )
            }
            revealHudTemporarily()
            scheduleAutoSave()
        }
    }

    private fun onStartDragCluster(clusterId: String) {
        val activeLayer = _state.value.puzzle?.let { it.layers[it.activeLayer] } ?: return
        val clusterPieces = activeLayer.pieces.filter {
            it.clusterId == clusterId && it.location == PieceLocation.ON_BOARD
        }
        val touchedPiece = clusterPieces.firstOrNull()
        if (touchedPiece != null) {
            dragStartPositions = clusterPieces.associate { it.id to it.currentPosition }
            hudAutoHideJob?.cancel()
            _state.update {
                it.copy(
                    draggedClusterId = clusterId,
                    lastTouchedPieceId = touchedPiece.id,
                    hudVisible = if (it.hudLocked) true else false
                )
            }
        }
    }

    private fun onMoveDraggedCluster(delta: BoardPoint) {
        val current = _state.value
        val clusterId = current.draggedClusterId
        val puzzle = current.puzzle
        val activeLayer = puzzle?.layers?.get(puzzle.activeLayer)
        if (clusterId != null && puzzle != null && activeLayer != null) {
            val movedLayer = useCases.snapAndCluster.moveCluster(activeLayer, clusterId, delta)
            val updatedLayers = puzzle.layers.toMutableMap().apply { put(movedLayer.layer, movedLayer) }
            _state.update { it.copy(puzzle = puzzle.copy(layers = updatedLayers)) }
        }
    }

    private fun onEndDragCluster() {
        val current = _state.value
        val clusterId = current.draggedClusterId
        val puzzle = current.puzzle
        val activeLayer = puzzle?.layers?.get(puzzle.activeLayer)
        val startPositions = dragStartPositions
        dragStartPositions = emptyMap()
        if (clusterId == null || puzzle == null || activeLayer == null) return

        _state.update { it.copy(draggedClusterId = null) }
        val snapRatio = SnapAndClusterUseCase.snapThresholdRatioFor(rank)
        val dropResult = useCases.snapAndCluster.dropCluster(
            layer = activeLayer,
            clusterId = clusterId,
            snapThresholdRatio = snapRatio,
            clusterThresholdRatio = SnapAndClusterUseCase.clusterThresholdRatioFor(rank)
        )
        val shouldReject = !dropResult.snappedToTarget &&
            dropResult.mergedClusterIds.isEmpty() &&
            useCases.snapAndCluster.isClusterInsideBoard(
                layer = dropResult.layer,
                clusterId = clusterId,
                boardWidth = current.boardWidth,
                boardHeight = current.boardHeight
            )

        if (shouldReject) {
            rejectClusterToStart(puzzle, dropResult.layer, clusterId, startPositions)
        } else {
            applyDropResult(puzzle, dropResult)
        }
    }

    private fun rejectClusterToStart(
        currentPuzzle: GeneratedPuzzle,
        activeLayer: com.layeredjigsaw.app.domain.model.LayerBoardState,
        clusterId: String,
        startPositions: Map<String, BoardPoint>
    ) {
        val anchor = activeLayer.pieces.firstOrNull { it.clusterId == clusterId && it.id in startPositions }
        val startPos = anchor?.let { startPositions[it.id] }
        if (anchor == null || startPos == null) return

        val visualOffset = anchor.currentPosition - startPos
        val restoredLayer = activeLayer.copy(
            pieces = activeLayer.pieces.map { piece ->
                val savedPos = startPositions[piece.id]
                if (piece.clusterId == clusterId && savedPos != null) {
                    piece.copy(currentPosition = savedPos)
                } else {
                    piece
                }
            }
        )
        val updatedLayers = currentPuzzle.layers.toMutableMap().apply { put(restoredLayer.layer, restoredLayer) }
        val bounce = RejectionBounce(
            clusterId = clusterId,
            offsetDelta = visualOffset,
            createdAtMillis = clockMillis()
        )
        _state.update { state ->
            state.copy(
                puzzle = currentPuzzle.copy(layers = updatedLayers),
                rejectionBounces = (state.rejectionBounces.filterNot { it.clusterId == clusterId } + bounce)
                    .takeLast(MAX_ACTIVE_BOUNCES)
            )
        }
        emitEvent(PuzzleEvent.HapticReject)
    }

    private fun applyDropResult(currentPuzzle: GeneratedPuzzle, dropResult: DropResult) {
        val validation = useCases.validateLayer(currentPuzzle, dropResult.layer)
        val newBursts = if (dropResult.snappedToTarget) {
            val now = clockMillis()
            val halfW = dropResult.layer.pieceWidth / 2f
            val halfH = dropResult.layer.pieceHeight / 2f
            dropResult.layer.pieces
                .filter { it.id in dropResult.lockedPieceIds }
                .map { piece ->
                    SnapBurst(
                        id = nextBurstId++,
                        center = BoardPoint(piece.targetPosition.x + halfW, piece.targetPosition.y + halfH),
                        createdAtMillis = now
                    )
                }
        } else {
            emptyList()
        }

        _state.update { state ->
            val aimResolved = state.aimPieceId != null && state.aimPieceId in dropResult.lockedPieceIds
            state.copy(
                puzzle = validation.puzzle,
                aimActive = if (aimResolved) false else state.aimActive,
                aimPieceId = if (aimResolved) null else state.aimPieceId,
                aimHighlightDeck = if (aimResolved) false else state.aimHighlightDeck,
                snapBursts = (state.snapBursts + newBursts).takeLast(MAX_ACTIVE_BURSTS)
            )
        }

        if (dropResult.snappedToTarget) {
            emitEvent(PuzzleEvent.HapticSnap)
        } else if (dropResult.mergedClusterIds.isNotEmpty()) {
            emitEvent(PuzzleEvent.HapticMerge)
        }

        if (validation.puzzleCompleted) {
            handlePuzzleVictory()
        } else {
            if (validation.layerJustCompleted) {
                emitEvent(PuzzleEvent.LayerCompleted)
                showLayerRevealBanner(validation.puzzle.activeLayer)
                revealHudTemporarily()
            }
            scheduleAutoSave()
        }
    }

    private fun handlePuzzleVictory() {
        autoSaveJob?.cancel()
        viewModelScope.launch {
            val progressBefore = progressRepository.progressFlow.first()
            val currentBest = progressBefore[levelId]?.bestStars ?: 0
            val simulatedAfter = progressBefore.toMutableMap().apply {
                val existing = get(levelId)
                put(
                    levelId,
                    LevelProgress(
                        levelId = levelId,
                        bestStars = maxOf(currentBest, rank.stars),
                        completedRanks = (existing?.completedRanks ?: emptySet()) + rank
                    )
                )
            }
            val newlyUnlocked = if (allCharacterLevels.isNotEmpty()) {
                useCases.computeUnlockStatus.computeNewlyUnlocked(allCharacterLevels, progressBefore, simulatedAfter)
            } else {
                emptySet()
            }

            progressRepository.recordLevelCompletion(
                levelId = levelId,
                rank = rank,
                newlyUnlockedLevelIds = newlyUnlocked
            )
            sessionRepository.clearSession()
            emitEvent(PuzzleEvent.NavigateToMuseum(levelId, rank))
        }
    }

    private fun onTriggerGhost() {
        val current = _state.value
        if (current.ghostActive || current.ghostCharges <= 0) return
        _state.update { it.copy(ghostActive = true, ghostCharges = it.ghostCharges - 1) }
        scheduleAutoSave()
        ghostTimerJob?.cancel()
        ghostTimerJob = viewModelScope.launch {
            delay(GHOST_DURATION_MS)
            _state.update { it.copy(ghostActive = false) }
        }
    }

    private fun onTriggerAim() {
        val current = _state.value
        val activeLayer = current.puzzle?.let { it.layers[it.activeLayer] }
        val targetPieceId = resolveAimPieceId(current, activeLayer)
        val canTrigger = !current.aimActive && current.aimCharges > 0
        if (activeLayer != null && targetPieceId != null && canTrigger) {
            activateAimAssist(activeLayer, targetPieceId)
        }
    }

    private fun activateAimAssist(
        activeLayer: com.layeredjigsaw.app.domain.model.LayerBoardState,
        targetPieceId: String
    ) {
        val targetPiece = activeLayer.pieces.firstOrNull { it.id == targetPieceId }
        val isFromDeck = targetPieceId in activeLayer.deckPieceIds
        _state.update {
            it.copy(
                aimActive = true,
                aimPieceId = targetPieceId,
                aimHighlightDeck = isFromDeck,
                aimCharges = it.aimCharges - 1
            )
        }
        if (targetPiece != null) {
            emitEvent(
                PuzzleEvent.FocusCameraOnPoint(
                    BoardPoint(
                        x = targetPiece.targetPosition.x + activeLayer.pieceWidth / 2f,
                        y = targetPiece.targetPosition.y + activeLayer.pieceHeight / 2f
                    )
                )
            )
        }
        revealHudTemporarily()
        scheduleAutoSave()
        aimTimerJob?.cancel()
        aimTimerJob = viewModelScope.launch {
            delay(AIM_DURATION_MS)
            _state.update { it.copy(aimActive = false, aimPieceId = null, aimHighlightDeck = false) }
        }
    }

    private fun onRechargeAssist(placement: AdPlacement) {
        val service = rewardedAdService ?: return
        viewModelScope.launch {
            val result = service.showRewardedAd(placement)
            if (result is RewardedAdResult.RewardEarned) {
                _state.update { state ->
                    when (placement) {
                        AdPlacement.RECHARGE_GHOST -> state.copy(ghostCharges = state.ghostCharges + 1)
                        AdPlacement.RECHARGE_AIM -> state.copy(aimCharges = state.aimCharges + 1)
                    }
                }
                scheduleAutoSave()
            }
        }
    }

    private fun showLayerRevealBanner(newLayer: LayerId) {
        layerBannerTimerJob?.cancel()
        _state.update { it.copy(revealedLayerBanner = newLayer) }
        layerBannerTimerJob = viewModelScope.launch {
            delay(LAYER_BANNER_DURATION_MS)
            _state.update { it.copy(revealedLayerBanner = null) }
        }
    }

    private fun onToggleHudLock() {
        val nextLocked = !_state.value.hudLocked
        hudAutoHideJob?.cancel()
        _state.update { it.copy(hudLocked = nextLocked, hudVisible = true) }
        if (!nextLocked) {
            scheduleHudAutoHide()
        }
    }

    private fun onSetHudVisible(visible: Boolean) {
        if (visible) {
            revealHudTemporarily()
        } else if (!_state.value.hudLocked) {
            hudAutoHideJob?.cancel()
            _state.update { it.copy(hudVisible = false) }
        }
    }

    private fun revealHudTemporarily() {
        _state.update { it.copy(hudVisible = true) }
        if (!_state.value.hudLocked) {
            scheduleHudAutoHide()
        }
    }

    private fun scheduleHudAutoHide() {
        hudAutoHideJob?.cancel()
        hudAutoHideJob = viewModelScope.launch {
            delay(HUD_AUTO_HIDE_MS)
            if (!_state.value.hudLocked && !_state.value.showRetryDialog) {
                _state.update { it.copy(hudVisible = false) }
            }
        }
    }

    private fun resolveAimPieceId(
        state: PuzzleState,
        activeLayer: com.layeredjigsaw.app.domain.model.LayerBoardState?
    ): String? {
        if (activeLayer == null) return null
        val onBoard = activeLayer.pieces.filter { it.location == PieceLocation.ON_BOARD }
        return onBoard.firstOrNull { it.id == state.lastTouchedPieceId }?.id
            ?: onBoard.lastOrNull()?.id
            ?: activeLayer.deckPieceIds.firstOrNull()
    }

    private fun onConfirmRetry() {
        autoSaveJob?.cancel()
        ghostTimerJob?.cancel()
        aimTimerJob?.cancel()
        layerBannerTimerJob?.cancel()
        hudAutoHideJob?.cancel()
        val current = _state.value
        val freshPuzzle = useCases.generatePuzzle(
            levelId = levelId,
            rank = rank,
            boardWidth = current.boardWidth,
            boardHeight = current.boardHeight,
            seed = seedProvider(),
            alphaMask = lastAlphaMask
        )
        _state.update {
            it.copy(
                puzzle = freshPuzzle,
                draggedClusterId = null,
                lastTouchedPieceId = null,
                ghostActive = false,
                ghostCharges = PuzzleState.DEFAULT_ASSIST_CHARGES,
                aimActive = false,
                aimPieceId = null,
                aimHighlightDeck = false,
                aimCharges = PuzzleState.DEFAULT_ASSIST_CHARGES,
                hudVisible = true,
                revealedLayerBanner = null,
                showRetryDialog = false,
                snapBursts = emptyList(),
                rejectionBounces = emptyList()
            )
        }
        viewModelScope.launch {
            sessionRepository.clearSession()
        }
    }

    private fun onDebugCompletePuzzle() {
        val currentPuzzle = _state.value.puzzle ?: return
        val completedLayers = currentPuzzle.layers.mapValues { (_, layer) ->
            layer.copy(
                pieces = layer.pieces.map { piece ->
                    piece.copy(
                        currentPosition = piece.targetPosition,
                        location = PieceLocation.LOCKED
                    )
                },
                deckPieceIds = emptyList(),
                isCompleted = true
            )
        }
        _state.update {
            it.copy(
                puzzle = currentPuzzle.copy(layers = completedLayers, activeLayer = LayerId.FRONT),
                draggedClusterId = null
            )
        }
        handlePuzzleVictory()
    }

    private fun scheduleAutoSave() {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(AUTO_SAVE_DEBOUNCE_MS)
            val current = _state.value
            val puzzle = current.puzzle ?: return@launch
            val savedPieces = puzzle.layers.values.flatMap { layer ->
                layer.pieces
                    .filter { it.location != PieceLocation.IN_DECK }
                    .map { piece ->
                        SavedPieceState(
                            pieceId = piece.id,
                            x = piece.currentPosition.x,
                            y = piece.currentPosition.y,
                            location = piece.location,
                            clusterId = piece.clusterId
                        )
                    }
            }
            sessionRepository.saveSession(
                SavedPuzzleSession(
                    levelId = levelId,
                    rank = rank,
                    seed = puzzle.seed,
                    activeLayer = puzzle.activeLayer,
                    ghostCharges = current.ghostCharges,
                    aimCharges = current.aimCharges,
                    autoZoomEnabled = false,
                    placedPieces = savedPieces
                )
            )
        }
    }

    private fun applySavedSession(generated: GeneratedPuzzle, saved: SavedPuzzleSession): GeneratedPuzzle {
        val savedById = saved.placedPieces.associateBy { it.pieceId }
        val restoredLayers = generated.layers.mapValues { (_, layer) ->
            val updatedPieces = layer.pieces.map { piece ->
                val restored = savedById[piece.id]
                if (restored != null) {
                    piece.copy(
                        currentPosition = BoardPoint(restored.x, restored.y),
                        location = restored.location,
                        clusterId = restored.clusterId
                    )
                } else {
                    piece
                }
            }
            val remainingDeck = layer.deckPieceIds.filterNot { it in savedById }
            val completed = remainingDeck.isEmpty() && updatedPieces.all { it.location == PieceLocation.LOCKED }
            layer.copy(pieces = updatedPieces, deckPieceIds = remainingDeck, isCompleted = completed)
        }
        val activeLayer = LayerId.entries.firstOrNull { restoredLayers[it]?.isCompleted == false } ?: LayerId.FRONT
        return generated.copy(layers = restoredLayers, activeLayer = activeLayer)
    }

    private fun emitEvent(event: PuzzleEvent) {
        viewModelScope.launch {
            _events.send(event)
        }
    }

    companion object {
        private const val AUTO_SAVE_DEBOUNCE_MS = 350L
        private const val GHOST_DURATION_MS = 3_500L
        private const val AIM_DURATION_MS = 4_000L
        private const val LAYER_BANNER_DURATION_MS = 2_400L
        private const val HUD_AUTO_HIDE_MS = 3_500L
        private const val MAX_ACTIVE_BURSTS = 12
        private const val MAX_ACTIVE_BOUNCES = 8

        fun factory(
            levelId: String,
            rank: DifficultyRank,
            levelRepository: LevelRepository,
            progressRepository: ProgressRepository,
            sessionRepository: SessionRepository,
            useCases: PuzzleUseCases,
            rewardedAdService: RewardedAdService? = null
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = PuzzleViewModel(
                levelId = levelId,
                rank = rank,
                levelRepository = levelRepository,
                progressRepository = progressRepository,
                sessionRepository = sessionRepository,
                useCases = useCases,
                rewardedAdService = rewardedAdService
            ) as T
        }
    }
}
