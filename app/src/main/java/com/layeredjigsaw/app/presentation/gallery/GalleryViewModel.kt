package com.layeredjigsaw.app.presentation.gallery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.layeredjigsaw.app.domain.model.DifficultyRank
import com.layeredjigsaw.app.domain.repository.LevelRepository
import com.layeredjigsaw.app.domain.repository.ProgressRepository
import com.layeredjigsaw.app.domain.usecase.ComputeUnlockStatusUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GalleryViewModel(
    private val characterId: String,
    private val levelRepository: LevelRepository,
    private val progressRepository: ProgressRepository,
    private val computeUnlockStatus: ComputeUnlockStatusUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(GalleryState(isLoading = true))
    val state: StateFlow<GalleryState> = _state.asStateFlow()

    private val _events = Channel<GalleryEvent>(Channel.BUFFERED)
    val events: Flow<GalleryEvent> = _events.receiveAsFlow()

    init {
        observeGallery()
    }

    fun handleIntent(intent: GalleryIntent) {
        when (intent) {
            is GalleryIntent.SelectLevel -> onSelectLevel(intent.levelId)
            GalleryIntent.DismissLevelSheet -> _state.update { it.copy(selectedLevel = null) }
            is GalleryIntent.StartLevel -> onStartLevel(intent.levelId, intent.rank)
            is GalleryIntent.OpenMuseum -> onOpenMuseum(intent.levelId)
            GalleryIntent.ConsumePendingRewards -> onConsumePendingRewards()
            GalleryIntent.NavigateBack -> emitEvent(GalleryEvent.NavigateBack)
        }
    }

    private fun observeGallery() {
        viewModelScope.launch {
            val character = levelRepository.loadCharacters().firstOrNull { it.id == characterId }
            if (character == null) {
                _state.update { it.copy(isLoading = false) }
                return@launch
            }

            combine(
                progressRepository.progressFlow,
                progressRepository.pendingRewardsFlow
            ) { progressMap, pendingRewards ->
                val unlockById = computeUnlockStatus(character.levels, progressMap)
                    .associateBy { it.levelId }
                val newlyUnlockedIds = pendingRewards.flatMap { it.newlyUnlockedLevelIds }.toSet()
                val newStarsByLevel = pendingRewards.associate { reward ->
                    reward.levelId to (reward.newStars - reward.previousStars).coerceAtLeast(0)
                }

                val tiles = character.levels
                    .sortedBy { it.orderIndex }
                    .map { level ->
                        val unlock = unlockById[level.id]
                        val progress = progressMap[level.id]
                        LevelTileUiModel(
                            id = level.id,
                            orderIndex = level.orderIndex,
                            title = level.title,
                            previewAsset = level.backLayerAsset,
                            middleLayerAsset = level.middleLayerAsset,
                            frontLayerAsset = level.frontLayerAsset,
                            isUnlocked = unlock?.isUnlocked ?: false,
                            isSecret = level.isSecret,
                            earnedStars = unlock?.earnedStars ?: 0,
                            unlockRule = unlock?.unlockRule
                                ?: com.layeredjigsaw.app.domain.model.UnlockRule.ALWAYS_UNLOCKED,
                            completedRanks = progress?.completedRanks ?: emptySet(),
                            hasMuseumVideo = !level.museumVideoAsset.isNullOrBlank(),
                            isNewlyUnlocked = level.id in newlyUnlockedIds,
                            newlyEarnedStars = newStarsByLevel[level.id] ?: 0
                        )
                    }

                val currentSelectedId = _state.value.selectedLevel?.id
                GalleryState(
                    isLoading = false,
                    characterName = character.name,
                    characterSubtitle = character.subtitle,
                    earnedStars = tiles.sumOf { it.earnedStars },
                    totalStars = tiles.size * STARS_PER_LEVEL,
                    levels = tiles,
                    selectedLevel = tiles.firstOrNull { it.id == currentSelectedId && it.isUnlocked },
                    pendingRewards = pendingRewards
                )
            }.collect { nextState ->
                _state.value = nextState
            }
        }
    }

    private fun onSelectLevel(levelId: String) {
        val target = _state.value.levels.firstOrNull { it.id == levelId && it.isUnlocked } ?: return
        _state.update { it.copy(selectedLevel = target) }
    }

    private fun onStartLevel(levelId: String, rank: DifficultyRank) {
        _state.update { it.copy(selectedLevel = null) }
        emitEvent(GalleryEvent.NavigateToPuzzle(levelId = levelId, rank = rank))
    }

    private fun onOpenMuseum(levelId: String) {
        _state.update { it.copy(selectedLevel = null) }
        emitEvent(GalleryEvent.NavigateToMuseum(levelId = levelId))
    }

    private fun onConsumePendingRewards() {
        viewModelScope.launch {
            progressRepository.consumePendingRewards()
        }
    }

    private fun emitEvent(event: GalleryEvent) {
        viewModelScope.launch {
            _events.send(event)
        }
    }

    companion object {
        private const val STARS_PER_LEVEL = 3

        fun factory(
            characterId: String,
            levelRepository: LevelRepository,
            progressRepository: ProgressRepository,
            computeUnlockStatus: ComputeUnlockStatusUseCase
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = GalleryViewModel(
                characterId = characterId,
                levelRepository = levelRepository,
                progressRepository = progressRepository,
                computeUnlockStatus = computeUnlockStatus
            ) as T
        }
    }
}
