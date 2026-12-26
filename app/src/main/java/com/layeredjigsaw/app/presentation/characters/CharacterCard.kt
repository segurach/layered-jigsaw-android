package com.layeredjigsaw.app.presentation.characters

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.layeredjigsaw.app.R
import com.layeredjigsaw.app.core.ui.AssetImage
import com.layeredjigsaw.app.core.ui.theme.LayeredJigsawTheme

private const val PORTRAIT_ASPECT_RATIO = 0.78f
private const val HALO_MAX_ALPHA = 0.28f
private const val SPINE_GOLD_ALPHA = 0.45f
private const val INNER_FRAME_ALPHA = 0.35f

@Composable
fun CharacterCard(
    character: CharacterCardUiModel,
    focusFraction: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    val haloAlpha = (focusFraction.coerceIn(0f, 1f)) * HALO_MAX_ALPHA

    Box(
        modifier = modifier
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(
                        extendedColors.rankGold.copy(alpha = haloAlpha),
                        Color.Transparent
                    )
                ),
                shape = RoundedCornerShape(32.dp)
            )
            .padding(12.dp)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .clickable(enabled = character.isAvailable, onClick = onClick),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = extendedColors.paperCard),
            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
            elevation = CardDefaults.cardElevation(defaultElevation = 5.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                SketchbookSpineDecoration(modifier = Modifier.align(Alignment.CenterStart))
                SketchbookCoverBody(character = character)
            }
        }
    }
}

@Composable
private fun SketchbookSpineDecoration(modifier: Modifier = Modifier) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    Box(
        modifier = modifier
            .width(10.dp)
            .fillMaxHeight()
            .background(extendedColors.paperParchment)
    )
    Box(
        modifier = modifier
            .padding(start = 10.dp)
            .width(1.dp)
            .fillMaxHeight()
            .background(extendedColors.rankGold.copy(alpha = SPINE_GOLD_ALPHA))
    )
}

@Composable
private fun SketchbookCoverBody(character: CharacterCardUiModel) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 22.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(PORTRAIT_ASPECT_RATIO)
                .clip(MaterialTheme.shapes.medium)
                .border(
                    width = 1.dp,
                    color = extendedColors.rankGold.copy(alpha = INNER_FRAME_ALPHA),
                    shape = MaterialTheme.shapes.medium
                )
        ) {
            AssetImage(
                assetPath = character.portraitAsset,
                contentDescription = character.name,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = character.name,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (character.subtitle.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = character.subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        CharacterProgressPill(character = character)
    }
}

@Composable
private fun CharacterProgressPill(character: CharacterCardUiModel) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    Surface(
        shape = MaterialTheme.shapes.small,
        color = extendedColors.paperIvory,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (character.isAvailable) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_star_filled),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(
                        id = R.string.characters_stars_progress,
                        character.earnedStars,
                        character.totalStars
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            } else {
                Text(
                    text = stringResource(id = R.string.characters_locked_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
