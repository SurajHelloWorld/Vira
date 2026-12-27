package dev.vira.app.utils

import android.content.Intent
import android.net.Uri
import android.os.Build

object ShareIntentParser {

    /**
     * Extracts unique content/file URIs from ACTION_SEND and ACTION_SEND_MULTIPLE intents.
     * Supports EXTRA_STREAM (Uri, ArrayList<Uri>, or String), ClipData, and intent.data
     * across Android 10–17 and quirky OEM file manager / messenger implementations.
     */
    fun extractUris(intent: Intent?): List<Uri> {
        if (intent == null) return emptyList()
        val action = intent.action ?: return emptyList()
        if (action != Intent.ACTION_SEND && action != Intent.ACTION_SEND_MULTIPLE) {
            return emptyList()
        }

        val collected = LinkedHashSet<Uri>()

        // 1. EXTRA_STREAM as a single Uri (handle even if a buggy sender used ACTION_SEND_MULTIPLE)
        val singleStream = readSingleStreamUri(intent)
        if (singleStream != null && isAllowedScheme(singleStream)) {
            collected.add(singleStream)
        }

        // 2. EXTRA_STREAM as an ArrayList<Uri> (handle even if a buggy sender used ACTION_SEND)
        readStreamUriList(intent).forEach { uri ->
            if (isAllowedScheme(uri)) {
                collected.add(uri)
            }
        }

        // 3. ClipData URIs (preferred modern Android share mechanism)
        val clipData = intent.clipData
        if (clipData != null) {
            for (i in 0 until clipData.itemCount) {
                val item = clipData.getItemAt(i) ?: continue
                val uri = item.uri
                if (uri != null && isAllowedScheme(uri)) {
                    collected.add(uri)
                }
            }
        }

        // 4. Fallback to intent.data if it points directly to a content:// or file:// URI
        val dataUri = intent.data
        if (dataUri != null && isAllowedScheme(dataUri)) {
            collected.add(dataUri)
        }

        return collected.toList()
    }

    private fun readSingleStreamUri(intent: Intent): Uri? {
        val parcelableUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java) }.getOrNull()
        } else {
            @Suppress("DEPRECATION")
            runCatching { intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM) }.getOrNull()
        }
        if (parcelableUri != null) return parcelableUri

        val rawString = runCatching { intent.getStringExtra(Intent.EXTRA_STREAM) }.getOrNull()
        return rawString?.trim()?.takeIf { it.isNotEmpty() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
    }

    private fun readStreamUriList(intent: Intent): List<Uri> {
        val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java) }.getOrNull()
        } else {
            @Suppress("DEPRECATION")
            runCatching { intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM) }.getOrNull()
        }
        if (!list.isNullOrEmpty()) return list.filterNotNull()

        val stringList = runCatching { intent.getStringArrayListExtra(Intent.EXTRA_STREAM) }.getOrNull()
        if (!stringList.isNullOrEmpty()) {
            return stringList.mapNotNull { raw ->
                raw?.trim()?.takeIf { it.isNotEmpty() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
            }
        }
        return emptyList()
    }

    private fun isAllowedScheme(uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase() ?: return false
        return scheme == "content" || scheme == "file"
    }
}
