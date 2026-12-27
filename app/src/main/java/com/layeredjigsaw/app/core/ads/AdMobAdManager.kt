package com.layeredjigsaw.app.core.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.layeredjigsaw.app.R
import com.layeredjigsaw.app.core.audio.AdaptiveAudioEngine
import com.layeredjigsaw.app.domain.policy.InterstitialDecision
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber

private const val REWARDED_ON_DEMAND_TIMEOUT_MS = 5_000L

/**
 * Production Google AdMob controller managing SDK initialization, background preloading,
 * audio ducking/pausing during full-screen ads, and zero-leak Activity referencing (Rule 4).
 */
class AdMobAdManager(
    private val appContext: Context,
    private val audioEngine: AdaptiveAudioEngine,
    private val pacingTracker: AdPacingTracker
) : RewardedAdService, InterstitialAdService {

    private val sdkInitialized = AtomicBoolean(false)
    private var activityRef: WeakReference<Activity> = WeakReference(null)
    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var isLoadingInterstitial = false
    private var isLoadingRewarded = false

    private val interstitialUnitId: String = appContext.getString(R.string.admob_interstitial_unit_id)
    private val rewardedUnitId: String = appContext.getString(R.string.admob_rewarded_unit_id)

    override val isReady: Boolean
        get() = rewardedAd != null

    fun attachActivity(activity: Activity) {
        activityRef = WeakReference(activity)
    }

    fun detachActivity(activity: Activity) {
        if (activityRef.get() === activity) {
            activityRef = WeakReference(null)
        }
    }

    fun initializeSdk() {
        if (!sdkInitialized.compareAndSet(false, true)) return
        MobileAds.initialize(appContext) {
            Timber.i("AdMob SDK initialized")
            preloadInterstitial()
            preloadRewarded()
        }
    }

    fun preloadInterstitial() {
        if (!sdkInitialized.get() || interstitialAd != null || isLoadingInterstitial) return
        isLoadingInterstitial = true
        InterstitialAd.load(
            appContext,
            interstitialUnitId,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    isLoadingInterstitial = false
                    interstitialAd = ad
                    Timber.d("Interstitial ad preloaded")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    isLoadingInterstitial = false
                    interstitialAd = null
                    Timber.w("Interstitial preload failed (%d): %s", error.code, error.message)
                }
            }
        )
    }

    fun preloadRewarded() {
        if (!sdkInitialized.get() || rewardedAd != null || isLoadingRewarded) return
        isLoadingRewarded = true
        RewardedAd.load(
            appContext,
            rewardedUnitId,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    isLoadingRewarded = false
                    rewardedAd = ad
                    Timber.d("Rewarded ad preloaded")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    isLoadingRewarded = false
                    rewardedAd = null
                    Timber.w("Rewarded preload failed (%d): %s", error.code, error.message)
                }
            }
        )
    }

    override suspend fun showRewardedAd(placement: AdPlacement): RewardedAdResult =
        withContext(Dispatchers.Main.immediate) {
            val activity = activityRef.get()?.takeUnless { it.isFinishing || it.isDestroyed }
            val ad = if (activity != null) rewardedAd ?: loadRewardedOnDemand() else null
            if (activity == null || ad == null) {
                preloadRewarded()
                val reason = if (activity == null) "No active host Activity" else "Rewarded ad unavailable offline"
                RewardedAdResult.Unavailable(reason)
            } else {
                rewardedAd = null
                val result = presentRewardedAd(activity, ad, placement)
                if (result is RewardedAdResult.RewardEarned) {
                    pacingTracker.onRewardedAdEarned()
                }
                preloadRewarded()
                result
            }
        }

    override suspend fun showMuseumExitInterstitialIfEligible(): Boolean = withContext(Dispatchers.Main.immediate) {
        val decision = pacingTracker.evaluateMuseumExit()
        val activity = activityRef.get()
        val ad = interstitialAd
        val canShow = decision == InterstitialDecision.SHOW &&
            ad != null &&
            activity != null &&
            !activity.isFinishing &&
            !activity.isDestroyed

        if (!canShow) {
            if (interstitialAd == null) preloadInterstitial()
            return@withContext false
        }

        interstitialAd = null
        val shown = presentInterstitialAd(requireNotNull(activity), requireNotNull(ad))
        if (shown) {
            pacingTracker.onInterstitialShown()
        }
        preloadInterstitial()
        shown
    }

    private suspend fun loadRewardedOnDemand(): RewardedAd? {
        if (!sdkInitialized.get()) return null
        return withTimeoutOrNull(REWARDED_ON_DEMAND_TIMEOUT_MS) {
            suspendCancellableCoroutine { cont ->
                RewardedAd.load(
                    appContext,
                    rewardedUnitId,
                    AdRequest.Builder().build(),
                    object : RewardedAdLoadCallback() {
                        override fun onAdLoaded(ad: RewardedAd) {
                            if (cont.isActive) cont.resume(ad)
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            Timber.w("On-demand rewarded failed (%d): %s", error.code, error.message)
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                )
            }
        }
    }

    private suspend fun presentRewardedAd(
        activity: Activity,
        ad: RewardedAd,
        placement: AdPlacement
    ): RewardedAdResult = suspendCancellableCoroutine { cont ->
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                audioEngine.pauseMusic()
                Timber.i("Rewarded ad shown for placement=%s", placement)
            }

            override fun onAdDismissedFullScreenContent() {
                audioEngine.resumeMusic()
                val outcome = if (earned) RewardedAdResult.RewardEarned else RewardedAdResult.Dismissed
                if (cont.isActive) cont.resume(outcome)
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                audioEngine.resumeMusic()
                Timber.w("Rewarded ad failed to show (%d): %s", error.code, error.message)
                if (cont.isActive) cont.resume(RewardedAdResult.Unavailable(error.message))
            }
        }
        ad.show(activity) {
            earned = true
        }
    }

    private suspend fun presentInterstitialAd(activity: Activity, ad: InterstitialAd): Boolean =
        suspendCancellableCoroutine { cont ->
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdShowedFullScreenContent() {
                    audioEngine.pauseMusic()
                    Timber.i("Interstitial ad shown on museum exit")
                }

                override fun onAdDismissedFullScreenContent() {
                    audioEngine.resumeMusic()
                    if (cont.isActive) cont.resume(true)
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    audioEngine.resumeMusic()
                    Timber.w("Interstitial failed to show (%d): %s", error.code, error.message)
                    if (cont.isActive) cont.resume(false)
                }
            }
            ad.show(activity)
        }
}
