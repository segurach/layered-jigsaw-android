package com.layeredjigsaw.app.core.ui.effects

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer

private val DefaultPaperBackdropTint = Color(0xCCF9F7F2)

/**
 * Encapsulates API 33+ hardware blur/shader effects with a clean translucent fallback
 * on API 26–32 (never leaks `RenderEffect` calls into screen composables).
 */
object BackdropEffects {
    fun isAgslSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
}

fun Modifier.softPaperBackdrop(blurRadiusPx: Float = 16f, fallbackTint: Color = DefaultPaperBackdropTint): Modifier =
    composed {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && blurRadiusPx > 0f) {
            this.graphicsLayer {
                renderEffect = RenderEffect
                    .createBlurEffect(blurRadiusPx, blurRadiusPx, Shader.TileMode.CLAMP)
                    .asComposeRenderEffect()
            }
        } else {
            this.background(fallbackTint)
        }
    }
