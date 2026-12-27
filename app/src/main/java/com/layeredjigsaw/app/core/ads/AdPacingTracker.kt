package com.layeredjigsaw.app.core.ads

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.layeredjigsaw.app.domain.policy.AdPacingPolicy
import com.layeredjigsaw.app.domain.policy.AdPacingSnapshot
import com.layeredjigsaw.app.domain.policy.InterstitialDecision
import kotlinx.coroutines.flow.first
import timber.log.Timber

/**
 * Tracks persisted and session-level ad pacing metrics and delegates every interstitial decision
 * to the pure domain [AdPacingPolicy].
 */
class AdPacingTracker(
    private val dataStore: DataStore<Preferences>,
    private val policy: AdPacingPolicy = AdPacingPolicy(),
    private val clockMillis: () -> Long = System::currentTimeMillis
) {
    private var puzzleStartedAtMs: Long? = null
    private var lastPuzzleDurationMs: Long = 0L
    private var watchedRewardedInLastPuzzle: Boolean = false
    private var lastInterstitialShownAtMs: Long? = null
    private var pendingMuseumExitCheck: Boolean = false

    fun onPuzzleStarted() {
        puzzleStartedAtMs = clockMillis()
        watchedRewardedInLastPuzzle = false
        pendingMuseumExitCheck = false
    }

    fun onRewardedAdEarned() {
        watchedRewardedInLastPuzzle = true
    }

    suspend fun onPuzzleCompleted() {
        val now = clockMillis()
        lastPuzzleDurationMs = puzzleStartedAtMs?.let { (now - it).coerceAtLeast(0L) } ?: 0L
        puzzleStartedAtMs = null
        pendingMuseumExitCheck = true
        dataStore.edit { prefs ->
            val current = prefs[KEY_COMPLETED_PUZZLES] ?: 0
            prefs[KEY_COMPLETED_PUZZLES] = current + 1
        }
    }

    suspend fun evaluateMuseumExit(): InterstitialDecision {
        if (!pendingMuseumExitCheck) {
            return InterstitialDecision.SKIP_SHORT_SESSION
        }
        pendingMuseumExitCheck = false
        val prefs = dataStore.data.first()
        val snapshot = AdPacingSnapshot(
            completedPuzzlesCount = prefs[KEY_COMPLETED_PUZZLES] ?: 0,
            lastPuzzleDurationMs = lastPuzzleDurationMs,
            watchedRewardedInLastPuzzle = watchedRewardedInLastPuzzle,
            lastInterstitialShownAtMs = lastInterstitialShownAtMs,
            nowMs = clockMillis(),
            adsRemoved = prefs[KEY_ADS_REMOVED] ?: false
        )
        val decision = policy.evaluateMuseumExit(snapshot)
        Timber.i(
            "AdPacing decision=%s (completed=%d, durationMs=%d, rewardedGrace=%s)",
            decision,
            snapshot.completedPuzzlesCount,
            snapshot.lastPuzzleDurationMs,
            snapshot.watchedRewardedInLastPuzzle
        )
        return decision
    }

    fun onInterstitialShown() {
        lastInterstitialShownAtMs = clockMillis()
        watchedRewardedInLastPuzzle = false
    }

    companion object {
        private val KEY_COMPLETED_PUZZLES = intPreferencesKey("ad_completed_puzzles_count")
        private val KEY_ADS_REMOVED = booleanPreferencesKey("ad_ads_removed")
    }
}
