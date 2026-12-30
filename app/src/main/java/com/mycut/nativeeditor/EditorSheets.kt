package com.mycut.nativeeditor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt

private val PanelBg = Color(0xFF13131A)
private val PanelCard = Color(0xFF1B1B24)
private val PanelBorder = Color(0xFF282836)
private val PanelAccent = Color(0xFF00E0B8)
private val PanelTextPrimary = Color(0xFFF5F6FA)
private val PanelTextSecondary = Color(0xFF9498A6)

private data class SmartAdjustPreset(
    val name: String,
    val description: String,
    val adjustments: ColorAdjustments
)

private val SMART_PRESETS = listOf(
    SmartAdjustPreset(
        name = "Auto Enhance",
        description = "Balanced contrast, clarity & brilliance",
        adjustments = ColorAdjustments(contrast = 14f, saturation = 12f, brilliance = 18f, clarity = 16f, sharpen = 15f)
    ),
    SmartAdjustPreset(
        name = "Golden Portrait",
        description = "Warm skin tones & gentle shadow lift",
        adjustments = ColorAdjustments(brightness = 8f, contrast = 8f, saturation = 14f, brilliance = 24f, hue = -8f)
    ),
    SmartAdjustPreset(
        name = "Crisp HDR",
        description = "Punchy micro-contrast and sharp detail",
        adjustments = ColorAdjustments(contrast = 26f, saturation = 18f, brilliance = 22f, sharpen = 35f, clarity = 42f)
    ),
    SmartAdjustPreset(
        name = "Film Matte",
        description = "Soft contrast with subtle cool hue shift",
        adjustments = ColorAdjustments(brightness = 6f, contrast = -12f, saturation = -10f, brilliance = 12f, hue = 6f)
    ),
    SmartAdjustPreset(
        name = "Vivid Pop",
        description = "Rich color vibrance and crisp edge detail",
        adjustments = ColorAdjustments(brightness = 4f, contrast = 18f, saturation = 38f, sharpen = 20f, clarity = 18f)
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdjustBottomSheet(
    clip: VideoClip,
    onDismiss: () -> Unit,
    onUpdateAdjustments: (ColorAdjustments) -> Unit,
    onResetAll: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedSubTab by remember { mutableIntStateOf(1) } // Default to Customize or Smart
    val subTabs = listOf("Smart", "Customize")
    val adj = clip.adjustments

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PanelBg,
        contentColor = PanelTextPrimary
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
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = PanelAccent, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Adjust",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = PanelTextPrimary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onResetAll,
                        enabled = !adj.isDefault
                    ) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = if (!adj.isDefault) PanelAccent else PanelTextSecondary.copy(alpha = 0.4f)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Reset",
                            color = if (!adj.isDefault) PanelAccent else PanelTextSecondary.copy(alpha = 0.4f)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = PanelTextSecondary)
                    }
                }
            }

            TabRow(
                selectedTabIndex = selectedSubTab,
                containerColor = PanelBg,
                contentColor = PanelAccent,
                indicator = { positions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(positions[selectedSubTab]),
                        color = PanelAccent
                    )
                }
            ) {
                subTabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedSubTab == idx,
                        onClick = { selectedSubTab = idx },
                        text = {
                            Text(
                                text = title,
                                fontSize = 13.sp,
                                fontWeight = if (selectedSubTab == idx) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selectedSubTab == idx) PanelAccent else PanelTextSecondary
                            )
                        }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = 380.dp)
            ) {
                if (selectedSubTab == 0) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SMART_PRESETS.forEach { preset ->
                            val isSelected = adj == preset.adjustments
                            Surface(
                                color = PanelCard,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (isSelected) PanelAccent else PanelBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = preset.name,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = PanelTextPrimary
                                        )
                                        Text(
                                            text = preset.description,
                                            fontSize = 11.sp,
                                            color = PanelTextSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = { onUpdateAdjustments(preset.adjustments) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isSelected) PanelAccent else PanelBorder,
                                            contentColor = if (isSelected) Color(0xFF041411) else PanelTextPrimary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(if (isSelected) "Applied" else "Apply", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Double-tap any slider row to reset it to 0",
                            fontSize = 11.sp,
                            color = PanelTextSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))

                        AdjustSliderRow(
                            label = "Brightness",
                            value = adj.brightness,
                            onChange = { onUpdateAdjustments(adj.copy(brightness = it)) },
                            onReset = { onUpdateAdjustments(adj.copy(brightness = 0f)) }
                        )
                        AdjustSliderRow(
                            label = "Contrast",
                            value = adj.contrast,
                            onChange = { onUpdateAdjustments(adj.copy(contrast = it)) },
                            onReset = { onUpdateAdjustments(adj.copy(contrast = 0f)) }
                        )
                        AdjustSliderRow(
                            label = "Saturation",
                            value = adj.saturation,
                            onChange = { onUpdateAdjustments(adj.copy(saturation = it)) },
                            onReset = { onUpdateAdjustments(adj.copy(saturation = 0f)) }
                        )
                        AdjustSliderRow(
                            label = "Brilliance",
                            value = adj.brilliance,
                            onChange = { onUpdateAdjustments(adj.copy(brilliance = it)) },
                            onReset = { onUpdateAdjustments(adj.copy(brilliance = 0f)) }
                        )
                        AdjustSliderRow(
                            label = "Sharpen",
                            value = adj.sharpen,
                            valueRange = 0f..100f,
                            onChange = { onUpdateAdjustments(adj.copy(sharpen = it)) },
                            onReset = { onUpdateAdjustments(adj.copy(sharpen = 0f)) }
                        )
                        AdjustSliderRow(
                            label = "Clarity",
                            value = adj.clarity,
                            onChange = { onUpdateAdjustments(adj.copy(clarity = it)) },
                            onReset = { onUpdateAdjustments(adj.copy(clarity = 0f)) }
                        )
                        AdjustSliderRow(
                            label = "Hue",
                            value = adj.hue,
                            onChange = { onUpdateAdjustments(adj.copy(hue = it)) },
                            onReset = { onUpdateAdjustments(adj.copy(hue = 0f)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdjustSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = -100f..100f,
    onChange: (Float) -> Unit,
    onReset: () -> Unit
) {
    val intVal = value.roundToInt()
    val isModified = abs(value) >= 0.5f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(label) {
                detectTapGestures(onDoubleTap = { onReset() })
            }
            .padding(vertical = 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = PanelTextPrimary
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (intVal > 0) "+$intVal" else "$intVal",
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = if (isModified) PanelAccent else PanelTextSecondary
                )
                if (isModified) {
                    Spacer(modifier = Modifier.width(6.dp))
                    TextButton(
                        onClick = onReset,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier.height(24.dp)
                    ) {
                        Text("Reset", fontSize = 11.sp, color = PanelAccent)
                    }
                }
            }
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = PanelAccent,
                activeTrackColor = PanelAccent,
                inactiveTrackColor = PanelCard
            ),
            modifier = Modifier.height(30.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AspectAndCropSheet(
    aspectRatio: AspectRatioPreset,
    crop: CropConfig,
    onSelectAspectRatio: (AspectRatioPreset) -> Unit,
    onUpdateCrop: (CropConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PanelBg,
        contentColor = PanelTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Crop, contentDescription = null, tint = PanelAccent, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Aspect Ratio & Crop",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = PanelTextPrimary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = PanelTextSecondary)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text("Aspect Ratio", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PanelTextPrimary)
            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AspectRatioPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = preset == aspectRatio,
                        onClick = { onSelectAspectRatio(preset) },
                        label = { Text(preset.label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PanelAccent,
                            selectedLabelColor = Color(0xFF041411),
                            containerColor = PanelCard,
                            labelColor = PanelTextPrimary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Crop & Pan", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PanelTextPrimary)
                OutlinedButton(
                    onClick = { onUpdateCrop(CropConfig()) },
                    enabled = !crop.isDefault,
                    border = BorderStroke(1.dp, PanelBorder),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(28.dp)
                ) {
                    Text("Reset Crop", fontSize = 11.sp, color = PanelAccent)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Crop Zoom: ${"%.2f".format(crop.zoom)}x",
                fontSize = 12.sp,
                color = PanelTextSecondary
            )
            Slider(
                value = crop.zoom,
                onValueChange = { onUpdateCrop(crop.copy(zoom = it)) },
                valueRange = 1.0f..2.5f,
                colors = SliderDefaults.colors(thumbColor = PanelAccent, activeTrackColor = PanelAccent)
            )

            Text(
                text = "Horizontal Pan: ${(crop.panX * 100f).roundToInt()}%",
                fontSize = 12.sp,
                color = PanelTextSecondary
            )
            Slider(
                value = crop.panX,
                onValueChange = { onUpdateCrop(crop.copy(panX = it)) },
                valueRange = -0.35f..0.35f,
                colors = SliderDefaults.colors(thumbColor = PanelAccent, activeTrackColor = PanelAccent)
            )

            Text(
                text = "Vertical Pan: ${(crop.panY * 100f).roundToInt()}%",
                fontSize = 12.sp,
                color = PanelTextSecondary
            )
            Slider(
                value = crop.panY,
                onValueChange = { onUpdateCrop(crop.copy(panY = it)) },
                valueRange = -0.35f..0.35f,
                colors = SliderDefaults.colors(thumbColor = PanelAccent, activeTrackColor = PanelAccent)
            )
        }
    }
}

@Composable
fun AddTrackTextDialog(
    title: String,
    placeholder: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var inputText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PanelBg,
        title = { Text(title, color = PanelTextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text(placeholder, color = PanelTextSecondary) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PanelAccent,
                    unfocusedBorderColor = PanelBorder,
                    focusedTextColor = PanelTextPrimary,
                    unfocusedTextColor = PanelTextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { if (inputText.isNotBlank()) onConfirm(inputText.trim()) },
                enabled = inputText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = PanelAccent, contentColor = Color(0xFF041411))
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = PanelTextSecondary)
            }
        }
    )
}
