package com.layeredjigsaw.app.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.layeredjigsaw.app.domain.model.AlphaMask
import com.layeredjigsaw.app.domain.model.DifficultyRank
import com.layeredjigsaw.app.domain.model.LayerId
import com.layeredjigsaw.app.domain.model.PieceLocation
import org.junit.jupiter.api.Test

class ValidateLayerCompletionUseCaseTest {

    private val generatePuzzle = GeneratePuzzleUseCase()
    private val validateLayer = ValidateLayerCompletionUseCase()

    @Test
    fun `completing back layer advances active layer to middle`() {
        val onePiecePerLayer = AlphaMask { _, col, row, _ -> if (col == 0 && row == 0) 1f else 0f }
        val puzzle = generatePuzzle("lvl_1", DifficultyRank.BRONZE, 300f, 300f, seed = 1L, alphaMask = onePiecePerLayer)
        val backLayer = requireNotNull(puzzle.layers[LayerId.BACK])

        val completedBack = backLayer.copy(
            pieces = backLayer.pieces.map { it.copy(location = PieceLocation.LOCKED) },
            deckPieceIds = emptyList()
        )

        val result = validateLayer(puzzle, completedBack)

        assertThat(result.layerJustCompleted).isTrue()
        assertThat(result.puzzleCompleted).isFalse()
        assertThat(result.puzzle.activeLayer).isEqualTo(LayerId.MIDDLE)
        assertThat(result.puzzle.layers[LayerId.BACK]?.isCompleted).isTrue()
    }

    @Test
    fun `completing all three layers marks entire puzzle as completed`() {
        val onePiecePerLayer = AlphaMask { _, col, row, _ -> if (col == 0 && row == 0) 1f else 0f }
        var puzzle = generatePuzzle("lvl_1", DifficultyRank.BRONZE, 300f, 300f, seed = 1L, alphaMask = onePiecePerLayer)

        var lastResult: LayerValidationResult? = null
        for (layerId in LayerId.entries) {
            val layer = requireNotNull(puzzle.layers[layerId])
            val lockedLayer = layer.copy(
                pieces = layer.pieces.map { it.copy(location = PieceLocation.LOCKED) },
                deckPieceIds = emptyList()
            )
            lastResult = validateLayer(puzzle, lockedLayer)
            puzzle = lastResult.puzzle
        }

        assertThat(lastResult?.layerJustCompleted).isTrue()
        assertThat(lastResult?.puzzleCompleted).isTrue()
        assertThat(puzzle.layers.values.all { it.isCompleted }).isTrue()
    }
}
