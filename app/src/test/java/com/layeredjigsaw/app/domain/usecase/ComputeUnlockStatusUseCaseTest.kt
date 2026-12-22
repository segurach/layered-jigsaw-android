package com.layeredjigsaw.app.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.layeredjigsaw.app.domain.model.LevelDefinition
import com.layeredjigsaw.app.domain.model.LevelProgress
import com.layeredjigsaw.app.domain.model.UnlockRule
import org.junit.jupiter.api.Test

class ComputeUnlockStatusUseCaseTest {

    private val useCase = ComputeUnlockStatusUseCase()

    private fun sampleSketchbookLevels(): List<LevelDefinition> = (1..6).map { order ->
        LevelDefinition(
            id = "japan_$order",
            characterId = "japan",
            orderIndex = order,
            title = "Tableau $order",
            narrativeText = "",
            themeColorHex = "#F9F7F2",
            uiColorHex = "#3F3F3F",
            backLayerAsset = "",
            middleLayerAsset = "",
            frontLayerAsset = "",
            museumVideoAsset = null,
            musicBackAsset = null,
            musicMiddleAsset = null,
            musicFrontAsset = null,
            isSecret = order >= 5
        )
    }

    @Test
    fun `fresh start unlocks only level 1`() {
        val statuses = useCase(sampleSketchbookLevels(), emptyMap())

        assertThat(statuses.map { it.levelId to it.isUnlocked }).containsExactly(
            "japan_1" to true,
            "japan_2" to false,
            "japan_3" to false,
            "japan_4" to false,
            "japan_5" to false,
            "japan_6" to false
        ).inOrder()
        assertThat(statuses[0].unlockRule).isEqualTo(UnlockRule.ALWAYS_UNLOCKED)
        assertThat(statuses[4].unlockRule).isEqualTo(UnlockRule.LEVELS_1_TO_4_TWO_STARS)
        assertThat(statuses[5].unlockRule).isEqualTo(UnlockRule.LEVELS_1_TO_5_THREE_STARS)
    }

    @Test
    fun `bronze on level N unlocks level N plus 1 up to level 4`() {
        val progress = mapOf(
            "japan_1" to LevelProgress("japan_1", bestStars = 1),
            "japan_2" to LevelProgress("japan_2", bestStars = 1)
        )

        val statuses = useCase(sampleSketchbookLevels(), progress)

        assertThat(statuses.filter { it.isUnlocked }.map { it.levelId })
            .containsExactly("japan_1", "japan_2", "japan_3")
            .inOrder()
    }

    @Test
    fun `secret level 5 requires at least 2 stars on all levels 1 to 4`() {
        val almostReady = (1..4).associate { i ->
            val stars = if (i == 4) 1 else 2
            "japan_$i" to LevelProgress("japan_$i", bestStars = stars)
        }
        val ready = (1..4).associate { i ->
            "japan_$i" to LevelProgress("japan_$i", bestStars = 2)
        }

        val beforeStatuses = useCase(sampleSketchbookLevels(), almostReady)
        val afterStatuses = useCase(sampleSketchbookLevels(), ready)

        assertThat(beforeStatuses.first { it.levelId == "japan_5" }.isUnlocked).isFalse()
        assertThat(afterStatuses.first { it.levelId == "japan_5" }.isUnlocked).isTrue()
        assertThat(afterStatuses.first { it.levelId == "japan_6" }.isUnlocked).isFalse()
        assertThat(useCase.computeNewlyUnlocked(sampleSketchbookLevels(), almostReady, ready))
            .containsExactly("japan_5")
    }

    @Test
    fun `golden bonus level 6 requires 3 stars on all levels 1 to 5`() {
        val almostGold = (1..5).associate { i ->
            val stars = if (i == 5) 2 else 3
            "japan_$i" to LevelProgress("japan_$i", bestStars = stars)
        }
        val allGold = (1..5).associate { i ->
            "japan_$i" to LevelProgress("japan_$i", bestStars = 3)
        }

        assertThat(useCase(sampleSketchbookLevels(), almostGold).first { it.levelId == "japan_6" }.isUnlocked).isFalse()
        assertThat(useCase(sampleSketchbookLevels(), allGold).first { it.levelId == "japan_6" }.isUnlocked).isTrue()
        assertThat(useCase.computeNewlyUnlocked(sampleSketchbookLevels(), almostGold, allGold))
            .containsExactly("japan_6")
    }
}
