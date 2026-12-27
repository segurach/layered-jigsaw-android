package com.layeredjigsaw.app.core.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.layeredjigsaw.app.BuildConfig
import com.layeredjigsaw.app.core.ads.AdConsentManager
import com.layeredjigsaw.app.core.ads.AdMobAdManager
import com.layeredjigsaw.app.core.ads.AdPacingTracker
import com.layeredjigsaw.app.core.ads.InterstitialAdService
import com.layeredjigsaw.app.core.ads.RewardedAdService
import com.layeredjigsaw.app.core.audio.AdaptiveAudioEngine
import com.layeredjigsaw.app.core.logging.LogFileStore
import com.layeredjigsaw.app.data.bitmap.AssetPuzzleLayerLoader
import com.layeredjigsaw.app.data.catalog.AssetLevelRepository
import com.layeredjigsaw.app.data.persistence.DataStoreProgressRepository
import com.layeredjigsaw.app.data.persistence.DataStoreSessionRepository
import com.layeredjigsaw.app.data.persistence.TutorialPreferencesRepository
import com.layeredjigsaw.app.domain.repository.LevelRepository
import com.layeredjigsaw.app.domain.repository.ProgressRepository
import com.layeredjigsaw.app.domain.repository.SessionRepository
import com.layeredjigsaw.app.domain.usecase.ComputeUnlockStatusUseCase
import com.layeredjigsaw.app.domain.usecase.GeneratePuzzleUseCase
import com.layeredjigsaw.app.domain.usecase.SnapAndClusterUseCase
import com.layeredjigsaw.app.domain.usecase.ValidateLayerCompletionUseCase

private val Context.appPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "layered_jigsaw_prefs"
)

class AppContainer(
    applicationContext: Context,
    val logFileStore: LogFileStore?
) {
    val diagnosticsEnabled: Boolean = BuildConfig.ENABLE_DIAGNOSTICS

    val levelRepository: LevelRepository = AssetLevelRepository(
        assetManager = applicationContext.assets
    )

    val puzzleLayerLoader: AssetPuzzleLayerLoader = AssetPuzzleLayerLoader(
        assetManager = applicationContext.assets
    )

    val audioEngine: AdaptiveAudioEngine = AdaptiveAudioEngine(
        appContext = applicationContext
    )

    val adConsentManager: AdConsentManager = AdConsentManager()

    val adPacingTracker: AdPacingTracker = AdPacingTracker(
        dataStore = applicationContext.appPreferencesDataStore
    )

    val adManager: AdMobAdManager = AdMobAdManager(
        appContext = applicationContext,
        audioEngine = audioEngine,
        pacingTracker = adPacingTracker
    )

    val rewardedAdService: RewardedAdService = adManager
    val interstitialAdService: InterstitialAdService = adManager

    val progressRepository: ProgressRepository = DataStoreProgressRepository(
        dataStore = applicationContext.appPreferencesDataStore
    )

    val sessionRepository: SessionRepository = DataStoreSessionRepository(
        dataStore = applicationContext.appPreferencesDataStore
    )

    val tutorialPreferences: TutorialPreferencesRepository = TutorialPreferencesRepository(
        dataStore = applicationContext.appPreferencesDataStore
    )

    val generatePuzzleUseCase = GeneratePuzzleUseCase()
    val snapAndClusterUseCase = SnapAndClusterUseCase()
    val validateLayerCompletionUseCase = ValidateLayerCompletionUseCase()
    val computeUnlockStatusUseCase = ComputeUnlockStatusUseCase()
}
