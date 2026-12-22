package com.layeredjigsaw.app.presentation.puzzle

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import com.layeredjigsaw.app.domain.model.BoardPoint

@Stable
class CameraTransformState(
    initialScale: Float = 1f,
    initialOffset: Offset = Offset.Zero
) {
    var scale by mutableFloatStateOf(initialScale.coerceIn(MIN_SCALE, MAX_SCALE))
        private set

    var offset by mutableStateOf(initialOffset)
        private set

    fun screenToBoard(screenPoint: Offset): BoardPoint = BoardPoint(
        x = (screenPoint.x - offset.x) / scale,
        y = (screenPoint.y - offset.y) / scale
    )

    fun screenDeltaToBoardDelta(screenDelta: Offset): BoardPoint = BoardPoint(
        x = screenDelta.x / scale,
        y = screenDelta.y / scale
    )

    fun applyPan(panDelta: Offset) {
        offset += panDelta
    }

    fun applyPanAndZoom(centroid: Offset, panDelta: Offset, zoomFactor: Float) {
        val oldScale = scale
        val newScale = (oldScale * zoomFactor).coerceIn(MIN_SCALE, MAX_SCALE)
        val scaleRatio = newScale / oldScale
        val adjustedOffset = centroid - (centroid - offset) * scaleRatio + panDelta
        scale = newScale
        offset = adjustedOffset
    }

    fun fitBoard(
        viewportWidth: Float,
        viewportHeight: Float,
        boardWidth: Float,
        boardHeight: Float,
        paddingRatio: Float = DEFAULT_FIT_PADDING_RATIO
    ) {
        val hasValidViewport = viewportWidth > 0f && viewportHeight > 0f
        val hasValidBoard = boardWidth > 0f && boardHeight > 0f
        if (!hasValidViewport || !hasValidBoard) return
        val usableW = viewportWidth * (1f - paddingRatio)
        val usableH = viewportHeight * (1f - paddingRatio)
        val fitScale = minOf(usableW / boardWidth, usableH / boardHeight).coerceIn(MIN_SCALE, MAX_SCALE)
        scale = fitScale
        offset = Offset(
            x = (viewportWidth - boardWidth * fitScale) / 2f,
            y = (viewportHeight - boardHeight * fitScale) / 2f
        )
    }

    fun focusOnBoardPoint(
        viewportWidth: Float,
        viewportHeight: Float,
        boardPoint: BoardPoint,
        targetScale: Float = maxOf(scale, AUTO_ZOOM_MIN_SCALE)
    ) {
        val clampedScale = targetScale.coerceIn(MIN_SCALE, MAX_SCALE)
        scale = clampedScale
        offset = Offset(
            x = viewportWidth / 2f - boardPoint.x * clampedScale,
            y = viewportHeight / 2f - boardPoint.y * clampedScale
        )
    }

    companion object {
        const val MIN_SCALE = 0.25f
        const val MAX_SCALE = 2.5f
        private const val DEFAULT_FIT_PADDING_RATIO = 0.16f
        private const val AUTO_ZOOM_MIN_SCALE = 1.15f
    }
}
