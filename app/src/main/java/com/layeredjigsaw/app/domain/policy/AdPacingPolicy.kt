package com.layeredjigsaw.app.domain.policy

enum class InterstitialDecision {
    SHOW,
    SKIP_ADS_REMOVED,
    SKIP_GRACE_PERIOD,
    SKIP_REWARDED_GRACE,
    SKIP_SHORT_SESSION,
    SKIP_COOLDOWN
}

data class AdPacingSnapshot(
    val completedPuzzlesCount: Int,
    val lastPuzzleDurationMs: Long,
    val watchedRewardedInLastPuzzle: Boolean,
    val lastInterstitialShownAtMs: Long?,
    val nowMs: Long,
    val adsRemoved: Boolean = false
)

/**
 * Pure fair-play interstitial pacing policy (Kryss Studio standard):
 * - Zero interstitials if ads are removed.
 * - New-player grace period on the first 2 completed puzzles.
 * - Skipped when the player already voluntarily watched a rewarded ad during the puzzle.
 * - Skipped on very short sessions (< 60s).
 * - Strict cooldown (>= 3 minutes) between interstitials.
 */
class AdPacingPolicy(
    private val graceCompletedPuzzles: Int = DEFAULT_GRACE_COMPLETED_PUZZLES,
    private val minSessionDurationMs: Long = DEFAULT_MIN_SESSION_MS,
    private val cooldownMs: Long = DEFAULT_COOLDOWN_MS
) {
    fun evaluateMuseumExit(snapshot: AdPacingSnapshot): InterstitialDecision = when {
        snapshot.adsRemoved -> InterstitialDecision.SKIP_ADS_REMOVED
        snapshot.completedPuzzlesCount <= graceCompletedPuzzles -> InterstitialDecision.SKIP_GRACE_PERIOD
        snapshot.watchedRewardedInLastPuzzle -> InterstitialDecision.SKIP_REWARDED_GRACE
        snapshot.lastPuzzleDurationMs < minSessionDurationMs -> InterstitialDecision.SKIP_SHORT_SESSION
        isInCooldown(snapshot.lastInterstitialShownAtMs, snapshot.nowMs) -> InterstitialDecision.SKIP_COOLDOWN
        else -> InterstitialDecision.SHOW
    }

    private fun isInCooldown(lastShownAtMs: Long?, nowMs: Long): Boolean {
        if (lastShownAtMs == null) return false
        return (nowMs - lastShownAtMs) < cooldownMs
    }

    companion object {
        const val DEFAULT_GRACE_COMPLETED_PUZZLES = 2
        const val DEFAULT_MIN_SESSION_MS = 60_000L
        const val DEFAULT_COOLDOWN_MS = 180_000L
    }
}
