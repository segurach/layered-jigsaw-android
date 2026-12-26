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
    private var lastViewportWidth: Float = 0f
    private var lastViewportHeight: Float = 0f
    private var lastBoardWidth: Float = 0f
    private var lastBoardHeight: Float = 0f
    private var lastPaddingRatio: Float = DEFAULT_FIT_PADDING_RATIO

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
        offset = clampOffset(offset + panDelta, scale)
    }

    fun applyPanAndZoom(centroid: Offset, panDelta: Offset, zoomFactor: Float) {
        val oldScale = scale
        val newScale = (oldScale * zoomFactor).coerceIn(minScale, maxScale)
        val scaleRatio = newScale / oldScale
        val adjustedOffset = centroid - (centroid - offset) * scaleRatio + panDelta
        scale = newScale
        offset = clampOffset(adjustedOffset, newScale)
    }

    fun fitBoard(
        viewportWidth: Float,
        viewportHeight: Float,
        boardWidth: Float,
        boardHeight: Float,
        gridSize: Int = DEFAULT_GRID_SIZE,
        paddingRatio: Float = DEFAULT_FIT_PADDING_RATIO,
        topInsetPx: Float = 0f,
        bottomInsetPx: Float = 0f
    ) {
        val hasValidViewport = viewportWidth > 0f && viewportHeight > 0f
        val hasValidBoard = boardWidth > 0f && boardHeight > 0f
        if (!hasValidViewport || !hasValidBoard) return

        lastViewportWidth = viewportWidth
        lastViewportHeight = viewportHeight
        lastBoardWidth = boardWidth
        lastBoardHeight = boardHeight
        lastPaddingRatio = paddingRatio

        val safeHeight = (viewportHeight - topInsetPx - bottomInsetPx)
            .coerceAtLeast(viewportHeight * MIN_SAFE_HEIGHT_RATIO)
        val usableW = viewportWidth * (1f - paddingRatio)
        val usableH = safeHeight * (1f - paddingRatio)
        val fitScale = minOf(usableW / boardWidth, usableH / boardHeight).coerceAtLeast(ABSOLUTE_MIN_SCALE)

        baseFitScale = fitScale
        minScale = (fitScale * MIN_ZOOM_OVER_FIT).coerceAtLeast(ABSOLUTE_MIN_SCALE)
        maxScale = fitScale * maxZoomMultiplierForGrid(gridSize)

        scale = fitScale
        offset = Offset(
            x = (viewportWidth - boardWidth * fitScale) / 2f,
            y = topInsetPx + (safeHeight - boardHeight * fitScale) / 2f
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
        val rawOffset = Offset(
            x = viewportWidth / 2f - boardPoint.x * clampedScale,
            y = viewportHeight / 2f - boardPoint.y * clampedScale
        )
        offset = clampOffset(rawOffset, clampedScale)
    }

    fun toggleDoubleTapZoom(
        viewportWidth: Float,
        viewportHeight: Float,
        boardPoint: BoardPoint,
        gridSize: Int = DEFAULT_GRID_SIZE,
        topInsetPx: Float = 0f,
        bottomInsetPx: Float = 0f
    ) {
        val isZoomedIn = scale > baseFitScale * DOUBLE_TAP_ZOOM_THRESHOLD
        if (isZoomedIn) {
            fitBoard(
                viewportWidth = viewportWidth,
                viewportHeight = viewportHeight,
                boardWidth = lastBoardWidth,
                boardHeight = lastBoardHeight,
                gridSize = gridSize,
                paddingRatio = lastPaddingRatio,
                topInsetPx = topInsetPx,
                bottomInsetPx = bottomInsetPx
            )
        } else {
            val target = baseFitScale * autoZoomMultiplierForGrid(gridSize)
            focusOnBoardPoint(
                viewportWidth = viewportWidth,
                viewportHeight = viewportHeight,
                boardPoint = boardPoint,
                gridSize = gridSize,
                targetScale = target
            )
        }
    }

    private fun clampOffset(candidate: Offset, targetScale: Float): Offset {
        if (lastViewportWidth <= 0f || lastBoardWidth <= 0f) return candidate
        val scaledW = lastBoardWidth * targetScale
        val scaledH = lastBoardHeight * targetScale
        val minVisibleX = (scaledW * MIN_VISIBLE_BOARD_FRACTION).coerceAtMost(lastViewportWidth * MAX_ANCHOR_RATIO)
        val minVisibleY = (scaledH * MIN_VISIBLE_BOARD_FRACTION).coerceAtMost(lastViewportHeight * MAX_ANCHOR_RATIO)
        val minX = minVisibleX - scaledW
        val maxX = lastViewportWidth - minVisibleX
        val minY = minVisibleY - scaledH
        val maxY = lastViewportHeight - minVisibleY
        return Offset(
            x = candidate.x.coerceIn(minOf(minX, maxX), maxOf(minX, maxX)),
            y = candidate.y.coerceIn(minOf(minY, maxY), maxOf(minY, maxY))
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
        private const val MIN_VISIBLE_BOARD_FRACTION = 0.25f
        private const val MAX_ANCHOR_RATIO = 0.35f
        private const val MIN_SAFE_HEIGHT_RATIO = 0.35f
        private const val DOUBLE_TAP_ZOOM_THRESHOLD = 1.15f
    }
}
