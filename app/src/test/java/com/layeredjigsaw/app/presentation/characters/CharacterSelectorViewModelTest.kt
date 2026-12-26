package com.layeredjigsaw.app.presentation.characters

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.layeredjigsaw.app.domain.model.CharacterDefinition
import com.layeredjigsaw.app.domain.model.DifficultyRank
import com.layeredjigsaw.app.domain.model.LayerId
import com.layeredjigsaw.app.domain.model.LevelDefinition
import com.layeredjigsaw.app.domain.model.LevelProgress
import com.layeredjigsaw.app.domain.model.PendingReward
import com.layeredjigsaw.app.domain.model.SavedPuzzleSession
import com.layeredjigsaw.app.domain.repository.LevelRepository
import com.layeredjigsaw.app.domain.repository.ProgressRepository
import com.layeredjigsaw.app.domain.repository.SessionRepository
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
class CharacterSelectorViewModelTest {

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
    fun `loads characters and aggregates earned stars from progress`() = runTest(testDispatcher) {
        val levelRepo = FakeLevelRepository(sampleCharacters())
        val progressRepo = FakeProgressRepository(
            mapOf(
                "artist_1" to LevelProgress("artist_1", bestStars = 3),
                "artist_2" to LevelProgress("artist_2", bestStars = 1)
            )
        )

        val viewModel = CharacterSelectorViewModel(levelRepo, progressRepo, diagnosticsEnabled = true)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertThat(state.isLoading).isFalse()
        assertThat(state.characters).hasSize(2)
        assertThat(state.characters[0].earnedStars).isEqualTo(4)
        assertThat(state.characters[0].totalStars).isEqualTo(6)
    }

    @Test
    fun `selecting available character emits NavigateToGallery and locked character is ignored`() =
        runTest(testDispatcher) {
            val viewModel = CharacterSelectorViewModel(
                levelRepository = FakeLevelRepository(sampleCharacters()),
                progressRepository = FakeProgressRepository(emptyMap()),
                diagnosticsEnabled = false
            )
            advanceUntilIdle()

            viewModel.events.test {
                viewModel.handleIntent(CharacterSelectorIntent.SelectCharacter("locked_char"))
                viewModel.handleIntent(CharacterSelectorIntent.SelectCharacter("artist"))
                advanceUntilIdle()

                assertThat(awaitItem()).isEqualTo(CharacterSelectorEvent.NavigateToGallery("artist"))
                expectNoEvents()
            }
        }

    @Test
    fun `triple tap on version opens diagnostics only when diagnosticsEnabled`() = runTest(testDispatcher) {
        var now = 1_000L
        val enabledVm = CharacterSelectorViewModel(
            levelRepository = FakeLevelRepository(sampleCharacters()),
            progressRepository = FakeProgressRepository(emptyMap()),
            diagnosticsEnabled = true,
            clockMillis = { now }
        )
        advanceUntilIdle()

        enabledVm.events.test {
            enabledVm.handleIntent(CharacterSelectorIntent.OnVersionTap)
            now += 200L
            enabledVm.handleIntent(CharacterSelectorIntent.OnVersionTap)
            now += 200L
            enabledVm.handleIntent(CharacterSelectorIntent.OnVersionTap)
            advanceUntilIdle()

            assertThat(awaitItem()).isEqualTo(CharacterSelectorEvent.NavigateToDiagnostics)
            expectNoEvents()
        }
    }

    @Test
    fun `active saved session exposes resumeSession and emits NavigateToPuzzle`() = runTest(testDispatcher) {
        val saved = SavedPuzzleSession(
            levelId = "artist_1",
            rank = DifficultyRank.GOLD,
            seed = 123L,
            activeLayer = LayerId.MIDDLE,
            ghostCharges = 2,
            aimCharges = 1,
            autoZoomEnabled = false,
            placedPieces = emptyList()
        )
        val vm = CharacterSelectorViewModel(
            levelRepository = FakeLevelRepository(sampleCharacters()),
            progressRepository = FakeProgressRepository(emptyMap()),
            diagnosticsEnabled = false,
            sessionRepository = FakeSessionRepository(saved)
        )
        advanceUntilIdle()

        assertThat(vm.state.value.resumeSession).isEqualTo(
            ResumeSessionUiModel("artist_1", "artist_1", DifficultyRank.GOLD)
        )
        vm.events.test {
            vm.handleIntent(CharacterSelectorIntent.ResumeActiveSession)
            assertThat(awaitItem()).isEqualTo(
                CharacterSelectorEvent.NavigateToPuzzle("artist_1", DifficultyRank.GOLD)
            )
        }
    }

    private fun sampleCharacters(): List<CharacterDefinition> = listOf(
        CharacterDefinition(
            id = "artist",
            name = "L'Artiste",
            subtitle = "Atelier",
            portraitAsset = "puzzles/artist/portrait.webp",
            isAvailable = true,
            levels = listOf(sampleLevel("artist_1", 1), sampleLevel("artist_2", 2))
        ),
        CharacterDefinition(
            id = "locked_char",
            name = "Voyageur",
            subtitle = "",
            portraitAsset = "",
            isAvailable = false,
            levels = emptyList()
        )
    )

    private fun sampleLevel(id: String, order: Int) = LevelDefinition(
        id = id,
        characterId = "artist",
        orderIndex = order,
        title = id,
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
        isSecret = false
    )

    private class FakeLevelRepository(
        private val characters: List<CharacterDefinition>
    ) : LevelRepository {
        override suspend fun loadCharacters(): List<CharacterDefinition> = characters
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

    private class FakeSessionRepository(initial: SavedPuzzleSession?) : SessionRepository {
        private val session = MutableStateFlow(initial)
        override val sessionFlow: Flow<SavedPuzzleSession?> = session
        override suspend fun saveSession(session: SavedPuzzleSession) {
            this.session.value = session
        }
        override suspend fun clearSession() {
            session.value = null
        }
    }
}
