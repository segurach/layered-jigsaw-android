package com.layeredjigsaw.app.presentation.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.layeredjigsaw.app.R
import com.layeredjigsaw.app.domain.model.DifficultyRank
import kotlinx.coroutines.delay

private const val REWARD_CONSUME_DELAY_MS = 1_400L
private const val GALLERY_COLUMNS = 2

@Composable
fun GalleryScreen(
    viewModel: GalleryViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToPuzzle: (String, DifficultyRank) -> Unit,
    onNavigateToMuseum: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            GalleryTopBar(
                title = state.characterName,
                subtitle = state.characterSubtitle,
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
                            onClick = { viewModel.handleIntent(GalleryIntent.SelectLevel(tile.id)) }
                        )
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
private fun GalleryTopBar(title: String, subtitle: String, onBack: () -> Unit) {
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
        TextButton(onClick = onBack) {
            Text(text = stringResource(id = R.string.action_back))
        }
    }
}
