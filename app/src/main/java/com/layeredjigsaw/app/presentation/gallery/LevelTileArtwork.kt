package com.layeredjigsaw.app.presentation.gallery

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.layeredjigsaw.app.R
import com.layeredjigsaw.app.core.ui.AssetImage
import com.layeredjigsaw.app.core.ui.effects.DeviceTilt
import com.layeredjigsaw.app.core.ui.theme.LayeredJigsawTheme

private const val TILE_IMAGE_ASPECT_RATIO = 0.72f
private const val SILVER_STARS = 2
private const val GOLD_STARS = 3
private const val EMPTY_CANVAS_ALPHA = 0.84f
private const val FULL_ALPHA = 1f
private const val STAMP_BG_ALPHA = 0.88f
private const val SILVER_TRIM_ALPHA = 0.6f
private const val BACK_LAYER_SCALE = 1.08f
private const val MIDDLE_LAYER_SCALE = 1.03f
private const val FRONT_LAYER_SCALE = 1.12f
private const val BACK_PARALLAX_X_DP = -3.2f
private const val BACK_PARALLAX_Y_DP = -2.4f
private const val MIDDLE_PARALLAX_X_DP = 0.6f
private const val MIDDLE_PARALLAX_Y_DP = 0.5f
private const val FRONT_PARALLAX_X_DP = 5.5f
private const val FRONT_PARALLAX_Y_DP = 4f
private const val FOIL_CENTER_RATIO = 0.5f
private const val FOIL_SHIFT_RATIO = 0.65f
private const val FOIL_BAND_RATIO = 0.45f
private const val FOIL_STROKE_DP = 3.6f

private val TileGoldFoilBright = Color(0xFFFFF0B8)
private val LivingBadgeContainer = Color(0xFF9E6B24)

private data class ParallaxPlane(
    val scale: Float,
    val travelXDp: Float,
    val travelYDp: Float
)

private val BackPlane = ParallaxPlane(BACK_LAYER_SCALE, BACK_PARALLAX_X_DP, BACK_PARALLAX_Y_DP)
private val MiddlePlane = ParallaxPlane(MIDDLE_LAYER_SCALE, MIDDLE_PARALLAX_X_DP, MIDDLE_PARALLAX_Y_DP)
private val FrontPlane = ParallaxPlane(FRONT_LAYER_SCALE, FRONT_PARALLAX_X_DP, FRONT_PARALLAX_Y_DP)

@Composable
internal fun levelTileBorderFor(tile: LevelTileUiModel): BorderStroke? {
    if (tile.isUnlocked && tile.earnedStars >= GOLD_STARS) return null
    val extendedColors = LayeredJigsawTheme.extendedColors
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
internal fun Modifier.goldFoilTiltBorder(enabled: Boolean, tiltProvider: () -> DeviceTilt): Modifier {
    if (!enabled) return this
    val goldColor = LayeredJigsawTheme.extendedColors.rankGold
    val cardShape = MaterialTheme.shapes.medium
    return drawWithContent {
        drawContent()
        val tilt = tiltProvider()
        val shiftX = size.width * (FOIL_CENTER_RATIO + tilt.tiltX * FOIL_SHIFT_RATIO)
        val shiftY = size.height * (FOIL_CENTER_RATIO + tilt.tiltY * FOIL_SHIFT_RATIO)
        val band = size.minDimension * FOIL_BAND_RATIO
        val brush = Brush.linearGradient(
            colors = listOf(goldColor, TileGoldFoilBright, goldColor),
            start = Offset(shiftX - band, shiftY - band),
            end = Offset(shiftX + band, shiftY + band)
        )
        drawOutline(
            outline = cardShape.createOutline(size, layoutDirection, this),
            brush = brush,
            style = Stroke(width = FOIL_STROKE_DP.dp.toPx())
        )
    }
}

@Composable
internal fun LevelTileArtwork(tile: LevelTileUiModel, tiltProvider: () -> DeviceTilt) {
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
            tile.earnedStars >= GOLD_STARS -> TiltParallaxLayers(tile = tile, tiltProvider = tiltProvider)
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
private fun TiltParallaxLayers(tile: LevelTileUiModel, tiltProvider: () -> DeviceTilt) {
    // True stereoscopic window parallax around the focal midground subject:
    // background recedes opposite to tilt, midground stays anchored, foreground glides toward the viewer.
    TiltParallaxLayer(
        assetPath = tile.previewAsset,
        contentDescription = tile.title,
        showPlaceholder = true,
        plane = BackPlane,
        tiltProvider = tiltProvider
    )
    if (tile.middleLayerAsset.isNotBlank()) {
        TiltParallaxLayer(
            assetPath = tile.middleLayerAsset,
            contentDescription = null,
            showPlaceholder = false,
            plane = MiddlePlane,
            tiltProvider = tiltProvider
        )
    }
    if (tile.frontLayerAsset.isNotBlank()) {
        TiltParallaxLayer(
            assetPath = tile.frontLayerAsset,
            contentDescription = null,
            showPlaceholder = false,
            plane = FrontPlane,
            tiltProvider = tiltProvider
        )
    }
}

@Composable
private fun TiltParallaxLayer(
    assetPath: String,
    contentDescription: String?,
    showPlaceholder: Boolean,
    plane: ParallaxPlane,
    tiltProvider: () -> DeviceTilt
) {
    AssetImage(
        assetPath = assetPath,
        contentDescription = contentDescription,
        showPlaceholder = showPlaceholder,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val tilt = tiltProvider()
                scaleX = plane.scale
                scaleY = plane.scale
                translationX = (tilt.tiltX * plane.travelXDp).dp.toPx()
                translationY = (tilt.tiltY * plane.travelYDp).dp.toPx()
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
