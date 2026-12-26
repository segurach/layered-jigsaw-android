package com.layeredjigsaw.app.data.bitmap

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/**
 * Pure Kotlin byte-budgeted LRU cache (no `android.*` imports) so eviction logic is
 * deterministically unit-testable on the JVM.
 */
class LruEntryCache<K : Any, V : Any>(
    private val maxBytes: Long,
    private val sizeOf: (V) -> Long,
    private val onEvict: (K, V) -> Unit = { _, _ -> }
) {
    private val entries = LinkedHashMap<K, V>(INITIAL_CAPACITY, LOAD_FACTOR, true)
    private var currentBytes: Long = 0L

    @Synchronized
    fun get(key: K): V? = entries[key]

    @Synchronized
    fun put(key: K, value: V) {
        val valueSize = sizeOf(value).coerceAtLeast(1L)
        val previous = entries.put(key, value)
        if (previous != null) {
            currentBytes -= sizeOf(previous).coerceAtLeast(1L)
        }
        currentBytes += valueSize
        trimToBudget()
    }

    @Synchronized
    fun sizeBytes(): Long = currentBytes

    @Synchronized
    fun entryCount(): Int = entries.size

    @Synchronized
    fun clear() {
        val snapshot = entries.toList()
        entries.clear()
        currentBytes = 0L
        snapshot.forEach { (key, value) -> onEvict(key, value) }
    }

    private fun trimToBudget() {
        val iterator = entries.entries.iterator()
        while (currentBytes > maxBytes && iterator.hasNext()) {
            val eldest = iterator.next()
            val evictedSize = sizeOf(eldest.value).coerceAtLeast(1L)
            iterator.remove()
            currentBytes -= evictedSize
            onEvict(eldest.key, eldest.value)
        }
    }

    companion object {
        private const val INITIAL_CAPACITY = 16
        private const val LOAD_FACTOR = 0.75f
    }
}

data class CachedLayerBitmap(
    val rawBitmap: Bitmap,
    val imageBitmap: ImageBitmap
)

/**
 * Memory-safe LRU cache for decoded puzzle layer bitmaps.
 * Does not call `Bitmap.recycle()` eagerly during eviction so composables currently
 * rendering an evicted frame never hit a recycled-bitmap crash.
 */
class PuzzleBitmapCache(
    maxBytes: Long = DEFAULT_MAX_BYTES
) {
    private val cache = LruEntryCache<String, CachedLayerBitmap>(
        maxBytes = maxBytes,
        sizeOf = { entry -> entry.rawBitmap.allocationByteCount.toLong().coerceAtLeast(1L) }
    )

    fun get(assetPath: String): CachedLayerBitmap? = cache.get(assetPath)?.takeUnless { it.rawBitmap.isRecycled }

    fun put(assetPath: String, bitmap: Bitmap): CachedLayerBitmap {
        val entry = CachedLayerBitmap(rawBitmap = bitmap, imageBitmap = bitmap.asImageBitmap())
        cache.put(assetPath, entry)
        return entry
    }

    fun clear() {
        cache.clear()
    }

    companion object {
        const val DEFAULT_MAX_BYTES: Long = 48L * 1024L * 1024L
    }
}
