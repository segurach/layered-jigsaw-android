package com.layeredjigsaw.app.presentation.gallery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.layeredjigsaw.app.R
import com.layeredjigsaw.app.core.ui.effects.PaperGrainOverlay
import com.layeredjigsaw.app.core.ui.effects.rememberDeviceTilt
import com.layeredjigsaw.app.core.ui.theme.LayeredJigsawTheme
import com.layeredjigsaw.app.domain.model.DifficultyRank
import kotlinx.coroutines.delay

private const val REWARD_CONSUME_DELAY_MS = 1_400L
private const val GALLERY_COLUMNS = 2
private const val GOLD_STAR_THRESHOLD = 3

@Composable
fun GalleryScreen(
    viewModel: GalleryViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToPuzzle: (String, DifficultyRank) -> Unit,
    onNavigateToMuseum: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val hasGoldArtwork = state.levels.any { it.isUnlocked && it.earnedStars >= GOLD_STAR_THRESHOLD }
    val deviceTiltState = rememberDeviceTilt(enabled = hasGoldArtwork)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                GalleryEvent.NavigateBack -> onNavigateBack()
                is GalleryEvent.NavigateToPuzzle -> onNavigateToPuzzle(event.levelId, event.rank)
                is GalleryEvent.NavigateToMuseum -> onNavigateToMuseum(event.levelId)
            }
        }
    }

    LaunchedEffect(state.pendingRewards) {
        if (state.pendingRewards.isNotEmpty()) {
            delay(REWARD_CONSUME_DELAY_MS)
            viewModel.handleIntent(GalleryIntent.ConsumePendingRewards)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            PaperGrainOverlay()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                GalleryTopBar(
                    title = state.characterName,
                    subtitle = state.characterSubtitle,
                    earnedStars = state.earnedStars,
                    totalStars = state.totalStars,
                    onBack = { viewModel.handleIntent(GalleryIntent.NavigateBack) }
                )

                if (state.isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(GALLERY_COLUMNS),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(items = state.levels, key = { it.id }) { tile ->
                            LevelTile(
                                tile = tile,
                                onClick = { viewModel.handleIntent(GalleryIntent.SelectLevel(tile.id)) },
                                tiltProvider = { deviceTiltState.value }
                            )
                        }
                    }
                }
            }
        }
    }

    val selectedLevel = state.selectedLevel
    if (selectedLevel != null) {
        LevelDetailSheet(
            level = selectedLevel,
            onDismiss = { viewModel.handleIntent(GalleryIntent.DismissLevelSheet) },
            onSelectRank = { rank ->
                viewModel.handleIntent(GalleryIntent.StartLevel(selectedLevel.id, rank))
            },
            onWatchMuseum = {
                viewModel.handleIntent(GalleryIntent.OpenMuseum(selectedLevel.id))
            }
        )
    }
}

@Composable
private fun GalleryTopBar(title: String, subtitle: String, earnedStars: Int, totalStars: Int, onBack: () -> Unit) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (totalStars > 0) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = extendedColors.rankGoldContainer,
                    border = BorderStroke(1.dp, extendedColors.rankGold)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_star_filled),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "$earnedStars/$totalStars",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            TextButton(onClick = onBack) {
                Text(text = stringResource(id = R.string.action_back))
            }
        }
    }
}
