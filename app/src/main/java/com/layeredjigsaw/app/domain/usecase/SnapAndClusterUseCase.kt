package com.layeredjigsaw.app.domain.usecase

import com.layeredjigsaw.app.domain.model.BoardPoint
import com.layeredjigsaw.app.domain.model.GridCoord
import com.layeredjigsaw.app.domain.model.LayerBoardState
import com.layeredjigsaw.app.domain.model.PieceBorders
import com.layeredjigsaw.app.domain.model.PieceLocation
import com.layeredjigsaw.app.domain.model.PuzzlePiece

data class DropResult(
    val layer: LayerBoardState,
    val snappedToTarget: Boolean,
    val mergedClusterIds: Set<String>,
    val lockedPieceIds: Set<String>
) {
    companion object {
        fun noOp(layer: LayerBoardState): DropResult = DropResult(
            layer = layer,
            snappedToTarget = false,
            mergedClusterIds = emptySet(),
            lockedPieceIds = emptySet()
        )
    }
}

class SnapAndClusterUseCase {

    /**
     * Draws a piece from the deck onto the sorting mat without auto-snapping it onto the board,
     * so players always place pieces intentionally.
     */
    fun drawFromDeckToMat(layer: LayerBoardState, pieceId: String, spawnPosition: BoardPoint): LayerBoardState {
        if (layer.pieces.none { it.id == pieceId && it.location == PieceLocation.IN_DECK }) {
            return layer
        }
        val updatedPieces = layer.pieces.map { piece ->
            if (piece.id == pieceId) {
                piece.copy(
                    currentPosition = spawnPosition,
                    location = PieceLocation.ON_BOARD
                )
            } else {
                piece
            }
        }
        return layer.copy(
            pieces = updatedPieces,
            deckPieceIds = layer.deckPieceIds.filterNot { it == pieceId }
        )
    }

    fun placeFromDeck(
        layer: LayerBoardState,
        pieceId: String,
        dropPosition: BoardPoint,
        snapThresholdRatio: Float = DEFAULT_SNAP_THRESHOLD_RATIO,
        clusterThresholdRatio: Float = DEFAULT_CLUSTER_THRESHOLD_RATIO
    ): DropResult {
        val targetPiece = layer.pieces.firstOrNull { it.id == pieceId && it.location == PieceLocation.IN_DECK }
            ?: return DropResult.noOp(layer)

        val updatedPieces = layer.pieces.map { piece ->
            if (piece.id == pieceId) {
                piece.copy(
                    currentPosition = dropPosition,
                    location = PieceLocation.ON_BOARD
                )
            } else {
                piece
            }
        }
        val boardLayer = layer.copy(
            pieces = updatedPieces,
            deckPieceIds = layer.deckPieceIds.filterNot { it == pieceId }
        )
        return dropCluster(
            layer = boardLayer,
            clusterId = targetPiece.clusterId,
            snapThresholdRatio = snapThresholdRatio,
            clusterThresholdRatio = clusterThresholdRatio
        )
    }

    fun moveCluster(layer: LayerBoardState, clusterId: String, delta: BoardPoint): LayerBoardState {
        val updatedPieces = layer.pieces.map { piece ->
            if (piece.clusterId == clusterId && piece.location == PieceLocation.ON_BOARD) {
                piece.copy(currentPosition = piece.currentPosition + delta)
            } else {
                piece
            }
        }
        return layer.copy(pieces = updatedPieces)
    }

    fun dropCluster(
        layer: LayerBoardState,
        clusterId: String,
        snapThresholdRatio: Float = DEFAULT_SNAP_THRESHOLD_RATIO,
        clusterThresholdRatio: Float = DEFAULT_CLUSTER_THRESHOLD_RATIO
    ): DropResult {
        val activeCluster = layer.pieces.filter {
            it.clusterId == clusterId && it.location == PieceLocation.ON_BOARD
        }
        val snapThreshold = layer.pieceWidth * snapThresholdRatio
        return when {
            activeCluster.isEmpty() -> DropResult.noOp(layer)
            isWithinTargetSnap(activeCluster, snapThreshold) ->
                lockCluster(layer, clusterId, mergedClusterIds = emptySet())
            else -> resolveMergeAndSnap(
                layer = layer,
                clusterId = clusterId,
                snapThreshold = snapThreshold,
                clusterThreshold = layer.pieceWidth * clusterThresholdRatio
            )
        }
    }

    private fun resolveMergeAndSnap(
        layer: LayerBoardState,
        clusterId: String,
        snapThreshold: Float,
        clusterThreshold: Float
    ): DropResult {
        val mergeOutcome = mergeAdjacentClusters(layer, clusterId, clusterThreshold)
        val mergedPieces = mergeOutcome.layer.pieces.filter {
            it.clusterId == mergeOutcome.resultingClusterId && it.location == PieceLocation.ON_BOARD
        }
        return when {
            mergeOutcome.mergedClusterIds.isEmpty() -> DropResult.noOp(layer)
            isWithinTargetSnap(mergedPieces, snapThreshold) -> lockCluster(
                layer = mergeOutcome.layer,
                clusterId = mergeOutcome.resultingClusterId,
                mergedClusterIds = mergeOutcome.mergedClusterIds
            )
            else -> DropResult(
                layer = mergeOutcome.layer,
                snappedToTarget = false,
                mergedClusterIds = mergeOutcome.mergedClusterIds,
                lockedPieceIds = emptySet()
            )
        }
    }

    fun isClusterInsideBoard(
        layer: LayerBoardState,
        clusterId: String,
        boardWidth: Float,
        boardHeight: Float
    ): Boolean {
        val halfW = layer.pieceWidth / 2f
        val halfH = layer.pieceHeight / 2f
        return layer.pieces.any { piece ->
            piece.clusterId == clusterId &&
                piece.location == PieceLocation.ON_BOARD &&
                (piece.currentPosition.x + halfW) in 0f..boardWidth &&
                (piece.currentPosition.y + halfH) in 0f..boardHeight
        }
    }

    private fun isWithinTargetSnap(clusterPieces: List<PuzzlePiece>, snapThreshold: Float): Boolean =
        clusterPieces.any { piece -> piece.currentPosition.distanceTo(piece.targetPosition) <= snapThreshold }

    private fun lockCluster(layer: LayerBoardState, clusterId: String, mergedClusterIds: Set<String>): DropResult {
        val lockedIds = mutableSetOf<String>()
        val snappedPieces = layer.pieces.map { piece ->
            if (piece.clusterId == clusterId && piece.location == PieceLocation.ON_BOARD) {
                lockedIds.add(piece.id)
                piece.copy(
                    currentPosition = piece.targetPosition,
                    location = PieceLocation.LOCKED,
                    borders = PieceBorders(top = false, right = false, bottom = false, left = false)
                )
            } else {
                piece
            }
        }
        return DropResult(
            layer = layer.copy(pieces = snappedPieces),
            snappedToTarget = true,
            mergedClusterIds = mergedClusterIds,
            lockedPieceIds = lockedIds
        )
    }

    private fun mergeAdjacentClusters(
        layer: LayerBoardState,
        draggedClusterId: String,
        clusterThreshold: Float
    ): MergeOutcome {
        val draggedPieces = layer.pieces.filter {
            it.clusterId == draggedClusterId && it.location == PieceLocation.ON_BOARD
        }
        val candidateOthers = layer.pieces.filter {
            it.clusterId != draggedClusterId && it.location == PieceLocation.ON_BOARD
        }

        val matchingClusters = linkedMapOf<String, BoardPoint>()
        for (dragged in draggedPieces) {
            for (other in candidateOthers) {
                if (!dragged.coord.isAdjacentTo(other.coord)) continue
                val expectedDraggedPos = other.currentPosition + (dragged.targetPosition - other.targetPosition)
                if (dragged.currentPosition.distanceTo(expectedDraggedPos) <= clusterThreshold) {
                    matchingClusters.putIfAbsent(other.clusterId, expectedDraggedPos - dragged.currentPosition)
                }
            }
        }

        if (matchingClusters.isEmpty()) {
            return MergeOutcome(layer, draggedClusterId, emptySet())
        }

        val anchorClusterId = matchingClusters.keys.first()
        val allMergedIds = matchingClusters.keys + draggedClusterId
        val anchorPiece = candidateOthers.first { it.clusterId == anchorClusterId }

        val realignedPieces = layer.pieces.map { piece ->
            val shouldMerge = piece.clusterId in allMergedIds && piece.location == PieceLocation.ON_BOARD
            if (shouldMerge) {
                val alignedPos = anchorPiece.currentPosition + (piece.targetPosition - anchorPiece.targetPosition)
                piece.copy(
                    currentPosition = alignedPos,
                    clusterId = anchorClusterId
                )
            } else {
                piece
            }
        }

        val withBorders = recomputeClusterBorders(realignedPieces, anchorClusterId)
        return MergeOutcome(
            layer = layer.copy(pieces = withBorders),
            resultingClusterId = anchorClusterId,
            mergedClusterIds = allMergedIds
        )
    }

    private fun recomputeClusterBorders(pieces: List<PuzzlePiece>, clusterId: String): List<PuzzlePiece> {
        val clusterCoords = pieces
            .asSequence()
            .filter { it.clusterId == clusterId }
            .map { it.coord }
            .toSet()

        return pieces.map { piece ->
            if (piece.clusterId != clusterId) {
                piece
            } else {
                val c = piece.coord
                piece.copy(
                    borders = PieceBorders(
                        top = GridCoord(c.col, c.row - 1) !in clusterCoords,
                        right = GridCoord(c.col + 1, c.row) !in clusterCoords,
                        bottom = GridCoord(c.col, c.row + 1) !in clusterCoords,
                        left = GridCoord(c.col - 1, c.row) !in clusterCoords
                    )
                )
            }
        }
    }

    private data class MergeOutcome(
        val layer: LayerBoardState,
        val resultingClusterId: String,
        val mergedClusterIds: Set<String>
    )

    companion object {
        const val DEFAULT_SNAP_THRESHOLD_RATIO = 0.25f
        const val SILVER_SNAP_THRESHOLD_RATIO = 0.20f
        const val GOLD_SNAP_THRESHOLD_RATIO = 0.15f
        const val DEFAULT_CLUSTER_THRESHOLD_RATIO = 0.10f
        const val BRONZE_CLUSTER_THRESHOLD_RATIO = 0.24f
        const val SILVER_CLUSTER_THRESHOLD_RATIO = 0.20f
        const val GOLD_CLUSTER_THRESHOLD_RATIO = 0.18f

        fun snapThresholdRatioFor(rank: com.layeredjigsaw.app.domain.model.DifficultyRank): Float = when (rank) {
            com.layeredjigsaw.app.domain.model.DifficultyRank.BRONZE -> DEFAULT_SNAP_THRESHOLD_RATIO
            com.layeredjigsaw.app.domain.model.DifficultyRank.SILVER -> SILVER_SNAP_THRESHOLD_RATIO
            com.layeredjigsaw.app.domain.model.DifficultyRank.GOLD -> GOLD_SNAP_THRESHOLD_RATIO
        }

        fun clusterThresholdRatioFor(rank: com.layeredjigsaw.app.domain.model.DifficultyRank): Float = when (rank) {
            com.layeredjigsaw.app.domain.model.DifficultyRank.BRONZE -> BRONZE_CLUSTER_THRESHOLD_RATIO
            com.layeredjigsaw.app.domain.model.DifficultyRank.SILVER -> SILVER_CLUSTER_THRESHOLD_RATIO
            com.layeredjigsaw.app.domain.model.DifficultyRank.GOLD -> GOLD_CLUSTER_THRESHOLD_RATIO
        }
    }
}
