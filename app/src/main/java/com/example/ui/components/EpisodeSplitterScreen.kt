package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.view.Surface as AndroidSurface
import android.view.TextureView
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Subtitles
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.SrtFormatter
import com.example.data.UrlVideoDownloader
import com.example.data.VideoPartSplitterEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.rounded.DeleteOutline
import com.example.model.AppLanguage
import com.example.model.BatchExportedPartItem
import com.example.model.DashboardTool
import com.example.model.DeviceSaveState
import com.example.model.EpisodeSplitterState
import com.example.model.HighlightMoment
import com.example.model.RecapTargetLanguage
import com.example.model.SavedLongVideoSession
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
    onDownloadFullUrlVideo: () -> Unit = {},
    onCancelBackgroundExport: () -> Unit = {},
    onSourceTitleChange: (String) -> Unit = {},
    onScanPeakCut: () -> Unit = {},
    onPreviewPeakCutMoment: (HighlightMoment) -> Unit = {},
    onDownloadPeakCutMoment: (HighlightMoment) -> Unit = {},
    onRecapPeakCutMoment: (HighlightMoment) -> Unit = {},
    onRunToolForPart: (Int, DashboardTool) -> Unit = { _, _ -> },
    appLanguage: AppLanguage = AppLanguage.MM,
    onToggleLanguage: (AppLanguage) -> Unit = {},
    onOpenSavedSession: (SavedLongVideoSession) -> Unit = {},
    onDeleteSavedSession: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)

    var showHowToDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    if (showHowToDialog) {
        HowToUseGuideDialog(
            title = stringResource(R.string.splitter_how_to_title),
            body = stringResource(R.string.splitter_how_to_body),
            onDismiss = { showHowToDialog = false },
        )
    }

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

                // MM / EN Language toggle matching screenshot 17-51-28
                Surface(
                    color = PurpleCardSurface,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, PurpleBorder),
                    modifier = Modifier.testTag("splitter_lang_toggle"),
                ) {
                    Row(
                        modifier = Modifier.padding(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf(AppLanguage.MM to "MM", AppLanguage.EN to "EN").forEach { (lang, label) ->
                            val selected = appLanguage == lang
                            Surface(
                                color = if (selected) PurpleAccent400 else androidx.compose.ui.graphics.Color.Transparent,
                                shape = CircleShape,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable { onToggleLanguage(lang) }
                                    .testTag("splitter_lang_${label.lowercase()}"),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) PureWhite else Slate400,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Scrollable Body
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // How-to-Use Guide Button ("ဘယ်လိုသုံးရမလဲ")
            item {
                HowToUseGuideButton(
                    onClick = { showHowToDialog = true },
                    testTag = "splitter_how_to_use_btn",
                )
            }

            // Card 1: Keep Long Video Local Card + Title + Pick Video + Continue
            item {
                SplitterSourceCard(
                    state = state,
                    isPreviewDialogOpen = activePreview != null,
                    isAnyExportRunning = isAnyExportRunning,
                    onPickVideo = onPickVideo,
                    onContinueClick = {
                        when {
                            state.parts.isNotEmpty() -> coroutineScope.launch {
                                listState.animateScrollToItem(index = 3)
                            }
                            state.sourceUrl.isNotBlank() -> onInspectUrl()
                            else -> onPickVideo()
                        }
                    },
                    onSourceTitleChange = onSourceTitleChange,
                    onSourceUrlChange = onSourceUrlChange,
                    onInspectUrl = onInspectUrl,
                    onDownloadFullUrlVideo = onDownloadFullUrlVideo,
                )
            }

            // Card 1.2: Dedicated Video Link Card ("Video Link" + "Link နဲ့ တင်မယ်")
            item {
                SplitterLinkCard(
                    sourceUrl = state.sourceUrl,
                    isInspecting = state.isInspectingSource,
                    onSourceUrlChange = onSourceUrlChange,
                    onInspectUrl = onInspectUrl,
                )
            }

            // Card 1.3: Saved Long Videos ("သိမ်းထားတဲ့ ဗီဒီယိုရှည်များ")
            if (state.savedSessions.isNotEmpty()) {
                item {
                    SplitterSavedVideosSection(
                        sessions = state.savedSessions,
                        activeSessionId = state.activeSessionId,
                        onOpenSession = { session ->
                            onOpenSavedSession(session)
                            coroutineScope.launch {
                                listState.animateScrollToItem(index = 4)
                            }
                        },
                        onDeleteSession = onDeleteSavedSession,
                    )
                }
            }

            // Card 1.5: AI PeakCut Clips (အကောင်းဆုံးအပိုင်းများ)
            if (state.hasPlayableSource && state.totalDurationMs > 0L) {
                item {
                    SplitterPeakCutCard(
                        moments = state.peakCutMoments,
                        isScanning = state.isScanningPeakCut,
                        errorMessage = state.peakCutError,
                        onScanPeakCut = onScanPeakCut,
                        onPreviewMoment = onPreviewPeakCutMoment,
                        onDownloadMoment = onDownloadPeakCutMoment,
                        onRecapMoment = onRecapPeakCutMoment,
                    )
                }
            } else if (state.autoRunPeakCutPending) {
                item {
                    Surface(
                        color = GoldTintDark.copy(alpha = 0.7f),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("splitter_peakcut_pending_hint"),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = Gold400,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = stringResource(R.string.splitter_peakcut_pick_first_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite,
                            )
                        }
                    }
                }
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
                    val canPreviewOrDownload = state.hasPlayableSource || exportedItem != null
                    LaunchedEffect(part.partNumber, state.sourceVideoUri, state.playableStreamUrl) {
                        if (state.hasPlayableSource && thumbnail == null) {
                            onRequestPartThumbnail(part.partNumber)
                        }
                    }
                    SplitterPartRowCard(
                        part = part,
                        totalParts = state.parts.size,
                        isSelected = part.partNumber in state.selectedPartNumbers,
                        thumbnail = thumbnail,
                        canPreviewOrDownload = canPreviewOrDownload,
                        isDownloadingThisPart = state.singlePartActionPartNumber == part.partNumber,
                        isSavedToPhone = exportedItem?.savedToGallery == true,
                        completedTools = state.completedPartTools[part.partNumber].orEmpty(),
                        onToggleSelect = { onTogglePartSelection(part.partNumber) },
                        onSelectOnlyThis = { onSelectSinglePart(part.partNumber) },
                        onPreviewPart = { onPreviewPart(part.partNumber) },
                        onDownloadPart = { onDownloadSinglePart(part.partNumber) },
                        onRunToolForPart = { tool -> onRunToolForPart(part.partNumber, tool) },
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

                if (state.hasPlayableSource) {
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
    isPreviewDialogOpen: Boolean,
    isAnyExportRunning: Boolean,
    onPickVideo: () -> Unit,
    onContinueClick: () -> Unit,
    onSourceTitleChange: (String) -> Unit,
    onSourceUrlChange: (String) -> Unit,
    onInspectUrl: () -> Unit,
    onDownloadFullUrlVideo: () -> Unit,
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
                val playerUri = state.sourceVideoUri
                    ?: state.playableStreamUrl?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
                if (playerUri != null) {
                    SplitterInlineSourcePlayer(
                        sourceUri = playerUri,
                        sourceHeaders = state.playableStreamHeaders,
                        fallbackThumbnail = state.partThumbnails[1],
                        totalDurationMs = state.totalDurationMs,
                        pauseSignal = isPreviewDialogOpen,
                    )
                } else {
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
                            Text(
                                text = SrtFormatter.formatDurationReadable(state.totalDurationMs),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Gold300,
                            )
                        }
                    }
                }

                if (playerUri != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = state.sourceTitle.ifBlank { "Selected Video" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            maxLines = 2,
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
                            val isLocalCached = state.sourceVideoUri?.scheme == "file" && !state.playableStreamUrl.isNullOrBlank()
                            val sourceBadge = when {
                                isLocalCached -> "URL Video (Cached)"
                                !state.playableStreamUrl.isNullOrBlank() && UrlVideoDownloader.isHlsManifestUrl(state.playableStreamUrl) -> "HLS Stream"
                                !state.playableStreamUrl.isNullOrBlank() -> "URL Video"
                                else -> "Local Video"
                            }
                            Surface(
                                color = PurpleTintDark,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, PurpleAccent400.copy(alpha = 0.5f)),
                            ) {
                                Text(
                                    text = sourceBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PurpleAccent300,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            TextButton(
                                onClick = onPickVideo,
                                enabled = !state.isInspectingSource && !isAnyExportRunning,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("splitter_header_pick_video_btn"),
                            ) {
                                Text(
                                    text = stringResource(R.string.splitter_change_video_btn),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Gold300,
                                )
                            }
                        }
                    }
                }

                if (!state.playableStreamUrl.isNullOrBlank()) {
                    if (state.isDownloadingSourceVideo) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LinearProgressIndicator(
                                progress = { state.sourceDownloadProgress.coerceIn(0f, 1f) },
                                color = Gold400,
                                trackColor = Obsidian950,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(CircleShape),
                            )
                            Text(
                                text = stringResource(
                                    R.string.splitter_downloading_source_video,
                                    (state.sourceDownloadProgress * 100).toInt().coerceIn(0, 100),
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = Gold300,
                            )
                        }
                    }

                    if (UrlVideoDownloader.isHlsManifestUrl(state.playableStreamUrl)) {
                        Text(
                            text = stringResource(R.string.splitter_url_hls_no_cut),
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                        )
                    } else {
                        OutlinedButton(
                            onClick = onDownloadFullUrlVideo,
                            enabled = !state.isDownloadingSourceVideo && !isAnyExportRunning,
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(
                                1.dp,
                                if (state.isFullUrlVideoSavedToPhone) EmeraldSuccessDark else Gold400.copy(alpha = 0.75f),
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (state.isFullUrlVideoSavedToPhone) EmeraldSuccessDark else Gold300,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("splitter_download_full_video_button"),
                        ) {
                            Icon(
                                imageVector = if (state.isFullUrlVideoSavedToPhone) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.Download
                                },
                                contentDescription = null,
                                tint = if (state.isFullUrlVideoSavedToPhone) EmeraldSuccessDark else Gold400,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    if (state.isFullUrlVideoSavedToPhone) {
                                        R.string.splitter_full_video_saved_btn
                                    } else {
                                        R.string.splitter_download_full_video_btn
                                    }
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.splitter_keep_local_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    Text(
                        text = stringResource(R.string.splitter_keep_local_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate200,
                    )
                    Text(
                        text = stringResource(R.string.splitter_video_title_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Slate200,
                    )
                    OutlinedTextField(
                        value = state.sourceTitle,
                        onValueChange = onSourceTitleChange,
                        placeholder = {
                            Text(
                                text = "ဥပမာ - Movie Ep 1",
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate400,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PurpleAccent400,
                            unfocusedBorderColor = PurpleBorder,
                            focusedContainerColor = Obsidian950,
                            unfocusedContainerColor = Obsidian950,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("splitter_video_title_input"),
                    )
                    OutlinedButton(
                        onClick = onPickVideo,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, PurpleBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = PurpleCardElevated.copy(alpha = 0.65f),
                            contentColor = PureWhite,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("splitter_pick_video_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VideoLibrary,
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.splitter_pick_video_btn),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                    }
                    Button(
                        onClick = onContinueClick,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = androidx.compose.ui.graphics.Color.Transparent,
                            contentColor = PureWhite,
                        ),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(PurpleAccent400, PurpleAccent300)
                                )
                            )
                            .minimumInteractiveComponentSize()
                            .testTag("splitter_continue_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.splitter_continue_btn),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitterLinkCard(
    sourceUrl: String,
    isInspecting: Boolean,
    onSourceUrlChange: (String) -> Unit,
    onInspectUrl: () -> Unit,
) {
    Surface(
        color = PurpleCardSurface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("splitter_link_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.splitter_link_card_label),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Slate200,
            )
            OutlinedTextField(
                value = sourceUrl,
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
                shape = RoundedCornerShape(14.dp),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(18.dp),
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PurpleAccent400,
                    unfocusedBorderColor = PurpleBorder,
                    focusedContainerColor = Obsidian950,
                    unfocusedContainerColor = Obsidian950,
                    focusedTextColor = PureWhite,
                    unfocusedTextColor = PureWhite,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("splitter_link_input"),
            )
            OutlinedButton(
                onClick = onInspectUrl,
                enabled = sourceUrl.isNotBlank() && !isInspecting,
                shape = CircleShape,
                border = BorderStroke(1.dp, PurpleBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = PurpleCardElevated.copy(alpha = 0.5f),
                    contentColor = PureWhite,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("splitter_inspect_url_button"),
            ) {
                Text(
                    text = stringResource(R.string.splitter_link_submit_btn),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (sourceUrl.isNotBlank()) PureWhite else Slate400,
                )
            }
        }
    }
}

@Composable
private fun SplitterSavedVideosSection(
    sessions: List<SavedLongVideoSession>,
    activeSessionId: String?,
    onOpenSession: (SavedLongVideoSession) -> Unit,
    onDeleteSession: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("splitter_saved_videos_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.splitter_saved_videos_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = PureWhite,
        )
        sessions.forEach { session ->
            val isActive = session.id == activeSessionId
            Surface(
                color = PurpleCardSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(
                    width = if (isActive) 1.4.dp else 1.dp,
                    color = if (isActive) PurpleAccent400 else PurpleBorder,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("splitter_saved_item_${session.id}"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(PurpleTintDark),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Movie,
                                contentDescription = null,
                                tint = Gold300,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = session.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = PureWhite,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val durLabel = SrtFormatter.formatDurationReadable(session.durationMs)
                            Text(
                                text = stringResource(
                                    R.string.splitter_saved_meta,
                                    durLabel,
                                    session.completedPartsCount,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { onOpenSession(session) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PurpleAccent400,
                                contentColor = PureWhite,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("splitter_open_saved_btn_${session.id}"),
                        ) {
                            Text(
                                text = stringResource(R.string.splitter_view_parts_btn),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        OutlinedButton(
                            onClick = { onDeleteSession(session.id) },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, CrimsonErrorDark.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = CrimsonErrorDark,
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("splitter_delete_saved_btn_${session.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.splitter_delete_saved_btn),
                                tint = CrimsonErrorDark,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.splitter_delete_saved_btn),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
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
                // 2-Column 1m–90m Preset Grid with Dynamic Part Counts ("10 မိနစ်စီ · 10 ပိုင်း")
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VideoPartSplitterEngine.PRESET_LONG_MINUTES.chunked(2).forEach { rowMins ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowMins.forEach { mins ->
                                val selected = chunkDurationSec == mins * 60
                                val labelText = if (totalDurationMs > 0L) {
                                    val count = VideoPartSplitterEngine.estimatePartCountForMinutes(totalDurationMs, mins)
                                    stringResource(R.string.splitter_minute_part_count_fmt, mins, count)
                                } else {
                                    stringResource(R.string.splitter_minute_only_fmt, mins)
                                }
                                Surface(
                                    color = if (selected) PurpleAccent400 else Obsidian950,
                                    shape = CircleShape,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (selected) Gold400 else PurpleBorder,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(CircleShape)
                                        .minimumInteractiveComponentSize()
                                        .clickable { onSelectChunkMinutes(mins) }
                                        .testTag("splitter_preset_${mins}m"),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = labelText,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) PureWhite else Slate200,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Short-form Reels presets (60s, 90s)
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
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Obsidian950 else Gold300,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                // Custom Minute Stepper (1m to 90m)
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
                                    contentDescription = stringResource(R.string.splitter_decrease_min_cd),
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
                                .clickable(enabled = chunkMinutes < 90) {
                                    onSelectChunkMinutes((chunkMinutes + 1).coerceAtMost(90))
                                }
                                .testTag("splitter_plus_min_btn"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.splitter_increase_min_cd),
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
                                    contentDescription = stringResource(R.string.splitter_decrease_parts_cd),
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
                                    contentDescription = stringResource(R.string.splitter_increase_parts_cd),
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
    totalParts: Int,
    isSelected: Boolean,
    thumbnail: Bitmap?,
    canPreviewOrDownload: Boolean,
    isDownloadingThisPart: Boolean,
    isSavedToPhone: Boolean,
    completedTools: Set<DashboardTool>,
    onToggleSelect: () -> Unit,
    onSelectOnlyThis: () -> Unit,
    onPreviewPart: () -> Unit,
    onDownloadPart: () -> Unit,
    onRunToolForPart: (DashboardTool) -> Unit,
) {
    Surface(
        color = if (isSelected) PurpleTintDark.copy(alpha = 0.7f) else PurpleCardSurface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) Gold400 else PurpleBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .minimumInteractiveComponentSize()
            .clickable(onClick = onToggleSelect)
            .testTag("splitter_part_card_${part.partNumber}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.splitter_part_header_ratio, part.partNumber, totalParts.coerceAtLeast(1), part.label),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Gold300 else PureWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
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
                        shape = CircleShape,
                        border = BorderStroke(1.dp, PurpleBorder),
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
                        shape = CircleShape,
                        border = BorderStroke(
                            1.dp,
                            if (isSavedToPhone) EmeraldSuccessDark else PurpleBorder,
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
                                color = if (isSavedToPhone) EmeraldSuccessDark else PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Direct per-episode AI Action Grid: Recap | Recap to Recap / Dubbing | Subtitles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SplitterPartToolButton(
                    label = "Recap",
                    isReady = DashboardTool.RECAP in completedTools,
                    onClick = { onRunToolForPart(DashboardTool.RECAP) },
                    testTag = "splitter_part_${part.partNumber}_recap_btn",
                    modifier = Modifier.weight(1f),
                )
                SplitterPartToolButton(
                    label = "Recap to Recap",
                    isReady = DashboardTool.RECAP_TO_RECAP in completedTools,
                    onClick = { onRunToolForPart(DashboardTool.RECAP_TO_RECAP) },
                    testTag = "splitter_part_${part.partNumber}_recap2recap_btn",
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SplitterPartToolButton(
                    label = "Dubbing",
                    isReady = DashboardTool.DUBBING in completedTools,
                    onClick = { onRunToolForPart(DashboardTool.DUBBING) },
                    testTag = "splitter_part_${part.partNumber}_dubbing_btn",
                    modifier = Modifier.weight(1f),
                )
                SplitterPartToolButton(
                    label = "Subtitles",
                    isReady = DashboardTool.SUBTITLES in completedTools,
                    onClick = { onRunToolForPart(DashboardTool.SUBTITLES) },
                    testTag = "splitter_part_${part.partNumber}_subtitles_btn",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SplitterPartToolButton(
    label: String,
    isReady: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = if (isReady) PurpleAccent400 else Obsidian950,
        shape = CircleShape,
        border = BorderStroke(
            width = 1.dp,
            color = if (isReady) Gold400.copy(alpha = 0.7f) else PurpleBorder,
        ),
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (isReady) {
                Text(
                    text = stringResource(R.string.splitter_part_tool_ready_badge),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Gold300,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SplitterPeakCutCard(
    moments: List<HighlightMoment>,
    isScanning: Boolean,
    errorMessage: String?,
    onScanPeakCut: () -> Unit,
    onPreviewMoment: (HighlightMoment) -> Unit,
    onDownloadMoment: (HighlightMoment) -> Unit,
    onRecapMoment: (HighlightMoment) -> Unit,
) {
    Surface(
        color = PurpleCardSurface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("splitter_peakcut_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(R.string.splitter_peakcut_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                )
            }

            Text(
                text = stringResource(R.string.splitter_peakcut_desc),
                style = MaterialTheme.typography.bodySmall,
                color = Slate200,
            )

            Button(
                onClick = onScanPeakCut,
                enabled = !isScanning,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PurpleAccent400,
                    contentColor = PureWhite,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("splitter_peakcut_scan_btn"),
            ) {
                if (isScanning) {
                    CircularProgressIndicator(
                        color = PureWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.splitter_peakcut_scanning_btn),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = Gold300,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.splitter_peakcut_cta_btn),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.labelSmall,
                    color = CrimsonErrorDark,
                )
            }

            moments.forEach { moment ->
                val timeRange = "${SrtFormatter.formatDurationReadable(moment.startMs)} – ${SrtFormatter.formatDurationReadable(moment.endMs)}"
                Surface(
                    color = Obsidian950,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, PurpleBorder),
                    modifier = Modifier.fillMaxWidth(),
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
                            Text(
                                text = "#${moment.rank} • ${moment.category.badge} • $timeRange",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(
                                color = GoldTintDark,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, Gold400.copy(alpha = 0.6f)),
                            ) {
                                Text(
                                    text = "${moment.score}/100",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Gold300,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = moment.reasonMm,
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onPreviewMoment(moment) },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, PurpleBorder),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = Gold400,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = stringResource(R.string.splitter_part_preview_btn),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite,
                                )
                            }
                            OutlinedButton(
                                onClick = { onDownloadMoment(moment) },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, Gold400.copy(alpha = 0.65f)),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = null,
                                    tint = Gold400,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = stringResource(R.string.splitter_part_download_btn),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Gold300,
                                )
                            }
                            Button(
                                onClick = { onRecapMoment(moment) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Gold400,
                                    contentColor = Obsidian950,
                                ),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize(),
                            ) {
                                Text(
                                    text = "Recap",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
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

@Composable
internal fun SplitterInlineSourcePlayer(
    sourceUri: Uri,
    sourceHeaders: Map<String, String>,
    fallbackThumbnail: Bitmap?,
    totalDurationMs: Long,
    pauseSignal: Boolean,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val isDisposed = remember(sourceUri, sourceHeaders) { AtomicBoolean(false) }
    var mediaPlayer by remember(sourceUri, sourceHeaders) { mutableStateOf<MediaPlayer?>(null) }
    var mediaSurface by remember(sourceUri, sourceHeaders) { mutableStateOf<AndroidSurface?>(null) }
    var isPrepared by remember(sourceUri, sourceHeaders) { mutableStateOf(false) }
    var isPlaying by remember(sourceUri, sourceHeaders) { mutableStateOf(false) }
    var loadError by remember(sourceUri, sourceHeaders) { mutableStateOf<String?>(null) }
    var currentPosMs by remember(sourceUri, sourceHeaders) { mutableLongStateOf(0L) }
    var playerDurationMs by remember(sourceUri, sourceHeaders, totalDurationMs) {
        mutableLongStateOf(totalDurationMs.coerceAtLeast(1_000L))
    }
    var videoRatio by remember(sourceUri, sourceHeaders) { mutableFloatStateOf(16f / 9f) }

    fun releaseActivePlayer() {
        isDisposed.set(true)
        val mpToRelease = mediaPlayer
        val surfaceToRelease = mediaSurface
        mediaPlayer = null
        mediaSurface = null
        isPrepared = false
        isPlaying = false
        runCatching {
            if (mpToRelease?.isPlaying == true) mpToRelease.stop()
        }
        runCatching { mpToRelease?.release() }
        runCatching { surfaceToRelease?.release() }
    }

    fun seekToMs(mp: MediaPlayer, targetMs: Long) {
        if (isDisposed.get() || !isPrepared) return
        val clamped = targetMs.coerceIn(0L, playerDurationMs.coerceAtLeast(1_000L))
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                mp.seekTo(clamped, MediaPlayer.SEEK_CLOSEST)
            } else {
                mp.seekTo(clamped.toInt())
            }
        }
        currentPosMs = clamped
    }

    fun togglePlayback() {
        val mp = mediaPlayer ?: return
        if (!isPrepared || isDisposed.get()) return
        if (isPlaying) {
            runCatching { mp.pause() }
            isPlaying = false
        } else {
            if (currentPosMs >= playerDurationMs - 250L) {
                seekToMs(mp, 0L)
            }
            runCatching {
                mp.start()
                isPlaying = true
            }
        }
    }

    LaunchedEffect(pauseSignal) {
        if (pauseSignal && isPlaying) {
            runCatching { mediaPlayer?.pause() }
            isPlaying = false
        }
    }

    DisposableEffect(sourceUri, sourceHeaders) {
        onDispose {
            releaseActivePlayer()
        }
    }

    LaunchedEffect(isPlaying, isPrepared, mediaPlayer) {
        val mp = mediaPlayer
        if (!isPlaying || !isPrepared || mp == null) return@LaunchedEffect
        while (isPlaying && !isDisposed.get()) {
            val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(currentPosMs)
            currentPosMs = pos.coerceIn(0L, playerDurationMs.coerceAtLeast(1_000L))
            delay(150L)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("splitter_inline_video_player"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(videoRatio.coerceIn(0.65f, 2.2f))
                .clip(RoundedCornerShape(12.dp))
                .background(Obsidian950)
                .border(1.dp, Gold400.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                .clickable(enabled = isPrepared && loadError == null) { togglePlayback() },
            contentAlignment = Alignment.Center,
        ) {
            if (loadError == null) {
                key(sourceUri, sourceHeaders) {
                    AndroidView(
                        factory = { ctx ->
                            TextureView(ctx).apply {
                                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                    override fun onSurfaceTextureAvailable(
                                        surfaceTexture: SurfaceTexture,
                                        width: Int,
                                        height: Int,
                                    ) {
                                        isDisposed.set(false)
                                        val surface = AndroidSurface(surfaceTexture)
                                        mediaSurface = surface
                                        // Create MediaPlayer on Main thread so callback Looper stays bound
                                        val mp = MediaPlayer()
                                        mediaPlayer = mp
                                        mp.setAudioAttributes(
                                            AudioAttributes.Builder()
                                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                                .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                                                .build()
                                        )
                                        mp.setOnVideoSizeChangedListener { _, vw, vh ->
                                            if (!isDisposed.get() && vw > 0 && vh > 0) {
                                                videoRatio = vw.toFloat() / vh.toFloat()
                                            }
                                        }
                                        mp.setOnPreparedListener { preparedMp ->
                                            if (isDisposed.get() || mediaPlayer !== preparedMp) {
                                                runCatching { preparedMp.release() }
                                                return@setOnPreparedListener
                                            }
                                            isPrepared = true
                                            val realDur = runCatching { preparedMp.duration.toLong() }.getOrDefault(0L)
                                            if (realDur > 0L) {
                                                playerDurationMs = realDur
                                            }
                                            seekToMs(preparedMp, 1L)
                                        }
                                        mp.setOnCompletionListener { completedMp ->
                                            if (isDisposed.get() || mediaPlayer !== completedMp) return@setOnCompletionListener
                                            isPlaying = false
                                            seekToMs(completedMp, 0L)
                                        }
                                        mp.setOnErrorListener { _, _, _ ->
                                            if (!isDisposed.get()) {
                                                loadError = "တိုက်ရိုက်ဖွင့်၍မရပါ — Download ဆွဲပြီး ကြည့်ရှုကြည့်ပါ။"
                                                isPrepared = false
                                                isPlaying = false
                                            }
                                            true
                                        }
                                        scope.launch {
                                            val ok = withContext(Dispatchers.IO) {
                                                if (isDisposed.get()) return@withContext false
                                                val localCached = if (sourceUri.scheme?.startsWith("http", ignoreCase = true) == true) {
                                                    UrlVideoDownloader.cacheFileForUrl(ctx, sourceUri.toString())
                                                        .takeIf { UrlVideoDownloader.isLikelyValidCachedVideoFile(it) }
                                                } else {
                                                    null
                                                }
                                                val effectiveUri = localCached?.let { Uri.fromFile(it) } ?: sourceUri
                                                val isHttp = effectiveUri.scheme?.startsWith("http", ignoreCase = true) == true
                                                runCatching {
                                                    if (isHttp && sourceHeaders.isNotEmpty()) {
                                                        mp.setDataSource(ctx, effectiveUri, sourceHeaders)
                                                    } else {
                                                        mp.setDataSource(ctx, effectiveUri)
                                                    }
                                                    mp.setSurface(surface)
                                                    if (isDisposed.get()) return@withContext false
                                                    mp.prepareAsync()
                                                    true
                                                }.getOrDefault(false)
                                            }
                                            if (!ok || isDisposed.get()) {
                                                runCatching { mp.release() }
                                                if (mediaPlayer === mp) mediaPlayer = null
                                                if (!isDisposed.get() && !ok) {
                                                    runCatching { surface.release() }
                                                    if (mediaSurface === surface) mediaSurface = null
                                                    loadError = "ဗီဒီယို stream ဖွင့်၍မရပါ — Download ဆွဲပြီး ကြည့်ရှုပါ။"
                                                }
                                            }
                                        }
                                    }

                                    override fun onSurfaceTextureSizeChanged(
                                        surfaceTexture: SurfaceTexture,
                                        width: Int,
                                        height: Int,
                                    ) = Unit

                                    override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                                        releaseActivePlayer()
                                        return true
                                    }

                                    override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) = Unit
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                if (!isPrepared) {
                    if (fallbackThumbnail != null) {
                        Image(
                            bitmap = fallbackThumbnail.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Surface(
                        color = Obsidian950.copy(alpha = 0.72f),
                        shape = CircleShape,
                    ) {
                        CircularProgressIndicator(
                            color = Gold400,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(24.dp),
                        )
                    }
                } else if (!isPlaying) {
                    Surface(
                        color = Obsidian950.copy(alpha = 0.78f),
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, Gold400),
                        modifier = Modifier.size(56.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Play Video",
                                tint = Gold400,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }
                }
            } else {
                if (fallbackThumbnail != null) {
                    Image(
                        bitmap = fallbackThumbnail.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Obsidian950.copy(alpha = 0.76f))
                        .padding(14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = loadError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite,
                    )
                }
            }
        }

        // Scrubber & Play/Pause Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(
                onClick = { togglePlayback() },
                enabled = isPrepared && loadError == null,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("splitter_inline_play_pause_btn"),
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = Gold400,
                )
            }

            val safeDuration = playerDurationMs.coerceAtLeast(1_000L)
            Slider(
                value = (currentPosMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f),
                onValueChange = { fraction ->
                    val mp = mediaPlayer
                    if (mp != null && isPrepared) {
                        seekToMs(mp, (fraction * safeDuration).toLong())
                    }
                },
                enabled = isPrepared && loadError == null,
                colors = SliderDefaults.colors(
                    thumbColor = Gold400,
                    activeTrackColor = Gold400,
                    inactiveTrackColor = Obsidian950,
                ),
                modifier = Modifier.weight(1f),
            )

            Text(
                text = "${SrtFormatter.formatDurationMmSs(currentPosMs)} / ${SrtFormatter.formatDurationMmSs(safeDuration)}",
                style = MaterialTheme.typography.labelSmall,
                color = Slate200,
            )
        }
    }
}

