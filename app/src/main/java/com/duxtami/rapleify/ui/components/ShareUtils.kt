package com.duxtami.rapleify.ui.components

import android.content.Context
import android.content.Intent

/**
 * Opens the native Android Share Sheet with a plain-text diagnostic or read-back log.
 */
fun shareLogText(context: Context, subject: String, body: String) {
    if (body.isBlank()) return
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    val chooser = Intent.createChooser(sendIntent, "Share Rapleify log").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(chooser) }
}
