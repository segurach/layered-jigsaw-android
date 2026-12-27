package com.layeredjigsaw.app.presentation.puzzle

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.layeredjigsaw.app.core.ads.AdPlacement
import com.layeredjigsaw.app.core.ads.FakeRewardedAdService
import com.layeredjigsaw.app.core.ads.RewardedAdResult
import com.layeredjigsaw.app.domain.model.AlphaMask
import com.layeredjigsaw.app.domain.model.BoardPoint
import com.layeredjigsaw.app.domain.model.CharacterDefinition
import com.layeredjigsaw.app.domain.model.DifficultyRank
import com.layeredjigsaw.app.domain.model.FullOpaqueAlphaMask
import com.layeredjigsaw.app.domain.model.LayerId
import com.layeredjigsaw.app.domain.model.LevelDefinition
import com.layeredjigsaw.app.domain.model.LevelProgress
import com.layeredjigsaw.app.domain.model.PendingReward
import com.layeredjigsaw.app.domain.model.PieceLocation
import com.layeredjigsaw.app.domain.model.SavedPuzzleSession
import com.layeredjigsaw.app.domain.repository.LevelRepository
import com.layeredjigsaw.app.domain.repository.ProgressRepository
import com.layeredjigsaw.app.domain.repository.SessionRepository
import com.layeredjigsaw.app.domain.usecase.ComputeUnlockStatusUseCase
import com.layeredjigsaw.app.domain.usecase.GeneratePuzzleUseCase
import com.layeredjigsaw.app.domain.usecase.SnapAndClusterUseCase
import com.layeredjigsaw.app.domain.usecase.ValidateLayerCompletionUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PuzzleViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val useCases = PuzzleUseCases(
        generatePuzzle = GeneratePuzzleUseCase(),
        snapAndCluster = SnapAndClusterUseCase(),
        validateLayer = ValidateLayerCompletionUseCase(),
        computeUnlockStatus = ComputeUnlockStatusUseCase()
    )

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `completing all three layers records progress clears session and navigates to museum`() =
        runTest(testDispatcher) {
            val progressRepo = FakeProgressRepository()
            val sessionRepo = FakeSessionRepository()
            val onePieceMask = AlphaMask { _, col, row, _ -> if (col == 0 && row == 0) 1f else 0f }

            val viewModel = PuzzleViewModel(
                levelId = "artist_1",
                rank = DifficultyRank.BRONZE,
                levelRepository = FakeLevelRepository(),
                progressRepository = progressRepo,
                sessionRepository = sessionRepo,
                useCases = useCases,
                seedProvider = { 42L },
                clockMillis = { 1_000L }
            )
            advanceUntilIdle()

            viewModel.handleIntent(PuzzleIntent.InitializeBoard(300f, 300f, onePieceMask))
            advanceUntilIdle()

            viewModel.events.test {
                listOf(LayerId.BACK, LayerId.MIDDLE, LayerId.FRONT).forEach { layerId ->
                    viewModel.handleIntent(PuzzleIntent.DrawFromDeck(layerId, BoardPoint(5f, 5f)))
                    val drawn = requireNotNull(
                        viewModel.state.value.puzzle?.layers?.get(layerId)?.pieces
                            ?.first { it.location == PieceLocation.ON_BOARD }
                    )
                    viewModel.handleIntent(PuzzleIntent.StartDragCluster(drawn.clusterId))
                    viewModel.handleIntent(PuzzleIntent.MoveDraggedCluster(BoardPoint(5f, 5f) - drawn.currentPosition))
                    viewModel.handleIntent(PuzzleIntent.EndDragCluster)
                }
                advanceUntilIdle()

                val received = mutableListOf<PuzzleEvent>()
                while (true) {
                    val event = awaitItem()
                    received.add(event)
                    if (event is PuzzleEvent.NavigateToMuseum) break
                }

                assertThat(received).contains(PuzzleEvent.NavigateToMuseum("artist_1", DifficultyRank.BRONZE))
                assertThat(progressRepo.recordedLevelId).isEqualTo("artist_1")
                assertThat(progressRepo.recordedRank).isEqualTo(DifficultyRank.BRONZE)
                assertThat(progressRepo.recordedNewlyUnlocked).containsExactly("artist_2")
                assertThat(sessionRepo.cleared).isTrue()
            }
        }

    @Test
    fun `triggering ghost decrements charges activates ghost and expires after duration`() = runTest(testDispatcher) {
        val viewModel = PuzzleViewModel(
            levelId = "artist_1",
            rank = DifficultyRank.BRONZE,
            levelRepository = FakeLevelRepository(),
            progressRepository = FakeProgressRepository(),
            sessionRepository = FakeSessionRepository(),
            useCases = useCases,
            seedProvider = { 7L }
        )
        advanceUntilIdle()

        viewModel.handleIntent(PuzzleIntent.TriggerGhost)
        assertThat(viewModel.state.value.ghostActive).isTrue()
        assertThat(viewModel.state.value.ghostCharges).isEqualTo(1)

        advanceTimeBy(4_000L)
        assertThat(viewModel.state.value.ghostActive).isFalse()
    }

    @Test
    fun `dropping piece on wrong cell inside board bounces back to start and emits HapticReject`() =
        runTest(testDispatcher) {
            val viewModel = PuzzleViewModel(
                levelId = "artist_1",
                rank = DifficultyRank.GOLD,
                levelRepository = FakeLevelRepository(),
                progressRepository = FakeProgressRepository(),
                sessionRepository = FakeSessionRepository(),
                useCases = useCases,
                seedProvider = { 42L },
                clockMillis = { 5_000L }
            )
            advanceUntilIdle()
            viewModel.handleIntent(PuzzleIntent.InitializeBoard(800f, 800f, FullOpaqueAlphaMask))
            advanceUntilIdle()

            val startPos = BoardPoint(-150f, 200f)
            viewModel.handleIntent(PuzzleIntent.DrawFromDeck(LayerId.BACK, startPos))
            val backPieces = viewModel.state.value.puzzle?.layers?.get(LayerId.BACK)?.pieces.orEmpty()
            val drawnPiece = backPieces.first { it.location == PieceLocation.ON_BOARD }
            val actualStartPos = drawnPiece.currentPosition
            val wrongTarget = BoardPoint(
                x = if (drawnPiece.targetPosition.x < 400f) 600f else 100f,
                y = if (drawnPiece.targetPosition.y < 400f) 600f else 100f
            )

            viewModel.events.test {
                viewModel.handleIntent(PuzzleIntent.StartDragCluster(drawnPiece.clusterId))
                viewModel.handleIntent(PuzzleIntent.MoveDraggedCluster(wrongTarget - actualStartPos))
                viewModel.handleIntent(PuzzleIntent.EndDragCluster)
                advanceUntilIdle()

                assertThat(awaitItem()).isEqualTo(PuzzleEvent.HapticReject)
                val updated = viewModel.state.value.puzzle?.layers?.get(LayerId.BACK)?.pieces
                    ?.first { it.id == drawnPiece.id }
                assertThat(updated?.currentPosition).isEqualTo(actualStartPos)
                assertThat(viewModel.state.value.rejectionBounces).hasSize(1)
            }
        }

    @Test
    fun `drawing multiple pieces cascades spawn positions without overlapping`() = runTest(testDispatcher) {
        val viewModel = PuzzleViewModel(
            levelId = "artist_1",
            rank = DifficultyRank.BRONZE,
            levelRepository = FakeLevelRepository(),
            progressRepository = FakeProgressRepository(),
            sessionRepository = FakeSessionRepository(),
            useCases = useCases,
            seedProvider = { 42L }
        )
        advanceUntilIdle()
        viewModel.handleIntent(PuzzleIntent.InitializeBoard(600f, 600f, FullOpaqueAlphaMask))
        advanceUntilIdle()

        val base = BoardPoint(-200f, 300f)
        repeat(3) {
            viewModel.handleIntent(PuzzleIntent.DrawFromDeck(LayerId.BACK, base))
        }
        val drawnPositions = viewModel.state.value.puzzle?.layers?.get(LayerId.BACK)?.pieces
            ?.filter { it.location == PieceLocation.ON_BOARD }
            ?.map { it.currentPosition }
            .orEmpty()

        assertThat(drawnPositions).hasSize(3)
        assertThat(drawnPositions.toSet()).hasSize(3)
    }

    @Test
    fun `triggering aim on deck piece highlights deck and emits FocusCameraOnPoint`() = runTest(testDispatcher) {
        val viewModel = PuzzleViewModel(
            levelId = "artist_1",
            rank = DifficultyRank.BRONZE,
            levelRepository = FakeLevelRepository(),
            progressRepository = FakeProgressRepository(),
            sessionRepository = FakeSessionRepository(),
            useCases = useCases,
            seedProvider = { 42L }
        )
        advanceUntilIdle()
        viewModel.handleIntent(PuzzleIntent.InitializeBoard(600f, 600f, FullOpaqueAlphaMask))
        advanceUntilIdle()

        viewModel.events.test {
            viewModel.handleIntent(PuzzleIntent.TriggerAim)
            val event = awaitItem()
            assertThat(event).isInstanceOf(PuzzleEvent.FocusCameraOnPoint::class.java)
            assertThat(viewModel.state.value.aimActive).isTrue()
            assertThat(viewModel.state.value.aimHighlightDeck).isTrue()
        }
    }

    @Test
    fun `hud lock pins controls visible while unlocked mode hides on drag`() = runTest(testDispatcher) {
        val viewModel = PuzzleViewModel(
            levelId = "artist_1",
            rank = DifficultyRank.BRONZE,
            levelRepository = FakeLevelRepository(),
            progressRepository = FakeProgressRepository(),
            sessionRepository = FakeSessionRepository(),
            useCases = useCases,
            seedProvider = { 42L }
        )
        advanceUntilIdle()
        viewModel.handleIntent(PuzzleIntent.InitializeBoard(600f, 600f, FullOpaqueAlphaMask))
        advanceUntilIdle()

        viewModel.handleIntent(PuzzleIntent.DrawFromDeck(LayerId.BACK, BoardPoint(-100f, 100f)))
        val piece = requireNotNull(
            viewModel.state.value.puzzle?.layers?.get(LayerId.BACK)?.pieces
                ?.first { it.location == PieceLocation.ON_BOARD }
        )

        viewModel.handleIntent(PuzzleIntent.StartDragCluster(piece.clusterId))
        assertThat(viewModel.state.value.hudVisible).isFalse()

        viewModel.handleIntent(PuzzleIntent.ToggleHudLock)
        assertThat(viewModel.state.value.hudLocked).isTrue()
        assertThat(viewModel.state.value.hudVisible).isTrue()

        viewModel.handleIntent(PuzzleIntent.StartDragCluster(piece.clusterId))
        assertThat(viewModel.state.value.hudVisible).isTrue()
    }

    @Test
    fun `recharging assist requires depleted charges enforces cap and rewards only when earned`() =
        runTest(testDispatcher) {
            var nextAdResult: RewardedAdResult = RewardedAdResult.Dismissed
            val viewModel = PuzzleViewModel(
                levelId = "artist_1",
                rank = DifficultyRank.BRONZE,
                levelRepository = FakeLevelRepository(),
                progressRepository = FakeProgressRepository(),
                sessionRepository = FakeSessionRepository(),
                useCases = useCases,
                rewardedAdService = FakeRewardedAdService { nextAdResult },
                seedProvider = { 42L }
            )
            advanceUntilIdle()
            viewModel.handleIntent(PuzzleIntent.InitializeBoard(600f, 600f, FullOpaqueAlphaMask))
            advanceUntilIdle()

            // Deplete single Bronze aim charge
            assertThat(viewModel.state.value.aimCharges).isEqualTo(1)
            viewModel.handleIntent(PuzzleIntent.TriggerAim)
            advanceTimeBy(4_500L)
            assertThat(viewModel.state.value.aimCharges).isEqualTo(0)
            assertThat(viewModel.state.value.canRechargeAim).isTrue()

            // Confirmation dialog opens before ad playback
            viewModel.handleIntent(PuzzleIntent.RequestRechargeAssist(AdPlacement.RECHARGE_AIM))
            assertThat(viewModel.state.value.pendingRechargePlacement).isEqualTo(AdPlacement.RECHARGE_AIM)

            // Dismissed ad grants nothing
            viewModel.handleIntent(PuzzleIntent.RechargeAssist(AdPlacement.RECHARGE_AIM))
            advanceUntilIdle()
            assertThat(viewModel.state.value.pendingRechargePlacement).isNull()
            assertThat(viewModel.state.value.aimCharges).isEqualTo(0)
            assertThat(viewModel.state.value.aimRechargesUsed).isEqualTo(0)

            // Earned reward grants +1 Aim on Bronze and exhausts the 1-recharge cap
            nextAdResult = RewardedAdResult.RewardEarned
            viewModel.handleIntent(PuzzleIntent.RechargeAssist(AdPlacement.RECHARGE_AIM))
            advanceUntilIdle()
            assertThat(viewModel.state.value.aimCharges).isEqualTo(1)
            assertThat(viewModel.state.value.aimRechargesUsed).isEqualTo(1)

            // Deplete again: cap reached -> cannot recharge a second time
            viewModel.handleIntent(PuzzleIntent.TriggerAim)
            advanceTimeBy(4_500L)
            assertThat(viewModel.state.value.aimCharges).isEqualTo(0)
            assertThat(viewModel.state.value.canRechargeAim).isFalse()
            viewModel.handleIntent(PuzzleIntent.RequestRechargeAssist(AdPlacement.RECHARGE_AIM))
            assertThat(viewModel.state.value.pendingRechargePlacement).isNull()
        }

    @Test
    fun `debug complete puzzle immediately records rank and navigates to museum`() = runTest(testDispatcher) {
        val progressRepo = FakeProgressRepository()
        val viewModel = PuzzleViewModel(
            levelId = "artist_1",
            rank = DifficultyRank.GOLD,
            levelRepository = FakeLevelRepository(),
            progressRepository = progressRepo,
            sessionRepository = FakeSessionRepository(),
            useCases = useCases,
            seedProvider = { 42L }
        )
        advanceUntilIdle()
        viewModel.handleIntent(PuzzleIntent.InitializeBoard(800f, 800f, FullOpaqueAlphaMask))
        advanceUntilIdle()

        viewModel.events.test {
            viewModel.handleIntent(PuzzleIntent.DebugCompletePuzzle)
            advanceUntilIdle()
            assertThat(awaitItem()).isEqualTo(PuzzleEvent.NavigateToMuseum("artist_1", DifficultyRank.GOLD))
            assertThat(progressRepo.recordedRank).isEqualTo(DifficultyRank.GOLD)
        }
    }

    private class FakeLevelRepository : LevelRepository {
        override suspend fun loadCharacters(): List<CharacterDefinition> = listOf(
            CharacterDefinition(
                id = "artist",
                name = "L'Artiste",
                subtitle = "",
                portraitAsset = "",
                isAvailable = true,
                levels = listOf(sampleLevel("artist_1", 1), sampleLevel("artist_2", 2))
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
    }

    private class FakeProgressRepository : ProgressRepository {
        private val progress = MutableStateFlow<Map<String, LevelProgress>>(emptyMap())
        private val rewards = MutableStateFlow<List<PendingReward>>(emptyList())

        var recordedLevelId: String? = null
        var recordedRank: DifficultyRank? = null
        var recordedNewlyUnlocked: Set<String> = emptySet()

        override val progressFlow: Flow<Map<String, LevelProgress>> = progress
        override val pendingRewardsFlow: Flow<List<PendingReward>> = rewards

        override suspend fun recordLevelCompletion(
            levelId: String,
            rank: DifficultyRank,
            newlyUnlockedLevelIds: Set<String>
        ) {
            recordedLevelId = levelId
            recordedRank = rank
            recordedNewlyUnlocked = newlyUnlockedLevelIds
        }

        override suspend fun consumePendingRewards() = Unit
    }

    private class FakeSessionRepository : SessionRepository {
        private val session = MutableStateFlow<SavedPuzzleSession?>(null)
        var cleared: Boolean = false

        override val sessionFlow: Flow<SavedPuzzleSession?> = session

        override suspend fun saveSession(session: SavedPuzzleSession) {
            this.session.value = session
        }

        override suspend fun clearSession() {
            cleared = true
            this.session.value = null
        }
    }
}
