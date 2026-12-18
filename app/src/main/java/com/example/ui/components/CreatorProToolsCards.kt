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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import com.example.data.SrtFormatter
import com.example.model.AudioVideoSyncConfig
import com.example.model.CopyrightShieldConfig
import com.example.model.DollarSafeConfig
import com.example.model.DollarSafeReport
import com.example.model.DubbingLanguage
import com.example.model.MultiLangDubbingUiState
import com.example.model.VideoUpscaleTarget
import com.example.ui.theme.CrimsonErrorDark
import com.example.ui.theme.CrimsonTintDark
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.EmeraldTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.GoldTintDark
import com.example.ui.theme.Obsidian800
import com.example.ui.theme.Obsidian900
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleAccent400
import com.example.ui.theme.PurpleAccent500
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCardElevated
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import kotlin.math.roundToInt

/**
 * Feature #12: YouTube Dollar-Safe Censorship Engine Card.
 * Provides sensitive-word scanning, *** script/SRT scrubbing, 1kHz broadcast Beep audio scrubbing,
 * and Red/Blood Desaturation video export filter toggles.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DollarSafeCensorCard(
    config: DollarSafeConfig,
    report: DollarSafeReport,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleBeep: (Boolean) -> Unit,
    onToggleSubtitleMask: (Boolean) -> Unit,
    onToggleBloodFilter: (Boolean) -> Unit,
    onBloodStrengthChange: (Float) -> Unit,
    onScanScript: () -> Unit,
    onApplyCensorToScript: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Obsidian900,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            1.2.dp,
            if (config.enabled) EmeraldSuccessDark.copy(alpha = 0.65f) else PurpleBorder,
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dollar_safe_censor_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = if (config.enabled) EmeraldSuccessDark else Gold400,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.dollar_safe_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = stringResource(R.string.dollar_safe_card_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                        )
                    }
                }
                Switch(
                    checked = config.enabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Obsidian950,
                        checkedTrackColor = EmeraldSuccessDark,
                    ),
                    modifier = Modifier.testTag("dollar_safe_master_switch"),
                )
            }

            // Status summary pill
            val isClean = report.isClean
            Surface(
                color = if (isClean) EmeraldTintDark else CrimsonTintDark,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    1.dp,
                    if (isClean) EmeraldSuccessDark.copy(alpha = 0.6f) else CrimsonErrorDark.copy(alpha = 0.65f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (isClean) {
                            stringResource(R.string.dollar_safe_clean_badge)
                        } else {
                            stringResource(
                                R.string.dollar_safe_hits_badge,
                                report.totalHitCount,
                                report.cueHits.size,
                            )
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isClean) EmeraldSuccessDark else CrimsonErrorDark,
                    )
                    if (report.flaggedTerms.isNotEmpty()) {
                        Text(
                            text = "Flagged: ${report.flaggedTerms.take(8).joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate200,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Toggles
            Surface(
                color = Obsidian950,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, PurpleBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.dollar_safe_beep_toggle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate200,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = config.censorAudioBeep,
                            onCheckedChange = onToggleBeep,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Obsidian950,
                                checkedTrackColor = Gold400,
                            ),
                            modifier = Modifier.testTag("dollar_safe_beep_switch"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.dollar_safe_subtitle_toggle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate200,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = config.censorSubtitles,
                            onCheckedChange = onToggleSubtitleMask,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Obsidian950,
                                checkedTrackColor = Gold400,
                            ),
                            modifier = Modifier.testTag("dollar_safe_sub_switch"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.dollar_safe_blood_toggle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate200,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = config.bloodFilterEnabled,
                            onCheckedChange = onToggleBloodFilter,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Obsidian950,
                                checkedTrackColor = Gold400,
                            ),
                            modifier = Modifier.testTag("dollar_safe_blood_switch"),
                        )
                    }

                    if (config.bloodFilterEnabled) {
                        Text(
                            text = stringResource(
                                R.string.dollar_safe_blood_strength,
                                (config.bloodFilterStrength * 100f).roundToInt(),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                        )
                        Slider(
                            value = config.bloodFilterStrength.coerceIn(0.20f, 1.00f),
                            onValueChange = onBloodStrengthChange,
                            valueRange = 0.20f..1.00f,
                            colors = SliderDefaults.colors(
                                thumbColor = Gold400,
                                activeTrackColor = Gold400,
                                inactiveTrackColor = PurpleCardElevated,
                            ),
                        )
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onScanScript,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, PurpleBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("dollar_safe_scan_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.dollar_safe_scan_btn),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        maxLines = 1,
                    )
                }

                Button(
                    onClick = onApplyCensorToScript,
                    enabled = !isClean,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isClean) Obsidian800 else Gold400,
                        contentColor = if (isClean) Slate400 else Obsidian950,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("dollar_safe_apply_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.dollar_safe_apply_btn),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Features #1 & #6: AI Vocal Remover / SFX Stem Splitter + 2.5D Cinema Parallax & 60fps Boost Card.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VocalRemoverAndCinemaBoostCard(
    syncConfig: AudioVideoSyncConfig,
    copyrightShieldConfig: CopyrightShieldConfig,
    hasVideoLoaded: Boolean,
    isExtractingSfxPreview: Boolean,
    isPlayingSfxPreview: Boolean,
    onToggleVocalRemover: (Boolean) -> Unit,
    onVocalRemoverStrengthChange: (Float) -> Unit,
    onTogglePreviewSfxStem: () -> Unit,
    onToggleCinemaParallax: (Boolean) -> Unit,
    onCinemaParallaxStrengthChange: (Float) -> Unit,
    onToggleSmooth60Fps: (Boolean) -> Unit,
    onToggleAiSuperRes: (Boolean) -> Unit = {},
    onSuperResStrengthChange: (Float) -> Unit = {},
    onDeblockStrengthChange: (Float) -> Unit = {},
    onSelectUpscaleTarget: (VideoUpscaleTarget) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val anyActive = syncConfig.vocalRemoverEnabled ||
        copyrightShieldConfig.cinemaParallaxEnabled ||
        copyrightShieldConfig.smooth60FpsEnabled ||
        copyrightShieldConfig.aiSuperResEnabled
    Surface(
        color = Obsidian900,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            1.2.dp,
            if (anyActive) Gold400.copy(alpha = 0.72f) else PurpleBorder,
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("vocal_cinema_boost_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ViewInAr,
                    contentDescription = null,
                    tint = if (anyActive) Gold400 else PurpleAccent400,
                    modifier = Modifier.size(20.dp),
                )
                Column {
                    Text(
                        text = stringResource(R.string.vocal_remover_card_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    Text(
                        text = stringResource(R.string.vocal_remover_card_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                    )
                }
            }

            // #1 — AI Vocal Remover & Movie SFX Stem Splitter
            Surface(
                color = Obsidian950,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    1.dp,
                    if (syncConfig.vocalRemoverEnabled) EmeraldSuccessDark.copy(alpha = 0.65f) else PurpleBorder,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.vocal_remover_toggle_label),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                            )
                            Text(
                                text = stringResource(R.string.vocal_remover_toggle_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400,
                            )
                        }
                        Switch(
                            checked = syncConfig.vocalRemoverEnabled,
                            onCheckedChange = onToggleVocalRemover,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Obsidian950,
                                checkedTrackColor = EmeraldSuccessDark,
                            ),
                            modifier = Modifier.testTag("vocal_remover_switch"),
                        )
                    }

                    if (syncConfig.vocalRemoverEnabled) {
                        Text(
                            text = stringResource(
                                R.string.vocal_remover_strength_label,
                                (syncConfig.vocalRemoverStrength * 100f).roundToInt(),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                        )
                        Slider(
                            value = syncConfig.vocalRemoverStrength.coerceIn(0.30f, 1.00f),
                            onValueChange = onVocalRemoverStrengthChange,
                            valueRange = 0.30f..1.00f,
                            colors = SliderDefaults.colors(
                                thumbColor = Gold400,
                                activeTrackColor = EmeraldSuccessDark,
                                inactiveTrackColor = PurpleCardElevated,
                            ),
                        )
                    }

                    if (hasVideoLoaded) {
                        OutlinedButton(
                            onClick = onTogglePreviewSfxStem,
                            enabled = !isExtractingSfxPreview,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isPlayingSfxPreview) CrimsonErrorDark else Gold400.copy(alpha = 0.65f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("vocal_remover_preview_btn"),
                        ) {
                            if (isExtractingSfxPreview) {
                                CircularProgressIndicator(
                                    color = Gold400,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.vocal_remover_previewing_btn),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Gold300,
                                )
                            } else {
                                Icon(
                                    imageVector = if (isPlayingSfxPreview) {
                                        Icons.Rounded.Stop
                                    } else {
                                        Icons.AutoMirrored.Rounded.VolumeUp
                                    },
                                    contentDescription = null,
                                    tint = if (isPlayingSfxPreview) CrimsonErrorDark else Gold400,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(
                                        if (isPlayingSfxPreview) {
                                            R.string.vocal_remover_preview_stop_btn
                                        } else {
                                            R.string.vocal_remover_preview_btn
                                        }
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPlayingSfxPreview) CrimsonErrorDark else Gold300,
                                )
                            }
                        }
                    }
                }
            }

            // #6 — 2.5D Cinema Parallax + 60fps High-Bitrate Motion Boost
            Surface(
                color = Obsidian950,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    1.dp,
                    if (copyrightShieldConfig.cinemaParallaxEnabled || copyrightShieldConfig.smooth60FpsEnabled) {
                        Gold400.copy(alpha = 0.65f)
                    } else {
                        PurpleBorder
                    },
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                            checked = copyrightShieldConfig.cinemaParallaxEnabled,
                            onCheckedChange = onToggleCinemaParallax,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Obsidian950,
                                checkedTrackColor = Gold400,
                            ),
                            modifier = Modifier.testTag("cinema_parallax_switch"),
                        )
                    }

                    if (copyrightShieldConfig.cinemaParallaxEnabled) {
                        Text(
                            text = stringResource(
                                R.string.cinema_parallax_strength_label,
                                (copyrightShieldConfig.cinemaParallaxStrength * 100f).roundToInt(),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                        )
                        Slider(
                            value = copyrightShieldConfig.cinemaParallaxStrength.coerceIn(0.20f, 1.00f),
                            onValueChange = onCinemaParallaxStrengthChange,
                            valueRange = 0.20f..1.00f,
                            colors = SliderDefaults.colors(
                                thumbColor = Gold400,
                                activeTrackColor = Gold400,
                                inactiveTrackColor = PurpleCardElevated,
                            ),
                        )
                    }

                    HorizontalDivider(color = PurpleBorder.copy(alpha = 0.6f))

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
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = if (copyrightShieldConfig.smooth60FpsEnabled) Gold400 else Slate400,
                                modifier = Modifier.size(18.dp),
                            )
                            Column {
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
                        }
                        Switch(
                            checked = copyrightShieldConfig.smooth60FpsEnabled,
                            onCheckedChange = onToggleSmooth60Fps,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Obsidian950,
                                checkedTrackColor = Gold400,
                            ),
                            modifier = Modifier.testTag("cinema_60fps_switch"),
                        )
                    }
                }
            }

            // #16 — AI Video Super-Resolution & 4K Crisp Upscaler
            Surface(
                color = Obsidian950,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    1.dp,
                    if (copyrightShieldConfig.aiSuperResEnabled) Gold400.copy(alpha = 0.7f) else PurpleBorder,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_super_res_card"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                                tint = if (copyrightShieldConfig.aiSuperResEnabled) Gold400 else Slate400,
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
                            checked = copyrightShieldConfig.aiSuperResEnabled,
                            onCheckedChange = onToggleAiSuperRes,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Obsidian950,
                                checkedTrackColor = Gold400,
                            ),
                            modifier = Modifier.testTag("ai_super_res_switch"),
                        )
                    }

                    if (copyrightShieldConfig.aiSuperResEnabled) {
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
                                val selected = copyrightShieldConfig.upscaleTarget == target
                                Surface(
                                    color = if (selected) GoldTintDark else Obsidian900,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        width = if (selected) 1.4.dp else 1.dp,
                                        color = if (selected) Gold400 else PurpleBorder,
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .minimumInteractiveComponentSize()
                                        .clickable { onSelectUpscaleTarget(target) }
                                        .testTag("upscale_target_${target.name}"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = target.badge,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) Gold300 else PureWhite,
                                        )
                                        Text(
                                            text = target.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) Gold400 else Slate400,
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = stringResource(
                                R.string.super_res_detail_label,
                                (copyrightShieldConfig.superResStrength * 100f).roundToInt(),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                        )
                        Slider(
                            value = copyrightShieldConfig.superResStrength.coerceIn(0.20f, 1.00f),
                            onValueChange = onSuperResStrengthChange,
                            valueRange = 0.20f..1.00f,
                            colors = SliderDefaults.colors(
                                thumbColor = Gold400,
                                activeTrackColor = Gold400,
                                inactiveTrackColor = PurpleCardElevated,
                            ),
                        )

                        Text(
                            text = stringResource(
                                R.string.super_res_deblock_label,
                                (copyrightShieldConfig.deblockDenoiseStrength * 100f).roundToInt(),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Slate200,
                        )
                        Slider(
                            value = copyrightShieldConfig.deblockDenoiseStrength.coerceIn(0.00f, 1.00f),
                            onValueChange = onDeblockStrengthChange,
                            valueRange = 0.00f..1.00f,
                            colors = SliderDefaults.colors(
                                thumbColor = Gold400,
                                activeTrackColor = EmeraldSuccessDark,
                                inactiveTrackColor = PurpleCardElevated,
                            ),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Feature #8 & #15: Global 5-Language Cultural Slang Studio (MM, EN, TH, ID, JP).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiLangDubbingFactoryCard(
    selectedLanguages: Set<DubbingLanguage>,
    useCulturalSlang: Boolean,
    state: MultiLangDubbingUiState,
    hasVideoLoaded: Boolean,
    onToggleLanguage: (DubbingLanguage) -> Unit,
    onToggleCulturalSlang: (Boolean) -> Unit,
    onGenerateDubs: () -> Unit,
    onTogglePlayDub: (DubbingLanguage) -> Unit,
    onSaveDubWav: (DubbingLanguage) -> Unit,
    onSaveDubSrt: (DubbingLanguage) -> Unit,
    onMuxDubMp4: (DubbingLanguage) -> Unit,
    onCopyViralPack: (DubbingLanguage, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Obsidian900,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.2.dp, PurpleAccent400.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("multi_lang_dubbing_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Translate,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier.size(20.dp),
                )
                Column {
                    Text(
                        text = stringResource(R.string.dubbing_factory_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    Text(
                        text = stringResource(R.string.dubbing_factory_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                    )
                }
            }

            // Cultural Slang Mode Switch (#8)
            Surface(
                color = Obsidian950,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    1.dp,
                    if (useCulturalSlang) Gold400.copy(alpha = 0.6f) else PurpleBorder,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.dubbing_slang_toggle_label),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (useCulturalSlang) Gold300 else PureWhite,
                        )
                        Text(
                            text = stringResource(R.string.dubbing_slang_toggle_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                        )
                    }
                    Switch(
                        checked = useCulturalSlang,
                        onCheckedChange = onToggleCulturalSlang,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Obsidian950,
                            checkedTrackColor = Gold400,
                        ),
                        modifier = Modifier.testTag("dub_cultural_slang_switch"),
                    )
                }
            }

            // 5 Global Market language selection chips
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DubbingLanguage.entries.forEach { lang ->
                    val active = lang in selectedLanguages
                    Surface(
                        color = if (active) GoldTintDark else Obsidian950,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            width = if (active) 1.4.dp else 1.dp,
                            color = if (active) Gold400 else PurpleBorder,
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .minimumInteractiveComponentSize()
                            .clickable { onToggleLanguage(lang) }
                            .testTag("dub_lang_chip_${lang.code}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = lang.flagBadge,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Gold300 else PureWhite,
                            )
                            Text(
                                text = lang.voiceHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) Gold400 else Slate400,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            val isGenerating = state is MultiLangDubbingUiState.Generating
            Button(
                onClick = onGenerateDubs,
                enabled = selectedLanguages.isNotEmpty() && !isGenerating,
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PurpleAccent500,
                    contentColor = PureWhite,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("dub_generate_all_button"),
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(
                        color = Gold400,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.dubbing_generating_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = Gold300,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.dubbing_generate_btn),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            when (state) {
                is MultiLangDubbingUiState.Generating -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${state.currentLanguage.flagBadge}: ${state.detail}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Gold300,
                        )
                        LinearProgressIndicator(
                            progress = { state.progress.coerceIn(0f, 1f) },
                            color = Gold400,
                            trackColor = Obsidian950,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                        )
                    }
                }

                is MultiLangDubbingUiState.Error -> {
                    Surface(
                        color = CrimsonTintDark,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CrimsonErrorDark.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = CrimsonErrorDark,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = CrimsonErrorDark,
                            )
                        }
                    }
                }

                is MultiLangDubbingUiState.Ready -> {
                    HorizontalDivider(color = PurpleBorder)
                    state.outputs.values.forEach { output ->
                        val isPlayingThis = state.playingLanguage == output.language
                        Surface(
                            color = Obsidian950,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isPlayingThis) Gold400 else EmeraldSuccessDark.copy(alpha = 0.55f),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dub_output_row_${output.language.code}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = EmeraldSuccessDark,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "${output.language.flagBadge} • ${output.voiceLabel}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Gold300,
                                        )
                                    }
                                    Text(
                                        text = SrtFormatter.formatDurationReadable(output.durationMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Slate400,
                                    )
                                }

                                if (output.localizedTitle.isNotBlank() || output.localizedHook.isNotBlank()) {
                                    Surface(
                                        color = Obsidian900,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, PurpleBorder.copy(alpha = 0.7f)),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            if (output.localizedTitle.isNotBlank()) {
                                                Text(
                                                    text = "🔥 ${output.localizedTitle}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Gold300,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            if (output.localizedHook.isNotBlank()) {
                                                Text(
                                                    text = output.localizedHook,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Slate200,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            if (output.localizedHashtags.isNotBlank()) {
                                                Text(
                                                    text = output.localizedHashtags,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = PurpleAccent400,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        text = output.translatedScript.lines().firstOrNull().orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Slate200,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Button(
                                        onClick = { onTogglePlayDub(output.language) },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isPlayingThis) CrimsonTintDark else Gold400,
                                            contentColor = if (isPlayingThis) CrimsonErrorDark else Obsidian950,
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("dub_play_btn_${output.language.code}"),
                                    ) {
                                        Icon(
                                            imageVector = if (isPlayingThis) {
                                                Icons.Rounded.Stop
                                            } else {
                                                Icons.AutoMirrored.Rounded.VolumeUp
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(
                                                if (isPlayingThis) R.string.dubbing_stop_btn else R.string.dubbing_play_btn
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = { onSaveDubWav(output.language) },
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, PurpleBorder),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("dub_save_wav_btn_${output.language.code}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Download,
                                            contentDescription = null,
                                            tint = Gold400,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(R.string.dubbing_save_wav_btn),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PureWhite,
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = { onSaveDubSrt(output.language) },
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, PurpleBorder),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("dub_save_srt_btn_${output.language.code}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Subtitles,
                                            contentDescription = null,
                                            tint = Gold400,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(R.string.dubbing_save_srt_btn),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PureWhite,
                                        )
                                    }

                                    val viralPack = output.viralPackText()
                                    if (viralPack.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = { onCopyViralPack(output.language, viralPack) },
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, Gold400.copy(alpha = 0.55f)),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .minimumInteractiveComponentSize()
                                                .testTag("dub_copy_viral_btn_${output.language.code}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = null,
                                                tint = Gold300,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = stringResource(R.string.dubbing_copy_viral_pack_btn),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Gold300,
                                            )
                                        }
                                    }

                                    if (hasVideoLoaded) {
                                        OutlinedButton(
                                            onClick = { onMuxDubMp4(output.language) },
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, PurpleAccent400),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = PurpleTintDark.copy(alpha = 0.45f),
                                            ),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .minimumInteractiveComponentSize()
                                                .testTag("dub_mux_mp4_btn_${output.language.code}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Movie,
                                                contentDescription = null,
                                                tint = Gold300,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = stringResource(R.string.dubbing_mux_mp4_btn),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Gold300,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                MultiLangDubbingUiState.Idle -> Unit
            }
        }
    }
}
