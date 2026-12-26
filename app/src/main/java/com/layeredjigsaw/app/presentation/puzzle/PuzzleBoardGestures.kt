package com.layeredjigsaw.app.presentation.puzzle

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import com.layeredjigsaw.app.domain.model.BoardPoint
import com.layeredjigsaw.app.domain.model.PieceLocation

internal fun Modifier.puzzleBoardGestures(
    camera: CameraTransformState,
    stateProvider: () -> PuzzleState,
    onStartDragCluster: (String) -> Unit,
    onMoveDraggedCluster: (BoardPoint) -> Unit,
    onEndDragCluster: () -> Unit
): Modifier = pointerInput(camera) {
    awaitEachGesture {
        val firstDown = awaitFirstDown(requireUnconsumed = false)
        var activeClusterId = hitTestActiveCluster(
            state = stateProvider(),
            boardPoint = camera.screenToBoard(firstDown.position)
        )
        activeClusterId?.let(onStartDragCluster)

        do {
            val event = awaitPointerEvent()
            val pressedCount = event.changes.count { it.pressed }
            activeClusterId = handlePointerUpdate(
                event = event,
                pressedCount = pressedCount,
                activeClusterId = activeClusterId,
                camera = camera,
                onMoveDraggedCluster = onMoveDraggedCluster,
                onEndDragCluster = onEndDragCluster
            )
        } while (pressedCount > 0)

        if (activeClusterId != null) {
            onEndDragCluster()
        }
    }
}

private fun handlePointerUpdate(
    event: PointerEvent,
    pressedCount: Int,
    activeClusterId: String?,
    camera: CameraTransformState,
    onMoveDraggedCluster: (BoardPoint) -> Unit,
    onEndDragCluster: () -> Unit
): String? = when {
    pressedCount >= 2 -> {
        if (activeClusterId != null) onEndDragCluster()
        applyPinchZoom(event, camera)
        null
    }
    pressedCount == 1 -> {
        applySingleFingerDrag(event, activeClusterId, camera, onMoveDraggedCluster)
        activeClusterId
    }
    else -> activeClusterId
}

private fun applyPinchZoom(event: PointerEvent, camera: CameraTransformState) {
    val zoom = event.calculateZoom()
    val pan = event.calculatePan()
    val centroid = event.calculateCentroid(useCurrent = true)
    if (zoom != 1f || pan != Offset.Zero) {
        camera.applyPanAndZoom(centroid, pan, zoom)
        event.changes.forEach { if (it.positionChanged()) it.consume() }
    }
}

private fun applySingleFingerDrag(
    event: PointerEvent,
    activeClusterId: String?,
    camera: CameraTransformState,
    onMoveDraggedCluster: (BoardPoint) -> Unit
) {
    val pan = event.calculatePan()
    if (pan == Offset.Zero) return
    if (activeClusterId != null) {
        onMoveDraggedCluster(camera.screenDeltaToBoardDelta(pan))
    } else {
        camera.applyPan(pan)
    }
    event.changes.firstOrNull { it.pressed }?.consume()
}

private fun hitTestActiveCluster(state: PuzzleState, boardPoint: BoardPoint): String? {
    val activeLayer = state.puzzle?.let { it.layers[it.activeLayer] }
    return activeLayer?.pieces
        ?.asReversed()
        ?.firstOrNull { piece ->
            piece.location == PieceLocation.ON_BOARD &&
                boardPoint.x >= piece.currentPosition.x &&
                boardPoint.x <= piece.currentPosition.x + activeLayer.pieceWidth &&
                boardPoint.y >= piece.currentPosition.y &&
                boardPoint.y <= piece.currentPosition.y + activeLayer.pieceHeight
        }?.clusterId
}
