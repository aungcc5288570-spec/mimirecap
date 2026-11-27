package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AutoHighlightEngine
import com.example.data.SrtFormatter
import com.example.model.AutoHighlightConfig
import com.example.model.AutoHighlightUiState
import com.example.model.HighlightClipLength
import com.example.model.HighlightMoment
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
import com.example.ui.theme.PurpleAccent300
import com.example.ui.theme.PurpleAccent400
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCardElevated
import com.example.ui.theme.PurpleCardSurface
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400

@Composable
fun AutoHighlightCard(
    config: AutoHighlightConfig,
    state: AutoHighlightUiState,
    onSelectClipLength: (HighlightClipLength) -> Unit,
    onScanClick: () -> Unit,
    onToggleHighlightSelection: (String) -> Unit,
    onJumpToHighlight: (HighlightMoment) -> Unit,
    onSendToTimelineEditor: () -> Unit,
    onCopyChapters: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable { mutableStateOf(true) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = PurpleCardSurface,
        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("auto_highlight_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable { expanded = !expanded }
                    .minimumInteractiveComponentSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(GoldTintDark)
                            .border(1.dp, Gold400.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.highlight_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = stringResource(R.string.highlight_card_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = Slate400,
                )
            }

            // Target Clip Duration Preset Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.highlight_clip_length_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HighlightClipLength.entries.forEach { preset ->
                        val active = preset == config.clipLength
                        Surface(
                            color = if (active) GoldTintDark else Obsidian950,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, if (active) Gold400 else PurpleBorder),
                            modifier = Modifier
                                .clip(CircleShape)
                                .minimumInteractiveComponentSize()
                                .clickable { onSelectClipLength(preset) }
                                .testTag("highlight_len_${preset.name}"),
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Gold300 else Slate200,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }

            // Scan CTA Button
            val isScanning = state is AutoHighlightUiState.Scanning
            Button(
                onClick = onScanClick,
                enabled = !isScanning,
                shape = MaterialTheme.shapes.medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold400,
                    contentColor = Obsidian950,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("scan_highlights_button"),
            ) {
                Icon(
                    imageVector = if (state is AutoHighlightUiState.Ready) {
                        Icons.Rounded.AutoAwesome
                    } else {
                        Icons.Rounded.Radar
                    },
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (state is AutoHighlightUiState.Ready) {
                        stringResource(R.string.highlight_rescan_btn)
                    } else {
                        stringResource(R.string.highlight_scan_btn)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            AnimatedVisibility(visible = expanded) {
                when (state) {
                    AutoHighlightUiState.Idle -> {
                        Surface(
                            color = Obsidian950,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, PurpleBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(R.string.highlight_empty_tip),
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate400,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    is AutoHighlightUiState.Scanning -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinearProgressIndicator(
                                progress = { state.progress.coerceIn(0f, 1f) },
                                color = Gold400,
                                trackColor = Obsidian800,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                            )
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.labelSmall,
                                color = Gold300,
                            )
                        }
                    }

                    is AutoHighlightUiState.Error -> {
                        Surface(
                            color = CrimsonTintDark,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, CrimsonErrorDark.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = CrimsonErrorDark,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    is AutoHighlightUiState.Ready -> {
                        val selectedCount = state.moments.count { it.isSelected }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                color = if (state.usedAudioWaveAnalysis) EmeraldTintDark else PurpleTintDark,
                                shape = CircleShape,
                            ) {
                                Text(
                                    text = if (state.usedAudioWaveAnalysis) {
                                        stringResource(R.string.highlight_audio_wave_badge, state.scannedAudioBuckets)
                                    } else {
                                        stringResource(R.string.highlight_script_only_badge)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (state.usedAudioWaveAnalysis) EmeraldSuccessDark else PurpleAccent300,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }

                            state.moments.forEach { moment ->
                                HighlightMomentRow(
                                    moment = moment,
                                    onToggleSelect = { onToggleHighlightSelection(moment.id) },
                                    onJumpClick = { onJumpToHighlight(moment) },
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = onSendToTimelineEditor,
                                    enabled = selectedCount > 0,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PurpleAccent400,
                                        contentColor = PureWhite,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("highlights_to_timeline_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MovieCreation,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.highlight_send_timeline_btn, selectedCount),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        onCopyChapters(AutoHighlightEngine.formatHighlightSummaryText(state.moments))
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(0.95f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("copy_highlights_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        tint = Gold400,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = stringResource(R.string.highlight_copy_chapters_btn),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HighlightMomentRow(
    moment: HighlightMoment,
    onToggleSelect: () -> Unit,
    onJumpClick: () -> Unit,
) {
    val startStr = SrtFormatter.formatDurationReadable(moment.startMs)
    val endStr = SrtFormatter.formatDurationReadable(moment.endMs)
    val scoreColor = when {
        moment.score >= 82 -> EmeraldSuccessDark
        moment.score >= 65 -> Gold400
        else -> PurpleAccent300
    }

    Surface(
        color = if (moment.isSelected) PurpleCardElevated else Obsidian900,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = 1.dp,
            color = if (moment.isSelected) Gold400.copy(alpha = 0.65f) else PurpleBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable { onToggleSelect() }
            .testTag("highlight_moment_${moment.rank}"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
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
                        imageVector = if (moment.isSelected) {
                            Icons.Rounded.CheckBox
                        } else {
                            Icons.Rounded.CheckBoxOutlineBlank
                        },
                        contentDescription = null,
                        tint = if (moment.isSelected) Gold400 else Slate400,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "${moment.category.badge} • $startStr - $endStr",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Surface(
                    color = Obsidian950,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.7f)),
                ) {
                    Text(
                        text = "${moment.score}/100",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = scoreColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            Text(
                text = moment.reasonMm,
                style = MaterialTheme.typography.labelSmall,
                color = Gold300,
            )

            if (moment.matchedCueText.isNotBlank()) {
                Text(
                    text = moment.matchedCueText,
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate200,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = onJumpClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("highlight_jump_${moment.rank}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = EmeraldSuccessDark,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.highlight_jump_btn),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldSuccessDark,
                    )
                }
            }
        }
    }
}
