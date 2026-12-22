package com.layeredjigsaw.app.presentation.characters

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
    val diagnosticsEnabled: Boolean = false
)

sealed interface CharacterSelectorIntent {
    data class SelectCharacter(val characterId: String) : CharacterSelectorIntent
    data object OnVersionTap : CharacterSelectorIntent
}

sealed interface CharacterSelectorEvent {
    data class NavigateToGallery(val characterId: String) : CharacterSelectorEvent
    data object NavigateToDiagnostics : CharacterSelectorEvent
}
