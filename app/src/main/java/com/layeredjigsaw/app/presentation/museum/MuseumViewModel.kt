package com.layeredjigsaw.app.presentation.museum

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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class MuseumViewModel(
    private val levelId: String,
    private val levelRepository: LevelRepository,
    private val progressRepository: ProgressRepository,
    private val computeUnlockStatus: ComputeUnlockStatusUseCase,
    private val completedRank: DifficultyRank? = null
) : ViewModel() {

    private val _state = MutableStateFlow(MuseumState(isLoading = true, levelId = levelId))
    val state: StateFlow<MuseumState> = _state.asStateFlow()

    private val _events = Channel<MuseumEvent>(Channel.BUFFERED)
    val events: Flow<MuseumEvent> = _events.receiveAsFlow()

    init {
        loadMuseumContent()
    }

    fun handleIntent(intent: MuseumIntent) {
        when (intent) {
            MuseumIntent.OpenNextLevel -> {
                val nextId = _state.value.nextLevelId ?: return
                viewModelScope.launch {
                    _events.send(MuseumEvent.NavigateToPuzzle(nextId, DifficultyRank.BRONZE))
                }
            }
            MuseumIntent.BackToGallery -> {
                viewModelScope.launch {
                    _events.send(MuseumEvent.NavigateToGallery)
                }
            }
        }
    }

    private fun loadMuseumContent() {
        viewModelScope.launch {
            val characters = levelRepository.loadCharacters()
            val match = characters.firstNotNullOfOrNull { character ->
                character.levels.firstOrNull { it.id == levelId }?.let { character to it }
            }
            if (match == null) {
                _state.value = MuseumState(isLoading = false, levelId = levelId)
                return@launch
            }

            val (character, level) = match
            val progressMap = progressRepository.progressFlow.first()
            val unlockedById = computeUnlockStatus(character.levels, progressMap)
                .associate { it.levelId to it.isUnlocked }
            val nextLevel = character.levels
                .sortedBy { it.orderIndex }
                .firstOrNull { candidate ->
                    candidate.orderIndex > level.orderIndex && unlockedById[candidate.id] == true
                }

            val bestStars = progressMap[level.id]?.bestStars ?: 1
            val effectiveRank = completedRank ?: rankForStars(bestStars)
            val maxUnlockedStars = maxOf(bestStars, effectiveRank.stars)
            val unlockedNarratives = buildUnlockedNarratives(level, maxUnlockedStars)
            val milestone = computeMilestoneProgress(
                levels = character.levels,
                progressMap = progressMap,
                unlockedById = unlockedById,
                achievedRank = effectiveRank
            )

            _state.value = MuseumState(
                isLoading = false,
                levelId = level.id,
                levelTitle = level.title,
                narrativeText = level.narrativeForRank(effectiveRank),
                unlockedNarratives = unlockedNarratives,
                videoAssetPath = level.museumVideoAsset,
                fallbackImageAsset = level.backLayerAsset,
                themeColorHex = level.themeColorHex,
                achievedRank = effectiveRank,
                milestoneProgress = milestone,
                nextLevelId = nextLevel?.id
            )
        }
    }

    private fun buildUnlockedNarratives(
        level: com.layeredjigsaw.app.domain.model.LevelDefinition,
        maxUnlockedStars: Int
    ): Map<DifficultyRank, String> = linkedMapOf<DifficultyRank, String>().apply {
        DifficultyRank.entries
            .filter { it.stars <= maxUnlockedStars }
            .forEach { rank ->
                val text = level.narrativeForRank(rank)
                if (text.isNotBlank() && text !in values) {
                    put(rank, text)
                }
            }
    }

    private fun rankForStars(stars: Int): DifficultyRank = when {
        stars >= DifficultyRank.GOLD.stars -> DifficultyRank.GOLD
        stars >= DifficultyRank.SILVER.stars -> DifficultyRank.SILVER
        else -> DifficultyRank.BRONZE
    }

    private fun computeMilestoneProgress(
        levels: List<com.layeredjigsaw.app.domain.model.LevelDefinition>,
        progressMap: Map<String, com.layeredjigsaw.app.domain.model.LevelProgress>,
        unlockedById: Map<String, Boolean>,
        achievedRank: DifficultyRank
    ): MuseumMilestoneProgress? = when (achievedRank) {
        DifficultyRank.SILVER -> {
            val hiddenLevel = levels.firstOrNull { it.orderIndex == HIDDEN_SILVER_ORDER }
            if (hiddenLevel != null && unlockedById[hiddenLevel.id] != true) {
                val eligible = levels.filter { it.orderIndex in 1..SILVER_REQUIRED_COUNT }
                val done = eligible.count { (progressMap[it.id]?.bestStars ?: 0) >= DifficultyRank.SILVER.stars }
                MuseumMilestoneProgress(DifficultyRank.SILVER, done, SILVER_REQUIRED_COUNT)
            } else {
                null
            }
        }
        DifficultyRank.GOLD -> {
            val bonusLevel = levels.firstOrNull { it.orderIndex == GOLDEN_BONUS_ORDER }
            if (bonusLevel != null && unlockedById[bonusLevel.id] != true) {
                val eligible = levels.filter { it.orderIndex in 1..GOLD_REQUIRED_COUNT }
                val done = eligible.count { (progressMap[it.id]?.bestStars ?: 0) >= DifficultyRank.GOLD.stars }
                MuseumMilestoneProgress(DifficultyRank.GOLD, done, GOLD_REQUIRED_COUNT)
            } else {
                null
            }
        }
        DifficultyRank.BRONZE -> null
    }

    companion object {
        private const val HIDDEN_SILVER_ORDER = 5
        private const val GOLDEN_BONUS_ORDER = 6
        private const val SILVER_REQUIRED_COUNT = 4
        private const val GOLD_REQUIRED_COUNT = 5

        fun factory(
            levelId: String,
            levelRepository: LevelRepository,
            progressRepository: ProgressRepository,
            computeUnlockStatus: ComputeUnlockStatusUseCase,
            completedRank: DifficultyRank? = null
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = MuseumViewModel(
                levelId = levelId,
                levelRepository = levelRepository,
                progressRepository = progressRepository,
                computeUnlockStatus = computeUnlockStatus,
                completedRank = completedRank
            ) as T
        }
    }
}
