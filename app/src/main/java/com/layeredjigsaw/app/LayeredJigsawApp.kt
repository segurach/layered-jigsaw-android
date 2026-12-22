package com.layeredjigsaw.app

import android.app.Application
import com.layeredjigsaw.app.core.di.AppContainer
import com.layeredjigsaw.app.core.logging.FileLoggingTree
import com.layeredjigsaw.app.core.logging.LogFileStore
import java.io.File
import timber.log.Timber

class LayeredJigsawApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        val store = if (BuildConfig.ENABLE_DIAGNOSTICS) {
            LogFileStore(logsDirectory = File(filesDir, LOGS_DIRECTORY_NAME)).also {
                Timber.plant(FileLoggingTree(it))
                Timber.i(
                    "LayeredJigsaw initialized (env=%s, version=%s)",
                    BuildConfig.BUILD_ENV,
                    BuildConfig.VERSION_NAME
                )
            }
        } else {
            null
        }
        container = AppContainer(applicationContext = this, logFileStore = store)
    }

    companion object {
        private const val LOGS_DIRECTORY_NAME = "logs"
    }
}
