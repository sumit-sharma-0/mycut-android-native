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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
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

private val TlSurface = Color(0xFF13131A)
private val TlElevated = Color(0xFF1B1B24)
private val TlBorder = Color(0xFF262634)
private val TlAccent = Color(0xFF00E0B8)
private val TlAudio = Color(0xFF34D399)
private val TlTextTrack = Color(0xFFFBBF24)
private val TlOverlay = Color(0xFFA78BFA)
private val TlCaption = Color(0xFF38BDF8)
private val TlTextPrimary = Color(0xFFF5F6FA)
private val TlTextSecondary = Color(0xFF9498A6)

@Composable
fun MultiTrackTimeline(
    clips: List<VideoClip>,
    selectedClipId: String?,
    thumbnails: Map<String, Bitmap>,
    audioClips: List<AudioTrackClip>,
    textClips: List<TextTrackClip>,
    overlayClips: List<OverlayTrackClip>,
    captionClips: List<CaptionTrackClip>,
    globalPlayheadMs: Long,
    totalDurationMs: Long,
    timelineZoom: Float,
    isExpanded: Boolean,
    enabled: Boolean,
    onZoomChange: (Float) -> Unit,
    onToggleExpand: () -> Unit,
    onSelectClip: (VideoClip, Long) -> Unit,
    onAddVideoClip: () -> Unit,
    onAddAudioClip: () -> Unit,
    onRemoveAudioClip: (String) -> Unit,
    onAddTextClip: () -> Unit,
    onRemoveTextClip: (String) -> Unit,
    onAddOverlayClip: () -> Unit,
    onRemoveOverlayClip: (String) -> Unit,
    onAddCaptionClip: () -> Unit,
    onRemoveCaptionClip: (String) -> Unit
) {
    val pxPerSecond = 34f * timelineZoom.coerceIn(0.4f, 3.0f)
    val totalTrackWidthDp: Dp = ((totalDurationMs.coerceAtLeast(3000L) / 1000f) * pxPerSecond)
        .coerceAtLeast(280f).dp
    val hScrollState = rememberScrollState()
    val zoomLabel = if (abs(timelineZoom - 0.7f) < 0.04f) "Fit" else "${(timelineZoom * 100f).roundToInt()}%"

    Surface(
        color = TlSurface,
        shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
        border = BorderStroke(1.dp, TlBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(vertical = 6.dp)) {
            // Timeline Header: Track title, Zoom controls, Expand/Collapse, + Add Clip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = { onToggleExpand() })
                    }
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleExpand,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                            contentDescription = "Expand or Collapse Timeline",
                            tint = TlAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "Tracks (${clips.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TlTextPrimary
                    )
                }

                // Zoom "-" / % / "+" controls
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = { onZoomChange((timelineZoom - 0.25f).coerceIn(0.4f, 3.0f)) },
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom Out", tint = TlTextSecondary, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = zoomLabel,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = TlAccent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(TlElevated)
                            .clickable {
                                val next = if (abs(timelineZoom - 1.0f) < 0.05f) 0.7f else 1.0f
                                onZoomChange(next)
                            }
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                    IconButton(
                        onClick = { onZoomChange((timelineZoom + 0.25f).coerceIn(0.4f, 3.0f)) },
                        modifier = Modifier.size(26.dp)
                    ) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom In", tint = TlTextSecondary, modifier = Modifier.size(16.dp))
                    }
                }

                OutlinedButton(
                    onClick = onAddVideoClip,
                    enabled = enabled,
                    border = BorderStroke(1.dp, TlAccent.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 2.dp),
                    modifier = Modifier.height(28.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = TlAccent, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Add Clip", fontSize = 11.sp, color = TlAccent, fontWeight = FontWeight.Medium)
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Multi-Track Scrollable Container (pinch-to-zoom supported)
            val bodyHeight = if (isExpanded) 220.dp else 130.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(bodyHeight)
                    .verticalScroll(rememberScrollState())
                    .pointerInput(timelineZoom) {
                        detectTransformGestures { _, _, zoom, _ ->
                            if (abs(zoom - 1f) > 0.01f) {
                                onZoomChange((timelineZoom * zoom).coerceIn(0.4f, 3.0f))
                            }
                        }
                    }
            ) {
                // Pinned Left Track Labels
                Column(
                    modifier = Modifier
                        .width(42.dp)
                        .padding(start = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    TrackHeaderBadge(icon = Icons.Rounded.Videocam, color = TlAccent, height = 52.dp, onClick = onAddVideoClip)
                    TrackHeaderBadge(icon = Icons.Rounded.MusicNote, color = TlAudio, height = 34.dp, onClick = onAddAudioClip)
                    TrackHeaderBadge(icon = Icons.Rounded.TextFields, color = TlTextTrack, height = 34.dp, onClick = onAddTextClip)
                    TrackHeaderBadge(icon = Icons.Rounded.Layers, color = TlOverlay, height = 34.dp, onClick = onAddOverlayClip)
                    TrackHeaderBadge(icon = Icons.Rounded.ClosedCaption, color = TlCaption, height = 34.dp, onClick = onAddCaptionClip)
                }

                // Shared Horizontal Scrolling Tracks + Playhead Line
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(hScrollState)
                        .padding(end = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.width(totalTrackWidthDp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // 1. Video Track
                        VideoTrackLane(
                            clips = clips,
                            selectedClipId = selectedClipId,
                            thumbnails = thumbnails,
                            pxPerSecond = pxPerSecond,
                            enabled = enabled,
                            onSelectClip = onSelectClip,
                            onAddVideoClip = onAddVideoClip
                        )

                        // 2. Audio Track
                        SecondaryTrackLane(
                            label = "Tap to add music / audio",
                            accent = TlAudio,
                            items = audioClips.map { Triple(it.id, it.name, "${formatTimeMs(it.durationMs)}") },
                            onAddClick = onAddAudioClip,
                            onDeleteItem = onRemoveAudioClip
                        )

                        // 3. Text Track
                        SecondaryTrackLane(
                            label = "Tap to add text",
                            accent = TlTextTrack,
                            items = textClips.map { Triple(it.id, it.text, "${formatTimeMs(it.startMs)}–${formatTimeMs(it.endMs)}") },
                            onAddClick = onAddTextClip,
                            onDeleteItem = onRemoveTextClip
                        )

                        // 4. Overlay Track
                        SecondaryTrackLane(
                            label = "Tap to add photo / video overlay",
                            accent = TlOverlay,
                            items = overlayClips.map { Triple(it.id, it.name, if (it.isVideo) "Video" else "Photo") },
                            onAddClick = onAddOverlayClip,
                            onDeleteItem = onRemoveOverlayClip
                        )

                        // 5. Caption Track
                        SecondaryTrackLane(
                            label = "Tap to add subtitles",
                            accent = TlCaption,
                            items = captionClips.map { Triple(it.id, it.text, "${formatTimeMs(it.startMs)}–${formatTimeMs(it.endMs)}") },
                            onAddClick = onAddCaptionClip,
                            onDeleteItem = onRemoveCaptionClip
                        )
                    }

                    // Global Playhead Vertical Marker across all 5 tracks
                    if (totalDurationMs > 0L) {
                        val playheadX = ((globalPlayheadMs.coerceIn(0L, totalDurationMs) / 1000f) * pxPerSecond).dp
                        Box(
                            modifier = Modifier
                                .offset(x = playheadX)
                                .width(2.dp)
                                .height(208.dp)
                                .background(Color.White)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackHeaderBadge(
    icon: ImageVector,
    color: Color,
    height: Dp,
    onClick: () -> Unit
) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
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
                .clip(RoundedCornerShape(8.dp))
                .background(TlElevated.copy(alpha = 0.5f))
                .clickable(enabled = enabled, onClick = onAddVideoClip),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = "  + Tap Add Clip to import videos",
                fontSize = 11.sp,
                color = TlTextSecondary
            )
        }
        return
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.height(52.dp)
    ) {
        var cursor = 0L
        clips.forEachIndexed { index, clip ->
            val startGlobalMs = cursor
            cursor += clip.timelineDurationMs
            val isSelected = clip.id == selectedClipId
            val widthDp = ((clip.timelineDurationMs / 1000f) * pxPerSecond).coerceAtLeast(66f).dp
            val thumb = thumbnails[clip.uri.toString()]

            Surface(
                color = TlElevated,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) TlAccent else TlBorder
                ),
                modifier = Modifier
                    .width(widthDp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = enabled) { onSelectClip(clip, startGlobalMs) }
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (thumb != null) {
                        Image(
                            bitmap = thumb.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alpha = 0.45f,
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
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "#${index + 1} ${clip.name}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TlTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (abs(clip.safeSpeed - 1.0f) > 0.02f) {
                                Text(
                                    text = "${clip.safeSpeed}x",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TlAccent
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatTimeMs(clip.timelineDurationMs),
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                color = TlTextPrimary
                            )
                            if (clip.filter.isActive) {
                                Text(
                                    text = clip.filter.displayName,
                                    fontSize = 9.sp,
                                    color = TlAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(start = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecondaryTrackLane(
    label: String,
    accent: Color,
    items: List<Triple<String, String, String>>,
    onAddClick: () -> Unit,
    onDeleteItem: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0E0E14))
            .clickable(onClick = onAddClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (items.isEmpty()) {
            Text(
                text = "+ $label",
                fontSize = 11.sp,
                color = accent.copy(alpha = 0.85f)
            )
        } else {
            items.forEach { (id, title, meta) ->
                Surface(
                    color = accent.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 8.dp, end = 2.dp, top = 2.dp, bottom = 2.dp)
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
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove",
                                tint = TlTextSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
            Text(
                text = "+ Add",
                fontSize = 10.sp,
                color = accent,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }
}
