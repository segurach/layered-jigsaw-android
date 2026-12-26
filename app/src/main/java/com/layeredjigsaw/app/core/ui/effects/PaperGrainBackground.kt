package com.layeredjigsaw.app.core.ui.effects

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import kotlin.random.Random

private const val GRAIN_SEED = 20_261_226L
private const val SPECK_COUNT = 180
private const val FIBER_COUNT = 26
private const val MIN_SPECK_RADIUS = 0.8f
private const val MAX_SPECK_RADIUS = 2.0f
private const val MAX_FIBER_LENGTH_RATIO = 0.045f

private val LightPaperSpeck = Color(0x145E503B)
private val DarkPaperSpeck = Color(0x16E8DEC9)
private val LightPaperFiber = Color(0x0E7A6A52)
private val DarkPaperFiber = Color(0x10C9BDA6)

private data class GrainSpeck(val xRatio: Float, val yRatio: Float, val radius: Float)
private data class GrainFiber(val xRatio: Float, val yRatio: Float, val dxRatio: Float, val dyRatio: Float)

/**
 * Deterministic, allocation-free tactile watercolor paper grain overlay (2-3% opacity)
 * that breaks flat digital fills without impacting readability.
 */
@Composable
fun PaperGrainOverlay(modifier: Modifier = Modifier) {
    val darkTheme = isSystemInDarkTheme()
    val speckColor = if (darkTheme) DarkPaperSpeck else LightPaperSpeck
    val fiberColor = if (darkTheme) DarkPaperFiber else LightPaperFiber

    val specks = remember {
        val rng = Random(GRAIN_SEED)
        List(SPECK_COUNT) {
            GrainSpeck(
                xRatio = rng.nextFloat(),
                yRatio = rng.nextFloat(),
                radius = MIN_SPECK_RADIUS + rng.nextFloat() * (MAX_SPECK_RADIUS - MIN_SPECK_RADIUS)
            )
        }
    }
    val fibers = remember {
        val rng = Random(GRAIN_SEED + 1L)
        List(FIBER_COUNT) {
            GrainFiber(
                xRatio = rng.nextFloat(),
                yRatio = rng.nextFloat(),
                dxRatio = (rng.nextFloat() - 0.5f) * MAX_FIBER_LENGTH_RATIO,
                dyRatio = (rng.nextFloat() - 0.5f) * MAX_FIBER_LENGTH_RATIO
            )
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        specks.forEach { speck ->
            drawCircle(
                color = speckColor,
                radius = speck.radius,
                center = Offset(speck.xRatio * size.width, speck.yRatio * size.height)
            )
        }
        fibers.forEach { fiber ->
            val start = Offset(fiber.xRatio * size.width, fiber.yRatio * size.height)
            val end = Offset(
                start.x + fiber.dxRatio * size.width,
                start.y + fiber.dyRatio * size.height
            )
            drawLine(color = fiberColor, start = start, end = end, strokeWidth = 1f)
        }
    }
}
