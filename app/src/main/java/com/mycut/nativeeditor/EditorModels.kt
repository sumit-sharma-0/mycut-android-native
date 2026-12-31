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

enum class EffectKind(val id: String, val label: String, val shaderMode: Int) {
    NONE("none", "None", 0),
    GLITCH("glitch", "Glitch RGB", 1),
    LEAK("leak", "Light Leak", 2),
    SHAKE("shake", "Camera Shake", 3),
    VIGNETTE_PULSE("vignette-pulse", "Vignette Pulse", 4),
    GLOW("glow", "Dream Glow", 5),
    GRAIN("grain", "Film Grain", 6);

    companion object {
        fun fromKindString(raw: String?): EffectKind {
            val lower = raw?.lowercase()?.trim() ?: return NONE
            return entries.firstOrNull { it.id == lower } ?: when {
                "grain" in lower -> GRAIN
                "glow" in lower -> GLOW
                "shake" in lower -> SHAKE
                "glitch" in lower -> GLITCH
                "leak" in lower -> LEAK
                "vignette" in lower || "pulse" in lower -> VIGNETTE_PULSE
                else -> NONE
            }
        }
    }
}

enum class AspectRatioPreset(val label: String, val ratio: Float?) {
    ORIGINAL("Original", null),
    PORTRAIT_9_16("9:16", 9f / 16f),
    LANDSCAPE_16_9("16:9", 16f / 9f),
    SQUARE_1_1("1:1", 1f),
    SOCIAL_4_5("4:5", 4f / 5f)
}

enum class BackgroundMode(val label: String, val shaderMode: Int, val colorHex: Long) {
    BLACK("Black", 0, 0xFF000000),
    SLATE("Slate", 1, 0xFF141824),
    TEAL_GLOW("Teal Glow", 2, 0xFF042B28),
    WARM_DUSK("Warm Dusk", 3, 0xFF2B1610),
    DIM_BLUR("Soft Dim", 4, 0xFF1B1B24)
}

enum class TransitionStyle(val label: String, val shaderMode: Int) {
    NONE("None", 0),
    FADE_IN("Fade In", 1),
    FLASH_IN("Flash", 2),
    ZOOM_IN("Zoom Pop", 3)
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
}

data class ClipEffectSpec(
    val id: String = "none",
    val name: String = "None",
    val kind: EffectKind = EffectKind.NONE,
    val intensity: Float = 0.75f
) {
    val isActive: Boolean get() = kind != EffectKind.NONE && intensity > 0.01f
}

/**
 * Full Adjust + Colour grading parameters (-100f..100f, 0f = neutral).
 */
data class ColorAdjustments(
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val brilliance: Float = 0f,
    val sharpen: Float = 0f,
    val clarity: Float = 0f,
    val hue: Float = 0f,
    val exposure: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val temperature: Float = 0f,
    val tint: Float = 0f,
    val vignette: Float = 0f,
    val fade: Float = 0f
) {
    val isDefault: Boolean
        get() = brightness == 0f && contrast == 0f && saturation == 0f &&
            brilliance == 0f && sharpen == 0f && clarity == 0f && hue == 0f &&
            exposure == 0f && highlights == 0f && shadows == 0f &&
            temperature == 0f && tint == 0f && vignette == 0f && fade == 0f
}

data class CropConfig(
    val zoom: Float = 1.0f,
    val panX: Float = 0.0f,
    val panY: Float = 0.0f
) {
    val isDefault: Boolean
        get() = zoom <= 1.01f && kotlin.math.abs(panX) < 0.005f && kotlin.math.abs(panY) < 0.005f
}

data class ActiveGradeSpec(
    val filter: ClipFilter = ClipFilter.None,
    val filterIntensity: Float = 1.0f,
    val effect: ClipEffectSpec = ClipEffectSpec(),
    val adjustments: ColorAdjustments = ColorAdjustments(),
    val crop: CropConfig = CropConfig(),
    val flipHorizontal: Boolean = false,
    val background: BackgroundMode = BackgroundMode.BLACK,
    val transitionStyle: TransitionStyle = TransitionStyle.NONE,
    val transitionDurationMs: Long = 500L
)

data class VideoClip(
    val id: String = UUID.randomUUID().toString(),
    val uri: Uri,
    val name: String,
    val sourceDurationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = sourceDurationMs,
    val speed: Float = 1.0f,
    val rotationDegrees: Int = 0,
    val flipHorizontal: Boolean = false,
    val muted: Boolean = false,
    val volume: Float = 1.0f,
    val width: Int = 1080,
    val height: Int = 1920,
    val filter: ClipFilter = ClipFilter.None,
    val filterIntensity: Float = 1.0f,
    val effect: ClipEffectSpec = ClipEffectSpec(),
    val adjustments: ColorAdjustments = ColorAdjustments(),
    val crop: CropConfig = CropConfig(),
    val background: BackgroundMode = BackgroundMode.BLACK,
    val transitionStyle: TransitionStyle = TransitionStyle.NONE,
    val transitionDurationMs: Long = 500L,
    val keyframesMs: List<Long> = emptyList()
) {
    val safeSpeed: Float get() = speed.coerceIn(0.25f, 4.0f)
    val trimmedSourceDurationMs: Long get() = (trimEndMs - trimStartMs).coerceAtLeast(100L)
    val timelineDurationMs: Long get() = (trimmedSourceDurationMs / safeSpeed).toLong().coerceAtLeast(100L)

    val activeGradeSpec: ActiveGradeSpec
        get() = ActiveGradeSpec(
            filter = filter,
            filterIntensity = filterIntensity.coerceIn(0f, 1f),
            effect = effect,
            adjustments = adjustments,
            crop = crop,
            flipHorizontal = flipHorizontal,
            background = background,
            transitionStyle = transitionStyle,
            transitionDurationMs = transitionDurationMs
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

data class StickerTrackClip(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val svgPath: String? = null,
    val emoji: String = "⭐",
    val startMs: Long,
    val endMs: Long,
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.3f,
    val scale: Float = 0.24f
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

data class ProjectSnapshot(
    val clips: List<VideoClip>,
    val audioClips: List<AudioTrackClip>,
    val textClips: List<TextTrackClip>,
    val stickerClips: List<StickerTrackClip>,
    val overlayClips: List<OverlayTrackClip>,
    val captionClips: List<CaptionTrackClip>,
    val aspectRatio: AspectRatioPreset,
    val selectedClipId: String?
)

enum class StoreKind(val id: String, val label: String, val defaultEndpoint: String) {
    FILTERS(
        id = "filters",
        label = "Filters",
        defaultEndpoint = "https://raw.githubusercontent.com/sumit-sharma-0/mycut-lut-library-/main/filters/catalog.json"
    ),
    EFFECTS(
        id = "effects",
        label = "Effects",
        defaultEndpoint = "https://raw.githubusercontent.com/sumit-sharma-0/mycut-lut-library-/main/effects/catalog.json"
    ),
    STICKERS(
        id = "stickers",
        label = "Stickers",
        defaultEndpoint = "https://raw.githubusercontent.com/sumit-sharma-0/mycut-lut-library-/main/stickers/catalog.json"
    ),
    AUDIO(
        id = "audio",
        label = "Audio",
        defaultEndpoint = "https://raw.githubusercontent.com/sumit-sharma-0/mycut-lut-library-/main/audio/catalog.json"
    )
}

enum class BottomTool(val label: String) {
    NONE("Timeline"),
    EDIT("Edit"),
    AUDIO("Audio"),
    TEXT("Text"),
    STICKERS("Stickers"),
    EFFECTS("Effects"),
    ASPECT_RATIO("Aspect ratio"),
    FILTERS("Filters"),
    ADJUST("Adjust"),
    CROP("Crop"),
    ENHANCE("Enhance"),
    COLOUR("Colour"),
    OVERLAY("Overlay"),
    TRANSITION("Transition"),
    KEYFRAMES("Keyframes"),
    CAPTIONS("Captions"),
    BACKGROUND("Background"),
    SMART("Smart"),
    LAYOUT("Layout")
}

data class ClipLookupResult(
    val clipIndex: Int,
    val clip: VideoClip,
    val offsetInClipTimelineMs: Long,
    val offsetInTrimmedSourceMs: Long,
    val absoluteSourceMs: Long
)

object TimelineMath {
    fun totalDurationMs(clips: List<VideoClip>): Long = clips.sumOf { it.timelineDurationMs }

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
    return "%d:%02d.%d".format(minutes, seconds, tenths)
}
