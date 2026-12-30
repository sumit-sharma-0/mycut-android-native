package com.mycut.nativeeditor

import android.content.Context
import android.os.Environment
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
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
        onCompleted: (File) -> Unit,
        onError: (String) -> Unit
    ): Transformer {
        val exportDir = File(
            context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir,
            "MyCutNative"
        ).apply { mkdirs() }
        val outputFile = File(exportDir, "MyCutNative_${System.currentTimeMillis()}.mp4")

        val (targetWidth, targetHeight) = computeTargetResolution(clips.first())

        val editedItems = clips.map { clip ->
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

            if (clip.filter.isActive && clip.filterIntensity > 0.005f) {
                val frozenFilter = clip.activeFilterSpec
                videoEffects += FilterGlEffect(filterProvider = { frozenFilter })
            }

            videoEffects += Presentation.createForWidthAndHeight(
                targetWidth,
                targetHeight,
                Presentation.LAYOUT_SCALE_TO_FIT
            )

            EditedMediaItem.Builder(mediaItem)
                .setEffects(Effects(audioProcessors, videoEffects))
                .build()
        }

        val sequence = EditedMediaItemSequence(editedItems)
        val composition = Composition.Builder(listOf(sequence)).build()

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

    private fun computeTargetResolution(firstClip: VideoClip): Pair<Int, Int> {
        val w = firstClip.width.coerceAtLeast(2).toFloat()
        val h = firstClip.height.coerceAtLeast(2).toFloat()
        val maxSide = 1280f
        val scale = if (maxOf(w, h) > maxSide) maxSide / maxOf(w, h) else 1f
        val evenW = ((w * scale) / 2f).roundToInt().coerceAtLeast(1) * 2
        val evenH = ((h * scale) / 2f).roundToInt().coerceAtLeast(1) * 2
        return evenW to evenH
    }
}
