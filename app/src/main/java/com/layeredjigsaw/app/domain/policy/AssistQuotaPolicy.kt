package com.layeredjigsaw.app.domain.policy

import com.layeredjigsaw.app.domain.model.DifficultyRank

enum class AssistType {
    GHOST,
    AIM
}

/**
 * Pure game-balance policy governing starting assist charges and per-puzzle rewarded ad caps.
 * Prevents "ad-to-win" farming on higher ranks while keeping assists helpful on genuine roadblocks.
 */
object AssistQuotaPolicy {
    private const val GHOST_BRONZE_INITIAL = 2
    private const val GHOST_SILVER_INITIAL = 3
    private const val GHOST_GOLD_INITIAL = 3
    private const val GHOST_RECHARGE_AMOUNT = 2
    private const val GHOST_MAX_RECHARGES = 2

    private const val AIM_BRONZE_INITIAL = 1
    private const val AIM_SILVER_INITIAL = 1
    private const val AIM_GOLD_INITIAL = 2
    private const val AIM_STANDARD_RECHARGE_AMOUNT = 1
    private const val AIM_GOLD_RECHARGE_AMOUNT = 2
    private const val AIM_MAX_RECHARGES = 1

    fun initialCharges(type: AssistType, rank: DifficultyRank): Int = when (type) {
        AssistType.GHOST -> when (rank) {
            DifficultyRank.BRONZE -> GHOST_BRONZE_INITIAL
            DifficultyRank.SILVER -> GHOST_SILVER_INITIAL
            DifficultyRank.GOLD -> GHOST_GOLD_INITIAL
        }
        AssistType.AIM -> when (rank) {
            DifficultyRank.BRONZE -> AIM_BRONZE_INITIAL
            DifficultyRank.SILVER -> AIM_SILVER_INITIAL
            DifficultyRank.GOLD -> AIM_GOLD_INITIAL
        }
    }

    fun rechargeAmount(type: AssistType, rank: DifficultyRank): Int = when (type) {
        AssistType.GHOST -> GHOST_RECHARGE_AMOUNT
        AssistType.AIM -> if (rank == DifficultyRank.GOLD) {
            AIM_GOLD_RECHARGE_AMOUNT
        } else {
            AIM_STANDARD_RECHARGE_AMOUNT
        }
    }

    fun maxRecharges(type: AssistType): Int = when (type) {
        AssistType.GHOST -> GHOST_MAX_RECHARGES
        AssistType.AIM -> AIM_MAX_RECHARGES
    }

    fun canRecharge(type: AssistType, currentCharges: Int, rechargesUsed: Int): Boolean =
        currentCharges <= 0 && rechargesUsed < maxRecharges(type)
}
