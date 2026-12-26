package com.layeredjigsaw.app.presentation.museum

import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.layeredjigsaw.app.R
import com.layeredjigsaw.app.core.ui.AssetImage
import com.layeredjigsaw.app.core.ui.theme.LayeredJigsawTheme
import com.layeredjigsaw.app.core.ui.theme.PaperCream
import com.layeredjigsaw.app.domain.model.DifficultyRank

private const val MUSEUM_VIDEO_ASPECT_RATIO = 9f / 16f
private const val MUSEUM_VIDEO_VOLUME = 0.85f
private const val CAPTION_CARD_ALPHA = 0.90f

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
            .padding(20.dp)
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
        }
    }
}

@Composable
private fun MuseumContent(state: MuseumState, onNextLevel: () -> Unit, onBackToGallery: () -> Unit) {
    var showCaption by remember { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    val hasVideo = !state.videoAssetPath.isNullOrBlank()

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        MuseumHeaderRow(
            hasVideo = hasVideo,
            isMuted = isMuted,
            onToggleMute = { isMuted = !isMuted }
        )

        MuseumArtworkFrame(
            state = state,
            isMuted = isMuted,
            showCaption = showCaption,
            onToggleCaption = { showCaption = !showCaption },
            modifier = Modifier.weight(1f)
        )

        MuseumActionButtons(
            hasNextLevel = state.nextLevelId != null,
            onBackToGallery = onBackToGallery,
            onNextLevel = onNextLevel
        )
    }
}

@Composable
private fun MuseumHeaderRow(hasVideo: Boolean, isMuted: Boolean, onToggleMute: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth()) {
        MuseumVictoryBadge(modifier = Modifier.align(Alignment.Center))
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
    onToggleCaption: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .aspectRatio(MUSEUM_VIDEO_ASPECT_RATIO, matchHeightConstraintsFirst = true)
                .clip(MaterialTheme.shapes.large)
                .clickable(onClick = onToggleCaption),
            shape = MaterialTheme.shapes.large,
            color = extendedColors.paperCard,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 8.dp
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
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
                        narrative = state.narrativeText
                    )
                }
            }
        }
    }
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
private fun MuseumVictoryBadge(modifier: Modifier = Modifier) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = extendedColors.rankGoldContainer,
        border = BorderStroke(1.dp, extendedColors.rankGold)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_star_filled),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(id = R.string.museum_victory_badge),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun MuseumNarrativeCard(title: String, narrative: String) {
    val extendedColors = LayeredJigsawTheme.extendedColors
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
            if (narrative.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = narrative,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun MuseumVideoPlayer(assetPath: String, isMuted: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val exoPlayer = remember(assetPath) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri("asset:///$assetPath"))
            repeatMode = Player.REPEAT_MODE_ONE
            volume = MUSEUM_VIDEO_VOLUME
            playWhenReady = true
            prepare()
        }
    }

    LaunchedEffect(exoPlayer, isMuted) {
        exoPlayer.volume = if (isMuted) 0f else MUSEUM_VIDEO_VOLUME
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> exoPlayer.pause()
                Lifecycle.Event.ON_RESUME -> exoPlayer.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.release()
        }
    }

    AndroidView(
        factory = { viewContext ->
            PlayerView(viewContext).apply {
                player = exoPlayer
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            }
        },
        modifier = modifier
    )
}
