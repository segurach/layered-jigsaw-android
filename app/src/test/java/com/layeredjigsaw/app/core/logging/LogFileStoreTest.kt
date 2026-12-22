package com.layeredjigsaw.app.core.logging

import com.google.common.truth.Truth.assertThat
import java.io.File
import java.time.Instant
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class LogFileStoreTest {

    @TempDir
    lateinit var tempDir: File

    @Test
    fun `appendLine formats ISO-8601 level tag and message`() {
        val store = LogFileStore(logsDirectory = tempDir, maxFileSizeBytes = 1024L, maxFileCount = 3)
        val fixedTime = Instant.parse("2026-12-22T09:00:00Z")

        store.appendLine(level = "I", tag = "PuzzleVM", message = "Layer 1 loaded", timestamp = fixedTime)

        assertThat(store.readAllLines()).containsExactly(
            "[2026-12-22T09:00:00Z] [I] [PuzzleVM] Layer 1 loaded"
        )
    }

    @Test
    fun `appendLine falls back to App tag when tag is null or blank`() {
        val store = LogFileStore(logsDirectory = tempDir, maxFileSizeBytes = 1024L, maxFileCount = 3)
        val fixedTime = Instant.parse("2026-12-22T09:00:00Z")

        store.appendLine(level = "D", tag = null, message = "First", timestamp = fixedTime)
        store.appendLine(level = "W", tag = "   ", message = "Second", timestamp = fixedTime)

        assertThat(store.readAllLines()).containsExactly(
            "[2026-12-22T09:00:00Z] [D] [App] First",
            "[2026-12-22T09:00:00Z] [W] [App] Second"
        ).inOrder()
    }

    @Test
    fun `rotation preserves at most maxFileCount files and keeps chronological order`() {
        val store = LogFileStore(logsDirectory = tempDir, maxFileSizeBytes = 70L, maxFileCount = 3)
        val t0 = Instant.parse("2026-12-22T09:00:00Z")

        store.appendLine(level = "I", tag = "T", message = "Entry-1-padding-data", timestamp = t0)
        store.appendLine(level = "I", tag = "T", message = "Entry-2-padding-data", timestamp = t0.plusSeconds(1))
        store.appendLine(level = "I", tag = "T", message = "Entry-3-padding-data", timestamp = t0.plusSeconds(2))
        store.appendLine(level = "I", tag = "T", message = "Entry-4-padding-data", timestamp = t0.plusSeconds(3))

        val storedFiles = tempDir.listFiles().orEmpty().map { it.name }.sorted()
        assertThat(storedFiles).containsExactly(
            "app_diagnostics.log",
            "app_diagnostics.log.1",
            "app_diagnostics.log.2"
        )

        val lines = store.readAllLines()
        assertThat(lines).hasSize(3)
        assertThat(lines[0]).contains("Entry-2-padding-data")
        assertThat(lines[1]).contains("Entry-3-padding-data")
        assertThat(lines[2]).contains("Entry-4-padding-data")
    }

    @Test
    fun `clear deletes active and rotated log files`() {
        val store = LogFileStore(logsDirectory = tempDir, maxFileSizeBytes = 60L, maxFileCount = 3)
        val t0 = Instant.parse("2026-12-22T09:00:00Z")

        store.appendLine(level = "E", tag = "Net", message = "Error-1-payload", timestamp = t0)
        store.appendLine(level = "E", tag = "Net", message = "Error-2-payload", timestamp = t0.plusSeconds(1))
        assertThat(store.readAllLines()).isNotEmpty()

        store.clear()

        assertThat(store.readAllLines()).isEmpty()
        assertThat(tempDir.listFiles().orEmpty()).isEmpty()
    }
}
