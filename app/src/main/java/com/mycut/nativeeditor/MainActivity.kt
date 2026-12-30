package com.mycut.nativeeditor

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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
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
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
    val lutRepo = remember(context) { LutStoreRepository(context.applicationContext) }

    var clips by remember { mutableStateOf<List<VideoClip>>(emptyList()) }
    var selectedClipId by remember { mutableStateOf<String?>(null) }
    var activeTool by remember { mutableStateOf(EditorToolPanel.NONE) }
    var showFiltersSheet by remember { mutableStateOf(false) }

    var isPlaying by remember { mutableStateOf(false) }
    var globalPlayheadMs by remember { mutableLongStateOf(0L) }
    var isScrubbing by remember { mutableStateOf(false) }

    var isExporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableIntStateOf(0) }
    var activeTransformer by remember { mutableStateOf<Transformer?>(null) }
    var savedFilePath by remember { mutableStateOf<String?>(null) }

    // LUT Store & Offline Cache State
    var storeCatalog by remember { mutableStateOf<List<StoreLutItem>>(emptyList()) }
    var isLoadingCatalog by remember { mutableStateOf(false) }
    var catalogError by remember { mutableStateOf<String?>(null) }
    var downloadedLuts by remember { mutableStateOf(lutRepo.loadDownloadedLuts()) }
    var downloadProgressMap by remember { mutableStateOf<Map<String, Float>>(emptyMap()) }

    val totalDurationMs = remember(clips) { TimelineMath.totalDurationMs(clips) }
    val selectedClip = remember(clips, selectedClipId) {
        clips.firstOrNull { it.id == selectedClipId } ?: clips.firstOrNull()
    }

    val previewFilterRef = remember { AtomicReference(ActiveFilterSpec()) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    var redrawPending by remember { mutableStateOf(false) }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ALL
            setVideoEffects(listOf(FilterGlEffect { previewFilterRef.get() }))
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
                    previewFilterRef.set(active.activeFilterSpec)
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
            previewFilterRef.set(ActiveFilterSpec())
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
        previewFilterRef.set(clips[startIndex].activeFilterSpec)
        exoPlayer.setMediaItems(mediaItems, startIndex, startOffsetSourceMs)
        exoPlayer.playbackParameters = PlaybackParameters(clips[startIndex].safeSpeed)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = wasPlaying
    }

    // Sync active clip speed & filter live to ExoPlayer GL pipeline
    LaunchedEffect(clips.map { Triple(it.id, it.safeSpeed, it.activeFilterSpec) }) {
        val idx = exoPlayer.currentMediaItemIndex
        if (idx in clips.indices) {
            val playingClip = clips[idx]
            exoPlayer.playbackParameters = PlaybackParameters(playingClip.safeSpeed)
            previewFilterRef.set(playingClip.activeFilterSpec)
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
            previewFilterRef.set(lookup.clip.activeFilterSpec)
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

    val multiVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val newClips = uris.map { uri ->
                    val meta = readVideoMetadata(context, uri)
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
                Toast.makeText(
                    context,
                    "Move playhead inside the selected clip to split",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                val offsetTimeline = globalPlayheadMs - clipStartGlobal
                val splitSourceMs = target.trimStartMs + (offsetTimeline * target.safeSpeed).toLong()
                val minPartSourceMs = 250L
                if (splitSourceMs - target.trimStartMs < minPartSourceMs ||
                    target.trimEndMs - splitSourceMs < minPartSourceMs
                ) {
                    Toast.makeText(
                        context,
                        "Playhead is too close to clip edge to split",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    val firstPart = target.copy(
                        id = UUID.randomUUID().toString(),
                        trimEndMs = splitSourceMs
                    )
                    val secondPart = target.copy(
                        id = UUID.randomUUID().toString(),
                        trimStartMs = splitSourceMs
                    )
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
                onCompleted = { outputFile ->
                    isExporting = false
                    exportProgress = 100
                    activeTransformer = null
                    savedFilePath = outputFile.absolutePath
                    Toast.makeText(
                        context,
                        "Saved MP4: ${outputFile.absolutePath}",
                        Toast.LENGTH_LONG
                    ).show()
                },
                onError = { message ->
                    isExporting = false
                    activeTransformer = null
                    Toast.makeText(
                        context,
                        "Export failed: $message",
                        Toast.LENGTH_LONG
                    ).show()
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
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "MyCutNative",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = MyCutTextPrimary
                )
                Text(
                    text = "Native Media3 Studio",
                    fontSize = 11.sp,
                    color = MyCutAccent
                )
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
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                if (isExporting) {
                    CircularProgressIndicator(
                        color = MyCutAccent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("$exportProgress%", fontWeight = FontWeight.SemiBold)
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Video Preview Surface
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 12.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MyCutSurface)
                .border(1.dp, MyCutSurfaceBorder, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (clips.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Surface(
                        color = MyCutAccent.copy(alpha = 0.14f),
                        shape = CircleShape,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.VideoLibrary,
                                contentDescription = null,
                                tint = MyCutAccent,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Import Video Clips",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MyCutTextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Select videos to trim, split, grade with 3D LUTs, and export as MP4.",
                        fontSize = 13.sp,
                        color = MyCutTextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = launchAddClips,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MyCutAccent,
                            contentColor = Color(0xFF041411)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Clips", fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            setBackgroundColor(android.graphics.Color.parseColor("#09090C"))
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            player = exoPlayer
                        }
                    },
                    update = { view ->
                        if (view.player !== exoPlayer) {
                            view.player = exoPlayer
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(enabled = !isExporting, onClick = togglePlayPause)
                )
            }
        }

        if (isExporting) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                LinearProgressIndicator(
                    progress = { exportProgress / 100f },
                    color = MyCutAccent,
                    trackColor = MyCutSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Exporting timeline via Media3 Transformer... $exportProgress%",
                    fontSize = 11.sp,
                    color = MyCutTextSecondary
                )
            }
        }

        savedFilePath?.let { path ->
            Text(
                text = "Saved: $path",
                fontSize = 11.sp,
                color = MyCutAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        // Custom Play/Pause + Time Display + Playhead Slider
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

        // Horizontal Scrollable Timeline Bar + "+ Add Clip" Button
        TimelineBarSection(
            clips = clips,
            selectedClipId = selectedClip?.id,
            globalPlayheadMs = globalPlayheadMs,
            enabled = !isExporting,
            onSelectClip = { clip, clipStartGlobalMs ->
                selectedClipId = clip.id
                seekGlobal(clipStartGlobalMs)
            },
            onAddClipClick = launchAddClips
        )

        // Contextual Edit Panel (Trim or Speed)
        if (selectedClip != null) {
            when (activeTool) {
                EditorToolPanel.TRIM -> {
                    TrimPanel(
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
                }
                EditorToolPanel.SPEED -> {
                    SpeedPanel(
                        currentSpeed = selectedClip.safeSpeed,
                        onSpeedSelected = { speed ->
                            updateSelectedClip { it.copy(speed = speed) }
                        }
                    )
                }
                EditorToolPanel.NONE -> Unit
            }
        }

        // Bottom Toolbar (Trim, Split, Speed, Filters, Duplicate, Delete)
        BottomEditToolbar(
            hasSelection = selectedClip != null && !isExporting,
            activeTool = activeTool,
            hasFilterActive = selectedClip?.filter?.isActive == true,
            onToggleTrim = {
                activeTool = if (activeTool == EditorToolPanel.TRIM) EditorToolPanel.NONE else EditorToolPanel.TRIM
            },
            onSplit = splitSelectedClipAtPlayhead,
            onToggleSpeed = {
                activeTool = if (activeTool == EditorToolPanel.SPEED) EditorToolPanel.NONE else EditorToolPanel.SPEED
            },
            onOpenFilters = {
                activeTool = EditorToolPanel.NONE
                showFiltersSheet = true
            },
            onDuplicate = duplicateSelectedClip,
            onDelete = deleteSelectedClip
        )
    }

    if (showFiltersSheet && selectedClip != null) {
        FiltersBottomSheet(
            clip = selectedClip,
            storeCatalog = storeCatalog,
            isLoadingCatalog = isLoadingCatalog,
            catalogError = catalogError,
            downloadedLuts = downloadedLuts,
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
                                Toast.makeText(
                                    context,
                                    "Download failed: ${err.localizedMessage ?: "Invalid .cube LUT"}",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                    }
                }
            },
            onDeleteDownloadedLut = { lutId ->
                downloadedLuts = lutRepo.deleteDownloadedLut(lutId)
                clips = clips.map { c ->
                    if (c.filter is ClipFilter.CubeLut && c.filter.id == lutId) {
                        c.copy(filter = ClipFilter.None, filterIntensity = 1.0f)
                    } else {
                        c
                    }
                }
            },
            onIntensityChanged = { newIntensity ->
                updateSelectedClip { it.copy(filterIntensity = newIntensity.coerceIn(0f, 1f)) }
            }
        )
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
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onTogglePlayPause,
            enabled = enabled
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = if (enabled) MyCutAccent else MyCutTextSecondary,
                modifier = Modifier.size(28.dp)
            )
        }

        Text(
            text = "${formatTimeMs(playheadMs)} / ${formatTimeMs(totalDurationMs)}",
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            color = MyCutTextPrimary
        )

        Spacer(modifier = Modifier.width(10.dp))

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
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TimelineBarSection(
    clips: List<VideoClip>,
    selectedClipId: String?,
    globalPlayheadMs: Long,
    enabled: Boolean,
    onSelectClip: (VideoClip, Long) -> Unit,
    onAddClipClick: () -> Unit
) {
    Surface(
        color = MyCutSurface,
        shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
        border = BorderStroke(1.dp, MyCutSurfaceBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Timeline (${clips.size} clip${if (clips.size == 1) "" else "s"})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MyCutTextSecondary
                )

                OutlinedButton(
                    onClick = onAddClipClick,
                    enabled = enabled,
                    border = BorderStroke(1.dp, MyCutAccent.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = MyCutAccent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Add Clip",
                        fontSize = 12.sp,
                        color = MyCutAccent,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (clips.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MyCutSurfaceElevated.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tap + Add Clip to build your timeline",
                        fontSize = 12.sp,
                        color = MyCutTextSecondary
                    )
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(clips, key = { _, clip -> clip.id }) { index, clip ->
                        val startGlobalMs = TimelineMath.clipStartTimelineMs(clips, index)
                        val endGlobalMs = startGlobalMs + clip.timelineDurationMs
                        val isSelected = clip.id == selectedClipId
                        val isPlayheadInside = globalPlayheadMs in startGlobalMs..endGlobalMs &&
                            (globalPlayheadMs < endGlobalMs || index == clips.lastIndex)
                        val playheadFraction = if (isPlayheadInside && clip.timelineDurationMs > 0L) {
                            ((globalPlayheadMs - startGlobalMs).toFloat() / clip.timelineDurationMs.toFloat())
                                .coerceIn(0f, 1f)
                        } else {
                            0f
                        }

                        val cardWidthDp = ((clip.timelineDurationMs / 1000f) * 28f)
                            .coerceIn(104f, 240f).dp

                        Surface(
                            color = if (isSelected) MyCutSurfaceElevated else MyCutBackground,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MyCutAccent else MyCutSurfaceBorder
                            ),
                            modifier = Modifier
                                .width(cardWidthDp)
                                .height(72.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = enabled) {
                                    onSelectClip(clip, startGlobalMs)
                                }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "#${index + 1} ${clip.name}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MyCutTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (abs(clip.safeSpeed - 1.0f) > 0.02f) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${clip.safeSpeed}x",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MyCutAccent
                                        )
                                    }
                                }

                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = formatTimeMs(clip.timelineDurationMs),
                                            fontSize = 10.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = MyCutTextSecondary
                                        )
                                        if (clip.filter.isActive) {
                                            Text(
                                                text = clip.filter.displayName,
                                                fontSize = 9.sp,
                                                color = MyCutAccent,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(start = 6.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(MyCutSurfaceBorder)
                                    ) {
                                        if (isPlayheadInside) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(playheadFraction.coerceAtLeast(0.05f))
                                                    .fillMaxHeight()
                                                    .background(MyCutAccent)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrimPanel(
    clip: VideoClip,
    onTrimChanged: (Long, Long) -> Unit
) {
    Surface(
        color = MyCutSurfaceElevated,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Trim Clip",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MyCutTextPrimary
                )
                Text(
                    text = "${formatTimeMs(clip.trimStartMs)} – ${formatTimeMs(clip.trimEndMs)} (${formatTimeMs(clip.trimmedSourceDurationMs)})",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MyCutAccent
                )
            }
            RangeSlider(
                value = clip.trimStartMs.toFloat()..clip.trimEndMs.toFloat(),
                onValueChange = { range ->
                    onTrimChanged(range.start.toLong(), range.endInclusive.toLong())
                },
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
    Surface(
        color = MyCutSurfaceElevated,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Speed",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MyCutTextPrimary
            )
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
    onToggleTrim: () -> Unit,
    onSplit: () -> Unit,
    onToggleSpeed: () -> Unit,
    onOpenFilters: () -> Unit,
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
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ToolbarActionItem(
                icon = Icons.Rounded.Tune,
                label = "Trim",
                selected = activeTool == EditorToolPanel.TRIM,
                enabled = hasSelection,
                onClick = onToggleTrim
            )
            ToolbarActionItem(
                icon = Icons.Rounded.ContentCut,
                label = "Split",
                selected = false,
                enabled = hasSelection,
                onClick = onSplit
            )
            ToolbarActionItem(
                icon = Icons.Rounded.Speed,
                label = "Speed",
                selected = activeTool == EditorToolPanel.SPEED,
                enabled = hasSelection,
                onClick = onToggleSpeed
            )
            ToolbarActionItem(
                icon = Icons.Rounded.AutoAwesome,
                label = "Filters",
                selected = hasFilterActive,
                enabled = hasSelection,
                onClick = onOpenFilters
            )
            ToolbarActionItem(
                icon = Icons.Rounded.ContentCopy,
                label = "Copy",
                selected = false,
                enabled = hasSelection,
                onClick = onDuplicate
            )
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
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = contentColor
        )
    }
}
