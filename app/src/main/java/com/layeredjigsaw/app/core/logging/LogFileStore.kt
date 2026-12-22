package com.layeredjigsaw.app.core.logging

import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.format.DateTimeFormatter

class LogFileStore(
    private val logsDirectory: File,
    private val baseFileName: String = DEFAULT_FILE_NAME,
    private val maxFileSizeBytes: Long = DEFAULT_MAX_FILE_SIZE_BYTES,
    private val maxFileCount: Int = DEFAULT_MAX_FILE_COUNT
) {
    private val lock = Any()

    init {
        require(maxFileSizeBytes > 0L) { "maxFileSizeBytes must be positive" }
        require(maxFileCount >= 1) { "maxFileCount must be at least 1" }
    }

    fun activeLogFile(): File {
        if (!logsDirectory.exists()) {
            logsDirectory.mkdirs()
        }
        return File(logsDirectory, baseFileName)
    }

    fun appendLine(level: String, tag: String?, message: String, timestamp: Instant = Instant.now()) {
        val safeTag = tag?.takeIf { it.isNotBlank() } ?: DEFAULT_TAG
        val isoTime = DateTimeFormatter.ISO_INSTANT.format(timestamp)
        val entry = "[$isoTime] [$level] [$safeTag] $message\n"
        val entryBytes = entry.toByteArray(Charsets.UTF_8)

        synchronized(lock) {
            try {
                val activeFile = activeLogFile()
                if (activeFile.exists() && activeFile.length() + entryBytes.size > maxFileSizeBytes) {
                    rotateFilesLocked()
                }
                activeLogFile().appendBytes(entryBytes)
            } catch (_: IOException) {
                // Silent failure so logging never crashes the application
            }
        }
    }

    fun readAllLines(): List<String> = synchronized(lock) {
        allLogFilesOldestFirst().flatMap { file ->
            try {
                file.readLines(Charsets.UTF_8)
            } catch (_: IOException) {
                emptyList()
            }
        }
    }

    fun readCombinedText(): String = readAllLines().joinToString(separator = "\n")

    fun clear() {
        synchronized(lock) {
            allLogFilesOldestFirst().forEach { file ->
                file.delete()
            }
        }
    }

    private fun allLogFilesOldestFirst(): List<File> {
        val files = mutableListOf<File>()
        for (index in (maxFileCount - 1) downTo 1) {
            val archived = File(logsDirectory, "$baseFileName.$index")
            if (archived.exists()) {
                files.add(archived)
            }
        }
        val active = File(logsDirectory, baseFileName)
        if (active.exists()) {
            files.add(active)
        }
        return files
    }

    private fun rotateFilesLocked() {
        if (maxFileCount == 1) {
            File(logsDirectory, baseFileName).delete()
            return
        }

        val oldestFile = File(logsDirectory, "$baseFileName.${maxFileCount - 1}")
        if (oldestFile.exists()) {
            oldestFile.delete()
        }

        for (index in (maxFileCount - 2) downTo 1) {
            val source = File(logsDirectory, "$baseFileName.$index")
            val target = File(logsDirectory, "$baseFileName.${index + 1}")
            if (source.exists()) {
                source.renameTo(target)
            }
        }

        val active = File(logsDirectory, baseFileName)
        if (active.exists()) {
            active.renameTo(File(logsDirectory, "$baseFileName.1"))
        }
    }

    companion object {
        const val DEFAULT_FILE_NAME = "app_diagnostics.log"
        const val DEFAULT_MAX_FILE_SIZE_BYTES = 1_048_576L
        const val DEFAULT_MAX_FILE_COUNT = 3
        private const val DEFAULT_TAG = "App"
    }
}
