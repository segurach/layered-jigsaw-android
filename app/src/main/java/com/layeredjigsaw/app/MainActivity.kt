package com.layeredjigsaw.app

import android.os.Build
import android.os.Bundle
import android.view.animation.DecelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import com.layeredjigsaw.app.core.ui.splash.KryssStudioSplashOverlay
import com.layeredjigsaw.app.core.ui.theme.LayeredJigsawTheme
import com.layeredjigsaw.app.presentation.navigation.LayeredJigsawNavHost

private const val SPLASH_EXIT_DURATION_MS = 180L

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        splashScreen.setOnExitAnimationListener { splashScreenViewProvider ->
            splashScreenViewProvider.view.animate()
                .alpha(0f)
                .setDuration(SPLASH_EXIT_DURATION_MS)
                .setInterpolator(DecelerateInterpolator())
                .withEndAction {
                    splashScreenViewProvider.remove()
                }
                .start()
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.decorView.isForceDarkAllowed = false
        }

        val appContainer = (application as LayeredJigsawApp).container
        appContainer.adManager.attachActivity(this)
        appContainer.adConsentManager.gatherConsent(this) {
            appContainer.adManager.initializeSdk()
        }

        setContent {
            val darkTheme = isSystemInDarkTheme()
            var showStudioSplash by remember { mutableStateOf(!hasPlayedStudioSplash) }

            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                val lightIconsNeeded = showStudioSplash || darkTheme
                controller.isAppearanceLightStatusBars = !lightIconsNeeded
                controller.isAppearanceLightNavigationBars = !lightIconsNeeded
            }

            LayeredJigsawTheme(darkTheme = darkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (showStudioSplash) {
                        KryssStudioSplashOverlay(
                            onFinished = {
                                hasPlayedStudioSplash = true
                                showStudioSplash = false
                            }
                        )
                    } else {
                        LayeredJigsawNavHost(appContainer = appContainer)
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        (application as? LayeredJigsawApp)?.container?.adManager?.detachActivity(this)
        super.onDestroy()
    }

    companion object {
        private var hasPlayedStudioSplash = false
    }
}
