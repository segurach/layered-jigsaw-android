package com.layeredjigsaw.app.presentation.puzzle

import com.layeredjigsaw.app.domain.model.BoardPoint
import com.layeredjigsaw.app.domain.model.LayerBoardState
import com.layeredjigsaw.app.domain.model.PieceLocation

/**
 * Computes a deterministic cascading spawn position for pieces drawn from the deck
 * so consecutive draws never stack on the exact same pixel.
 */
object PuzzleSpawnHelper {
    private const val CASCADE_SLOTS = 6
    private const val STEP_X_RATIO = 0.28f
    private const val STEP_Y_RATIO = 0.32f
    private const val WRAP_OFFSET_X_RATIO = -0.35f
    private const val WRAP_OFFSET_Y_RATIO = 0.18f
    private const val ROW_COUNT = 3
    private const val MIN_GAP = 14f
    private const val CENTER_OFFSET = 0.5f

    fun nextCascadeSpawn(basePoint: BoardPoint, activeLayer: LayerBoardState, drawIndex: Int): BoardPoint {
        val slot = drawIndex.coerceAtLeast(0) % CASCADE_SLOTS
        val col = slot % 2
        val row = slot / 2
        val stepX = maxOf(activeLayer.pieceWidth * STEP_X_RATIO, MIN_GAP)
        val stepY = maxOf(activeLayer.pieceHeight * STEP_Y_RATIO, MIN_GAP)
        val centeredRow = row - (ROW_COUNT - 1) / 2f
        val wrapShiftX = if (drawIndex >= CASCADE_SLOTS) activeLayer.pieceWidth * WRAP_OFFSET_X_RATIO else 0f
        val wrapShiftY = if (drawIndex >= CASCADE_SLOTS) activeLayer.pieceHeight * WRAP_OFFSET_Y_RATIO else 0f
        val offsetX = (col - CENTER_OFFSET) * stepX + wrapShiftX
        val offsetY = centeredRow * stepY + wrapShiftY
        return BoardPoint(
            x = basePoint.x + offsetX - activeLayer.pieceWidth / 2f,
            y = basePoint.y + offsetY - activeLayer.pieceHeight / 2f
        )
    }

    fun countOnBoardPieces(activeLayer: LayerBoardState): Int =
        activeLayer.pieces.count { it.location == PieceLocation.ON_BOARD }
}
