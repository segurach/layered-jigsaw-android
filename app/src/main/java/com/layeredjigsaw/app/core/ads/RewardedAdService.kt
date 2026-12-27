package com.layeredjigsaw.app.core.ads

import timber.log.Timber

enum class AdPlacement {
    RECHARGE_GHOST,
    RECHARGE_AIM
}

sealed interface RewardedAdResult {
    data object RewardEarned : RewardedAdResult
    data object Dismissed : RewardedAdResult
    data class Unavailable(val reason: String) : RewardedAdResult
}

/**
 * Abstraction for strictly voluntary rewarded ads (zero pay-to-win, never mid-action).
 * `debug` and tests use [FakeRewardedAdService]; `staging`/`release` can swap in the
 * real Google Mobile Ads implementation once Play Console ad unit IDs are issued.
 */
interface RewardedAdService {
    val isReady: Boolean
    suspend fun showRewardedAd(placement: AdPlacement): RewardedAdResult
}

interface InterstitialAdService {
    suspend fun showMuseumExitInterstitialIfEligible(): Boolean
}

class FakeRewardedAdService(
    private val nextResult: () -> RewardedAdResult = { RewardedAdResult.RewardEarned }
) : RewardedAdService {
    override val isReady: Boolean = true

    override suspend fun showRewardedAd(placement: AdPlacement): RewardedAdResult {
        Timber.d("FakeRewardedAdService.showRewardedAd(placement=%s)", placement)
        return nextResult()
    }
}

class FakeInterstitialAdService(
    private val shouldShow: Boolean = false
) : InterstitialAdService {
    override suspend fun showMuseumExitInterstitialIfEligible(): Boolean = shouldShow
}

class AdMobRewardedAdServiceStub : RewardedAdService {
    override val isReady: Boolean = false

    override suspend fun showRewardedAd(placement: AdPlacement): RewardedAdResult {
        Timber.i("AdMob SDK not yet configured for placement=%s", placement)
        return RewardedAdResult.Unavailable("AdMob ad unit ID not configured")
    }
}
