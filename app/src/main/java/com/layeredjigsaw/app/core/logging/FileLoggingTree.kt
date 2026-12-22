package com.layeredjigsaw.app.core.logging

import android.util.Log
import timber.log.Timber

class FileLoggingTree(
    private val logFileStore: LogFileStore
) : Timber.DebugTree() {

    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        super.log(priority, tag, message, t)
        val levelLabel = when (priority) {
            Log.VERBOSE -> "V"
            Log.DEBUG -> "D"
            Log.INFO -> "I"
            Log.WARN -> "W"
            Log.ERROR -> "E"
            Log.ASSERT -> "A"
            else -> "I"
        }
        val fullMessage = if (t != null) {
            "$message | ${t::class.java.simpleName}: ${t.message.orEmpty()}"
        } else {
            message
        }
        logFileStore.appendLine(level = levelLabel, tag = tag, message = fullMessage)
    }
}
