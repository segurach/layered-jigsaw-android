package com.layeredjigsaw.app.presentation.characters

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.layeredjigsaw.app.domain.model.SavedPuzzleSession
import com.layeredjigsaw.app.domain.repository.LevelRepository
import com.layeredjigsaw.app.domain.repository.ProgressRepository
import com.layeredjigsaw.app.domain.repository.SessionRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class CharacterSelectorViewModel(
    private val levelRepository: LevelRepository,
    private val progressRepository: ProgressRepository,
    private val diagnosticsEnabled: Boolean,
    private val sessionRepository: SessionRepository? = null,
    private val clockMillis: () -> Long = System::currentTimeMillis
) : ViewModel() {

    private val _state = MutableStateFlow(
        CharacterSelectorState(isLoading = true, diagnosticsEnabled = diagnosticsEnabled)
    )
    val state: StateFlow<CharacterSelectorState> = _state.asStateFlow()

    private val _events = Channel<CharacterSelectorEvent>(Channel.BUFFERED)
    val events: Flow<CharacterSelectorEvent> = _events.receiveAsFlow()

    private var versionTapCount = 0
    private var lastVersionTapMillis = 0L

    init {
        observeCharacters()
    }

    fun handleIntent(intent: CharacterSelectorIntent) {
        when (intent) {
            is CharacterSelectorIntent.SelectCharacter -> onSelectCharacter(intent.characterId)
            CharacterSelectorIntent.ResumeActiveSession -> onResumeActiveSession()
            CharacterSelectorIntent.OnVersionTap -> onVersionTap()
        }
    }

    private fun observeCharacters() {
        viewModelScope.launch {
            val definitions = levelRepository.loadCharacters()
            val titlesById = definitions.flatMap { it.levels }.associate { it.id to it.title }
            val sessionSource: Flow<SavedPuzzleSession?> = sessionRepository?.sessionFlow ?: flowOf(null)
            combine(progressRepository.progressFlow, sessionSource) { progressMap, savedSession ->
                val cards = definitions.map { character ->
                    val earned = character.levels.sumOf { level ->
                        progressMap[level.id]?.bestStars ?: 0
                    }
                    CharacterCardUiModel(
                        id = character.id,
                        name = character.name,
                        subtitle = character.subtitle,
                        portraitAsset = character.portraitAsset,
                        isAvailable = character.isAvailable,
                        earnedStars = earned,
                        totalStars = character.levels.size * STARS_PER_LEVEL
                    )
                }
                val resume = savedSession?.let { saved ->
                    val title = titlesById[saved.levelId] ?: return@let null
                    ResumeSessionUiModel(
                        levelId = saved.levelId,
                        levelTitle = title,
                        rank = saved.rank
                    )
                }
                CharacterSelectorState(
                    isLoading = false,
                    characters = cards,
                    resumeSession = resume,
                    diagnosticsEnabled = diagnosticsEnabled
                )
            }.collect { nextState ->
                _state.value = nextState
            }
        }
    }

    private fun onResumeActiveSession() {
        val resume = _state.value.resumeSession ?: return
        viewModelScope.launch {
            _events.send(CharacterSelectorEvent.NavigateToPuzzle(resume.levelId, resume.rank))
        }
    }

    private fun onSelectCharacter(characterId: String) {
        val target = _state.value.characters.firstOrNull { it.id == characterId }
        if (target != null && target.isAvailable) {
            viewModelScope.launch {
                _events.send(CharacterSelectorEvent.NavigateToGallery(characterId))
            }
        }
    }

    private fun onVersionTap() {
        if (!diagnosticsEnabled) return
        val now = clockMillis()
        versionTapCount = if (now - lastVersionTapMillis <= TRIPLE_TAP_WINDOW_MS) {
            versionTapCount + 1
        } else {
            1
        }
        lastVersionTapMillis = now

        if (versionTapCount >= DIAGNOSTIC_TAP_THRESHOLD) {
            versionTapCount = 0
            viewModelScope.launch {
                _events.send(CharacterSelectorEvent.NavigateToDiagnostics)
            }
        }
    }

    companion object {
        private const val STARS_PER_LEVEL = 3
        private const val DIAGNOSTIC_TAP_THRESHOLD = 3
        private const val TRIPLE_TAP_WINDOW_MS = 1_200L

        fun factory(
            levelRepository: LevelRepository,
            progressRepository: ProgressRepository,
            diagnosticsEnabled: Boolean,
            sessionRepository: SessionRepository? = null
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = CharacterSelectorViewModel(
                levelRepository = levelRepository,
                progressRepository = progressRepository,
                diagnosticsEnabled = diagnosticsEnabled,
                sessionRepository = sessionRepository
            ) as T
        }
    }
}
