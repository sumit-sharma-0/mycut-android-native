package com.mycut.nativeeditor

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class VideoMetadata(
    val displayName: String,
    val durationMs: Long,
    val width: Int,
    val height: Int
)

suspend fun readVideoMetadata(context: Context, uri: Uri): VideoMetadata =
    withContext(Dispatchers.IO) {
        var displayName = "Clip"
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) {
                    displayName = cursor.getString(idx)?.substringBeforeLast('.') ?: displayName
                }
            }
        }

        val retriever = MediaMetadataRetriever()
        var durationMs = 5000L
        var width = 1080
        var height = 1920
        try {
            retriever.setDataSource(context, uri)
            durationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(500L) ?: 5000L

            val rawW = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 1080
            val rawH = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 1920
            val rotation = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull() ?: 0

            if (rotation == 90 || rotation == 270) {
                width = rawH
                height = rawW
            } else {
                width = rawW
                height = rawH
            }
        } catch (_: Exception) {
            // Fallback defaults already set
        } finally {
            runCatching { retriever.release() }
        }

        VideoMetadata(
            displayName = displayName,
            durationMs = durationMs,
            width = width.coerceAtLeast(2),
            height = height.coerceAtLeast(2)
        )
    }
