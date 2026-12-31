package com.mycut.nativeeditor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.ChangeHistory
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Exposure
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.LensBlur
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ViewTimeline
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt

private val PnBg = Color(0xFF0E0F15)
private val PnCard = Color(0xFF171822)
private val PnBorder = Color(0xFF282938)
private val PnAccent = Color(0xFF00E0B8)
private val PnDanger = Color(0xFFFF5C6C)
private val PnTextPrimary = Color(0xFFF5F6FA)
private val PnTextSecondary = Color(0xFF9498A6)

private data class AdjustParamDef(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val min: Float = -100f,
    val max: Float = 100f,
    val get: (ColorAdjustments) -> Float,
    val set: (ColorAdjustments, Float) -> ColorAdjustments
)

private val ADJUST_PARAMS = listOf(
    AdjustParamDef("brightness", "Brightness", Icons.Rounded.Brightness6, -100f, 100f, { it.brightness }, { c, v -> c.copy(brightness = v) }),
    AdjustParamDef("contrast", "Contrast", Icons.Rounded.Contrast, -100f, 100f, { it.contrast }, { c, v -> c.copy(contrast = v) }),
    AdjustParamDef("saturation", "Saturation", Icons.Rounded.InvertColors, -100f, 100f, { it.saturation }, { c, v -> c.copy(saturation = v) }),
    AdjustParamDef("brilliance", "Brilliance", Icons.Rounded.AutoFixHigh, -100f, 100f, { it.brilliance }, { c, v -> c.copy(brilliance = v) }),
    AdjustParamDef("sharpen", "Sharpen", Icons.Rounded.ChangeHistory, 0f, 100f, { it.sharpen }, { c, v -> c.copy(sharpen = v) }),
    AdjustParamDef("clarity", "Clarity", Icons.Rounded.BlurOn, -100f, 100f, { it.clarity }, { c, v -> c.copy(clarity = v) }),
    AdjustParamDef("hue", "Hue", Icons.Rounded.Palette, -100f, 100f, { it.hue }, { c, v -> c.copy(hue = v) }),
    AdjustParamDef("exposure", "Exposure", Icons.Rounded.Exposure, -100f, 100f, { it.exposure }, { c, v -> c.copy(exposure = v) }),
    AdjustParamDef("highlights", "Highlights", Icons.Rounded.WbSunny, -100f, 100f, { it.highlights }, { c, v -> c.copy(highlights = v) }),
    AdjustParamDef("shadows", "Shadows", Icons.Rounded.LensBlur, -100f, 100f, { it.shadows }, { c, v -> c.copy(shadows = v) }),
    AdjustParamDef("temperature", "Temp", Icons.Rounded.ColorLens, -100f, 100f, { it.temperature }, { c, v -> c.copy(temperature = v) }),
    AdjustParamDef("vignette", "Vignette", Icons.Rounded.LensBlur, 0f, 100f, { it.vignette }, { c, v -> c.copy(vignette = v) }),
    AdjustParamDef("fade", "Fade", Icons.Rounded.BlurOn, 0f, 100f, { it.fade }, { c, v -> c.copy(fade = v) })
)

private val SMART_ADJUST_PRESETS = listOf(
    "Auto Enhance" to ColorAdjustments(contrast = 14f, saturation = 12f, brilliance = 18f, clarity = 16f, sharpen = 15f),
    "Golden Portrait" to ColorAdjustments(brightness = 8f, contrast = 8f, saturation = 14f, brilliance = 24f, temperature = 16f),
    "Crisp HDR" to ColorAdjustments(contrast = 26f, saturation = 18f, brilliance = 22f, sharpen = 35f, clarity = 42f),
    "Film Matte" to ColorAdjustments(brightness = 6f, contrast = -12f, saturation = -10f, fade = 28f, vignette = 20f),
    "Vivid Pop" to ColorAdjustments(brightness = 4f, contrast = 18f, saturation = 38f, sharpen = 20f, clarity = 18f)
)

@Composable
fun StudioPanelHeader(
    title: String,
    onBackToTimeline: () -> Unit,
    onDone: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PnTextPrimary)

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                color = PnCard,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, PnBorder),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onBackToTimeline)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(Icons.Rounded.ViewTimeline, contentDescription = null, tint = PnTextPrimary, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Timeline", fontSize = 11.sp, color = PnTextPrimary)
                }
            }
            IconButton(onClick = onDone, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.Check, contentDescription = "Done", tint = PnTextPrimary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/**
 * Matches recording 00:42-01:03: Smart / Customize tabs, circular icon strip, numeric value box, Reset, double-tap reset!
 */
@Composable
fun InlineAdjustPanel(
    clipIndex: Int,
    adjustments: ColorAdjustments,
    onUpdate: (ColorAdjustments) -> Unit,
    onResetAll: () -> Unit,
    onBackToTimeline: () -> Unit,
    onDone: () -> Unit
) {
    var subTab by remember { mutableIntStateOf(1) } // 0 = Smart, 1 = Customize
    var selectedParamIdx by remember { mutableIntStateOf(0) }
    val activeParam = ADJUST_PARAMS[selectedParamIdx]
    val activeVal = activeParam.get(adjustments)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PnBg)
    ) {
        StudioPanelHeader(
            title = "Adjust • Clip ${clipIndex + 1}",
            onBackToTimeline = onBackToTimeline,
            onDone = onDone
        )

        // Sub-tabs: Smart | Customize   +   Clip N  Reset
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                listOf("Smart", "Customize").forEachIndexed { idx, label ->
                    val selected = subTab == idx
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { subTab = idx }
                    ) {
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) PnTextPrimary else PnTextSecondary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(2.dp)
                                .background(if (selected) PnAccent else Color.Transparent)
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Clip ${clipIndex + 1}", fontSize = 11.sp, color = PnTextSecondary)
                Text(
                    text = "Reset",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (adjustments.isDefault) PnTextSecondary else PnAccent,
                    modifier = Modifier.clickable(enabled = !adjustments.isDefault, onClick = onResetAll)
                )
            }
        }

        if (subTab == 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SMART_ADJUST_PRESETS.forEach { (name, presetAdj) ->
                    val selected = adjustments == presetAdj
                    Surface(
                        color = PnCard,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (selected) PnAccent else PnBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onUpdate(presetAdj) }
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = if (selected) PnAccent else PnTextPrimary)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(name, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (selected) PnAccent else PnTextPrimary)
                        }
                    }
                }
            }
        } else {
            // Horizontal circular icon selector (Brightness, Contrast, Saturation, Brilliance, Sharpen, Clarity, Hue, ...)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ADJUST_PARAMS.forEachIndexed { idx, param ->
                    val selected = idx == selectedParamIdx
                    val modified = abs(param.get(adjustments)) >= 0.5f
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedParamIdx = idx }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        Surface(
                            color = if (selected) Color(0xFF0A2E2B) else PnCard,
                            shape = CircleShape,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = when {
                                    selected -> PnAccent
                                    modified -> PnAccent.copy(alpha = 0.5f)
                                    else -> PnBorder
                                }
                            ),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = param.icon,
                                    contentDescription = param.label,
                                    tint = if (selected || modified) PnAccent else PnTextPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = param.label,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) PnAccent else PnTextSecondary
                        )
                    }
                }
            }

            // Active Parameter Slider + Numeric Pill + Reset + Double-Tap Reset
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(activeParam.key) {
                        detectTapGestures(onDoubleTap = {
                            onUpdate(activeParam.set(adjustments, 0f))
                        })
                    }
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${activeParam.label} (double-tap to reset)",
                        fontSize = 11.sp,
                        color = PnTextSecondary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val intVal = activeVal.roundToInt()
                        Surface(
                            color = PnCard,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, PnBorder)
                        ) {
                            Text(
                                text = if (intVal > 0) "+$intVal" else "$intVal",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = if (intVal != 0) PnAccent else PnTextPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = "Reset",
                            fontSize = 12.sp,
                            color = if (abs(activeVal) >= 0.5f) PnAccent else PnTextSecondary,
                            modifier = Modifier.clickable {
                                onUpdate(activeParam.set(adjustments, 0f))
                            }
                        )
                    }
                }

                Slider(
                    value = activeVal.coerceIn(activeParam.min, activeParam.max),
                    onValueChange = { onUpdate(activeParam.set(adjustments, it)) },
                    valueRange = activeParam.min..activeParam.max,
                    colors = SliderDefaults.colors(
                        thumbColor = PnAccent,
                        activeTrackColor = PnAccent,
                        inactiveTrackColor = PnCard
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InlineEditPanel(
    clip: VideoClip,
    onUpdateTrim: (Long, Long) -> Unit,
    onSplit: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onRotate90: () -> Unit,
    onToggleFlip: () -> Unit,
    onToggleMute: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onBackToTimeline: () -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PnBg)
            .verticalScroll(rememberScrollState())
    ) {
        StudioPanelHeader("Edit • ${clip.name}", onBackToTimeline, onDone)
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Trim", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = PnTextPrimary)
                Text(
                    text = "${formatTimeMs(clip.trimStartMs)} – ${formatTimeMs(clip.trimEndMs)}",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = PnAccent
                )
            }
            RangeSlider(
                value = clip.trimStartMs.toFloat()..clip.trimEndMs.toFloat(),
                onValueChange = { r -> onUpdateTrim(r.start.toLong(), r.endInclusive.toLong()) },
                valueRange = 0f..clip.sourceDurationMs.coerceAtLeast(500L).toFloat(),
                colors = SliderDefaults.colors(thumbColor = PnAccent, activeTrackColor = PnAccent, inactiveTrackColor = PnCard)
            )

            Text("Speed", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = PnTextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.5f, 1.0f, 1.5f, 2.0f).forEach { spd ->
                    val selected = abs(clip.safeSpeed - spd) < 0.05f
                    FilterChip(
                        selected = selected,
                        onClick = { onSetSpeed(spd) },
                        label = { Text(if (spd == 1f) "1x" else "${spd}x", fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PnAccent, selectedLabelColor = Color.Black)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = onSplit, border = BorderStroke(1.dp, PnBorder)) {
                    Icon(Icons.Rounded.ContentCut, null, tint = PnAccent, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Split", fontSize = 11.sp, color = PnTextPrimary)
                }
                OutlinedButton(onClick = onRotate90, border = BorderStroke(1.dp, PnBorder)) {
                    Icon(Icons.AutoMirrored.Rounded.RotateRight, null, tint = PnAccent, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Rotate ${clip.rotationDegrees}°", fontSize = 11.sp, color = PnTextPrimary)
                }
                OutlinedButton(onClick = onToggleFlip, border = BorderStroke(1.dp, PnBorder)) {
                    Icon(Icons.Rounded.Flip, null, tint = if (clip.flipHorizontal) PnAccent else PnTextPrimary, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Mirror", fontSize = 11.sp, color = PnTextPrimary)
                }
                OutlinedButton(onClick = onToggleMute, border = BorderStroke(1.dp, PnBorder)) {
                    Icon(if (clip.muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp, null, tint = PnAccent, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (clip.muted) "Muted" else "Audio On", fontSize = 11.sp, color = PnTextPrimary)
                }
                OutlinedButton(onClick = onDuplicate, border = BorderStroke(1.dp, PnBorder)) {
                    Icon(Icons.Rounded.ContentCopy, null, tint = PnTextPrimary, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Duplicate", fontSize = 11.sp, color = PnTextPrimary)
                }
                OutlinedButton(onClick = onDelete, border = BorderStroke(1.dp, PnDanger.copy(alpha = 0.6f))) {
                    Icon(Icons.Rounded.Delete, null, tint = PnDanger, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Delete", fontSize = 11.sp, color = PnDanger)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InlineAspectRatioPanel(
    currentRatio: AspectRatioPreset,
    onSelect: (AspectRatioPreset) -> Unit,
    onBackToTimeline: () -> Unit,
    onDone: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(PnBg)) {
        StudioPanelHeader("Aspect Ratio", onBackToTimeline, onDone)
        FlowRow(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AspectRatioPreset.entries.forEach { preset ->
                val selected = preset == currentRatio
                FilterChip(
                    selected = selected,
                    onClick = { onSelect(preset) },
                    label = { Text(preset.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PnAccent,
                        selectedLabelColor = Color.Black,
                        containerColor = PnCard,
                        labelColor = PnTextPrimary
                    )
                )
            }
        }
    }
}

@Composable
fun InlineCropPanel(
    crop: CropConfig,
    onUpdate: (CropConfig) -> Unit,
    onBackToTimeline: () -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PnBg)
            .verticalScroll(rememberScrollState())
    ) {
        StudioPanelHeader("Crop & Pan", onBackToTimeline, onDone)
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Zoom: ${"%.2f".format(crop.zoom)}x", fontSize = 12.sp, color = PnTextPrimary)
                Text("Reset", fontSize = 12.sp, color = PnAccent, modifier = Modifier.clickable { onUpdate(CropConfig()) })
            }
            Slider(
                value = crop.zoom,
                onValueChange = { onUpdate(crop.copy(zoom = it)) },
                valueRange = 1.0f..2.5f,
                colors = SliderDefaults.colors(thumbColor = PnAccent, activeTrackColor = PnAccent)
            )
            Text("Pan X: ${(crop.panX * 100f).roundToInt()}%", fontSize = 12.sp, color = PnTextSecondary)
            Slider(
                value = crop.panX,
                onValueChange = { onUpdate(crop.copy(panX = it)) },
                valueRange = -0.35f..0.35f,
                colors = SliderDefaults.colors(thumbColor = PnAccent, activeTrackColor = PnAccent)
            )
            Text("Pan Y: ${(crop.panY * 100f).roundToInt()}%", fontSize = 12.sp, color = PnTextSecondary)
            Slider(
                value = crop.panY,
                onValueChange = { onUpdate(crop.copy(panY = it)) },
                valueRange = -0.35f..0.35f,
                colors = SliderDefaults.colors(thumbColor = PnAccent, activeTrackColor = PnAccent)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InlineSimpleToolPanel(
    tool: BottomTool,
    clip: VideoClip,
    playheadInClipMs: Long,
    previewHeightFrac: Float,
    isTimelineExpanded: Boolean,
    onUpdateClip: ((VideoClip) -> VideoClip) -> Unit,
    onAddText: () -> Unit,
    onAddOverlay: () -> Unit,
    onAddCaption: () -> Unit,
    onSetPreviewFrac: (Float) -> Unit,
    onToggleExpandTimeline: () -> Unit,
    onBackToTimeline: () -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PnBg)
            .verticalScroll(rememberScrollState())
    ) {
        StudioPanelHeader(tool.label, onBackToTimeline, onDone)
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
            when (tool) {
                BottomTool.COLOUR -> {
                    val adj = clip.adjustments
                    SimpleLabeledSlider("Temperature", adj.temperature, -100f..100f) { v ->
                        onUpdateClip { it.copy(adjustments = it.adjustments.copy(temperature = v)) }
                    }
                    SimpleLabeledSlider("Tint", adj.tint, -100f..100f) { v ->
                        onUpdateClip { it.copy(adjustments = it.adjustments.copy(tint = v)) }
                    }
                    SimpleLabeledSlider("Saturation", adj.saturation, -100f..100f) { v ->
                        onUpdateClip { it.copy(adjustments = it.adjustments.copy(saturation = v)) }
                    }
                    SimpleLabeledSlider("Vignette", adj.vignette, 0f..100f) { v ->
                        onUpdateClip { it.copy(adjustments = it.adjustments.copy(vignette = v)) }
                    }
                }
                BottomTool.ENHANCE -> {
                    Text("One-tap AI / Smart Enhance", fontSize = 12.sp, color = PnTextSecondary)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SMART_ADJUST_PRESETS.forEach { (name, adj) ->
                            Button(
                                onClick = { onUpdateClip { it.copy(adjustments = adj) } },
                                colors = ButtonDefaults.buttonColors(containerColor = PnCard, contentColor = PnAccent),
                                border = BorderStroke(1.dp, PnBorder)
                            ) {
                                Text(name, fontSize = 12.sp)
                            }
                        }
                        OutlinedButton(onClick = { onUpdateClip { it.copy(adjustments = ColorAdjustments()) } }) {
                            Text("Reset", fontSize = 12.sp, color = PnTextPrimary)
                        }
                    }
                }
                BottomTool.TRANSITION -> {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TransitionStyle.entries.forEach { style ->
                            val selected = clip.transitionStyle == style
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateClip { it.copy(transitionStyle = style) } },
                                label = { Text(style.label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PnAccent, selectedLabelColor = Color.Black)
                            )
                        }
                    }
                }
                BottomTool.KEYFRAMES -> {
                    Text("Keyframes on ${clip.name}: ${clip.keyframesMs.size}", fontSize = 12.sp, color = PnTextPrimary)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val kf = playheadInClipMs.coerceIn(0L, clip.trimmedSourceDurationMs)
                                onUpdateClip { it.copy(keyframesMs = (it.keyframesMs + kf).distinct().sorted()) }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PnAccent, contentColor = Color.Black)
                        ) {
                            Icon(Icons.Rounded.Diamond, null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Keyframe at ${formatTimeMs(playheadInClipMs)}", fontSize = 12.sp)
                        }
                        if (clip.keyframesMs.isNotEmpty()) {
                            OutlinedButton(onClick = { onUpdateClip { it.copy(keyframesMs = emptyList()) } }) {
                                Text("Clear", fontSize = 12.sp, color = PnDanger)
                            }
                        }
                    }
                }
                BottomTool.BACKGROUND -> {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BackgroundMode.entries.forEach { mode ->
                            val selected = clip.background == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateClip { it.copy(background = mode) } },
                                label = { Text(mode.label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PnAccent, selectedLabelColor = Color.Black)
                            )
                        }
                    }
                }
                BottomTool.SMART -> {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onUpdateClip { it.copy(adjustments = SMART_ADJUST_PRESETS.first().second) } },
                            colors = ButtonDefaults.buttonColors(containerColor = PnAccent, contentColor = Color.Black)
                        ) {
                            Text("Auto Grade", fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = {
                            onUpdateClip {
                                it.copy(
                                    adjustments = ColorAdjustments(),
                                    filter = ClipFilter.None,
                                    effect = ClipEffectSpec(),
                                    crop = CropConfig(),
                                    speed = 1f,
                                    rotationDegrees = 0,
                                    flipHorizontal = false
                                )
                            }
                        }) {
                            Icon(Icons.Rounded.Refresh, null, tint = PnDanger, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reset All Edits", fontSize = 12.sp, color = PnDanger)
                        }
                    }
                }
                BottomTool.LAYOUT -> {
                    Text("Preview Frame & Timeline Layout", fontSize = 12.sp, color = PnTextSecondary)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("47%" to 0.24f, "71%" to 0.285f, "100%" to 0.40f, "Fit" to 0.58f).forEach { (label, frac) ->
                            val sel = abs(previewHeightFrac - frac) < 0.03f
                            FilterChip(
                                selected = sel,
                                onClick = { onSetPreviewFrac(frac) },
                                label = { Text("Frame $label", fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PnAccent, selectedLabelColor = Color.Black)
                            )
                        }
                        OutlinedButton(onClick = onToggleExpandTimeline) {
                            Text(if (isTimelineExpanded) "Collapse Timeline" else "Expand Timeline", fontSize = 11.sp, color = PnAccent)
                        }
                    }
                }
                BottomTool.TEXT -> {
                    Button(onClick = onAddText, colors = ButtonDefaults.buttonColors(containerColor = PnAccent, contentColor = Color.Black)) {
                        Text("+ Add Text Overlay at Playhead", fontSize = 12.sp)
                    }
                }
                BottomTool.OVERLAY -> {
                    Button(onClick = onAddOverlay, colors = ButtonDefaults.buttonColors(containerColor = PnAccent, contentColor = Color.Black)) {
                        Text("+ Add Photo / Video Overlay", fontSize = 12.sp)
                    }
                }
                BottomTool.CAPTIONS -> {
                    Button(onClick = onAddCaption, colors = ButtonDefaults.buttonColors(containerColor = PnAccent, contentColor = Color.Black)) {
                        Text("+ Add Subtitle / Caption at Playhead", fontSize = 12.sp)
                    }
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun SimpleLabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 12.sp, color = PnTextPrimary)
            Text("${value.roundToInt()}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = PnAccent)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = PnAccent, activeTrackColor = PnAccent),
            modifier = Modifier.height(28.dp)
        )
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
        containerColor = PnCard,
        title = { Text(title, color = PnTextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text(placeholder, color = PnTextSecondary) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PnAccent,
                    unfocusedBorderColor = PnBorder,
                    focusedTextColor = PnTextPrimary,
                    unfocusedTextColor = PnTextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { if (inputText.isNotBlank()) onConfirm(inputText.trim()) },
                enabled = inputText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = PnAccent, contentColor = Color.Black)
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = PnTextSecondary)
            }
        }
    )
}
