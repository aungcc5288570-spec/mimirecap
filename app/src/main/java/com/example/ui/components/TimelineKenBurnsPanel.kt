package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.KenBurnsMotionConfig
import com.example.model.KenBurnsMotionPreset
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.EmeraldTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.GoldTintDark
import com.example.ui.theme.Obsidian800
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleAccent300
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCardElevated
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimelineKenBurnsPanel(
    config: KenBurnsMotionConfig,
    beatPeakCount: Int,
    onUpdateConfig: ((KenBurnsMotionConfig) -> KenBurnsMotionConfig) -> Unit,
    onApplyPreset: (KenBurnsMotionPreset) -> Unit,
    onRefreshBeatPeaks: () -> Unit,
    onResetConfig: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("timeline_ken_burns_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header + Beat Peak pill + Switch
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesomeMotion,
                    contentDescription = null,
                    tint = if (config.enabled) EmeraldSuccessDark else Gold400,
                    modifier = Modifier.size(20.dp),
                )
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.kenburns_panel_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        if (config.enabled && beatPeakCount > 0) {
                            Surface(
                                color = EmeraldTintDark,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.6f)),
                            ) {
                                Text(
                                    text = stringResource(R.string.kenburns_peaks_badge, beatPeakCount),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldSuccessDark,
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                        .testTag("kenburns_beat_peaks_badge"),
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.kenburns_panel_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                    )
                }
            }

            Switch(
                checked = config.enabled,
                onCheckedChange = { enabled ->
                    if (enabled && config.preset == KenBurnsMotionPreset.OFF) {
                        onApplyPreset(KenBurnsMotionPreset.REELS_DYNAMIC)
                    } else {
                        onUpdateConfig { it.copy(enabled = enabled) }
                    }
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Obsidian950,
                    checkedTrackColor = Gold400,
                    uncheckedTrackColor = Obsidian800,
                ),
                modifier = Modifier.testTag("kenburns_master_switch"),
            )
        }

        // Quick Motion Presets
        Text(
            text = stringResource(R.string.kenburns_presets_label),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Slate200,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KenBurnsMotionPreset.entries.forEach { preset ->
                val selected = config.preset == preset && (preset != KenBurnsMotionPreset.OFF || !config.enabled)
                Surface(
                    color = if (selected) GoldTintDark else Obsidian950,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(if (selected) 1.4.dp else 1.dp, if (selected) Gold400 else PurpleBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .minimumInteractiveComponentSize()
                        .clickable { onApplyPreset(preset) }
                        .testTag("kenburns_preset_${preset.name}"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Gold300 else PureWhite,
                        )
                        Text(
                            text = preset.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) Gold400 else Slate400,
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = PurpleBorder)

        // Slow Ken Burns Zoom Slider
        KenBurnsLabeledSlider(
            label = stringResource(R.string.kenburns_slow_zoom_label),
            valueText = "+${(config.slowZoomAmount * 100f).roundToInt()}%",
            value = config.slowZoomAmount,
            valueRange = 0.00f..0.18f,
            testTag = "kenburns_slow_zoom_slider",
            onValueChange = { z ->
                onUpdateConfig { it.copy(enabled = true, slowZoomAmount = z) }
            },
        )

        // Pan Drift Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.kenburns_pan_drift_label),
                style = MaterialTheme.typography.bodySmall,
                color = Slate200,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            )
            Switch(
                checked = config.panDriftEnabled,
                onCheckedChange = { pan ->
                    onUpdateConfig { it.copy(enabled = true, panDriftEnabled = pan) }
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Obsidian950,
                    checkedTrackColor = Gold400,
                ),
                modifier = Modifier.testTag("kenburns_pan_switch"),
            )
        }

        // Beat Punch-Zoom Sync Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.kenburns_punch_beats_label),
                style = MaterialTheme.typography.bodySmall,
                color = Slate200,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            )
            Switch(
                checked = config.punchZoomOnBeats,
                onCheckedChange = { beats ->
                    onUpdateConfig { it.copy(enabled = true, punchZoomOnBeats = beats) }
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Obsidian950,
                    checkedTrackColor = EmeraldSuccessDark,
                ),
                modifier = Modifier.testTag("kenburns_punch_beats_switch"),
            )
        }

        if (config.punchZoomOnBeats) {
            KenBurnsLabeledSlider(
                label = stringResource(R.string.kenburns_punch_strength_label),
                valueText = "+${(config.punchStrength * 100f).roundToInt()}%",
                value = config.punchStrength,
                valueRange = 0.02f..0.15f,
                testTag = "kenburns_punch_strength_slider",
                onValueChange = { p ->
                    onUpdateConfig { it.copy(enabled = true, punchStrength = p) }
                },
            )
        }

        val cycleSec = (config.cycleDurationMs / 1_000f).roundToInt().coerceIn(4, 16)
        KenBurnsLabeledSlider(
            label = stringResource(R.string.kenburns_cycle_sec_label, cycleSec),
            valueText = "${cycleSec}s",
            value = config.cycleDurationMs.toFloat(),
            valueRange = 4_000f..16_000f,
            testTag = "kenburns_cycle_slider",
            onValueChange = { ms ->
                onUpdateConfig { it.copy(enabled = true, cycleDurationMs = ms.toLong()) }
            },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onRefreshBeatPeaks,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, PurpleAccent300.copy(alpha = 0.75f)),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("kenburns_refresh_beats_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = PurpleAccent300,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.kenburns_refresh_beats_btn),
                    style = MaterialTheme.typography.labelMedium,
                    color = PureWhite,
                )
            }

            OutlinedButton(
                onClick = onResetConfig,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, PurpleBorder),
                modifier = Modifier
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("kenburns_reset_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = stringResource(R.string.kenburns_reset_btn),
                    tint = Slate400,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun KenBurnsLabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    testTag: String,
    onValueChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Slate200,
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Gold300,
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = Gold400,
                activeTrackColor = Gold400,
                inactiveTrackColor = PurpleCardElevated,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}
