package com.mycut.nativeeditor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewTimeline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.SvgDecoder
import coil.request.ImageRequest
import java.io.File
import kotlin.math.roundToInt

private val StBg = Color(0xFF0E0F15)
private val StCard = Color(0xFF171822)
private val StBorder = Color(0xFF282938)
private val StAccent = Color(0xFF00E0B8)
private val StHeart = Color(0xFFF43F5E)
private val StDanger = Color(0xFFFF5C6C)
private val StTextPrimary = Color(0xFFF5F6FA)
private val StTextSecondary = Color(0xFF9498A6)

@Composable
fun InlineStorePanel(
    storeKind: StoreKind,
    clipLabel: String,
    activeFilter: ClipFilter,
    filterIntensity: Float,
    activeEffect: ClipEffectSpec,
    catalog: List<StoreCatalogItem>,
    isLoadingCatalog: Boolean,
    catalogError: String?,
    downloaded: List<DownloadedStoreItem>,
    favoriteKeys: Set<String>,
    downloadProgressMap: Map<String, Float>,
    currentEndpoint: String,
    statusMessage: String?,
    onBackToTimeline: () -> Unit,
    onDone: () -> Unit,
    onRetryCatalog: () -> Unit,
    onSaveEndpoint: (String) -> Unit,
    onDownload: (StoreCatalogItem) -> Unit,
    onDeleteDownloaded: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onApplyBasicFilter: (BasicFilterPreset) -> Unit,
    onApplyBasicEffect: (EffectKind) -> Unit,
    onApplyDownloaded: (DownloadedStoreItem) -> Unit,
    onIntensityChanged: (Float) -> Unit,
    onImportLocalAudioOrSticker: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val svgLoader = remember(context) {
        ImageLoader.Builder(context)
            .components { add(SvgDecoder.Factory()) }
            .build()
    }

    var selectedTab by remember(storeKind) { mutableIntStateOf(1) } // Store tab by default like recording, or Basic
    var searchQuery by remember(storeKind) { mutableStateOf("") }
    var selectedCategory by remember(storeKind) { mutableStateOf("All") }
    var showEndpointEditor by remember { mutableStateOf(false) }
    var endpointDraft by remember(storeKind, currentEndpoint) { mutableStateOf(currentEndpoint) }

    val tabs = listOf("Basic", "Store", "Downloaded", "Favorites")
    val downloadedById = remember(downloaded) { downloaded.associateBy { it.id } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StBg)
    ) {
        // Panel Header: "Effects • Clip 1" + Timeline pill + Check icon
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${storeKind.label} • $clipLabel",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = StTextPrimary
            )

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = StCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onBackToTimeline)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(Icons.Rounded.ViewTimeline, contentDescription = null, tint = StTextPrimary, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Timeline", fontSize = 11.sp, color = StTextPrimary)
                    }
                }
                IconButton(onClick = onDone, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Check, contentDescription = "Done", tint = StTextPrimary, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Intensity slider when filter or effect active
        val showIntensity = (storeKind == StoreKind.FILTERS && activeFilter.isActive) ||
            (storeKind == StoreKind.EFFECTS && activeEffect.isActive)
        if (showIntensity) {
            val intensity = if (storeKind == StoreKind.FILTERS) filterIntensity else activeEffect.intensity
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Intensity", fontSize = 11.sp, color = StTextSecondary)
                Spacer(modifier = Modifier.width(8.dp))
                Slider(
                    value = intensity,
                    onValueChange = onIntensityChanged,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(thumbColor = StAccent, activeTrackColor = StAccent, inactiveTrackColor = StCard),
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("${(intensity * 100f).roundToInt()}%", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = StAccent)
            }
        }

        // Segmented Tabs: Basic | Store | Downloaded | Favorites
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.forEachIndexed { idx, title ->
                val active = selectedTab == idx
                Surface(
                    color = if (active) Color(0xFF232534) else StCard,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (active) StAccent else StBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { selectedTab = idx }
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(vertical = 7.dp)
                    ) {
                        Text(
                            text = title,
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) StTextPrimary else StTextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Search + Category pills (on Store / Downloaded / Favorites)
        if (selectedTab != 0) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = when (storeKind) {
                            StoreKind.EFFECTS -> "Effect khojo... jaise Glitch"
                            StoreKind.FILTERS -> "Filter khojo... jaise Teal"
                            StoreKind.STICKERS -> "Sticker khojo... jaise Rocket"
                            StoreKind.AUDIO -> "Music khojo... jaise Dhol"
                        },
                        fontSize = 12.sp,
                        color = StTextSecondary
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = StTextSecondary, modifier = Modifier.size(16.dp)) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = StAccent,
                    unfocusedBorderColor = StBorder,
                    focusedTextColor = StTextPrimary,
                    unfocusedTextColor = StTextPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp)
                    .height(46.dp)
            )

            val sourceItems = if (selectedTab == 1) catalog.map { it.category } else downloaded.map { it.category }
            val categories = listOf("All") + sourceItems.distinct()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { cat ->
                    val active = selectedCategory == cat
                    Surface(
                        color = if (active) StAccent else StCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (active) StAccent else StBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedCategory = cat }
                    ) {
                        Text(
                            text = cat,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (active) Color.Black else StTextPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Main Content Body
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when (selectedTab) {
                0 -> BasicStoreTab(
                    storeKind = storeKind,
                    activeFilter = activeFilter,
                    activeEffect = activeEffect,
                    onApplyBasicFilter = onApplyBasicFilter,
                    onApplyBasicEffect = onApplyBasicEffect,
                    onImportLocal = onImportLocalAudioOrSticker
                )
                1 -> {
                    val filteredCatalog = catalog.filter {
                        (selectedCategory == "All" || it.category == selectedCategory) &&
                            (searchQuery.isBlank() || it.name.contains(searchQuery, true) || it.category.contains(searchQuery, true))
                    }
                    when {
                        isLoadingCatalog && catalog.isEmpty() -> {
                            CenterMessageWithAction(
                                text = "Catalog load ho raha hai...",
                                subtext = "Dobara Try Karo dabao.",
                                isLoading = true,
                                buttonLabel = "Retry",
                                onAction = onRetryCatalog
                            )
                        }
                        catalogError != null && catalog.isEmpty() -> {
                            CenterMessageWithAction(
                                text = "Catalog load nahi hua ($catalogError)",
                                subtext = "Internet check karke Retry dabao.",
                                isLoading = false,
                                buttonLabel = "Dobara Try Karo",
                                onAction = onRetryCatalog
                            )
                        }
                        else -> {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(filteredCatalog, key = { it.id }) { item ->
                                    val cached = downloadedById[item.id]
                                    val progress = downloadProgressMap[item.id]
                                    val favKey = "${storeKind.id}:${item.id}"
                                    val isFav = favKey in favoriteKeys
                                    val isApplied = isStoreItemApplied(storeKind, item.id, activeFilter, activeEffect)

                                    StoreVisualCard(
                                        svgLoader = svgLoader,
                                        thumbData = cached?.thumbnailPath?.let { File(it) } ?: item.thumbnailUrl,
                                        title = item.name,
                                        meta = "${item.category} • ${formatBytes(item.sizeBytes)}",
                                        version = "v${item.version}",
                                        isFavorite = isFav,
                                        isDownloaded = cached != null,
                                        isApplied = isApplied,
                                        progress = progress,
                                        onToggleFavorite = { onToggleFavorite(favKey) },
                                        onDownload = { onDownload(item) },
                                        onApply = { if (cached != null) onApplyDownloaded(cached) },
                                        onDelete = if (cached != null) { { onDeleteDownloaded(item.id) } } else null
                                    )
                                }
                            }
                        }
                    }
                }
                2 -> {
                    val filteredDl = downloaded.filter {
                        (selectedCategory == "All" || it.category == selectedCategory) &&
                            (searchQuery.isBlank() || it.name.contains(searchQuery, true) || it.category.contains(searchQuery, true))
                    }
                    if (filteredDl.isEmpty()) {
                        CenterMessageWithAction(
                            text = "Abhi kuch download nahi hai",
                            subtext = "Store tab se download karo, phir yahan offline milega.",
                            isLoading = false,
                            buttonLabel = "Store Kholo",
                            onAction = { selectedTab = 1 }
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(filteredDl, key = { it.id }) { item ->
                                val favKey = "${storeKind.id}:${item.id}"
                                val isFav = favKey in favoriteKeys
                                val isApplied = isStoreItemApplied(storeKind, item.id, activeFilter, activeEffect)

                                StoreVisualCard(
                                    svgLoader = svgLoader,
                                    thumbData = item.thumbnailPath?.let { File(it) },
                                    title = item.name,
                                    meta = "${item.category} • Offline",
                                    version = "v${item.version}",
                                    isFavorite = isFav,
                                    isDownloaded = true,
                                    isApplied = isApplied,
                                    progress = null,
                                    onToggleFavorite = { onToggleFavorite(favKey) },
                                    onDownload = {},
                                    onApply = { onApplyDownloaded(item) },
                                    onDelete = { onDeleteDownloaded(item.id) }
                                )
                            }
                        }
                    }
                }
                3 -> {
                    val favItems = downloaded.filter { "${storeKind.id}:${it.id}" in favoriteKeys }
                    val favCatalog = catalog.filter { "${storeKind.id}:${it.id}" in favoriteKeys && !downloadedById.containsKey(it.id) }
                    if (favItems.isEmpty() && favCatalog.isEmpty()) {
                        CenterMessageWithAction(
                            text = "Koi favorite nahi hai",
                            subtext = "Kisi bhi card par dil (♡) dabakar save karo.",
                            isLoading = false,
                            buttonLabel = "Store Dekho",
                            onAction = { selectedTab = 1 }
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(favItems, key = { "dl:${it.id}" }) { item ->
                                val favKey = "${storeKind.id}:${item.id}"
                                StoreVisualCard(
                                    svgLoader = svgLoader,
                                    thumbData = item.thumbnailPath?.let { File(it) },
                                    title = item.name,
                                    meta = "${item.category} • Offline",
                                    version = "v${item.version}",
                                    isFavorite = true,
                                    isDownloaded = true,
                                    isApplied = isStoreItemApplied(storeKind, item.id, activeFilter, activeEffect),
                                    progress = null,
                                    onToggleFavorite = { onToggleFavorite(favKey) },
                                    onDownload = {},
                                    onApply = { onApplyDownloaded(item) },
                                    onDelete = { onDeleteDownloaded(item.id) }
                                )
                            }
                            items(favCatalog, key = { "cat:${it.id}" }) { item ->
                                val favKey = "${storeKind.id}:${item.id}"
                                StoreVisualCard(
                                    svgLoader = svgLoader,
                                    thumbData = item.thumbnailUrl,
                                    title = item.name,
                                    meta = "${item.category} • ${formatBytes(item.sizeBytes)}",
                                    version = "v${item.version}",
                                    isFavorite = true,
                                    isDownloaded = false,
                                    isApplied = false,
                                    progress = downloadProgressMap[item.id],
                                    onToggleFavorite = { onToggleFavorite(favKey) },
                                    onDownload = { onDownload(item) },
                                    onApply = {},
                                    onDelete = null
                                )
                            }
                        }
                    }
                }
            }
        }

        // Status toast banner + Collapsible Catalog / API Endpoint Settings (matches recording 00:23-00:27)
        if (!statusMessage.isNullOrBlank()) {
            Surface(
                color = Color(0xFF1E2230),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp)
            ) {
                Text(
                    text = statusMessage,
                    fontSize = 11.sp,
                    color = StTextPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        Surface(
            color = StCard,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showEndpointEditor = !showEndpointEditor }
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = StTextSecondary, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Catalog / API Endpoint Settings", fontSize = 11.sp, color = StTextSecondary)
                    }
                    Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = StTextSecondary, modifier = Modifier.size(16.dp))
                }
                if (showEndpointEditor) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = endpointDraft,
                            onValueChange = { endpointDraft = it },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = StAccent,
                                unfocusedBorderColor = StBorder,
                                focusedTextColor = StTextPrimary,
                                unfocusedTextColor = StTextPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                onSaveEndpoint(endpointDraft)
                                showEndpointEditor = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StAccent, contentColor = Color.Black)
                        ) {
                            Text("Load", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreVisualCard(
    svgLoader: ImageLoader,
    thumbData: Any?,
    title: String,
    meta: String,
    version: String,
    isFavorite: Boolean,
    isDownloaded: Boolean,
    isApplied: Boolean,
    progress: Float?,
    onToggleFavorite: () -> Unit,
    onDownload: () -> Unit,
    onApply: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val context = LocalContext.current
    Surface(
        color = StCard,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (isApplied) StAccent else StBorder)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .background(Color(0xFF1F2233)),
                contentAlignment = Alignment.Center
            ) {
                if (thumbData != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(thumbData).crossfade(true).build(),
                        imageLoader = svgLoader,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(title.take(2).uppercase(), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = StAccent)
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable(onClick = onToggleFavorite),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) StHeart else Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = StTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = meta,
                    fontSize = 10.sp,
                    color = StTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isDownloaded) "Installed ✓ • $version" else version,
                    fontSize = 10.sp,
                    color = if (isDownloaded) StAccent else StTextSecondary
                )

                Spacer(modifier = Modifier.height(6.dp))

                when {
                    progress != null -> {
                        LinearProgressIndicator(
                            progress = { progress.coerceIn(0f, 1f) },
                            color = StAccent,
                            trackColor = StBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Check ho raha hai... ${(progress * 100f).roundToInt()}%", fontSize = 10.sp, color = StAccent)
                    }
                    isDownloaded -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = onApply,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isApplied) StAccent else Color(0xFF065F46),
                                    contentColor = if (isApplied) Color.Black else Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(32.dp)
                            ) {
                                Text(if (isApplied) "Laga Hai ✓" else "Lagao", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                            if (onDelete != null) {
                                IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = StDanger, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    else -> {
                        OutlinedButton(
                            onClick = onDownload,
                            border = BorderStroke(1.dp, StBorder),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(32.dp)
                        ) {
                            Text("Download", fontSize = 11.sp, color = StTextPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BasicStoreTab(
    storeKind: StoreKind,
    activeFilter: ClipFilter,
    activeEffect: ClipEffectSpec,
    onApplyBasicFilter: (BasicFilterPreset) -> Unit,
    onApplyBasicEffect: (EffectKind) -> Unit,
    onImportLocal: (() -> Unit)?
) {
    when (storeKind) {
        StoreKind.FILTERS -> {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(BasicFilterPreset.entries) { preset ->
                    val selected = (preset == BasicFilterPreset.NONE && !activeFilter.isActive) ||
                        (activeFilter is ClipFilter.Basic && activeFilter.preset == preset)
                    Surface(
                        color = StCard,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) StAccent else StBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onApplyBasicFilter(preset) }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 14.dp, horizontal = 4.dp)) {
                            Text(
                                text = preset.label,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) StAccent else StTextPrimary
                            )
                        }
                    }
                }
            }
        }
        StoreKind.EFFECTS -> {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(EffectKind.entries) { kind ->
                    val selected = activeEffect.kind == kind
                    Surface(
                        color = StCard,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) StAccent else StBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onApplyBasicEffect(kind) }
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp)) {
                            Text(
                                text = kind.label,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) StAccent else StTextPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        StoreKind.AUDIO, StoreKind.STICKERS -> {
            CenterMessageWithAction(
                text = if (storeKind == StoreKind.AUDIO) "Apne phone se audio / music chuno" else "Store tab se SVG stickers download karo",
                subtext = "Ya Store tab kholkar online library dekho.",
                isLoading = false,
                buttonLabel = if (storeKind == StoreKind.AUDIO) "Pick Local Audio" else "Open Store",
                onAction = { onImportLocal?.invoke() }
            )
        }
    }
}

@Composable
private fun CenterMessageWithAction(
    text: String,
    subtext: String,
    isLoading: Boolean,
    buttonLabel: String,
    onAction: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
            if (isLoading) {
                CircularProgressIndicator(color = StAccent, modifier = Modifier.size(26.dp))
                Spacer(modifier = Modifier.height(8.dp))
            }
            Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = StTextPrimary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(subtext, fontSize = 11.sp, color = StTextSecondary)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(onClick = onAction, border = BorderStroke(1.dp, StAccent)) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = StAccent, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(buttonLabel, fontSize = 11.sp, color = StAccent)
            }
        }
    }
}

private fun isStoreItemApplied(
    kind: StoreKind,
    id: String,
    activeFilter: ClipFilter,
    activeEffect: ClipEffectSpec
): Boolean = when (kind) {
    StoreKind.FILTERS -> activeFilter is ClipFilter.CubeLut && activeFilter.id == id
    StoreKind.EFFECTS -> activeEffect.id == id && activeEffect.isActive
    else -> false
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "—"
    return if (bytes >= 1024L) "${bytes / 1024L} KB" else "$bytes B"
}
