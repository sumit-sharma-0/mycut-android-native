package com.mycut.nativeeditor

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt

private val TlSurface = Color(0xFF0D0E14)
private val TlCard = Color(0xFF171822)
private val TlBorder = Color(0xFF262736)
private val TlTeal = Color(0xFF00E0B8)
private val TlAudio = Color(0xFF7C3AED)
private val TlTextTrack = Color(0xFF14B8A6)
private val TlOverlay = Color(0xFFDB2777)
private val TlCaption = Color(0xFFD97706)
private val TlTextPrimary = Color(0xFFF5F6FA)
private val TlTextSecondary = Color(0xFF9498A6)

@Composable
fun MultiTrackTimeline(
    clips: List<VideoClip>,
    selectedClipId: String?,
    thumbnails: Map<String, Bitmap>,
    audioClips: List<AudioTrackClip>,
    textClips: List<TextTrackClip>,
    stickerClips: List<StickerTrackClip>,
    overlayClips: List<OverlayTrackClip>,
    captionClips: List<CaptionTrackClip>,
    globalPlayheadMs: Long,
    totalDurationMs: Long,
    timelineZoom: Float,
    isExpanded: Boolean,
    enabled: Boolean,
    onZoomChange: (Float) -> Unit,
    onToggleExpand: () -> Unit,
    onScrubStart: () -> Unit,
    onScrubTo: (Long) -> Unit,
    onScrubEnd: () -> Unit,
    onSelectClip: (VideoClip, Long) -> Unit,
    onAddVideoClip: () -> Unit,
    onAddAudioClip: () -> Unit,
    onRemoveAudioClip: (String) -> Unit,
    onAddTextClip: () -> Unit,
    onRemoveTextClip: (String) -> Unit,
    onAddOverlayClip: () -> Unit,
    onRemoveOverlayClip: (String) -> Unit,
    onRemoveStickerClip: (String) -> Unit,
    onAddCaptionClip: () -> Unit,
    onRemoveCaptionClip: (String) -> Unit
) {
    val pxPerSecond = 34f * timelineZoom.coerceIn(0.4f, 3.0f)
    val totalTrackWidthDp: Dp = ((totalDurationMs.coerceAtLeast(3000L) / 1000f) * pxPerSecond)
        .coerceAtLeast(280f).dp
    val hScrollState = rememberScrollState()
    val zoomPct = "${(timelineZoom * 100f).roundToInt()}%"

    Surface(
        color = TlSurface,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Timeline Scrubber & Header Row (matches recording's Timeline pill + slider + 100% + Fit)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = { onToggleExpand() })
                    }
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = TlCard,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, TlBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onToggleExpand() }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                            contentDescription = null,
                            tint = TlTeal,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Timeline", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = TlTextPrimary)
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Slider(
                    value = if (totalDurationMs > 0L) globalPlayheadMs.coerceIn(0L, totalDurationMs).toFloat() else 0f,
                    onValueChange = {
                        onScrubStart()
                        onScrubTo(it.toLong())
                    },
                    onValueChangeFinished = onScrubEnd,
                    enabled = enabled && totalDurationMs > 0L,
                    valueRange = 0f..totalDurationMs.coerceAtLeast(100L).toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = TlTeal,
                        activeTrackColor = TlTeal,
                        inactiveTrackColor = TlCard
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                )

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = zoomPct,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = TlTextSecondary
                )

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    color = TlCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, TlBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            val next = if (abs(timelineZoom - 0.7f) < 0.05f) 1.0f else 0.7f
                            onZoomChange(next)
                        }
                ) {
                    Text(
                        text = "Fit",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = TlTextPrimary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // 5 Color-Coded Tracks (Video, AUDIO, TEXT, OVERLAY, CAPTION)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 8.dp)
                    .verticalScroll(rememberScrollState())
                    .pointerInput(timelineZoom) {
                        detectTransformGestures { _, _, zoom, _ ->
                            if (abs(zoom - 1f) > 0.01f) {
                                onZoomChange((timelineZoom * zoom).coerceIn(0.4f, 3.0f))
                            }
                        }
                    }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    // Track 1: Video Clips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(hScrollState)
                        ) {
                            Box(modifier = Modifier.width(totalTrackWidthDp)) {
                                VideoTrackLane(
                                    clips = clips,
                                    selectedClipId = selectedClipId,
                                    thumbnails = thumbnails,
                                    pxPerSecond = pxPerSecond,
                                    enabled = enabled,
                                    onSelectClip = onSelectClip,
                                    onAddVideoClip = onAddVideoClip
                                )
                                if (totalDurationMs > 0L) {
                                    val playheadX = ((globalPlayheadMs.coerceIn(0L, totalDurationMs) / 1000f) * pxPerSecond).dp
                                    Box(
                                        modifier = Modifier
                                            .offset(x = playheadX)
                                            .width(2.dp)
                                            .height(54.dp)
                                            .background(Color.White)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = TlCard,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, TlBorder),
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable(enabled = enabled, onClick = onAddVideoClip)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add Clip", tint = TlTextPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    // Track 2: AUDIO
                    LabeledTrackRow(
                        badgeText = "AUDIO",
                        badgeColor = TlAudio,
                        emptyHint = "Audio track khaali — tap karke music add karo",
                        items = audioClips.map { Triple(it.id, it.name, formatTimeMs(it.durationMs)) },
                        onTrackClick = onAddAudioClip,
                        onDeleteItem = onRemoveAudioClip
                    )

                    // Track 3: TEXT
                    LabeledTrackRow(
                        badgeText = "TEXT",
                        badgeColor = TlTextTrack,
                        emptyHint = "Text track khaali — tap karke text add karo",
                        items = textClips.map { Triple(it.id, it.text, "${formatTimeMs(it.startMs)}–${formatTimeMs(it.endMs)}") },
                        onTrackClick = onAddTextClip,
                        onDeleteItem = onRemoveTextClip
                    )

                    // Track 4: OVERLAY (Photos, Video Overlays & Stickers)
                    val combinedOverlays = overlayClips.map {
                        Triple("ov:${it.id}", it.name, if (it.isVideo) "Video" else "Photo")
                    } + stickerClips.map {
                        Triple("st:${it.id}", "${it.emoji} ${it.name}", "Sticker")
                    }
                    LabeledTrackRow(
                        badgeText = "OVERLAY",
                        badgeColor = TlOverlay,
                        emptyHint = "Overlay track khaali — tap karke photo/video up...",
                        items = combinedOverlays,
                        onTrackClick = onAddOverlayClip,
                        onDeleteItem = { key ->
                            if (key.startsWith("ov:")) onRemoveOverlayClip(key.removePrefix("ov:"))
                            else if (key.startsWith("st:")) onRemoveStickerClip(key.removePrefix("st:"))
                        }
                    )

                    // Track 5: CAPTION
                    LabeledTrackRow(
                        badgeText = "CAPTION",
                        badgeColor = TlCaption,
                        emptyHint = "Caption track khaali — tap karke subtitles add k...",
                        items = captionClips.map { Triple(it.id, it.text, "${formatTimeMs(it.startMs)}–${formatTimeMs(it.endMs)}") },
                        onTrackClick = onAddCaptionClip,
                        onDeleteItem = onRemoveCaptionClip
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}

@Composable
private fun VideoTrackLane(
    clips: List<VideoClip>,
    selectedClipId: String?,
    thumbnails: Map<String, Bitmap>,
    pxPerSecond: Float,
    enabled: Boolean,
    onSelectClip: (VideoClip, Long) -> Unit,
    onAddVideoClip: () -> Unit
) {
    if (clips.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(TlCard)
                .clickable(enabled = enabled, onClick = onAddVideoClip),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = "  + Tap + Add Clip to import video",
                fontSize = 11.sp,
                color = TlTextSecondary
            )
        }
        return
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.height(54.dp)
    ) {
        var cursor = 0L
        clips.forEachIndexed { index, clip ->
            val startGlobalMs = cursor
            cursor += clip.timelineDurationMs
            val isSelected = clip.id == selectedClipId
            val widthDp = ((clip.timelineDurationMs / 1000f) * pxPerSecond).coerceAtLeast(88f).dp
            val thumb = thumbnails[clip.uri.toString()]

            Surface(
                color = TlCard,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) TlTeal else TlBorder
                ),
                modifier = Modifier
                    .width(widthDp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = enabled) { onSelectClip(clip, startGlobalMs) }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (thumb != null) {
                        Image(
                            bitmap = thumb.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alpha = 0.55f,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = clip.name,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TlTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(TlTeal),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("${index + 1}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (clip.filter.isActive) {
                                    Text(clip.filter.displayName, fontSize = 8.sp, color = TlTeal)
                                }
                                if (clip.effect.isActive) {
                                    Text(clip.effect.name, fontSize = 8.sp, color = Color(0xFFFBBF24))
                                }
                            }
                            Text(
                                text = formatTimeMs(clip.timelineDurationMs),
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                color = TlTextPrimary,
                                modifier = Modifier
                                    .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }

                    // Yellow diamond keyframe markers
                    clip.keyframesMs.forEach { kfMs ->
                        val frac = (kfMs.toFloat() / clip.trimmedSourceDurationMs.coerceAtLeast(1L)).coerceIn(0.05f, 0.95f)
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .offset(x = widthDp * frac - 4.dp, y = (-3).dp)
                                .size(7.dp)
                                .rotate(45f)
                                .background(Color(0xFFFACC15))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LabeledTrackRow(
    badgeText: String,
    badgeColor: Color,
    emptyHint: String,
    items: List<Triple<String, String, String>>,
    onTrackClick: () -> Unit,
    onDeleteItem: (String) -> Unit
) {
    Surface(
        color = Color(0xFF10111A),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, TlBorder.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onTrackClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = badgeColor,
                shape = RoundedCornerShape(5.dp)
            ) {
                Text(
                    text = badgeText,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (items.isEmpty()) {
                Text(
                    text = emptyHint,
                    fontSize = 11.sp,
                    color = TlTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEach { (id, title, meta) ->
                        Surface(
                            color = badgeColor.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.6f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 6.dp, end = 2.dp, top = 1.dp, bottom = 1.dp)
                            ) {
                                Text(
                                    text = "$title ($meta)",
                                    fontSize = 10.sp,
                                    color = TlTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(
                                    onClick = { onDeleteItem(id) },
                                    modifier = Modifier.size(18.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remove",
                                        tint = TlTextSecondary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "+ Add",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }
}
