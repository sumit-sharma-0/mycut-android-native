package com.mycut.nativeeditor

import android.net.Uri
import java.util.UUID

enum class BasicFilterPreset(val label: String, val shaderMode: Int) {
    NONE("None", 0),
    NORMAL("Normal", 1),
    VIVID("Vivid", 2),
    WARM("Warm", 3),
    COOL("Cool", 4),
    BW("B&W", 5),
    VINTAGE("Vintage", 6),
    DRAMA("Drama", 7)
}

enum class AspectRatioPreset(val label: String, val ratio: Float?) {
    ORIGINAL("Original", null),
    PORTRAIT_9_16("9:16", 9f / 16f),
    LANDSCAPE_16_9("16:9", 16f / 9f),
    SQUARE_1_1("1:1", 1f),
    SOCIAL_4_5("4:5", 4f / 5f)
}

sealed interface ClipFilter {
    data object None : ClipFilter
    data class Basic(val preset: BasicFilterPreset) : ClipFilter
    data class CubeLut(val id: String, val name: String, val localPath: String) : ClipFilter

    val displayName: String
        get() = when (this) {
            None -> "None"
            is Basic -> preset.label
            is CubeLut -> name
        }

    val isActive: Boolean
        get() = when (this) {
            None -> false
            is Basic -> preset != BasicFilterPreset.NONE
            is CubeLut -> localPath.isNotBlank()
        }

    val stableKey: String
        get() = when (this) {
            None -> "none"
            is Basic -> "basic:${preset.name}"
            is CubeLut -> "lut:$id"
        }
}

/**
 * 7 Customize color & detail adjustments in range -100f..100f (0f = neutral).
 */
data class ColorAdjustments(
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val brilliance: Float = 0f,
    val sharpen: Float = 0f,
    val clarity: Float = 0f,
    val hue: Float = 0f
) {
    val isDefault: Boolean
        get() = brightness == 0f &&
            contrast == 0f &&
            saturation == 0f &&
            brilliance == 0f &&
            sharpen == 0f &&
            clarity == 0f &&
            hue == 0f
}

data class CropConfig(
    val zoom: Float = 1.0f,   // 1.0f .. 2.5f
    val panX: Float = 0.0f,   // -0.5f .. 0.5f
    val panY: Float = 0.0f    // -0.5f .. 0.5f
) {
    val isDefault: Boolean
        get() = zoom <= 1.01f && kotlin.math.abs(panX) < 0.005f && kotlin.math.abs(panY) < 0.005f
}

data class ActiveGradeSpec(
    val filter: ClipFilter = ClipFilter.None,
    val filterIntensity: Float = 1.0f,
    val adjustments: ColorAdjustments = ColorAdjustments(),
    val crop: CropConfig = CropConfig()
)

data class VideoClip(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri,
    val name: String,
    val sourceDurationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = sourceDurationMs,
    val speed: Float = 1.0f,
    val width: Int = 1080,
    val height: Int = 1920,
    val filter: ClipFilter = ClipFilter.None,
    val filterIntensity: Float = 1.0f,
    val adjustments: ColorAdjustments = ColorAdjustments(),
    val crop: CropConfig = CropConfig()
) {
    val safeSpeed: Float
        get() = speed.coerceIn(0.25f, 4.0f)

    val trimmedSourceDurationMs: Long
        get() = (trimEndMs - trimStartMs).coerceAtLeast(100L)

    val timelineDurationMs: Long
        get() = (trimmedSourceDurationMs / safeSpeed).toLong().coerceAtLeast(100L)

    val activeGradeSpec: ActiveGradeSpec
        get() = ActiveGradeSpec(
            filter = filter,
            filterIntensity = filterIntensity.coerceIn(0f, 1f),
            adjustments = adjustments,
            crop = crop
        )
}

data class AudioTrackClip(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri,
    val name: String,
    val durationMs: Long,
    val startTimelineMs: Long = 0L,
    val volume: Float = 1.0f
)

data class TextTrackClip(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val colorArgb: Int = 0xFFFFFFFF.toInt(),
    val fontSizeSp: Float = 24f,
    val yFraction: Float = 0.5f
)

data class OverlayTrackClip(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri,
    val name: String,
    val isVideo: Boolean,
    val startMs: Long,
    val endMs: Long,
    val scale: Float = 0.35f,
    val xFraction: Float = 0.72f,
    val yFraction: Float = 0.22f
)

data class CaptionTrackClip(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val startMs: Long,
    val endMs: Long
)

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
