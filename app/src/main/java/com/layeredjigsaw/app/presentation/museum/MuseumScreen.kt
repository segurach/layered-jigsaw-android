package com.layeredjigsaw.app.presentation.museum

import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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

private const val MUSEUM_VIDEO_ASPECT_RATIO = 0.85f
private const val MUSEUM_VIDEO_VOLUME = 0.85f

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
    val extendedColors = LayeredJigsawTheme.extendedColors
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        MuseumVictoryBadge()

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(MUSEUM_VIDEO_ASPECT_RATIO),
            shape = MaterialTheme.shapes.large,
            color = extendedColors.paperCard,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 6.dp
        ) {
            val videoPath = state.videoAssetPath
            if (!videoPath.isNullOrBlank()) {
                MuseumVideoPlayer(
                    assetPath = videoPath,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(MaterialTheme.shapes.large)
                )
            } else {
                AssetImage(
                    assetPath = state.fallbackImageAsset,
                    contentDescription = state.levelTitle,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(MaterialTheme.shapes.large)
                )
            }
        }

        MuseumNarrativeCard(
            title = state.levelTitle,
            narrative = state.narrativeText
        )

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
            if (state.nextLevelId != null) {
                Button(
                    onClick = onNextLevel,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = stringResource(id = R.string.action_next_level))
                }
            }
        }
    }
}

@Composable
private fun MuseumVictoryBadge() {
    val extendedColors = LayeredJigsawTheme.extendedColors
    Surface(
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
        color = extendedColors.paperCard,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            if (narrative.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = narrative,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun MuseumVideoPlayer(assetPath: String, modifier: Modifier = Modifier) {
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
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            }
        },
        modifier = modifier
    )
}
