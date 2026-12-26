package com.layeredjigsaw.app.presentation.puzzle

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.layeredjigsaw.app.domain.model.LayerBoardState
import com.layeredjigsaw.app.domain.model.PieceLocation
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val AimHighlightColor = Color(0xFFDEB355)
private val RejectHaloColor = Color(0xFFD96B43)
private const val AIM_DASH_ON = 14f
private const val AIM_DASH_OFF = 10f
private const val AIM_STROKE_WIDTH = 5f
private const val REJECT_HALO_STROKE_WIDTH = 5.5f
private const val REJECT_HALO_DURATION_MS = 280L
internal const val BURST_DURATION_MS = 550L
internal const val REJECT_BOUNCE_DURATION_MS = 380L
private const val BURST_PARTICLE_COUNT = 8
private const val BURST_BASE_RADIUS = 16f
private const val BURST_EXPAND_RADIUS = 72f

internal fun computeBounceOffsets(
    bounces: List<com.layeredjigsaw.app.presentation.puzzle.RejectionBounce>,
    nowMillis: Long
): Map<String, com.layeredjigsaw.app.domain.model.BoardPoint> = buildMap {
    bounces.forEach { bounce ->
        val elapsed = (nowMillis - bounce.createdAtMillis).coerceAtLeast(0L)
        if (elapsed < REJECT_BOUNCE_DURATION_MS) {
            val progress = elapsed.toFloat() / REJECT_BOUNCE_DURATION_MS.toFloat()
            val inv = 1f - progress
            val remaining = inv * inv * inv // smooth ease-out cubic toward zero
            put(
                bounce.clusterId,
                com.layeredjigsaw.app.domain.model.BoardPoint(
                    x = bounce.offsetDelta.x * remaining,
                    y = bounce.offsetDelta.y * remaining
                )
            )
        }
    }
}

internal fun DrawScope.drawAimTarget(state: PuzzleState, layer: LayerBoardState) {
    val targetPiece = layer.pieces.firstOrNull { it.id == state.aimPieceId }
        ?: layer.pieces.lastOrNull { it.location == PieceLocation.ON_BOARD }
        ?: layer.deckPieceIds.firstOrNull()?.let { id -> layer.pieces.firstOrNull { it.id == id } }
        ?: return

    val targetPos = targetPiece.targetPosition
    val pieceSize = Size(layer.pieceWidth, layer.pieceHeight)
    drawRect(
        color = AimHighlightColor.copy(alpha = 0.25f),
        topLeft = Offset(targetPos.x, targetPos.y),
        size = pieceSize
    )
    drawRect(
        color = AimHighlightColor,
        topLeft = Offset(targetPos.x, targetPos.y),
        size = pieceSize,
        style = Stroke(width = AIM_STROKE_WIDTH)
    )

    if (targetPiece.location == PieceLocation.ON_BOARD) {
        val currentPos = targetPiece.currentPosition
        drawRect(
            color = AimHighlightColor.copy(alpha = 0.2f),
            topLeft = Offset(currentPos.x, currentPos.y),
            size = pieceSize
        )
        drawRect(
            color = AimHighlightColor,
            topLeft = Offset(currentPos.x, currentPos.y),
            size = pieceSize,
            style = Stroke(width = AIM_STROKE_WIDTH)
        )
        val halfW = layer.pieceWidth / 2f
        val halfH = layer.pieceHeight / 2f
        drawLine(
            color = AimHighlightColor,
            start = Offset(currentPos.x + halfW, currentPos.y + halfH),
            end = Offset(targetPos.x + halfW, targetPos.y + halfH),
            strokeWidth = AIM_STROKE_WIDTH,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(AIM_DASH_ON, AIM_DASH_OFF), 0f)
        )
    }
}

internal fun DrawScope.drawRejectionHalos(
    bounces: List<RejectionBounce>,
    layer: LayerBoardState,
    bounceOffsets: Map<String, com.layeredjigsaw.app.domain.model.BoardPoint>,
    nowMillis: Long
) {
    if (bounces.isEmpty()) return
    val pieceSize = Size(layer.pieceWidth, layer.pieceHeight)
    bounces.forEach { bounce ->
        val elapsed = (nowMillis - bounce.createdAtMillis).coerceAtLeast(0L)
        if (elapsed >= REJECT_HALO_DURATION_MS) return@forEach
        val alpha = (1f - elapsed.toFloat() / REJECT_HALO_DURATION_MS.toFloat()).coerceIn(0f, 1f)
        val visualOffset = bounceOffsets[bounce.clusterId] ?: com.layeredjigsaw.app.domain.model.BoardPoint.ZERO
        layer.pieces
            .filter { it.clusterId == bounce.clusterId && it.location == PieceLocation.ON_BOARD }
            .forEach { piece ->
                val topLeft = Offset(
                    x = piece.currentPosition.x + visualOffset.x,
                    y = piece.currentPosition.y + visualOffset.y
                )
                drawRect(
                    color = RejectHaloColor.copy(alpha = alpha * 0.22f),
                    topLeft = topLeft,
                    size = pieceSize
                )
                drawRect(
                    color = RejectHaloColor.copy(alpha = alpha * 0.85f),
                    topLeft = topLeft,
                    size = pieceSize,
                    style = Stroke(width = REJECT_HALO_STROKE_WIDTH)
                )
            }
    }
}

internal fun DrawScope.drawSnapBursts(bursts: List<SnapBurst>, nowMillis: Long) {
    bursts.forEach { burst ->
        val elapsed = (nowMillis - burst.createdAtMillis).coerceAtLeast(0L)
        if (elapsed >= BURST_DURATION_MS) return@forEach
        val progress = elapsed.toFloat() / BURST_DURATION_MS.toFloat()
        val alpha = (1f - progress).coerceIn(0f, 1f)
        val radius = BURST_BASE_RADIUS + progress * BURST_EXPAND_RADIUS

        for (i in 0 until BURST_PARTICLE_COUNT) {
            val angle = (2.0 * PI * i) / BURST_PARTICLE_COUNT
            val px = burst.center.x + (cos(angle) * radius).toFloat()
            val py = burst.center.y + (sin(angle) * radius).toFloat()
            drawCircle(
                color = AimHighlightColor.copy(alpha = alpha),
                radius = (7f * (1f - progress * 0.5f)).coerceAtLeast(2f),
                center = Offset(px, py)
            )
        }
    }
}
