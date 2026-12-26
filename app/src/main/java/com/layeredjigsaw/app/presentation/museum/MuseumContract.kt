package com.layeredjigsaw.app.presentation.museum

import com.layeredjigsaw.app.domain.model.DifficultyRank

data class MuseumMilestoneProgress(
    val targetRank: DifficultyRank,
    val completedCount: Int,
    val requiredCount: Int
)

data class MuseumState(
    val isLoading: Boolean = true,
    val levelId: String = "",
    val levelTitle: String = "",
    val narrativeText: String = "",
    val unlockedNarratives: Map<DifficultyRank, String> = emptyMap(),
    val videoAssetPath: String? = null,
    val fallbackImageAsset: String = "",
    val themeColorHex: String = "#F9F7F2",
    val achievedRank: DifficultyRank = DifficultyRank.BRONZE,
    val milestoneProgress: MuseumMilestoneProgress? = null,
    val nextLevelId: String? = null
)

sealed interface MuseumIntent {
    data object OpenNextLevel : MuseumIntent
    data object BackToGallery : MuseumIntent
}

sealed interface MuseumEvent {
    data class NavigateToPuzzle(val levelId: String, val rank: DifficultyRank) : MuseumEvent
    data object NavigateToGallery : MuseumEvent
}
