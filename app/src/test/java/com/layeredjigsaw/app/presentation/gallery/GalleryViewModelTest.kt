package com.layeredjigsaw.app.presentation.gallery

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.layeredjigsaw.app.domain.model.CharacterDefinition
import com.layeredjigsaw.app.domain.model.DifficultyRank
import com.layeredjigsaw.app.domain.model.LevelDefinition
import com.layeredjigsaw.app.domain.model.LevelProgress
import com.layeredjigsaw.app.domain.model.PendingReward
import com.layeredjigsaw.app.domain.repository.LevelRepository
import com.layeredjigsaw.app.domain.repository.ProgressRepository
import com.layeredjigsaw.app.domain.usecase.ComputeUnlockStatusUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GalleryViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads levels with unlock status and highlights pending rewards`() = runTest(testDispatcher) {
        val progressRepo = FakeProgressRepository(
            initialProgress = mapOf("artist_1" to LevelProgress("artist_1", bestStars = 1)),
            initialRewards = listOf(
                PendingReward(
                    levelId = "artist_1",
                    previousStars = 0,
                    newStars = 1,
                    newlyUnlockedLevelIds = setOf("artist_2")
                )
            )
        )
        val viewModel = GalleryViewModel(
            characterId = "artist",
            levelRepository = FakeLevelRepository(sampleCharacter()),
            progressRepository = progressRepo,
            computeUnlockStatus = ComputeUnlockStatusUseCase()
        )
        advanceUntilIdle()

        val state = viewModel.state.value
        assertThat(state.isLoading).isFalse()
        assertThat(state.levels[0].isUnlocked).isTrue()
        assertThat(state.levels[0].newlyEarnedStars).isEqualTo(1)
        assertThat(state.levels[0].previewAsset).isEqualTo("puzzles/artist/level_01_back.webp")
        assertThat(state.levels[0].middleLayerAsset).isEqualTo("puzzles/artist/level_01_middle.webp")
        assertThat(state.levels[0].frontLayerAsset).isEqualTo("puzzles/artist/level_01_front.webp")
        assertThat(state.levels[1].isUnlocked).isTrue()
        assertThat(state.levels[1].isNewlyUnlocked).isTrue()
        assertThat(state.levels[2].isUnlocked).isFalse()

        viewModel.handleIntent(GalleryIntent.ConsumePendingRewards)
        advanceUntilIdle()
        assertThat(viewModel.state.value.pendingRewards).isEmpty()
    }

    @Test
    fun `selecting unlocked level opens detail sheet and StartLevel emits navigation event`() =
        runTest(testDispatcher) {
            val viewModel = GalleryViewModel(
                characterId = "artist",
                levelRepository = FakeLevelRepository(sampleCharacter()),
                progressRepository = FakeProgressRepository(emptyMap(), emptyList()),
                computeUnlockStatus = ComputeUnlockStatusUseCase()
            )
            advanceUntilIdle()

            viewModel.handleIntent(GalleryIntent.SelectLevel("artist_2"))
            assertThat(viewModel.state.value.selectedLevel).isNull()

            viewModel.handleIntent(GalleryIntent.SelectLevel("artist_1"))
            assertThat(viewModel.state.value.selectedLevel?.id).isEqualTo("artist_1")

            viewModel.events.test {
                viewModel.handleIntent(GalleryIntent.StartLevel("artist_1", DifficultyRank.SILVER))
                advanceUntilIdle()

                assertThat(awaitItem())
                    .isEqualTo(GalleryEvent.NavigateToPuzzle("artist_1", DifficultyRank.SILVER))
                assertThat(viewModel.state.value.selectedLevel).isNull()
                expectNoEvents()
            }
        }

    private fun sampleCharacter(): CharacterDefinition = CharacterDefinition(
        id = "artist",
        name = "L'Artiste",
        subtitle = "Atelier",
        portraitAsset = "puzzles/artist/portrait.webp",
        isAvailable = true,
        levels = (1..3).map { order ->
            LevelDefinition(
                id = "artist_$order",
                characterId = "artist",
                orderIndex = order,
                title = "Tableau $order",
                narrativeText = "",
                themeColorHex = "#F9F7F2",
                uiColorHex = "#3F3F3F",
                backLayerAsset = "puzzles/artist/level_01_back.webp",
                middleLayerAsset = "puzzles/artist/level_01_middle.webp",
                frontLayerAsset = "puzzles/artist/level_01_front.webp",
                museumVideoAsset = "videos/artist_level_01.mp4",
                musicBackAsset = null,
                musicMiddleAsset = null,
                musicFrontAsset = null,
                isSecret = false
            )
        }
    )

    private class FakeLevelRepository(
        private val character: CharacterDefinition
    ) : LevelRepository {
        override suspend fun loadCharacters(): List<CharacterDefinition> = listOf(character)
    }

    private class FakeProgressRepository(
        initialProgress: Map<String, LevelProgress>,
        initialRewards: List<PendingReward>
    ) : ProgressRepository {
        private val progress = MutableStateFlow(initialProgress)
        private val rewards = MutableStateFlow(initialRewards)

        override val progressFlow: Flow<Map<String, LevelProgress>> = progress
        override val pendingRewardsFlow: Flow<List<PendingReward>> = rewards

        override suspend fun recordLevelCompletion(
            levelId: String,
            rank: DifficultyRank,
            newlyUnlockedLevelIds: Set<String>
        ) = Unit

        override suspend fun consumePendingRewards() {
            rewards.value = emptyList()
        }
    }
}
