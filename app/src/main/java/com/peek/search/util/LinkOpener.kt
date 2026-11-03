package com.peek.search.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/** Hands URLs to an external browser — the whole point of Peek. */
object LinkOpener {

    fun openExternal(context: Context, url: String, onResult: (Boolean) -> Unit = {}) {
        val uri = Uri.parse(url) ?: return onResult(false)
        val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
            onResult(true)
        } catch (_: ActivityNotFoundException) {
            try {
                val chooser = Intent.createChooser(intent, "Open link with")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
                onResult(true)
            } catch (_: Exception) {
                onResult(false)
            }
        } catch (_: Exception) {
            onResult(false)
        }
    }
}
