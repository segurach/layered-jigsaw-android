package com.layeredjigsaw.app.domain.model

data class CharacterDefinition(
    val id: String,
    val name: String,
    val subtitle: String,
    val portraitAsset: String,
    val isAvailable: Boolean,
    val levels: List<LevelDefinition>
)

data class LevelDefinition(
    val id: String,
    val characterId: String,
    val orderIndex: Int,
    val title: String,
    val narrativeText: String,
    val themeColorHex: String,
    val uiColorHex: String,
    val backLayerAsset: String,
    val middleLayerAsset: String,
    val frontLayerAsset: String,
    val museumVideoAsset: String?,
    val musicBackAsset: String?,
    val musicMiddleAsset: String?,
    val musicFrontAsset: String?,
    val isSecret: Boolean
)

data class LevelProgress(
    val levelId: String,
    val bestStars: Int = 0,
    val completedRanks: Set<DifficultyRank> = emptySet()
)

data class PendingReward(
    val levelId: String,
    val previousStars: Int,
    val newStars: Int,
    val newlyUnlockedLevelIds: Set<String> = emptySet()
)

enum class UnlockRule {
    ALWAYS_UNLOCKED,
    PREVIOUS_LEVEL_ONE_STAR,
    LEVELS_1_TO_5_TWO_STARS,
    LEVELS_1_TO_6_THREE_STARS
}

data class LevelUnlockState(
    val levelId: String,
    val isUnlocked: Boolean,
    val earnedStars: Int,
    val unlockRule: UnlockRule
)

data class SavedPieceState(
    val pieceId: String,
    val x: Float,
    val y: Float,
    val location: PieceLocation,
    val clusterId: String
)

data class SavedPuzzleSession(
    val levelId: String,
    val rank: DifficultyRank,
    val seed: Long,
    val activeLayer: LayerId,
    val ghostCharges: Int,
    val aimCharges: Int,
    val autoZoomEnabled: Boolean,
    val placedPieces: List<SavedPieceState>
)
