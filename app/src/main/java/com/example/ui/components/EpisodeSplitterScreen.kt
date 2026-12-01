package com.example.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.VideoSettings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SrtFormatter
import com.example.data.VideoPartSplitterEngine
import com.example.model.BatchExportedPartItem
import com.example.model.DeviceSaveState
import com.example.model.EpisodeSplitterState
import com.example.model.RecapTargetLanguage
import com.example.model.SplitterSplitMode
import com.example.model.VideoSplitPart
import com.example.ui.theme.CrimsonErrorDark
import com.example.ui.theme.CrimsonTintDark
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.EmeraldTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.Gold500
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
import com.example.ui.theme.PurpleDeepBgBottom
import com.example.ui.theme.PurpleDeepBgMid
import com.example.ui.theme.PurpleDeepBgTop
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EpisodeSplitterScreen(
    state: EpisodeSplitterState,
    onClose: () -> Unit,
    onPickVideo: () -> Unit,
    onSourceUrlChange: (String) -> Unit,
    onInspectUrl: () -> Unit,
    onSelectChunkMinutes: (Int) -> Unit,
    onSelectTargetLanguage: (RecapTargetLanguage) -> Unit,
    onTogglePartSelection: (Int) -> Unit,
    onSelectSinglePart: (Int) -> Unit,
    onSelectAllParts: () -> Unit,
    onClearSelection: () -> Unit,
    onSelectFirstThreeParts: () -> Unit,
    onRequestPartThumbnail: (Int) -> Unit,
    onRecapSelectedParts: () -> Unit,
    onOpenSelectedInTimelineEditor: () -> Unit,
    onExportCutPartsMp4: () -> Unit,
    onSaveCutPartsToGallery: () -> Unit,
    onSaveCutPartsToFiles: () -> Unit,
    onToggleFastKeyframeCut: (Boolean) -> Unit = {},
    onSelectChunkDurationSec: (Int) -> Unit = {},
    onSelectSplitMode: (SplitterSplitMode) -> Unit = {},
    onSelectTargetPartCount: (Int) -> Unit = {},
    onPreviewPart: (Int) -> Unit = {},
    onDownloadSinglePart: (Int) -> Unit = {},
    onPreviewBatchPart: (BatchExportedPartItem) -> Unit = {},
    onSaveSingleBatchPart: (Int) -> Unit = {},
    onDismissPreview: () -> Unit = {},
    onTogglePartBadgeOverlay: (Boolean) -> Unit = {},
    onExportSeparatePartsMp4: () -> Unit = {},
    onSaveAllBatchPartsToGallery: () -> Unit = {},
    onCancelBackgroundExport: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)

    val activePreview = state.previewTarget
    if (activePreview != null) {
        val batchItem = state.batchSeparateParts.firstOrNull { it.partNumber == activePreview.partNumber }
        SplitterPartVideoPreviewDialog(
            target = activePreview,
            isDownloadingThisPart = state.singlePartActionPartNumber == activePreview.partNumber,
            isSavedToPhone = batchItem?.savedToGallery == true,
            onDownloadPart = onDownloadSinglePart,
            onDismiss = onDismissPreview,
        )
    }

    val startCutExportWithPermission = rememberBackgroundExportStarter(onLaunchExport = onExportCutPartsMp4)
    val startSeparateBatchWithPermission = rememberBackgroundExportStarter(onLaunchExport = onExportSeparatePartsMp4)
    val isAnyExportRunning = state.isExportingCutParts || state.isBatchExportingSeparate

    val selectedCount = state.selectedPartNumbers.size
    val selectedPartsDuration = state.selectedTotalDurationMs

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(PurpleDeepBgTop, PurpleDeepBgMid, PurpleDeepBgBottom)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("episode_splitter_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top Header Bar
        Surface(
            color = Obsidian900.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, PurpleBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("splitter_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = PureWhite,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.splitter_studio_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (state.totalDurationMs > 0L) {
                            "${state.sourceTitle.ifBlank { "Long Video" }} • ${SrtFormatter.formatDurationReadable(state.totalDurationMs)}"
                        } else {
                            stringResource(R.string.splitter_empty_hint)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Gold300,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = onPickVideo,
                    enabled = !state.isInspectingSource && !isAnyExportRunning,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.65f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("splitter_header_pick_video_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VideoLibrary,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.sourceVideoUri != null) {
                            stringResource(R.string.splitter_change_video_btn)
                        } else {
                            "Pick Video"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                    )
                }
            }
        }

        // Scrollable Body
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Card 1: Source Long Video / URL Picker Card
            item {
                SplitterSourceCard(
                    state = state,
                    onPickVideo = onPickVideo,
                    onSourceUrlChange = onSourceUrlChange,
                    onInspectUrl = onInspectUrl,
                )
            }

            // Card 2: Dedicated Auto Split Mode & Presets (3m / 5m or 50 / 60 Parts)
            item {
                SplitterChunkSelectorCard(
                    splitMode = state.splitMode,
                    chunkMinutes = state.chunkMinutes,
                    chunkDurationSec = state.chunkDurationSec,
                    targetPartCount = state.targetPartCount,
                    totalDurationMs = state.totalDurationMs,
                    partsCount = state.parts.size,
                    targetLanguage = state.targetLanguage,
                    onSelectSplitMode = onSelectSplitMode,
                    onSelectChunkMinutes = onSelectChunkMinutes,
                    onSelectChunkDurationSec = onSelectChunkDurationSec,
                    onSelectTargetPartCount = onSelectTargetPartCount,
                    onSelectTargetLanguage = onSelectTargetLanguage,
                )
            }

            // Error banner if any
            if (!state.errorMessage.isNullOrBlank()) {
                item {
                    Surface(
                        color = CrimsonTintDark,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, CrimsonErrorDark.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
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
                                text = state.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite,
                            )
                        }
                    }
                }
            }

            // Export Progress / Ready Banner (Cut Part MP4)
            if (state.isExportingCutParts || state.exportedCutFilePath != null) {
                item {
                    SplitterCutExportStatusCard(
                        state = state,
                        onSaveToGallery = onSaveCutPartsToGallery,
                        onSaveToFiles = onSaveCutPartsToFiles,
                        onCancelExport = onCancelBackgroundExport,
                    )
                }
            }

            // Batch Separate MP4 Export Progress / Save All Parts Card
            if (state.isBatchExportingSeparate || state.batchSeparateParts.isNotEmpty()) {
                item {
                    SplitterBatchPartsStatusCard(
                        state = state,
                        onSaveAllToGallery = onSaveAllBatchPartsToGallery,
                        onCancelExport = onCancelBackgroundExport,
                        onSaveSinglePart = onSaveSingleBatchPart,
                        onPreviewPart = onPreviewBatchPart,
                    )
                }
            }

            // Parts List Header + Quick Batch Selection Controls
            if (state.parts.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.splitter_parts_list_title, state.parts.size),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite,
                                )
                                Text(
                                    text = if (selectedCount > 0) {
                                        "Selected: $selectedCount part(s) • ${SrtFormatter.formatDurationReadable(selectedPartsDuration)}"
                                    } else {
                                        "Tap parts to select for Recap or MP4 Cut"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selectedCount > 0) Gold300 else Slate400,
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (state.parts.size >= 3) {
                                    SplitterMiniActionChip(
                                        label = stringResource(R.string.splitter_select_first_three_btn),
                                        onClick = onSelectFirstThreeParts,
                                        testTag = "splitter_select_first3_btn",
                                    )
                                }
                                SplitterMiniActionChip(
                                    label = stringResource(R.string.splitter_select_all_btn),
                                    onClick = onSelectAllParts,
                                    testTag = "splitter_select_all_btn",
                                )
                                SplitterMiniActionChip(
                                    label = stringResource(R.string.splitter_clear_selection_btn),
                                    onClick = onClearSelection,
                                    testTag = "splitter_clear_btn",
                                )
                            }
                        }
                    }
                }

                items(
                    items = state.parts,
                    key = { it.partNumber },
                ) { part ->
                    val thumbnail = state.partThumbnails[part.partNumber]
                    val exportedItem = state.batchSeparateParts.firstOrNull { it.partNumber == part.partNumber }
                    val canPreviewOrDownload = state.sourceVideoUri != null || exportedItem != null
                    LaunchedEffect(part.partNumber, state.sourceVideoUri) {
                        if (state.sourceVideoUri != null && thumbnail == null) {
                            onRequestPartThumbnail(part.partNumber)
                        }
                    }
                    SplitterPartRowCard(
                        part = part,
                        isSelected = part.partNumber in state.selectedPartNumbers,
                        thumbnail = thumbnail,
                        canPreviewOrDownload = canPreviewOrDownload,
                        isDownloadingThisPart = state.singlePartActionPartNumber == part.partNumber,
                        isSavedToPhone = exportedItem?.savedToGallery == true,
                        onToggleSelect = { onTogglePartSelection(part.partNumber) },
                        onSelectOnlyThis = { onSelectSinglePart(part.partNumber) },
                        onPreviewPart = { onPreviewPart(part.partNumber) },
                        onDownloadPart = { onDownloadSinglePart(part.partNumber) },
                    )
                }
            }
        }

        // Fixed Bottom Action Studio Bar
        Surface(
            color = Obsidian900,
            border = BorderStroke(1.dp, PurpleBorder),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onRecapSelectedParts,
                    enabled = selectedCount > 0 && state.totalDurationMs > 0L && !state.isInspectingSource && !isAnyExportRunning,
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold400,
                        contentColor = Obsidian950,
                        disabledContainerColor = Gold400.copy(alpha = 0.35f),
                        disabledContentColor = Obsidian950.copy(alpha = 0.55f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("splitter_recap_selected_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.splitter_recap_selected_btn, selectedCount),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (state.sourceVideoUri != null) {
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
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = EmeraldSuccessDark,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.splitter_fast_cut_toggle_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate200,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Switch(
                            checked = state.enableFastKeyframeCut,
                            onCheckedChange = onToggleFastKeyframeCut,
                            enabled = !isAnyExportRunning,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Obsidian950,
                                checkedTrackColor = EmeraldSuccessDark,
                            ),
                            modifier = Modifier.testTag("splitter_fast_cut_switch"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.batch_split_part_badge_toggle),
                                style = MaterialTheme.typography.labelSmall,
                                color = Gold300,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Switch(
                            checked = state.addPartBadgeOverlay,
                            onCheckedChange = onTogglePartBadgeOverlay,
                            enabled = !isAnyExportRunning,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Obsidian950,
                                checkedTrackColor = Gold400,
                            ),
                            modifier = Modifier.testTag("splitter_part_badge_switch"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onOpenSelectedInTimelineEditor,
                            enabled = selectedCount > 0 && !isAnyExportRunning,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, PurpleAccent400),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("splitter_open_editor_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VideoSettings,
                                contentDescription = null,
                                tint = PurpleAccent300,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.splitter_open_editor_btn),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        OutlinedButton(
                            onClick = startCutExportWithPermission,
                            enabled = selectedCount > 0 && !isAnyExportRunning,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Gold300),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("splitter_cut_mp4_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCut,
                                contentDescription = null,
                                tint = Gold400,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.splitter_cut_mp4_btn),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = startSeparateBatchWithPermission,
                        enabled = selectedCount > 0 && !isAnyExportRunning,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.75f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldSuccessDark),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("splitter_export_separate_mp4s_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DynamicFeed,
                            contentDescription = null,
                            tint = EmeraldSuccessDark,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.splitter_batch_separate_btn, selectedCount),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitterSourceCard(
    state: EpisodeSplitterState,
    onPickVideo: () -> Unit,
    onSourceUrlChange: (String) -> Unit,
    onInspectUrl: () -> Unit,
) {
    Surface(
        color = PurpleCardSurface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.isInspectingSource) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(
                        color = Gold400,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.splitter_inspecting_source),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate200,
                    )
                }
            } else if (state.totalDurationMs > 0L) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val coverThumb = state.partThumbnails[1]
                    Box(
                        modifier = Modifier
                            .size(width = 88.dp, height = 56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Obsidian950)
                            .border(1.dp, Gold400.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (coverThumb != null) {
                            Image(
                                bitmap = coverThumb.asImageBitmap(),
                                contentDescription = state.sourceTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Movie,
                                contentDescription = null,
                                tint = Gold400,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = state.sourceTitle.ifBlank { "Selected Video" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                color = GoldTintDark,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, Gold400.copy(alpha = 0.5f)),
                            ) {
                                Text(
                                    text = SrtFormatter.formatDurationReadable(state.totalDurationMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Gold300,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                            Surface(
                                color = PurpleTintDark,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, PurpleAccent400.copy(alpha = 0.5f)),
                            ) {
                                Text(
                                    text = if (state.sourceVideoUri != null) "Local Video" else "URL Timeline",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PurpleAccent300,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(GoldTintDark)
                            .border(1.dp, Gold400.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCut,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.splitter_empty_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate200,
                    )
                    Button(
                        onClick = onPickVideo,
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Gold400,
                            contentColor = Obsidian950,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("splitter_pick_video_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VideoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.splitter_pick_video_btn),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Optional URL timeline loader for long YouTube/Video links
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = state.sourceUrl,
                    onValueChange = onSourceUrlChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.url_input_placeholder),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                            maxLines = 1,
                        )
                    },
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Gold400,
                        unfocusedBorderColor = PurpleBorder,
                        focusedContainerColor = Obsidian950,
                        unfocusedContainerColor = Obsidian950,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                    ),
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                    onClick = onInspectUrl,
                    enabled = state.sourceUrl.isNotBlank() && !state.isInspectingSource,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, PurpleAccent400),
                    modifier = Modifier
                        .height(52.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("splitter_inspect_url_button"),
                ) {
                    Text(
                        text = "Load",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SplitterChunkSelectorCard(
    splitMode: SplitterSplitMode,
    chunkMinutes: Int,
    chunkDurationSec: Int,
    targetPartCount: Int,
    totalDurationMs: Long,
    partsCount: Int,
    targetLanguage: RecapTargetLanguage,
    onSelectSplitMode: (SplitterSplitMode) -> Unit,
    onSelectChunkMinutes: (Int) -> Unit,
    onSelectChunkDurationSec: (Int) -> Unit,
    onSelectTargetPartCount: (Int) -> Unit,
    onSelectTargetLanguage: (RecapTargetLanguage) -> Unit,
) {
    val activeBadgeLabel = if (splitMode == SplitterSplitMode.BY_PART_COUNT) {
        "$partsCount Parts"
    } else {
        when {
            chunkDurationSec == 60 -> "60s"
            chunkDurationSec == 90 -> "90s"
            chunkDurationSec == 180 -> "3m"
            chunkDurationSec % 60 == 0 -> "${chunkDurationSec / 60}m"
            else -> "${chunkDurationSec}s"
        }.let { durLabel -> "$partsCount Parts • $durLabel" }
    }

    Surface(
        color = PurpleCardElevated,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("splitter_chunk_selector_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.splitter_chunk_duration_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                }

                if (totalDurationMs > 0L && partsCount > 0) {
                    Surface(
                        color = GoldTintDark,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.55f)),
                    ) {
                        Text(
                            text = activeBadgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            // Mode Switch: By Duration (3m / 5m) vs By Part Count (50 / 60 Parts)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    SplitterSplitMode.BY_DURATION to stringResource(R.string.splitter_mode_duration_btn),
                    SplitterSplitMode.BY_PART_COUNT to stringResource(R.string.splitter_mode_count_btn),
                ).forEach { (mode, label) ->
                    val selected = splitMode == mode
                    Surface(
                        color = if (selected) Gold400 else Obsidian950,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectSplitMode(mode) }
                            .testTag(
                                if (mode == SplitterSplitMode.BY_DURATION) {
                                    "splitter_mode_duration_btn"
                                } else {
                                    "splitter_mode_count_btn"
                                }
                            ),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Obsidian950 else PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (splitMode == SplitterSplitMode.BY_DURATION) {
                // Short-form presets (60s, 90s) + Duration presets (3m, 5m, 7m, 10m, 15m)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VideoPartSplitterEngine.PRESET_SHORT_SECONDS.filter { it < 180 }.forEach { sec ->
                        val selected = chunkDurationSec == sec
                        val chipText = when (sec) {
                            60 -> "60s TikTok"
                            90 -> "90s Reels"
                            else -> "${sec}s"
                        }
                        Surface(
                            color = if (selected) Gold400 else PurpleTintDark,
                            shape = CircleShape,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) Gold400 else Gold400.copy(alpha = 0.45f),
                            ),
                            modifier = Modifier
                                .clip(CircleShape)
                                .minimumInteractiveComponentSize()
                                .clickable { onSelectChunkDurationSec(sec) }
                                .testTag("splitter_preset_${sec}s"),
                        ) {
                            Text(
                                text = chipText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Obsidian950 else Gold300,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            )
                        }
                    }

                    VideoPartSplitterEngine.PRESET_CHUNK_MINUTES.forEach { mins ->
                        val selected = chunkDurationSec == mins * 60
                        Surface(
                            color = if (selected) Gold400 else Obsidian950,
                            shape = CircleShape,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) Gold400 else PurpleBorder,
                            ),
                            modifier = Modifier
                                .clip(CircleShape)
                                .minimumInteractiveComponentSize()
                                .clickable { onSelectChunkMinutes(mins) }
                                .testTag("splitter_preset_${mins}m"),
                        ) {
                            Text(
                                text = "$mins min",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Obsidian950 else PureWhite,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                // Custom Minute Stepper (1m to 30m)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.splitter_custom_minutes_label, chunkMinutes),
                        style = MaterialTheme.typography.labelMedium,
                        color = Slate200,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            color = Obsidian950,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, PurpleBorder),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(enabled = chunkMinutes > 1) {
                                    onSelectChunkMinutes((chunkMinutes - 1).coerceAtLeast(1))
                                }
                                .testTag("splitter_minus_min_btn"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "Decrease minutes",
                                    tint = PureWhite,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Text(
                            text = "${chunkMinutes}m",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                        )
                        Surface(
                            color = Obsidian950,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, PurpleBorder),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(enabled = chunkMinutes < 30) {
                                    onSelectChunkMinutes((chunkMinutes + 1).coerceAtMost(30))
                                }
                                .testTag("splitter_plus_min_btn"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Increase minutes",
                                    tint = PureWhite,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            } else {
                // Part-Count Presets (10, 20, 30, 50, 60 Parts)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VideoPartSplitterEngine.PRESET_PART_COUNTS.forEach { count ->
                        val selected = targetPartCount == count
                        Surface(
                            color = if (selected) Gold400 else Obsidian950,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
                            modifier = Modifier
                                .clip(CircleShape)
                                .minimumInteractiveComponentSize()
                                .clickable { onSelectTargetPartCount(count) }
                                .testTag("splitter_part_count_$count"),
                        ) {
                            Text(
                                text = "$count Parts",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Obsidian950 else PureWhite,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                // Custom Part Count Stepper (2 to 120 Parts)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.splitter_custom_parts_label, targetPartCount),
                        style = MaterialTheme.typography.labelMedium,
                        color = Slate200,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            color = Obsidian950,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, PurpleBorder),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(enabled = targetPartCount > 2) {
                                    onSelectTargetPartCount((targetPartCount - 5).coerceAtLeast(2))
                                }
                                .testTag("splitter_minus_parts_btn"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "Decrease parts",
                                    tint = PureWhite,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Text(
                            text = "$targetPartCount",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                        )
                        Surface(
                            color = Obsidian950,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, PurpleBorder),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(enabled = targetPartCount < 120) {
                                    onSelectTargetPartCount((targetPartCount + 5).coerceAtMost(120))
                                }
                                .testTag("splitter_plus_parts_btn"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Increase parts",
                                    tint = PureWhite,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Target Recap Language Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RecapTargetLanguage.entries.forEach { lang ->
                    val selected = lang == targetLanguage
                    Surface(
                        color = if (selected) PurpleTintDark else Obsidian950,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, if (selected) PurpleAccent400 else PurpleBorder),
                        modifier = Modifier
                            .clip(CircleShape)
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectTargetLanguage(lang) }
                            .testTag("splitter_lang_${lang.name}"),
                    ) {
                        Text(
                            text = lang.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) PureWhite else Slate400,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitterPartRowCard(
    part: VideoSplitPart,
    isSelected: Boolean,
    thumbnail: Bitmap?,
    canPreviewOrDownload: Boolean,
    isDownloadingThisPart: Boolean,
    isSavedToPhone: Boolean,
    onToggleSelect: () -> Unit,
    onSelectOnlyThis: () -> Unit,
    onPreviewPart: () -> Unit,
    onDownloadPart: () -> Unit,
) {
    Surface(
        color = if (isSelected) PurpleTintDark.copy(alpha = 0.7f) else PurpleCardSurface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) Gold400 else PurpleBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .minimumInteractiveComponentSize()
            .clickable(onClick = onToggleSelect)
            .testTag("splitter_part_card_${part.partNumber}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (isSelected) "Selected" else "Not selected",
                    tint = if (isSelected) Gold400 else Slate400,
                    modifier = Modifier.size(22.dp),
                )

                // Part Thumbnail Preview
                Box(
                    modifier = Modifier
                        .size(width = 72.dp, height = 46.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Obsidian950)
                        .border(
                            width = 1.dp,
                            color = if (isSelected) Gold400.copy(alpha = 0.6f) else PurpleBorder,
                            shape = RoundedCornerShape(8.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (thumbnail != null) {
                        Image(
                            bitmap = thumbnail.asImageBitmap(),
                            contentDescription = part.label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Text(
                            text = "#${part.partNumber}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Gold400,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.splitter_part_title, part.partNumber),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Surface(
                            color = Obsidian950,
                            shape = CircleShape,
                        ) {
                            Text(
                                text = SrtFormatter.formatDurationReadable(part.durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Text(
                        text = part.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isSelected) Gold300 else Slate200,
                    )
                }

                TextButton(
                    onClick = onSelectOnlyThis,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("splitter_only_part_${part.partNumber}_btn"),
                ) {
                    Text(
                        text = stringResource(R.string.splitter_only_this_btn),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Gold400,
                    )
                }
            }

            if (canPreviewOrDownload) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onPreviewPart,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, PurpleAccent400.copy(alpha = 0.7f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("splitter_preview_part_${part.partNumber}_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Preview Part ${part.partNumber}",
                            tint = Gold400,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.splitter_part_preview_btn),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    OutlinedButton(
                        onClick = onDownloadPart,
                        enabled = !isDownloadingThisPart,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isSavedToPhone) EmeraldSuccessDark else Gold400.copy(alpha = 0.75f),
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("splitter_download_part_${part.partNumber}_btn"),
                    ) {
                        if (isDownloadingThisPart) {
                            CircularProgressIndicator(
                                color = Gold400,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "Saving…",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Gold300,
                                maxLines = 1,
                            )
                        } else {
                            Icon(
                                imageVector = if (isSavedToPhone) Icons.Rounded.CheckCircle else Icons.Rounded.Download,
                                contentDescription = "Download Part ${part.partNumber}",
                                tint = if (isSavedToPhone) EmeraldSuccessDark else Gold400,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isSavedToPhone) "Saved" else stringResource(R.string.splitter_part_download_btn),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSavedToPhone) EmeraldSuccessDark else Gold300,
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

@Composable
private fun SplitterMiniActionChip(
    label: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        color = Obsidian950,
        shape = CircleShape,
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier
            .clip(CircleShape)
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = Gold300,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun SplitterCutExportStatusCard(
    state: EpisodeSplitterState,
    onSaveToGallery: () -> Unit,
    onSaveToFiles: () -> Unit,
    onCancelExport: () -> Unit,
) {
    if (state.isExportingCutParts) {
        BackgroundExportProgressBanner(
            title = "Mini Recap • Part Cut Export",
            detail = "Cutting & exporting selected parts (${(state.cutExportProgress * 100).toInt()}%)…",
            progress = state.cutExportProgress,
            onCancelExport = onCancelExport,
        )
        return
    }
    Surface(
        color = if (state.exportedCutFilePath != null) EmeraldTintDark else Obsidian900,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = 1.dp,
            color = if (state.exportedCutFilePath != null) EmeraldSuccessDark.copy(alpha = 0.6f) else Gold400.copy(alpha = 0.55f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (state.exportedCutFilePath != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(
                            if (state.usedFastKeyframeCut) {
                                R.string.msg_splitter_fastcut_ready
                            } else {
                                R.string.msg_splitter_mp4_ready
                            }
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldSuccessDark,
                        modifier = Modifier.weight(1f),
                    )
                    if (state.usedFastKeyframeCut) {
                        Surface(
                            color = Obsidian900,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.7f)),
                        ) {
                            Text(
                                text = stringResource(R.string.splitter_fast_cut_badge),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccessDark,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                AnimatedVisibility(visible = state.saveState is DeviceSaveState.Saved) {
                    val saved = state.saveState as? DeviceSaveState.Saved
                    if (saved != null) {
                        Text(
                            text = saved.destinationLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite,
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onSaveToGallery,
                        enabled = state.saveState !is DeviceSaveState.Saving,
                        shape = MaterialTheme.shapes.small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Gold400,
                            contentColor = Obsidian950,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.splitter_save_gallery_btn),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    OutlinedButton(
                        onClick = onSaveToFiles,
                        enabled = state.saveState !is DeviceSaveState.Saving,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, EmeraldSuccessDark),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SaveAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.splitter_save_files_btn),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
