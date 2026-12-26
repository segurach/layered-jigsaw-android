package com.layeredjigsaw.app.core.ui.splash

import android.media.MediaPlayer
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.layeredjigsaw.app.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val KryssAnthracite = Color(0xFF121418)
private val KryssGridLine = Color(0x162B303A)
private val KryssOrange = Color(0xFFFF6200)
private val KryssTitaniumWhite = Color(0xFFF4F6F9)
private val KryssSweepGlow = Color(0x2EFF9E2C)

private const val FADE_IN_MS = 450
private const val HOLD_MS = 1_500L
private const val FADE_OUT_MS = 450
private const val SWEEP_DURATION_MS = 1_400
private const val JINGLE_VOLUME = 0.85f
private const val GRID_STEP_PX = 64f
private const val INITIAL_EMBLEM_SCALE = 0.92f
private const val SWEEP_SPAN_RATIO = 1.4f
private const val SWEEP_OFFSET_RATIO = 0.2f
private const val SWEEP_HALF_WIDTH_RATIO = 0.25f

@Composable
fun KryssStudioSplashOverlay(onFinished: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val contentAlpha = remember { Animatable(0f) }
    val emblemScale = remember { Animatable(INITIAL_EMBLEM_SCALE) }
    val sweepProgress = remember { Animatable(0f) }

    DisposableEffect(context) {
        val player = runCatching {
            MediaPlayer.create(context, R.raw.sfx_kryss_studio)?.apply {
                setVolume(JINGLE_VOLUME, JINGLE_VOLUME)
                start()
            }
        }.getOrNull()
        onDispose {
            runCatching {
                player?.let {
                    if (it.isPlaying) it.stop()
                    it.release()
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        launch {
            contentAlpha.animateTo(1f, animationSpec = tween(FADE_IN_MS, easing = FastOutSlowInEasing))
        }
        launch {
            emblemScale.animateTo(1f, animationSpec = tween(FADE_IN_MS, easing = FastOutSlowInEasing))
        }
        launch {
            delay(FADE_IN_MS.toLong())
            sweepProgress.animateTo(1f, animationSpec = tween(SWEEP_DURATION_MS, easing = LinearEasing))
        }
        delay(FADE_IN_MS.toLong() + HOLD_MS)
        contentAlpha.animateTo(0f, animationSpec = tween(FADE_OUT_MS, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(KryssAnthracite)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            ),
        contentAlignment = Alignment.Center
    ) {
        KryssBackdropGrid(sweepFraction = sweepProgress.value)
        KryssBrandLockup(
            alpha = contentAlpha.value,
            scale = emblemScale.value
        )
    }
}

@Composable
private fun KryssBackdropGrid(sweepFraction: Float) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        var x = 0f
        while (x < size.width) {
            drawLine(KryssGridLine, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
            x += GRID_STEP_PX
        }
        var y = 0f
        while (y < size.height) {
            drawLine(KryssGridLine, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            y += GRID_STEP_PX
        }
        if (sweepFraction > 0f && sweepFraction < 1f) {
            val sweepX = size.width * (sweepFraction * SWEEP_SPAN_RATIO - SWEEP_OFFSET_RATIO)
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, KryssSweepGlow, Color.Transparent),
                    startX = sweepX - size.width * SWEEP_HALF_WIDTH_RATIO,
                    endX = sweepX + size.width * SWEEP_HALF_WIDTH_RATIO
                )
            )
        }
    }
}

@Composable
private fun KryssBrandLockup(alpha: Float, scale: Float) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.graphicsLayer {
            this.alpha = alpha
            scaleX = scale
            scaleY = scale
        }
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_kryss_studio_emblem),
            contentDescription = stringResource(id = R.string.credits_studio_value),
            modifier = Modifier.size(136.dp)
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = stringResource(id = R.string.studio_brand_line_1),
            color = KryssTitaniumWhite,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 6.sp
        )
        Text(
            text = stringResource(id = R.string.studio_brand_line_2),
            color = KryssTitaniumWhite.copy(alpha = 0.85f),
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 8.sp
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(id = R.string.studio_splash_presents),
            color = KryssOrange,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 4.sp
        )
    }
}
