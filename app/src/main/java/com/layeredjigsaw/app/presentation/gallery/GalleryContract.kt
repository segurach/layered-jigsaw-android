package com.layeredjigsaw.app.presentation.gallery

import com.layeredjigsaw.app.domain.model.DifficultyRank
import com.layeredjigsaw.app.domain.model.PendingReward
import com.layeredjigsaw.app.domain.model.UnlockRule

data class LevelTileUiModel(
    val id: String,
    val orderIndex: Int,
    val title: String,
    val previewAsset: String,
    val middleLayerAsset: String = "",
    val frontLayerAsset: String = "",
    val isUnlocked: Boolean,
    val isSecret: Boolean,
    val earnedStars: Int,
    val unlockRule: UnlockRule,
    val completedRanks: Set<DifficultyRank>,
    val hasMuseumVideo: Boolean,
    val isNewlyUnlocked: Boolean,
    val newlyEarnedStars: Int
)

data class GalleryState(
    val isLoading: Boolean = true,
    val characterName: String = "",
    val characterSubtitle: String = "",
    val earnedStars: Int = 0,
    val totalStars: Int = 0,
    val levels: List<LevelTileUiModel> = emptyList(),
    val selectedLevel: LevelTileUiModel? = null,
    val pendingRewards: List<PendingReward> = emptyList()
)

sealed interface GalleryIntent {
    data class SelectLevel(val levelId: String) : GalleryIntent
    data object DismissLevelSheet : GalleryIntent
    data class StartLevel(val levelId: String, val rank: DifficultyRank) : GalleryIntent
    data class OpenMuseum(val levelId: String) : GalleryIntent
    data object ConsumePendingRewards : GalleryIntent
    data object NavigateBack : GalleryIntent
}

sealed interface GalleryEvent {
    data class NavigateToPuzzle(val levelId: String, val rank: DifficultyRank) : GalleryEvent
    data class NavigateToMuseum(val levelId: String) : GalleryEvent
    data object NavigateBack : GalleryEvent
}
