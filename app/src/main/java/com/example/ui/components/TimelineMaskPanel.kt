package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AutoHardsubScanState
import com.example.data.HardsubMaskEngine
import com.example.data.HardsubMaskPreset
import com.example.model.HardsubMaskConfig
import com.example.model.HardsubMaskMode
import com.example.ui.theme.CrimsonErrorDark
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.EmeraldTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.GoldTintDark
import com.example.ui.theme.Obsidian800
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleAccent300
import com.example.ui.theme.PurpleAccent400
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import kotlin.math.roundToInt

/**
 * Interactive Hardsub Cover / Blur Mask preview rendered inside TimelinePreviewViewport directly
 * behind Burmese subtitles. Supports drag repositioning when the Mask tool tab is active.
 */
@Composable
fun LiveHardsubMaskOverlay(
    config: HardsubMaskConfig,
    isEditable: Boolean,
    onDragDeltaFraction: (dxFraction: Float, dyFraction: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!config.enabled) return
    val rect = HardsubMaskEngine.computeNormalizedRect(config)
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val parentWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val parentHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        val leftPx = (rect.left * parentWidthPx).roundToInt()
        val topPx = (rect.top * parentHeightPx).roundToInt()
        val boxWidthDp = with(density) { (rect.width * parentWidthPx).toDp() }
        val boxHeightDp = with(density) { (rect.height * parentHeightPx).toDp() }
        val cornerShape = RoundedCornerShape(config.cornerRadiusDp.dp)
        val strength = config.intensity.coerceIn(0.30f, 1.0f)
        val baseTint = Color(config.tintColorArgb)

        val dragModifier = if (isEditable) {
            Modifier.pointerInput(parentWidthPx, parentHeightPx) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDragDeltaFraction(
                        dragAmount.x / parentWidthPx,
                        dragAmount.y / parentHeightPx,
                    )
                }
            }
        } else {
            Modifier
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(leftPx, topPx) }
                .size(width = boxWidthDp, height = boxHeightDp)
                .clip(cornerShape)
                .then(dragModifier)
                .testTag("timeline_hardsub_mask_live_overlay"),
            contentAlignment = Alignment.Center,
        ) {
            when (config.mode) {
                HardsubMaskMode.BLUR_MASK -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Obsidian950.copy(alpha = 0.25f * strength),
                                        Obsidian950.copy(alpha = 0.62f * strength),
                                        Obsidian950.copy(alpha = 0.28f * strength),
                                    )
                                )
                            ),
                    )
                    // Subtle frosted mist sheen previewing GPU multi-tap blur zone
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.14f * strength),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.5f),
                                radius = (size.width * 0.6f).coerceAtLeast(24f),
                            )
                        )
                    }
                }

                HardsubMaskMode.MOSAIC_PIXEL -> {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cols = 12
                        val rows = 3
                        val cellW = size.width / cols
                        val cellH = size.height / rows
                        for (r in 0 until rows) {
                            for (c in 0 until cols) {
                                val checker = (r + c) % 2 == 0
                                val alpha = (if (checker) 0.52f else 0.34f) * strength
                                drawRect(
                                    color = (if (checker) Obsidian950 else Obsidian800).copy(alpha = alpha),
                                    topLeft = Offset(c * cellW, r * cellH),
                                    size = Size(cellW + 0.5f, cellH + 0.5f),
                                )
                            }
                        }
                    }
                }

                HardsubMaskMode.FEATHERED_BAR -> {
                    val solid = baseTint.copy(alpha = strength)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Transparent,
                                    0.24f to solid,
                                    0.76f to solid,
                                    1.0f to Color.Transparent,
                                )
                            ),
                    )
                }

                HardsubMaskMode.SOLID_BAR -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(baseTint.copy(alpha = strength)),
                    )
                }
            }

            if (isEditable) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(1.5.dp, Gold400.copy(alpha = 0.85f), cornerShape),
                    contentAlignment = Alignment.TopEnd,
                ) {
                    Text(
                        text = config.mode.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                        fontWeight = FontWeight.Bold,
                        color = Obsidian950,
                        modifier = Modifier
                            .background(Gold400.copy(alpha = 0.9f), RoundedCornerShape(bottomStart = 6.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HardsubMaskToolsPanel(
    config: HardsubMaskConfig,
    autoScanState: AutoHardsubScanState = AutoHardsubScanState.Idle,
    onAutoDetectMask: () -> Unit = {},
    onUpdateMask: ((HardsubMaskConfig) -> HardsubMaskConfig) -> Unit,
    onApplyPreset: (HardsubMaskPreset) -> Unit,
    onResetMask: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.BlurOn,
                contentDescription = null,
                tint = Gold400,
                modifier = Modifier.size(18.dp),
            )
            Column {
                Text(
                    text = stringResource(R.string.mask_section_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                )
                Text(
                    text = stringResource(R.string.mask_section_subtitle),
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                )
            }
        }
        Switch(
            checked = config.enabled,
            onCheckedChange = { enabled -> onUpdateMask { it.copy(enabled = enabled) } },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Obsidian950,
                checkedTrackColor = Gold400,
                uncheckedTrackColor = Obsidian800,
            ),
            modifier = Modifier.testTag("timeline_mask_switch"),
        )
    }

    // One-Tap Offline Multi-Language Auto Hardsub Spotter
    val isScanning = autoScanState is AutoHardsubScanState.Scanning
    Surface(
        color = Obsidian950,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            1.dp,
            when (autoScanState) {
                is AutoHardsubScanState.Detected -> EmeraldSuccessDark.copy(alpha = 0.7f)
                is AutoHardsubScanState.Failed -> CrimsonErrorDark.copy(alpha = 0.6f)
                else -> PurpleAccent400.copy(alpha = 0.65f)
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("timeline_mask_auto_spotter_card"),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onAutoDetectMask,
                enabled = !isScanning,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PurpleAccent400,
                    contentColor = PureWhite,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("timeline_mask_auto_spotter_button"),
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        color = Gold300,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.mask_auto_spotter_scanning),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.mask_auto_spotter_btn),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            when (autoScanState) {
                is AutoHardsubScanState.Detected -> {
                    Surface(
                        color = EmeraldTintDark,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.mask_auto_spotter_found_badge,
                                autoScanState.result.summaryMm,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldSuccessDark,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("timeline_mask_auto_spotter_result"),
                        )
                    }
                }
                is AutoHardsubScanState.NotFound -> {
                    Text(
                        text = stringResource(R.string.mask_auto_spotter_not_found),
                        style = MaterialTheme.typography.labelSmall,
                        color = Gold300,
                    )
                }
                is AutoHardsubScanState.Failed -> {
                    Text(
                        text = autoScanState.message,
                        style = MaterialTheme.typography.labelSmall,
                        color = CrimsonErrorDark,
                    )
                }
                else -> Unit
            }
        }
    }

    if (config.enabled) {
        Text(
            text = stringResource(R.string.mask_drag_hint),
            style = MaterialTheme.typography.labelSmall,
            color = Gold300,
        )
    }

    // 4 Mask Effect Modes
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.mask_mode_label),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Slate200,
        )
        TextButton(
            onClick = onResetMask,
            modifier = Modifier.testTag("timeline_mask_reset_btn"),
        ) {
            Icon(
                imageVector = Icons.Rounded.RestartAlt,
                contentDescription = null,
                tint = Gold400,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.mask_reset_btn),
                style = MaterialTheme.typography.labelSmall,
                color = Gold300,
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        HardsubMaskMode.entries.forEach { mode ->
            val selected = config.mode == mode
            Surface(
                color = if (selected) GoldTintDark else Obsidian950,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.2.dp, if (selected) Gold400 else PurpleBorder),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .minimumInteractiveComponentSize()
                    .clickable {
                        onUpdateMask { it.copy(enabled = true, mode = mode) }
                    }
                    .testTag("timeline_mask_mode_${mode.name}"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Gold300 else PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = mode.badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = if (selected) Gold400 else Slate400,
                        maxLines = 1,
                    )
                }
            }
        }
    }

    // Quick Placement Presets
    Text(
        text = stringResource(R.string.mask_preset_label),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = Slate200,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HardsubMaskEngine.PRESETS.forEach { preset ->
            val isMatch = kotlin.math.abs(config.centerYFraction - preset.centerY) < 0.03f &&
                kotlin.math.abs(config.widthFraction - preset.width) < 0.04f &&
                kotlin.math.abs(config.heightFraction - preset.height) < 0.03f
            Surface(
                color = if (isMatch) GoldTintDark else Obsidian950,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (isMatch) Gold400 else PurpleBorder),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .minimumInteractiveComponentSize()
                    .clickable { onApplyPreset(preset) }
                    .testTag("timeline_mask_preset_${preset.id}"),
            ) {
                Text(
                    text = preset.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isMatch) FontWeight.Bold else FontWeight.Medium,
                    color = if (isMatch) Gold300 else Slate200,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
        }
    }

    // Tint Swatches for Solid/Feathered Bar
    if (config.mode == HardsubMaskMode.SOLID_BAR || config.mode == HardsubMaskMode.FEATHERED_BAR) {
        Text(
            text = stringResource(R.string.mask_color_label),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Slate200,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            val coverTints = listOf(
                "obsidian" to 0xE6090711L,
                "black" to 0xFF000000L,
                "plum" to 0xE6221138L,
                "slate" to 0xE6182032L,
                "navy" to 0xE60D1B2AL,
            )
            coverTints.forEach { (key, argb) ->
                val selected = config.tintColorArgb == argb
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) Gold400 else PurpleBorder,
                            shape = CircleShape,
                        )
                        .clickable { onUpdateMask { it.copy(tintColorArgb = argb) } }
                        .testTag("timeline_mask_color_$key"),
                )
            }
        }
    }

    // Position & Dimension Sliders
    Column {
        MaskLabeledSlider(
            label = stringResource(R.string.mask_pos_y_label),
            valueLabel = "${(config.centerYFraction * 100).roundToInt()}%",
            value = config.centerYFraction,
            range = 0.08f..0.94f,
            accentGold = true,
            testTag = "timeline_mask_y_slider",
            onValueChange = { y -> onUpdateMask { it.copy(centerYFraction = y) } },
        )
        MaskLabeledSlider(
            label = stringResource(R.string.mask_width_label),
            valueLabel = "${(config.widthFraction * 100).roundToInt()}%",
            value = config.widthFraction,
            range = 0.25f..1.0f,
            accentGold = true,
            testTag = "timeline_mask_width_slider",
            onValueChange = { w -> onUpdateMask { it.copy(widthFraction = w) } },
        )
        MaskLabeledSlider(
            label = stringResource(R.string.mask_height_label),
            valueLabel = "${(config.heightFraction * 100).roundToInt()}%",
            value = config.heightFraction,
            range = 0.06f..0.36f,
            accentGold = false,
            testTag = "timeline_mask_height_slider",
            onValueChange = { h -> onUpdateMask { it.copy(heightFraction = h) } },
        )
        MaskLabeledSlider(
            label = stringResource(R.string.mask_intensity_label),
            valueLabel = "${(config.intensity * 100).roundToInt()}%",
            value = config.intensity,
            range = 0.30f..1.0f,
            accentGold = true,
            testTag = "timeline_mask_intensity_slider",
            onValueChange = { strength -> onUpdateMask { it.copy(intensity = strength) } },
        )
        MaskLabeledSlider(
            label = stringResource(R.string.mask_radius_label),
            valueLabel = "${config.cornerRadiusDp.roundToInt()} dp",
            value = config.cornerRadiusDp,
            range = 0f..24f,
            accentGold = false,
            testTag = "timeline_mask_radius_slider",
            onValueChange = { r -> onUpdateMask { it.copy(cornerRadiusDp = r) } },
        )
    }
}

@Composable
private fun MaskLabeledSlider(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accentGold: Boolean,
    testTag: String,
    onValueChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Slate400,
        )
        Text(
            text = valueLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (accentGold) Gold300 else PurpleAccent300,
        )
    }
    Slider(
        value = value.coerceIn(range.start, range.endInclusive),
        onValueChange = onValueChange,
        valueRange = range,
        colors = SliderDefaults.colors(
            thumbColor = if (accentGold) Gold400 else PurpleAccent300,
            activeTrackColor = if (accentGold) Gold400 else PurpleAccent400,
            inactiveTrackColor = Obsidian800,
        ),
        modifier = Modifier.testTag(testTag),
    )
}
