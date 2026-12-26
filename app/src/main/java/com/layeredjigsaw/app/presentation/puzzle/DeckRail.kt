package com.layeredjigsaw.app.presentation.puzzle

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.layeredjigsaw.app.R
import com.layeredjigsaw.app.core.ui.theme.LayeredJigsawTheme
import com.layeredjigsaw.app.domain.model.GeneratedPuzzle
import com.layeredjigsaw.app.domain.model.LayerBoardState
import com.layeredjigsaw.app.domain.model.LayerId
import com.layeredjigsaw.app.domain.model.PuzzlePiece

private val TransparentPreviewBacking = Color(0x283F3F3F)
private const val AIM_PULSE_DURATION_MS = 550
private const val AIM_PULSE_MIN_ALPHA = 0.55f

@Composable
fun DeckRail(
    puzzle: GeneratedPuzzle,
    layerBitmaps: Map<LayerId, ImageBitmap>,
    highlightActiveDeck: Boolean,
    onDrawPiece: (LayerId) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LayerId.entries.forEach { layerId ->
            val layerState = puzzle.layers[layerId] ?: return@forEach
            val isActive = layerId == puzzle.activeLayer && !layerState.isCompleted
            DeckCard(
                layerState = layerState,
                bitmap = layerBitmaps[layerId],
                isActive = isActive,
                isAimHighlighted = isActive && highlightActiveDeck,
                onClick = { onDrawPiece(layerId) }
            )
        }
    }
}

@Composable
private fun DeckCard(
    layerState: LayerBoardState,
    bitmap: ImageBitmap?,
    isActive: Boolean,
    isAimHighlighted: Boolean,
    onClick: () -> Unit
) {
    val remainingCount = layerState.deckPieceIds.size
    val totalCount = layerState.pieces.size
    val nextPiece = layerState.deckPieceIds.firstOrNull()?.let { id ->
        layerState.pieces.firstOrNull { it.id == id }
    }
    val pulseAlpha = rememberDeckPulseAlpha(isAimHighlighted)
    val style = resolveDeckCardStyle(layerState.isCompleted, isActive, isAimHighlighted, pulseAlpha)
    val countLabel = if (isActive && totalCount > 0) "$remainingCount/$totalCount" else remainingCount.toString()

    Surface(
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = isActive && remainingCount > 0, onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = style.containerColor,
        border = BorderStroke(width = style.borderWidth, color = style.borderColor),
        shadowElevation = if (isActive) 4.dp else 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DeckCardPreview(
                isCompleted = layerState.isCompleted,
                isActive = isActive,
                isTransparentLayer = layerState.layer != LayerId.BACK,
                bitmap = bitmap,
                nextPiece = nextPiece,
                gridSize = layerState.gridSize
            )
            Column(
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.puzzle_deck_layer_short, layerState.layer.index + 1),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

private data class DeckCardStyle(
    val containerColor: Color,
    val borderColor: Color,
    val borderWidth: androidx.compose.ui.unit.Dp
)

@Composable
private fun rememberDeckPulseAlpha(isAimHighlighted: Boolean): Float {
    if (!isAimHighlighted) return 1f
    val transition = rememberInfiniteTransition(label = "deck_aim_pulse")
    val value by transition.animateFloat(
        initialValue = AIM_PULSE_MIN_ALPHA,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(AIM_PULSE_DURATION_MS),
            repeatMode = RepeatMode.Reverse
        ),
        label = "deck_aim_alpha"
    )
    return value
}

@Composable
private fun resolveDeckCardStyle(
    isCompleted: Boolean,
    isActive: Boolean,
    isAimHighlighted: Boolean,
    pulseAlpha: Float
): DeckCardStyle {
    val extendedColors = LayeredJigsawTheme.extendedColors
    return when {
        isCompleted -> DeckCardStyle(extendedColors.successContainer, extendedColors.success, 1.dp)
        isAimHighlighted -> DeckCardStyle(
            extendedColors.rankGoldContainer.copy(alpha = pulseAlpha),
            extendedColors.rankGold,
            3.dp
        )
        isActive -> DeckCardStyle(extendedColors.paperCard, extendedColors.rankGold, 2.dp)
        else -> DeckCardStyle(extendedColors.paperIvory, MaterialTheme.colorScheme.outline, 1.dp)
    }
}

@Composable
private fun DeckCardPreview(
    isCompleted: Boolean,
    isActive: Boolean,
    isTransparentLayer: Boolean,
    bitmap: ImageBitmap?,
    nextPiece: PuzzlePiece?,
    gridSize: Int
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(MaterialTheme.shapes.extraSmall)
            .background(if (isActive && isTransparentLayer) TransparentPreviewBacking else Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        when {
            isCompleted -> Icon(
                painter = painterResource(id = R.drawable.ic_star_filled),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(24.dp)
            )
            isActive && bitmap != null && nextPiece != null -> PiecePreviewCanvas(
                bitmap = bitmap,
                piece = nextPiece,
                gridSize = gridSize,
                modifier = Modifier.size(38.dp)
            )
            else -> Icon(
                painter = painterResource(id = R.drawable.ic_hud_lock),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun PiecePreviewCanvas(bitmap: ImageBitmap, piece: PuzzlePiece, gridSize: Int, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.clip(MaterialTheme.shapes.extraSmall)) {
        val srcW = bitmap.width / gridSize
        val srcH = bitmap.height / gridSize
        drawImage(
            image = bitmap,
            srcOffset = IntOffset(piece.coord.col * srcW, piece.coord.row * srcH),
            srcSize = IntSize(srcW, srcH),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(size.width.toInt(), size.height.toInt())
        )
    }
}
