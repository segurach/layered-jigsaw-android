package com.layeredjigsaw.app.presentation.puzzle

import com.layeredjigsaw.app.core.ads.AdPlacement
import com.layeredjigsaw.app.domain.model.AlphaMask
import com.layeredjigsaw.app.domain.model.BoardPoint
import com.layeredjigsaw.app.domain.model.DifficultyRank
import com.layeredjigsaw.app.domain.model.GeneratedPuzzle
import com.layeredjigsaw.app.domain.model.LayerId
import com.layeredjigsaw.app.domain.model.LevelDefinition

data class SnapBurst(
    val id: Long,
    val center: BoardPoint,
    val createdAtMillis: Long
)

data class RejectionBounce(
    val clusterId: String,
    val offsetDelta: BoardPoint,
    val createdAtMillis: Long
)

data class PuzzleState(
    val isLoading: Boolean = true,
    val level: LevelDefinition? = null,
    val rank: DifficultyRank = DifficultyRank.BRONZE,
    val puzzle: GeneratedPuzzle? = null,
    val boardWidth: Float = DEFAULT_BOARD_SIZE,
    val boardHeight: Float = DEFAULT_BOARD_SIZE,
    val draggedClusterId: String? = null,
    val lastTouchedPieceId: String? = null,
    val ghostActive: Boolean = false,
    val ghostCharges: Int = DEFAULT_ASSIST_CHARGES,
    val aimActive: Boolean = false,
    val aimPieceId: String? = null,
    val aimHighlightDeck: Boolean = false,
    val aimCharges: Int = DEFAULT_ASSIST_CHARGES,
    val hudLocked: Boolean = false,
    val hudVisible: Boolean = true,
    val revealedLayerBanner: LayerId? = null,
    val showRetryDialog: Boolean = false,
    val snapBursts: List<SnapBurst> = emptyList(),
    val rejectionBounces: List<RejectionBounce> = emptyList()
) {
    companion object {
        const val DEFAULT_BOARD_SIZE = 900f
        const val DEFAULT_ASSIST_CHARGES = 3
    }
}

sealed interface PuzzleIntent {
    data class InitializeBoard(
        val boardWidth: Float,
        val boardHeight: Float,
        val alphaMask: AlphaMask
    ) : PuzzleIntent

    data class DrawFromDeck(
        val layer: LayerId,
        val dropPosition: BoardPoint
    ) : PuzzleIntent

    data class StartDragCluster(val clusterId: String) : PuzzleIntent
    data class MoveDraggedCluster(val delta: BoardPoint) : PuzzleIntent
    data object EndDragCluster : PuzzleIntent
    data object TriggerGhost : PuzzleIntent
    data object TriggerAim : PuzzleIntent
    data class RechargeAssist(val placement: AdPlacement) : PuzzleIntent
    data object ResetCameraView : PuzzleIntent
    data object ToggleHudLock : PuzzleIntent
    data class SetHudVisible(val visible: Boolean) : PuzzleIntent
    data object RequestRetry : PuzzleIntent
    data object DismissRetry : PuzzleIntent
    data object ConfirmRetry : PuzzleIntent
    data object DebugCompletePuzzle : PuzzleIntent
    data object NavigateBack : PuzzleIntent
}

sealed interface PuzzleEvent {
    data object HapticSnap : PuzzleEvent
    data object HapticMerge : PuzzleEvent
    data object HapticReject : PuzzleEvent
    data object LayerCompleted : PuzzleEvent
    data object ResetCameraView : PuzzleEvent
    data class FocusCameraOnPoint(val boardPoint: BoardPoint) : PuzzleEvent
    data class NavigateToMuseum(val levelId: String, val rank: DifficultyRank) : PuzzleEvent
    data object NavigateBack : PuzzleEvent
}
