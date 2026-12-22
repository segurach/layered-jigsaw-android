package com.layeredjigsaw.app.presentation.puzzle

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.layeredjigsaw.app.R
import com.layeredjigsaw.app.core.ui.theme.LayeredJigsawTheme
import com.layeredjigsaw.app.domain.model.GeneratedPuzzle
import com.layeredjigsaw.app.domain.model.LayerBoardState
import com.layeredjigsaw.app.domain.model.LayerId
import com.layeredjigsaw.app.domain.model.PuzzlePiece

@Composable
fun DeckRail(
    puzzle: GeneratedPuzzle,
    layerBitmaps: Map<LayerId, ImageBitmap>,
    onDrawPiece: (LayerId) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(end = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LayerId.entries.forEach { layerId ->
            val layerState = puzzle.layers[layerId] ?: return@forEach
            val isActive = layerId == puzzle.activeLayer && !layerState.isCompleted
            DeckCard(
                layerState = layerState,
                bitmap = layerBitmaps[layerId],
                isActive = isActive,
                onClick = { onDrawPiece(layerId) }
            )
        }
    }
}

@Composable
private fun DeckCard(layerState: LayerBoardState, bitmap: ImageBitmap?, isActive: Boolean, onClick: () -> Unit) {
    val extendedColors = LayeredJigsawTheme.extendedColors
    val remainingCount = layerState.deckPieceIds.size
    val nextPiece = layerState.deckPieceIds.firstOrNull()?.let { id ->
        layerState.pieces.firstOrNull { it.id == id }
    }

    val containerColor = when {
        layerState.isCompleted -> extendedColors.successContainer
        isActive -> extendedColors.paperCard
        else -> extendedColors.paperIvory
    }
    val borderColor = when {
        layerState.isCompleted -> extendedColors.success
        isActive -> extendedColors.rankGold
        else -> MaterialTheme.colorScheme.outline
    }

    Surface(
        modifier = Modifier
            .width(68.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = isActive && remainingCount > 0, onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(width = if (isActive) 2.dp else 1.dp, color = borderColor),
        shadowElevation = if (isActive) 4.dp else 0.dp
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DeckCardPreview(
                isCompleted = layerState.isCompleted,
                isActive = isActive,
                bitmap = bitmap,
                nextPiece = nextPiece,
                gridSize = layerState.gridSize
            )
            Text(
                text = remainingCount.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun DeckCardPreview(
    isCompleted: Boolean,
    isActive: Boolean,
    bitmap: ImageBitmap?,
    nextPiece: PuzzlePiece?,
    gridSize: Int
) {
    Box(
        modifier = Modifier.size(48.dp),
        contentAlignment = Alignment.Center
    ) {
        when {
            isCompleted -> Icon(
                painter = painterResource(id = R.drawable.ic_star_filled),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(28.dp)
            )
            isActive && bitmap != null && nextPiece != null -> PiecePreviewCanvas(
                bitmap = bitmap,
                piece = nextPiece,
                gridSize = gridSize,
                modifier = Modifier.size(46.dp)
            )
            else -> Icon(
                painter = painterResource(id = R.drawable.ic_hud_lock),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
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
