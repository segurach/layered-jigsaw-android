package com.layeredjigsaw.app.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.layeredjigsaw.app.domain.model.BoardPoint
import com.layeredjigsaw.app.domain.model.DifficultyRank
import com.layeredjigsaw.app.domain.model.GridCoord
import com.layeredjigsaw.app.domain.model.LayerBoardState
import com.layeredjigsaw.app.domain.model.LayerId
import com.layeredjigsaw.app.domain.model.PieceBorders
import com.layeredjigsaw.app.domain.model.PieceLocation
import org.junit.jupiter.api.Test

class SnapAndClusterUseCaseTest {

    private val generatePuzzle = GeneratePuzzleUseCase()
    private val snapAndCluster = SnapAndClusterUseCase()

    private fun backLayer3x3(): LayerBoardState {
        val puzzle = generatePuzzle("lvl_1", DifficultyRank.BRONZE, 300f, 300f, seed = 42L)
        return requireNotNull(puzzle.layers[LayerId.BACK])
    }

    @Test
    fun `placing piece from deck far from target leaves it on board unlocked`() {
        val layer = backLayer3x3()
        val p00 = layer.pieces.first { it.coord == GridCoord(0, 0) }

        val result = snapAndCluster.placeFromDeck(layer, p00.id, BoardPoint(180f, 180f))

        assertThat(result.snappedToTarget).isFalse()
        assertThat(result.lockedPieceIds).isEmpty()
        assertThat(result.layer.deckPieceIds).doesNotContain(p00.id)
        val placed = result.layer.pieces.first { it.id == p00.id }
        assertThat(placed.location).isEqualTo(PieceLocation.ON_BOARD)
        assertThat(placed.currentPosition).isEqualTo(BoardPoint(180f, 180f))
    }

    @Test
    fun `dropping piece within target threshold snaps and locks it`() {
        val layer = backLayer3x3()
        val p11 = layer.pieces.first { it.coord == GridCoord(1, 1) }

        val result = snapAndCluster.placeFromDeck(layer, p11.id, BoardPoint(110f, 108f))

        assertThat(result.snappedToTarget).isTrue()
        assertThat(result.lockedPieceIds).containsExactly(p11.id)
        val locked = result.layer.pieces.first { it.id == p11.id }
        assertThat(locked.location).isEqualTo(PieceLocation.LOCKED)
        assertThat(locked.currentPosition).isEqualTo(BoardPoint(100f, 100f))
    }

    @Test
    fun `adjacent pieces within 10 percent threshold merge into a cluster and hide shared border`() {
        val layer = backLayer3x3()
        val left = layer.pieces.first { it.coord == GridCoord(0, 0) }
        val right = layer.pieces.first { it.coord == GridCoord(1, 0) }

        val afterFirst = snapAndCluster.placeFromDeck(layer, left.id, BoardPoint(400f, 400f)).layer
        val afterSecond = snapAndCluster.placeFromDeck(afterFirst, right.id, BoardPoint(505f, 403f))

        assertThat(afterSecond.snappedToTarget).isFalse()
        assertThat(afterSecond.mergedClusterIds).containsExactly(left.id, right.id)

        val mergedLeft = afterSecond.layer.pieces.first { it.id == left.id }
        val mergedRight = afterSecond.layer.pieces.first { it.id == right.id }
        assertThat(mergedLeft.clusterId).isEqualTo(mergedRight.clusterId)
        assertThat(mergedRight.currentPosition).isEqualTo(BoardPoint(500f, 400f))
        assertThat(mergedLeft.borders).isEqualTo(PieceBorders(top = true, right = false, bottom = true, left = true))
        assertThat(mergedRight.borders).isEqualTo(PieceBorders(top = true, right = true, bottom = true, left = false))
    }

    @Test
    fun `non adjacent pieces do not merge even when close`() {
        val layer = backLayer3x3()
        val p00 = layer.pieces.first { it.coord == GridCoord(0, 0) }
        val p22 = layer.pieces.first { it.coord == GridCoord(2, 2) }

        val afterFirst = snapAndCluster.placeFromDeck(layer, p00.id, BoardPoint(400f, 400f)).layer
        val afterSecond = snapAndCluster.placeFromDeck(afterFirst, p22.id, BoardPoint(600f, 600f))

        assertThat(afterSecond.mergedClusterIds).isEmpty()
        val updated00 = afterSecond.layer.pieces.first { it.id == p00.id }
        val updated22 = afterSecond.layer.pieces.first { it.id == p22.id }
        assertThat(updated00.clusterId).isNotEqualTo(updated22.clusterId)
    }

    @Test
    fun `dropping middle piece bridges two separate clusters transitively and snaps whole cluster`() {
        val layer = backLayer3x3()
        val p00 = layer.pieces.first { it.coord == GridCoord(0, 0) }
        val p10 = layer.pieces.first { it.coord == GridCoord(1, 0) }
        val p20 = layer.pieces.first { it.coord == GridCoord(2, 0) }

        val s1 = snapAndCluster.placeFromDeck(layer, p00.id, BoardPoint(400f, 400f)).layer
        val s2 = snapAndCluster.placeFromDeck(s1, p20.id, BoardPoint(600f, 400f)).layer
        val s3 = snapAndCluster.placeFromDeck(s2, p10.id, BoardPoint(504f, 402f))

        assertThat(s3.mergedClusterIds).containsExactly(p00.id, p10.id, p20.id)
        val mergedClusterId = s3.layer.pieces.first { it.id == p10.id }.clusterId
        val middle = s3.layer.pieces.first { it.id == p10.id }
        assertThat(middle.borders).isEqualTo(PieceBorders(top = true, right = false, bottom = true, left = false))

        val moved = snapAndCluster.moveCluster(s3.layer, mergedClusterId, BoardPoint(-395f, -395f))
        val snapped = snapAndCluster.dropCluster(moved, mergedClusterId)

        assertThat(snapped.snappedToTarget).isTrue()
        assertThat(snapped.lockedPieceIds).containsExactly(p00.id, p10.id, p20.id)
        assertThat(snapped.layer.pieces.first { it.id == p20.id }.currentPosition).isEqualTo(BoardPoint(200f, 0f))
    }

    @Test
    fun `snapThresholdRatioFor tightens progressively across Bronze Silver and Gold`() {
        val bronze = SnapAndClusterUseCase.snapThresholdRatioFor(DifficultyRank.BRONZE)
        val silver = SnapAndClusterUseCase.snapThresholdRatioFor(DifficultyRank.SILVER)
        val gold = SnapAndClusterUseCase.snapThresholdRatioFor(DifficultyRank.GOLD)

        assertThat(bronze).isGreaterThan(silver)
        assertThat(silver).isGreaterThan(gold)
        assertThat(gold).isEqualTo(0.15f)
    }

    @Test
    fun `isClusterInsideBoard detects board interior versus outer sorting mat`() {
        val layer = backLayer3x3()
        val p00 = layer.pieces.first { it.coord == GridCoord(0, 0) }

        val insideLayer = snapAndCluster.placeFromDeck(layer, p00.id, BoardPoint(180f, 180f)).layer
        val outsideLayer = snapAndCluster.placeFromDeck(layer, p00.id, BoardPoint(-120f, 180f)).layer

        assertThat(snapAndCluster.isClusterInsideBoard(insideLayer, p00.id, 300f, 300f)).isTrue()
        assertThat(snapAndCluster.isClusterInsideBoard(outsideLayer, p00.id, 300f, 300f)).isFalse()
    }

    @Test
    fun `drawFromDeckToMat never auto-snaps even when spawned directly on target`() {
        val layer = backLayer3x3()
        val p00 = layer.pieces.first { it.coord == GridCoord(0, 0) }

        val updated = snapAndCluster.drawFromDeckToMat(layer, p00.id, p00.targetPosition)

        val drawn = updated.pieces.first { it.id == p00.id }
        assertThat(drawn.location).isEqualTo(PieceLocation.ON_BOARD)
        assertThat(updated.deckPieceIds).doesNotContain(p00.id)
    }

    @Test
    fun `clusterThresholdRatioFor scales cleanly across Bronze Silver and Gold`() {
        val bronze = SnapAndClusterUseCase.clusterThresholdRatioFor(DifficultyRank.BRONZE)
        val silver = SnapAndClusterUseCase.clusterThresholdRatioFor(DifficultyRank.SILVER)
        val gold = SnapAndClusterUseCase.clusterThresholdRatioFor(DifficultyRank.GOLD)

        assertThat(bronze).isGreaterThan(silver)
        assertThat(silver).isGreaterThan(gold)
        assertThat(gold).isGreaterThan(SnapAndClusterUseCase.DEFAULT_CLUSTER_THRESHOLD_RATIO)
    }
}
