package com.mycut.nativeeditor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

private val SheetBg = Color(0xFF13131A)
private val SheetCard = Color(0xFF1B1B24)
private val SheetBorder = Color(0xFF282836)
private val SheetAccent = Color(0xFF00E0B8)
private val SheetGold = Color(0xFFFBBF24)
private val SheetDanger = Color(0xFFFF5C6C)
private val SheetTextPrimary = Color(0xFFF5F6FA)
private val SheetTextSecondary = Color(0xFF9498A6)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FiltersBottomSheet(
    clip: VideoClip,
    storeCatalog: List<StoreLutItem>,
    isLoadingCatalog: Boolean,
    catalogError: String?,
    downloadedLuts: List<DownloadedLut>,
    favoriteKeys: Set<String>,
    downloadProgressMap: Map<String, Float>,
    onDismiss: () -> Unit,
    onRetryCatalog: () -> Unit,
    onSelectBasicPreset: (BasicFilterPreset) -> Unit,
    onApplyCubeLut: (DownloadedLut) -> Unit,
    onDownloadLut: (StoreLutItem) -> Unit,
    onDeleteDownloadedLut: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onIntensityChanged: (Float) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Basic", "Store", "Downloaded", "Favorites")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SheetBg,
        contentColor = SheetTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 18.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = SheetAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Filters & 3D LUTs",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = SheetTextPrimary
                        )
                        Text(
                            text = "Active: ${clip.filter.displayName}",
                            fontSize = 11.sp,
                            color = SheetAccent
                        )
                    }
                }

                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = SheetTextSecondary
                    )
                }
            }

            if (clip.filter.isActive) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Filter Intensity",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = SheetTextPrimary
                        )
                        Text(
                            text = "${(clip.filterIntensity * 100f).roundToInt()}%",
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            color = SheetAccent
                        )
                    }
                    Slider(
                        value = clip.filterIntensity,
                        onValueChange = onIntensityChanged,
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(
                            thumbColor = SheetAccent,
                            activeTrackColor = SheetAccent,
                            inactiveTrackColor = SheetCard
                        )
                    )
                }
            }

            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                edgePadding = 12.dp,
                containerColor = SheetBg,
                contentColor = SheetAccent,
                indicator = { positions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
                        color = SheetAccent
                    )
                }
            ) {
                tabs.forEachIndexed { idx, title ->
                    val label = when (idx) {
                        2 -> "$title (${downloadedLuts.size})"
                        3 -> "$title (${favoriteKeys.size})"
                        else -> title
                    }
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                fontWeight = if (selectedTab == idx) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selectedTab == idx) SheetAccent else SheetTextSecondary
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = 360.dp)
            ) {
                when (selectedTab) {
                    0 -> BasicFiltersTab(
                        activeFilter = clip.filter,
                        favoriteKeys = favoriteKeys,
                        onSelectPreset = onSelectBasicPreset,
                        onToggleFavorite = onToggleFavorite
                    )
                    1 -> StoreLutsTab(
                        catalog = storeCatalog,
                        isLoading = isLoadingCatalog,
                        error = catalogError,
                        downloadedLuts = downloadedLuts,
                        favoriteKeys = favoriteKeys,
                        downloadProgressMap = downloadProgressMap,
                        activeFilter = clip.filter,
                        onRetry = onRetryCatalog,
                        onDownload = onDownloadLut,
                        onApplyDownloaded = onApplyCubeLut,
                        onToggleFavorite = onToggleFavorite
                    )
                    2 -> DownloadedLutsTab(
                        downloadedLuts = downloadedLuts,
                        favoriteKeys = favoriteKeys,
                        activeFilter = clip.filter,
                        onApply = onApplyCubeLut,
                        onClearFilter = { onSelectBasicPreset(BasicFilterPreset.NONE) },
                        onDelete = onDeleteDownloadedLut,
                        onToggleFavorite = onToggleFavorite
                    )
                    3 -> FavoritesTab(
                        favoriteKeys = favoriteKeys,
                        downloadedLuts = downloadedLuts,
                        storeCatalog = storeCatalog,
                        activeFilter = clip.filter,
                        onSelectBasicPreset = onSelectBasicPreset,
                        onApplyCubeLut = onApplyCubeLut,
                        onDownloadLut = onDownloadLut,
                        onToggleFavorite = onToggleFavorite
                    )
                }
            }
        }
    }
}

@Composable
private fun BasicFiltersTab(
    activeFilter: ClipFilter,
    favoriteKeys: Set<String>,
    onSelectPreset: (BasicFilterPreset) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(BasicFilterPreset.entries) { preset ->
            val key = "basic:${preset.name}"
            val isFav = key in favoriteKeys
            val isSelected = when {
                preset == BasicFilterPreset.NONE -> activeFilter is ClipFilter.None ||
                    (activeFilter is ClipFilter.Basic && activeFilter.preset == BasicFilterPreset.NONE)
                else -> activeFilter is ClipFilter.Basic && activeFilter.preset == preset
            }
            val swatchColor = presetSwatchColor(preset)

            Surface(
                color = if (isSelected) SheetCard else Color(0xFF0E0E14),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) SheetAccent else SheetBorder
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectPreset(preset) }
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (preset != BasicFilterPreset.NONE) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = "Favorite",
                            tint = if (isFav) SheetGold else SheetTextSecondary.copy(alpha = 0.6f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(14.dp)
                                .clickable { onToggleFavorite(key) }
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp, horizontal = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(swatchColor),
                            contentAlignment = Alignment.Center
                        ) {
                            if (preset == BasicFilterPreset.NONE) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    tint = SheetTextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = preset.label,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) SheetAccent else SheetTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreLutsTab(
    catalog: List<StoreLutItem>,
    isLoading: Boolean,
    error: String?,
    downloadedLuts: List<DownloadedLut>,
    favoriteKeys: Set<String>,
    downloadProgressMap: Map<String, Float>,
    activeFilter: ClipFilter,
    onRetry: () -> Unit,
    onDownload: (StoreLutItem) -> Unit,
    onApplyDownloaded: (DownloadedLut) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    val downloadedById = remember(downloadedLuts) { downloadedLuts.associateBy { it.id } }

    when {
        isLoading && catalog.isEmpty() -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = SheetAccent)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Loading MyCut LUT Store...",
                        fontSize = 12.sp,
                        color = SheetTextSecondary
                    )
                }
            }
        }
        error != null && catalog.isEmpty() -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Unable to reach LUT Store ($error)",
                        fontSize = 12.sp,
                        color = SheetTextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onRetry,
                        border = BorderStroke(1.dp, SheetAccent)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = SheetAccent)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Retry", color = SheetAccent)
                    }
                }
            }
        }
        else -> {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(catalog, key = { it.id }) { item ->
                    val cached = downloadedById[item.id]
                    val progress = downloadProgressMap[item.id]
                    val isApplied = activeFilter is ClipFilter.CubeLut && activeFilter.id == item.id
                    val favKey = "lut:${item.id}"
                    val isFav = favKey in favoriteKeys

                    Surface(
                        color = SheetCard,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (isApplied) SheetAccent else SheetBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = item.name,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SheetTextPrimary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = item.category,
                                            fontSize = 10.sp,
                                            color = SheetAccent,
                                            modifier = Modifier
                                                .background(
                                                    SheetAccent.copy(alpha = 0.14f),
                                                    RoundedCornerShape(4.dp)
                                                )
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (item.description.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = item.description,
                                            fontSize = 11.sp,
                                            color = SheetTextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                IconButton(onClick = { onToggleFavorite(favKey) }) {
                                    Icon(
                                        imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = "Toggle Favorite",
                                        tint = if (isFav) SheetGold else SheetTextSecondary
                                    )
                                }

                                when {
                                    progress != null -> {
                                        Text(
                                            text = "${(progress * 100f).roundToInt()}%",
                                            fontSize = 12.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = SheetAccent
                                        )
                                    }
                                    cached != null -> {
                                        Button(
                                            onClick = { onApplyDownloaded(cached) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isApplied) SheetAccent else SheetBorder,
                                                contentColor = if (isApplied) Color(0xFF041411) else SheetTextPrimary
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            if (isApplied) {
                                                Icon(
                                                    Icons.Rounded.CheckCircle,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Active", fontSize = 12.sp)
                                            } else {
                                                Text("Apply", fontSize = 12.sp)
                                            }
                                        }
                                    }
                                    else -> {
                                        Button(
                                            onClick = { onDownload(item) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = SheetAccent,
                                                contentColor = Color(0xFF041411)
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.CloudDownload,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Get", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }

                            if (progress != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { progress.coerceIn(0f, 1f) },
                                    color = SheetAccent,
                                    trackColor = SheetBg,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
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
private fun DownloadedLutsTab(
    downloadedLuts: List<DownloadedLut>,
    favoriteKeys: Set<String>,
    activeFilter: ClipFilter,
    onApply: (DownloadedLut) -> Unit,
    onClearFilter: () -> Unit,
    onDelete: (String) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    if (downloadedLuts.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No offline .cube LUTs cached yet. Download filters from the Store tab to use them offline.",
                fontSize = 12.sp,
                color = SheetTextSecondary
            )
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(downloadedLuts, key = { it.id }) { lut ->
            val isApplied = activeFilter is ClipFilter.CubeLut && activeFilter.id == lut.id
            val favKey = "lut:${lut.id}"
            val isFav = favKey in favoriteKeys

            Surface(
                color = SheetCard,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (isApplied) SheetAccent else SheetBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = lut.name,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SheetTextPrimary
                        )
                        Text(
                            text = "${lut.category} • ${lut.lutSize}x${lut.lutSize}x${lut.lutSize} 3D LUT • Offline",
                            fontSize = 11.sp,
                            color = SheetTextSecondary
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onToggleFavorite(favKey) }) {
                            Icon(
                                imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = "Favorite",
                                tint = if (isFav) SheetGold else SheetTextSecondary
                            )
                        }
                        Button(
                            onClick = { if (isApplied) onClearFilter() else onApply(lut) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isApplied) SheetAccent else SheetBorder,
                                contentColor = if (isApplied) Color(0xFF041411) else SheetTextPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(if (isApplied) "Active" else "Apply", fontSize = 12.sp)
                        }
                        IconButton(onClick = { onDelete(lut.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete cached LUT",
                                tint = SheetDanger
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoritesTab(
    favoriteKeys: Set<String>,
    downloadedLuts: List<DownloadedLut>,
    storeCatalog: List<StoreLutItem>,
    activeFilter: ClipFilter,
    onSelectBasicPreset: (BasicFilterPreset) -> Unit,
    onApplyCubeLut: (DownloadedLut) -> Unit,
    onDownloadLut: (StoreLutItem) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    if (favoriteKeys.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Tap the star icon on any Basic filter or Store/Downloaded LUT to save favorites here.",
                fontSize = 12.sp,
                color = SheetTextSecondary
            )
        }
        return
    }

    val downloadedById = remember(downloadedLuts) { downloadedLuts.associateBy { it.id } }
    val storeById = remember(storeCatalog) { storeCatalog.associateBy { it.id } }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(favoriteKeys.toList(), key = { it }) { key ->
            when {
                key.startsWith("basic:") -> {
                    val preset = BasicFilterPreset.entries.firstOrNull { "basic:${it.name}" == key }
                    if (preset != null) {
                        val isApplied = activeFilter is ClipFilter.Basic && activeFilter.preset == preset
                        FavoriteRowCard(
                            title = preset.label,
                            subtitle = "Built-in Preset",
                            isApplied = isApplied,
                            actionLabel = if (isApplied) "Active" else "Apply",
                            onAction = { onSelectBasicPreset(preset) },
                            onUnstar = { onToggleFavorite(key) }
                        )
                    }
                }
                key.startsWith("lut:") -> {
                    val id = key.removePrefix("lut:")
                    val cached = downloadedById[id]
                    val storeItem = storeById[id]
                    val isApplied = activeFilter is ClipFilter.CubeLut && activeFilter.id == id
                    if (cached != null) {
                        FavoriteRowCard(
                            title = cached.name,
                            subtitle = "${cached.category} • Offline 3D LUT",
                            isApplied = isApplied,
                            actionLabel = if (isApplied) "Active" else "Apply",
                            onAction = { onApplyCubeLut(cached) },
                            onUnstar = { onToggleFavorite(key) }
                        )
                    } else if (storeItem != null) {
                        FavoriteRowCard(
                            title = storeItem.name,
                            subtitle = "${storeItem.category} • Store LUT",
                            isApplied = false,
                            actionLabel = "Get",
                            onAction = { onDownloadLut(storeItem) },
                            onUnstar = { onToggleFavorite(key) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteRowCard(
    title: String,
    subtitle: String,
    isApplied: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    onUnstar: () -> Unit
) {
    Surface(
        color = SheetCard,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (isApplied) SheetAccent else SheetBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = SheetTextPrimary)
                Text(subtitle, fontSize = 11.sp, color = SheetTextSecondary)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onUnstar) {
                    Icon(Icons.Rounded.Star, contentDescription = "Unstar", tint = SheetGold)
                }
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isApplied) SheetAccent else SheetBorder,
                        contentColor = if (isApplied) Color(0xFF041411) else SheetTextPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(actionLabel, fontSize = 12.sp)
                }
            }
        }
    }
}

private fun presetSwatchColor(preset: BasicFilterPreset): Color {
    return when (preset) {
        BasicFilterPreset.NONE -> Color(0xFF232330)
        BasicFilterPreset.NORMAL -> Color(0xFF4F6D7A)
        BasicFilterPreset.VIVID -> Color(0xFF00E0B8)
        BasicFilterPreset.WARM -> Color(0xFFE08E45)
        BasicFilterPreset.COOL -> Color(0xFF4CA6E8)
        BasicFilterPreset.BW -> Color(0xFF8E939E)
        BasicFilterPreset.VINTAGE -> Color(0xFFB38B59)
        BasicFilterPreset.DRAMA -> Color(0xFF7B4AE2)
    }
}
