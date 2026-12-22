package com.layeredjigsaw.app.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.layeredjigsaw.app.domain.model.AlphaMask
import com.layeredjigsaw.app.domain.model.BoardPoint
import com.layeredjigsaw.app.domain.model.DifficultyRank
import com.layeredjigsaw.app.domain.model.GridCoord
import com.layeredjigsaw.app.domain.model.LayerId
import com.layeredjigsaw.app.domain.model.PieceLocation
import org.junit.jupiter.api.Test

class GeneratePuzzleUseCaseTest {

    private val useCase = GeneratePuzzleUseCase()

    @Test
    fun `generates expected piece counts for Bronze Silver and Gold ranks`() {
        val bronze = useCase("lvl_1", DifficultyRank.BRONZE, 900f, 900f, seed = 42L)
        val silver = useCase("lvl_1", DifficultyRank.SILVER, 1000f, 1000f, seed = 42L)
        val gold = useCase("lvl_1", DifficultyRank.GOLD, 800f, 800f, seed = 42L)

        assertThat(bronze.layers[LayerId.BACK]?.pieces).hasSize(9)
        assertThat(silver.layers[LayerId.BACK]?.pieces).hasSize(25)
        assertThat(gold.layers[LayerId.BACK]?.pieces).hasSize(64)
        assertThat(bronze.layers[LayerId.BACK]?.pieceWidth).isEqualTo(300f)
        assertThat(gold.layers[LayerId.BACK]?.pieceHeight).isEqualTo(100f)
    }

    @Test
    fun `same seed produces identical deterministic puzzle and deck order`() {
        val first = useCase("lvl_1", DifficultyRank.SILVER, 1000f, 1000f, seed = 12345L)
        val second = useCase("lvl_1", DifficultyRank.SILVER, 1000f, 1000f, seed = 12345L)

        assertThat(first).isEqualTo(second)
    }

    @Test
    fun `different seeds produce different deck orders`() {
        val first = useCase("lvl_1", DifficultyRank.SILVER, 1000f, 1000f, seed = 100L)
        val second = useCase("lvl_1", DifficultyRank.SILVER, 1000f, 1000f, seed = 200L)

        assertThat(first.layers[LayerId.BACK]?.deckPieceIds)
            .isNotEqualTo(second.layers[LayerId.BACK]?.deckPieceIds)
    }

    @Test
    fun `alpha skipping excludes cells below min opaque ratio`() {
        val mask = AlphaMask { layer, col, row, _ ->
            when {
                layer == LayerId.MIDDLE && col == 0 && row == 0 -> 0.0005f
                layer == LayerId.MIDDLE && col == 1 && row == 1 -> 0.001f
                layer == LayerId.MIDDLE -> 0f
                else -> 1f
            }
        }

        val puzzle = useCase(
            levelId = "lvl_2",
            rank = DifficultyRank.BRONZE,
            boardWidth = 600f,
            boardHeight = 600f,
            seed = 7L,
            alphaMask = mask
        )

        val middleLayer = requireNotNull(puzzle.layers[LayerId.MIDDLE])
        assertThat(middleLayer.pieces).hasSize(1)
        val keptPiece = middleLayer.pieces.single()
        assertThat(keptPiece.coord).isEqualTo(GridCoord(col = 1, row = 1))
        assertThat(keptPiece.targetPosition).isEqualTo(BoardPoint(x = 200f, y = 200f))
        assertThat(keptPiece.location).isEqualTo(PieceLocation.IN_DECK)
        assertThat(middleLayer.deckPieceIds).containsExactly(keptPiece.id)
    }

    @Test
    fun `empty back layer is marked completed and active layer advances to middle`() {
        val mask = AlphaMask { layer, _, _, _ ->
            if (layer == LayerId.BACK) 0f else 1f
        }

        val puzzle = useCase(
            levelId = "lvl_3",
            rank = DifficultyRank.BRONZE,
            boardWidth = 300f,
            boardHeight = 300f,
            seed = 99L,
            alphaMask = mask
        )

        assertThat(puzzle.layers[LayerId.BACK]?.isCompleted).isTrue()
        assertThat(puzzle.layers[LayerId.MIDDLE]?.isCompleted).isFalse()
        assertThat(puzzle.activeLayer).isEqualTo(LayerId.MIDDLE)
    }
}
