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
    private var minScale: Float = DEFAULT_MIN_SCALE
    private var maxScale: Float = DEFAULT_MAX_SCALE
    private var baseFitScale: Float = 1f

    var scale by mutableFloatStateOf(initialScale.coerceIn(DEFAULT_MIN_SCALE, DEFAULT_MAX_SCALE))
        private set

    var offset by mutableStateOf(initialOffset)
        private set

    fun currentMinScale(): Float = minScale

    fun currentMaxScale(): Float = maxScale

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
        val newScale = (oldScale * zoomFactor).coerceIn(minScale, maxScale)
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
        gridSize: Int = DEFAULT_GRID_SIZE,
        paddingRatio: Float = DEFAULT_FIT_PADDING_RATIO
    ) {
        val hasValidViewport = viewportWidth > 0f && viewportHeight > 0f
        val hasValidBoard = boardWidth > 0f && boardHeight > 0f
        if (!hasValidViewport || !hasValidBoard) return

        val usableW = viewportWidth * (1f - paddingRatio)
        val usableH = viewportHeight * (1f - paddingRatio)
        val fitScale = minOf(usableW / boardWidth, usableH / boardHeight).coerceAtLeast(ABSOLUTE_MIN_SCALE)

        baseFitScale = fitScale
        minScale = (fitScale * MIN_ZOOM_OVER_FIT).coerceAtLeast(ABSOLUTE_MIN_SCALE)
        maxScale = fitScale * maxZoomMultiplierForGrid(gridSize)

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
        gridSize: Int = DEFAULT_GRID_SIZE,
        targetScale: Float = maxOf(scale, baseFitScale * autoZoomMultiplierForGrid(gridSize))
    ) {
        val clampedScale = targetScale.coerceIn(minScale, maxScale)
        scale = clampedScale
        offset = Offset(
            x = viewportWidth / 2f - boardPoint.x * clampedScale,
            y = viewportHeight / 2f - boardPoint.y * clampedScale
        )
    }

    private fun maxZoomMultiplierForGrid(gridSize: Int): Float = when {
        gridSize >= GOLD_GRID_SIZE -> GOLD_MAX_ZOOM_MULTIPLIER
        gridSize >= SILVER_GRID_SIZE -> SILVER_MAX_ZOOM_MULTIPLIER
        else -> BRONZE_MAX_ZOOM_MULTIPLIER
    }

    private fun autoZoomMultiplierForGrid(gridSize: Int): Float = when {
        gridSize >= GOLD_GRID_SIZE -> GOLD_AUTO_ZOOM_MULTIPLIER
        gridSize >= SILVER_GRID_SIZE -> SILVER_AUTO_ZOOM_MULTIPLIER
        else -> BRONZE_AUTO_ZOOM_MULTIPLIER
    }

    companion object {
        const val DEFAULT_MIN_SCALE = 0.25f
        const val DEFAULT_MAX_SCALE = 8.0f
        private const val ABSOLUTE_MIN_SCALE = 0.15f
        private const val DEFAULT_GRID_SIZE = 3
        private const val SILVER_GRID_SIZE = 5
        private const val GOLD_GRID_SIZE = 8
        private const val MIN_ZOOM_OVER_FIT = 0.45f
        private const val BRONZE_MAX_ZOOM_MULTIPLIER = 3.5f
        private const val SILVER_MAX_ZOOM_MULTIPLIER = 5.0f
        private const val GOLD_MAX_ZOOM_MULTIPLIER = 7.5f
        private const val BRONZE_AUTO_ZOOM_MULTIPLIER = 1.35f
        private const val SILVER_AUTO_ZOOM_MULTIPLIER = 1.85f
        private const val GOLD_AUTO_ZOOM_MULTIPLIER = 2.6f
        private const val DEFAULT_FIT_PADDING_RATIO = 0.16f
    }
}
