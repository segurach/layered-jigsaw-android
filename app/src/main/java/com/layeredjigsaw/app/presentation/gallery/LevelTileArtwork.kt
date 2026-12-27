package com.layeredjigsaw.app.presentation.gallery

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.layeredjigsaw.app.R
import com.layeredjigsaw.app.core.ui.AssetImage
import com.layeredjigsaw.app.core.ui.theme.LayeredJigsawTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val TILE_IMAGE_ASPECT_RATIO = 0.72f
private const val SILVER_STARS = 2
private const val GOLD_STARS = 3
private const val EMPTY_CANVAS_ALPHA = 0.84f
private const val FULL_ALPHA = 1f
private const val STAMP_BG_ALPHA = 0.88f
private const val SILVER_TRIM_ALPHA = 0.6f
private const val GOLD_FOIL_SWEEP_MS = 3_600
private const val GOLD_FOIL_SPAN = 640f
private const val PARALLAX_CYCLE_MS = 7_200
private const val PARALLAX_PHASE_STEP_RAD = 1.1f
private const val BACK_LAYER_SCALE = 1.05f
private const val MIDDLE_LAYER_SCALE = 1.08f
private const val FRONT_LAYER_SCALE = 1.12f
private const val BACK_SWAY_X_DP = 1.5f
private const val BACK_SWAY_Y_DP = 0.8f
private const val MIDDLE_SWAY_X_DP = 4f
private const val MIDDLE_SWAY_Y_DP = 2f
private const val FRONT_SWAY_X_DP = 6.5f
private const val FRONT_SWAY_Y_DP = 3.5f
private const val FULL_CIRCLE_RAD = (2.0 * PI).toFloat()

private val TileGoldFoilBright = Color(0xFFFFF0B8)
private val LivingBadgeContainer = Color(0xFF9E6B24)

@Composable
internal fun rememberLevelTileBorder(tile: LevelTileUiModel): BorderStroke {
    val extendedColors = LayeredJigsawTheme.extendedColors
    if (tile.isUnlocked && tile.earnedStars >= GOLD_STARS) {
        val transition = rememberInfiniteTransition(label = "tileGoldFoil_${tile.id}")
        val shift by transition.animateFloat(
            initialValue = 0f,
            targetValue = GOLD_FOIL_SPAN,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = GOLD_FOIL_SWEEP_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "tileGoldFoilShift_${tile.id}"
        )
        val brush = Brush.linearGradient(
            colors = listOf(extendedColors.rankGold, TileGoldFoilBright, extendedColors.rankGold),
            start = Offset(shift - GOLD_FOIL_SPAN / 2f, 0f),
            end = Offset(shift, GOLD_FOIL_SPAN / 2f)
        )
        return BorderStroke(width = 2.dp, brush = brush)
    }

    val strokeWidth = when {
        tile.isNewlyUnlocked -> 1.8.dp
        tile.isUnlocked && tile.earnedStars == SILVER_STARS -> 1.5.dp
        else -> 1.dp
    }
    val strokeColor = when {
        tile.isNewlyUnlocked -> extendedColors.rankGold
        tile.isUnlocked && tile.earnedStars == SILVER_STARS -> extendedColors.rankSilver
        else -> MaterialTheme.colorScheme.outline
    }
    return BorderStroke(width = strokeWidth, color = strokeColor)
}

@Composable
internal fun LevelTileArtwork(tile: LevelTileUiModel) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    val silverTrim = if (tile.isUnlocked && tile.earnedStars == SILVER_STARS) {
        Modifier.border(
            width = 1.dp,
            color = extendedColors.rankSilver.copy(alpha = SILVER_TRIM_ALPHA),
            shape = MaterialTheme.shapes.small
        )
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(TILE_IMAGE_ASPECT_RATIO)
            .clip(MaterialTheme.shapes.small)
            .background(extendedColors.paperParchment)
            .then(silverTrim),
        contentAlignment = Alignment.Center
    ) {
        when {
            !tile.isUnlocked -> Icon(
                painter = painterResource(id = R.drawable.ic_hud_lock),
                contentDescription = stringResource(id = R.string.gallery_secret_level_locked),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(32.dp)
            )
            tile.earnedStars >= GOLD_STARS -> LivingParallaxLayers(tile = tile)
            else -> StaticProgressiveLayers(tile = tile)
        }

        PassportOrderStamp(
            orderIndex = tile.orderIndex,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp)
        )

        if (tile.isUnlocked && tile.earnedStars >= GOLD_STARS && tile.hasMuseumVideo) {
            LivingVideoBadge(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
            )
        }
    }
}

@Composable
private fun StaticProgressiveLayers(tile: LevelTileUiModel) {
    val backAlpha = if (tile.earnedStars == 0) EMPTY_CANVAS_ALPHA else FULL_ALPHA
    AssetImage(
        assetPath = tile.previewAsset,
        contentDescription = tile.title,
        alpha = backAlpha,
        modifier = Modifier.fillMaxSize()
    )
    if (tile.earnedStars >= 1 && tile.middleLayerAsset.isNotBlank()) {
        AssetImage(
            assetPath = tile.middleLayerAsset,
            contentDescription = null,
            showPlaceholder = false,
            modifier = Modifier.fillMaxSize()
        )
    }
    if (tile.earnedStars >= SILVER_STARS && tile.frontLayerAsset.isNotBlank()) {
        AssetImage(
            assetPath = tile.frontLayerAsset,
            contentDescription = null,
            showPlaceholder = false,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun LivingParallaxLayers(tile: LevelTileUiModel) {
    val transition = rememberInfiniteTransition(label = "tileParallax_${tile.id}")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = FULL_CIRCLE_RAD,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = PARALLAX_CYCLE_MS, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "tileParallaxPhase_${tile.id}"
    )

    val angle = (phase + tile.orderIndex * PARALLAX_PHASE_STEP_RAD).toDouble()
    val swayX = sin(angle).toFloat()
    val swayY = cos(angle * 2.0).toFloat()

    ParallaxLayerImage(
        assetPath = tile.previewAsset,
        contentDescription = tile.title,
        showPlaceholder = true,
        scale = BACK_LAYER_SCALE,
        offsetXDp = swayX * BACK_SWAY_X_DP,
        offsetYDp = swayY * BACK_SWAY_Y_DP
    )
    if (tile.middleLayerAsset.isNotBlank()) {
        ParallaxLayerImage(
            assetPath = tile.middleLayerAsset,
            contentDescription = null,
            showPlaceholder = false,
            scale = MIDDLE_LAYER_SCALE,
            offsetXDp = swayX * MIDDLE_SWAY_X_DP,
            offsetYDp = swayY * MIDDLE_SWAY_Y_DP
        )
    }
    if (tile.frontLayerAsset.isNotBlank()) {
        ParallaxLayerImage(
            assetPath = tile.frontLayerAsset,
            contentDescription = null,
            showPlaceholder = false,
            scale = FRONT_LAYER_SCALE,
            offsetXDp = swayX * FRONT_SWAY_X_DP,
            offsetYDp = swayY * FRONT_SWAY_Y_DP
        )
    }
}

@Composable
private fun ParallaxLayerImage(
    assetPath: String,
    contentDescription: String?,
    showPlaceholder: Boolean,
    scale: Float,
    offsetXDp: Float,
    offsetYDp: Float
) {
    val density = LocalDensity.current
    AssetImage(
        assetPath = assetPath,
        contentDescription = contentDescription,
        showPlaceholder = showPlaceholder,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationX = with(density) { offsetXDp.dp.toPx() }
                translationY = with(density) { offsetYDp.dp.toPx() }
            }
    )
}

@Composable
private fun PassportOrderStamp(orderIndex: Int, modifier: Modifier = Modifier) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraSmall,
        color = extendedColors.paperCard.copy(alpha = STAMP_BG_ALPHA),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
    ) {
        Text(
            text = orderIndex.toString().padStart(2, '0'),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun LivingVideoBadge(modifier: Modifier = Modifier) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    Surface(
        modifier = modifier.size(26.dp),
        shape = CircleShape,
        color = LivingBadgeContainer,
        border = BorderStroke(1.2.dp, extendedColors.rankGold),
        shadowElevation = 3.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(id = R.drawable.ic_hud_play),
                contentDescription = stringResource(id = R.string.gallery_living_artwork_badge),
                tint = TileGoldFoilBright,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
