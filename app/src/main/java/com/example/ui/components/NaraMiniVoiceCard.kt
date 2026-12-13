package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.NaraMiniModelManager
import com.example.data.NaraVoiceDownloadState
import com.example.model.NeuralVoiceConfig
import com.example.model.NeuralVoiceEngineType
import com.example.model.NeuralVoicePreset
import com.example.model.NeuralVoicePresets
import com.example.ui.theme.CrimsonErrorDark
import com.example.ui.theme.CrimsonTintDark
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.EmeraldTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.GoldTintDark
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleAccent400
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCardElevated
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400

@Composable
fun NaraMiniInlineDownloadBanner(
    activeVoiceId: String,
    downloadState: NaraVoiceDownloadState?,
    onDownloadVoice: (String) -> Unit,
    onCancelDownload: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cleanId = NaraMiniModelManager.sanitizeVoiceId(activeVoiceId)
    val isDownloading = downloadState is NaraVoiceDownloadState.Downloading
    val isError = downloadState is NaraVoiceDownloadState.Error

    val roleTag = when (cleanId) {
        "ko-banyar", "htet-myat" -> "$cleanId • ♂ Thiha Offline"
        else -> "$cleanId • ♀ Nilar Offline"
    }

    Surface(
        color = if (isError) CrimsonTintDark else GoldTintDark,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            1.dp,
            if (isError) CrimsonErrorDark.copy(alpha = 0.6f) else Gold400.copy(alpha = 0.6f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("nara_mini_inline_banner"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = when (downloadState) {
                        is NaraVoiceDownloadState.Downloading -> stringResource(
                            R.string.nv_nara_downloading,
                            (downloadState.progress * 100f).toInt(),
                            cleanId,
                        )
                        is NaraVoiceDownloadState.Error -> downloadState.message
                        else -> stringResource(R.string.nv_nara_fallback_banner, roleTag)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isError) CrimsonErrorDark else Gold300,
                    modifier = Modifier.weight(1f),
                )

                if (isDownloading) {
                    TextButton(
                        onClick = { onCancelDownload(cleanId) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("nara_inline_cancel_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.nv_nara_cancel_btn),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = CrimsonErrorDark,
                        )
                    }
                } else {
                    TextButton(
                        onClick = { onDownloadVoice(cleanId) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("nara_inline_download_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.nv_nara_download_btn, cleanId),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Gold400,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (downloadState is NaraVoiceDownloadState.Downloading) {
                LinearProgressIndicator(
                    progress = { downloadState.progress.coerceIn(0f, 1f) },
                    color = Gold400,
                    trackColor = Obsidian950,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NaraMiniModelCard(
    config: NeuralVoiceConfig,
    downloadStates: Map<String, NaraVoiceDownloadState>,
    onSelectVoice: (String) -> Unit,
    onSelectPresetAndPreview: ((NeuralVoicePreset) -> Unit)? = null,
    onSelectEngine: (NeuralVoiceEngineType) -> Unit,
    onDownloadVoice: (String) -> Unit,
    onDownloadAllVoices: () -> Unit,
    onCancelDownload: (String) -> Unit,
    onDeleteVoice: (String) -> Unit,
    onDownloadPair: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val naraPresets = NeuralVoicePresets.presetsFor(NeuralVoiceEngineType.NARA_MINI)
    val readyCount = naraPresets.count { preset ->
        config.isNaraVoiceReady(preset.voiceIdOrName) ||
            downloadStates[preset.voiceIdOrName] is NaraVoiceDownloadState.Ready
    }
    val activeCleanVoice = NaraMiniModelManager.sanitizeVoiceId(config.naraVoiceId)
    val activeState = downloadStates[activeCleanVoice] ?: NaraVoiceDownloadState.NotDownloaded(activeCleanVoice)
    val activeDownloadEntry = downloadStates.values.filterIsInstance<NaraVoiceDownloadState.Downloading>().firstOrNull()
    val anyDownloading = activeDownloadEntry != null
    val thihaReady = config.isNaraVoiceReady("ko-banyar") ||
        downloadStates["ko-banyar"] is NaraVoiceDownloadState.Ready
    val nilarReady = config.isNaraVoiceReady("shoon") ||
        downloadStates["shoon"] is NaraVoiceDownloadState.Ready

    Surface(
        color = Obsidian950,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            1.dp,
            if (readyCount > 0) EmeraldSuccessDark.copy(alpha = 0.6f) else PurpleAccent400.copy(alpha = 0.55f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("nv_nara_mini_box"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Memory,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(17.dp),
                    )
                    Text(
                        text = stringResource(R.string.nv_nara_box_title),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                }

                Surface(
                    color = if (readyCount > 0) EmeraldTintDark else PurpleCardElevated,
                    shape = CircleShape,
                ) {
                    Text(
                        text = "$readyCount/${naraPresets.size} Offline",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (readyCount > 0) EmeraldSuccessDark else Gold300,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            Text(
                text = stringResource(R.string.nv_nara_box_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = Slate400,
            )

            Surface(
                color = PurpleCardElevated,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, PurpleBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.nv_nara_thiha_offline_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold300,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }

            // 4 Voice Model Chips with status & quick delete
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                naraPresets.forEach { preset ->
                    val voiceId = preset.voiceIdOrName
                    val state = downloadStates[voiceId] ?: NaraVoiceDownloadState.NotDownloaded(voiceId)
                    val selected = config.engine == NeuralVoiceEngineType.NARA_MINI &&
                        activeCleanVoice == voiceId
                    val isReady = state is NaraVoiceDownloadState.Ready || config.isNaraVoiceReady(voiceId)

                    Surface(
                        color = if (selected) PurpleTintDark else PurpleCardElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            when {
                                selected -> Gold400
                                isReady -> EmeraldSuccessDark.copy(alpha = 0.5f)
                                else -> PurpleBorder
                            },
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .minimumInteractiveComponentSize()
                            .clickable {
                                if (onSelectPresetAndPreview != null) {
                                    onSelectPresetAndPreview(preset)
                                } else {
                                    onSelectVoice(voiceId)
                                    onSelectEngine(NeuralVoiceEngineType.NARA_MINI)
                                }
                            }
                            .testTag("nara_voice_chip_$voiceId"),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = if (isReady) 4.dp else 10.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = if (isReady) Icons.Rounded.CheckCircle else Icons.Rounded.Download,
                                contentDescription = null,
                                tint = if (isReady) EmeraldSuccessDark else Gold300,
                                modifier = Modifier.size(14.dp),
                            )
                            Column {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) PureWhite else Slate200,
                                )
                                Text(
                                    text = when (state) {
                                        is NaraVoiceDownloadState.Ready ->
                                            "${stringResource(R.string.nv_nara_badge_ready)} (${NaraMiniModelManager.formatMegabytes(state.totalBytes)})"
                                        is NaraVoiceDownloadState.Downloading ->
                                            "${(state.progress * 100f).toInt()}%"
                                        else -> stringResource(R.string.nv_nara_badge_not_downloaded)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isReady) EmeraldSuccessDark else Slate400,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (isReady) {
                                IconButton(
                                    onClick = { onDeleteVoice(voiceId) },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.nv_nara_delete_cd),
                                        tint = CrimsonErrorDark,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Active Download Progress Bar (shows whenever ANY voice is downloading, not just activeCleanVoice)
            val displayedDownload = (activeState as? NaraVoiceDownloadState.Downloading) ?: activeDownloadEntry
            AnimatedVisibility(visible = displayedDownload != null) {
                val dl = displayedDownload
                if (dl != null) {
                    Surface(
                        color = PurpleCardElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.nv_nara_downloading,
                                        (dl.progress * 100f).toInt(),
                                        dl.voiceId,
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Gold300,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { onCancelDownload(dl.voiceId) },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.nv_nara_cancel_btn),
                                        tint = CrimsonErrorDark,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { dl.progress.coerceIn(0f, 1f) },
                                color = Gold400,
                                trackColor = Obsidian950,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                            )
                            Text(
                                text = "${dl.currentFileLabel} • ${NaraMiniModelManager.formatMegabytes(dl.downloadedBytes)} / ${NaraMiniModelManager.formatMegabytes(dl.totalBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (activeState is NaraVoiceDownloadState.Error) {
                Surface(
                    color = CrimsonTintDark,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = activeState.message,
                        style = MaterialTheme.typography.labelSmall,
                        color = CrimsonErrorDark,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }

            // Action Buttons: Download Active Voice + Download All 4
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val activeIsDownloading = activeState is NaraVoiceDownloadState.Downloading
                val activeIsReady = activeState is NaraVoiceDownloadState.Ready || config.isNaraVoiceReady(activeCleanVoice)
                Button(
                    onClick = {
                        if (activeIsDownloading) {
                            onCancelDownload(activeCleanVoice)
                        } else {
                            onDownloadVoice(activeCleanVoice)
                        }
                    },
                    enabled = !activeIsReady || activeIsDownloading,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (activeIsDownloading) CrimsonErrorDark else Gold400,
                        contentColor = if (activeIsDownloading) PureWhite else Obsidian950,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("nara_download_active_button"),
                ) {
                    Icon(
                        imageVector = if (activeIsDownloading) Icons.Rounded.Close else if (activeIsReady) Icons.Rounded.CheckCircle else Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = when {
                            activeIsDownloading -> stringResource(R.string.nv_nara_cancel_btn)
                            activeIsReady -> "$activeCleanVoice ✓"
                            else -> stringResource(R.string.nv_nara_download_btn, activeCleanVoice)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (onDownloadPair != null && (!thihaReady || !nilarReady)) {
                    OutlinedButton(
                        onClick = onDownloadPair,
                        enabled = !anyDownloading,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("nara_download_pair_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = Gold300,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.nv_nara_download_pair_btn),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else if (readyCount < naraPresets.size) {
                    OutlinedButton(
                        onClick = onDownloadAllVoices,
                        enabled = !anyDownloading,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, PurpleAccent400),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("nara_download_all_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = Gold300,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.nv_nara_download_all_btn),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (onDownloadPair != null && (!thihaReady || !nilarReady) && readyCount < naraPresets.size) {
                OutlinedButton(
                    onClick = onDownloadAllVoices,
                    enabled = !anyDownloading,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, PurpleAccent400),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("nara_download_all_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = Gold300,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.nv_nara_download_all_btn),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
