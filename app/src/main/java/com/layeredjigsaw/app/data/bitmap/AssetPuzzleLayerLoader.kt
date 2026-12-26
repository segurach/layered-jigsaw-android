package com.layeredjigsaw.app.data.bitmap

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import com.layeredjigsaw.app.domain.model.AlphaMask
import com.layeredjigsaw.app.domain.model.LayerId
import com.layeredjigsaw.app.domain.model.LevelDefinition
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

data class LoadedLevelBitmaps(
    val layerBitmaps: Map<LayerId, ImageBitmap>,
    val boardWidth: Float,
    val boardHeight: Float,
    val alphaMask: AlphaMask
)

class AssetPuzzleLayerLoader(
    private val assetManager: AssetManager,
    private val bitmapCache: PuzzleBitmapCache = PuzzleBitmapCache(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    suspend fun loadLevel(level: LevelDefinition): LoadedLevelBitmaps = withContext(ioDispatcher) {
        val cachedEntries = linkedMapOf<LayerId, CachedLayerBitmap>()
        val paths = mapOf(
            LayerId.BACK to level.backLayerAsset,
            LayerId.MIDDLE to level.middleLayerAsset,
            LayerId.FRONT to level.frontLayerAsset
        )

        paths.forEach { (layerId, assetPath) ->
            ensureActive()
            if (assetPath.isNotBlank()) {
                val entry = bitmapCache.get(assetPath) ?: decodeAssetBitmap(assetPath)?.let { bitmap ->
                    bitmapCache.put(assetPath, bitmap)
                }
                if (entry != null) {
                    cachedEntries[layerId] = entry
                }
            }
        }

        withContext(computeDispatcher) {
            ensureActive()
            val rawBitmaps = cachedEntries.mapValues { (_, entry) -> entry.rawBitmap }
            val imageBitmaps = cachedEntries.mapValues { (_, entry) -> entry.imageBitmap }
            val referenceBitmap = rawBitmaps[LayerId.BACK] ?: rawBitmaps.values.firstOrNull()
            val width = (referenceBitmap?.width ?: FALLBACK_BOARD_PX).toFloat()
            val height = (referenceBitmap?.height ?: FALLBACK_BOARD_PX).toFloat()

            LoadedLevelBitmaps(
                layerBitmaps = imageBitmaps,
                boardWidth = width,
                boardHeight = height,
                alphaMask = BitmapAlphaMask(rawBitmaps)
            )
        }
    }

    fun clearCache() {
        bitmapCache.clear()
    }

    private fun decodeAssetBitmap(assetPath: String): Bitmap? = runCatching {
        assetManager.open(assetPath).use { stream ->
            BitmapFactory.decodeStream(stream)
        }
    }.getOrNull()

    companion object {
        private const val FALLBACK_BOARD_PX = 900
    }
}

private class BitmapAlphaMask(
    private val bitmaps: Map<LayerId, Bitmap>
) : AlphaMask {

    override fun opaqueRatio(layer: LayerId, col: Int, row: Int, gridSize: Int): Float {
        val bitmap = bitmaps[layer]
        return when {
            layer == LayerId.BACK -> 1f
            bitmap == null || gridSize <= 0 || bitmap.width <= 0 || bitmap.height <= 0 -> 0f
            else -> sampleCellOpacity(bitmap, col, row, gridSize)
        }
    }

    private fun sampleCellOpacity(bitmap: Bitmap, col: Int, row: Int, gridSize: Int): Float {
        val startX = (col * bitmap.width) / gridSize
        val endX = (((col + 1) * bitmap.width) / gridSize).coerceAtMost(bitmap.width)
        val startY = (row * bitmap.height) / gridSize
        val endY = (((row + 1) * bitmap.height) / gridSize).coerceAtMost(bitmap.height)

        val stepX = ((endX - startX) / SAMPLE_GRID_AXIS).coerceAtLeast(1)
        val stepY = ((endY - startY) / SAMPLE_GRID_AXIS).coerceAtLeast(1)

        var sampled = 0
        var opaque = 0
        var y = startY
        while (y < endY) {
            var x = startX
            while (x < endX) {
                sampled++
                if (Color.alpha(bitmap.getPixel(x, y)) > ALPHA_THRESHOLD) {
                    opaque++
                }
                x += stepX
            }
            y += stepY
        }

        return if (sampled == 0) 0f else opaque.toFloat() / sampled.toFloat()
    }

    companion object {
        private const val SAMPLE_GRID_AXIS = 24
        private const val ALPHA_THRESHOLD = 25
    }
}
