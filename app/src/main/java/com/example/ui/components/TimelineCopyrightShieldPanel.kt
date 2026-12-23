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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CopyrightShieldEngine
import com.example.model.CopyrightShieldConfig
import com.example.model.CopyrightShieldPreset
import com.example.model.ShieldColorTone
import com.example.model.VideoUpscaleTarget
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.EmeraldTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.GoldTintDark
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleAccent300
import com.example.ui.theme.PurpleAccent400
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCardElevated
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimelineCopyrightShieldPanel(
    config: CopyrightShieldConfig,
    onUpdateShield: ((CopyrightShieldConfig) -> CopyrightShieldConfig) -> Unit,
    onApplyPreset: (CopyrightShieldPreset) -> Unit,
    onSliceTimelineClips: () -> Unit,
    onResetShield: () -> Unit,
    smartFairUseScore: Int? = null,
    onAutoFixSmartFairUse: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val protectionScore = CopyrightShieldEngine.estimateProtectionScore(config)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("timeline_copyright_shield_panel"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (smartFairUseScore != null && onAutoFixSmartFairUse != null) {
            val fairColor = when {
                smartFairUseScore >= 80 -> EmeraldSuccessDark
                smartFairUseScore >= 55 -> Gold400
                else -> PurpleAccent300
            }
            Surface(
                color = Obsidian950,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, fairColor.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("timeline_fairuse_quick_bar"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Balance,
                            contentDescription = null,
                            tint = fairColor,
                            modifier = Modifier.size(18.dp),
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.fairuse_card_title),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                            )
                            Text(
                                text = "Score: $smartFairUseScore/100",
                                style = MaterialTheme.typography.labelSmall,
                                color = fairColor,
                            )
                        }
                    }
                    Surface(
                        color = GoldTintDark,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .clip(CircleShape)
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onAutoFixSmartFairUse)
                            .testTag("timeline_fairuse_autofix_chip"),
                    ) {
                        Text(
                            text = "Auto-Fix",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
        // Header + Protection Score Pill + Master Toggle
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
                    imageVector = Icons.Rounded.Security,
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
                            text = stringResource(R.string.shield_panel_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Surface(
                            color = if (protectionScore >= 60) EmeraldTintDark else if (config.enabled) GoldTintDark else Obsidian950,
                            shape = CircleShape,
                            border = BorderStroke(
                                1.dp,
                                if (protectionScore >= 60) EmeraldSuccessDark.copy(alpha = 0.6f) else if (config.enabled) Gold400.copy(alpha = 0.6f) else PurpleBorder,
                            ),
                        ) {
                            Text(
                                text = if (config.enabled) "$protectionScore% Shield" else "ပိတ်",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (protectionScore >= 60) EmeraldSuccessDark else if (config.enabled) Gold300 else Slate400,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                    .testTag("shield_strength_badge"),
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.shield_panel_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                    )
                }
            }

            Switch(
                checked = config.enabled,
                onCheckedChange = { enabled ->
                    if (enabled && config.preset == CopyrightShieldPreset.OFF) {
                        onApplyPreset(CopyrightShieldPreset.YOUTUBE_SAFE)
                    } else {
                        onUpdateShield { it.copy(enabled = enabled) }
                    }
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Obsidian950,
                    checkedTrackColor = Gold400,
                    uncheckedThumbColor = Slate400,
                    uncheckedTrackColor = Obsidian950,
                ),
                modifier = Modifier.testTag("shield_master_switch"),
            )
        }

        // Quick 1-Tap Anti-Claim Presets
        Text(
            text = stringResource(R.string.shield_presets_label),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Slate200,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CopyrightShieldPreset.entries.forEach { preset ->
                val selected = config.preset == preset && (preset != CopyrightShieldPreset.OFF || !config.enabled)
                Surface(
                    color = if (selected) GoldTintDark else Obsidian950,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(if (selected) 1.4.dp else 1.dp, if (selected) Gold400 else PurpleBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .minimumInteractiveComponentSize()
                        .clickable { onApplyPreset(preset) }
                        .testTag("shield_preset_${preset.name}"),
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

        if (config.enabled && config.preset == CopyrightShieldPreset.YOUTUBE_SAFE) {
            Surface(
                color = EmeraldTintDark,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shield_youtube_active_banner"),
            ) {
                Text(
                    text = stringResource(R.string.shield_youtube_active_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldSuccessDark,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        }

        Surface(
            color = Obsidian950,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, PurpleBorder.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("shield_youtube_honest_note"),
        ) {
            Text(
                text = stringResource(R.string.shield_youtube_honest_note),
                style = MaterialTheme.typography.labelSmall,
                color = Slate400,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }

        HorizontalDivider(color = PurpleBorder)

        // Horizontal Mirror Flip Card
        Surface(
            color = Obsidian950,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(
                1.dp,
                if (config.enabled && config.mirrorHorizontal) Gold400.copy(alpha = 0.7f) else PurpleBorder,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flip,
                        contentDescription = null,
                        tint = if (config.mirrorHorizontal) Gold400 else Slate400,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.shield_mirror_label),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = stringResource(R.string.shield_mirror_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                        )
                    }
                }
                Switch(
                    checked = config.mirrorHorizontal,
                    onCheckedChange = { mirror ->
                        onUpdateShield { it.copy(enabled = true, mirrorHorizontal = mirror) }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Obsidian950,
                        checkedTrackColor = Gold400,
                    ),
                    modifier = Modifier.testTag("shield_mirror_switch"),
                )
            }
        }

        // Micro Auto-Zoom Slider (1.00x .. 1.20x)
        ShieldLabeledSlider(
            label = stringResource(R.string.shield_zoom_label),
            valueText = String.format(Locale.US, "%.2fx", config.microZoomScale),
            value = config.microZoomScale,
            valueRange = 1.00f..1.20f,
            onValueChange = { z ->
                onUpdateShield { it.copy(enabled = true, microZoomScale = z) }
            },
        )

        // Subtle Rotation Tilt Slider (-2.5° .. +2.5°)
        ShieldLabeledSlider(
            label = stringResource(R.string.shield_tilt_label),
            valueText = String.format(Locale.US, "%+.1f°", config.subtleRotationDeg),
            value = config.subtleRotationDeg,
            valueRange = -2.5f..2.5f,
            onValueChange = { deg ->
                onUpdateShield { it.copy(enabled = true, subtleRotationDeg = deg) }
            },
        )

        HorizontalDivider(color = PurpleBorder)

        // Cinema Color LUT Tone Selector
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoFixHigh,
                contentDescription = null,
                tint = PurpleAccent300,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(R.string.shield_color_tone_label),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Slate200,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ShieldColorTone.entries.forEach { tone ->
                val active = config.colorTone == tone
                Surface(
                    color = if (active) PurpleTintDark else Obsidian950,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (active) PurpleAccent400 else PurpleBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .minimumInteractiveComponentSize()
                        .clickable {
                            onUpdateShield { it.copy(enabled = true, colorTone = tone) }
                        }
                        .testTag("shield_tone_${tone.name}"),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = tone.badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (active) Gold300 else PureWhite,
                            maxLines = 1,
                        )
                        Text(
                            text = tone.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) PurpleAccent300 else Slate400,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Brightness, Contrast, Vignette sliders
        ShieldLabeledSlider(
            label = stringResource(R.string.shield_contrast_label),
            valueText = String.format(Locale.US, "%.2fx", config.contrastScale),
            value = config.contrastScale,
            valueRange = 0.85f..1.22f,
            onValueChange = { c ->
                onUpdateShield { it.copy(enabled = true, contrastScale = c) }
            },
        )
        ShieldLabeledSlider(
            label = stringResource(R.string.shield_brightness_label),
            valueText = String.format(Locale.US, "%+d%%", (config.brightnessShift * 100f).roundToInt()),
            value = config.brightnessShift,
            valueRange = -0.14f..0.14f,
            onValueChange = { b ->
                onUpdateShield { it.copy(enabled = true, brightnessShift = b) }
            },
        )
        ShieldLabeledSlider(
            label = stringResource(R.string.shield_vignette_label),
            valueText = "${(config.vignetteStrength * 100f).roundToInt()}%",
            value = config.vignetteStrength,
            valueRange = 0.0f..0.50f,
            onValueChange = { v ->
                onUpdateShield { it.copy(enabled = true, vignetteStrength = v) }
            },
        )

        // Blood / Gore Red Desaturation Filter (#12 Dollar-Safe Video Guard)
        Surface(
            color = Obsidian950,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(
                1.dp,
                if (config.bloodFilterEnabled) Gold400.copy(alpha = 0.7f) else PurpleBorder,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.shield_blood_filter_label),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = stringResource(R.string.shield_blood_filter_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                        )
                    }
                    Switch(
                        checked = config.bloodFilterEnabled,
                        onCheckedChange = { blood ->
                            onUpdateShield { it.copy(bloodFilterEnabled = blood) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Obsidian950,
                            checkedTrackColor = Gold400,
                        ),
                        modifier = Modifier.testTag("shield_blood_filter_switch"),
                    )
                }
                if (config.bloodFilterEnabled) {
                    ShieldLabeledSlider(
                        label = stringResource(
                            R.string.dollar_safe_blood_strength,
                            (config.bloodFilterStrength * 100f).roundToInt(),
                        ),
                        valueText = "${(config.bloodFilterStrength * 100f).roundToInt()}%",
                        value = config.bloodFilterStrength,
                        valueRange = 0.20f..1.00f,
                        onValueChange = { s ->
                            onUpdateShield { it.copy(bloodFilterEnabled = true, bloodFilterStrength = s) }
                        },
                    )
                }
            }
        }

        // #6 — 2.5D Cinema Parallax & 60fps Smooth Boost
        Surface(
            color = Obsidian950,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(
                1.dp,
                if (config.cinemaParallaxEnabled || config.smooth60FpsEnabled) Gold400.copy(alpha = 0.7f) else PurpleBorder,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.cinema_parallax_toggle_label),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = stringResource(R.string.cinema_parallax_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                        )
                    }
                    Switch(
                        checked = config.cinemaParallaxEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateShield { it.copy(cinemaParallaxEnabled = enabled) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Obsidian950,
                            checkedTrackColor = Gold400,
                        ),
                        modifier = Modifier.testTag("timeline_cinema_parallax_switch"),
                    )
                }
                if (config.cinemaParallaxEnabled) {
                    ShieldLabeledSlider(
                        label = stringResource(
                            R.string.cinema_parallax_strength_label,
                            (config.cinemaParallaxStrength * 100f).roundToInt(),
                        ),
                        valueText = "${(config.cinemaParallaxStrength * 100f).roundToInt()}%",
                        value = config.cinemaParallaxStrength,
                        valueRange = 0.20f..1.00f,
                        onValueChange = { p ->
                            onUpdateShield { it.copy(cinemaParallaxEnabled = true, cinemaParallaxStrength = p) }
                        },
                    )
                }
                HorizontalDivider(color = PurpleBorder.copy(alpha = 0.6f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.cinema_60fps_toggle_label),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = stringResource(R.string.cinema_60fps_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                        )
                    }
                    Switch(
                        checked = config.smooth60FpsEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateShield { it.copy(smooth60FpsEnabled = enabled) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Obsidian950,
                            checkedTrackColor = Gold400,
                        ),
                        modifier = Modifier.testTag("timeline_cinema_60fps_switch"),
                    )
                }
            }
        }

        // #16 — AI Video Super-Resolution & 4K Crisp Upscaler
        Surface(
            color = Obsidian950,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(
                1.dp,
                if (config.aiSuperResEnabled) Gold400.copy(alpha = 0.75f) else PurpleBorder,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("timeline_ai_super_res_card"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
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
                            imageVector = Icons.Rounded.HighQuality,
                            contentDescription = null,
                            tint = if (config.aiSuperResEnabled) Gold400 else Slate400,
                            modifier = Modifier.size(18.dp),
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.super_res_toggle_label),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                            )
                            Text(
                                text = stringResource(R.string.super_res_toggle_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400,
                            )
                        }
                    }
                    Switch(
                        checked = config.aiSuperResEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateShield { it.copy(aiSuperResEnabled = enabled) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Obsidian950,
                            checkedTrackColor = Gold400,
                        ),
                        modifier = Modifier.testTag("timeline_ai_super_res_switch"),
                    )
                }

                if (config.aiSuperResEnabled) {
                    Text(
                        text = stringResource(R.string.super_res_target_label),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Slate200,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        VideoUpscaleTarget.entries.forEach { target ->
                            val active = config.upscaleTarget == target
                            Surface(
                                color = if (active) GoldTintDark else Obsidian950,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    if (active) 1.4.dp else 1.dp,
                                    if (active) Gold400 else PurpleBorder,
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        onUpdateShield { it.copy(aiSuperResEnabled = true, upscaleTarget = target) }
                                    }
                                    .testTag("timeline_upscale_target_${target.name}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = target.badge,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) Gold300 else PureWhite,
                                    )
                                    Text(
                                        text = target.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) Gold400 else Slate400,
                                    )
                                }
                            }
                        }
                    }

                    ShieldLabeledSlider(
                        label = stringResource(
                            R.string.super_res_detail_label,
                            (config.superResStrength * 100f).roundToInt(),
                        ),
                        valueText = "${(config.superResStrength * 100f).roundToInt()}%",
                        value = config.superResStrength,
                        valueRange = 0.20f..1.00f,
                        onValueChange = { s ->
                            onUpdateShield { it.copy(aiSuperResEnabled = true, superResStrength = s) }
                        },
                    )
                    ShieldLabeledSlider(
                        label = stringResource(
                            R.string.super_res_deblock_label,
                            (config.deblockDenoiseStrength * 100f).roundToInt(),
                        ),
                        valueText = "${(config.deblockDenoiseStrength * 100f).roundToInt()}%",
                        value = config.deblockDenoiseStrength,
                        valueRange = 0.00f..1.00f,
                        onValueChange = { d ->
                            onUpdateShield { it.copy(aiSuperResEnabled = true, deblockDenoiseStrength = d) }
                        },
                    )
                }
            }
        }

        HorizontalDivider(color = PurpleBorder)

        // Speed Ramp + Jitter + Auto-Slice Controls
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Speed,
                contentDescription = null,
                tint = Gold400,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(R.string.shield_speed_label),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Slate200,
            )
        }

        ShieldLabeledSlider(
            label = stringResource(R.string.shield_base_speed_label),
            valueText = String.format(Locale.US, "%.2fx", config.bypassSpeedMultiplier),
            value = config.bypassSpeedMultiplier,
            valueRange = 1.00f..1.20f,
            onValueChange = { spd ->
                onUpdateShield { it.copy(enabled = true, bypassSpeedMultiplier = spd) }
            },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.shield_jitter_label),
                style = MaterialTheme.typography.bodySmall,
                color = Slate200,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = config.alternateSpeedJitter,
                onCheckedChange = { j ->
                    onUpdateShield { it.copy(enabled = true, alternateSpeedJitter = j) }
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Obsidian950,
                    checkedTrackColor = Gold400,
                ),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.shield_auto_slice_label, config.sliceIntervalSec),
                style = MaterialTheme.typography.bodySmall,
                color = Slate200,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = config.autoSliceEnabled,
                onCheckedChange = { slice ->
                    onUpdateShield { it.copy(enabled = true, autoSliceEnabled = slice) }
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Obsidian950,
                    checkedTrackColor = Gold400,
                ),
            )
        }

        // Slice interval presets (4s, 5s, 6s, 8s)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(4, 5, 6, 8).forEach { sec ->
                val active = config.sliceIntervalSec == sec
                Surface(
                    color = if (active) GoldTintDark else Obsidian950,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, if (active) Gold400 else PurpleBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .minimumInteractiveComponentSize()
                        .clickable {
                            onUpdateShield { it.copy(enabled = true, sliceIntervalSec = sec) }
                        },
                ) {
                    Text(
                        text = "${sec}s",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        color = if (active) Gold300 else Slate400,
                        modifier = Modifier.padding(vertical = 8.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        }

        // One-Tap Slice Clips on Timeline Now + Reset Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onSliceTimelineClips,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PurpleAccent400,
                    contentColor = PureWhite,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("shield_slice_now_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCut,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.shield_slice_now_btn, config.sliceIntervalSec),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            OutlinedButton(
                onClick = onResetShield,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, PurpleBorder),
                modifier = Modifier
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("shield_reset_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = stringResource(R.string.shield_reset_btn),
                    tint = Slate400,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun ShieldLabeledSlider(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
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
        )
    }
}
