package com.layeredjigsaw.app.core.ads

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

class RewardedAdServiceTest {

    @Test
    fun `FakeRewardedAdService earns reward by default`() = runTest {
        val service = FakeRewardedAdService()
        assertThat(service.isReady).isTrue()
        assertThat(service.showRewardedAd(AdPlacement.RECHARGE_GHOST))
            .isEqualTo(RewardedAdResult.RewardEarned)
    }

    @Test
    fun `AdMobRewardedAdServiceStub reports unavailable safely`() = runTest {
        val stub = AdMobRewardedAdServiceStub()
        assertThat(stub.isReady).isFalse()
        assertThat(stub.showRewardedAd(AdPlacement.RECHARGE_AIM))
            .isInstanceOf(RewardedAdResult.Unavailable::class.java)
    }
}
