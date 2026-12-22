package com.layeredjigsaw.app.domain.model

import kotlin.math.abs
import kotlin.math.hypot

enum class DifficultyRank(val stars: Int, val gridSize: Int) {
    BRONZE(stars = 1, gridSize = 3),
    SILVER(stars = 2, gridSize = 5),
    GOLD(stars = 3, gridSize = 8)
}

enum class LayerId(val index: Int) {
    BACK(0),
    MIDDLE(1),
    FRONT(2);

    fun next(): LayerId? = entries.firstOrNull { it.index == index + 1 }
}

data class GridCoord(val col: Int, val row: Int) {
    fun manhattanDistanceTo(other: GridCoord): Int = abs(col - other.col) + abs(row - other.row)

    fun isAdjacentTo(other: GridCoord): Boolean = manhattanDistanceTo(other) == 1
}

data class BoardPoint(val x: Float, val y: Float) {
    fun distanceTo(other: BoardPoint): Float = hypot(x - other.x, y - other.y)

    operator fun plus(delta: BoardPoint): BoardPoint = BoardPoint(x + delta.x, y + delta.y)

    operator fun minus(other: BoardPoint): BoardPoint = BoardPoint(x - other.x, y - other.y)

    companion object {
        val ZERO = BoardPoint(0f, 0f)
    }
}

data class PieceBorders(
    val top: Boolean = true,
    val right: Boolean = true,
    val bottom: Boolean = true,
    val left: Boolean = true
)

enum class PieceLocation {
    IN_DECK,
    ON_BOARD,
    LOCKED
}

data class PuzzlePiece(
    val id: String,
    val layer: LayerId,
    val coord: GridCoord,
    val targetPosition: BoardPoint,
    val currentPosition: BoardPoint = BoardPoint.ZERO,
    val location: PieceLocation = PieceLocation.IN_DECK,
    val clusterId: String = id,
    val borders: PieceBorders = PieceBorders()
)

data class LayerBoardState(
    val layer: LayerId,
    val gridSize: Int,
    val pieceWidth: Float,
    val pieceHeight: Float,
    val pieces: List<PuzzlePiece>,
    val deckPieceIds: List<String>,
    val isCompleted: Boolean
)

data class GeneratedPuzzle(
    val levelId: String,
    val rank: DifficultyRank,
    val seed: Long,
    val layers: Map<LayerId, LayerBoardState>,
    val activeLayer: LayerId
)
