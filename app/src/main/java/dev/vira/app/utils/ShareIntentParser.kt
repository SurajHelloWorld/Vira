package dev.vira.app.utils

import android.content.Intent
import android.net.Uri
import android.os.Build

object ShareIntentParser {

    /**
     * Extracts unique content/file URIs from ACTION_SEND and ACTION_SEND_MULTIPLE intents,
     * supporting both EXTRA_STREAM and ClipData across all Android versions (API 29-36+).
     */
    fun extractUris(intent: Intent?): List<Uri> {
        if (intent == null) return emptyList()
        val action = intent.action ?: return emptyList()
        if (action != Intent.ACTION_SEND && action != Intent.ACTION_SEND_MULTIPLE) {
            return emptyList()
        }

        val collected = LinkedHashSet<Uri>()

        if (action == Intent.ACTION_SEND) {
            val streamUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
            }
            if (streamUri != null && isAllowedScheme(streamUri)) {
                collected.add(streamUri)
            }
        } else {
            val streamList = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
            }
            streamList?.forEach { uri ->
                if (uri != null && isAllowedScheme(uri)) {
                    collected.add(uri)
                }
            }
        }

        val clipData = intent.clipData
        if (clipData != null) {
            for (i in 0 until clipData.itemCount) {
                val uri = clipData.getItemAt(i)?.uri
                if (uri != null && isAllowedScheme(uri)) {
                    collected.add(uri)
                }
            }
        }

        return collected.toList()
    }

    private fun isAllowedScheme(uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase() ?: return false
        return scheme == "content" || scheme == "file"
    }
}
