package com.mycut.nativeeditor

import android.net.Uri
import java.util.UUID

data class VideoClip(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri,
    val name: String,
    val sourceDurationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = sourceDurationMs,
    val speed: Float = 1.0f,
    val width: Int = 1080,
    val height: Int = 1920
) {
    val safeSpeed: Float
        get() = speed.coerceIn(0.25f, 4.0f)

    val trimmedSourceDurationMs: Long
        get() = (trimEndMs - trimStartMs).coerceAtLeast(100L)

    val timelineDurationMs: Long
        get() = (trimmedSourceDurationMs / safeSpeed).toLong().coerceAtLeast(100L)
}

enum class EditorToolPanel {
    NONE,
    TRIM,
    SPEED
}

data class ClipLookupResult(
    val clipIndex: Int,
    val clip: VideoClip,
    val offsetInClipTimelineMs: Long,
    val offsetInTrimmedSourceMs: Long,
    val absoluteSourceMs: Long
)

object TimelineMath {
    fun totalDurationMs(clips: List<VideoClip>): Long {
        return clips.sumOf { it.timelineDurationMs }
    }

    fun clipStartTimelineMs(clips: List<VideoClip>, targetIndex: Int): Long {
        if (targetIndex <= 0) return 0L
        return clips.take(targetIndex.coerceAtMost(clips.size)).sumOf { it.timelineDurationMs }
    }

    fun findClipAtGlobalMs(clips: List<VideoClip>, globalMs: Long): ClipLookupResult? {
        if (clips.isEmpty()) return null
        val total = totalDurationMs(clips)
        val clamped = globalMs.coerceIn(0L, total)
        var cursor = 0L
        for (i in clips.indices) {
            val clip = clips[i]
            val end = cursor + clip.timelineDurationMs
            if (clamped < end || i == clips.lastIndex) {
                val offsetTimeline = (clamped - cursor).coerceIn(0L, clip.timelineDurationMs)
                val offsetTrimmedSource = (offsetTimeline * clip.safeSpeed).toLong()
                    .coerceIn(0L, clip.trimmedSourceDurationMs)
                val absSource = (clip.trimStartMs + offsetTrimmedSource)
                    .coerceIn(clip.trimStartMs, clip.trimEndMs)
                return ClipLookupResult(
                    clipIndex = i,
                    clip = clip,
                    offsetInClipTimelineMs = offsetTimeline,
                    offsetInTrimmedSourceMs = offsetTrimmedSource,
                    absoluteSourceMs = absSource
                )
            }
            cursor = end
        }
        return null
    }

    fun toGlobalTimelineMs(
        clips: List<VideoClip>,
        clipIndex: Int,
        positionInTrimmedSourceMs: Long
    ): Long {
        if (clips.isEmpty() || clipIndex !in clips.indices) return 0L
        val clip = clips[clipIndex]
        val start = clipStartTimelineMs(clips, clipIndex)
        val offsetTimeline = (positionInTrimmedSourceMs.coerceAtLeast(0L) / clip.safeSpeed)
            .toLong()
            .coerceIn(0L, clip.timelineDurationMs)
        return start + offsetTimeline
    }
}

fun formatTimeMs(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalSeconds = safeMs / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    val tenths = (safeMs % 1000L) / 100L
    return "%02d:%02d.%d".format(minutes, seconds, tenths)
}
