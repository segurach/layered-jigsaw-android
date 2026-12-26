package com.layeredjigsaw.app.presentation.museum

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.layeredjigsaw.app.R
import com.layeredjigsaw.app.core.ui.AssetImage
import com.layeredjigsaw.app.core.ui.theme.LayeredJigsawTheme
import com.layeredjigsaw.app.core.ui.theme.PaperCream
import com.layeredjigsaw.app.domain.model.DifficultyRank

private const val MUSEUM_VIDEO_ASPECT_RATIO = 9f / 16f
private const val CAPTION_CARD_ALPHA = 0.90f
private const val GOLD_FOIL_SWEEP_MS = 3_200
private const val GOLD_FOIL_SPAN = 900f
private val GoldFoilBright = Color(0xFFFFF0B8)

@Composable
fun MuseumScreen(
    viewModel: MuseumViewModel,
    onNavigateToNextLevel: (String, DifficultyRank) -> Unit,
    onNavigateToGallery: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is MuseumEvent.NavigateToPuzzle -> onNavigateToNextLevel(event.levelId, event.rank)
                MuseumEvent.NavigateToGallery -> onNavigateToGallery()
            }
        }
    }

    val darkTheme = isSystemInDarkTheme()
    val themeBackground = MaterialTheme.colorScheme.background
    val backgroundColor = remember(state.themeColorHex, darkTheme, themeBackground) {
        if (darkTheme) {
            themeBackground
        } else {
            runCatching { Color(android.graphics.Color.parseColor(state.themeColorHex)) }.getOrDefault(PaperCream)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
            .systemBarsPadding()
    ) {
        if (state.isLoading) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            MuseumContent(
                state = state,
                onNextLevel = { viewModel.handleIntent(MuseumIntent.OpenNextLevel) },
                onBackToGallery = { viewModel.handleIntent(MuseumIntent.BackToGallery) }
            )
            MuseumCelebrationParticles(rank = state.achievedRank)
        }
    }
}

@Composable
private fun MuseumContent(state: MuseumState, onNextLevel: () -> Unit, onBackToGallery: () -> Unit) {
    var showCaption by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var pureFullscreen by remember { mutableStateOf(false) }
    val hasVideo = !state.videoAssetPath.isNullOrBlank()
    val isGold = state.achievedRank == DifficultyRank.GOLD

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(if (pureFullscreen) 8.dp else 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (pureFullscreen) 0.dp else 12.dp)
    ) {
        AnimatedVisibility(visible = !pureFullscreen) {
            MuseumHeaderRow(
                rank = state.achievedRank,
                hasVideo = hasVideo,
                isGold = isGold,
                isMuted = isMuted,
                onToggleMute = { isMuted = !isMuted },
                onEnterFullscreen = { pureFullscreen = true }
            )
        }

        MuseumArtworkFrame(
            state = state,
            isMuted = isMuted,
            showCaption = showCaption && !pureFullscreen,
            pureFullscreen = pureFullscreen,
            onTapArtwork = {
                if (pureFullscreen) {
                    pureFullscreen = false
                } else {
                    showCaption = !showCaption
                }
            },
            modifier = Modifier.weight(1f)
        )

        AnimatedVisibility(visible = !pureFullscreen && state.milestoneProgress != null) {
            state.milestoneProgress?.let { progress ->
                MuseumMilestonePill(progress = progress)
            }
        }

        AnimatedVisibility(visible = !pureFullscreen) {
            MuseumActionButtons(
                hasNextLevel = state.nextLevelId != null,
                onBackToGallery = onBackToGallery,
                onNextLevel = onNextLevel
            )
        }
    }
}

@Composable
private fun MuseumHeaderRow(
    rank: DifficultyRank,
    hasVideo: Boolean,
    isGold: Boolean,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onEnterFullscreen: () -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        if (isGold) {
            IconButton(
                onClick = onEnterFullscreen,
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_hud_fullscreen),
                    contentDescription = stringResource(id = R.string.museum_fullscreen_enter),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }
        MuseumVictoryCeremonyBadge(
            rank = rank,
            modifier = Modifier.align(Alignment.Center)
        )
        if (hasVideo) {
            IconButton(
                onClick = onToggleMute,
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Icon(
                    painter = painterResource(
                        id = if (isMuted) R.drawable.ic_hud_volume_off else R.drawable.ic_hud_volume_on
                    ),
                    contentDescription = stringResource(
                        id = if (isMuted) R.string.puzzle_audio_unmute else R.string.puzzle_audio_mute
                    ),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}

@Composable
private fun MuseumArtworkFrame(
    state: MuseumState,
    isMuted: Boolean,
    showCaption: Boolean,
    pureFullscreen: Boolean,
    onTapArtwork: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    val rank = state.achievedRank
    val borderStroke = rememberRankFrameBorder(rank = rank)
    val framePadding = when {
        pureFullscreen -> 0.dp
        rank == DifficultyRank.GOLD -> 5.dp
        rank == DifficultyRank.SILVER -> 6.dp
        else -> 0.dp
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .aspectRatio(MUSEUM_VIDEO_ASPECT_RATIO, matchHeightConstraintsFirst = true)
                .clip(MaterialTheme.shapes.large)
                .clickable(onClick = onTapArtwork),
            shape = MaterialTheme.shapes.large,
            color = extendedColors.paperCard,
            border = if (pureFullscreen) null else borderStroke,
            shadowElevation = if (rank == DifficultyRank.GOLD) 12.dp else 8.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(framePadding)
                    .innerGalleryMatBorder(rank = rank, enabled = !pureFullscreen)
            ) {
                val videoPath = state.videoAssetPath
                if (!videoPath.isNullOrBlank()) {
                    MuseumVideoPlayer(
                        assetPath = videoPath,
                        isMuted = isMuted,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AssetImage(
                        assetPath = state.fallbackImageAsset,
                        contentDescription = state.levelTitle,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (rank == DifficultyRank.GOLD && !pureFullscreen) {
                    MuseumGoldWaxSeal(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    )
                }

                AnimatedVisibility(
                    visible = showCaption,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                ) {
                    MuseumNarrativeCard(
                        title = state.levelTitle,
                        defaultNarrative = state.narrativeText,
                        defaultRank = state.achievedRank,
                        unlockedNarratives = state.unlockedNarratives
                    )
                }
            }
        }
    }
}

@Composable
private fun Modifier.innerGalleryMatBorder(rank: DifficultyRank, enabled: Boolean): Modifier {
    if (!enabled || rank == DifficultyRank.BRONZE) return this
    val extendedColors = LayeredJigsawTheme.extendedColors
    val tint = if (rank == DifficultyRank.GOLD) extendedColors.rankGold else extendedColors.rankSilver
    return this
        .clip(MaterialTheme.shapes.medium)
        .border(width = 1.dp, color = tint.copy(alpha = 0.65f), shape = MaterialTheme.shapes.medium)
}

@Composable
private fun rememberRankFrameBorder(rank: DifficultyRank): BorderStroke {
    val extendedColors = LayeredJigsawTheme.extendedColors
    if (rank != DifficultyRank.GOLD) {
        val color = if (rank == DifficultyRank.SILVER) {
            extendedColors.rankSilver
        } else {
            MaterialTheme.colorScheme.outline
        }
        return BorderStroke(if (rank == DifficultyRank.SILVER) 2.5.dp else 1.5.dp, color)
    }
    val transition = rememberInfiniteTransition(label = "gold_foil_frame")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = GOLD_FOIL_SPAN,
        animationSpec = infiniteRepeatable(
            animation = tween(GOLD_FOIL_SWEEP_MS, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gold_foil_shift"
    )
    val foilBrush = Brush.linearGradient(
        colors = listOf(extendedColors.rankGold, GoldFoilBright, extendedColors.rankGold),
        start = Offset(shift - GOLD_FOIL_SPAN / 2f, 0f),
        end = Offset(shift, GOLD_FOIL_SPAN / 2f)
    )
    return BorderStroke(width = 3.5.dp, brush = foilBrush)
}

@Composable
private fun MuseumActionButtons(hasNextLevel: Boolean, onBackToGallery: () -> Unit, onNextLevel: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedButton(
            onClick = onBackToGallery,
            modifier = Modifier.weight(1f)
        ) {
            Text(text = stringResource(id = R.string.action_gallery))
        }
        if (hasNextLevel) {
            Button(
                onClick = onNextLevel,
                modifier = Modifier.weight(1f)
            ) {
                Text(text = stringResource(id = R.string.action_next_level))
            }
        }
    }
}

@Composable
private fun MuseumNarrativeCard(
    title: String,
    defaultNarrative: String,
    defaultRank: DifficultyRank,
    unlockedNarratives: Map<DifficultyRank, String>
) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    var selectedRank by remember(defaultRank, unlockedNarratives) { mutableStateOf(defaultRank) }
    val activeText = unlockedNarratives[selectedRank] ?: defaultNarrative

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = extendedColors.paperCard.copy(alpha = CAPTION_CARD_ALPHA),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            if (activeText.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = activeText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            if (unlockedNarratives.size > 1) {
                Spacer(modifier = Modifier.height(8.dp))
                NarrativeTierTabs(
                    unlockedRanks = unlockedNarratives.keys.toList(),
                    selectedRank = selectedRank,
                    onSelectRank = { selectedRank = it }
                )
            }
        }
    }
}

@Composable
private fun NarrativeTierTabs(
    unlockedRanks: List<DifficultyRank>,
    selectedRank: DifficultyRank,
    onSelectRank: (DifficultyRank) -> Unit
) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        unlockedRanks.forEach { rank ->
            val selected = rank == selectedRank
            val numeral = when (rank) {
                DifficultyRank.BRONZE -> "I"
                DifficultyRank.SILVER -> "II"
                DifficultyRank.GOLD -> "III"
            }
            Surface(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.extraLarge)
                    .clickable { onSelectRank(rank) },
                shape = MaterialTheme.shapes.extraLarge,
                color = if (selected) extendedColors.rankGoldContainer else extendedColors.paperIvory,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) extendedColors.rankGold else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Text(
                    text = numeral,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                )
            }
        }
    }
}
