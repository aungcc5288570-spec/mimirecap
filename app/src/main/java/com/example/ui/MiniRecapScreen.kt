package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.model.AppLanguage
import com.example.model.DashboardTab
import com.example.model.DashboardTool
import com.example.model.RecapUiState
import com.example.ui.components.AccountTab
import com.example.ui.components.DashboardBottomNavBar
import com.example.ui.components.DashboardHomeSection
import com.example.ui.components.EpisodeSplitterScreen
import com.example.ui.components.HeaderBanner
import com.example.ui.components.ProcessingSection
import com.example.ui.components.ProjectsTab
import com.example.ui.components.ResultSection
import com.example.ui.components.ThumbnailMakerScreen
import com.example.ui.components.ToolsDirectoryTab
import com.example.ui.components.UploadSection
import com.example.ui.components.VideoTimelineEditorScreen
import com.example.ui.components.WalletTab
import com.example.ui.components.WatchlistBottomSheet
import com.example.ui.components.toolIcon
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCardElevated
import com.example.ui.theme.PurpleDeepBgBottom
import com.example.ui.theme.PurpleDeepBgMid
import com.example.ui.theme.PurpleDeepBgTop
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate400

@Composable
fun MiniRecapScreen(
    viewModel: MiniRecapViewModel = viewModel(),
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val activeTool by viewModel.activeTool.collectAsStateWithLifecycle()
    val selectedServer by viewModel.selectedServer.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val targetLanguage by viewModel.targetLanguage.collectAsStateWithLifecycle()
    val chunkWindowMinutes by viewModel.chunkWindowMinutes.collectAsStateWithLifecycle()
    val inputMode by viewModel.inputMode.collectAsStateWithLifecycle()
    val videoUrl by viewModel.videoUrl.collectAsStateWithLifecycle()
    val textInput by viewModel.textInput.collectAsStateWithLifecycle()
    val selectedVideo by viewModel.selectedVideo.collectAsStateWithLifecycle()
    val isInspectingVideo by viewModel.isInspectingVideo.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val showSrtPreview by viewModel.showSrtPreview.collectAsStateWithLifecycle()
    val selectedVoice by viewModel.selectedVoice.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
    val apiKeyState by viewModel.apiKeyState.collectAsStateWithLifecycle()
    val disclaimerConfig by viewModel.disclaimerConfig.collectAsStateWithLifecycle()
    val syncConfig by viewModel.syncConfig.collectAsStateWithLifecycle()
    val syncReport by viewModel.syncReport.collectAsStateWithLifecycle()
    val muxExportState by viewModel.muxExportState.collectAsStateWithLifecycle()
    val muxSaveState by viewModel.muxSaveState.collectAsStateWithLifecycle()
    val syncedVoiceWavPath by viewModel.syncedVoiceWavPath.collectAsStateWithLifecycle()
    val playheadMs by viewModel.playheadMs.collectAsStateWithLifecycle()
    val isTimelinePlaying by viewModel.isTimelinePlaying.collectAsStateWithLifecycle()
    val activeSyncedCue by viewModel.activeSyncedCue.collectAsStateWithLifecycle()
    val timelineEditorState by viewModel.timelineEditorState.collectAsStateWithLifecycle()
    val segmentSourceDraft by viewModel.segmentSourceDraft.collectAsStateWithLifecycle()
    val segmentTargetCount by viewModel.segmentTargetCount.collectAsStateWithLifecycle()
    val contentSegments by viewModel.contentSegments.collectAsStateWithLifecycle()
    val ttsSpeechRate by viewModel.ttsSpeechRate.collectAsStateWithLifecycle()
    val ttsPitch by viewModel.ttsPitch.collectAsStateWithLifecycle()
    val audioOutputState by viewModel.audioOutputState.collectAsStateWithLifecycle()
    val geminiPrompt by viewModel.geminiPrompt.collectAsStateWithLifecycle()
    val geminiStyle by viewModel.geminiStyle.collectAsStateWithLifecycle()
    val geminiIncludeContext by viewModel.geminiIncludeContext.collectAsStateWithLifecycle()
    val geminiTextState by viewModel.geminiTextState.collectAsStateWithLifecycle()
    val watchlistNotes by viewModel.watchlistNotes.collectAsStateWithLifecycle()
    val isCurrentResultSaved by viewModel.isCurrentResultSaved.collectAsStateWithLifecycle()
    val editableCues by viewModel.editableCues.collectAsStateWithLifecycle()
    val isInlineEditMode by viewModel.isInlineEditMode.collectAsStateWithLifecycle()
    val hasScriptEdits by viewModel.hasScriptEdits.collectAsStateWithLifecycle()
    val rewritingCueIndex by viewModel.rewritingCueIndex.collectAsStateWithLifecycle()
    val urlInspectionState by viewModel.urlInspectionState.collectAsStateWithLifecycle()
    val selectedSocialPlatform by viewModel.selectedSocialPlatform.collectAsStateWithLifecycle()
    val socialKitState by viewModel.socialKitState.collectAsStateWithLifecycle()
    val thumbnailMakerState by viewModel.thumbnailMakerState.collectAsStateWithLifecycle()
    val episodeSplitterState by viewModel.episodeSplitterState.collectAsStateWithLifecycle()
    val savedDrafts by viewModel.savedDrafts.collectAsStateWithLifecycle()
    val importedSrt by viewModel.importedSrt.collectAsStateWithLifecycle()

    var showWatchlistSheet by rememberSaveable { mutableStateOf(false) }

    val copyToClipboard: (String) -> Unit = { scriptText ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Mini Recap", scriptText))
        viewModel.notifyCopied()
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    BackHandler(enabled = activeTool != null && selectedTab == DashboardTab.HOME) {
        viewModel.closeToolWorkspace()
    }

    // Zero-permission Android Photo Picker for selecting local videos
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.onVideoPicked(uri)
            }
        },
    )

    // Storage Access Framework document creator for saving .srt subtitles
    val createSrtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/x-subrip"),
        onResult = { uri ->
            if (uri != null) {
                viewModel.saveSrtToUri(uri)
            }
        },
    )

    // Storage Access Framework document creator for saving muxed .mp4 video
    val createMp4Launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("video/mp4"),
        onResult = { uri ->
            if (uri != null) {
                viewModel.saveMuxedVideoToUri(uri)
            }
        },
    )

    // Storage Access Framework document creator for saving Timeline Editor exported .mp4
    val createTimelineMp4Launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("video/mp4"),
        onResult = { uri ->
            if (uri != null) {
                viewModel.saveExportedTimelineToUri(uri)
            }
        },
    )

    // Storage Access Framework document creator for saving synthesized .wav audio
    val createAudioWavLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/wav"),
        onResult = { uri ->
            if (uri != null) {
                viewModel.saveGeneratedAudioWavToUri(uri)
            }
        },
    )

    // Zero-permission Android Photo Picker for optional channel watermark logo image
    val watermarkLogoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.importWatermarkLogoFromUri(uri)
            }
        },
    )

    // Zero-permission Android Photo Picker for custom Thumbnail cover background image
    val thumbnailPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.selectThumbnailCustomImageUri(uri)
            }
        },
    )

    // Storage Access Framework document creator for exporting Thumbnail PNG
    val createThumbnailPngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png"),
        onResult = { uri ->
            if (uri != null) {
                viewModel.saveThumbnailToUri(uri)
            }
        },
    )

    // Storage Access Framework document picker for importing external .srt / .vtt files
    val importSrtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.importSrtFromUri(uri)
            }
        },
    )

    // Storage Access Framework document picker for custom BGM audio (MP3 / WAV / M4A)
    val pickBgmAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.importBgmAudioFromUri(uri)
            }
        },
    )

    // Zero-permission Android Photo Picker for 2-hour Video inside Part Splitter Studio
    val splitterVideoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.onVideoPickedForSplitter(uri)
            }
        },
    )

    // SAF document creator for saving trimmed Part MP4
    val createSplitterMp4Launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("video/mp4"),
        onResult = { uri ->
            if (uri != null) {
                viewModel.saveExportedSplitMp4ToUri(uri)
            }
        },
    )

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },
        bottomBar = {
            DashboardBottomNavBar(
                selectedTab = selectedTab,
                onSelectTab = { tab ->
                    viewModel.selectTab(tab)
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            PurpleDeepBgTop,
                            PurpleDeepBgMid,
                            PurpleDeepBgBottom,
                        )
                    )
                )
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HeaderBanner(
                    selectedServer = selectedServer,
                    appLanguage = appLanguage,
                    onSelectServer = viewModel::selectServer,
                    onToggleLanguage = viewModel::setLanguage,
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        when (selectedTab) {
                            DashboardTab.HOME -> {
                                val currentTool = activeTool
                                if (currentTool == null) {
                                    DashboardHomeSection(
                                        appLanguage = appLanguage,
                                        onToolSelected = viewModel::openTool,
                                        apiKeyState = apiKeyState,
                                        onOpenApiKeySettings = { viewModel.selectTab(DashboardTab.ACCOUNT) },
                                        onOpenTimelineEditor = viewModel::openTimelineEditor,
                                        onOpenThumbnailMaker = { viewModel.openThumbnailMaker() },
                                        onOpenEpisodeSplitter = viewModel::openEpisodeSplitter,
                                        savedDrafts = savedDrafts,
                                        onResumeDraft = viewModel::resumeProjectDraft,
                                        onOpenProjectsTab = { viewModel.selectTab(DashboardTab.PROJECTS) },
                                    )
                                } else {
                                    ActiveToolHeaderBar(
                                        tool = currentTool,
                                        appLanguage = appLanguage,
                                        onBackClick = viewModel::closeToolWorkspace,
                                    )

                                    UploadSection(
                                        inputMode = inputMode,
                                        selectedVideo = selectedVideo,
                                        videoUrl = videoUrl,
                                        textInput = textInput,
                                        isInspectingVideo = isInspectingVideo,
                                        isProcessing = uiState is RecapUiState.Processing,
                                        errorMessage = (uiState as? RecapUiState.Error)?.message,
                                        onModeChange = viewModel::setInputMode,
                                        onPickVideoClick = {
                                            videoPickerLauncher.launch(
                                                PickVisualMediaRequest(
                                                    ActivityResultContracts.PickVisualMedia.VideoOnly
                                                )
                                            )
                                        },
                                        onClearVideoClick = viewModel::clearSelectedVideo,
                                        onUrlChange = viewModel::updateVideoUrl,
                                        onTextChange = viewModel::updateTextInput,
                                        onSubmitRecap = viewModel::startRecap,
                                        targetLanguage = targetLanguage,
                                        chunkWindowMinutes = chunkWindowMinutes,
                                        onSelectTargetLanguage = viewModel::selectTargetLanguage,
                                        onSelectChunkWindowMinutes = viewModel::selectChunkWindowMinutes,
                                        urlInspectionState = urlInspectionState,
                                        onInspectUrlClick = viewModel::inspectVideoUrl,
                                        onUseExtractedCaptionsAsText = viewModel::applyExtractedCaptionsToTextMode,
                                        importedSrt = importedSrt,
                                        onPickSrtFileClick = {
                                            importSrtLauncher.launch(
                                                arrayOf(
                                                    "application/x-subrip",
                                                    "text/vtt",
                                                    "text/plain",
                                                    "*/*",
                                                )
                                            )
                                        },
                                        onOpenImportedSrtInStudio = viewModel::loadImportedSrtIntoWorkspace,
                                        onTranslateImportedSrt = viewModel::sendImportedSrtToTextTranslate,
                                        onClearImportedSrt = viewModel::clearImportedSrt,
                                        onOpenEpisodeSplitter = viewModel::openEpisodeSplitter,
                                    )

                                    ProcessingSection(uiState = uiState)

                                    ResultSection(
                                        result = (uiState as? RecapUiState.Success)?.result,
                                        selectedVideo = selectedVideo,
                                        selectedVoice = selectedVoice,
                                        ttsState = ttsState,
                                        showSrtPreview = showSrtPreview,
                                        isSavedToWatchlist = isCurrentResultSaved,
                                        watchlistCount = watchlistNotes.size,
                                        syncConfig = syncConfig,
                                        syncReport = syncReport,
                                        muxExportState = muxExportState,
                                        syncedVoiceWavPath = syncedVoiceWavPath,
                                        playheadMs = playheadMs,
                                        isTimelinePlaying = isTimelinePlaying,
                                        activeSyncedCue = activeSyncedCue,
                                        onSelectVoice = viewModel::selectVoice,
                                        onToggleListen = viewModel::toggleListen,
                                        onSelectPacingStrategy = viewModel::updatePacingStrategy,
                                        onToggleDucking = viewModel::toggleAudioDucking,
                                        onDuckedGainChange = viewModel::updateDuckedOriginalGain,
                                        onVoiceGainChange = viewModel::updateVoiceOverGain,
                                        onOffsetChangeMs = viewModel::updateTimelineOffsetMs,
                                        onToggleSubtitleTrack = viewModel::toggleIncludeSubtitleTrack,
                                        onPlayheadChange = viewModel::updatePlayheadMs,
                                        onToggleTimelinePlay = viewModel::setTimelinePlaying,
                                        onTimelineTickCueCheck = viewModel::triggerCueSpeechIfNeeded,
                                        onPrepareSyncedVoice = viewModel::prepareSyncedVoicePreview,
                                        onMuxSyncedMp4 = viewModel::exportSyncedVideoMp4,
                                        onSaveMuxedMp4 = {
                                            createMp4Launcher.launch("mini_recap_synced.mp4")
                                        },
                                        onCopyScript = copyToClipboard,
                                        onDownloadSrt = {
                                            createSrtLauncher.launch("mini_recap_subtitles.srt")
                                        },
                                        onSaveToWatchlist = viewModel::saveCurrentToWatchlist,
                                        onOpenWatchlist = { showWatchlistSheet = true },
                                        onToggleSrtPreview = viewModel::toggleSrtPreview,
                                        onReset = viewModel::resetAll,
                                        disclaimerConfig = disclaimerConfig,
                                        muxSaveState = muxSaveState,
                                        onSaveMuxedToGallery = viewModel::saveMuxedVideoToGallery,
                                        onToggleDisclaimer = viewModel::toggleAutoDisclaimer,
                                        onUpdateDisclaimerText = viewModel::updateDisclaimerText,
                                        onResetDisclaimer = viewModel::resetDisclaimerToDefault,
                                        onOpenApiKeySettings = { viewModel.selectTab(DashboardTab.ACCOUNT) },
                                        onOpenTimelineEditor = viewModel::openTimelineEditor,
                                        apiKeyState = apiKeyState,
                                        segmentSourceDraft = segmentSourceDraft,
                                        segmentTargetCount = segmentTargetCount,
                                        contentSegments = contentSegments,
                                        onSegmentSourceDraftChange = viewModel::updateSegmentSourceDraft,
                                        onSelectSegmentCount = viewModel::setSegmentTargetCount,
                                        onSplitContentIntoSegments = { viewModel.splitContentIntoSegments() },
                                        onSpeakSegment = viewModel::speakSegment,
                                        onNotifySegmentsCopied = viewModel::notifySegmentsCopied,
                                        ttsSpeechRate = ttsSpeechRate,
                                        ttsPitch = ttsPitch,
                                        audioOutputState = audioOutputState,
                                        onTtsSpeechRateChange = viewModel::updateTtsSpeechRate,
                                        onTtsPitchChange = viewModel::updateTtsPitch,
                                        onGenerateAudioWav = { viewModel.generateAudioOutputWav() },
                                        onSaveGeneratedAudioWav = {
                                            createAudioWavLauncher.launch("mini_recap_voice.wav")
                                        },
                                        geminiPrompt = geminiPrompt,
                                        geminiStyle = geminiStyle,
                                        geminiIncludeContext = geminiIncludeContext,
                                        geminiTextState = geminiTextState,
                                        onGeminiPromptChange = viewModel::updateGeminiPrompt,
                                        onSelectGeminiStyle = viewModel::selectGeminiStyle,
                                        onToggleGeminiContext = viewModel::toggleGeminiIncludeContext,
                                        onGenerateTextWithGemini = viewModel::generateTextWithGemini,
                                        onApplyGeminiTextToSegments = viewModel::applyGeminiTextToSegments,
                                        onSpeakGeminiText = viewModel::speakGeminiText,
                                        editableCues = editableCues,
                                        isInlineEditMode = isInlineEditMode,
                                        hasScriptEdits = hasScriptEdits,
                                        rewritingCueIndex = rewritingCueIndex,
                                        onToggleInlineEditMode = { viewModel.toggleInlineEditMode() },
                                        onUpdateInlineCueText = viewModel::updateInlineCueText,
                                        onNudgeInlineCueTiming = viewModel::nudgeInlineCueTiming,
                                        onSetExactInlineCueTiming = viewModel::setInlineCueTiming,
                                        onShiftAllInlineCues = viewModel::shiftAllInlineCues,
                                        onInsertInlineCueAfter = viewModel::insertInlineCueAfter,
                                        onDeleteInlineCue = viewModel::deleteInlineCue,
                                        onSplitInlineCue = viewModel::splitInlineCue,
                                        onResetInlineScriptEdits = viewModel::resetInlineScriptEdits,
                                        onSpeakInlineCue = viewModel::speakCustomText,
                                        onAiPolishInlineCue = viewModel::rewriteInlineCueWithAi,
                                        selectedSocialPlatform = selectedSocialPlatform,
                                        socialKitState = socialKitState,
                                        onSelectSocialPlatform = viewModel::selectSocialPlatform,
                                        onGenerateSocialKit = { viewModel.generateSocialKit() },
                                        onSpeakSocialHook = viewModel::speakCustomText,
                                        onOpenThumbnailMaker = { viewModel.openThumbnailMaker() },
                                        onSaveProjectDraft = { viewModel.saveProjectDraftNow(showSnackbar = true) },
                                        onUpdateBgm = viewModel::updateBgmConfig,
                                        onPickBgmFile = { pickBgmAudioLauncher.launch(arrayOf("audio/*")) },
                                        onClearBgmFile = viewModel::clearCustomBgmAudio,
                                        onResetBgm = viewModel::resetBgmConfig,
                                    )
                                }
                            }

                            DashboardTab.TOOLS -> {
                                ToolsDirectoryTab(
                                    appLanguage = appLanguage,
                                    onSelectTool = viewModel::openTool,
                                    onOpenEpisodeSplitter = viewModel::openEpisodeSplitter,
                                )
                            }

                            DashboardTab.WALLET -> {
                                WalletTab(
                                    selectedServer = selectedServer,
                                    watchlistCount = watchlistNotes.size,
                                    appLanguage = appLanguage,
                                    onSwitchToTools = { viewModel.selectTab(DashboardTab.TOOLS) },
                                )
                            }

                            DashboardTab.PROJECTS -> {
                                ProjectsTab(
                                    notes = watchlistNotes,
                                    onCopySummary = copyToClipboard,
                                    onDeleteNote = viewModel::deleteWatchlistNote,
                                    drafts = savedDrafts,
                                    onResumeDraft = viewModel::resumeProjectDraft,
                                    onDeleteDraft = viewModel::deleteProjectDraft,
                                )
                            }

                            DashboardTab.ACCOUNT -> {
                                AccountTab(
                                    selectedServer = selectedServer,
                                    appLanguage = appLanguage,
                                    selectedVoice = selectedVoice,
                                    watchlistCount = watchlistNotes.size,
                                    apiKeyState = apiKeyState,
                                    disclaimerConfig = disclaimerConfig,
                                    onSelectServer = viewModel::selectServer,
                                    onSelectLanguage = viewModel::setLanguage,
                                    onSelectVoice = viewModel::selectVoice,
                                    onSelectAiProvider = viewModel::selectAiProvider,
                                    onSelectGeminiModel = viewModel::selectGeminiModel,
                                    onSelectGroqWhisperModel = viewModel::selectGroqWhisperModel,
                                    onSelectGroqLlmModel = viewModel::selectGroqLlmModel,
                                    onSaveApiKey = viewModel::saveLocalApiKey,
                                    onClearApiKey = viewModel::clearLocalApiKey,
                                    onSaveGroqKey = viewModel::saveLocalGroqKey,
                                    onClearGroqKey = viewModel::clearLocalGroqKey,
                                    onSaveAssemblyKey = viewModel::saveLocalAssemblyKey,
                                    onClearAssemblyKey = viewModel::clearLocalAssemblyKey,
                                    onToggleDisclaimer = viewModel::toggleAutoDisclaimer,
                                    onUpdateDisclaimerText = viewModel::updateDisclaimerText,
                                    onResetDisclaimer = viewModel::resetDisclaimerToDefault,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }

        if (showWatchlistSheet) {
            WatchlistBottomSheet(
                notes = watchlistNotes,
                onDismiss = { showWatchlistSheet = false },
                onCopySummary = copyToClipboard,
                onDeleteNote = viewModel::deleteWatchlistNote,
            )
        }

        if (timelineEditorState.isOpen) {
            VideoTimelineEditorScreen(
                state = timelineEditorState,
                onClose = viewModel::closeTimelineEditor,
                onSelectToolPanel = viewModel::selectTimelineToolPanel,
                onSelectClip = viewModel::selectTimelineClip,
                onPlayheadChange = viewModel::updateTimelineEditorPlayhead,
                onTogglePlay = viewModel::setTimelineEditorPlaying,
                onSplitAtPlayhead = viewModel::splitTimelineClipAtPlayhead,
                onDeleteSelectedClip = viewModel::deleteSelectedTimelineClip,
                onSelectedClipSpeedChange = viewModel::setSelectedClipSpeed,
                onUpdateSubtitleStyle = viewModel::updateSubtitleStyle,
                onSelectCanvasRatio = viewModel::updateCanvasRatio,
                onSelectCanvasBgColor = viewModel::updateCanvasBackground,
                onApplyCropPreset = viewModel::applyCropPreset,
                onAdjustCropBounds = viewModel::adjustCropBounds,
                onResetCrop = viewModel::resetCrop,
                onExportVideo = viewModel::exportTimelineVideo,
                onSaveExportedVideo = {
                    createTimelineMp4Launcher.launch("mini_recap_timeline_edited.mp4")
                },
                onSaveExportedToGallery = viewModel::saveExportedTimelineToGallery,
                onToggleDisclaimer = viewModel::toggleAutoDisclaimer,
                onUpdateDisclaimerText = viewModel::updateDisclaimerText,
                onResetDisclaimer = viewModel::resetDisclaimerToDefault,
                onUpdateWatermark = viewModel::updateWatermarkConfig,
                onPickWatermarkLogo = {
                    watermarkLogoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onClearWatermarkLogo = viewModel::clearWatermarkLogo,
                onUpdateHardsubMask = viewModel::updateHardsubMask,
                onDragHardsubMask = viewModel::dragHardsubMask,
                onApplyHardsubMaskPreset = viewModel::applyHardsubMaskPreset,
                onResetHardsubMask = viewModel::resetHardsubMask,
                onUpdateBgm = viewModel::updateBgmConfig,
                onPickBgmFile = { pickBgmAudioLauncher.launch(arrayOf("audio/*")) },
                onClearBgmFile = viewModel::clearCustomBgmAudio,
                onResetBgm = viewModel::resetBgmConfig,
                onOpenThumbnailMaker = { playhead -> viewModel.openThumbnailMaker(playhead) },
            )
        }

        if (thumbnailMakerState.isOpen) {
            ThumbnailMakerScreen(
                state = thumbnailMakerState,
                onClose = viewModel::closeThumbnailMaker,
                onUpdateState = viewModel::updateThumbnailState,
                onScrubFrameTimestamp = viewModel::scrubThumbnailFrame,
                onSelectBackgroundSource = viewModel::selectThumbnailBackgroundSource,
                onPickCustomPhoto = {
                    thumbnailPhotoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onGenerateAiSuggestions = viewModel::generateAiThumbnailHeadlines,
                onSaveToGallery = viewModel::saveThumbnailToGallery,
                onSaveToFiles = {
                    createThumbnailPngLauncher.launch("mini_recap_cover.png")
                },
            )
        }

        if (episodeSplitterState.isOpen) {
            EpisodeSplitterScreen(
                state = episodeSplitterState,
                onClose = viewModel::closeEpisodeSplitter,
                onPickVideo = {
                    splitterVideoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                    )
                },
                onSourceUrlChange = viewModel::updateSplitterUrl,
                onInspectUrl = viewModel::inspectUrlForSplitter,
                onSelectChunkMinutes = viewModel::setSplitterChunkMinutes,
                onSelectTargetLanguage = viewModel::selectSplitterTargetLanguage,
                onTogglePartSelection = viewModel::toggleSplitterPartSelection,
                onSelectSinglePart = viewModel::selectSingleSplitterPart,
                onSelectAllParts = viewModel::selectAllSplitterParts,
                onClearSelection = viewModel::clearSplitterSelection,
                onSelectFirstThreeParts = viewModel::selectFirstThreeSplitterParts,
                onRequestPartThumbnail = viewModel::requestSplitterPartThumbnail,
                onRecapSelectedParts = viewModel::recapSelectedParts,
                onOpenSelectedInTimelineEditor = viewModel::openSelectedPartsInTimelineEditor,
                onExportCutPartsMp4 = viewModel::exportSelectedPartsMp4,
                onSaveCutPartsToGallery = viewModel::saveExportedSplitMp4ToGallery,
                onSaveCutPartsToFiles = {
                    createSplitterMp4Launcher.launch("mini_recap_part.mp4")
                },
            )
        }
    }
}

@Composable
private fun ActiveToolHeaderBar(
    tool: DashboardTool,
    appLanguage: AppLanguage,
    onBackClick: () -> Unit,
) {
    Surface(
        color = PurpleCardElevated,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_tool_header"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                        .clip(RoundedCornerShape(10.dp))
                        .background(PurpleTintDark),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = toolIcon(tool),
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column {
                    Text(
                        text = tool.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    Text(
                        text = if (appLanguage == AppLanguage.MM) tool.subtitleMm else tool.subtitleEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            TextButton(
                onClick = onBackClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("back_to_dashboard_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null,
                    tint = Gold300,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (appLanguage == AppLanguage.MM) {
                        stringResource(R.string.back_to_dashboard)
                    } else {
                        stringResource(R.string.tool_workspace_back_en)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = Gold300,
                )
            }
        }
    }
}
