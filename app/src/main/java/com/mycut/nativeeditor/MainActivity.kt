package com.mycut.nativeeditor

import android.graphics.Bitmap
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import kotlin.math.roundToInt

private val MyCutBackground = Color(0xFF09090C)
private val MyCutSurface = Color(0xFF13131A)
private val MyCutSurfaceElevated = Color(0xFF1B1B24)
private val MyCutSurfaceBorder = Color(0xFF262634)
private val MyCutAccent = Color(0xFF00E0B8)
private val MyCutDanger = Color(0xFFFF5C6C)
private val MyCutTextPrimary = Color(0xFFF5F6FA)
private val MyCutTextSecondary = Color(0xFF9498A6)

private val MyCutColorScheme = darkColorScheme(
    primary = MyCutAccent,
    onPrimary = Color(0xFF041411),
    background = MyCutBackground,
    onBackground = MyCutTextPrimary,
    surface = MyCutSurface,
    onSurface = MyCutTextPrimary,
    surfaceVariant = MyCutSurfaceElevated,
    onSurfaceVariant = MyCutTextSecondary
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = MyCutColorScheme) {
                MyCutEditorScreen()
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun MyCutEditorScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val lutRepo = remember(context) { LutStoreRepository(context.applicationContext) }

    // Multi-track timeline state
    var clips by remember { mutableStateOf<List<VideoClip>>(emptyList()) }
    var selectedClipId by remember { mutableStateOf<String?>(null) }
    var thumbnails by remember { mutableStateOf<Map<String, Bitmap>>(emptyMap()) }
    var audioClips by remember { mutableStateOf<List<AudioTrackClip>>(emptyList()) }
    var textClips by remember { mutableStateOf<List<TextTrackClip>>(emptyList()) }
    var overlayClips by remember { mutableStateOf<List<OverlayTrackClip>>(emptyList()) }
    var overlayBitmaps by remember { mutableStateOf<Map<String, Bitmap>>(emptyMap()) }
    var captionClips by remember { mutableStateOf<List<CaptionTrackClip>>(emptyList()) }
    var aspectRatio by remember { mutableStateOf(AspectRatioPreset.ORIGINAL) }

    // Workspace layout & zoom state
    var previewHeightFrac by remember { mutableFloatStateOf(0.40f) } // 0.40 = 100% baseline
    var timelineZoom by remember { mutableFloatStateOf(1.0f) }
    var isTimelineExpanded by remember { mutableStateOf(false) }

    // Tool panels & sheets
    var activeTool by remember { mutableStateOf(EditorToolPanel.NONE) }
    var showFiltersSheet by remember { mutableStateOf(false) }
    var showAdjustSheet by remember { mutableStateOf(false) }
    var showAspectCropSheet by remember { mutableStateOf(false) }
    var showAddTextDialog by remember { mutableStateOf(false) }
    var showAddCaptionDialog by remember { mutableStateOf(false) }

    // Playback & export state
    var isPlaying by remember { mutableStateOf(false) }
    var globalPlayheadMs by remember { mutableLongStateOf(0L) }
    var isScrubbing by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableIntStateOf(0) }
    var activeTransformer by remember { mutableStateOf<Transformer?>(null) }
    var savedFilePath by remember { mutableStateOf<String?>(null) }

    // LUT Store & Offline Cache & Favorites
    var storeCatalog by remember { mutableStateOf<List<StoreLutItem>>(emptyList()) }
    var isLoadingCatalog by remember { mutableStateOf(false) }
    var catalogError by remember { mutableStateOf<String?>(null) }
    var downloadedLuts by remember { mutableStateOf(lutRepo.loadDownloadedLuts()) }
    var favoriteKeys by remember { mutableStateOf(lutRepo.loadFavoriteKeys()) }
    var downloadProgressMap by remember { mutableStateOf<Map<String, Float>>(emptyMap()) }

    val totalDurationMs = remember(clips) { TimelineMath.totalDurationMs(clips) }
    val selectedClip = remember(clips, selectedClipId) {
        clips.firstOrNull { it.id == selectedClipId } ?: clips.firstOrNull()
    }

    val previewGradeRef = remember { AtomicReference(ActiveGradeSpec()) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var redrawPending by remember { mutableStateOf(false) }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ALL
            setVideoEffects(listOf(VideoGradeGlEffect { previewGradeRef.get() }))
        }
    }

    val requestPausedFrameRedraw: () -> Unit = {
        if (!exoPlayer.isPlaying &&
            exoPlayer.playbackState == Player.STATE_READY &&
            exoPlayer.mediaItemCount > 0 &&
            !redrawPending
        ) {
            redrawPending = true
            mainHandler.postDelayed({
                redrawPending = false
                if (!exoPlayer.isPlaying && exoPlayer.mediaItemCount > 0) {
                    exoPlayer.seekTo(
                        exoPlayer.currentMediaItemIndex,
                        exoPlayer.currentPosition.coerceAtLeast(0L)
                    )
                }
            }, 45L)
        }
    }

    val latestClipsState = rememberUpdatedState(clips)

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val currentList = latestClipsState.value
                val idx = exoPlayer.currentMediaItemIndex
                if (idx in currentList.indices) {
                    val active = currentList[idx]
                    exoPlayer.playbackParameters = PlaybackParameters(active.safeSpeed)
                    previewGradeRef.set(active.activeGradeSpec)
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            mainHandler.removeCallbacksAndMessages(null)
            exoPlayer.removeListener(listener)
            activeTransformer?.cancel()
            exoPlayer.release()
        }
    }

    val playlistSignature = remember(clips) {
        clips.joinToString("|") { "${it.id}:${it.uri}:${it.trimStartMs}:${it.trimEndMs}" }
    }

    LaunchedEffect(playlistSignature) {
        if (clips.isEmpty()) {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
            previewGradeRef.set(ActiveGradeSpec())
            globalPlayheadMs = 0L
            isPlaying = false
            return@LaunchedEffect
        }

        val wasPlaying = exoPlayer.isPlaying
        val targetGlobal = globalPlayheadMs.coerceIn(0L, TimelineMath.totalDurationMs(clips))
        val lookup = TimelineMath.findClipAtGlobalMs(clips, targetGlobal)

        val mediaItems = clips.map { clip ->
            val safeStart = clip.trimStartMs.coerceAtLeast(0L)
            val safeEnd = clip.trimEndMs.coerceAtLeast(safeStart + 100L)
            MediaItem.Builder()
                .setMediaId(clip.id)
                .setUri(clip.uri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(safeStart)
                        .setEndPositionMs(safeEnd)
                        .build()
                )
                .build()
        }

        val startIndex = lookup?.clipIndex ?: 0
        val startOffsetSourceMs = lookup?.offsetInTrimmedSourceMs ?: 0L
        previewGradeRef.set(clips[startIndex].activeGradeSpec)
        exoPlayer.setMediaItems(mediaItems, startIndex, startOffsetSourceMs)
        exoPlayer.playbackParameters = PlaybackParameters(clips[startIndex].safeSpeed)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = wasPlaying
    }

    // Sync active clip speed, filter, adjustments & crop live to ExoPlayer GL shader
    LaunchedEffect(clips.map { Triple(it.id, it.safeSpeed, it.activeGradeSpec) }) {
        val idx = exoPlayer.currentMediaItemIndex
        if (idx in clips.indices) {
            val playingClip = clips[idx]
            exoPlayer.playbackParameters = PlaybackParameters(playingClip.safeSpeed)
            previewGradeRef.set(playingClip.activeGradeSpec)
            requestPausedFrameRedraw()
        }
    }

    // Smooth playhead polling while playing
    LaunchedEffect(isPlaying, clips, isScrubbing) {
        if (isPlaying && clips.isNotEmpty() && !isScrubbing) {
            while (isActive && isPlaying) {
                val idx = exoPlayer.currentMediaItemIndex
                if (idx in clips.indices) {
                    globalPlayheadMs = TimelineMath.toGlobalTimelineMs(
                        clips = clips,
                        clipIndex = idx,
                        positionInTrimmedSourceMs = exoPlayer.currentPosition
                    )
                }
                delay(33L)
            }
        }
    }

    // Poll Media3 Transformer export progress
    LaunchedEffect(isExporting, activeTransformer) {
        val transformer = activeTransformer
        if (isExporting && transformer != null) {
            val holder = ProgressHolder()
            while (isActive && isExporting) {
                if (transformer.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) {
                    exportProgress = holder.progress.coerceIn(0, 99)
                }
                delay(150L)
            }
        }
    }

    val fetchStoreCatalog: () -> Unit = {
        if (!isLoadingCatalog) {
            scope.launch {
                isLoadingCatalog = true
                catalogError = null
                lutRepo.fetchCatalog()
                    .onSuccess { items -> storeCatalog = items }
                    .onFailure { err -> catalogError = err.localizedMessage ?: "Network error" }
                isLoadingCatalog = false
            }
        }
    }

    LaunchedEffect(showFiltersSheet) {
        if (showFiltersSheet && storeCatalog.isEmpty()) {
            fetchStoreCatalog()
        }
    }

    val seekGlobal: (Long) -> Unit = { targetMs ->
        val clamped = targetMs.coerceIn(0L, totalDurationMs)
        globalPlayheadMs = clamped
        val lookup = TimelineMath.findClipAtGlobalMs(clips, clamped)
        if (lookup != null) {
            exoPlayer.playbackParameters = PlaybackParameters(lookup.clip.safeSpeed)
            previewGradeRef.set(lookup.clip.activeGradeSpec)
            exoPlayer.seekTo(lookup.clipIndex, lookup.offsetInTrimmedSourceMs)
        }
    }

    val togglePlayPause: () -> Unit = {
        if (clips.isNotEmpty()) {
            if (exoPlayer.isPlaying) {
                exoPlayer.pause()
            } else {
                exoPlayer.play()
            }
        }
    }

    // Pickers
    val multiVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val newClips = uris.map { uri ->
                    val meta = readVideoMetadata(context, uri)
                    if (!thumbnails.containsKey(uri.toString())) {
                        extractVideoThumbnail(context, uri)?.let { bmp ->
                            thumbnails = thumbnails + (uri.toString() to bmp)
                        }
                    }
                    VideoClip(
                        uri = uri,
                        name = meta.displayName,
                        sourceDurationMs = meta.durationMs,
                        trimStartMs = 0L,
                        trimEndMs = meta.durationMs,
                        width = meta.width,
                        height = meta.height
                    )
                }
                val wasEmpty = clips.isEmpty()
                clips = clips + newClips
                if (wasEmpty || selectedClipId == null) {
                    selectedClipId = newClips.first().id
                }
                savedFilePath = null
            }
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val (name, dur) = readAudioMetadata(context, uri)
                audioClips = audioClips + AudioTrackClip(
                    uri = uri,
                    name = name,
                    durationMs = dur,
                    startTimelineMs = globalPlayheadMs
                )
                savedFilePath = null
            }
        }
    }

    val overlayPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val isVid = context.contentResolver.getType(uri)?.startsWith("video") == true
                val name = readDisplayName(context, uri, if (isVid) "Video Overlay" else "Photo")
                val start = globalPlayheadMs
                val end = (start + 4000L).coerceAtMost(totalDurationMs.coerceAtLeast(4000L))
                val item = OverlayTrackClip(
                    uri = uri,
                    name = name,
                    isVideo = isVid,
                    startMs = start,
                    endMs = end
                )
                decodeOverlayBitmap(context, uri, isVid)?.let { bmp ->
                    overlayBitmaps = overlayBitmaps + (item.id to bmp)
                }
                overlayClips = overlayClips + item
                savedFilePath = null
            }
        }
    }

    val launchAddClips: () -> Unit = {
        multiVideoPicker.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
    }

    val updateSelectedClip: ((VideoClip) -> VideoClip) -> Unit = { transform ->
        val targetId = selectedClip?.id
        if (targetId != null) {
            clips = clips.map { if (it.id == targetId) transform(it) else it }
            savedFilePath = null
        }
    }

    val splitSelectedClipAtPlayhead: () -> Unit = {
        val target = selectedClip
        if (target != null) {
            val targetIndex = clips.indexOfFirst { it.id == target.id }
            val clipStartGlobal = TimelineMath.clipStartTimelineMs(clips, targetIndex)
            val clipEndGlobal = clipStartGlobal + target.timelineDurationMs

            if (globalPlayheadMs <= clipStartGlobal || globalPlayheadMs >= clipEndGlobal) {
                Toast.makeText(context, "Move playhead inside selected clip to split", Toast.LENGTH_SHORT).show()
            } else {
                val offsetTimeline = globalPlayheadMs - clipStartGlobal
                val splitSourceMs = target.trimStartMs + (offsetTimeline * target.safeSpeed).toLong()
                val minPartSourceMs = 250L
                if (splitSourceMs - target.trimStartMs < minPartSourceMs ||
                    target.trimEndMs - splitSourceMs < minPartSourceMs
                ) {
                    Toast.makeText(context, "Playhead too close to clip edge", Toast.LENGTH_SHORT).show()
                } else {
                    val firstPart = target.copy(id = UUID.randomUUID().toString(), trimEndMs = splitSourceMs)
                    val secondPart = target.copy(id = UUID.randomUUID().toString(), trimStartMs = splitSourceMs)
                    clips = clips.toMutableList().apply {
                        removeAt(targetIndex)
                        add(targetIndex, secondPart)
                        add(targetIndex, firstPart)
                    }
                    selectedClipId = secondPart.id
                    savedFilePath = null
                }
            }
        }
    }

    val duplicateSelectedClip: () -> Unit = {
        val target = selectedClip
        if (target != null) {
            val idx = clips.indexOfFirst { it.id == target.id }
            if (idx >= 0) {
                val copy = target.copy(id = UUID.randomUUID().toString())
                clips = clips.toMutableList().apply { add(idx + 1, copy) }
                selectedClipId = copy.id
                savedFilePath = null
            }
        }
    }

    val deleteSelectedClip: () -> Unit = {
        val target = selectedClip
        if (target != null) {
            val idx = clips.indexOfFirst { it.id == target.id }
            if (idx >= 0) {
                val updated = clips.toMutableList().apply { removeAt(idx) }
                clips = updated
                selectedClipId = when {
                    updated.isEmpty() -> null
                    idx < updated.size -> updated[idx].id
                    else -> updated.last().id
                }
                if (updated.isEmpty()) {
                    activeTool = EditorToolPanel.NONE
                    showFiltersSheet = false
                    showAdjustSheet = false
                    showAspectCropSheet = false
                }
                savedFilePath = null
            }
        }
    }

    val startExport: () -> Unit = {
        if (clips.isNotEmpty() && !isExporting) {
            exoPlayer.pause()
            isExporting = true
            exportProgress = 0
            savedFilePath = null

            activeTransformer = MediaExporter.exportSequence(
                context = context,
                clips = clips,
                aspectRatio = aspectRatio,
                audioClips = audioClips,
                textClips = textClips,
                captionClips = captionClips,
                overlayClips = overlayClips,
                overlayBitmaps = overlayBitmaps,
                onCompleted = { outputFile ->
                    isExporting = false
                    exportProgress = 100
                    activeTransformer = null
                    savedFilePath = outputFile.absolutePath
                    Toast.makeText(context, "Saved MP4: ${outputFile.absolutePath}", Toast.LENGTH_LONG).show()
                },
                onError = { message ->
                    isExporting = false
                    activeTransformer = null
                    Toast.makeText(context, "Export failed: $message", Toast.LENGTH_LONG).show()
                }
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MyCutBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("MyCutNative", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MyCutTextPrimary)
                Text("Native Media3 Studio • ${aspectRatio.label}", fontSize = 11.sp, color = MyCutAccent)
            }

            Button(
                onClick = startExport,
                enabled = clips.isNotEmpty() && !isExporting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MyCutAccent,
                    contentColor = Color(0xFF041411),
                    disabledContainerColor = MyCutSurface,
                    disabledContentColor = MyCutTextSecondary
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                if (isExporting) {
                    CircularProgressIndicator(color = MyCutAccent, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("$exportProgress%", fontWeight = FontWeight.SemiBold)
                } else {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Export", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Dynamic Resizable Workspace
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val totalH = maxHeight
            val minFrac = 0.24f
            val maxFrac = 0.62f
            val previewHeight = totalH * previewHeightFrac.coerceIn(minFrac, maxFrac)
            val framePercent = ((previewHeightFrac / 0.40f) * 100f).roundToInt()
            val frameBadge = if (abs(previewHeightFrac - 0.58f) < 0.03f) "Frame Fit" else "Frame $framePercent%"

            Column(modifier = Modifier.fillMaxSize()) {
                // 1. Resizable Preview Frame (drag handle + pinch + double-tap + Frame % badge)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(previewHeight)
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MyCutSurface)
                        .border(1.dp, MyCutSurfaceBorder, RoundedCornerShape(14.dp))
                        .pointerInput(previewHeightFrac) {
                            detectTransformGestures { _, _, zoom, _ ->
                                if (abs(zoom - 1f) > 0.01f) {
                                    previewHeightFrac = (previewHeightFrac * zoom).coerceIn(minFrac, maxFrac)
                                }
                            }
                        }
                        .pointerInput(clips, isExporting) {
                            detectTapGestures(
                                onTap = { if (!isExporting) togglePlayPause() },
                                onDoubleTap = {
                                    previewHeightFrac = if (previewHeightFrac > 0.48f) 0.40f else 0.58f
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (clips.isEmpty()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Surface(
                                color = MyCutAccent.copy(alpha = 0.14f),
                                shape = CircleShape,
                                modifier = Modifier.size(54.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = MyCutAccent, modifier = Modifier.size(26.dp))
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Import Video Clips", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MyCutTextPrimary)
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = launchAddClips,
                                colors = ButtonDefaults.buttonColors(containerColor = MyCutAccent, contentColor = Color(0xFF041411)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Clips", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    } else {
                        BoxWithConstraints(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            val targetRatio = aspectRatio.ratio
                            val containerRatio = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else 1f
                            val previewModifier = when {
                                targetRatio == null -> Modifier.fillMaxSize()
                                containerRatio > targetRatio -> Modifier.fillMaxHeight().aspectRatio(targetRatio)
                                else -> Modifier.fillMaxWidth().aspectRatio(targetRatio)
                            }
                            Box(
                                modifier = previewModifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.Black),
                                contentAlignment = Alignment.Center
                            ) {
                                AndroidView(
                                    factory = { ctx ->
                                        PlayerView(ctx).apply {
                                            useController = false
                                            resizeMode = if (aspectRatio == AspectRatioPreset.ORIGINAL) {
                                                AspectRatioFrameLayout.RESIZE_MODE_FIT
                                            } else {
                                                AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                            }
                                            setBackgroundColor(android.graphics.Color.parseColor("#09090C"))
                                            layoutParams = ViewGroup.LayoutParams(
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                ViewGroup.LayoutParams.MATCH_PARENT
                                            )
                                            player = exoPlayer
                                        }
                                    },
                                    update = { view ->
                                        if (view.player !== exoPlayer) view.player = exoPlayer
                                        view.resizeMode = if (aspectRatio == AspectRatioPreset.ORIGINAL) {
                                            AspectRatioFrameLayout.RESIZE_MODE_FIT
                                        } else {
                                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Live Preview Overlays (Photo/Video thumbs, Text, Captions)
                                LivePreviewOverlays(
                                    playheadMs = globalPlayheadMs,
                                    textClips = textClips,
                                    captionClips = captionClips,
                                    overlayClips = overlayClips,
                                    overlayBitmaps = overlayBitmaps
                                )
                            }
                        }
                    }

                    // "Frame %" indicator pill (tap to cycle 71% -> 100% -> Fit)
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MyCutSurfaceBorder),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                previewHeightFrac = when {
                                    previewHeightFrac < 0.34f -> 0.40f
                                    previewHeightFrac < 0.50f -> 0.58f
                                    else -> 0.285f
                                }
                            }
                    ) {
                        Text(
                            text = frameBadge,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = MyCutAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Smooth Drag Handle for Resizing Preview Frame
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .draggable(
                            orientation = Orientation.Vertical,
                            state = rememberDraggableState { deltaPx ->
                                val deltaFrac = with(density) { deltaPx / totalH.toPx() }
                                previewHeightFrac = (previewHeightFrac + deltaFrac).coerceIn(minFrac, maxFrac)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MyCutSurfaceBorder)
                    )
                }

                if (isExporting) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                        LinearProgressIndicator(
                            progress = { exportProgress / 100f },
                            color = MyCutAccent,
                            trackColor = MyCutSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                        )
                        Text(
                            text = "Exporting MP4 via Media3 Transformer... $exportProgress%",
                            fontSize = 11.sp,
                            color = MyCutTextSecondary
                        )
                    }
                }

                savedFilePath?.let { path ->
                    Text(
                        text = "Saved: $path",
                        fontSize = 10.sp,
                        color = MyCutAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                    )
                }

                // Custom Transport Bar
                CustomTransportBar(
                    enabled = clips.isNotEmpty() && !isExporting,
                    isPlaying = isPlaying,
                    playheadMs = globalPlayheadMs,
                    totalDurationMs = totalDurationMs,
                    onTogglePlayPause = togglePlayPause,
                    onScrubStart = { isScrubbing = true },
                    onScrubTo = { targetMs ->
                        globalPlayheadMs = targetMs
                        seekGlobal(targetMs)
                    },
                    onScrubEnd = { isScrubbing = false }
                )

                // 2. Expandable & Zoomable 5-Track Timeline
                Box(modifier = Modifier.weight(1f)) {
                    MultiTrackTimeline(
                        clips = clips,
                        selectedClipId = selectedClip?.id,
                        thumbnails = thumbnails,
                        audioClips = audioClips,
                        textClips = textClips,
                        overlayClips = overlayClips,
                        captionClips = captionClips,
                        globalPlayheadMs = globalPlayheadMs,
                        totalDurationMs = totalDurationMs,
                        timelineZoom = timelineZoom,
                        isExpanded = isTimelineExpanded,
                        enabled = !isExporting,
                        onZoomChange = { timelineZoom = it },
                        onToggleExpand = {
                            isTimelineExpanded = !isTimelineExpanded
                            previewHeightFrac = if (isTimelineExpanded) 0.285f else 0.40f
                        },
                        onSelectClip = { clip, clipStartGlobalMs ->
                            selectedClipId = clip.id
                            seekGlobal(clipStartGlobalMs)
                        },
                        onAddVideoClip = launchAddClips,
                        onAddAudioClip = { audioPicker.launch("audio/*") },
                        onRemoveAudioClip = { id -> audioClips = audioClips.filterNot { it.id == id } },
                        onAddTextClip = { showAddTextDialog = true },
                        onRemoveTextClip = { id -> textClips = textClips.filterNot { it.id == id } },
                        onAddOverlayClip = {
                            overlayPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                            )
                        },
                        onRemoveOverlayClip = { id ->
                            overlayClips = overlayClips.filterNot { it.id == id }
                            overlayBitmaps = overlayBitmaps - id
                        },
                        onAddCaptionClip = { showAddCaptionDialog = true },
                        onRemoveCaptionClip = { id -> captionClips = captionClips.filterNot { it.id == id } }
                    )
                }
            }
        }

        // Inline Trim / Speed panels
        if (selectedClip != null) {
            when (activeTool) {
                EditorToolPanel.TRIM -> TrimPanel(
                    clip = selectedClip,
                    onTrimChanged = { newStart, newEnd ->
                        updateSelectedClip {
                            val minSpan = 300L
                            val safeStart = newStart.coerceIn(0L, (it.sourceDurationMs - minSpan).coerceAtLeast(0L))
                            val safeEnd = newEnd.coerceIn(safeStart + minSpan, it.sourceDurationMs.coerceAtLeast(minSpan))
                            it.copy(trimStartMs = safeStart, trimEndMs = safeEnd)
                        }
                    }
                )
                EditorToolPanel.SPEED -> SpeedPanel(
                    currentSpeed = selectedClip.safeSpeed,
                    onSpeedSelected = { speed -> updateSelectedClip { it.copy(speed = speed) } }
                )
                EditorToolPanel.NONE -> Unit
            }
        }

        // Bottom Toolbar (Trim, Split, Speed, Filters, Adjust, Aspect/Crop, Copy, Delete)
        BottomEditToolbar(
            hasSelection = selectedClip != null && !isExporting,
            activeTool = activeTool,
            hasFilterActive = selectedClip?.filter?.isActive == true,
            hasAdjustActive = selectedClip?.adjustments?.isDefault == false,
            hasAspectOrCropActive = aspectRatio != AspectRatioPreset.ORIGINAL || selectedClip?.crop?.isDefault == false,
            onToggleTrim = { activeTool = if (activeTool == EditorToolPanel.TRIM) EditorToolPanel.NONE else EditorToolPanel.TRIM },
            onSplit = splitSelectedClipAtPlayhead,
            onToggleSpeed = { activeTool = if (activeTool == EditorToolPanel.SPEED) EditorToolPanel.NONE else EditorToolPanel.SPEED },
            onOpenFilters = {
                activeTool = EditorToolPanel.NONE
                showFiltersSheet = true
            },
            onOpenAdjust = {
                activeTool = EditorToolPanel.NONE
                showAdjustSheet = true
            },
            onOpenAspectCrop = {
                activeTool = EditorToolPanel.NONE
                showAspectCropSheet = true
            },
            onDuplicate = duplicateSelectedClip,
            onDelete = deleteSelectedClip
        )
    }

    // Filters Bottom Sheet (Basic, Store, Downloaded, Favorites)
    if (showFiltersSheet && selectedClip != null) {
        FiltersBottomSheet(
            clip = selectedClip,
            storeCatalog = storeCatalog,
            isLoadingCatalog = isLoadingCatalog,
            catalogError = catalogError,
            downloadedLuts = downloadedLuts,
            favoriteKeys = favoriteKeys,
            downloadProgressMap = downloadProgressMap,
            onDismiss = { showFiltersSheet = false },
            onRetryCatalog = fetchStoreCatalog,
            onSelectBasicPreset = { preset ->
                updateSelectedClip {
                    if (preset == BasicFilterPreset.NONE) {
                        it.copy(filter = ClipFilter.None, filterIntensity = 1.0f)
                    } else {
                        it.copy(filter = ClipFilter.Basic(preset))
                    }
                }
            },
            onApplyCubeLut = { lut ->
                updateSelectedClip {
                    it.copy(
                        filter = ClipFilter.CubeLut(lut.id, lut.name, lut.localPath),
                        filterIntensity = lut.defaultIntensity
                    )
                }
            },
            onDownloadLut = { item ->
                if (!downloadProgressMap.containsKey(item.id)) {
                    scope.launch {
                        downloadProgressMap = downloadProgressMap + (item.id to 0.02f)
                        val result = lutRepo.downloadAndCacheLut(item) { prog ->
                            downloadProgressMap = downloadProgressMap + (item.id to prog)
                        }
                        downloadProgressMap = downloadProgressMap - item.id
                        result
                            .onSuccess { cached ->
                                downloadedLuts = lutRepo.loadDownloadedLuts()
                                updateSelectedClip {
                                    it.copy(
                                        filter = ClipFilter.CubeLut(cached.id, cached.name, cached.localPath),
                                        filterIntensity = cached.defaultIntensity
                                    )
                                }
                                Toast.makeText(context, "Downloaded & applied ${cached.name}", Toast.LENGTH_SHORT).show()
                            }
                            .onFailure { err ->
                                Toast.makeText(context, "Download failed: ${err.localizedMessage}", Toast.LENGTH_LONG).show()
                            }
                    }
                }
            },
            onDeleteDownloadedLut = { lutId ->
                downloadedLuts = lutRepo.deleteDownloadedLut(lutId)
                clips = clips.map { c ->
                    if (c.filter is ClipFilter.CubeLut && c.filter.id == lutId) {
                        c.copy(filter = ClipFilter.None, filterIntensity = 1.0f)
                    } else c
                }
            },
            onToggleFavorite = { key ->
                favoriteKeys = lutRepo.toggleFavoriteKey(key)
            },
            onIntensityChanged = { newIntensity ->
                updateSelectedClip { it.copy(filterIntensity = newIntensity.coerceIn(0f, 1f)) }
            }
        )
    }

    // Adjust Bottom Sheet (Smart & Customize: Brightness, Contrast, Saturation, Brilliance, Sharpen, Clarity, Hue)
    if (showAdjustSheet && selectedClip != null) {
        AdjustBottomSheet(
            clip = selectedClip,
            onDismiss = { showAdjustSheet = false },
            onUpdateAdjustments = { updated ->
                updateSelectedClip { it.copy(adjustments = updated) }
            },
            onResetAll = {
                updateSelectedClip { it.copy(adjustments = ColorAdjustments()) }
            }
        )
    }

    // Aspect Ratio & Crop Bottom Sheet
    if (showAspectCropSheet && selectedClip != null) {
        AspectAndCropSheet(
            aspectRatio = aspectRatio,
            crop = selectedClip.crop,
            onSelectAspectRatio = { aspectRatio = it },
            onUpdateCrop = { updated -> updateSelectedClip { it.copy(crop = updated) } },
            onDismiss = { showAspectCropSheet = false }
        )
    }

    if (showAddTextDialog) {
        AddTrackTextDialog(
            title = "Add Text Overlay",
            placeholder = "Enter title or text...",
            onDismiss = { showAddTextDialog = false },
            onConfirm = { txt ->
                val start = globalPlayheadMs
                val end = (start + 4000L).coerceAtMost(totalDurationMs.coerceAtLeast(4000L))
                textClips = textClips + TextTrackClip(text = txt, startMs = start, endMs = end)
                showAddTextDialog = false
                savedFilePath = null
            }
        )
    }

    if (showAddCaptionDialog) {
        AddTrackTextDialog(
            title = "Add Subtitle / Caption",
            placeholder = "Enter subtitle text...",
            onDismiss = { showAddCaptionDialog = false },
            onConfirm = { txt ->
                val start = globalPlayheadMs
                val end = (start + 3500L).coerceAtMost(totalDurationMs.coerceAtLeast(3500L))
                captionClips = captionClips + CaptionTrackClip(text = txt, startMs = start, endMs = end)
                showAddCaptionDialog = false
                savedFilePath = null
            }
        )
    }
}

@Composable
private fun LivePreviewOverlays(
    playheadMs: Long,
    textClips: List<TextTrackClip>,
    captionClips: List<CaptionTrackClip>,
    overlayClips: List<OverlayTrackClip>,
    overlayBitmaps: Map<String, Bitmap>
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wPx = with(LocalDensity.current) { maxWidth.toPx() }
        val hPx = with(LocalDensity.current) { maxHeight.toPx() }

        overlayClips.forEach { ov ->
            if (playheadMs in ov.startMs..ov.endMs) {
                overlayBitmaps[ov.id]?.let { bmp ->
                    val imgW = maxWidth * ov.scale.coerceIn(0.15f, 0.85f)
                    val xOff = (wPx * ov.xFraction - (wPx * ov.scale) / 2f).roundToInt()
                    val yOff = (hPx * ov.yFraction - (wPx * ov.scale) / 2f).roundToInt()
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = ov.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .offset { IntOffset(xOff, yOff) }
                            .width(imgW)
                    )
                }
            }
        }

        textClips.forEach { item ->
            if (playheadMs in item.startMs..item.endMs) {
                Text(
                    text = item.text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(item.colorArgb),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 16.dp)
                )
            }
        }

        captionClips.firstOrNull { playheadMs in it.startMs..it.endMs }?.let { cap ->
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp, start = 16.dp, end = 16.dp)
            ) {
                Text(
                    text = cap.text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun CustomTransportBar(
    enabled: Boolean,
    isPlaying: Boolean,
    playheadMs: Long,
    totalDurationMs: Long,
    onTogglePlayPause: () -> Unit,
    onScrubStart: () -> Unit,
    onScrubTo: (Long) -> Unit,
    onScrubEnd: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onTogglePlayPause,
            enabled = enabled,
            modifier = Modifier.size(36.dp)
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = if (enabled) MyCutAccent else MyCutTextSecondary,
                modifier = Modifier.size(24.dp)
            )
        }

        Text(
            text = "${formatTimeMs(playheadMs)} / ${formatTimeMs(totalDurationMs)}",
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = MyCutTextPrimary
        )

        Spacer(modifier = Modifier.width(8.dp))

        Slider(
            value = if (totalDurationMs > 0L) playheadMs.coerceIn(0L, totalDurationMs).toFloat() else 0f,
            onValueChange = {
                onScrubStart()
                onScrubTo(it.toLong())
            },
            onValueChangeFinished = onScrubEnd,
            enabled = enabled && totalDurationMs > 0L,
            valueRange = 0f..totalDurationMs.coerceAtLeast(100L).toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = MyCutAccent,
                activeTrackColor = MyCutAccent,
                inactiveTrackColor = MyCutSurfaceElevated
            ),
            modifier = Modifier
                .weight(1f)
                .height(28.dp)
        )
    }
}

@Composable
private fun TrimPanel(
    clip: VideoClip,
    onTrimChanged: (Long, Long) -> Unit
) {
    Surface(color = MyCutSurfaceElevated, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Trim Clip", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MyCutTextPrimary)
                Text(
                    text = "${formatTimeMs(clip.trimStartMs)} – ${formatTimeMs(clip.trimEndMs)}",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MyCutAccent
                )
            }
            RangeSlider(
                value = clip.trimStartMs.toFloat()..clip.trimEndMs.toFloat(),
                onValueChange = { range -> onTrimChanged(range.start.toLong(), range.endInclusive.toLong()) },
                valueRange = 0f..clip.sourceDurationMs.coerceAtLeast(500L).toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = MyCutAccent,
                    activeTrackColor = MyCutAccent,
                    inactiveTrackColor = MyCutSurfaceBorder
                )
            )
        }
    }
}

@Composable
private fun SpeedPanel(
    currentSpeed: Float,
    onSpeedSelected: (Float) -> Unit
) {
    Surface(color = MyCutSurfaceElevated, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Speed", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MyCutTextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.5f, 1.0f, 1.5f, 2.0f).forEach { speedOption ->
                    val selected = abs(currentSpeed - speedOption) < 0.05f
                    FilterChip(
                        selected = selected,
                        onClick = { onSpeedSelected(speedOption) },
                        label = {
                            Text(
                                text = if (speedOption == 1.0f) "1x" else "${speedOption}x",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MyCutAccent,
                            selectedLabelColor = Color(0xFF041411),
                            containerColor = MyCutSurface,
                            labelColor = MyCutTextPrimary
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomEditToolbar(
    hasSelection: Boolean,
    activeTool: EditorToolPanel,
    hasFilterActive: Boolean,
    hasAdjustActive: Boolean,
    hasAspectOrCropActive: Boolean,
    onToggleTrim: () -> Unit,
    onSplit: () -> Unit,
    onToggleSpeed: () -> Unit,
    onOpenFilters: () -> Unit,
    onOpenAdjust: () -> Unit,
    onOpenAspectCrop: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = MyCutSurface,
        border = BorderStroke(1.dp, MyCutSurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ToolbarActionItem(Icons.Rounded.Straighten, "Trim", activeTool == EditorToolPanel.TRIM, hasSelection, onClick = onToggleTrim)
            ToolbarActionItem(Icons.Rounded.ContentCut, "Split", false, hasSelection, onClick = onSplit)
            ToolbarActionItem(Icons.Rounded.Speed, "Speed", activeTool == EditorToolPanel.SPEED, hasSelection, onClick = onToggleSpeed)
            ToolbarActionItem(Icons.Rounded.AutoAwesome, "Filters", hasFilterActive, hasSelection, onClick = onOpenFilters)
            ToolbarActionItem(Icons.Rounded.Tune, "Adjust", hasAdjustActive, hasSelection, onClick = onOpenAdjust)
            ToolbarActionItem(Icons.Rounded.AspectRatio, "Crop", hasAspectOrCropActive, hasSelection, onClick = onOpenAspectCrop)
            ToolbarActionItem(Icons.Rounded.ContentCopy, "Copy", false, hasSelection, onClick = onDuplicate)
            ToolbarActionItem(
                icon = Icons.Rounded.Delete,
                label = "Delete",
                selected = false,
                enabled = hasSelection,
                tintOverride = if (hasSelection) MyCutDanger else null,
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun ToolbarActionItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    enabled: Boolean,
    tintOverride: Color? = null,
    onClick: () -> Unit
) {
    val contentColor = when {
        !enabled -> MyCutTextSecondary.copy(alpha = 0.4f)
        selected -> MyCutAccent
        tintOverride != null -> tintOverride
        else -> MyCutTextPrimary
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Icon(icon, contentDescription = label, tint = contentColor, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = contentColor
        )
    }
}
