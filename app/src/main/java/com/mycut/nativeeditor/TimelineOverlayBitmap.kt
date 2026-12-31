package com.mycut.nativeeditor

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay

/**
 * Media3 [BitmapOverlay] rendering Text, Captions, Image Overlays, and Stickers onto exported MP4 frames.
 */
@OptIn(UnstableApi::class)
class TimelineBitmapOverlay(
    private val width: Int,
    private val height: Int,
    private val clipStartGlobalMs: Long,
    private val textClips: List<TextTrackClip>,
    private val captionClips: List<CaptionTrackClip>,
    private val stickerClips: List<StickerTrackClip>,
    overlayClips: List<OverlayTrackClip>,
    overlayBitmaps: Map<String, Bitmap>,
    stickerBitmaps: Map<String, Bitmap>
) : BitmapOverlay() {

    private val reusableBitmap: Bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(reusableBitmap)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val captionBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(185, 10, 12, 18)
    }
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private val resolvedOverlays = overlayClips.mapNotNull { clip ->
        overlayBitmaps[clip.id]?.let { bmp -> clip to bmp }
    }
    private val resolvedStickers = stickerClips.map { clip ->
        clip to stickerBitmaps[clip.id]
    }

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        val timeMs = (presentationTimeUs / 1000L) + clipStartGlobalMs
        reusableBitmap.eraseColor(Color.TRANSPARENT)

        val scaleFactor = width / 360f

        // 1. Photo / Video-thumb overlays
        resolvedOverlays.forEach { (clip, bmp) ->
            if (timeMs in clip.startMs..clip.endMs) {
                val targetW = width * clip.scale.coerceIn(0.15f, 0.85f)
                val targetH = targetW * (bmp.height.toFloat() / bmp.width.coerceAtLeast(1))
                val cx = width * clip.xFraction.coerceIn(0.1f, 0.9f)
                val cy = height * clip.yFraction.coerceIn(0.1f, 0.9f)
                val dst = RectF(cx - targetW / 2f, cy - targetH / 2f, cx + targetW / 2f, cy + targetH / 2f)
                canvas.drawBitmap(bmp, null, dst, bitmapPaint)
            }
        }

        // 2. Stickers (SVG bitmap if rasterized, else emoji text fallback)
        resolvedStickers.forEach { (st, bmp) ->
            if (timeMs in st.startMs..st.endMs) {
                val cx = width * st.xFraction.coerceIn(0.1f, 0.9f)
                val cy = height * st.yFraction.coerceIn(0.1f, 0.9f)
                if (bmp != null) {
                    val targetW = width * st.scale.coerceIn(0.12f, 0.6f)
                    val targetH = targetW * (bmp.height.toFloat() / bmp.width.coerceAtLeast(1))
                    val dst = RectF(cx - targetW / 2f, cy - targetH / 2f, cx + targetW / 2f, cy + targetH / 2f)
                    canvas.drawBitmap(bmp, null, dst, bitmapPaint)
                } else {
                    textPaint.color = Color.WHITE
                    textPaint.textSize = 42f * scaleFactor
                    textPaint.clearShadowLayer()
                    canvas.drawText(st.emoji, cx, cy, textPaint)
                }
            }
        }

        // 3. Text track overlays
        textClips.forEach { item ->
            if (timeMs in item.startMs..item.endMs && item.text.isNotBlank()) {
                textPaint.color = item.colorArgb
                textPaint.textSize = item.fontSizeSp * scaleFactor
                textPaint.setShadowLayer(4f * scaleFactor, 0f, 2f * scaleFactor, Color.BLACK)
                val yPos = height * item.yFraction.coerceIn(0.1f, 0.9f)
                canvas.drawText(item.text, width / 2f, yPos, textPaint)
            }
        }

        // 4. Caption / Subtitles at bottom
        captionClips.firstOrNull { timeMs in it.startMs..it.endMs && it.text.isNotBlank() }?.let { cap ->
            textPaint.color = Color.WHITE
            textPaint.textSize = 16f * scaleFactor
            textPaint.clearShadowLayer()
            val textW = textPaint.measureText(cap.text)
            val padH = 14f * scaleFactor
            val padV = 8f * scaleFactor
            val centerY = height * 0.88f
            val bgRect = RectF(
                (width - textW) / 2f - padH,
                centerY - textPaint.textSize - padV * 0.4f,
                (width + textW) / 2f + padH,
                centerY + padV
            )
            canvas.drawRoundRect(bgRect, 8f * scaleFactor, 8f * scaleFactor, captionBgPaint)
            canvas.drawText(cap.text, width / 2f, centerY, textPaint)
        }

        return reusableBitmap
    }
}
