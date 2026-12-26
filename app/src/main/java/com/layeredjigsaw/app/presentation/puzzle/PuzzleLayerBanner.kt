package com.layeredjigsaw.app.presentation.puzzle

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.layeredjigsaw.app.R
import com.layeredjigsaw.app.core.ui.theme.LayeredJigsawTheme
import com.layeredjigsaw.app.domain.model.LayerId

@Composable
fun PuzzleLayerRevealBanner(revealedLayer: LayerId?, modifier: Modifier = Modifier) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    AnimatedVisibility(
        visible = revealedLayer != null,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
        modifier = modifier
    ) {
        val labelRes = when (revealedLayer) {
            LayerId.MIDDLE -> R.string.puzzle_layer_revealed_middle
            LayerId.FRONT -> R.string.puzzle_layer_revealed_front
            else -> R.string.puzzle_layer_completed
        }
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = extendedColors.rankGoldContainer.copy(alpha = 0.96f),
            border = BorderStroke(1.5.dp, extendedColors.rankGold),
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_star_filled),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(id = labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun PuzzleFirstDrawHintBubble(visible: Boolean, modifier: Modifier = Modifier) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = extendedColors.paperCard.copy(alpha = 0.95f),
            border = BorderStroke(1.2.dp, extendedColors.rankGold),
            shadowElevation = 4.dp
        ) {
            Text(
                text = stringResource(id = R.string.puzzle_first_draw_hint),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }
    }
}
