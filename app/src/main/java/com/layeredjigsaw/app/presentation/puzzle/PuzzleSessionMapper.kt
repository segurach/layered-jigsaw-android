package com.layeredjigsaw.app.presentation.puzzle

import com.layeredjigsaw.app.domain.model.BoardPoint
import com.layeredjigsaw.app.domain.model.DifficultyRank
import com.layeredjigsaw.app.domain.model.GeneratedPuzzle
import com.layeredjigsaw.app.domain.model.LayerId
import com.layeredjigsaw.app.domain.model.PieceLocation
import com.layeredjigsaw.app.domain.model.SavedPieceState
import com.layeredjigsaw.app.domain.model.SavedPuzzleSession

internal object PuzzleSessionMapper {

    fun buildSession(
        levelId: String,
        rank: DifficultyRank,
        state: PuzzleState,
        puzzle: GeneratedPuzzle
    ): SavedPuzzleSession {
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
        return SavedPuzzleSession(
            levelId = levelId,
            rank = rank,
            seed = puzzle.seed,
            activeLayer = puzzle.activeLayer,
            ghostCharges = state.ghostCharges,
            aimCharges = state.aimCharges,
            ghostRechargesUsed = state.ghostRechargesUsed,
            aimRechargesUsed = state.aimRechargesUsed,
            autoZoomEnabled = false,
            placedPieces = savedPieces
        )
    }

    fun applySavedSession(generated: GeneratedPuzzle, saved: SavedPuzzleSession): GeneratedPuzzle {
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
}
