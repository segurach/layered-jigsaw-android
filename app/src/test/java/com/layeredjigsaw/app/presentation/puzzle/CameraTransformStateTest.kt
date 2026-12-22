package com.layeredjigsaw.app.presentation.puzzle

import androidx.compose.ui.geometry.Offset
import com.google.common.truth.Truth.assertThat
import com.layeredjigsaw.app.domain.model.BoardPoint
import org.junit.jupiter.api.Test

class CameraTransformStateTest {

    @Test
    fun `applyPanAndZoom clamps scale between MIN_SCALE and MAX_SCALE`() {
        val camera = CameraTransformState(initialScale = 1f)

        camera.applyPanAndZoom(centroid = Offset.Zero, panDelta = Offset.Zero, zoomFactor = 10f)
        assertThat(camera.scale).isEqualTo(CameraTransformState.MAX_SCALE)

        camera.applyPanAndZoom(centroid = Offset.Zero, panDelta = Offset.Zero, zoomFactor = 0.01f)
        assertThat(camera.scale).isEqualTo(CameraTransformState.MIN_SCALE)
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
}
