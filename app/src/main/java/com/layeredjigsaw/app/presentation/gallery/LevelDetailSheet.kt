package com.layeredjigsaw.app.presentation.gallery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.layeredjigsaw.app.R
import com.layeredjigsaw.app.core.ui.theme.LayeredJigsawTheme
import com.layeredjigsaw.app.domain.model.DifficultyRank

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LevelDetailSheet(
    level: LevelTileUiModel,
    onDismiss: () -> Unit,
    onSelectRank: (DifficultyRank) -> Unit,
    onWatchMuseum: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val extendedColors = LayeredJigsawTheme.extendedColors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = extendedColors.paperCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = level.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(id = R.string.gallery_choose_rank),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            RankOptionCard(
                title = stringResource(id = R.string.rank_bronze_title),
                gridLabel = stringResource(id = R.string.rank_bronze_grid),
                accentColor = extendedColors.rankBronze,
                containerColor = extendedColors.rankBronzeContainer,
                isCompleted = DifficultyRank.BRONZE in level.completedRanks,
                onClick = { onSelectRank(DifficultyRank.BRONZE) }
            )
            RankOptionCard(
                title = stringResource(id = R.string.rank_silver_title),
                gridLabel = stringResource(id = R.string.rank_silver_grid),
                accentColor = extendedColors.rankSilver,
                containerColor = extendedColors.rankSilverContainer,
                isCompleted = DifficultyRank.SILVER in level.completedRanks,
                onClick = { onSelectRank(DifficultyRank.SILVER) }
            )
            RankOptionCard(
                title = stringResource(id = R.string.rank_gold_title),
                gridLabel = stringResource(id = R.string.rank_gold_grid),
                accentColor = extendedColors.rankGold,
                containerColor = extendedColors.rankGoldContainer,
                isCompleted = DifficultyRank.GOLD in level.completedRanks,
                onClick = { onSelectRank(DifficultyRank.GOLD) }
            )

            if (level.earnedStars >= 1 && level.hasMuseumVideo) {
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onWatchMuseum,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_hud_play),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(text = stringResource(id = R.string.gallery_watch_museum))
                }
            }
        }
    }
}

@Composable
private fun RankOptionCard(
    title: String,
    gridLabel: String,
    accentColor: Color,
    containerColor: Color,
    isCompleted: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(1.dp, accentColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = gridLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isCompleted) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_star_filled),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Text(
                    text = stringResource(id = R.string.action_play),
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor
                )
            }
        }
    }
}
