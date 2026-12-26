package com.layeredjigsaw.app.presentation.gallery

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.layeredjigsaw.app.R
import com.layeredjigsaw.app.core.ui.AssetImage
import com.layeredjigsaw.app.core.ui.theme.LayeredJigsawTheme
import com.layeredjigsaw.app.domain.model.UnlockRule
import kotlinx.coroutines.delay

private const val TILE_IMAGE_ASPECT_RATIO = 0.72f
private const val STAR_COUNT = 3
private const val STAR_CASCADE_DELAY_MS = 180L
private const val UNLOCK_PULSE_SCALE = 1.04f

@Composable
fun LevelTile(tile: LevelTileUiModel, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    val cardScale by animateFloatAsState(
        targetValue = if (tile.isNewlyUnlocked) UNLOCK_PULSE_SCALE else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tileUnlockScale"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = tile.isUnlocked, onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (tile.isUnlocked) extendedColors.paperCard else extendedColors.paperIvory
        ),
        border = BorderStroke(
            width = if (tile.isNewlyUnlocked || tile.earnedStars >= STAR_COUNT) 1.8.dp else 1.dp,
            color = if (tile.isNewlyUnlocked || tile.earnedStars >= STAR_COUNT) {
                extendedColors.rankGold
            } else {
                MaterialTheme.colorScheme.outline
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (tile.isUnlocked) 3.dp else 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LevelTileThumbnail(tile = tile)

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (tile.isUnlocked) {
                    tile.title
                } else {
                    stringResource(id = R.string.gallery_level_number, tile.orderIndex)
                },
                style = MaterialTheme.typography.titleSmall,
                color = if (tile.isUnlocked) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            if (tile.isUnlocked) {
                LevelStarsRow(
                    earnedStars = tile.earnedStars,
                    newlyEarnedStars = tile.newlyEarnedStars
                )
            } else {
                Text(
                    text = unlockHintFor(tile.unlockRule),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LevelTileThumbnail(tile: LevelTileUiModel) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(TILE_IMAGE_ASPECT_RATIO)
            .clip(MaterialTheme.shapes.small)
            .background(extendedColors.paperParchment),
        contentAlignment = Alignment.Center
    ) {
        if (tile.isUnlocked) {
            AssetImage(
                assetPath = tile.previewAsset,
                contentDescription = tile.title,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                painter = painterResource(id = R.drawable.ic_hud_lock),
                contentDescription = stringResource(id = R.string.gallery_secret_level_locked),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(32.dp)
            )
        }

        // Travel passport-style step stamp ("01", "02"...)
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp),
            shape = MaterialTheme.shapes.extraSmall,
            color = extendedColors.paperCard.copy(alpha = 0.88f),
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline)
        ) {
            Text(
                text = tile.orderIndex.toString().padStart(2, '0'),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun LevelStarsRow(earnedStars: Int, newlyEarnedStars: Int) {
    val firstAnimatedStar = (earnedStars - newlyEarnedStars + 1).coerceAtLeast(1)
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (starIndex in 1..STAR_COUNT) {
            val isEarned = starIndex <= earnedStars
            val shouldAnimate = newlyEarnedStars > 0 && starIndex in firstAnimatedStar..earnedStars
            var revealed by remember(earnedStars, newlyEarnedStars) { mutableStateOf(!shouldAnimate) }

            LaunchedEffect(earnedStars, newlyEarnedStars) {
                if (shouldAnimate) {
                    delay((starIndex - firstAnimatedStar + 1) * STAR_CASCADE_DELAY_MS)
                    revealed = true
                }
            }

            val starScale by animateFloatAsState(
                targetValue = if (revealed) 1f else 0.2f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "starScale_$starIndex"
            )

            Icon(
                painter = painterResource(
                    id = if (isEarned && revealed) R.drawable.ic_star_filled else R.drawable.ic_star_outline
                ),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer {
                        scaleX = starScale
                        scaleY = starScale
                    }
            )
        }
    }
}

@Composable
private fun unlockHintFor(rule: UnlockRule): String = when (rule) {
    UnlockRule.ALWAYS_UNLOCKED,
    UnlockRule.PREVIOUS_LEVEL_ONE_STAR -> stringResource(id = R.string.gallery_unlock_standard_hint)
    UnlockRule.LEVELS_1_TO_4_TWO_STARS -> stringResource(id = R.string.gallery_unlock_secret_5_hint)
    UnlockRule.LEVELS_1_TO_5_THREE_STARS -> stringResource(id = R.string.gallery_unlock_secret_6_hint)
}
