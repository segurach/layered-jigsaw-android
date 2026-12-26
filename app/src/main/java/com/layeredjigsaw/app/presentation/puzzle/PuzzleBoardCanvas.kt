package com.layeredjigsaw.app.presentation.puzzle

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.layeredjigsaw.app.domain.model.BoardPoint
import com.layeredjigsaw.app.domain.model.GeneratedPuzzle
import com.layeredjigsaw.app.domain.model.LayerBoardState
import com.layeredjigsaw.app.domain.model.LayerId
import com.layeredjigsaw.app.domain.model.PieceLocation
import com.layeredjigsaw.app.domain.model.PuzzlePiece
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private val PieceOuterBorderLight = Color(0xECF9F7F2)
private val PieceInnerBorderDark = Color(0xE624211D)
private val PiecePaperBacking = Color(0x2CF9F7F2)
private val PieceShadowColor = Color(0x55171512)
private val BoardTableShadow = Color(0x36171512)
private val BoardInnerFrame = Color(0x528A7F6E)
private val FocusVeilLight = Color(0x58F9F7F2)
private val FocusVeilDark = Color(0x62171512)
private val ActiveSlotFill = Color(0x20C89B3C)
private val ActiveSlotStroke = Color(0xB8C89B3C)
private const val GHOST_ALPHA = 0.30f
private const val SINGLE_DRAG_SCALE = 1.05f
private const val SHADOW_OFFSET_X = 9f
private const val SHADOW_OFFSET_Y = 11f
private const val BOARD_SHADOW_OFFSET_X = 10f
private const val BOARD_SHADOW_OFFSET_Y = 14f
private const val BOARD_MAT_MARGIN = 10f
private const val PIECE_OUTER_BORDER_STROKE = 4.2f
private const val PIECE_INNER_BORDER_STROKE = 1.8f
private const val SLOT_DASH_ON = 10f
private const val SLOT_DASH_OFF = 7f
private const val SLOT_STROKE_WIDTH = 2.4f
private const val FRAME_TICK_MS = 16L

@Composable
fun PuzzleBoardCanvas(
    state: PuzzleState,
    layerBitmaps: Map<LayerId, ImageBitmap>,
    camera: CameraTransformState,
    onViewportChanged: (IntSize) -> Unit,
    onStartDragCluster: (String) -> Unit,
    onMoveDraggedCluster: (BoardPoint) -> Unit,
    onEndDragCluster: () -> Unit,
    onDoubleTapBoard: (BoardPoint) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestState by rememberUpdatedState(state)
    val boardMatColor = MaterialTheme.colorScheme.surface
    val gridLineColor = MaterialTheme.colorScheme.outline
    val focusVeilColor = if (isSystemInDarkTheme()) FocusVeilDark else FocusVeilLight
    var frameClockMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(state.snapBursts, state.rejectionBounces) {
        val latestBurstTime = state.snapBursts.maxOfOrNull { it.createdAtMillis } ?: 0L
        val latestBounceTime = state.rejectionBounces.maxOfOrNull { it.createdAtMillis } ?: 0L
        val endTime = maxOf(
            latestBurstTime + BURST_DURATION_MS,
            latestBounceTime + REJECT_BOUNCE_DURATION_MS
        )
        if (state.snapBursts.isEmpty() && state.rejectionBounces.isEmpty()) return@LaunchedEffect
        while (System.currentTimeMillis() < endTime) {
            frameClockMillis = System.currentTimeMillis()
            delay(FRAME_TICK_MS)
        }
        frameClockMillis = System.currentTimeMillis()
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged(onViewportChanged)
            .pointerInput(camera) {
                detectTapGestures(
                    onDoubleTap = { screenPoint ->
                        onDoubleTapBoard(camera.screenToBoard(screenPoint))
                    }
                )
            }
            .puzzleBoardGestures(
                camera = camera,
                stateProvider = { latestState },
                onStartDragCluster = onStartDragCluster,
                onMoveDraggedCluster = onMoveDraggedCluster,
                onEndDragCluster = onEndDragCluster
            )
    ) {
        val puzzle = state.puzzle ?: return@Canvas
        withTransform({
            translate(left = camera.offset.x, top = camera.offset.y)
            scale(scaleX = camera.scale, scaleY = camera.scale, pivot = Offset.Zero)
        }) {
            val activeLayer = puzzle.layers[puzzle.activeLayer]
            drawBoardFrame(
                boardWidth = state.boardWidth,
                boardHeight = state.boardHeight,
                activeLayer = activeLayer,
                matColor = boardMatColor,
                gridColor = gridLineColor
            )
            drawCompletedLayers(
                puzzle = puzzle,
                layerBitmaps = layerBitmaps,
                boardWidth = state.boardWidth,
                boardHeight = state.boardHeight,
                focusVeilColor = focusVeilColor
            )
            drawActiveLayerSlots(activeLayer)
            val bounceOffsets = computeBounceOffsets(state.rejectionBounces, frameClockMillis)
            drawActiveLayer(state, puzzle, layerBitmaps[puzzle.activeLayer], bounceOffsets)
            activeLayer?.let { drawRejectionHalos(state.rejectionBounces, it, bounceOffsets, frameClockMillis) }
            drawSnapBursts(state.snapBursts, frameClockMillis)
        }
    }
}

private fun Modifier.puzzleBoardGestures(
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

private fun DrawScope.drawBoardFrame(
    boardWidth: Float,
    boardHeight: Float,
    activeLayer: LayerBoardState?,
    matColor: Color,
    gridColor: Color
) {
    // Subtle tabletop shadow under the watercolor sheet for tactile depth
    drawRect(
        color = BoardTableShadow,
        topLeft = Offset(BOARD_SHADOW_OFFSET_X - BOARD_MAT_MARGIN, BOARD_SHADOW_OFFSET_Y - BOARD_MAT_MARGIN),
        size = Size(boardWidth + BOARD_MAT_MARGIN * 2f, boardHeight + BOARD_MAT_MARGIN * 2f)
    )
    // Passe-partout paper border framing the active board
    drawRect(
        color = matColor,
        topLeft = Offset(-BOARD_MAT_MARGIN, -BOARD_MAT_MARGIN),
        size = Size(boardWidth + BOARD_MAT_MARGIN * 2f, boardHeight + BOARD_MAT_MARGIN * 2f)
    )
    drawRect(
        color = BoardInnerFrame,
        topLeft = Offset(-BOARD_MAT_MARGIN, -BOARD_MAT_MARGIN),
        size = Size(boardWidth + BOARD_MAT_MARGIN * 2f, boardHeight + BOARD_MAT_MARGIN * 2f),
        style = Stroke(width = 2f)
    )
    drawRect(
        color = gridColor,
        size = Size(boardWidth, boardHeight),
        style = Stroke(width = 2.5f)
    )
    if (activeLayer == null || activeLayer.layer != LayerId.BACK) return
    for (i in 1 until activeLayer.gridSize) {
        val x = i * activeLayer.pieceWidth
        val y = i * activeLayer.pieceHeight
        drawLine(gridColor, start = Offset(x, 0f), end = Offset(x, boardHeight), strokeWidth = 1.5f)
        drawLine(gridColor, start = Offset(0f, y), end = Offset(boardWidth, y), strokeWidth = 1.5f)
    }
}

private fun DrawScope.drawCompletedLayers(
    puzzle: GeneratedPuzzle,
    layerBitmaps: Map<LayerId, ImageBitmap>,
    boardWidth: Float,
    boardHeight: Float,
    focusVeilColor: Color
) {
    var drewAnyCompleted = false
    LayerId.entries
        .takeWhile { it != puzzle.activeLayer }
        .forEach { layerId ->
            val layer = puzzle.layers[layerId]
            val bitmap = layerBitmaps[layerId]
            if (layer?.isCompleted == true && bitmap != null) {
                drawImage(
                    image = bitmap,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(boardWidth.roundToInt(), boardHeight.roundToInt())
                )
                drewAnyCompleted = true
            }
        }
    if (drewAnyCompleted) {
        drawRect(color = focusVeilColor, size = Size(boardWidth, boardHeight))
    }
}

private fun DrawScope.drawActiveLayerSlots(activeLayer: LayerBoardState?) {
    if (activeLayer == null || activeLayer.layer == LayerId.BACK) return
    val slotSize = Size(activeLayer.pieceWidth, activeLayer.pieceHeight)
    val dashStroke = Stroke(
        width = SLOT_STROKE_WIDTH,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(SLOT_DASH_ON, SLOT_DASH_OFF), 0f)
    )
    activeLayer.pieces
        .filter { it.location != PieceLocation.LOCKED }
        .forEach { piece ->
            val topLeft = Offset(piece.targetPosition.x, piece.targetPosition.y)
            drawRect(color = ActiveSlotFill, topLeft = topLeft, size = slotSize)
            drawRect(color = ActiveSlotStroke, topLeft = topLeft, size = slotSize, style = dashStroke)
        }
}

private fun DrawScope.drawActiveLayer(
    state: PuzzleState,
    puzzle: GeneratedPuzzle,
    layerBitmap: ImageBitmap?,
    bounceOffsets: Map<String, BoardPoint>
) {
    val layer = puzzle.layers[puzzle.activeLayer] ?: return
    val bitmap = layerBitmap ?: return

    if (state.ghostActive) {
        drawImage(
            image = bitmap,
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(state.boardWidth.roundToInt(), state.boardHeight.roundToInt()),
            alpha = GHOST_ALPHA
        )
    }

    layer.pieces
        .filter { it.location == PieceLocation.LOCKED }
        .forEach { piece -> drawPieceSpriteImage(bitmap, layer, piece, liftScale = 1f, visualOffset = BoardPoint.ZERO) }

    val freePieces = layer.pieces.filter { it.location == PieceLocation.ON_BOARD }
    val draggedPieces = freePieces.filter { it.clusterId == state.draggedClusterId }
    val nonDraggedPieces = freePieces.filter { it.clusterId != state.draggedClusterId }

    drawFloatingPieceGroup(bitmap, layer, nonDraggedPieces, liftScale = 1f, bounceOffsets = bounceOffsets)

    val liftScale = if (draggedPieces.size == 1) SINGLE_DRAG_SCALE else 1f
    drawFloatingPieceGroup(bitmap, layer, draggedPieces, liftScale = liftScale, bounceOffsets = bounceOffsets)

    if (state.aimActive) {
        drawAimTarget(state, layer)
    }
}

private fun DrawScope.drawFloatingPieceGroup(
    bitmap: ImageBitmap,
    layer: LayerBoardState,
    pieces: List<PuzzlePiece>,
    liftScale: Float,
    bounceOffsets: Map<String, BoardPoint>
) {
    if (pieces.isEmpty()) return

    // Pass 1: Shadows under the entire group so no shadow bleeds over a sibling piece
    pieces.forEach { piece ->
        val rect = computePieceRect(layer, piece, liftScale, bounceOffsets[piece.clusterId] ?: BoardPoint.ZERO)
        drawRect(
            color = PieceShadowColor,
            topLeft = Offset(rect.left + SHADOW_OFFSET_X, rect.top + SHADOW_OFFSET_Y),
            size = Size(rect.width, rect.height)
        )
    }

    // Pass 2: Soft translucent paper backing on transparent layers (middle/front)
    if (layer.layer != LayerId.BACK) {
        pieces.forEach { piece ->
            val rect = computePieceRect(layer, piece, liftScale, bounceOffsets[piece.clusterId] ?: BoardPoint.ZERO)
            drawRect(
                color = PiecePaperBacking,
                topLeft = Offset(rect.left, rect.top),
                size = Size(rect.width, rect.height)
            )
        }
    }

    // Pass 3: Seamless piece images using edge-to-edge integer rounding
    pieces.forEach { piece ->
        drawPieceSpriteImage(bitmap, layer, piece, liftScale, bounceOffsets[piece.clusterId] ?: BoardPoint.ZERO)
    }

    // Pass 4: Outer contrast borders drawn cleanly over the assembled cluster perimeter
    pieces.forEach { piece ->
        val rect = computePieceRect(layer, piece, liftScale, bounceOffsets[piece.clusterId] ?: BoardPoint.ZERO)
        drawDoubleContrastBorders(piece, rect.left, rect.top, rect.width, rect.height)
    }
}

private data class PieceDrawRect(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float
)

private fun computePieceRect(
    layer: LayerBoardState,
    piece: PuzzlePiece,
    liftScale: Float,
    visualOffset: BoardPoint = BoardPoint.ZERO
): PieceDrawRect {
    val drawW = layer.pieceWidth * liftScale
    val drawH = layer.pieceHeight * liftScale
    val left = piece.currentPosition.x + visualOffset.x - (drawW - layer.pieceWidth) / 2f
    val top = piece.currentPosition.y + visualOffset.y - (drawH - layer.pieceHeight) / 2f
    return PieceDrawRect(left = left, top = top, width = drawW, height = drawH)
}

private fun DrawScope.drawPieceSpriteImage(
    bitmap: ImageBitmap,
    layer: LayerBoardState,
    piece: PuzzlePiece,
    liftScale: Float,
    visualOffset: BoardPoint
) {
    val srcLeft = (piece.coord.col * bitmap.width) / layer.gridSize
    val srcRight = ((piece.coord.col + 1) * bitmap.width) / layer.gridSize
    val srcTop = (piece.coord.row * bitmap.height) / layer.gridSize
    val srcBottom = ((piece.coord.row + 1) * bitmap.height) / layer.gridSize

    val rect = computePieceRect(layer, piece, liftScale, visualOffset)
    val dstLeft = rect.left.roundToInt()
    val dstRight = (rect.left + rect.width).roundToInt()
    val dstTop = rect.top.roundToInt()
    val dstBottom = (rect.top + rect.height).roundToInt()

    drawImage(
        image = bitmap,
        srcOffset = IntOffset(srcLeft, srcTop),
        srcSize = IntSize((srcRight - srcLeft).coerceAtLeast(1), (srcBottom - srcTop).coerceAtLeast(1)),
        dstOffset = IntOffset(dstLeft, dstTop),
        dstSize = IntSize((dstRight - dstLeft).coerceAtLeast(1), (dstBottom - dstTop).coerceAtLeast(1))
    )
}

private fun DrawScope.drawDoubleContrastBorders(
    piece: PuzzlePiece,
    left: Float,
    top: Float,
    width: Float,
    height: Float
) {
    val b = piece.borders
    val segments = buildList {
        if (b.top) add(Offset(left, top) to Offset(left + width, top))
        if (b.right) add(Offset(left + width, top) to Offset(left + width, top + height))
        if (b.bottom) add(Offset(left, top + height) to Offset(left + width, top + height))
        if (b.left) add(Offset(left, top) to Offset(left, top + height))
    }
    segments.forEach { (start, end) ->
        drawLine(PieceOuterBorderLight, start, end, PIECE_OUTER_BORDER_STROKE)
        drawLine(PieceInnerBorderDark, start, end, PIECE_INNER_BORDER_STROKE)
    }
}
