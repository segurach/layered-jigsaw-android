package com.layeredjigsaw.app.data.bitmap

import com.google.common.truth.Truth.assertThat
import org.junit.jupiter.api.Test

class LruEntryCacheTest {

    @Test
    fun `evicts least recently used entry when exceeding byte budget`() {
        val evicted = mutableListOf<String>()
        val cache = LruEntryCache<String, Long>(
            maxBytes = 10L,
            sizeOf = { it },
            onEvict = { key, _ -> evicted.add(key) }
        )

        cache.put("a", 4L)
        cache.put("b", 4L)
        assertThat(cache.get("a")).isEqualTo(4L) // promotes "a" as most recently used
        cache.put("c", 4L)

        assertThat(evicted).containsExactly("b")
        assertThat(cache.get("a")).isEqualTo(4L)
        assertThat(cache.get("c")).isEqualTo(4L)
        assertThat(cache.sizeBytes()).isEqualTo(8L)
    }

    @Test
    fun `replacing existing key adjusts byte accounting cleanly`() {
        val cache = LruEntryCache<String, Long>(maxBytes = 10L, sizeOf = { it })

        cache.put("k", 6L)
        cache.put("k", 3L)

        assertThat(cache.entryCount()).isEqualTo(1)
        assertThat(cache.sizeBytes()).isEqualTo(3L)
        assertThat(cache.get("k")).isEqualTo(3L)
    }

    @Test
    fun `clear empties cache and invokes eviction callback`() {
        val evicted = mutableListOf<String>()
        val cache = LruEntryCache<String, Long>(
            maxBytes = 20L,
            sizeOf = { it },
            onEvict = { key, _ -> evicted.add(key) }
        )

        cache.put("x", 5L)
        cache.put("y", 5L)
        cache.clear()

        assertThat(evicted).containsExactly("x", "y")
        assertThat(cache.entryCount()).isEqualTo(0)
        assertThat(cache.sizeBytes()).isEqualTo(0L)
    }
}
