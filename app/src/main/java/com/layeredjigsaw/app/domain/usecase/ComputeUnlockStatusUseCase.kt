package com.layeredjigsaw.app.domain.usecase

import com.layeredjigsaw.app.domain.model.LevelDefinition
import com.layeredjigsaw.app.domain.model.LevelProgress
import com.layeredjigsaw.app.domain.model.LevelUnlockState
import com.layeredjigsaw.app.domain.model.UnlockRule

class ComputeUnlockStatusUseCase {

    operator fun invoke(
        levels: List<LevelDefinition>,
        progressByLevelId: Map<String, LevelProgress>
    ): List<LevelUnlockState> {
        val sortedLevels = levels.sortedBy { it.orderIndex }
        val byOrder = sortedLevels.associateBy { it.orderIndex }

        return sortedLevels.map { level ->
            val earnedStars = progressByLevelId[level.id]?.bestStars ?: 0
            val rule = ruleForOrder(level.orderIndex)
            val unlocked = isUnlocked(level.orderIndex, byOrder, progressByLevelId)
            LevelUnlockState(
                levelId = level.id,
                isUnlocked = unlocked,
                earnedStars = earnedStars,
                unlockRule = rule
            )
        }
    }

    fun computeNewlyUnlocked(
        levels: List<LevelDefinition>,
        before: Map<String, LevelProgress>,
        after: Map<String, LevelProgress>
    ): Set<String> {
        val unlockedBefore = invoke(levels, before).filter { it.isUnlocked }.map { it.levelId }.toSet()
        val unlockedAfter = invoke(levels, after).filter { it.isUnlocked }.map { it.levelId }.toSet()
        return unlockedAfter - unlockedBefore
    }

    private fun ruleForOrder(orderIndex: Int): UnlockRule = when {
        orderIndex <= 1 -> UnlockRule.ALWAYS_UNLOCKED
        orderIndex <= STANDARD_MAX_ORDER -> UnlockRule.PREVIOUS_LEVEL_ONE_STAR
        orderIndex == SECRET_SILVER_ORDER -> UnlockRule.LEVELS_1_TO_5_TWO_STARS
        else -> UnlockRule.LEVELS_1_TO_6_THREE_STARS
    }

    private fun isUnlocked(
        orderIndex: Int,
        byOrder: Map<Int, LevelDefinition>,
        progressByLevelId: Map<String, LevelProgress>
    ): Boolean = when {
        orderIndex <= 1 -> true
        orderIndex <= STANDARD_MAX_ORDER -> {
            val previous = byOrder[orderIndex - 1]
            previous != null && starsOf(previous.id, progressByLevelId) >= BRONZE_STARS
        }
        orderIndex == SECRET_SILVER_ORDER -> {
            (1..STANDARD_MAX_ORDER).all { index ->
                val required = byOrder[index]
                required != null && starsOf(required.id, progressByLevelId) >= SILVER_STARS
            }
        }
        else -> {
            (1..SECRET_SILVER_ORDER).all { index ->
                val required = byOrder[index]
                required != null && starsOf(required.id, progressByLevelId) >= GOLD_STARS
            }
        }
    }

    private fun starsOf(levelId: String, progressByLevelId: Map<String, LevelProgress>): Int =
        progressByLevelId[levelId]?.bestStars ?: 0

    companion object {
        private const val STANDARD_MAX_ORDER = 5
        private const val SECRET_SILVER_ORDER = 6
        private const val BRONZE_STARS = 1
        private const val SILVER_STARS = 2
        private const val GOLD_STARS = 3
    }
}
