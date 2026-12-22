package com.layeredjigsaw.app.core.logging

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.layeredjigsaw.app.R
import java.io.File

object DiagnosticShareHelper {
    fun shareLogFile(context: Context, logFile: File) {
        if (!logFile.exists()) return
        val authority = "${context.packageName}.fileprovider"
        val contentUri = FileProvider.getUriForFile(context, authority, logFile)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.diagnostic_title))
            putExtra(Intent.EXTRA_STREAM, contentUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, context.getString(R.string.diagnostic_share))
        context.startActivity(chooser)
    }
}
