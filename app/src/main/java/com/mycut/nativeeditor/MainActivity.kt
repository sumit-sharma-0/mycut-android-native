package com.mycut.nativeeditor

import android.net.Uri
import android.os.Bundle
import android.os.Environment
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.io.File

private val MyCutBackground = Color(0xFF09090C)
private val MyCutSurface = Color(0xFF13131A)
private val MyCutSurfaceBorder = Color(0xFF23232F)
private val MyCutAccent = Color(0xFF00E0B8)
private val MyCutTextPrimary = Color(0xFFF5F6FA)
private val MyCutTextSecondary = Color(0xFF9498A6)

private val MyCutColorScheme = darkColorScheme(
    primary = MyCutAccent,
    onPrimary = Color(0xFF041411),
    background = MyCutBackground,
    onBackground = MyCutTextPrimary,
    surface = MyCutSurface,
    onSurface = MyCutTextPrimary,
    surfaceVariant = Color(0xFF1C1C26),
    onSurfaceVariant = MyCutTextSecondary
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = MyCutColorScheme) {
                MyCutPhaseOneScreen()
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun MyCutPhaseOneScreen() {
    val context = LocalContext.current

    var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var isExporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableIntStateOf(0) }
    var activeTransformer by remember { mutableStateOf<Transformer?>(null) }
    var savedFilePath by remember { mutableStateOf<String?>(null) }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ALL
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activeTransformer?.cancel()
            exoPlayer.release()
        }
    }

    LaunchedEffect(selectedVideoUri) {
        val uri = selectedVideoUri
        if (uri != null) {
            exoPlayer.setMediaItem(MediaItem.fromUri(uri))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        } else {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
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

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedVideoUri = uri
            savedFilePath = null
        }
    }

    val launchVideoPicker: () -> Unit = {
        videoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
    }

    val startExport: () -> Unit = {
        val sourceUri = selectedVideoUri
        if (sourceUri != null && !isExporting) {
            exoPlayer.pause()
            isExporting = true
            exportProgress = 0
            savedFilePath = null

            val exportDir = File(
                context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir,
                "MyCutNative"
            ).apply { mkdirs() }
            val outputFile = File(exportDir, "MyCutNative_${System.currentTimeMillis()}.mp4")

            val transformer = Transformer.Builder(context)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setAudioMimeType(MimeTypes.AUDIO_AAC)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        isExporting = false
                        exportProgress = 100
                        activeTransformer = null
                        savedFilePath = outputFile.absolutePath
                        Toast.makeText(
                            context,
                            "Exported MP4: ${outputFile.absolutePath}",
                            Toast.LENGTH_LONG
                        ).show()
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        outputFile.delete()
                        isExporting = false
                        activeTransformer = null
                        Toast.makeText(
                            context,
                            "Export failed: ${exportException.localizedMessage ?: exportException.errorCodeName}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                })
                .build()

            activeTransformer = transformer
            val editedItem = EditedMediaItem.Builder(MediaItem.fromUri(sourceUri)).build()
            transformer.start(editedItem, outputFile.absolutePath)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MyCutBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "MyCutNative",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MyCutTextPrimary
                )
                Text(
                    text = "Native Media3 Editor • Phase 1",
                    fontSize = 12.sp,
                    color = MyCutAccent
                )
            }

            OutlinedButton(
                onClick = launchVideoPicker,
                enabled = !isExporting,
                border = BorderStroke(1.dp, MyCutSurfaceBorder),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VideoLibrary,
                    contentDescription = null,
                    tint = MyCutAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (selectedVideoUri == null) "Import" else "Change",
                    color = MyCutTextPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Live ExoPlayer Preview Area
        Surface(
            color = MyCutSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MyCutSurfaceBorder),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (selectedVideoUri == null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            color = MyCutAccent.copy(alpha = 0.14f),
                            shape = CircleShape,
                            modifier = Modifier.size(68.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.VideoLibrary,
                                    contentDescription = null,
                                    tint = MyCutAccent,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No Video Selected",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MyCutTextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Import a video from your gallery to preview with ExoPlayer and export via Media3 Transformer.",
                            fontSize = 13.sp,
                            color = MyCutTextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = launchVideoPicker,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MyCutAccent,
                                contentColor = Color(0xFF041411)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.VideoLibrary, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Import Video", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = true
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
                        .clip(RoundedCornerShape(16.dp))
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isExporting) {
            LinearProgressIndicator(
                progress = { exportProgress / 100f },
                color = MyCutAccent,
                trackColor = MyCutSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Exporting MP4 via Media3 Transformer... $exportProgress%",
                fontSize = 12.sp,
                color = MyCutTextSecondary
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        savedFilePath?.let { path ->
            Surface(
                color = MyCutSurface,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MyCutAccent.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Saved: $path",
                    fontSize = 12.sp,
                    color = MyCutAccent,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Bottom Action Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = launchVideoPicker,
                enabled = !isExporting,
                border = BorderStroke(1.dp, MyCutSurfaceBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VideoLibrary,
                    contentDescription = null,
                    tint = MyCutTextPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Import Video", color = MyCutTextPrimary)
            }

            Button(
                onClick = startExport,
                enabled = selectedVideoUri != null && !isExporting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MyCutAccent,
                    contentColor = Color(0xFF041411),
                    disabledContainerColor = MyCutSurface,
                    disabledContentColor = MyCutTextSecondary
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                if (isExporting) {
                    CircularProgressIndicator(
                        color = MyCutAccent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Exporting...")
                } else {
                    Icon(Icons.Rounded.Download, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export MP4", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
