package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.model.EmotionRealityPreset
import com.example.model.NeuralVoiceConfig
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.EmeraldTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.GoldTintDark
import com.example.ui.theme.Obsidian700
import com.example.ui.theme.Obsidian900
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleAccent300
import com.example.ui.theme.PurpleAccent400
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCardElevated
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceMasteringModeCard(
    config: NeuralVoiceConfig,
    onToggleCompressor: (Boolean) -> Unit,
    onCompressorStrengthChange: (Float) -> Unit,
    onToggleDeEsser: (Boolean) -> Unit,
    onDeEsserStrengthChange: (Float) -> Unit,
    onToggleVoiceReality: (Boolean) -> Unit = {},
    onBreathingRealismChange: (Float) -> Unit = {},
    onEmotionExpressivenessChange: (Float) -> Unit = {},
    onSelectEmotionPreset: (EmotionRealityPreset) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val activeCount = (if (config.autoLoudnessCompressorEnabled) 1 else 0) +
        (if (config.softDeEsserEnabled) 1 else 0) +
        (if (config.voiceRealityEnabled) 1 else 0)

    Surface(
        color = Obsidian900,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            1.dp,
            if (activeCount > 0) Gold400.copy(alpha = 0.45f) else PurpleBorder,
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("voice_mastering_card"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.nv_mastering_card_title),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                }

                Surface(
                    color = if (activeCount > 0) EmeraldTintDark else PurpleCardElevated,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(
                        1.dp,
                        if (activeCount > 0) EmeraldSuccessDark.copy(alpha = 0.6f) else PurpleBorder,
                    ),
                ) {
                    Text(
                        text = if (activeCount > 0) {
                            stringResource(R.string.nv_mastering_badge_active, activeCount)
                        } else {
                            stringResource(R.string.nv_mastering_badge_off)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (activeCount > 0) EmeraldSuccessDark else Slate400,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            // Mode 1: AI Voice Emotion & Breathing Reality (#11)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.nv_mode_reality_title),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Gold300,
                        )
                        Text(
                            text = stringResource(R.string.nv_mode_reality_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                        )
                    }
                    Switch(
                        checked = config.voiceRealityEnabled,
                        onCheckedChange = onToggleVoiceReality,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Obsidian950,
                            checkedTrackColor = Gold400,
                        ),
                        modifier = Modifier.testTag("tts_voice_reality_switch"),
                    )
                }

                AnimatedVisibility(visible = config.voiceRealityEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            EmotionRealityPreset.entries.forEach { preset ->
                                MasteringPresetChip(
                                    label = preset.labelMm,
                                    selected = config.emotionPreset == preset,
                                    isGold = true,
                                    onClick = { onSelectEmotionPreset(preset) },
                                    modifier = Modifier.testTag("tts_emotion_preset_${preset.name}"),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.nv_emotion_expr_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate200,
                            )
                            Text(
                                text = "${(config.emotionExpressiveness * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Gold300,
                            )
                        }
                        Slider(
                            value = config.emotionExpressiveness,
                            onValueChange = onEmotionExpressivenessChange,
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = Gold400,
                                activeTrackColor = Gold400,
                                inactiveTrackColor = Obsidian700,
                            ),
                            modifier = Modifier.testTag("tts_emotion_expressiveness_slider"),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.nv_breathing_realism_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate200,
                            )
                            Text(
                                text = "${(config.breathingRealism * 100f).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PurpleAccent300,
                            )
                        }
                        Slider(
                            value = config.breathingRealism,
                            onValueChange = onBreathingRealismChange,
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = PurpleAccent400,
                                activeTrackColor = PurpleAccent400,
                                inactiveTrackColor = Obsidian700,
                            ),
                            modifier = Modifier.testTag("tts_breathing_realism_slider"),
                        )
                    }
                }
            }

            HorizontalDivider(color = PurpleBorder.copy(alpha = 0.65f))

            // Mode 2: Auto Loudness & Voice Compressor
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.nv_mode_compressor_title),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Slate200,
                        )
                        Text(
                            text = stringResource(R.string.nv_mode_compressor_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                        )
                    }
                    Switch(
                        checked = config.autoLoudnessCompressorEnabled,
                        onCheckedChange = onToggleCompressor,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Obsidian950,
                            checkedTrackColor = Gold400,
                        ),
                        modifier = Modifier.testTag("tts_compressor_switch"),
                    )
                }

                AnimatedVisibility(visible = config.autoLoudnessCompressorEnabled) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        MasteringPresetChip(
                            label = stringResource(R.string.nv_mastering_soft_label),
                            selected = abs(config.compressorStrength - 0.35f) < 0.14f,
                            isGold = true,
                            onClick = { onCompressorStrengthChange(0.35f) },
                            modifier = Modifier.testTag("tts_compressor_preset_soft"),
                        )
                        MasteringPresetChip(
                            label = stringResource(R.string.nv_mastering_studio_label),
                            selected = abs(config.compressorStrength - 0.65f) < 0.15f,
                            isGold = true,
                            onClick = { onCompressorStrengthChange(0.65f) },
                            modifier = Modifier.testTag("tts_compressor_preset_studio"),
                        )
                        MasteringPresetChip(
                            label = stringResource(R.string.nv_mastering_punch_label),
                            selected = config.compressorStrength >= 0.80f,
                            isGold = true,
                            onClick = { onCompressorStrengthChange(0.95f) },
                            modifier = Modifier.testTag("tts_compressor_preset_punch"),
                        )
                    }
                }
            }

            HorizontalDivider(color = PurpleBorder.copy(alpha = 0.65f))

            // Mode 3: Soft De-Esser (Harsh Sibilance Control)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.nv_mode_deesser_title),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Slate200,
                        )
                        Text(
                            text = stringResource(R.string.nv_mode_deesser_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                        )
                    }
                    Switch(
                        checked = config.softDeEsserEnabled,
                        onCheckedChange = onToggleDeEsser,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Obsidian950,
                            checkedTrackColor = PurpleAccent300,
                        ),
                        modifier = Modifier.testTag("tts_deesser_switch"),
                    )
                }

                AnimatedVisibility(visible = config.softDeEsserEnabled) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        MasteringPresetChip(
                            label = stringResource(R.string.nv_deesser_light_label),
                            selected = abs(config.deEsserStrength - 0.35f) < 0.14f,
                            isGold = false,
                            onClick = { onDeEsserStrengthChange(0.35f) },
                            modifier = Modifier.testTag("tts_deesser_preset_light"),
                        )
                        MasteringPresetChip(
                            label = stringResource(R.string.nv_deesser_balanced_label),
                            selected = abs(config.deEsserStrength - 0.65f) < 0.15f,
                            isGold = false,
                            onClick = { onDeEsserStrengthChange(0.65f) },
                            modifier = Modifier.testTag("tts_deesser_preset_balanced"),
                        )
                        MasteringPresetChip(
                            label = stringResource(R.string.nv_deesser_smooth_label),
                            selected = config.deEsserStrength >= 0.80f,
                            isGold = false,
                            onClick = { onDeEsserStrengthChange(0.92f) },
                            modifier = Modifier.testTag("tts_deesser_preset_smooth"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MasteringPresetChip(
    label: String,
    selected: Boolean,
    isGold: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeBg = if (isGold) GoldTintDark else PurpleTintDark
    val activeBorder = if (isGold) Gold400 else PurpleAccent300
    val activeText = if (isGold) Gold300 else PurpleAccent300
    Surface(
        color = if (selected) activeBg else PurpleCardElevated,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, if (selected) activeBorder else PurpleBorder),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) activeText else Slate400,
            )
        }
    }
}
