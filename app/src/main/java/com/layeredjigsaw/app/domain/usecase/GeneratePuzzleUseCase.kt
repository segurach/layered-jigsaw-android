package com.layeredjigsaw.app.domain.usecase

import com.layeredjigsaw.app.domain.model.AlphaMask
import com.layeredjigsaw.app.domain.model.BoardPoint
import com.layeredjigsaw.app.domain.model.DifficultyRank
import com.layeredjigsaw.app.domain.model.FullOpaqueAlphaMask
import com.layeredjigsaw.app.domain.model.GeneratedPuzzle
import com.layeredjigsaw.app.domain.model.GridCoord
import com.layeredjigsaw.app.domain.model.LayerBoardState
import com.layeredjigsaw.app.domain.model.LayerId
import com.layeredjigsaw.app.domain.model.PieceBorders
import com.layeredjigsaw.app.domain.model.PieceLocation
import com.layeredjigsaw.app.domain.model.PuzzlePiece
import kotlin.random.Random

class GeneratePuzzleUseCase {

    operator fun invoke(
        levelId: String,
        rank: DifficultyRank,
        boardWidth: Float,
        boardHeight: Float,
        seed: Long,
        alphaMask: AlphaMask = FullOpaqueAlphaMask,
        minOpaqueRatio: Float = DEFAULT_MIN_OPAQUE_RATIO
    ): GeneratedPuzzle {
        require(levelId.isNotBlank()) { "levelId must not be blank" }
        require(boardWidth > 0f) { "boardWidth must be positive" }
        require(boardHeight > 0f) { "boardHeight must be positive" }
        require(minOpaqueRatio in 0f..1f) { "minOpaqueRatio must be in [0, 1]" }

        val random = Random(seed)
        val gridSize = rank.gridSize
        val pieceWidth = boardWidth / gridSize
        val pieceHeight = boardHeight / gridSize

        val layers = LayerId.entries.associateWith { layer ->
            buildLayerState(
                levelId = levelId,
                layer = layer,
                gridSize = gridSize,
                pieceWidth = pieceWidth,
                pieceHeight = pieceHeight,
                alphaMask = alphaMask,
                minOpaqueRatio = minOpaqueRatio,
                random = random
            )
        }

        val initialActiveLayer = LayerId.entries.firstOrNull { layer ->
            layers[layer]?.isCompleted == false
        } ?: LayerId.FRONT

        return GeneratedPuzzle(
            levelId = levelId,
            rank = rank,
            seed = seed,
            layers = layers,
            activeLayer = initialActiveLayer
        )
    }

    @Suppress("LongParameterList")
    private fun buildLayerState(
        levelId: String,
        layer: LayerId,
        gridSize: Int,
        pieceWidth: Float,
        pieceHeight: Float,
        alphaMask: AlphaMask,
        minOpaqueRatio: Float,
        random: Random
    ): LayerBoardState {
        val pieces = mutableListOf<PuzzlePiece>()
        for (row in 0 until gridSize) {
            for (col in 0 until gridSize) {
                val ratio = alphaMask.opaqueRatio(layer, col, row, gridSize)
                if (ratio >= minOpaqueRatio) {
                    val pieceId = "${levelId}_${layer.name.lowercase()}_${col}_$row"
                    pieces.add(
                        PuzzlePiece(
                            id = pieceId,
                            layer = layer,
                            coord = GridCoord(col = col, row = row),
                            targetPosition = BoardPoint(x = col * pieceWidth, y = row * pieceHeight),
                            currentPosition = BoardPoint.ZERO,
                            location = PieceLocation.IN_DECK,
                            clusterId = pieceId,
                            borders = PieceBorders()
                        )
                    )
                }
            }
        }

        val shuffledDeck = pieces.map { it.id }.shuffled(random)
        return LayerBoardState(
            layer = layer,
            gridSize = gridSize,
            pieceWidth = pieceWidth,
            pieceHeight = pieceHeight,
            pieces = pieces,
            deckPieceIds = shuffledDeck,
            isCompleted = pieces.isEmpty()
        )
    }

    companion object {
        const val DEFAULT_MIN_OPAQUE_RATIO = 0.001f
    }
}
