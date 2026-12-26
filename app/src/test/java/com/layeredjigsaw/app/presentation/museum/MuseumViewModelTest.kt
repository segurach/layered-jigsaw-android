package com.layeredjigsaw.app.presentation.museum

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
class MuseumViewModelTest {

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
    fun `loads level narrative video and resolves unlocked next level`() = runTest(testDispatcher) {
        val viewModel = MuseumViewModel(
            levelId = "artist_1",
            levelRepository = FakeLevelRepository(),
            progressRepository = FakeProgressRepository(
                mapOf("artist_1" to LevelProgress("artist_1", bestStars = 1))
            ),
            computeUnlockStatus = ComputeUnlockStatusUseCase()
        )
        advanceUntilIdle()

        val state = viewModel.state.value
        assertThat(state.isLoading).isFalse()
        assertThat(state.levelTitle).isEqualTo("Ma Passion")
        assertThat(state.narrativeText).isEqualTo("Un premier souvenir.")
        assertThat(state.videoAssetPath).isEqualTo("videos/artist_level_01.mp4")
        assertThat(state.nextLevelId).isEqualTo("artist_2")

        viewModel.events.test {
            viewModel.handleIntent(MuseumIntent.OpenNextLevel)
            advanceUntilIdle()
            assertThat(awaitItem()).isEqualTo(MuseumEvent.NavigateToPuzzle("artist_2", DifficultyRank.BRONZE))

            viewModel.handleIntent(MuseumIntent.BackToGallery)
            advanceUntilIdle()
            assertThat(awaitItem()).isEqualTo(MuseumEvent.NavigateToGallery)
        }
    }

    @Test
    fun `resolves Gold achievedRank from completedRank and computes gold milestone progress`() =
        runTest(testDispatcher) {
            val viewModel = MuseumViewModel(
                levelId = "japan_1",
                levelRepository = FakeSixLevelJapanRepository(),
                progressRepository = FakeProgressRepository(
                    mapOf(
                        "japan_1" to LevelProgress("japan_1", bestStars = 3),
                        "japan_2" to LevelProgress("japan_2", bestStars = 3)
                    )
                ),
                computeUnlockStatus = ComputeUnlockStatusUseCase(),
                completedRank = DifficultyRank.GOLD
            )
            advanceUntilIdle()

            val state = viewModel.state.value
            assertThat(state.achievedRank).isEqualTo(DifficultyRank.GOLD)
            assertThat(state.narrativeText).isEqualTo("Or 1")
            assertThat(state.unlockedNarratives.keys).containsExactly(
                DifficultyRank.BRONZE,
                DifficultyRank.SILVER,
                DifficultyRank.GOLD
            )
            assertThat(state.milestoneProgress).isEqualTo(
                MuseumMilestoneProgress(
                    targetRank = DifficultyRank.GOLD,
                    completedCount = 2,
                    requiredCount = 5
                )
            )
        }

    private class FakeSixLevelJapanRepository : LevelRepository {
        override suspend fun loadCharacters(): List<CharacterDefinition> = listOf(
            CharacterDefinition(
                id = "japan",
                name = "Voyage au Japon",
                subtitle = "",
                portraitAsset = "",
                isAvailable = true,
                levels = (1..6).map { idx ->
                    LevelDefinition(
                        id = "japan_$idx",
                        characterId = "japan",
                        orderIndex = idx,
                        title = "Japan $idx",
                        narrativeText = "Bronze $idx",
                        narrativeSilver = "Argent $idx",
                        narrativeGold = "Or $idx",
                        themeColorHex = "#F9F7F2",
                        uiColorHex = "#3F3F3F",
                        backLayerAsset = "",
                        middleLayerAsset = "",
                        frontLayerAsset = "",
                        museumVideoAsset = null,
                        musicBackAsset = null,
                        musicMiddleAsset = null,
                        musicFrontAsset = null,
                        isSecret = idx >= 5
                    )
                }
            )
        )
    }

    private class FakeLevelRepository : LevelRepository {
        override suspend fun loadCharacters(): List<CharacterDefinition> = listOf(
            CharacterDefinition(
                id = "artist",
                name = "L'Artiste",
                subtitle = "",
                portraitAsset = "",
                isAvailable = true,
                levels = listOf(
                    LevelDefinition(
                        id = "artist_1",
                        characterId = "artist",
                        orderIndex = 1,
                        title = "Ma Passion",
                        narrativeText = "Un premier souvenir.",
                        themeColorHex = "#F5EFE6",
                        uiColorHex = "#3F3F3F",
                        backLayerAsset = "puzzles/artist/level_01_back.webp",
                        middleLayerAsset = "",
                        frontLayerAsset = "",
                        museumVideoAsset = "videos/artist_level_01.mp4",
                        musicBackAsset = null,
                        musicMiddleAsset = null,
                        musicFrontAsset = null,
                        isSecret = false
                    ),
                    LevelDefinition(
                        id = "artist_2",
                        characterId = "artist",
                        orderIndex = 2,
                        title = "Souvenir de Plage",
                        narrativeText = "",
                        themeColorHex = "#EEF4F7",
                        uiColorHex = "#2E4052",
                        backLayerAsset = "",
                        middleLayerAsset = "",
                        frontLayerAsset = "",
                        museumVideoAsset = null,
                        musicBackAsset = null,
                        musicMiddleAsset = null,
                        musicFrontAsset = null,
                        isSecret = false
                    )
                )
            )
        )
    }

    private class FakeProgressRepository(
        initial: Map<String, LevelProgress>
    ) : ProgressRepository {
        private val progress = MutableStateFlow(initial)
        private val rewards = MutableStateFlow<List<PendingReward>>(emptyList())

        override val progressFlow: Flow<Map<String, LevelProgress>> = progress
        override val pendingRewardsFlow: Flow<List<PendingReward>> = rewards

        override suspend fun recordLevelCompletion(
            levelId: String,
            rank: DifficultyRank,
            newlyUnlockedLevelIds: Set<String>
        ) = Unit

        override suspend fun consumePendingRewards() = Unit
    }
}
