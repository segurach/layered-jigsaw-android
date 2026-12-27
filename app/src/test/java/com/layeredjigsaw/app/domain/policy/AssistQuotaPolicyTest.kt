package com.layeredjigsaw.app.domain.policy

import com.google.common.truth.Truth.assertThat
import com.layeredjigsaw.app.domain.model.DifficultyRank
import org.junit.jupiter.api.Test

class AssistQuotaPolicyTest {

    @Test
    fun `initial charges scale cleanly with difficulty and keep aim scarce`() {
        assertThat(AssistQuotaPolicy.initialCharges(AssistType.GHOST, DifficultyRank.BRONZE)).isEqualTo(2)
        assertThat(AssistQuotaPolicy.initialCharges(AssistType.GHOST, DifficultyRank.SILVER)).isEqualTo(3)
        assertThat(AssistQuotaPolicy.initialCharges(AssistType.GHOST, DifficultyRank.GOLD)).isEqualTo(3)

        assertThat(AssistQuotaPolicy.initialCharges(AssistType.AIM, DifficultyRank.BRONZE)).isEqualTo(1)
        assertThat(AssistQuotaPolicy.initialCharges(AssistType.AIM, DifficultyRank.SILVER)).isEqualTo(1)
        assertThat(AssistQuotaPolicy.initialCharges(AssistType.AIM, DifficultyRank.GOLD)).isEqualTo(2)
    }

    @Test
    fun `recharge amounts and caps prevent ad-to-win farming on gold`() {
        assertThat(AssistQuotaPolicy.rechargeAmount(AssistType.GHOST, DifficultyRank.GOLD)).isEqualTo(2)
        assertThat(AssistQuotaPolicy.maxRecharges(AssistType.GHOST)).isEqualTo(2)

        assertThat(AssistQuotaPolicy.rechargeAmount(AssistType.AIM, DifficultyRank.BRONZE)).isEqualTo(1)
        assertThat(AssistQuotaPolicy.rechargeAmount(AssistType.AIM, DifficultyRank.SILVER)).isEqualTo(1)
        assertThat(AssistQuotaPolicy.rechargeAmount(AssistType.AIM, DifficultyRank.GOLD)).isEqualTo(2)
        assertThat(AssistQuotaPolicy.maxRecharges(AssistType.AIM)).isEqualTo(1)
    }

    @Test
    fun `canRecharge enforces both empty charges and cap limit`() {
        assertThat(AssistQuotaPolicy.canRecharge(AssistType.AIM, currentCharges = 1, rechargesUsed = 0)).isFalse()
        assertThat(AssistQuotaPolicy.canRecharge(AssistType.AIM, currentCharges = 0, rechargesUsed = 0)).isTrue()
        assertThat(AssistQuotaPolicy.canRecharge(AssistType.AIM, currentCharges = 0, rechargesUsed = 1)).isFalse()

        assertThat(AssistQuotaPolicy.canRecharge(AssistType.GHOST, currentCharges = 0, rechargesUsed = 1)).isTrue()
        assertThat(AssistQuotaPolicy.canRecharge(AssistType.GHOST, currentCharges = 0, rechargesUsed = 2)).isFalse()
    }
}
