package com.mycut.nativeeditor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.graphics.drawable.toBitmap
import coil.ImageLoader
import coil.decode.SvgDecoder
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class VideoMetadata(
    val displayName: String,
    val durationMs: Long,
    val width: Int,
    val height: Int
)

suspend fun readVideoMetadata(context: Context, uri: Uri): VideoMetadata =
    withContext(Dispatchers.IO) {
        val displayName = readDisplayName(context, uri, "Clip")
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

suspend fun readAudioMetadata(context: Context, uri: Uri): Pair<String, Long> =
    withContext(Dispatchers.IO) {
        val name = readDisplayName(context, uri, "Audio")
        val retriever = MediaMetadataRetriever()
        val duration = try {
            retriever.setDataSource(context, uri)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(500L) ?: 5000L
        } catch (_: Exception) {
            5000L
        } finally {
            runCatching { retriever.release() }
        }
        name to duration
    }

suspend fun extractVideoThumbnail(context: Context, uri: Uri, timeMs: Long = 200L): Bitmap? =
    withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val raw = retriever.getFrameAtTime(timeMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: return@withContext null
            val targetH = 96
            val targetW = ((raw.width.toFloat() / raw.height.coerceAtLeast(1)) * targetH)
                .toInt()
                .coerceIn(64, 200)
            val scaled = Bitmap.createScaledBitmap(raw, targetW, targetH, true)
            if (scaled !== raw) raw.recycle()
            scaled
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

suspend fun decodeOverlayBitmap(context: Context, uri: Uri, isVideo: Boolean): Bitmap? =
    withContext(Dispatchers.IO) {
        if (isVideo) {
            extractVideoThumbnail(context, uri, 0L)
        } else {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                    BitmapFactory.decodeStream(stream, null, opts)
                }
            }.getOrNull()
        }
    }

suspend fun decodeSvgToBitmap(context: Context, filePath: String): Bitmap? =
    withContext(Dispatchers.IO) {
        runCatching {
            val loader = ImageLoader.Builder(context)
                .components { add(SvgDecoder.Factory()) }
                .build()
            val req = ImageRequest.Builder(context)
                .data(File(filePath))
                .size(256)
                .allowHardware(false)
                .build()
            val result = loader.execute(req)
            if (result is SuccessResult) result.drawable.toBitmap(256, 256) else null
        }.getOrNull()
    }

fun readDisplayName(context: Context, uri: Uri, fallback: String): String {
    var displayName = fallback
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
    return displayName
}
