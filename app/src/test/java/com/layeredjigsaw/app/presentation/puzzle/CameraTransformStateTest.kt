package com.layeredjigsaw.app.presentation.puzzle

import androidx.compose.ui.geometry.Offset
import com.google.common.truth.Truth.assertThat
import com.layeredjigsaw.app.domain.model.BoardPoint
import org.junit.jupiter.api.Test

class CameraTransformStateTest {

    @Test
    fun `applyPanAndZoom clamps scale between current min and max scale`() {
        val camera = CameraTransformState(initialScale = 1f)

        camera.applyPanAndZoom(centroid = Offset.Zero, panDelta = Offset.Zero, zoomFactor = 20f)
        assertThat(camera.scale).isEqualTo(CameraTransformState.DEFAULT_MAX_SCALE)

        camera.applyPanAndZoom(centroid = Offset.Zero, panDelta = Offset.Zero, zoomFactor = 0.01f)
        assertThat(camera.scale).isEqualTo(CameraTransformState.DEFAULT_MIN_SCALE)
    }

    @Test
    fun `fitBoard scales max zoom proportionally to board fit and gold grid size`() {
        val camera = CameraTransformState()
        camera.fitBoard(
            viewportWidth = 1080f,
            viewportHeight = 2000f,
            boardWidth = 512f,
            boardHeight = 768f,
            gridSize = 8,
            paddingRatio = 0f
        )

        val fitScale = camera.scale
        assertThat(fitScale).isGreaterThan(2.0f)
        assertThat(camera.currentMaxScale()).isGreaterThan(fitScale * 7.0f)

        camera.applyPanAndZoom(centroid = Offset(540f, 1000f), panDelta = Offset.Zero, zoomFactor = 10f)
        assertThat(camera.scale).isEqualTo(camera.currentMaxScale())
    }

    @Test
    fun `fitBoard centers board within viewport and screenToBoard maps center accurately`() {
        val camera = CameraTransformState()
        camera.fitBoard(
            viewportWidth = 1000f,
            viewportHeight = 1000f,
            boardWidth = 500f,
            boardHeight = 500f,
            paddingRatio = 0f
        )

        assertThat(camera.scale).isEqualTo(2f)
        assertThat(camera.offset).isEqualTo(Offset(0f, 0f))
        assertThat(camera.screenToBoard(Offset(500f, 500f))).isEqualTo(BoardPoint(250f, 250f))
    }

    @Test
    fun `focusOnBoardPoint centers requested point in viewport`() {
        val camera = CameraTransformState(initialScale = 1f)
        camera.focusOnBoardPoint(
            viewportWidth = 800f,
            viewportHeight = 600f,
            boardPoint = BoardPoint(200f, 150f),
            targetScale = 2f
        )

        assertThat(camera.scale).isEqualTo(2f)
        assertThat(camera.screenToBoard(Offset(400f, 300f))).isEqualTo(BoardPoint(200f, 150f))
    }

    @Test
    fun `applyPan keeps at least part of the board inside the viewport`() {
        val camera = CameraTransformState()
        camera.fitBoard(
            viewportWidth = 1000f,
            viewportHeight = 1000f,
            boardWidth = 500f,
            boardHeight = 500f,
            paddingRatio = 0f
        )

        camera.applyPan(Offset(5_000f, -5_000f))

        assertThat(camera.offset.x).isLessThan(1_000f)
        assertThat(camera.offset.y).isGreaterThan(-1_000f)
    }

    @Test
    fun `fitBoard centers board inside safe area respecting top and bottom insets`() {
        val camera = CameraTransformState()
        camera.fitBoard(
            viewportWidth = 1000f,
            viewportHeight = 2000f,
            boardWidth = 500f,
            boardHeight = 500f,
            paddingRatio = 0f,
            topInsetPx = 100f,
            bottomInsetPx = 300f
        )

        // Safe zone is y = 100..1700 (height 1600, center y = 900)
        assertThat(camera.scale).isEqualTo(2f)
        assertThat(camera.offset.y).isEqualTo(400f)
        assertThat(camera.screenToBoard(Offset(500f, 900f))).isEqualTo(BoardPoint(250f, 250f))
    }

    @Test
    fun `toggleDoubleTapZoom zooms into tapped point then resets to fit scale`() {
        val camera = CameraTransformState()
        camera.fitBoard(
            viewportWidth = 1000f,
            viewportHeight = 1000f,
            boardWidth = 500f,
            boardHeight = 500f,
            gridSize = 8,
            paddingRatio = 0f
        )
        val fitScale = camera.scale

        camera.toggleDoubleTapZoom(1000f, 1000f, BoardPoint(100f, 100f), gridSize = 8)
        assertThat(camera.scale).isGreaterThan(fitScale)

        camera.toggleDoubleTapZoom(1000f, 1000f, BoardPoint(100f, 100f), gridSize = 8)
        assertThat(camera.scale).isWithin(0.01f).of(fitScale)
    }
}
