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
    private val computeUnlockStatus: ComputeUnlockStatusUseCase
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

            _state.value = MuseumState(
                isLoading = false,
                levelId = level.id,
                levelTitle = level.title,
                narrativeText = level.narrativeText,
                videoAssetPath = level.museumVideoAsset,
                fallbackImageAsset = level.backLayerAsset,
                themeColorHex = level.themeColorHex,
                nextLevelId = nextLevel?.id
            )
        }
    }

    companion object {
        fun factory(
            levelId: String,
            levelRepository: LevelRepository,
            progressRepository: ProgressRepository,
            computeUnlockStatus: ComputeUnlockStatusUseCase
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = MuseumViewModel(
                levelId = levelId,
                levelRepository = levelRepository,
                progressRepository = progressRepository,
                computeUnlockStatus = computeUnlockStatus
            ) as T
        }
    }
}
