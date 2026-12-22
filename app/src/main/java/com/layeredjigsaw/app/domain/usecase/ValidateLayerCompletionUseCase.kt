package com.layeredjigsaw.app.domain.usecase

import com.layeredjigsaw.app.domain.model.GeneratedPuzzle
import com.layeredjigsaw.app.domain.model.LayerBoardState
import com.layeredjigsaw.app.domain.model.LayerId
import com.layeredjigsaw.app.domain.model.PieceLocation

data class LayerValidationResult(
    val puzzle: GeneratedPuzzle,
    val layerJustCompleted: Boolean,
    val puzzleCompleted: Boolean
)

class ValidateLayerCompletionUseCase {

    operator fun invoke(puzzle: GeneratedPuzzle, updatedLayer: LayerBoardState): LayerValidationResult {
        val wasAlreadyCompleted = puzzle.layers[updatedLayer.layer]?.isCompleted == true
        val isNowCompleted = updatedLayer.deckPieceIds.isEmpty() &&
            updatedLayer.pieces.all { it.location == PieceLocation.LOCKED }

        val finalizedLayer = updatedLayer.copy(isCompleted = isNowCompleted)
        val updatedLayers = puzzle.layers.toMutableMap().apply {
            put(finalizedLayer.layer, finalizedLayer)
        }

        val nextActiveLayer = LayerId.entries.firstOrNull { layerId ->
            updatedLayers[layerId]?.isCompleted == false
        } ?: LayerId.FRONT

        val isPuzzleCompleted = LayerId.entries.all { layerId ->
            updatedLayers[layerId]?.isCompleted == true
        }

        return LayerValidationResult(
            puzzle = puzzle.copy(
                layers = updatedLayers,
                activeLayer = nextActiveLayer
            ),
            layerJustCompleted = !wasAlreadyCompleted && isNowCompleted,
            puzzleCompleted = isPuzzleCompleted
        )
    }
}
