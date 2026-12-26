package com.layeredjigsaw.app.presentation.characters

import com.layeredjigsaw.app.domain.model.DifficultyRank

data class ResumeSessionUiModel(
    val levelId: String,
    val levelTitle: String,
    val rank: DifficultyRank
)

data class CharacterCardUiModel(
    val id: String,
    val name: String,
    val subtitle: String,
    val portraitAsset: String,
    val isAvailable: Boolean,
    val earnedStars: Int,
    val totalStars: Int
)

data class CharacterSelectorState(
    val isLoading: Boolean = true,
    val characters: List<CharacterCardUiModel> = emptyList(),
    val resumeSession: ResumeSessionUiModel? = null,
    val diagnosticsEnabled: Boolean = false
)

sealed interface CharacterSelectorIntent {
    data class SelectCharacter(val characterId: String) : CharacterSelectorIntent
    data object ResumeActiveSession : CharacterSelectorIntent
    data object OnVersionTap : CharacterSelectorIntent
}

sealed interface CharacterSelectorEvent {
    data class NavigateToGallery(val characterId: String) : CharacterSelectorEvent
    data class NavigateToPuzzle(val levelId: String, val rank: DifficultyRank) : CharacterSelectorEvent
    data object NavigateToDiagnostics : CharacterSelectorEvent
}
