package com.layeredjigsaw.app.domain.policy

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class AdPacingPolicyTest {

    private val policy = AdPacingPolicy()

    @Test
    fun `skips interstitial when ads are removed`() {
        val decision = policy.evaluateMuseumExit(
            AdPacingSnapshot(
                completedPuzzlesCount = 10,
                lastPuzzleDurationMs = 120_000L,
                watchedRewardedInLastPuzzle = false,
                lastInterstitialShownAtMs = null,
                nowMs = 500_000L,
                adsRemoved = true
            )
        )
        assertThat(decision).isEqualTo(InterstitialDecision.SKIP_ADS_REMOVED)
    }

    @Test
    fun `skips interstitial during first two completed puzzles grace period`() {
        val first = policy.evaluateMuseumExit(
            AdPacingSnapshot(
                completedPuzzlesCount = 1,
                lastPuzzleDurationMs = 120_000L,
                watchedRewardedInLastPuzzle = false,
                lastInterstitialShownAtMs = null,
                nowMs = 500_000L
            )
        )
        val second = policy.evaluateMuseumExit(
            AdPacingSnapshot(
                completedPuzzlesCount = 2,
                lastPuzzleDurationMs = 120_000L,
                watchedRewardedInLastPuzzle = false,
                lastInterstitialShownAtMs = null,
                nowMs = 500_000L
            )
        )
        assertThat(first).isEqualTo(InterstitialDecision.SKIP_GRACE_PERIOD)
        assertThat(second).isEqualTo(InterstitialDecision.SKIP_GRACE_PERIOD)
    }

    @Test
    fun `skips interstitial when player already watched rewarded ad during puzzle`() {
        val decision = policy.evaluateMuseumExit(
            AdPacingSnapshot(
                completedPuzzlesCount = 4,
                lastPuzzleDurationMs = 120_000L,
                watchedRewardedInLastPuzzle = true,
                lastInterstitialShownAtMs = null,
                nowMs = 500_000L
            )
        )
        assertThat(decision).isEqualTo(InterstitialDecision.SKIP_REWARDED_GRACE)
    }

    @Test
    fun `skips interstitial on short session under 60 seconds`() {
        val decision = policy.evaluateMuseumExit(
            AdPacingSnapshot(
                completedPuzzlesCount = 4,
                lastPuzzleDurationMs = 45_000L,
                watchedRewardedInLastPuzzle = false,
                lastInterstitialShownAtMs = null,
                nowMs = 500_000L
            )
        )
        assertThat(decision).isEqualTo(InterstitialDecision.SKIP_SHORT_SESSION)
    }

    @Test
    fun `enforces 3 minute cooldown between interstitials and allows once elapsed`() {
        val duringCooldown = policy.evaluateMuseumExit(
            AdPacingSnapshot(
                completedPuzzlesCount = 4,
                lastPuzzleDurationMs = 90_000L,
                watchedRewardedInLastPuzzle = false,
                lastInterstitialShownAtMs = 300_000L,
                nowMs = 479_999L
            )
        )
        val afterCooldown = policy.evaluateMuseumExit(
            AdPacingSnapshot(
                completedPuzzlesCount = 4,
                lastPuzzleDurationMs = 90_000L,
                watchedRewardedInLastPuzzle = false,
                lastInterstitialShownAtMs = 300_000L,
                nowMs = 480_000L
            )
        )
        assertThat(duringCooldown).isEqualTo(InterstitialDecision.SKIP_COOLDOWN)
        assertThat(afterCooldown).isEqualTo(InterstitialDecision.SHOW)
    }
}
