package com.layeredjigsaw.app.presentation.characters

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.layeredjigsaw.app.BuildConfig
import com.layeredjigsaw.app.R
import com.layeredjigsaw.app.domain.model.DifficultyRank
import kotlin.math.absoluteValue

private const val MIN_PAGE_SCALE = 0.88f
private const val MIN_PAGE_ALPHA = 0.65f

@Composable
fun CharacterSelectorScreen(
    viewModel: CharacterSelectorViewModel,
    onNavigateToGallery: (String) -> Unit,
    onNavigateToPuzzle: (String, DifficultyRank) -> Unit,
    onNavigateToDiagnostics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showCredits by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is CharacterSelectorEvent.NavigateToGallery -> onNavigateToGallery(event.characterId)
                is CharacterSelectorEvent.NavigateToPuzzle -> onNavigateToPuzzle(event.levelId, event.rank)
                CharacterSelectorEvent.NavigateToDiagnostics -> onNavigateToDiagnostics()
            }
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
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            CharacterSelectorHeader()

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                } else if (state.characters.isNotEmpty()) {
                    CharacterCarousel(
                        characters = state.characters,
                        onSelectCharacter = { id ->
                            viewModel.handleIntent(CharacterSelectorIntent.SelectCharacter(id))
                        }
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.resumeSession?.let { resume ->
                    ResumeSessionButton(
                        resume = resume,
                        onClick = { viewModel.handleIntent(CharacterSelectorIntent.ResumeActiveSession) }
                    )
                }
                VersionFooter(
                    onVersionTap = { viewModel.handleIntent(CharacterSelectorIntent.OnVersionTap) },
                    onOpenCredits = { showCredits = true }
                )
            }
        }
    }

    if (showCredits) {
        CreditsBottomSheet(onDismiss = { showCredits = false })
    }
}

@Composable
private fun ResumeSessionButton(resume: ResumeSessionUiModel, onClick: () -> Unit) {
    val rankLabel = stringResource(
        id = when (resume.rank) {
            DifficultyRank.BRONZE -> R.string.rank_bronze_title
            DifficultyRank.SILVER -> R.string.rank_silver_title
            DifficultyRank.GOLD -> R.string.rank_gold_title
        }
    )
    Button(
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 24.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_hud_play),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(id = R.string.characters_resume_format, resume.levelTitle, rankLabel),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun CharacterSelectorHeader() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 24.dp)
    ) {
        Text(
            text = stringResource(id = R.string.app_name),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(id = R.string.characters_title),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CharacterCarousel(characters: List<CharacterCardUiModel>, onSelectCharacter: (String) -> Unit) {
    val pagerState = rememberPagerState(pageCount = { characters.size })

    HorizontalPager(
        state = pagerState,
        contentPadding = PaddingValues(horizontal = 44.dp),
        pageSpacing = 12.dp,
        modifier = Modifier.fillMaxWidth()
    ) { page ->
        val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
            .absoluteValue
            .coerceIn(0f, 1f)
        val focusFraction = 1f - pageOffset
        val scale = lerp(MIN_PAGE_SCALE, 1f, focusFraction)
        val alphaValue = lerp(MIN_PAGE_ALPHA, 1f, focusFraction)
        val character = characters[page]

        CharacterCard(
            character = character,
            focusFraction = focusFraction,
            onClick = { onSelectCharacter(character.id) },
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    alpha = alphaValue
                }
        )
    }
}

@Composable
private fun VersionFooter(onVersionTap: () -> Unit, onOpenCredits: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = stringResource(
                id = R.string.app_version_format,
                BuildConfig.VERSION_NAME,
                BuildConfig.BUILD_ENV
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .clickable(onClick = onVersionTap)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        )
        Text(
            text = "·",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
        )
        Text(
            text = stringResource(id = R.string.credits_button),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .clickable(onClick = onOpenCredits)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}
