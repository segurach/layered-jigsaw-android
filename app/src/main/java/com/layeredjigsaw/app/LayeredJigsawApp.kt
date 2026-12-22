package com.layeredjigsaw.app

import android.app.Application
import com.layeredjigsaw.app.core.logging.FileLoggingTree
import com.layeredjigsaw.app.core.logging.LogFileStore
import java.io.File
import timber.log.Timber

class LayeredJigsawApp : Application() {

    var logFileStore: LogFileStore? = null
        private set

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.ENABLE_DIAGNOSTICS) {
            val store = LogFileStore(logsDirectory = File(filesDir, LOGS_DIRECTORY_NAME))
            logFileStore = store
            Timber.plant(FileLoggingTree(store))
            Timber.i("LayeredJigsaw initialized (env=%s, version=%s)", BuildConfig.BUILD_ENV, BuildConfig.VERSION_NAME)
        }
    }

    companion object {
        private const val LOGS_DIRECTORY_NAME = "logs"
    }
}
