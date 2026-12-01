package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.BatchSplitExportPlanner
import com.example.data.SrtFormatter
import com.example.model.BatchExportedPartItem
import com.example.model.EpisodeSplitterState
import com.example.model.SplitExportDurationPreset
import com.example.model.TimelineEditorState
import com.example.ui.theme.CrimsonErrorDark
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
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCardElevated
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400

/**
 * Ensures [Manifest.permission.POST_NOTIFICATIONS] is requested on Android 13+ (API 33+)
 * before kicking off [onLaunchExport] inside our Play-compliant dataSync ForegroundService.
 * Even if the user denies notification permission, the export still proceeds gracefully.
 */
@Composable
fun rememberBackgroundExportStarter(
    onLaunchExport: () -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { _ -> onLaunchExport() },
    )
    return {
        val needsRuntimePermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        if (needsRuntimePermission) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onLaunchExport()
        }
    }
}

@Composable
fun BackgroundExportProgressBanner(
    title: String,
    detail: String,
    progress: Float,
    currentPart: Int = 0,
    totalParts: Int = 0,
    onCancelExport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = PurpleTintDark,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("background_export_progress_banner"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    color = Obsidian950,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.7f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = EmeraldSuccessDark,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = stringResource(R.string.export_fg_active_badge),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldSuccessDark,
                        )
                    }
                }

                if (totalParts > 1 && currentPart > 0) {
                    Surface(
                        color = GoldTintDark,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.65f)),
                    ) {
                        Text(
                            text = "PART $currentPart / $totalParts",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = Gold300,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                TextButton(
                    onClick = onCancelExport,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("background_export_cancel_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cancel,
                        contentDescription = stringResource(R.string.export_fg_cancel_btn),
                        tint = CrimsonErrorDark,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.export_fg_cancel_btn),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = CrimsonErrorDark,
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                color = Gold400,
                trackColor = Obsidian950,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun PartBadgeLivePreviewPill(
    partNumber: Int,
    totalParts: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Obsidian950.copy(alpha = 0.88f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.4.dp, Gold400),
        modifier = modifier.testTag("timeline_part_badge_preview"),
    ) {
        Text(
            text = "PART $partNumber / ${totalParts.coerceAtLeast(1)}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = Gold300,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimelineBatchSplitExportCard(
    state: TimelineEditorState,
    onSelectPreset: (SplitExportDurationPreset) -> Unit,
    onTogglePartBadge: (Boolean) -> Unit,
    onExportBatchSplit: () -> Unit,
    onSaveAllToGallery: () -> Unit,
    onSaveSinglePartToGallery: (Int) -> Unit,
    onCancelExport: () -> Unit,
) {
    val startBatchWithPermission = rememberBackgroundExportStarter(onLaunchExport = onExportBatchSplit)
    val estimatedCount = BatchSplitExportPlanner.estimatePartCount(
        totalDurationMs = state.totalDurationMs.coerceAtLeast(1_000L),
        partDurationSec = state.batchSplitDurationPreset.durationSec,
    ).coerceAtLeast(1)

    Surface(
        color = PurpleCardElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("timeline_batch_split_card"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DynamicFeed,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier.size(18.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.batch_split_section_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    Text(
                        text = stringResource(R.string.batch_split_section_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate400,
                    )
                }
            }

            // TikTok 60s / IG Reels 90s / Long Shorts 3m presets
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SplitExportDurationPreset.entries.forEach { preset ->
                    val isSelected = state.batchSplitDurationPreset == preset
                    val presetParts = BatchSplitExportPlanner.estimatePartCount(
                        totalDurationMs = state.totalDurationMs.coerceAtLeast(1_000L),
                        partDurationSec = preset.durationSec,
                    ).coerceAtLeast(1)
                    Surface(
                        color = if (isSelected) GoldTintDark else Obsidian950,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (isSelected) Gold400 else PurpleBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .minimumInteractiveComponentSize()
                            .clickable(enabled = !state.isBatchExporting && !state.isExporting) {
                                onSelectPreset(preset)
                            }
                            .testTag("batch_preset_${preset.durationSec}s"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "${preset.label} ($presetParts Parts)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Gold300 else PureWhite,
                            )
                            Text(
                                text = preset.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) Gold400 else Slate400,
                            )
                        }
                    }
                }
            }

            // Toggle for top-corner "PART X / N" cover badge
            Surface(
                color = Obsidian950,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, PurpleBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.batch_split_part_badge_toggle),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = PureWhite,
                        )
                        Text(
                            text = stringResource(R.string.batch_split_part_badge_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                        )
                    }
                    Switch(
                        checked = state.batchIncludePartBadge,
                        onCheckedChange = onTogglePartBadge,
                        enabled = !state.isBatchExporting && !state.isExporting,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Obsidian950,
                            checkedTrackColor = Gold400,
                            uncheckedTrackColor = Obsidian800,
                        ),
                        modifier = Modifier.testTag("batch_part_badge_switch"),
                    )
                }
            }

            if (state.isBatchExporting) {
                val finishedSoFar = state.batchExportedParts.size
                BackgroundExportProgressBanner(
                    title = "Splitting ${state.batchSplitDurationPreset.label} MP4 Parts",
                    detail = state.batchExportStatusLabel.ifBlank {
                        stringResource(
                            R.string.batch_split_exporting_part,
                            (finishedSoFar + 1).coerceAtMost(estimatedCount),
                            estimatedCount,
                            (state.batchExportProgress * 100).toInt(),
                        )
                    },
                    progress = state.batchExportProgress,
                    currentPart = (finishedSoFar + 1).coerceAtMost(estimatedCount),
                    totalParts = estimatedCount,
                    onCancelExport = onCancelExport,
                )
            }

            Button(
                onClick = startBatchWithPermission,
                enabled = !state.isBatchExporting && !state.isExporting && state.clips.any { it.sourceUri != null },
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold400,
                    contentColor = Obsidian950,
                    disabledContainerColor = Gold400.copy(alpha = 0.35f),
                    disabledContentColor = Obsidian950.copy(alpha = 0.55f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("timeline_batch_split_export_btn"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DynamicFeed,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        R.string.batch_split_export_cta,
                        estimatedCount,
                        state.batchSplitDurationPreset.label,
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (state.batchExportedParts.isNotEmpty()) {
                BatchExportedPartsResultList(
                    parts = state.batchExportedParts,
                    isSavingAll = state.isBatchSavingGallery,
                    savedCount = state.batchSaveCompletedCount,
                    onSaveAllToGallery = onSaveAllToGallery,
                    onSaveSinglePart = onSaveSinglePartToGallery,
                )
            }
        }
    }
}

@Composable
fun SplitterBatchPartsStatusCard(
    state: EpisodeSplitterState,
    onSaveAllToGallery: () -> Unit,
    onCancelExport: () -> Unit,
    onSaveSinglePart: ((Int) -> Unit)? = null,
    onPreviewPart: ((BatchExportedPartItem) -> Unit)? = null,
) {
    val selectedTotal = state.selectedParts.size.coerceAtLeast(1)
    if (state.isBatchExportingSeparate) {
        val currentIdx = (state.batchSeparateParts.size + 1).coerceAtMost(selectedTotal)
        BackgroundExportProgressBanner(
            title = "Exporting Separate MP4 Parts ($selectedTotal)",
            detail = state.batchExportStatusLabel.ifBlank {
                stringResource(
                    R.string.batch_split_exporting_part,
                    currentIdx,
                    selectedTotal,
                    (state.batchExportProgress * 100).toInt(),
                )
            },
            progress = state.batchExportProgress,
            currentPart = currentIdx,
            totalParts = selectedTotal,
            onCancelExport = onCancelExport,
        )
    } else if (state.batchSeparateParts.isNotEmpty()) {
        Surface(
            color = EmeraldTintDark,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("splitter_batch_parts_ready_card"),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BatchExportedPartsResultList(
                    parts = state.batchSeparateParts,
                    isSavingAll = state.isSavingBatchGallery,
                    savedCount = state.batchSaveCompletedCount,
                    onSaveAllToGallery = onSaveAllToGallery,
                    onSaveSinglePart = onSaveSinglePart,
                    onPreviewPart = onPreviewPart,
                )
            }
        }
    }
}

@Composable
private fun BatchExportedPartsResultList(
    parts: List<BatchExportedPartItem>,
    isSavingAll: Boolean,
    savedCount: Int,
    onSaveAllToGallery: () -> Unit,
    onSaveSinglePart: ((Int) -> Unit)?,
    onPreviewPart: ((BatchExportedPartItem) -> Unit)? = null,
) {
    Surface(
        color = Obsidian900.copy(alpha = 0.92f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("batch_parts_result_list"),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.batch_split_ready_title, parts.size),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = EmeraldSuccessDark,
            )

            Button(
                onClick = onSaveAllToGallery,
                enabled = !isSavingAll,
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldSuccessDark,
                    contentColor = Obsidian950,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("batch_save_all_gallery_btn"),
            ) {
                if (isSavingAll) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Obsidian950,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            R.string.batch_split_saving_all_progress,
                            savedCount,
                            parts.size,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.batch_split_save_all_btn, parts.size),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            parts.forEach { part ->
                Surface(
                    color = Obsidian950,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, PurpleBorder.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PART ${part.partNumber} / ${part.totalParts}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Gold300,
                            )
                            Text(
                                text = SrtFormatter.formatDurationMmSs(part.durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate200,
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (onPreviewPart != null) {
                                OutlinedButton(
                                    onClick = { onPreviewPart(part) },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("batch_part_play_btn_${part.partNumber}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Preview Part ${part.partNumber}",
                                        tint = Gold400,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "Play",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Gold300,
                                    )
                                }
                            }

                            if (part.savedToGallery) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Saved to Gallery",
                                        tint = EmeraldSuccessDark,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Saved",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldSuccessDark,
                                    )
                                }
                            } else if (onSaveSinglePart != null) {
                                OutlinedButton(
                                    onClick = { onSaveSinglePart(part.partNumber) },
                                    enabled = !isSavingAll,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, PurpleAccent300.copy(alpha = 0.7f)),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("batch_part_save_btn_${part.partNumber}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoLibrary,
                                        contentDescription = "Save Part ${part.partNumber} to Gallery",
                                        tint = PureWhite,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Gallery",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PureWhite,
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
