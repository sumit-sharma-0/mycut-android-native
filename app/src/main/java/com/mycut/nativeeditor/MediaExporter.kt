package com.mycut.nativeeditor

import android.content.Context
import android.graphics.Bitmap
import android.os.Environment
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

object MediaExporter {

    @OptIn(UnstableApi::class)
    fun exportSequence(
        context: Context,
        clips: List<VideoClip>,
        aspectRatio: AspectRatioPreset,
        audioClips: List<AudioTrackClip>,
        textClips: List<TextTrackClip>,
        stickerClips: List<StickerTrackClip>,
        captionClips: List<CaptionTrackClip>,
        overlayClips: List<OverlayTrackClip>,
        overlayBitmaps: Map<String, Bitmap>,
        stickerBitmaps: Map<String, Bitmap>,
        onCompleted: (File) -> Unit,
        onError: (String) -> Unit
    ): Transformer {
        val exportDir = File(
            context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir,
            "MyCutNative"
        ).apply { mkdirs() }
        val outputFile = File(exportDir, "MyCutNative_${System.currentTimeMillis()}.mp4")

        val (targetWidth, targetHeight) = computeTargetResolution(clips.first(), aspectRatio)
        val hasAnyOverlays = textClips.isNotEmpty() ||
            captionClips.isNotEmpty() ||
            overlayClips.isNotEmpty() ||
            stickerClips.isNotEmpty()

        val layoutMode = if (aspectRatio == AspectRatioPreset.ORIGINAL) {
            Presentation.LAYOUT_SCALE_TO_FIT
        } else {
            Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
        }

        var cursorTimelineMs = 0L
        val editedItems = clips.map { clip ->
            val clipStartGlobalMs = cursorTimelineMs
            cursorTimelineMs += clip.timelineDurationMs

            val safeStart = clip.trimStartMs.coerceAtLeast(0L)
            val safeEnd = clip.trimEndMs.coerceAtLeast(safeStart + 100L)

            val mediaItem = MediaItem.Builder()
                .setUri(clip.uri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(safeStart)
                        .setEndPositionMs(safeEnd)
                        .build()
                )
                .build()

            val audioProcessors = mutableListOf<AudioProcessor>()
            val videoEffects = mutableListOf<Effect>()

            val speed = clip.safeSpeed
            if (abs(speed - 1.0f) > 0.02f) {
                val speedProvider = object : SpeedProvider {
                    override fun getSpeed(timeUs: Long): Float = speed
                    override fun getNextSpeedChangeTimeUs(timeUs: Long): Long = C.TIME_UNSET
                }
                val speedPair = Effects.createExperimentalSpeedChangingEffect(speedProvider)
                audioProcessors += speedPair.first
                videoEffects += speedPair.second
            }

            val rot = ((clip.rotationDegrees % 360) + 360) % 360
            if (rot != 0) {
                videoEffects += ScaleAndRotateTransformation.Builder()
                    .setRotationDegrees(rot.toFloat())
                    .build()
            }

            val grade = clip.activeGradeSpec
            if (grade.filter.isActive ||
                grade.effect.isActive ||
                !grade.adjustments.isDefault ||
                !grade.crop.isDefault ||
                grade.flipHorizontal ||
                grade.transitionStyle != TransitionStyle.NONE
            ) {
                videoEffects += VideoGradeGlEffect(gradeProvider = { grade })
            }

            videoEffects += Presentation.createForWidthAndHeight(
                targetWidth,
                targetHeight,
                layoutMode
            )

            if (hasAnyOverlays) {
                videoEffects += OverlayEffect(
                    listOf(
                        TimelineBitmapOverlay(
                            width = targetWidth,
                            height = targetHeight,
                            clipStartGlobalMs = clipStartGlobalMs,
                            textClips = textClips,
                            captionClips = captionClips,
                            stickerClips = stickerClips,
                            overlayClips = overlayClips,
                            overlayBitmaps = overlayBitmaps,
                            stickerBitmaps = stickerBitmaps
                        )
                    )
                )
            }

            EditedMediaItem.Builder(mediaItem)
                .setRemoveAudio(clip.muted)
                .setEffects(Effects(audioProcessors, videoEffects))
                .build()
        }

        val sequences = mutableListOf(EditedMediaItemSequence(editedItems))

        if (audioClips.isNotEmpty()) {
            val totalMs = cursorTimelineMs.coerceAtLeast(500L)
            val audioEditedItems = audioClips.map { audio ->
                val clipEnd = audio.durationMs.coerceAtMost(totalMs).coerceAtLeast(200L)
                val audioItem = MediaItem.Builder()
                    .setUri(audio.uri)
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(0L)
                            .setEndPositionMs(clipEnd)
                            .build()
                    )
                    .build()
                EditedMediaItem.Builder(audioItem)
                    .setRemoveVideo(true)
                    .build()
            }
            sequences += EditedMediaItemSequence(audioEditedItems)
        }

        val composition = Composition.Builder(sequences).build()

        val transformer = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    onCompleted(outputFile)
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    outputFile.delete()
                    onError(exportException.localizedMessage ?: exportException.errorCodeName)
                }
            })
            .build()

        transformer.start(composition, outputFile.absolutePath)
        return transformer
    }

    private fun computeTargetResolution(
        firstClip: VideoClip,
        aspectRatio: AspectRatioPreset
    ): Pair<Int, Int> {
        val ratio = aspectRatio.ratio
            ?: (firstClip.width.coerceAtLeast(2).toFloat() / firstClip.height.coerceAtLeast(2).toFloat())
        val shortSide = 720f
        val rawW = if (ratio >= 1f) shortSide * ratio else shortSide
        val rawH = if (ratio >= 1f) shortSide else shortSide / ratio
        val evenW = (rawW / 2f).roundToInt().coerceAtLeast(1) * 2
        val evenH = (rawH / 2f).roundToInt().coerceAtLeast(1) * 2
        return evenW to evenH
    }
}
