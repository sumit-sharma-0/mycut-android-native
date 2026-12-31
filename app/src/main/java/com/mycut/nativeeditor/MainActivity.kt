package com.mycut.nativeeditor

import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoFilter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SentimentSatisfied
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.rotate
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
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import kotlin.math.roundToInt

private val MyCutBg = Color(0xFF09090C)
private val MyCutSurface = Color(0xFF13131A)
private val MyCutSurfaceAlt = Color(0xFF1B1C26)
private val MyCutBorder = Color(0xFF262736)
private val MyCutAccent = Color(0xFF00E0B8)
private val MyCutTextPrimary = Color(0xFFF5F6FA)
private val MyCutTextSecondary = Color(0xFF9498A6)

private val MyCutColorScheme = darkColorScheme(
    primary = MyCutAccent,
    onPrimary = Color(0xFF041411),
    background = MyCutBg,
    onBackground = MyCutTextPrimary,
    surface = MyCutSurface,
    onSurface = MyCutTextPrimary,
    surfaceVariant = MyCutSurfaceAlt,
    onSurfaceVariant = MyCutTextSecondary
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = MyCutColorScheme) {
                MyCutStudioScreen()
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun MyCutStudioScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val storeRepo = remember(context) { StoreRepository(context.applicationContext) }

    // Project & Multi-Track State
    var clips by remember { mutableStateOf<List<VideoClip>>(emptyList()) }
    var selectedClipId by remember { mutableStateOf<String?>(null) }
    var thumbnails by remember { mutableStateOf<Map<String, Bitmap>>(emptyMap()) }
    var audioClips by remember { mutableStateOf<List<AudioTrackClip>>(emptyList()) }
    var textClips by remember { mutableStateOf<List<TextTrackClip>>(emptyList()) }
    var stickerClips by remember { mutableStateOf<List<StickerTrackClip>>(emptyList()) }
    var overlayClips by remember { mutableStateOf<List<OverlayTrackClip>>(emptyList()) }
    var overlayBitmaps by remember { mutableStateOf<Map<String, Bitmap>>(emptyMap()) }
    var stickerBitmaps by remember { mutableStateOf<Map<String, Bitmap>>(emptyMap()) }
    var captionClips by remember { mutableStateOf<List<CaptionTrackClip>>(emptyList()) }
    var aspectRatio by remember { mutableStateOf(AspectRatioPreset.ORIGINAL) }

    // Undo / Redo Stacks
    var undoStack by remember { mutableStateOf<List<ProjectSnapshot>>(emptyList()) }
    var redoStack by remember { mutableStateOf<List<ProjectSnapshot>>(emptyList()) }

    // Workspace Layout & Active Bottom Tool
    var previewHeightFrac by remember { mutableFloatStateOf(0.46f) } // 0.46 = 100% baseline
    var isFullscreenPreview by remember { mutableStateOf(false) }
    var timelineZoom by remember { mutableFloatStateOf(1.0f) }
    var isTimelineExpanded by remember { mutableStateOf(false) }
    var activeBottomTool by remember { mutableStateOf(BottomTool.NONE) }
    var showAddTextDialog by remember { mutableStateOf(false) }
    var showAddCaptionDialog by remember { mutableStateOf(false) }

    // Playback & Export
    var isPlaying by remember { mutableStateOf(false) }
    var globalPlayheadMs by remember { mutableLongStateOf(0L) }
    var isScrubbing by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableIntStateOf(0) }
    var activeTransformer by remember { mutableStateOf<Transformer?>(null) }
    var savedFilePath by remember { mutableStateOf<String?>(null) }

    // Store Catalogs & Offline Cache State (Filters, Effects, Stickers, Audio)
    var storeCatalogs by remember { mutableStateOf<Map<StoreKind, List<StoreCatalogItem>>>(emptyMap()) }
    var loadingStores by remember { mutableStateOf<Set<StoreKind>>(emptySet()) }
    var storeErrors by remember { mutableStateOf<Map<StoreKind, String?>>(emptyMap()) }
    var storeEndpoints by remember { mutableStateOf(storeRepo.loadEndpoints()) }
    var downloadedByKind by remember {
        mutableStateOf(StoreKind.entries.associateWith { storeRepo.loadDownloaded(it) })
    }
    var favoriteKeys by remember { mutableStateOf(storeRepo.loadFavoriteKeys()) }
    var downloadProgressMap by remember { mutableStateOf<Map<String, Float>>(emptyMap()) }
    var storeStatusMsg by remember { mutableStateOf<String?>(null) }

    val totalDurationMs = remember(clips) { TimelineMath.totalDurationMs(clips) }
    val selectedClip = remember(clips, selectedClipId) {
        clips.firstOrNull { it.id == selectedClipId } ?: clips.firstOrNull()
    }
    val selectedClipIndex = remember(clips, selectedClip) {
        clips.indexOfFirst { it.id == selectedClip?.id }.coerceAtLeast(0)
    }

    fun currentSnapshot() = ProjectSnapshot(
        clips = clips,
        audioClips = audioClips,
        textClips = textClips,
        stickerClips = stickerClips,
        overlayClips = overlayClips,
        captionClips = captionClips,
        aspectRatio = aspectRatio,
        selectedClipId = selectedClipId
    )

    fun pushUndo() {
        undoStack = (undoStack + currentSnapshot()).takeLast(30)
        redoStack = emptyList()
    }

    fun restoreSnapshot(snap: ProjectSnapshot) {
        clips = snap.clips
        audioClips = snap.audioClips
        textClips = snap.textClips
        stickerClips = snap.stickerClips
        overlayClips = snap.overlayClips
        captionClips = snap.captionClips
        aspectRatio = snap.aspectRatio
        selectedClipId = snap.selectedClipId
        savedFilePath = null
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
            }, 40L)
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
                    exoPlayer.volume = if (active.muted) 0f else active.volume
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
        val active = clips[startIndex]
        previewGradeRef.set(active.activeGradeSpec)
        exoPlayer.volume = if (active.muted) 0f else active.volume
        exoPlayer.setMediaItems(mediaItems, startIndex, startOffsetSourceMs)
        exoPlayer.playbackParameters = PlaybackParameters(active.safeSpeed)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = wasPlaying
    }

    // Live sync of active clip adjustments, filter, effect, speed, mute, crop
    LaunchedEffect(clips.map { listOf(it.id, it.safeSpeed, it.muted, it.activeGradeSpec) }) {
        val idx = exoPlayer.currentMediaItemIndex
        if (idx in clips.indices) {
            val playingClip = clips[idx]
            exoPlayer.volume = if (playingClip.muted) 0f else playingClip.volume
            exoPlayer.playbackParameters = PlaybackParameters(playingClip.safeSpeed)
            previewGradeRef.set(playingClip.activeGradeSpec)
            requestPausedFrameRedraw()
        }
    }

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

    val loadStoreCatalog: (StoreKind, String?) -> Unit = { kind, customUrl ->
        if (kind !in loadingStores) {
            scope.launch {
                loadingStores = loadingStores + kind
                storeErrors = storeErrors - kind
                storeRepo.fetchCatalog(kind, customUrl)
                    .onSuccess { items ->
                        storeCatalogs = storeCatalogs + (kind to items)
                        storeStatusMsg = "${items.size} ${kind.label.lowercase()} GitHub catalog se load hue."
                    }
                    .onFailure { err ->
                        storeErrors = storeErrors + (kind to (err.localizedMessage ?: "Network error"))
                    }
                loadingStores = loadingStores - kind
            }
        }
    }

    LaunchedEffect(activeBottomTool) {
        val kind = when (activeBottomTool) {
            BottomTool.FILTERS -> StoreKind.FILTERS
            BottomTool.EFFECTS -> StoreKind.EFFECTS
            BottomTool.STICKERS -> StoreKind.STICKERS
            BottomTool.AUDIO -> StoreKind.AUDIO
            else -> null
        }
        if (kind != null && storeCatalogs[kind].isNullOrEmpty()) {
            loadStoreCatalog(kind, null)
        }
    }

    val seekGlobal: (Long) -> Unit = { targetMs ->
        val clamped = targetMs.coerceIn(0L, totalDurationMs)
        globalPlayheadMs = clamped
        val lookup = TimelineMath.findClipAtGlobalMs(clips, clamped)
        if (lookup != null) {
            exoPlayer.volume = if (lookup.clip.muted) 0f else lookup.clip.volume
            exoPlayer.playbackParameters = PlaybackParameters(lookup.clip.safeSpeed)
            previewGradeRef.set(lookup.clip.activeGradeSpec)
            exoPlayer.seekTo(lookup.clipIndex, lookup.offsetInTrimmedSourceMs)
        }
    }

    val togglePlayPause: () -> Unit = {
        if (clips.isNotEmpty()) {
            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
        }
    }

    val multiVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                pushUndo()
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
                if (wasEmpty || selectedClipId == null) selectedClipId = newClips.first().id
                savedFilePath = null
            }
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                pushUndo()
                val (name, dur) = readAudioMetadata(context, uri)
                audioClips = audioClips + AudioTrackClip(uri = uri, name = name, durationMs = dur, startTimelineMs = globalPlayheadMs)
                savedFilePath = null
            }
        }
    }

    val overlayPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                pushUndo()
                val isVid = context.contentResolver.getType(uri)?.startsWith("video") == true
                val name = readDisplayName(context, uri, if (isVid) "Video Overlay" else "Photo")
                val start = globalPlayheadMs
                val end = (start + 4000L).coerceAtMost(totalDurationMs.coerceAtLeast(4000L))
                val item = OverlayTrackClip(uri = uri, name = name, isVideo = isVid, startMs = start, endMs = end)
                decodeOverlayBitmap(context, uri, isVid)?.let { bmp ->
                    overlayBitmaps = overlayBitmaps + (item.id to bmp)
                }
                overlayClips = overlayClips + item
                savedFilePath = null
            }
        }
    }

    val launchAddClips: () -> Unit = {
        multiVideoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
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
                if (splitSourceMs - target.trimStartMs < 250L || target.trimEndMs - splitSourceMs < 250L) {
                    Toast.makeText(context, "Playhead too close to edge", Toast.LENGTH_SHORT).show()
                } else {
                    pushUndo()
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
                pushUndo()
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
                pushUndo()
                val updated = clips.toMutableList().apply { removeAt(idx) }
                clips = updated
                selectedClipId = when {
                    updated.isEmpty() -> null
                    idx < updated.size -> updated[idx].id
                    else -> updated.last().id
                }
                if (updated.isEmpty()) activeBottomTool = BottomTool.NONE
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
                stickerClips = stickerClips,
                captionClips = captionClips,
                overlayClips = overlayClips,
                overlayBitmaps = overlayBitmaps,
                stickerBitmaps = stickerBitmaps,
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
            .background(MyCutBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Header Bar (matches recording: <, Logo+MyCut, Undo, Aspect/Grid, Check, Export pill)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        if (activeBottomTool != BottomTool.NONE) {
                            activeBottomTool = BottomTool.NONE
                        } else if (isFullscreenPreview) {
                            isFullscreenPreview = false
                        }
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MyCutTextPrimary, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(4.dp))
                Surface(
                    color = Color(0xFF1F2335),
                    shape = RoundedCornerShape(7.dp),
                    modifier = Modifier.size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.ContentCut, contentDescription = null, tint = MyCutAccent, modifier = Modifier.size(14.dp))
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text("MyCut", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MyCutTextPrimary)
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(
                    onClick = {
                        if (undoStack.isNotEmpty()) {
                            redoStack = (redoStack + currentSnapshot()).takeLast(30)
                            val prev = undoStack.last()
                            undoStack = undoStack.dropLast(1)
                            restoreSnapshot(prev)
                        }
                    },
                    enabled = undoStack.isNotEmpty(),
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo",
                        tint = if (undoStack.isNotEmpty()) MyCutTextPrimary else MyCutTextSecondary.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = {
                        if (redoStack.isNotEmpty()) {
                            undoStack = (undoStack + currentSnapshot()).takeLast(30)
                            val next = redoStack.last()
                            redoStack = redoStack.dropLast(1)
                            restoreSnapshot(next)
                        }
                    },
                    enabled = redoStack.isNotEmpty(),
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = "Redo",
                        tint = if (redoStack.isNotEmpty()) MyCutTextPrimary else MyCutTextSecondary.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = {
                        activeBottomTool = if (activeBottomTool == BottomTool.LAYOUT) BottomTool.NONE else BottomTool.LAYOUT
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Rounded.GridView, contentDescription = "Layout", tint = MyCutTextPrimary, modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = { activeBottomTool = BottomTool.NONE },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = "Done", tint = MyCutTextPrimary, modifier = Modifier.size(18.dp))
                }

                Spacer(modifier = Modifier.width(4.dp))
                Button(
                    onClick = startExport,
                    enabled = clips.isNotEmpty() && !isExporting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black,
                        disabledContainerColor = MyCutSurfaceAlt,
                        disabledContentColor = MyCutTextSecondary
                    ),
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 5.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(color = MyCutAccent, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("$exportProgress%", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Text("Export", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Resizable Workspace
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val totalH = maxHeight
            val minFrac = 0.22f
            val maxFrac = 0.64f
            val activeFrac = if (isFullscreenPreview) 0.90f else previewHeightFrac.coerceIn(minFrac, maxFrac)
            val previewHeight = totalH * activeFrac
            val framePercent = ((previewHeightFrac / 0.46f) * 100f).roundToInt()

            Column(modifier = Modifier.fillMaxSize()) {
                // Preview Container with TextureView PlayerView + Background + Overlays + Frame % badge
                val bgTint = Color(selectedClip?.background?.colorHex ?: 0xFF000000)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(previewHeight)
                        .background(bgTint)
                        .pointerInput(previewHeightFrac) {
                            detectTransformGestures { _, _, zoom, _ ->
                                if (abs(zoom - 1f) > 0.01f && !isFullscreenPreview) {
                                    previewHeightFrac = (previewHeightFrac * zoom).coerceIn(minFrac, maxFrac)
                                }
                            }
                        }
                        .pointerInput(clips, isExporting) {
                            detectTapGestures(
                                onTap = { if (!isExporting) togglePlayPause() },
                                onDoubleTap = {
                                    if (!isFullscreenPreview) {
                                        previewHeightFrac = if (previewHeightFrac > 0.50f) 0.46f else 0.60f
                                    } else {
                                        isFullscreenPreview = false
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (clips.isEmpty()) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(20.dp)) {
                            Surface(color = MyCutAccent.copy(alpha = 0.14f), shape = CircleShape, modifier = Modifier.size(54.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = MyCutAccent, modifier = Modifier.size(26.dp))
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text("Import Video Clips", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MyCutTextPrimary)
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = launchAddClips,
                                colors = ButtonDefaults.buttonColors(containerColor = MyCutAccent, contentColor = Color.Black),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Rounded.Add, null)
                                Spacer(Modifier.width(6.dp))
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
                                    .rotate((selectedClip?.rotationDegrees ?: 0).toFloat()),
                                contentAlignment = Alignment.Center
                            ) {
                                AndroidView(
                                    factory = { ctx ->
                                        val view = LayoutInflater.from(ctx)
                                            .inflate(R.layout.mycut_player_view, null, false) as PlayerView
                                        view.useController = false
                                        view.resizeMode = if (aspectRatio == AspectRatioPreset.ORIGINAL) {
                                            AspectRatioFrameLayout.RESIZE_MODE_FIT
                                        } else {
                                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                        }
                                        view.player = exoPlayer
                                        view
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

                                LivePreviewOverlays(
                                    playheadMs = globalPlayheadMs,
                                    textClips = textClips,
                                    stickerClips = stickerClips,
                                    captionClips = captionClips,
                                    overlayClips = overlayClips,
                                    overlayBitmaps = overlayBitmaps,
                                    stickerBitmaps = stickerBitmaps
                                )
                            }
                        }
                    }

                    // Top-right Fullscreen toggle button
                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { isFullscreenPreview = !isFullscreenPreview }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isFullscreenPreview) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                contentDescription = "Fullscreen",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Bottom-right Frame % Pill
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MyCutBorder),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                previewHeightFrac = when {
                                    previewHeightFrac < 0.30f -> 0.33f // ~71%
                                    previewHeightFrac < 0.40f -> 0.46f // 100%
                                    previewHeightFrac < 0.55f -> 0.60f // Enlarged
                                    else -> 0.22f // 47%
                                }
                            }
                    ) {
                        Text(
                            text = "Frame $framePercent%",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = MyCutTextPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                if (!isFullscreenPreview) {
                    // Drag Handle for resizing Preview vs Timeline
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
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
                                .width(38.dp)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MyCutBorder)
                        )
                    }

                    if (isExporting) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)) {
                            LinearProgressIndicator(
                                progress = { exportProgress / 100f },
                                color = MyCutAccent,
                                trackColor = MyCutSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                            )
                            Text("Exporting MP4 via Media3 Transformer... $exportProgress%", fontSize = 10.sp, color = MyCutTextSecondary)
                        }
                    }

                    savedFilePath?.let { path ->
                        Text(
                            text = "Saved: $path",
                            fontSize = 10.sp,
                            color = MyCutAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                        )
                    }

                    // Transport Row (0:00.0 / 0:12.8 | Reset | White Play Circle | +)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${formatTimeMs(globalPlayheadMs)} / ${formatTimeMs(totalDurationMs)}",
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            color = MyCutTextPrimary
                        )

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            IconButton(
                                onClick = { seekGlobal(0L) },
                                enabled = clips.isNotEmpty() && !isExporting,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Restart", tint = MyCutTextSecondary, modifier = Modifier.size(18.dp))
                            }

                            Surface(
                                color = Color.White,
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = clips.isNotEmpty() && !isExporting, onClick = togglePlayPause)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "Play/Pause",
                                        tint = Color.Black,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Surface(
                                color = MyCutSurfaceAlt,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, MyCutBorder),
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = !isExporting, onClick = launchAddClips)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Add Clip", tint = MyCutTextPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    // Lower Area: either 5-Track Timeline OR Inline Studio Tool Panel
                    Box(modifier = Modifier.weight(1f)) {
                        when (activeBottomTool) {
                            BottomTool.NONE -> {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    // Clip summary + Timeline zoom bar (- 100% +) + "+ Clip Add"
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${clips.size} clip • Kul ${formatTimeMs(totalDurationMs)}",
                                            fontSize = 11.sp,
                                            color = MyCutTextSecondary
                                        )

                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            IconButton(
                                                onClick = { timelineZoom = (timelineZoom - 0.25f).coerceIn(0.4f, 3.0f) },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(Icons.Rounded.Remove, contentDescription = "Zoom Out", tint = MyCutTextSecondary, modifier = Modifier.size(14.dp))
                                            }
                                            Text(
                                                text = "${(timelineZoom * 100f).roundToInt()}%",
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = MyCutTextPrimary
                                            )
                                            IconButton(
                                                onClick = { timelineZoom = (timelineZoom + 0.25f).coerceIn(0.4f, 3.0f) },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(Icons.Rounded.Add, contentDescription = "Zoom In", tint = MyCutTextSecondary, modifier = Modifier.size(14.dp))
                                            }
                                        }

                                        Surface(
                                            color = MyCutSurfaceAlt,
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(1.dp, MyCutBorder),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable(enabled = !isExporting, onClick = launchAddClips)
                                        ) {
                                            Text(
                                                text = "+ Clip Add",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MyCutTextPrimary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    MultiTrackTimeline(
                                        clips = clips,
                                        selectedClipId = selectedClip?.id,
                                        thumbnails = thumbnails,
                                        audioClips = audioClips,
                                        textClips = textClips,
                                        stickerClips = stickerClips,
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
                                            previewHeightFrac = if (isTimelineExpanded) 0.28f else 0.46f
                                        },
                                        onScrubStart = { isScrubbing = true },
                                        onScrubTo = { target ->
                                            globalPlayheadMs = target
                                            seekGlobal(target)
                                        },
                                        onScrubEnd = { isScrubbing = false },
                                        onSelectClip = { clip, startGlobal ->
                                            selectedClipId = clip.id
                                            seekGlobal(startGlobal)
                                        },
                                        onAddVideoClip = launchAddClips,
                                        onAddAudioClip = { activeBottomTool = BottomTool.AUDIO },
                                        onRemoveAudioClip = { id -> pushUndo(); audioClips = audioClips.filterNot { it.id == id } },
                                        onAddTextClip = { showAddTextDialog = true },
                                        onRemoveTextClip = { id -> pushUndo(); textClips = textClips.filterNot { it.id == id } },
                                        onAddOverlayClip = {
                                            overlayPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                        },
                                        onRemoveOverlayClip = { id ->
                                            pushUndo()
                                            overlayClips = overlayClips.filterNot { it.id == id }
                                            overlayBitmaps = overlayBitmaps - id
                                        },
                                        onRemoveStickerClip = { id ->
                                            pushUndo()
                                            stickerClips = stickerClips.filterNot { it.id == id }
                                            stickerBitmaps = stickerBitmaps - id
                                        },
                                        onAddCaptionClip = { showAddCaptionDialog = true },
                                        onRemoveCaptionClip = { id -> pushUndo(); captionClips = captionClips.filterNot { it.id == id } }
                                    )
                                }
                            }

                            BottomTool.FILTERS, BottomTool.EFFECTS, BottomTool.STICKERS, BottomTool.AUDIO -> {
                                val kind = when (activeBottomTool) {
                                    BottomTool.FILTERS -> StoreKind.FILTERS
                                    BottomTool.EFFECTS -> StoreKind.EFFECTS
                                    BottomTool.STICKERS -> StoreKind.STICKERS
                                    else -> StoreKind.AUDIO
                                }
                                val clipLabel = if (selectedClip != null) "Clip ${selectedClipIndex + 1}" else "Project"
                                InlineStorePanel(
                                    storeKind = kind,
                                    clipLabel = clipLabel,
                                    activeFilter = selectedClip?.filter ?: ClipFilter.None,
                                    filterIntensity = selectedClip?.filterIntensity ?: 1f,
                                    activeEffect = selectedClip?.effect ?: ClipEffectSpec(),
                                    catalog = storeCatalogs[kind].orEmpty(),
                                    isLoadingCatalog = kind in loadingStores,
                                    catalogError = storeErrors[kind],
                                    downloaded = downloadedByKind[kind].orEmpty(),
                                    favoriteKeys = favoriteKeys,
                                    downloadProgressMap = downloadProgressMap,
                                    currentEndpoint = storeEndpoints[kind] ?: kind.defaultEndpoint,
                                    statusMessage = storeStatusMsg,
                                    onBackToTimeline = { activeBottomTool = BottomTool.NONE },
                                    onDone = { activeBottomTool = BottomTool.NONE },
                                    onRetryCatalog = { loadStoreCatalog(kind, null) },
                                    onSaveEndpoint = { url ->
                                        storeEndpoints = storeRepo.saveEndpoint(kind, url)
                                        loadStoreCatalog(kind, url)
                                    },
                                    onDownload = { item ->
                                        if (!downloadProgressMap.containsKey(item.id)) {
                                            scope.launch {
                                                downloadProgressMap = downloadProgressMap + (item.id to 0.05f)
                                                storeRepo.downloadItem(item) { p ->
                                                    downloadProgressMap = downloadProgressMap + (item.id to p)
                                                }.onSuccess { saved ->
                                                    downloadedByKind = downloadedByKind + (kind to storeRepo.loadDownloaded(kind))
                                                    storeStatusMsg = "${saved.name} download ho gaya — ab Lagao dabao."
                                                }.onFailure { err ->
                                                    storeStatusMsg = "Download fail: ${err.localizedMessage}"
                                                }
                                                downloadProgressMap = downloadProgressMap - item.id
                                            }
                                        }
                                    },
                                    onDeleteDownloaded = { id ->
                                        downloadedByKind = downloadedByKind + (kind to storeRepo.deleteDownloaded(kind, id))
                                        if (kind == StoreKind.FILTERS) {
                                            clips = clips.map { c ->
                                                if (c.filter is ClipFilter.CubeLut && c.filter.id == id) c.copy(filter = ClipFilter.None) else c
                                            }
                                        } else if (kind == StoreKind.EFFECTS) {
                                            clips = clips.map { c ->
                                                if (c.effect.id == id) c.copy(effect = ClipEffectSpec()) else c
                                            }
                                        }
                                    },
                                    onToggleFavorite = { key -> favoriteKeys = storeRepo.toggleFavoriteKey(key) },
                                    onApplyBasicFilter = { preset ->
                                        pushUndo()
                                        updateSelectedClip {
                                            if (preset == BasicFilterPreset.NONE) it.copy(filter = ClipFilter.None, filterIntensity = 1f)
                                            else it.copy(filter = ClipFilter.Basic(preset))
                                        }
                                    },
                                    onApplyBasicEffect = { effKind ->
                                        pushUndo()
                                        updateSelectedClip {
                                            it.copy(effect = ClipEffectSpec(id = effKind.id, name = effKind.label, kind = effKind, intensity = 0.75f))
                                        }
                                    },
                                    onApplyDownloaded = { item ->
                                        pushUndo()
                                        when (kind) {
                                            StoreKind.FILTERS -> {
                                                updateSelectedClip {
                                                    it.copy(
                                                        filter = ClipFilter.CubeLut(item.id, item.name, item.localPath),
                                                        filterIntensity = item.defaultIntensity
                                                    )
                                                }
                                                storeStatusMsg = "${item.name} filter lag gaya!"
                                            }
                                            StoreKind.EFFECTS -> {
                                                val effKind = EffectKind.fromKindString(item.effectKind ?: item.id)
                                                updateSelectedClip {
                                                    it.copy(
                                                        effect = ClipEffectSpec(
                                                            id = item.id,
                                                            name = item.name,
                                                            kind = effKind,
                                                            intensity = item.defaultIntensity
                                                        )
                                                    )
                                                }
                                                storeStatusMsg = "${item.name} effect lag gaya!"
                                            }
                                            StoreKind.STICKERS -> {
                                                scope.launch {
                                                    val start = globalPlayheadMs
                                                    val end = (start + 4000L).coerceAtMost(totalDurationMs.coerceAtLeast(4000L))
                                                    val st = StickerTrackClip(
                                                        name = item.name,
                                                        svgPath = item.localPath,
                                                        startMs = start,
                                                        endMs = end
                                                    )
                                                    decodeSvgToBitmap(context, item.localPath)?.let { bmp ->
                                                        stickerBitmaps = stickerBitmaps + (st.id to bmp)
                                                    }
                                                    stickerClips = stickerClips + st
                                                    storeStatusMsg = "${item.name} sticker preview par lag gaya!"
                                                }
                                            }
                                            StoreKind.AUDIO -> {
                                                val durMs = (item.durationSec * 1000f).toLong().coerceAtLeast(3000L)
                                                audioClips = audioClips + AudioTrackClip(
                                                    uri = Uri.fromFile(File(item.localPath)),
                                                    name = item.name,
                                                    durationMs = durMs,
                                                    startTimelineMs = globalPlayheadMs
                                                )
                                                storeStatusMsg = "${item.name} audio track par lag gaya!"
                                            }
                                        }
                                    },
                                    onIntensityChanged = { newInt ->
                                        if (kind == StoreKind.FILTERS) {
                                            updateSelectedClip { it.copy(filterIntensity = newInt.coerceIn(0f, 1f)) }
                                        } else if (kind == StoreKind.EFFECTS) {
                                            updateSelectedClip { it.copy(effect = it.effect.copy(intensity = newInt.coerceIn(0f, 1f))) }
                                        }
                                    },
                                    onImportLocalAudioOrSticker = {
                                        if (kind == StoreKind.AUDIO) audioPicker.launch("audio/*")
                                    }
                                )
                            }

                            BottomTool.ADJUST -> {
                                selectedClip?.let { clip ->
                                    InlineAdjustPanel(
                                        clipIndex = selectedClipIndex,
                                        adjustments = clip.adjustments,
                                        onUpdate = { updated -> updateSelectedClip { it.copy(adjustments = updated) } },
                                        onResetAll = {
                                            pushUndo()
                                            updateSelectedClip { it.copy(adjustments = ColorAdjustments()) }
                                        },
                                        onBackToTimeline = { activeBottomTool = BottomTool.NONE },
                                        onDone = { activeBottomTool = BottomTool.NONE }
                                    )
                                }
                            }

                            BottomTool.EDIT -> {
                                selectedClip?.let { clip ->
                                    InlineEditPanel(
                                        clip = clip,
                                        onUpdateTrim = { s, e ->
                                            updateSelectedClip {
                                                val minSpan = 300L
                                                val safeS = s.coerceIn(0L, (it.sourceDurationMs - minSpan).coerceAtLeast(0L))
                                                val safeE = e.coerceIn(safeS + minSpan, it.sourceDurationMs.coerceAtLeast(minSpan))
                                                it.copy(trimStartMs = safeS, trimEndMs = safeE)
                                            }
                                        },
                                        onSplit = splitSelectedClipAtPlayhead,
                                        onSetSpeed = { spd -> pushUndo(); updateSelectedClip { it.copy(speed = spd) } },
                                        onRotate90 = { pushUndo(); updateSelectedClip { it.copy(rotationDegrees = (it.rotationDegrees + 90) % 360) } },
                                        onToggleFlip = { pushUndo(); updateSelectedClip { it.copy(flipHorizontal = !it.flipHorizontal) } },
                                        onToggleMute = { pushUndo(); updateSelectedClip { it.copy(muted = !it.muted) } },
                                        onDuplicate = duplicateSelectedClip,
                                        onDelete = deleteSelectedClip,
                                        onBackToTimeline = { activeBottomTool = BottomTool.NONE },
                                        onDone = { activeBottomTool = BottomTool.NONE }
                                    )
                                }
                            }

                            BottomTool.ASPECT_RATIO -> {
                                InlineAspectRatioPanel(
                                    currentRatio = aspectRatio,
                                    onSelect = { pushUndo(); aspectRatio = it; savedFilePath = null },
                                    onBackToTimeline = { activeBottomTool = BottomTool.NONE },
                                    onDone = { activeBottomTool = BottomTool.NONE }
                                )
                            }

                            BottomTool.CROP -> {
                                selectedClip?.let { clip ->
                                    InlineCropPanel(
                                        crop = clip.crop,
                                        onUpdate = { c -> updateSelectedClip { it.copy(crop = c) } },
                                        onBackToTimeline = { activeBottomTool = BottomTool.NONE },
                                        onDone = { activeBottomTool = BottomTool.NONE }
                                    )
                                }
                            }

                            else -> {
                                selectedClip?.let { clip ->
                                    val clipStart = TimelineMath.clipStartTimelineMs(clips, selectedClipIndex)
                                    val playInClip = ((globalPlayheadMs - clipStart) * clip.safeSpeed).toLong()
                                    InlineSimpleToolPanel(
                                        tool = activeBottomTool,
                                        clip = clip,
                                        playheadInClipMs = playInClip,
                                        previewHeightFrac = previewHeightFrac,
                                        isTimelineExpanded = isTimelineExpanded,
                                        onUpdateClip = { fn -> pushUndo(); updateSelectedClip(fn) },
                                        onAddText = { showAddTextDialog = true },
                                        onAddOverlay = {
                                            overlayPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                                        },
                                        onAddCaption = { showAddCaptionDialog = true },
                                        onSetPreviewFrac = { f -> previewHeightFrac = f },
                                        onToggleExpandTimeline = {
                                            isTimelineExpanded = !isTimelineExpanded
                                            previewHeightFrac = if (isTimelineExpanded) 0.28f else 0.46f
                                        },
                                        onBackToTimeline = { activeBottomTool = BottomTool.NONE },
                                        onDone = { activeBottomTool = BottomTool.NONE }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Studio Toolbar (all 18 tools matching recording: Edit, Audio, Text, Stickers, Effects, Aspect ratio, Filters, Adjust, Crop, Enhance, Colour, Overlay, Transition, Keyframes, Captions, Background, Smart, Layout)
        if (!isFullscreenPreview) {
            StudioBottomToolbar(
                hasClips = clips.isNotEmpty() && !isExporting,
                activeTool = activeBottomTool,
                onSelectTool = { tool ->
                    activeBottomTool = if (activeBottomTool == tool) BottomTool.NONE else tool
                }
            )
        }
    }

    if (showAddTextDialog) {
        AddTrackTextDialog(
            title = "Add Text",
            placeholder = "Enter text overlay...",
            onDismiss = { showAddTextDialog = false },
            onConfirm = { txt ->
                pushUndo()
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
            title = "Add Caption",
            placeholder = "Enter subtitle text...",
            onDismiss = { showAddCaptionDialog = false },
            onConfirm = { txt ->
                pushUndo()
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
    stickerClips: List<StickerTrackClip>,
    captionClips: List<CaptionTrackClip>,
    overlayClips: List<OverlayTrackClip>,
    overlayBitmaps: Map<String, Bitmap>,
    stickerBitmaps: Map<String, Bitmap>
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

        stickerClips.forEach { st ->
            if (playheadMs in st.startMs..st.endMs) {
                val bmp = stickerBitmaps[st.id]
                val xOff = (wPx * st.xFraction - (wPx * st.scale) / 2f).roundToInt()
                val yOff = (hPx * st.yFraction - (wPx * st.scale) / 2f).roundToInt()
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = st.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .offset { IntOffset(xOff, yOff) }
                            .width(maxWidth * st.scale.coerceIn(0.12f, 0.6f))
                    )
                } else {
                    Text(
                        text = st.emoji,
                        fontSize = 32.sp,
                        modifier = Modifier.offset { IntOffset(xOff, yOff) }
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
private fun StudioBottomToolbar(
    hasClips: Boolean,
    activeTool: BottomTool,
    onSelectTool: (BottomTool) -> Unit
) {
    val tools: List<Pair<BottomTool, ImageVector>> = listOf(
        BottomTool.EDIT to Icons.Rounded.ContentCut,
        BottomTool.AUDIO to Icons.Rounded.MusicNote,
        BottomTool.TEXT to Icons.Rounded.TextFields,
        BottomTool.STICKERS to Icons.Rounded.SentimentSatisfied,
        BottomTool.EFFECTS to Icons.Rounded.AutoAwesome,
        BottomTool.ASPECT_RATIO to Icons.Rounded.AspectRatio,
        BottomTool.FILTERS to Icons.Rounded.PhotoFilter,
        BottomTool.ADJUST to Icons.Rounded.Tune,
        BottomTool.CROP to Icons.Rounded.Crop,
        BottomTool.ENHANCE to Icons.Rounded.AutoFixHigh,
        BottomTool.COLOUR to Icons.Rounded.Palette,
        BottomTool.OVERLAY to Icons.Rounded.Layers,
        BottomTool.TRANSITION to Icons.Rounded.CompareArrows,
        BottomTool.KEYFRAMES to Icons.Rounded.Diamond,
        BottomTool.CAPTIONS to Icons.Rounded.ClosedCaption,
        BottomTool.BACKGROUND to Icons.Rounded.Wallpaper,
        BottomTool.SMART to Icons.Rounded.Lightbulb,
        BottomTool.LAYOUT to Icons.Rounded.Dashboard
    )

    Surface(
        color = Color(0xFF0B0C10),
        border = BorderStroke(1.dp, MyCutBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tools.forEach { (tool, icon) ->
                val enabled = hasClips || tool in setOf(BottomTool.AUDIO, BottomTool.STICKERS, BottomTool.LAYOUT)
                val selected = activeTool == tool
                val tint = when {
                    !enabled -> MyCutTextSecondary.copy(alpha = 0.38f)
                    selected -> MyCutAccent
                    else -> MyCutTextPrimary
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = enabled) { onSelectTool(tool) }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Icon(icon, contentDescription = tool.label, tint = tint, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = tool.label,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = tint,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
