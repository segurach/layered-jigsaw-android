package com.layeredjigsaw.app.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.layeredjigsaw.app.domain.model.LevelDefinition
import com.layeredjigsaw.app.domain.model.LevelProgress
import com.layeredjigsaw.app.domain.model.UnlockRule
import org.junit.jupiter.api.Test

class ComputeUnlockStatusUseCaseTest {

    private val useCase = ComputeUnlockStatusUseCase()

    private fun sampleArtistLevels(): List<LevelDefinition> = (1..7).map { order ->
        LevelDefinition(
            id = "artist_$order",
            characterId = "artist",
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
            isSecret = order >= 6
        )
    }

    @Test
    fun `fresh start unlocks only level 1`() {
        val statuses = useCase(sampleArtistLevels(), emptyMap())

        assertThat(statuses.map { it.levelId to it.isUnlocked }).containsExactly(
            "artist_1" to true,
            "artist_2" to false,
            "artist_3" to false,
            "artist_4" to false,
            "artist_5" to false,
            "artist_6" to false,
            "artist_7" to false
        ).inOrder()
        assertThat(statuses[0].unlockRule).isEqualTo(UnlockRule.ALWAYS_UNLOCKED)
        assertThat(statuses[5].unlockRule).isEqualTo(UnlockRule.LEVELS_1_TO_5_TWO_STARS)
        assertThat(statuses[6].unlockRule).isEqualTo(UnlockRule.LEVELS_1_TO_6_THREE_STARS)
    }

    @Test
    fun `bronze on level N unlocks level N plus 1 up to level 5`() {
        val progress = mapOf(
            "artist_1" to LevelProgress("artist_1", bestStars = 1),
            "artist_2" to LevelProgress("artist_2", bestStars = 1)
        )

        val statuses = useCase(sampleArtistLevels(), progress)

        assertThat(statuses.filter { it.isUnlocked }.map { it.levelId })
            .containsExactly("artist_1", "artist_2", "artist_3")
            .inOrder()
    }

    @Test
    fun `secret level 6 requires at least 2 stars on all levels 1 to 5`() {
        val almostReady = (1..5).associate { i ->
            val stars = if (i == 5) 1 else 2
            "artist_$i" to LevelProgress("artist_$i", bestStars = stars)
        }
        val ready = (1..5).associate { i ->
            "artist_$i" to LevelProgress("artist_$i", bestStars = 2)
        }

        val beforeStatuses = useCase(sampleArtistLevels(), almostReady)
        val afterStatuses = useCase(sampleArtistLevels(), ready)

        assertThat(beforeStatuses.first { it.levelId == "artist_6" }.isUnlocked).isFalse()
        assertThat(afterStatuses.first { it.levelId == "artist_6" }.isUnlocked).isTrue()
        assertThat(afterStatuses.first { it.levelId == "artist_7" }.isUnlocked).isFalse()
        assertThat(useCase.computeNewlyUnlocked(sampleArtistLevels(), almostReady, ready))
            .containsExactly("artist_6")
    }

    @Test
    fun `secret level 7 requires 3 stars on all levels 1 to 6`() {
        val almostGold = (1..6).associate { i ->
            val stars = if (i == 6) 2 else 3
            "artist_$i" to LevelProgress("artist_$i", bestStars = stars)
        }
        val allGold = (1..6).associate { i ->
            "artist_$i" to LevelProgress("artist_$i", bestStars = 3)
        }

        assertThat(useCase(sampleArtistLevels(), almostGold).first { it.levelId == "artist_7" }.isUnlocked).isFalse()
        assertThat(useCase(sampleArtistLevels(), allGold).first { it.levelId == "artist_7" }.isUnlocked).isTrue()
        assertThat(useCase.computeNewlyUnlocked(sampleArtistLevels(), almostGold, allGold))
            .containsExactly("artist_7")
    }
}
