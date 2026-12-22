package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ApkInstallLaunchResult
import com.example.data.AppUpdateManager
import com.example.model.AppLanguage
import com.example.model.AppUpdateUiState
import com.example.model.ComicAspectMode
import com.example.model.DashboardTab
import com.example.model.DashboardTool
import com.example.model.DubbingLanguage
import com.example.model.EmotionRealityPreset
import com.example.model.ExternalWebAiTarget
import com.example.model.InputMode
import com.example.model.ProjectDraft
import com.example.model.RecapUiState
import com.example.ui.components.AccountTab
import com.example.ui.components.AppUpdateModalDialog
import com.example.ui.components.BatchAutoQueueScreen
import com.example.ui.components.DashboardHomeSection
import com.example.ui.components.EpisodeSplitterScreen
import com.example.ui.components.ManualAiStudioScreen
import com.example.ui.components.ProcessingSection
import com.example.ui.components.ResultSection
import com.example.ui.components.ThumbnailMakerScreen
import com.example.ui.components.UploadSection
import com.example.ui.components.VideoSearchScreen
import com.example.ui.components.ExportCompleteScreen
import com.example.ui.components.VideoTimelineEditorScreen
import com.example.ui.components.ViralPreCheckScreen
import com.example.ui.components.VoiceBatchStudioScreen
import com.example.model.formatVoiceCueRange
import androidx.compose.ui.res.stringResource
import com.example.R
import java.io.File

@Composable
internal fun DashboardHomeHost(
    viewModel: MiniRecapViewModel,
    appLanguage: AppLanguage,
    savedDrafts: List<ProjectDraft>,
) {
    val apiKeyState by viewModel.apiKeyState.collectAsStateWithLifecycle()

    DashboardHomeSection(
        appLanguage = appLanguage,
        onToolSelected = viewModel::openTool,
        apiKeyState = apiKeyState,
        onOpenApiKeySettings = { viewModel.selectTab(DashboardTab.ACCOUNT) },
        onOpenTimelineEditor = viewModel::openTimelineEditor,
        onOpenThumbnailMaker = { viewModel.openThumbnailMaker() },
        onOpenEpisodeSplitter = viewModel::openEpisodeSplitter,
        onOpenViralPreCheck = viewModel::openViralPreCheck,
        onOpenBatchAutoQueue = viewModel::openBatchAutoQueue,
        onOpenVideoSearch = viewModel::openVideoSearch,
        onOpenAiPeakCut = viewModel::openAiPeakCutFlow,
        onOpenTextToVoice = viewModel::openTextToVoiceQuickTool,
        onOpenManualAi = { viewModel.openManualGeminiTranslate(allowStandaloneIfEmpty = true) },
        onOpenComicPdfRecap = viewModel::openComicPdfQuickTool,
        savedDrafts = savedDrafts,
        onResumeDraft = viewModel::resumeProjectDraft,
        onOpenProjectsTab = { viewModel.selectTab(DashboardTab.PROJECTS) },
    )
}

@Composable
internal fun UploadSectionHost(
    viewModel: MiniRecapViewModel,
) {
    val inputMode by viewModel.inputMode.collectAsStateWithLifecycle()
    val selectedVideo by viewModel.selectedVideo.collectAsStateWithLifecycle()
    val videoUrl by viewModel.videoUrl.collectAsStateWithLifecycle()
    val textInput by viewModel.textInput.collectAsStateWithLifecycle()
    val isInspectingVideo by viewModel.isInspectingVideo.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val targetLanguage by viewModel.targetLanguage.collectAsStateWithLifecycle()
    val chunkWindowMinutes by viewModel.chunkWindowMinutes.collectAsStateWithLifecycle()
    val urlInspectionState by viewModel.urlInspectionState.collectAsStateWithLifecycle()
    val importedSrt by viewModel.importedSrt.collectAsStateWithLifecycle()
    val viralScriptConfig by viewModel.viralScriptConfig.collectAsStateWithLifecycle()
    val turboConfig by viewModel.turboConfig.collectAsStateWithLifecycle()
    val neuralVoiceConfig by viewModel.neuralVoiceConfig.collectAsStateWithLifecycle()
    val naraDownloadStates by viewModel.naraDownloadStates.collectAsStateWithLifecycle()
    val selectedVoice by viewModel.selectedVoice.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
    val ttsSpeechRate by viewModel.ttsSpeechRate.collectAsStateWithLifecycle()
    val autoVoiceAfterRecap by viewModel.autoVoiceAfterRecap.collectAsStateWithLifecycle()
    val voiceVarietyCastEnabled by viewModel.voiceVarietyCastEnabled.collectAsStateWithLifecycle()
    val manualGeminiState by viewModel.manualGeminiState.collectAsStateWithLifecycle()
    val channelPresets by viewModel.channelPresets.collectAsStateWithLifecycle()
    val activeChannelPresetId by viewModel.activeChannelPresetId.collectAsStateWithLifecycle()
    val activeTool by viewModel.activeTool.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val zeroKeyPipelineState by viewModel.zeroKeyPipelineState.collectAsStateWithLifecycle()
    val comicPdfState by viewModel.comicPdfState.collectAsStateWithLifecycle()
    val urlDirectDownloadState by viewModel.urlDirectDownloadState.collectAsStateWithLifecycle()
    val cameFromEpisodeSplitter by viewModel.cameFromEpisodeSplitter.collectAsStateWithLifecycle()
    val episodeSplitterState by viewModel.episodeSplitterState.collectAsStateWithLifecycle()
    val copyrightShieldConfig by viewModel.copyrightShieldConfig.collectAsStateWithLifecycle()
    val dubbingWizardState by viewModel.dubbingWizardState.collectAsStateWithLifecycle()

    val activeSplitterPartLabel = if (cameFromEpisodeSplitter && episodeSplitterState.parts.isNotEmpty()) {
        val selectedPart = episodeSplitterState.parts.firstOrNull { it.partNumber in episodeSplitterState.selectedPartNumbers }
        if (selectedPart != null) {
            val range = formatVoiceCueRange(selectedPart.startMs, selectedPart.endMs).split("–")
            stringResource(
                R.string.upload_active_splitter_part_label,
                selectedPart.partNumber,
                episodeSplitterState.parts.size,
                range.getOrElse(0) { "00:00" },
                range.getOrElse(1) { "00:00" },
            )
        } else null
    } else null

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.onVideoPicked(uri)
            }
        },
    )

    val importSrtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.importSrtFromUri(uri)
            }
        },
    )

    val comicImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 24),
        onResult = { uris ->
            if (uris.isNotEmpty()) {
                viewModel.onComicImagesPicked(uris)
            }
        },
    )

    val comicPdfDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.onPdfDocumentPicked(uri)
            }
        },
    )

    if (activeTool == DashboardTool.DUBBING && inputMode != InputMode.TEXT) {
        com.example.ui.components.DubbingWizardSection(
            wizardState = dubbingWizardState,
            inputMode = inputMode,
            selectedVideo = selectedVideo,
            videoUrl = videoUrl,
            isInspectingVideo = isInspectingVideo,
            isProcessing = uiState is RecapUiState.Processing,
            errorMessage = (uiState as? RecapUiState.Error)?.message,
            urlInspectionState = urlInspectionState,
            targetLanguage = targetLanguage,
            neuralVoiceConfig = neuralVoiceConfig,
            selectedVoiceProfile = selectedVoice,
            voiceVarietyCastEnabled = voiceVarietyCastEnabled,
            ttsState = ttsState,
            onStepChange = viewModel::setDubbingWizardStep,
            onBackHome = viewModel::closeToolWorkspace,
            onTitleChange = viewModel::updateDubbingWizardTitle,
            onActionModeChange = viewModel::selectDubbingActionMode,
            onPickVideoClick = {
                videoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                )
            },
            onClearVideoClick = viewModel::clearSelectedVideo,
            onToggleLinkSection = viewModel::toggleDubbingLinkSection,
            onUrlChange = viewModel::updateVideoUrl,
            onInspectUrlClick = viewModel::inspectVideoUrl,
            onSelectTargetLanguage = viewModel::selectTargetLanguage,
            onSelectNeuralEngine = viewModel::selectNeuralVoiceEngine,
            onSelectVoiceProfile = viewModel::selectVoice,
            onPreviewVoiceSample = viewModel::previewVoiceSample,
            onStopVoicePreview = viewModel::stopVoicePreview,
            onSelectAspectRatio = viewModel::selectDubbingAspectRatio,
            onToggleOneClickBypass = viewModel::toggleDubbingOneClickBypass,
            onToggleFreezeFrame = viewModel::toggleDubbingFreezeFrame,
            onSelectFreezeFrameCount = viewModel::selectDubbingFreezeFrameCount,
            onToggleVoiceVarietyCast = viewModel::toggleVoiceVarietyCast,
            onToggleUseOwnAiApp = viewModel::toggleDubbingUseOwnAiApp,
            onOpenDirectTextToVoice = viewModel::openTextToVoiceQuickTool,
            onSubmitDubbing = viewModel::submitDubbingWizard,
        )
    } else {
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
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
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
        viralScriptConfig = viralScriptConfig,
        onSelectNarrativeTone = viewModel::selectViralNarrativeTone,
        onToggleOpeningHookBoost = viewModel::toggleViralHookBoost,
        onToggleCliffhangerOutro = viewModel::toggleViralOutroBoost,
        onCharacterBibleChange = viewModel::updateCharacterBibleNotes,
        turboConfig = turboConfig,
        onSelectSpeedPreset = viewModel::selectSpeedPreset,
        onToggleVadSilenceSkip = viewModel::toggleVadSilenceSkip,
        onToggleFastKeyframeCut = viewModel::toggleFastKeyframeCut,
        onToggleParallelNeuralTts = viewModel::toggleParallelNeuralTts,
        neuralVoiceConfig = neuralVoiceConfig,
        selectedVoiceProfile = selectedVoice,
        ttsState = ttsState,
        ttsSpeechRate = ttsSpeechRate,
        onSelectVoiceProfile = viewModel::selectVoice,
        onSelectNeuralEngine = viewModel::selectNeuralVoiceEngine,
        onSelectEdgeVoice = viewModel::selectEdgeNeuralVoice,
        onSelectGeminiTtsModel = viewModel::selectGeminiTtsModel,
        onSelectGeminiVoice = viewModel::selectGeminiNeuralVoice,
        onSelectAzureVoice = viewModel::selectAzureNeuralVoice,
        onSelectElevenLabsVoice = viewModel::selectElevenLabsVoice,
        onSelectFishReferenceId = viewModel::selectFishReferenceId,
        onSelectOpenAiVoice = viewModel::selectOpenAiTtsVoice,
        onTtsSpeechRateChange = viewModel::updateTtsSpeechRate,
        onPreviewVoiceSample = viewModel::previewVoiceSample,
        onStopVoicePreview = viewModel::stopVoicePreview,
        onOpenVoiceSettings = { viewModel.selectTab(DashboardTab.ACCOUNT) },
        naraDownloadStates = naraDownloadStates,
        onSelectNaraVoice = viewModel::selectNaraVoice,
        onDownloadNaraVoice = viewModel::downloadNaraVoiceModel,
        onCancelNaraDownload = viewModel::cancelNaraDownload,
        autoVoiceAfterRecap = autoVoiceAfterRecap,
        onToggleAutoVoiceAfterRecap = viewModel::toggleAutoVoiceAfterRecap,
        voiceVarietyCastEnabled = voiceVarietyCastEnabled,
        onToggleVoiceVarietyCast = viewModel::toggleVoiceVarietyCast,
        manualGeminiState = manualGeminiState,
        onOpenManualGeminiClick = { viewModel.openManualGeminiTranslate(initialTarget = ExternalWebAiTarget.GEMINI) },
        onOpenChatGptManualClick = { viewModel.openManualGeminiTranslate(initialTarget = ExternalWebAiTarget.CHATGPT) },
        onSelectManualPromptPreset = viewModel::selectManualPromptPreset,
        onSelectManualWebAiTarget = viewModel::selectManualWebAiTarget,
        onManualGeminiCopyMarked = viewModel::markManualGeminiCopied,
        onManualGeminiPastedChange = viewModel::updateManualGeminiPastedResponse,
        onManualGeminiContinueClick = viewModel::applyManualGeminiTranslationAndContinue,
        onManualGeminiAutoTimedContinueClick = viewModel::applyManualGeminiAutoTimedAndContinue,
        onManualGeminiStopClick = viewModel::stopManualGeminiWorkflow,
        onToggleManualChunkMode = viewModel::toggleManualChunkMode,
        onSelectManualChunkIndex = viewModel::selectManualChunkIndex,
        onToggleManualSpeakerContext = viewModel::toggleManualSpeakerContext,
        channelPresets = channelPresets,
        activeChannelPresetId = activeChannelPresetId,
        onApplyChannelPreset = viewModel::applyChannelPreset,
        onSaveChannelPreset = { name -> viewModel.saveCurrentChannelPreset(name) },
        activeTool = activeTool ?: DashboardTool.RECAP,
        appLanguage = appLanguage,
        zeroKeyPipelineState = zeroKeyPipelineState,
        onToggleZeroKeyClimaxIntro = viewModel::toggleZeroKeyAutoClimaxIntro,
        onToggleZeroKeyAutoExport = viewModel::toggleZeroKeyAutoExportMp4,
        onToggleZeroKeyKenBurns = viewModel::toggleZeroKeyKenBurnsZoom,
        onToggleZeroKeyAutoHardsub = viewModel::toggleZeroKeyAutoHardsub,
        onStartZeroKeyFullAuto = { viewModel.startZeroKeyFullAutoPipeline() },
        onCancelZeroKeyFullAuto = viewModel::cancelZeroKeyFullAutoPipeline,
        onOpenZeroKeyTimeline = viewModel::openTimelineEditor,
        onSaveZeroKeyMp4ToGallery = viewModel::saveMuxedVideoToGallery,
        onDiscardZeroKeyCheckpoint = viewModel::discardResumableCheckpoint,
        comicPdfState = comicPdfState,
        onPickComicImagesClick = {
            comicImagePickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onPickPdfFileClick = {
            comicPdfDocumentLauncher.launch(arrayOf("application/pdf"))
        },
        onComicAspectChange = viewModel::updateComicAspectMode,
        onComicSecondsPerPanelChange = viewModel::updateComicSecondsPerPanel,
        onComicNotesChange = viewModel::updateComicExtraNotes,
        onBuildComicVideoClick = { viewModel.buildVideoFromComicOrPdf() },
        onClearComicPdfClick = viewModel::clearComicPdfSession,
        urlDirectDownloadState = urlDirectDownloadState,
        onDownloadUrlVideoToGallery = viewModel::downloadCurrentUrlVideoToGallery,
        onDirectTextToVoiceClick = viewModel::generateDirectTextToVoice,
        activeSplitterPartLabel = activeSplitterPartLabel,
        copyrightShieldEnabled = copyrightShieldConfig.enabled,
        onToggleCopyrightShield = { enabled ->
            viewModel.updateCopyrightShield { it.copy(enabled = enabled) }
        },
    )
    }

    ProcessingSection(
        uiState = uiState,
        onStopProcessing = viewModel::stopRecapProcessing,
    )
}

@Composable
internal fun ResultSectionHost(
    viewModel: MiniRecapViewModel,
    watchlistCount: Int,
    onCopyScript: (String) -> Unit,
    onOpenWatchlist: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedVideo by viewModel.selectedVideo.collectAsStateWithLifecycle()
    val selectedVoice by viewModel.selectedVoice.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
    val showSrtPreview by viewModel.showSrtPreview.collectAsStateWithLifecycle()
    val isCurrentResultSaved by viewModel.isCurrentResultSaved.collectAsStateWithLifecycle()
    val syncConfig by viewModel.syncConfig.collectAsStateWithLifecycle()
    val syncReport by viewModel.syncReport.collectAsStateWithLifecycle()
    val muxExportState by viewModel.muxExportState.collectAsStateWithLifecycle()
    val muxSaveState by viewModel.muxSaveState.collectAsStateWithLifecycle()
    val syncedVoiceWavPath by viewModel.syncedVoiceWavPath.collectAsStateWithLifecycle()
    val playheadMs by viewModel.playheadMs.collectAsStateWithLifecycle()
    val isTimelinePlaying by viewModel.isTimelinePlaying.collectAsStateWithLifecycle()
    val activeSyncedCue by viewModel.activeSyncedCue.collectAsStateWithLifecycle()
    val disclaimerConfig by viewModel.disclaimerConfig.collectAsStateWithLifecycle()
    val apiKeyState by viewModel.apiKeyState.collectAsStateWithLifecycle()
    val segmentSourceDraft by viewModel.segmentSourceDraft.collectAsStateWithLifecycle()
    val segmentTargetCount by viewModel.segmentTargetCount.collectAsStateWithLifecycle()
    val contentSegments by viewModel.contentSegments.collectAsStateWithLifecycle()
    val ttsSpeechRate by viewModel.ttsSpeechRate.collectAsStateWithLifecycle()
    val ttsPitch by viewModel.ttsPitch.collectAsStateWithLifecycle()
    val audioOutputState by viewModel.audioOutputState.collectAsStateWithLifecycle()
    val isGeneratedAudioPlaying by viewModel.isGeneratedAudioPlaying.collectAsStateWithLifecycle()
    val geminiPrompt by viewModel.geminiPrompt.collectAsStateWithLifecycle()
    val geminiStyle by viewModel.geminiStyle.collectAsStateWithLifecycle()
    val geminiIncludeContext by viewModel.geminiIncludeContext.collectAsStateWithLifecycle()
    val geminiTextState by viewModel.geminiTextState.collectAsStateWithLifecycle()
    val editableCues by viewModel.editableCues.collectAsStateWithLifecycle()
    val isInlineEditMode by viewModel.isInlineEditMode.collectAsStateWithLifecycle()
    val hasScriptEdits by viewModel.hasScriptEdits.collectAsStateWithLifecycle()
    val rewritingCueIndex by viewModel.rewritingCueIndex.collectAsStateWithLifecycle()
    val selectedSocialPlatform by viewModel.selectedSocialPlatform.collectAsStateWithLifecycle()
    val socialKitState by viewModel.socialKitState.collectAsStateWithLifecycle()
    val viralScriptConfig by viewModel.viralScriptConfig.collectAsStateWithLifecycle()
    val viralScriptState by viewModel.viralScriptState.collectAsStateWithLifecycle()
    val isRewritingFullScript by viewModel.isRewritingFullScript.collectAsStateWithLifecycle()
    val neuralVoiceConfig by viewModel.neuralVoiceConfig.collectAsStateWithLifecycle()
    val naraDownloadStates by viewModel.naraDownloadStates.collectAsStateWithLifecycle()
    val smartFairUseConfig by viewModel.smartFairUseConfig.collectAsStateWithLifecycle()
    val smartFairUseReport by viewModel.smartFairUseReport.collectAsStateWithLifecycle()
    val autoHighlightConfig by viewModel.autoHighlightConfig.collectAsStateWithLifecycle()
    val autoHighlightState by viewModel.autoHighlightState.collectAsStateWithLifecycle()
    val voiceVarietyCastEnabled by viewModel.voiceVarietyCastEnabled.collectAsStateWithLifecycle()
    val zeroKeyPipelineState by viewModel.zeroKeyPipelineState.collectAsStateWithLifecycle()
    val timelineEditorState by viewModel.timelineEditorState.collectAsStateWithLifecycle()
    val dollarSafeConfig by viewModel.dollarSafeConfig.collectAsStateWithLifecycle()
    val dollarSafeReport by viewModel.dollarSafeReport.collectAsStateWithLifecycle()
    val selectedDubLanguages by viewModel.selectedDubLanguages.collectAsStateWithLifecycle()
    val useDubCulturalSlang by viewModel.useDubCulturalSlang.collectAsStateWithLifecycle()
    val multiLangDubbingState by viewModel.multiLangDubbingState.collectAsStateWithLifecycle()
    val copyrightShieldConfig by viewModel.copyrightShieldConfig.collectAsStateWithLifecycle()
    val isExtractingSfxPreview by viewModel.isExtractingSfxPreview.collectAsStateWithLifecycle()
    val isPlayingSfxPreview by viewModel.isPlayingSfxPreview.collectAsStateWithLifecycle()
    val cameFromEpisodeSplitter by viewModel.cameFromEpisodeSplitter.collectAsStateWithLifecycle()
    val episodeSplitterState by viewModel.episodeSplitterState.collectAsStateWithLifecycle()

    val createSrtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/x-subrip"),
        onResult = { uri ->
            if (uri != null) {
                viewModel.saveSrtToUri(uri)
            }
        },
    )

    val createMp4Launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("video/mp4"),
        onResult = { uri ->
            if (uri != null) {
                viewModel.saveMuxedVideoToUri(uri)
            }
        },
    )

    val createAudioWavLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/wav"),
        onResult = { uri ->
            if (uri != null) {
                viewModel.saveGeneratedAudioWavToUri(uri)
            }
        },
    )

    val createAudioMp3Launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/mpeg"),
        onResult = { uri ->
            if (uri != null) {
                viewModel.saveGeneratedAudioMp3ToUri(uri)
            }
        },
    )

    val pickBgmAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.importBgmAudioFromUri(uri)
            }
        },
    )

    var pendingDubSaveLang by rememberSaveable { mutableStateOf(DubbingLanguage.BURMESE) }
    val createDubWavLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/wav"),
        onResult = { uri ->
            if (uri != null) {
                viewModel.saveDubbedAudioWavToUri(pendingDubSaveLang, uri)
            }
        },
    )
    val createDubSrtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/x-subrip"),
        onResult = { uri ->
            if (uri != null) {
                viewModel.saveDubbedSrtToUri(pendingDubSaveLang, uri)
            }
        },
    )

    ResultSection(
        result = (uiState as? RecapUiState.Success)?.result,
        selectedVideo = selectedVideo,
        selectedVoice = selectedVoice,
        ttsState = ttsState,
        showSrtPreview = showSrtPreview,
        isSavedToWatchlist = isCurrentResultSaved,
        watchlistCount = watchlistCount,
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
        onCopyScript = onCopyScript,
        onDownloadSrt = {
            createSrtLauncher.launch("mini_recap_subtitles.srt")
        },
        onSaveToWatchlist = viewModel::saveCurrentToWatchlist,
        onOpenWatchlist = onOpenWatchlist,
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
        isGeneratedAudioPlaying = isGeneratedAudioPlaying,
        onTtsSpeechRateChange = viewModel::updateTtsSpeechRate,
        onTtsPitchChange = viewModel::updateTtsPitch,
        onGenerateAudioWav = { viewModel.generateAudioOutputWav() },
        onTogglePlayGeneratedAudio = viewModel::togglePlayGeneratedAudio,
        onSaveGeneratedAudioWav = {
            createAudioWavLauncher.launch("mini_recap_voice.wav")
        },
        onSaveGeneratedAudioMp3 = {
            createAudioMp3Launcher.launch("mini_recap_voice.mp3")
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
        onUseCreatorSampleBgm = viewModel::useCreatorSampleAsBgmAudio,
        viralScriptConfig = viralScriptConfig,
        viralScriptState = viralScriptState,
        isRewritingFullScript = isRewritingFullScript,
        onSelectViralTone = viewModel::selectViralNarrativeTone,
        onAnalyzeViralHooks = viewModel::analyzeViralHooksAndScript,
        onRewriteFullScriptWithTone = viewModel::rewriteFullScriptWithTone,
        onApplyOpeningHook = viewModel::applyOpeningHookToScript,
        onAppendCliffhangerOutro = viewModel::appendCliffhangerOutroToScript,
        neuralVoiceConfig = neuralVoiceConfig,
        onSelectNeuralEngine = viewModel::selectNeuralVoiceEngine,
        onSelectEdgeVoice = viewModel::selectEdgeNeuralVoice,
        onSelectStrictEdgeVoice = viewModel::selectStrictEdgeVoice,
        onToggleStrictEdgeListen = viewModel::toggleStrictEdgeListen,
        onSelectGeminiVoice = viewModel::selectGeminiNeuralVoice,
        onSelectAzureVoice = viewModel::selectAzureNeuralVoice,
        onSelectElevenLabsVoice = viewModel::selectElevenLabsVoice,
        onSelectFishReferenceId = viewModel::selectFishReferenceId,
        onSelectOpenAiVoice = viewModel::selectOpenAiTtsVoice,
        onPreviewVoiceSample = { viewModel.previewVoiceSample() },
        onSelectPresetAndPreview = { preset -> viewModel.selectAndPreviewVoicePreset(preset) },
        onToggleVoiceCompressor = viewModel::toggleAutoLoudnessCompressor,
        onVoiceCompressorStrengthChange = viewModel::updateCompressorStrength,
        onToggleVoiceDeEsser = viewModel::toggleSoftDeEsser,
        onVoiceDeEsserStrengthChange = viewModel::updateDeEsserStrength,
        onToggleVoiceReality = viewModel::toggleVoiceReality,
        onBreathingRealismChange = viewModel::updateBreathingRealism,
        onEmotionExpressivenessChange = viewModel::updateEmotionExpressiveness,
        onSelectEmotionPreset = viewModel::selectEmotionPreset,
        naraDownloadStates = naraDownloadStates,
        onSelectNaraVoice = viewModel::selectNaraVoice,
        onDownloadNaraVoice = viewModel::downloadNaraVoiceModel,
        onCancelNaraDownload = viewModel::cancelNaraDownload,
        voiceVarietyCastEnabled = voiceVarietyCastEnabled,
        onToggleVoiceVarietyCast = viewModel::toggleVoiceVarietyCast,
        smartFairUseConfig = smartFairUseConfig,
        smartFairUseReport = smartFairUseReport,
        onSelectFairUsePlatform = viewModel::selectFairUsePlatform,
        onUpdateFairUseWorkTitle = viewModel::updateFairUseWorkTitle,
        onUpdateFairUseCreator = viewModel::updateFairUseCreator,
        onAutoFixSmartFairUse = viewModel::applyOneTapSmartFairUseFix,
        onApplySmartDisclaimer = viewModel::applySmartDisclaimerToVideo,
        autoHighlightConfig = autoHighlightConfig,
        autoHighlightState = autoHighlightState,
        onSelectHighlightClipLength = viewModel::selectHighlightClipLength,
        onScanHighlights = viewModel::scanHighlightsAndClimaxes,
        onToggleHighlightSelection = viewModel::toggleHighlightSelection,
        onJumpToHighlight = viewModel::jumpToHighlightMoment,
        onSendHighlightsToTimeline = viewModel::openSelectedHighlightsInTimelineEditor,
        onToggleBackgroundBoost = viewModel::toggleBackgroundBoost,
        onBackgroundBoostGainChange = viewModel::updateBackgroundBoostGain,
        onEnvelopeFadeMsChange = viewModel::updateEnvelopeFadeMs,
        onOriginalPitchShiftChange = viewModel::updateOriginalPitchShift,
        onToggleOriginalAntiFingerprintEq = viewModel::toggleOriginalAntiFingerprintEq,
        onCancelMuxExport = viewModel::cancelActiveBackgroundExport,
        activeClimaxIntroPlan = zeroKeyPipelineState.activeClimaxIntro,
        onToggleAutoClimaxIntro = viewModel::applyAutoClimaxIntroToCurrentProject,
        subtitleStyle = timelineEditorState.subtitleStyle,
        onApplyQuickKaraokePreset = viewModel::applyQuickKaraokePreset,
        onToggleBurnKaraokeInMp4 = viewModel::toggleBurnKaraokeInMuxExport,
        onSelectClonedVoice = { entry ->
            viewModel.selectClonedVoiceForRecap(entry, speakSample = true)
        },
        dollarSafeConfig = dollarSafeConfig,
        dollarSafeReport = dollarSafeReport,
        onToggleDollarSafe = viewModel::toggleDollarSafeEnabled,
        onToggleDollarSafeBeep = viewModel::toggleDollarSafeBeep,
        onToggleDollarSafeSubs = viewModel::toggleDollarSafeSubtitleMask,
        onToggleDollarSafeBlood = viewModel::toggleDollarSafeBloodFilter,
        onDollarSafeBloodStrengthChange = viewModel::updateDollarSafeBloodStrength,
        onScanDollarSafe = viewModel::scanScriptForDollarSafe,
        onApplyDollarSafeToScript = viewModel::applyDollarSafeToScript,
        selectedDubLanguages = selectedDubLanguages,
        useDubCulturalSlang = useDubCulturalSlang,
        multiLangDubbingState = multiLangDubbingState,
        onToggleDubLanguage = viewModel::toggleDubbingLanguage,
        onToggleDubCulturalSlang = viewModel::toggleDubbingCulturalSlang,
        onGenerateMultiLangDubs = viewModel::generateMultiLanguageDubs,
        onTogglePlayDub = viewModel::togglePlayDubbedAudio,
        onSaveDubWav = { lang ->
            pendingDubSaveLang = lang
            createDubWavLauncher.launch("mini_recap_dub_${lang.code}.wav")
        },
        onSaveDubSrt = { lang ->
            pendingDubSaveLang = lang
            createDubSrtLauncher.launch("mini_recap_dub_${lang.code}.srt")
        },
        onMuxDubMp4 = viewModel::muxDubbedVideoMp4,
        copyrightShieldConfig = copyrightShieldConfig,
        isExtractingSfxPreview = isExtractingSfxPreview,
        isPlayingSfxPreview = isPlayingSfxPreview,
        onToggleVocalRemover = viewModel::toggleVocalRemover,
        onVocalRemoverStrengthChange = viewModel::updateVocalRemoverStrength,
        onTogglePreviewSfxStem = viewModel::togglePreviewMovieSfxStem,
        onToggleCinemaParallax = viewModel::toggleCinemaParallax,
        onCinemaParallaxStrengthChange = viewModel::updateCinemaParallaxStrength,
        onToggleSmooth60Fps = viewModel::toggleSmooth60Fps,
        onToggleAiSuperRes = viewModel::toggleAiSuperRes,
        onSuperResStrengthChange = viewModel::updateSuperResStrength,
        onDeblockStrengthChange = viewModel::updateDeblockDenoiseStrength,
        onSelectUpscaleTarget = viewModel::selectVideoUpscaleTarget,
        showReturnToSplitterButton = cameFromEpisodeSplitter && episodeSplitterState.parts.isNotEmpty(),
        onReturnToEpisodeSplitter = viewModel::returnToEpisodeSplitterFromResult,
        onOpenVoiceBatchStudio = viewModel::openVoiceBatchStudio,
    )
}

@Composable
internal fun AccountTabHost(
    viewModel: MiniRecapViewModel,
    selectedServer: String,
    appLanguage: AppLanguage,
    watchlistCount: Int,
) {
    val selectedVoice by viewModel.selectedVoice.collectAsStateWithLifecycle()
    val apiKeyState by viewModel.apiKeyState.collectAsStateWithLifecycle()
    val disclaimerConfig by viewModel.disclaimerConfig.collectAsStateWithLifecycle()
    val neuralVoiceConfig by viewModel.neuralVoiceConfig.collectAsStateWithLifecycle()
    val naraDownloadStates by viewModel.naraDownloadStates.collectAsStateWithLifecycle()
    val voiceCloneState by viewModel.voiceCloneState.collectAsStateWithLifecycle()
    val ttsState by viewModel.ttsState.collectAsStateWithLifecycle()
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()
    val channelPresets by viewModel.channelPresets.collectAsStateWithLifecycle()
    val activeChannelPresetId by viewModel.activeChannelPresetId.collectAsStateWithLifecycle()
    val isMicCloneRecording by viewModel.isMicCloneRecording.collectAsStateWithLifecycle()
    val micCloneElapsedSec by viewModel.micCloneElapsedSec.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var pendingCloneVoiceName by rememberSaveable { mutableStateOf("My Recap Voice") }
    var pendingMicVoiceName by rememberSaveable { mutableStateOf("My Recap Voice") }

    val pickCloneVoiceSampleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.cloneVoiceFromAudioUri(uri, pendingCloneVoiceName)
            }
        },
    )

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                viewModel.startMicCloneRecording(pendingMicVoiceName)
            } else {
                viewModel.notifyMicPermissionDenied()
            }
        },
    )

    AccountTab(
        selectedServer = selectedServer,
        appLanguage = appLanguage,
        selectedVoice = selectedVoice,
        watchlistCount = watchlistCount,
        apiKeyState = apiKeyState,
        disclaimerConfig = disclaimerConfig,
        onSelectServer = viewModel::selectServer,
        onSelectLanguage = viewModel::setLanguage,
        onSelectVoice = viewModel::selectVoice,
        onSelectGeminiModel = viewModel::selectGeminiModel,
        onSaveApiKey = viewModel::saveLocalApiKey,
        onClearApiKey = viewModel::clearLocalApiKey,
        onSaveGeminiKeySlot = viewModel::saveLocalGeminiKeyAtSlot,
        onClearGeminiKeySlot = viewModel::clearLocalGeminiKeyAtSlot,
        onSelectGeminiSlot = viewModel::selectActiveGeminiSlot,
        onResetGeminiLimits = viewModel::resetGeminiKeyLimits,
        onToggleGeminiQuotaSaver = viewModel::toggleGeminiQuotaSaver,
        onSaveCustomRelayUrl = viewModel::saveCustomGeminiRelayUrl,
        onToggleAutoRelayOnGeoBlock = viewModel::toggleAutoRelayOnGeoBlock,
        onTogglePreferRelayFirst = viewModel::togglePreferRelayFirst,
        onSaveLocalLlmEndpointUrl = viewModel::saveLocalLlmEndpointUrl,
        onSaveAssemblyKey = viewModel::saveLocalAssemblyKey,
        onClearAssemblyKey = viewModel::clearLocalAssemblyKey,
        onSaveAssemblyKeySlot = viewModel::saveLocalAssemblyKeyAtSlot,
        onClearAssemblyKeySlot = viewModel::clearLocalAssemblyKeyAtSlot,
        onSelectAssemblySlot = viewModel::selectActiveAssemblySlot,
        onResetAssemblyLimits = viewModel::resetAssemblyKeyLimits,
        onToggleDisclaimer = viewModel::toggleAutoDisclaimer,
        onUpdateDisclaimerText = viewModel::updateDisclaimerText,
        onResetDisclaimer = viewModel::resetDisclaimerToDefault,
        neuralVoiceConfig = neuralVoiceConfig,
        voiceCloneState = voiceCloneState,
        onSelectNeuralVoiceEngine = viewModel::selectNeuralVoiceEngine,
        onSaveAzureVoiceCredentials = viewModel::saveAzureVoiceCredentials,
        onClearAzureVoiceCredentials = viewModel::clearAzureVoiceCredentials,
        onSaveElevenLabsKey = viewModel::saveElevenLabsApiKey,
        onClearElevenLabsKey = viewModel::clearElevenLabsApiKey,
        onSelectElevenLabsModel = viewModel::selectElevenLabsModel,
        onSelectElevenLabsVoice = viewModel::selectElevenLabsVoice,
        onPickCloneAudioSample = { requestedName ->
            pendingCloneVoiceName = requestedName
            pickCloneVoiceSampleLauncher.launch(arrayOf("audio/*", "video/*"))
        },
        onRemoveClonedVoice = viewModel::removeClonedVoice,
        onSaveFishCredentials = viewModel::saveFishAudioCredentials,
        onClearFishCredentials = viewModel::clearFishAudioCredentials,
        onSaveOpenAiTtsKey = viewModel::saveOpenAiTtsKey,
        onClearOpenAiTtsKey = viewModel::clearOpenAiTtsKey,
        onUpdateOpenAiActingStyle = viewModel::updateOpenAiActingStyle,
        onToggleNeuralAutoFallback = viewModel::toggleNeuralAutoFallback,
        onSelectEdgeVoice = viewModel::selectEdgeNeuralVoice,
        onActivateEdgeThihaForRecaps = viewModel::activateEdgeFreeThihaForRecaps,
        onSelectGeminiTtsModel = viewModel::selectGeminiTtsModel,
        onSelectGeminiVoice = viewModel::selectGeminiNeuralVoice,
        onUpdateGeminiActingStyle = viewModel::updateGeminiVoiceActingStyle,
        isPreviewSpeaking = ttsState.isSpeaking,
        onPreviewVoice = { viewModel.previewVoiceSample() },
        onApplyCreatorStoryPreset = viewModel::applyCreatorStoryVoicePreset,
        onCloneCreatorSampleVoice = viewModel::cloneCreatorSampleVoice,
        onUseCreatorSampleAsBgm = viewModel::useCreatorSampleAsBgmAudio,
        onToggleVoiceCompressor = viewModel::toggleAutoLoudnessCompressor,
        onVoiceCompressorStrengthChange = viewModel::updateCompressorStrength,
        onToggleVoiceDeEsser = viewModel::toggleSoftDeEsser,
        onVoiceDeEsserStrengthChange = viewModel::updateDeEsserStrength,
        onToggleVoiceReality = viewModel::toggleVoiceReality,
        onBreathingRealismChange = viewModel::updateBreathingRealism,
        onEmotionExpressivenessChange = viewModel::updateEmotionExpressiveness,
        onSelectEmotionPreset = viewModel::selectEmotionPreset,
        onSelectPresetAndPreview = { preset -> viewModel.selectAndPreviewVoicePreset(preset) },
        naraDownloadStates = naraDownloadStates,
        onSelectNaraVoice = viewModel::selectNaraVoice,
        onDownloadNaraVoice = viewModel::downloadNaraVoiceModel,
        onDownloadAllNaraVoices = viewModel::downloadAllNaraVoiceModels,
        onDownloadNaraPair = viewModel::downloadNaraPairModels,
        onCancelNaraDownload = viewModel::cancelNaraDownload,
        onDeleteNaraVoice = viewModel::deleteNaraVoiceModel,
        isMicCloneRecording = isMicCloneRecording,
        micCloneElapsedSec = micCloneElapsedSec,
        onStartMicCloneRecord = { requestedName ->
            pendingMicVoiceName = requestedName
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                viewModel.startMicCloneRecording(requestedName)
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        },
        onStopMicCloneRecord = { requestedName ->
            viewModel.stopMicCloneRecordingAndClone(requestedName)
        },
        onCancelMicCloneRecord = viewModel::cancelMicCloneRecording,
        onSelectClonedVoiceForRecap = { entry ->
            viewModel.selectClonedVoiceForRecap(entry, speakSample = true)
        },
        appUpdateState = appUpdateState,
        isCheckingUpdate = appUpdateState is AppUpdateUiState.Checking,
        onCheckForUpdate = { viewModel.checkForAppUpdate(manual = true) },
        channelPresets = channelPresets,
        activeChannelPresetId = activeChannelPresetId,
        onApplyChannelPreset = viewModel::applyChannelPreset,
        onSaveChannelPreset = { name -> viewModel.saveCurrentChannelPreset(name) },
        onOverwriteChannelPreset = viewModel::overwriteChannelPresetWithCurrent,
        onDeleteChannelPreset = viewModel::deleteChannelPreset,
    )
}

@Composable
internal fun AppUpdateOverlayHost(
    viewModel: MiniRecapViewModel,
) {
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var autoLaunchedApkPath by remember { mutableStateOf<String?>(null) }

    val triggerApkInstall: (String) -> Unit = { apkPath ->
        when (val result = AppUpdateManager.launchApkInstaller(context, File(apkPath))) {
            ApkInstallLaunchResult.LaunchedInstaller -> Unit
            ApkInstallLaunchResult.NeedsUnknownSourcesPermission -> {
                viewModel.notifyUnknownSourcesPermissionNeeded()
            }
            is ApkInstallLaunchResult.Failed -> {
                viewModel.notifyApkInstallError(result.message)
            }
        }
    }

    LaunchedEffect(appUpdateState) {
        val ready = appUpdateState as? AppUpdateUiState.ReadyToInstall
        if (ready == null) {
            autoLaunchedApkPath = null
        } else if (autoLaunchedApkPath != ready.apkFilePath) {
            autoLaunchedApkPath = ready.apkFilePath
            triggerApkInstall(ready.apkFilePath)
        }
    }

    AppUpdateModalDialog(
        state = appUpdateState,
        onStartUpdate = viewModel::startAppUpdateDownload,
        onInstallDownloadedApk = { apkPath -> triggerApkInstall(apkPath) },
        onDismiss = viewModel::dismissAppUpdateDialog,
    )
}

@Composable
internal fun FullScreenOverlaysHost(
    viewModel: MiniRecapViewModel,
) {
    val timelineEditorState by viewModel.timelineEditorState.collectAsStateWithLifecycle()
    val thumbnailMakerState by viewModel.thumbnailMakerState.collectAsStateWithLifecycle()
    val episodeSplitterState by viewModel.episodeSplitterState.collectAsStateWithLifecycle()
    val viralPreCheckState by viewModel.viralPreCheckState.collectAsStateWithLifecycle()
    val smartFairUseReport by viewModel.smartFairUseReport.collectAsStateWithLifecycle()
    val batchQueueState by viewModel.batchQueueState.collectAsStateWithLifecycle()
    val backgroundExportState by viewModel.backgroundExportState.collectAsStateWithLifecycle()
    val videoSearchState by viewModel.videoSearchState.collectAsStateWithLifecycle()
    val manualGeminiState by viewModel.manualGeminiState.collectAsStateWithLifecycle()
    val voiceBatchStudioState by viewModel.voiceBatchStudioState.collectAsStateWithLifecycle()
    val inputMode by viewModel.inputMode.collectAsStateWithLifecycle()
    val videoUrl by viewModel.videoUrl.collectAsStateWithLifecycle()

    val createTimelineMp4Launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("video/mp4"),
        onResult = { uri ->
            if (uri != null) {
                viewModel.saveExportedTimelineToUri(uri)
            }
        },
    )

    val watermarkLogoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.importWatermarkLogoFromUri(uri)
            }
        },
    )

    val pickBgmAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.importBgmAudioFromUri(uri)
            }
        },
    )

    val thumbnailPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.selectThumbnailCustomImageUri(uri)
            }
        },
    )

    val createThumbnailPngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png"),
        onResult = { uri ->
            if (uri != null) {
                viewModel.saveThumbnailToUri(uri)
            }
        },
    )

    val splitterVideoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                viewModel.onVideoPickedForSplitter(uri)
            }
        },
    )

    val createSplitterMp4Launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("video/mp4"),
        onResult = { uri ->
            if (uri != null) {
                viewModel.saveExportedSplitMp4ToUri(uri)
            }
        },
    )

    val selectedVideo by viewModel.selectedVideo.collectAsStateWithLifecycle()
    val autoHardsubScanState by viewModel.autoHardsubScanState.collectAsStateWithLifecycle()

    val exportedPathForComplete = timelineEditorState.exportedFilePath
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    if (timelineEditorState.isOpen) {
        if (timelineEditorState.showExportCompleteScreen && (timelineEditorState.isExporting || !exportedPathForComplete.isNullOrBlank())) {
            val exportSize = com.example.data.CanvasLayoutMath.computeExportDimensions(
                canvasRatio = timelineEditorState.canvasRatio,
                sourceWidth = timelineEditorState.sourceWidthPx,
                sourceHeight = timelineEditorState.sourceHeightPx,
                targetLongEdgePx = timelineEditorState.exportResolutionPreset.longEdgePx,
            )
            ExportCompleteScreen(
                sourceTitle = timelineEditorState.sourceTitle,
                exportedFilePath = exportedPathForComplete.orEmpty(),
                keepOriginalFilesConfirmed = timelineEditorState.keepOriginalFilesConfirmed,
                saveState = timelineEditorState.saveState,
                isExporting = timelineEditorState.isExporting,
                exportProgress = timelineEditorState.exportProgress,
                resolutionLabel = "${exportSize.width}×${exportSize.height}",
                durationLabel = com.example.data.SrtFormatter.formatDurationReadable(timelineEditorState.totalDurationMs),
                durationAudit = timelineEditorState.exportDurationAudit,
                clipCount = timelineEditorState.clips.size,
                freezeClipCount = timelineEditorState.clips.count { it.isFreezeFrame },
                strictSyncRetryUsed = timelineEditorState.lastExportUsedStrictSync,
                onRetryExport = viewModel::retryExportWithExactSync,
                onCopyErrorDetails = viewModel::notifyExportDetailsCopied,
                onCancelExport = viewModel::cancelActiveBackgroundExport,
                onBackToEditor = viewModel::dismissExportCompleteScreen,
                onKeepOriginalFiles = viewModel::confirmKeepOriginalFiles,
                onSaveToGallery = viewModel::saveExportedTimelineToGallery,
                onSaveToFiles = {
                    createTimelineMp4Launcher.launch("mini_recap_timeline_edited.mp4")
                },
                onGoHome = viewModel::returnHomeFromExportComplete,
            )
        } else {
            VideoTimelineEditorScreen(
                state = timelineEditorState,
                videoThumbnail = selectedVideo?.thumbnail,
                onClose = viewModel::closeTimelineEditor,
                onSelectToolPanel = viewModel::selectTimelineToolPanel,
                onSelectClip = viewModel::selectTimelineClip,
                onPlayheadChange = viewModel::updateTimelineEditorPlayhead,
                onTogglePlay = viewModel::setTimelineEditorPlaying,
                onSplitAtPlayhead = viewModel::splitTimelineClipAtPlayhead,
                onDeleteSelectedClip = viewModel::deleteSelectedTimelineClip,
                onFreezeFrameAtPlayhead = { viewModel.freezeFrameAtPlayhead() },
                onApplyAiHook = viewModel::applyAiHookInTimelineEditor,
                onRemoveAiHook = viewModel::removeAiHookFromTimelineEditor,
                onTranslateSubtitlesToEnglish = viewModel::translateTimelineCuesToEnglish,
                onUpdateSubtitleCueText = viewModel::updateTimelineCueText,
                onSelectedClipSpeedChange = viewModel::setSelectedClipSpeed,
                onUpdateSubtitleStyle = viewModel::updateSubtitleStyle,
                onDragSubtitle = viewModel::dragSubtitlePosition,
                onSelectCanvasRatio = viewModel::updateCanvasRatio,
                onSelectScaleMode = viewModel::updateScaleMode,
                onSelectBackgroundStyle = viewModel::updateBackgroundStyle,
                onSelectCanvasBgColor = viewModel::updateCanvasBackground,
                onResolvedSourceDimensions = viewModel::updateResolvedSourceDimensions,
                onApplyCropPreset = viewModel::applyCropPreset,
                onAdjustCropBounds = viewModel::adjustCropBounds,
                onResetCrop = viewModel::resetCrop,
                onExportVideo = viewModel::exportTimelineVideo,
                onSelectExportResolution = viewModel::selectTimelineExportResolution,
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
                autoHardsubScanState = autoHardsubScanState,
                onAutoDetectHardsubMask = viewModel::scanAndApplyAutoHardsubMask,
                onUpdateBgm = viewModel::updateBgmConfig,
                onPickBgmFile = { pickBgmAudioLauncher.launch(arrayOf("audio/*")) },
                onClearBgmFile = viewModel::clearCustomBgmAudio,
                onResetBgm = viewModel::resetBgmConfig,
                onUseCreatorSampleBgm = viewModel::useCreatorSampleAsBgmAudio,
                onUpdateOriginalAudioEnvelope = viewModel::updateOriginalAudioEnvelope,
                onUpdateKenBurnsConfig = viewModel::updateKenBurnsConfig,
                onApplyKenBurnsPreset = viewModel::applyKenBurnsPreset,
                onRefreshKenBurnsBeats = viewModel::refreshKenBurnsBeatPeaks,
                onResetKenBurns = viewModel::resetKenBurnsConfig,
                onUpdateCopyrightShield = viewModel::updateCopyrightShield,
                onApplyCopyrightShieldPreset = viewModel::applyCopyrightShieldPreset,
                onSliceTimelineWithShield = viewModel::sliceTimelineClipsWithShield,
                onResetCopyrightShield = viewModel::resetCopyrightShield,
                onOpenThumbnailMaker = { playhead -> viewModel.openThumbnailMaker(playhead) },
                smartFairUseScore = smartFairUseReport.overallScore,
                onAutoFixSmartFairUse = viewModel::applyOneTapSmartFairUseFix,
                onCancelExport = viewModel::cancelActiveBackgroundExport,
                onSelectBatchPreset = viewModel::selectTimelineBatchPreset,
                onToggleBatchPartBadge = viewModel::toggleTimelineBatchPartBadge,
                onExportBatchSplitParts = viewModel::exportTimelineBatchSplitParts,
                onSaveAllBatchPartsToGallery = viewModel::saveAllTimelineBatchPartsToGallery,
                onSaveSingleBatchPartToGallery = viewModel::saveSingleTimelineBatchPartToGallery,
                onToggleFastProxy = viewModel::toggleTimelineFastProxy,
                onSelectSafeZonePreset = viewModel::selectTimelineSafeZonePreset,
                onCycleSafeZonePreset = viewModel::cycleTimelineSafeZonePreset,
                onSnapSubtitleToSafeZone = viewModel::snapSubtitleToSafeZone,
                onUndo = viewModel::undoTimelineEdit,
                onRedo = viewModel::redoTimelineEdit,
                onDismissRetentionBanner = viewModel::dismissTimelineRetentionBanner,
                onOpenExportComplete = viewModel::openExportCompleteScreen,
            )
        }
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
            onToggleFastKeyframeCut = viewModel::toggleFastKeyframeCut,
            onSelectChunkDurationSec = viewModel::setSplitterChunkDurationSec,
            onSelectSplitMode = viewModel::setSplitterSplitMode,
            onSelectTargetPartCount = viewModel::setSplitterTargetPartCount,
            onPreviewPart = viewModel::previewSplitterPart,
            onDownloadSinglePart = viewModel::downloadSingleSplitterPartToPhone,
            onPreviewBatchPart = viewModel::previewSplitterBatchExportedPart,
            onSaveSingleBatchPart = viewModel::saveSingleSplitterBatchPartToGallery,
            onDismissPreview = viewModel::dismissSplitterPreview,
            onTogglePartBadgeOverlay = viewModel::toggleSplitterPartBadge,
            onExportSeparatePartsMp4 = viewModel::exportSplitterSeparatePartsMp4,
            onSaveAllBatchPartsToGallery = viewModel::saveAllSplitterBatchPartsToGallery,
            onDownloadFullUrlVideo = viewModel::downloadFullSplitterUrlVideoToPhone,
            onCancelBackgroundExport = viewModel::cancelActiveBackgroundExport,
            onSourceTitleChange = viewModel::updateSplitterSourceTitle,
            onScanPeakCut = viewModel::scanSplitterPeakCut,
            onPreviewPeakCutMoment = viewModel::previewSplitterPeakCutMoment,
            onDownloadPeakCutMoment = viewModel::downloadSplitterPeakCutMoment,
            onRecapPeakCutMoment = viewModel::recapSplitterPeakCutMoment,
            onRunToolForPart = viewModel::runSplitterToolForPart,
            appLanguage = appLanguage,
            onToggleLanguage = viewModel::setLanguage,
            onOpenSavedSession = viewModel::openSavedLongVideoSession,
            onDeleteSavedSession = viewModel::deleteSavedLongVideoSession,
        )
    }

    if (viralPreCheckState.isOpen) {
        ViralPreCheckScreen(
            state = viralPreCheckState,
            onClose = viewModel::closeViralPreCheck,
            onSelectPlatform = viewModel::selectViralPreCheckPlatform,
            onAutoFillFromProject = viewModel::autoFillViralPreCheckFromProject,
            onTitleChange = viewModel::updateViralPreCheckTitle,
            onHookChange = viewModel::updateViralPreCheckHook,
            onDescriptionChange = viewModel::updateViralPreCheckDescription,
            onHashtagsChange = viewModel::updateViralPreCheckHashtags,
            onToggleVoiceover = viewModel::toggleViralPreCheckVoiceover,
            onToggleVisualShield = viewModel::toggleViralPreCheckShield,
            onToggleSubtitles = viewModel::toggleViralPreCheckSubtitles,
            onToggleFairUseDisclaimer = viewModel::toggleViralPreCheckDisclaimer,
            onRunLocalCheck = viewModel::runLocalViralPreCheck,
            onRunAiCheck = viewModel::runAiViralPreCheck,
            onApplySuggestedTitle = viewModel::applyViralPreCheckSuggestedTitle,
            onApplySuggestedHook = viewModel::applyViralPreCheckSuggestedHook,
            onApplyRecommendedHashtags = viewModel::applyViralPreCheckRecommendedHashtags,
        )
    }

    if (batchQueueState.isOpen) {
        val currentInputLabel = when {
            selectedVideo != null -> "+ ${selectedVideo?.displayName}"
            inputMode == InputMode.URL && videoUrl.isNotBlank() -> "+ URL"
            else -> null
        }
        BatchAutoQueueScreen(
            state = batchQueueState,
            backgroundExportState = backgroundExportState,
            canAddCurrentInput = selectedVideo != null || (inputMode == InputMode.URL && videoUrl.isNotBlank()),
            currentInputLabel = currentInputLabel,
            onClose = viewModel::closeBatchAutoQueue,
            onEnqueueVideos = viewModel::enqueueVideosToBatchQueue,
            onEnqueueUrls = viewModel::enqueueBatchUrlsToQueue,
            onEnqueueCurrentInput = viewModel::enqueueCurrentInputToBatchQueue,
            onRemoveItem = viewModel::removeBatchQueueItem,
            onMoveItem = viewModel::moveBatchQueueItem,
            onClearCompleted = viewModel::clearCompletedBatchItems,
            onRetryFailed = viewModel::retryFailedBatchItems,
            onUpdateConfig = viewModel::updateBatchQueueConfig,
            onStartQueue = viewModel::startBatchAutoQueueProcessing,
            onCancelQueue = viewModel::cancelBatchAutoQueueProcessing,
            onSaveItemToGallery = viewModel::saveBatchQueueItemToGallery,
            onCopySocialKit = viewModel::copyBatchItemSocialKit,
            onOpenItemInTimeline = viewModel::openBatchQueueItemInTimeline,
        )
    }

    if (videoSearchState.isOpen) {
        VideoSearchScreen(
            state = videoSearchState,
            onClose = viewModel::closeVideoSearch,
            onQueryChange = viewModel::updateVideoSearchQuery,
            onSelectPlatform = viewModel::selectVideoSearchPlatform,
            onSelectDurationFilter = viewModel::selectVideoSearchDurationFilter,
            onClearHistory = viewModel::clearVideoSearchHistory,
            onSearchSubmit = viewModel::submitVideoSearch,
            onPreviewItem = viewModel::previewVideoSearchItem,
            onDismissPreview = viewModel::dismissVideoSearchPreview,
            onSendToRecap = viewModel::sendVideoSearchItemToRecap,
            onSendToSplitter = viewModel::sendVideoSearchItemToSplitter,
            onSendToDownload = viewModel::sendVideoSearchItemToDownload,
            onLoadMore = viewModel::loadMoreVideoSearchResults,
            onCopyWatchUrl = { viewModel.notifyVideoSearchLinkCopied() },
        )
    }

    if (manualGeminiState.isOpen) {
        ManualAiStudioScreen(
            state = manualGeminiState,
            onClose = viewModel::stopManualGeminiWorkflow,
            onSelectPromptPreset = viewModel::selectManualPromptPreset,
            onStandaloneTopicChange = viewModel::updateManualStandaloneTopic,
            onCharacterGlossaryChange = viewModel::updateManualCharacterGlossary,
            onSelectChunkIndex = viewModel::selectManualChunkIndex,
            onCopyMarked = viewModel::markManualGeminiCopied,
            onPastedResponseChange = viewModel::updateManualGeminiPastedResponse,
            onContinueClick = viewModel::applyManualGeminiTranslationAndContinue,
            onAutoTimedContinueClick = viewModel::applyManualGeminiAutoTimedAndContinue,
            onConfirmFinalClick = viewModel::confirmManualGeminiFinal,
            onReviewSavedPartsClick = viewModel::reviewManualGeminiSavedParts,
            onDismissDubbingReadyBanner = viewModel::dismissManualDubbingReadyBanner,
        )
    }

    if (voiceBatchStudioState.isOpen) {
        val voiceBatchContext = LocalContext.current
        var pendingRecordCueIndex by remember { mutableStateOf<Int?>(null) }
        val cueMicPermissionLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission(),
            onResult = { granted ->
                val cueIdx = pendingRecordCueIndex
                pendingRecordCueIndex = null
                if (granted && cueIdx != null) {
                    viewModel.startRecordVoiceBatchCue(cueIdx)
                } else if (!granted) {
                    viewModel.notifyVoiceBatchMicPermissionDenied()
                }
            },
        )
        val saveVoiceBatchWavLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("audio/wav"),
            onResult = { uri ->
                if (uri != null) {
                    viewModel.saveMergedVoiceBatchToUri(uri, preferMp3 = false)
                }
            },
        )
        val saveVoiceBatchMp3Launcher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("audio/mpeg"),
            onResult = { uri ->
                if (uri != null) {
                    viewModel.saveMergedVoiceBatchToUri(uri, preferMp3 = true)
                }
            },
        )
        VoiceBatchStudioScreen(
            state = voiceBatchStudioState,
            onClose = viewModel::closeVoiceBatchStudio,
            onGenerateAll = viewModel::generateAllVoiceBatchCues,
            onStopGeneration = viewModel::stopVoiceBatchGeneration,
            onGenerateSingleCue = viewModel::generateSingleVoiceBatchCue,
            onPlayOrStopCue = viewModel::playOrStopVoiceBatchCue,
            onSelectPage = viewModel::setVoiceBatchStudioPage,
            onStartEditCue = viewModel::startEditVoiceBatchCue,
            onEditDraftChange = viewModel::updateVoiceBatchEditDraft,
            onSaveCueEdit = viewModel::saveVoiceBatchCueEdit,
            onDismissCueEdit = viewModel::dismissVoiceBatchCueEdit,
            onMergeFinalAudio = viewModel::mergeVoiceBatchCuesToFinalWav,
            onOpenEditor = viewModel::mergeVoiceBatchAndOpenEditor,
            onStartRecordCue = { idx ->
                val hasPermission = ContextCompat.checkSelfPermission(
                    voiceBatchContext,
                    Manifest.permission.RECORD_AUDIO,
                ) == PackageManager.PERMISSION_GRANTED
                if (hasPermission) {
                    viewModel.startRecordVoiceBatchCue(idx)
                } else {
                    pendingRecordCueIndex = idx
                    cueMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            onStopRecordCue = viewModel::stopRecordVoiceBatchCue,
            onSelectClonedVoice = viewModel::selectVoiceBatchClonedVoice,
            onRegenerateAiCuesForNewVoice = viewModel::regenerateAiCuesForNewVoice,
            onSaveMergedAudio = {
                val mp3Ready = voiceBatchStudioState.mergedMp3Path
                    ?.takeIf { java.io.File(it).let { f -> f.exists() && f.length() > 128L } }
                val wavReady = voiceBatchStudioState.mergedWavPath
                    ?.takeIf { java.io.File(it).let { f -> f.exists() && f.length() > 44L } }
                when {
                    mp3Ready != null -> saveVoiceBatchMp3Launcher.launch("mini_recap_voice.mp3")
                    wavReady != null -> saveVoiceBatchWavLauncher.launch("mini_recap_voice.wav")
                    else -> {
                        viewModel.notifyVoiceBatchMergeFirstForShareOrSave()
                        viewModel.mergeVoiceBatchCuesToFinalWav()
                    }
                }
            },
            onMergeFirstForShare = {
                viewModel.notifyVoiceBatchMergeFirstForShareOrSave()
                viewModel.mergeVoiceBatchCuesToFinalWav()
            },
        )
    }
}
