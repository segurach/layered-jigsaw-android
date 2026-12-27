package com.layeredjigsaw.app.presentation.navigation

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.layeredjigsaw.app.core.di.AppContainer
import com.layeredjigsaw.app.core.logging.DiagnosticScreen
import com.layeredjigsaw.app.domain.model.DifficultyRank
import com.layeredjigsaw.app.presentation.characters.CharacterSelectorScreen
import com.layeredjigsaw.app.presentation.characters.CharacterSelectorViewModel
import com.layeredjigsaw.app.presentation.gallery.GalleryScreen
import com.layeredjigsaw.app.presentation.gallery.GalleryViewModel
import com.layeredjigsaw.app.presentation.museum.MuseumScreen
import com.layeredjigsaw.app.presentation.museum.MuseumViewModel
import com.layeredjigsaw.app.presentation.puzzle.PuzzleScreen
import com.layeredjigsaw.app.presentation.puzzle.PuzzleUseCases
import com.layeredjigsaw.app.presentation.puzzle.PuzzleViewModel
import kotlinx.coroutines.launch

private const val ROUTE_CHARACTERS = "characters"
private const val ROUTE_GALLERY = "gallery/{characterId}"
private const val ROUTE_PUZZLE = "puzzle/{levelId}/{rank}"
private const val ROUTE_MUSEUM = "museum/{levelId}?rank={rank}"
private const val ROUTE_DIAGNOSTIC = "diagnostic"
private const val ARG_CHARACTER_ID = "characterId"
private const val ARG_LEVEL_ID = "levelId"
private const val ARG_RANK = "rank"

@Composable
fun LayeredJigsawNavHost(appContainer: AppContainer, modifier: Modifier = Modifier) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = ROUTE_CHARACTERS,
        modifier = modifier
    ) {
        charactersRoute(appContainer, navController)
        galleryRoute(appContainer, navController)
        puzzleRoute(appContainer, navController)
        museumRoute(appContainer, navController)
        diagnosticRoute(appContainer, navController)
    }
}

private fun NavGraphBuilder.charactersRoute(appContainer: AppContainer, navController: NavHostController) {
    composable(ROUTE_CHARACTERS) {
        MenuMusicLifecycleEffect(appContainer)
        val scope = rememberCoroutineScope()
        val activity = LocalActivity.current
        val showPrivacyOptions by appContainer.adConsentManager.isPrivacyOptionsRequired
            .collectAsStateWithLifecycle()
        val hasSeenTutorial by appContainer.tutorialPreferences.hasSeenTutorialFlow
            .collectAsStateWithLifecycle(initialValue = true)
        var isMuted by remember(appContainer.audioEngine) {
            mutableStateOf(appContainer.audioEngine.isMuted())
        }
        val viewModel: CharacterSelectorViewModel = viewModel(
            factory = CharacterSelectorViewModel.factory(
                levelRepository = appContainer.levelRepository,
                progressRepository = appContainer.progressRepository,
                diagnosticsEnabled = appContainer.diagnosticsEnabled,
                sessionRepository = appContainer.sessionRepository
            )
        )
        CharacterSelectorScreen(
            viewModel = viewModel,
            isMuted = isMuted,
            showTutorialInitially = !hasSeenTutorial,
            showPrivacyOptions = showPrivacyOptions,
            onOpenPrivacyOptions = {
                if (activity != null) {
                    appContainer.adConsentManager.showPrivacyOptionsForm(activity)
                }
            },
            onToggleMute = {
                val next = !isMuted
                isMuted = next
                appContainer.audioEngine.setMuted(next)
            },
            onTutorialDismissed = {
                scope.launch { appContainer.tutorialPreferences.markTutorialSeen() }
            },
            onNavigateToGallery = { characterId -> navController.navigate("gallery/$characterId") },
            onNavigateToPuzzle = { levelId, rank ->
                navController.navigate("puzzle/$levelId/${rank.name}")
            },
            onNavigateToDiagnostics = {
                if (appContainer.logFileStore != null) {
                    navController.navigate(ROUTE_DIAGNOSTIC)
                }
            }
        )
    }
}

private fun NavGraphBuilder.galleryRoute(appContainer: AppContainer, navController: NavHostController) {
    composable(
        route = ROUTE_GALLERY,
        arguments = listOf(navArgument(ARG_CHARACTER_ID) { type = NavType.StringType })
    ) { backStackEntry ->
        MenuMusicLifecycleEffect(appContainer)
        val characterId = backStackEntry.arguments?.getString(ARG_CHARACTER_ID).orEmpty()
        val viewModel: GalleryViewModel = viewModel(
            factory = GalleryViewModel.factory(
                characterId = characterId,
                levelRepository = appContainer.levelRepository,
                progressRepository = appContainer.progressRepository,
                computeUnlockStatus = appContainer.computeUnlockStatusUseCase
            )
        )
        GalleryScreen(
            viewModel = viewModel,
            onNavigateBack = { navController.popBackStack() },
            onNavigateToPuzzle = { levelId, rank ->
                navController.navigate("puzzle/$levelId/${rank.name}")
            },
            onNavigateToMuseum = { levelId ->
                navController.navigate("museum/$levelId")
            }
        )
    }
}

private fun NavGraphBuilder.puzzleRoute(appContainer: AppContainer, navController: NavHostController) {
    composable(
        route = ROUTE_PUZZLE,
        arguments = listOf(
            navArgument(ARG_LEVEL_ID) { type = NavType.StringType },
            navArgument(ARG_RANK) { type = NavType.StringType }
        )
    ) { backStackEntry ->
        val levelId = backStackEntry.arguments?.getString(ARG_LEVEL_ID).orEmpty()
        val rankName = backStackEntry.arguments?.getString(ARG_RANK).orEmpty()
        val rank = DifficultyRank.entries.firstOrNull { it.name == rankName } ?: DifficultyRank.BRONZE
        val useCases = PuzzleUseCases(
            generatePuzzle = appContainer.generatePuzzleUseCase,
            snapAndCluster = appContainer.snapAndClusterUseCase,
            validateLayer = appContainer.validateLayerCompletionUseCase,
            computeUnlockStatus = appContainer.computeUnlockStatusUseCase
        )
        val viewModel: PuzzleViewModel = viewModel(
            factory = PuzzleViewModel.factory(
                levelId = levelId,
                rank = rank,
                levelRepository = appContainer.levelRepository,
                progressRepository = appContainer.progressRepository,
                sessionRepository = appContainer.sessionRepository,
                useCases = useCases,
                rewardedAdService = appContainer.rewardedAdService,
                onPuzzleStarted = appContainer.adPacingTracker::onPuzzleStarted,
                onPuzzleCompleted = appContainer.adPacingTracker::onPuzzleCompleted
            )
        )
        PuzzleScreen(
            viewModel = viewModel,
            layerLoader = appContainer.puzzleLayerLoader,
            audioEngine = appContainer.audioEngine,
            onNavigateBack = { navController.popBackStack() },
            onNavigateToMuseum = { completedLevelId, completedRank ->
                navController.navigate("museum/$completedLevelId?rank=${completedRank.name}") {
                    popUpTo(ROUTE_PUZZLE) { inclusive = true }
                }
            }
        )
    }
}

private fun NavGraphBuilder.museumRoute(appContainer: AppContainer, navController: NavHostController) {
    composable(
        route = ROUTE_MUSEUM,
        arguments = listOf(
            navArgument(ARG_LEVEL_ID) { type = NavType.StringType },
            navArgument(ARG_RANK) {
                type = NavType.StringType
                defaultValue = ""
            }
        )
    ) { backStackEntry ->
        MuseumMusicLifecycleEffect(appContainer)
        val levelId = backStackEntry.arguments?.getString(ARG_LEVEL_ID).orEmpty()
        val rankArg = backStackEntry.arguments?.getString(ARG_RANK).orEmpty()
        val completedRank = DifficultyRank.entries.firstOrNull { it.name == rankArg }
        val viewModel: MuseumViewModel = viewModel(
            factory = MuseumViewModel.factory(
                levelId = levelId,
                levelRepository = appContainer.levelRepository,
                progressRepository = appContainer.progressRepository,
                computeUnlockStatus = appContainer.computeUnlockStatusUseCase,
                completedRank = completedRank
            )
        )
        val scope = rememberCoroutineScope()
        var isExitingMuseum by remember { mutableStateOf(false) }
        MuseumScreen(
            viewModel = viewModel,
            onNavigateToNextLevel = { nextLevelId, rank ->
                if (!isExitingMuseum) {
                    isExitingMuseum = true
                    scope.launch {
                        appContainer.interstitialAdService.showMuseumExitInterstitialIfEligible()
                        navController.navigate("puzzle/$nextLevelId/${rank.name}") {
                            popUpTo(ROUTE_MUSEUM) { inclusive = true }
                        }
                    }
                }
            },
            onNavigateToGallery = {
                if (!isExitingMuseum) {
                    isExitingMuseum = true
                    scope.launch {
                        appContainer.interstitialAdService.showMuseumExitInterstitialIfEligible()
                        navController.popBackStack()
                    }
                }
            }
        )
    }
}

private fun NavGraphBuilder.diagnosticRoute(appContainer: AppContainer, navController: NavHostController) {
    composable(ROUTE_DIAGNOSTIC) {
        val store = appContainer.logFileStore
        if (store != null) {
            DiagnosticScreen(
                logFileStore = store,
                onBack = { navController.popBackStack() }
            )
        }
    }
}

@Composable
private fun MenuMusicLifecycleEffect(appContainer: AppContainer) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val audioEngine = appContainer.audioEngine
    DisposableEffect(lifecycleOwner, audioEngine) {
        audioEngine.playMenuMusic()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> audioEngine.pauseMusic()
                Lifecycle.Event.ON_RESUME -> audioEngine.resumeMusic()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
}

@Composable
private fun MuseumMusicLifecycleEffect(appContainer: AppContainer) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val audioEngine = appContainer.audioEngine
    DisposableEffect(lifecycleOwner, audioEngine) {
        audioEngine.playMuseumUnderscore()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> audioEngine.pauseMusic()
                Lifecycle.Event.ON_RESUME -> audioEngine.resumeMusic()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
}
