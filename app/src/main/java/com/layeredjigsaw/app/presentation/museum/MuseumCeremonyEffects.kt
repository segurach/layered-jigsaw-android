package com.layeredjigsaw.app.presentation.museum

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.layeredjigsaw.app.R
import com.layeredjigsaw.app.core.ui.theme.LayeredJigsawTheme
import com.layeredjigsaw.app.domain.model.DifficultyRank
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

private const val STAR_REVEAL_STEP_MS = 180L
private const val CELEBRATION_SEED = 80_801L
private const val SILVER_SPARKLE_COUNT = 24
private const val GOLD_PETAL_COUNT = 38
private const val SILVER_DURATION_MS = 4_200
private const val GOLD_DURATION_MS = 5_800
private const val MAX_SWAY_PX = 36f
private const val PARTICLE_FADE_IN_END = 0.12f
private const val PARTICLE_FADE_OUT_START = 0.72f
private const val SWAY_FREQUENCY = 6f
private const val GOLD_FALL_SPAN = 1.35f
private const val LEAF_MARGIN_PX = 24f
private const val LEAF_ASPECT_HEIGHT = 0.56f
private const val LEAF_HALF_HEIGHT = 0.28f
private const val SILVER_RISE_SPAN = 0.25f
private const val TWINKLE_BASE = 0.45f
private const val TWINKLE_RANGE = 0.55f
private const val TWINKLE_FREQUENCY = 12f
private const val GOLD_PARTICLE_ALPHA = 0.9f
private const val SILVER_PARTICLE_ALPHA = 0.85f

private val GoldLeafColor = Color(0xFFE5B94C)
private val GoldShimmerColor = Color(0xFFFFE599)
private val SilverSparkColor = Color(0xFFDDE4EC)
private val WaxSealCrimsonGold = Color(0xFF9E6B24)

private data class CeremonyParticle(
    val startXRatio: Float,
    val startYRatio: Float,
    val speedRatio: Float,
    val phaseOffset: Float,
    val sizePx: Float,
    val baseRotation: Float,
    val spinDegrees: Float,
    val isBright: Boolean
)

@Composable
fun MuseumVictoryCeremonyBadge(rank: DifficultyRank, modifier: Modifier = Modifier) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    val containerColor = when (rank) {
        DifficultyRank.BRONZE -> extendedColors.rankBronzeContainer
        DifficultyRank.SILVER -> extendedColors.rankSilverContainer
        DifficultyRank.GOLD -> extendedColors.rankGoldContainer
    }
    val borderColor = when (rank) {
        DifficultyRank.BRONZE -> extendedColors.rankBronze
        DifficultyRank.SILVER -> extendedColors.rankSilver
        DifficultyRank.GOLD -> extendedColors.rankGold
    }
    val labelRes = when (rank) {
        DifficultyRank.BRONZE -> R.string.museum_victory_badge
        DifficultyRank.SILVER -> R.string.museum_victory_badge_silver
        DifficultyRank.GOLD -> R.string.museum_victory_badge_gold
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = containerColor,
        border = BorderStroke(if (rank == DifficultyRank.GOLD) 1.5.dp else 1.dp, borderColor),
        shadowElevation = if (rank == DifficultyRank.GOLD) 4.dp else 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CascadingRankStars(starCount = rank.stars)
            Text(
                text = stringResource(id = labelRes),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun CascadingRankStars(starCount: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for (i in 1..starCount) {
            var revealed by remember(starCount) { mutableStateOf(false) }
            LaunchedEffect(starCount) {
                delay(i * STAR_REVEAL_STEP_MS)
                revealed = true
            }
            val scale by animateFloatAsState(
                targetValue = if (revealed) 1f else 0.1f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "museumStar_$i"
            )
            Icon(
                painter = painterResource(id = R.drawable.ic_star_filled),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
            )
        }
    }
}

@Composable
fun MuseumGoldWaxSeal(modifier: Modifier = Modifier) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = WaxSealCrimsonGold,
        border = BorderStroke(2.dp, extendedColors.rankGold),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_star_filled),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = stringResource(id = R.string.museum_gold_wax_seal),
                color = GoldShimmerColor,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
        }
    }
}

@Composable
fun MuseumMilestonePill(progress: MuseumMilestoneProgress, modifier: Modifier = Modifier) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    val isGold = progress.targetRank == DifficultyRank.GOLD
    val textRes = if (isGold) R.string.museum_milestone_gold else R.string.museum_milestone_silver

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = extendedColors.paperCard.copy(alpha = 0.92f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isGold) extendedColors.rankGold else extendedColors.rankSilver
        )
    ) {
        Text(
            text = stringResource(id = textRes, progress.completedCount, progress.requiredCount),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun MuseumCelebrationParticles(rank: DifficultyRank, modifier: Modifier = Modifier) {
    if (rank == DifficultyRank.BRONZE) return
    val isGold = rank == DifficultyRank.GOLD
    val count = if (isGold) GOLD_PETAL_COUNT else SILVER_SPARKLE_COUNT
    val durationMs = if (isGold) GOLD_DURATION_MS else SILVER_DURATION_MS

    val particles = remember(rank) {
        val rng = Random(CELEBRATION_SEED + rank.ordinal)
        List(count) {
            CeremonyParticle(
                startXRatio = rng.nextFloat(),
                startYRatio = if (isGold) -rng.nextFloat() * 0.45f else 0.15f + rng.nextFloat() * 0.75f,
                speedRatio = 0.55f + rng.nextFloat() * 0.65f,
                phaseOffset = rng.nextFloat() * (2f * PI.toFloat()),
                sizePx = if (isGold) 9f + rng.nextFloat() * 9f else 3f + rng.nextFloat() * 4f,
                baseRotation = rng.nextFloat() * 360f,
                spinDegrees = (rng.nextFloat() - 0.5f) * 320f,
                isBright = rng.nextBoolean()
            )
        }
    }

    val progress = remember(rank) { Animatable(0f) }
    LaunchedEffect(rank) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMs, easing = LinearEasing))
    }

    val t = progress.value
    if (t >= 1f) return
    val alpha = when {
        t < PARTICLE_FADE_IN_END -> t / PARTICLE_FADE_IN_END
        t > PARTICLE_FADE_OUT_START -> (1f - t) / (1f - PARTICLE_FADE_OUT_START)
        else -> 1f
    }.coerceIn(0f, 1f)

    Canvas(modifier = modifier.fillMaxSize()) {
        particles.forEach { p ->
            val sway = sin((t * SWAY_FREQUENCY + p.phaseOffset).toDouble()).toFloat() * MAX_SWAY_PX
            val x = p.startXRatio * size.width + sway
            if (isGold) {
                val y = (p.startYRatio + t * p.speedRatio * GOLD_FALL_SPAN) * size.height
                if (y in -LEAF_MARGIN_PX..(size.height + LEAF_MARGIN_PX)) {
                    val baseColor = if (p.isBright) GoldShimmerColor else GoldLeafColor
                    val color = baseColor.copy(alpha = alpha * GOLD_PARTICLE_ALPHA)
                    rotate(degrees = p.baseRotation + t * p.spinDegrees, pivot = Offset(x, y)) {
                        drawOval(
                            color = color,
                            topLeft = Offset(x - p.sizePx / 2f, y - p.sizePx * LEAF_HALF_HEIGHT),
                            size = Size(p.sizePx, p.sizePx * LEAF_ASPECT_HEIGHT)
                        )
                    }
                }
            } else {
                val y = (p.startYRatio - t * p.speedRatio * SILVER_RISE_SPAN) * size.height
                val pulse = sin((t * TWINKLE_FREQUENCY + p.phaseOffset).toDouble()).toFloat().coerceAtLeast(0f)
                val twinkle = TWINKLE_BASE + TWINKLE_RANGE * pulse
                drawCircle(
                    color = SilverSparkColor.copy(alpha = alpha * twinkle * SILVER_PARTICLE_ALPHA),
                    radius = p.sizePx,
                    center = Offset(x, y)
                )
            }
        }
    }
}
