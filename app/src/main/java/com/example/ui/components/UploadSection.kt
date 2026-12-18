package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.VideoSettings
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.NaraVoiceDownloadState
import com.example.data.SrtFormatter
import com.example.model.AppLanguage
import com.example.model.BurmeseVoiceProfile
import com.example.model.ChannelStylePreset
import com.example.model.ComicAspectMode
import com.example.model.ComicPdfStudioState
import com.example.model.DashboardTool
import com.example.model.ExternalWebAiTarget
import com.example.model.ExtractedUrlMetadata
import com.example.model.GeminiTtsModelOption
import com.example.model.ImportedSrtDocument
import com.example.model.InputMode
import com.example.model.MAX_RECAP_DURATION_MS
import com.example.model.ManualAiPromptPreset
import com.example.model.ManualGeminiWorkflowState
import com.example.model.NeuralVoiceConfig
import com.example.model.NeuralVoiceEngineType
import com.example.model.NeuralVoicePreset
import com.example.model.RecapTargetLanguage
import com.example.model.RecapSpeedPreset
import com.example.model.ScriptNarrativeTone
import com.example.model.SelectedVideoInfo
import com.example.model.TtsPlaybackState
import com.example.model.TurboPipelineConfig
import com.example.model.UrlDirectDownloadState
import com.example.model.UrlInspectionState
import com.example.model.ViralScriptConfig
import com.example.model.ZeroKeyAutoPipelineState
import com.example.model.ZeroKeyAutoPipelineStatus
import com.example.ui.theme.CrimsonErrorDark
import com.example.ui.theme.CrimsonTintDark
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.EmeraldTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.Gold500
import com.example.ui.theme.GoldTintDark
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

@Composable
fun UploadSection(
    inputMode: InputMode,
    selectedVideo: SelectedVideoInfo?,
    videoUrl: String,
    textInput: String,
    isInspectingVideo: Boolean,
    isProcessing: Boolean,
    errorMessage: String?,
    onModeChange: (InputMode) -> Unit,
    onPickVideoClick: () -> Unit,
    onClearVideoClick: () -> Unit,
    onUrlChange: (String) -> Unit,
    onTextChange: (String) -> Unit,
    onSubmitRecap: () -> Unit,
    targetLanguage: RecapTargetLanguage = RecapTargetLanguage.MYANMAR,
    chunkWindowMinutes: Int = 10,
    onSelectTargetLanguage: (RecapTargetLanguage) -> Unit = {},
    onSelectChunkWindowMinutes: (Int) -> Unit = {},
    urlInspectionState: UrlInspectionState = UrlInspectionState.Idle,
    onInspectUrlClick: () -> Unit = {},
    onUseExtractedCaptionsAsText: () -> Unit = {},
    importedSrt: ImportedSrtDocument? = null,
    onPickSrtFileClick: () -> Unit = {},
    onOpenImportedSrtInStudio: () -> Unit = {},
    onTranslateImportedSrt: () -> Unit = {},
    onClearImportedSrt: () -> Unit = {},
    onOpenEpisodeSplitter: () -> Unit = {},
    viralScriptConfig: ViralScriptConfig = ViralScriptConfig(),
    onSelectNarrativeTone: (ScriptNarrativeTone) -> Unit = {},
    onToggleOpeningHookBoost: (Boolean) -> Unit = {},
    onToggleCliffhangerOutro: (Boolean) -> Unit = {},
    onCharacterBibleChange: (String) -> Unit = {},
    turboConfig: TurboPipelineConfig = TurboPipelineConfig(),
    onSelectSpeedPreset: (RecapSpeedPreset) -> Unit = {},
    onToggleVadSilenceSkip: (Boolean) -> Unit = {},
    onToggleFastKeyframeCut: (Boolean) -> Unit = {},
    onToggleParallelNeuralTts: (Boolean) -> Unit = {},
    neuralVoiceConfig: NeuralVoiceConfig = NeuralVoiceConfig(),
    selectedVoiceProfile: BurmeseVoiceProfile = BurmeseVoiceProfile.THIHA,
    ttsState: TtsPlaybackState = TtsPlaybackState(),
    ttsSpeechRate: Float = 1.0f,
    onSelectVoiceProfile: (BurmeseVoiceProfile) -> Unit = {},
    onSelectNeuralEngine: (NeuralVoiceEngineType) -> Unit = {},
    onSelectEdgeVoice: (String) -> Unit = {},
    onSelectGeminiTtsModel: (GeminiTtsModelOption) -> Unit = {},
    onSelectGeminiVoice: (String) -> Unit = {},
    onSelectAzureVoice: (String) -> Unit = {},
    onSelectElevenLabsVoice: (String) -> Unit = {},
    onSelectFishReferenceId: (String) -> Unit = {},
    onSelectOpenAiVoice: (String) -> Unit = {},
    onTtsSpeechRateChange: (Float) -> Unit = {},
    onPreviewVoiceSample: (String, NeuralVoicePreset?) -> Unit = { _, _ -> },
    onStopVoicePreview: () -> Unit = {},
    onOpenVoiceSettings: () -> Unit = {},
    naraDownloadStates: Map<String, NaraVoiceDownloadState> = emptyMap(),
    onSelectNaraVoice: (String) -> Unit = {},
    onDownloadNaraVoice: (String) -> Unit = {},
    onCancelNaraDownload: (String) -> Unit = {},
    autoVoiceAfterRecap: Boolean = true,
    onToggleAutoVoiceAfterRecap: (Boolean) -> Unit = {},
    voiceVarietyCastEnabled: Boolean = false,
    onToggleVoiceVarietyCast: (Boolean) -> Unit = {},
    manualGeminiState: ManualGeminiWorkflowState = ManualGeminiWorkflowState(),
    onOpenManualGeminiClick: () -> Unit = {},
    onOpenChatGptManualClick: () -> Unit = onOpenManualGeminiClick,
    onSelectManualPromptPreset: (ManualAiPromptPreset) -> Unit = {},
    onSelectManualWebAiTarget: (ExternalWebAiTarget) -> Unit = {},
    onManualGeminiCopyMarked: (Boolean) -> Unit = {},
    onManualGeminiPastedChange: (String) -> Unit = {},
    onManualGeminiContinueClick: () -> Unit = {},
    onManualGeminiAutoTimedContinueClick: () -> Unit = {},
    onManualGeminiStopClick: () -> Unit = {},
    onToggleManualChunkMode: (Boolean) -> Unit = {},
    onSelectManualChunkIndex: (Int) -> Unit = {},
    onToggleManualSpeakerContext: (Boolean) -> Unit = {},
    channelPresets: List<ChannelStylePreset> = emptyList(),
    activeChannelPresetId: String? = null,
    onApplyChannelPreset: (String) -> Unit = {},
    onSaveChannelPreset: (String) -> Unit = {},
    activeTool: DashboardTool = DashboardTool.RECAP,
    appLanguage: AppLanguage = AppLanguage.MM,
    zeroKeyPipelineState: ZeroKeyAutoPipelineState = ZeroKeyAutoPipelineState(),
    onToggleZeroKeyClimaxIntro: (Boolean) -> Unit = {},
    onToggleZeroKeyAutoExport: (Boolean) -> Unit = {},
    onToggleZeroKeyKenBurns: (Boolean) -> Unit = {},
    onToggleZeroKeyAutoHardsub: (Boolean) -> Unit = {},
    onStartZeroKeyFullAuto: () -> Unit = {},
    onCancelZeroKeyFullAuto: () -> Unit = {},
    onOpenZeroKeyTimeline: () -> Unit = {},
    onSaveZeroKeyMp4ToGallery: () -> Unit = {},
    onDiscardZeroKeyCheckpoint: () -> Unit = {},
    comicPdfState: ComicPdfStudioState = ComicPdfStudioState(),
    onPickComicImagesClick: () -> Unit = {},
    onPickPdfFileClick: () -> Unit = {},
    onComicAspectChange: (ComicAspectMode) -> Unit = {},
    onComicSecondsPerPanelChange: (Float) -> Unit = {},
    onComicNotesChange: (String) -> Unit = {},
    onBuildComicVideoClick: () -> Unit = {},
    onClearComicPdfClick: () -> Unit = {},
    urlDirectDownloadState: UrlDirectDownloadState = UrlDirectDownloadState(),
    onDownloadUrlVideoToGallery: () -> Unit = {},
    onDirectTextToVoiceClick: () -> Unit = {},
    activeSplitterPartLabel: String? = null,
    copyrightShieldEnabled: Boolean = false,
    onToggleCopyrightShield: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val isDirectDownloadMode = activeTool == DashboardTool.DOWNLOAD && inputMode == InputMode.URL
    val isDirectTtsMode = activeTool == DashboardTool.DUBBING && inputMode == InputMode.TEXT
    val hideRecapOnlyControls = isDirectDownloadMode || isDirectTtsMode
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionTitleHeader(
                stepLabel = stringResource(R.string.section_upload_step),
                title = stringResource(R.string.section_upload_title),
                subtitle = stringResource(R.string.section_upload_subtitle),
            )

            if (activeTool == DashboardTool.ORIGINAL_TO_RECAP) {
                Surface(
                    color = PurpleTintDark,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("original_to_recap_mode_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Movie,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = if (appLanguage == AppLanguage.MM) {
                                stringResource(R.string.original_to_recap_workspace_hint_mm)
                            } else {
                                stringResource(R.string.original_to_recap_workspace_hint_en)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Gold300,
                        )
                    }
                }
            }

            // Segmented Input Mode Switcher
            InputModeTabs(
                selectedMode = inputMode,
                enabled = !isProcessing,
                onModeSelected = onModeChange,
            )

            when (inputMode) {
                InputMode.FILE -> {
                    FilePickerArea(
                        selectedVideo = selectedVideo,
                        isInspecting = isInspectingVideo,
                        isProcessing = isProcessing,
                        onPickClick = onPickVideoClick,
                        onClearClick = onClearVideoClick,
                    )
                    if (selectedVideo != null) {
                        Surface(
                            color = GoldTintDark.copy(alpha = 0.55f),
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, Gold400.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upload_keep_original_video_warning"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = Gold300,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(R.string.upload_keep_original_video_warning),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PureWhite,
                                )
                            }
                        }
                    }
                    if (!activeSplitterPartLabel.isNullOrBlank()) {
                        Text(
                            text = activeSplitterPartLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PurpleAccent300,
                            modifier = Modifier.testTag("upload_active_splitter_part_label"),
                        )
                    }
                    if (selectedVideo != null && selectedVideo.durationMs > MAX_RECAP_DURATION_MS) {
                        Recap15MinLimitWarningBanner(
                            originalDurationMs = selectedVideo.durationMs,
                            enabled = !isProcessing,
                            onOpenEpisodeSplitter = onOpenEpisodeSplitter,
                        )
                    }
                }
                InputMode.URL -> {
                    UrlInputArea(
                        url = videoUrl,
                        enabled = !isProcessing,
                        inspectionState = urlInspectionState,
                        onUrlChange = onUrlChange,
                        onInspectUrl = onInspectUrlClick,
                        onUseCaptionsAsText = onUseExtractedCaptionsAsText,
                        onSubmit = onSubmitRecap,
                    )
                }
                InputMode.TEXT -> {
                    TextScriptInputArea(
                        text = textInput,
                        enabled = !isProcessing,
                        onTextChange = onTextChange,
                    )
                }
                InputMode.COMIC_PDF -> {
                    ComicPdfUploadPanel(
                        state = comicPdfState,
                        enabled = !isProcessing,
                        onPickImagesClick = onPickComicImagesClick,
                        onPickPdfClick = onPickPdfFileClick,
                        onAspectChange = onComicAspectChange,
                        onSecondsPerPanelChange = onComicSecondsPerPanelChange,
                        onNotesChange = onComicNotesChange,
                        onBuildVideoClick = onBuildComicVideoClick,
                        onClearClick = onClearComicPdfClick,
                    )
                }
            }

            if (!hideRecapOnlyControls) {
                ExternalSrtImportBar(
                    importedSrt = importedSrt,
                    enabled = !isProcessing,
                    onPickSrtFile = onPickSrtFileClick,
                    onOpenInStudio = onOpenImportedSrtInStudio,
                    onTranslateSrt = onTranslateImportedSrt,
                    onClearSrt = onClearImportedSrt,
                )

                LongFormTranslationConfigBar(
                    targetLanguage = targetLanguage,
                    chunkWindowMinutes = chunkWindowMinutes,
                    enabled = !isProcessing,
                    onSelectTargetLanguage = onSelectTargetLanguage,
                    onSelectChunkWindowMinutes = onSelectChunkWindowMinutes,
                    onOpenEpisodeSplitter = onOpenEpisodeSplitter,
                )

                ViralScriptPreConfigBar(
                    config = viralScriptConfig,
                    enabled = !isProcessing,
                    onSelectTone = onSelectNarrativeTone,
                    onToggleHookBoost = onToggleOpeningHookBoost,
                    onToggleOutro = onToggleCliffhangerOutro,
                    onBibleChange = onCharacterBibleChange,
                )

                TurboSpeedConfigBar(
                    config = turboConfig,
                    enabled = !isProcessing,
                    onSelectPreset = onSelectSpeedPreset,
                    onToggleVad = onToggleVadSilenceSkip,
                    onToggleFastCut = onToggleFastKeyframeCut,
                    onToggleParallelTts = onToggleParallelNeuralTts,
                )
            }

            if (!isDirectDownloadMode) {
                PreRecapVoicePreviewCard(
                config = neuralVoiceConfig,
                selectedProfile = selectedVoiceProfile,
                ttsState = ttsState,
                speechRate = ttsSpeechRate,
                enabled = !isProcessing,
                onSelectVoiceProfile = onSelectVoiceProfile,
                onSelectEngine = onSelectNeuralEngine,
                onSelectGeminiModel = onSelectGeminiTtsModel,
                onSelectGeminiVoice = onSelectGeminiVoice,
                onSelectAzureVoice = onSelectAzureVoice,
                onSelectElevenLabsVoice = onSelectElevenLabsVoice,
                onSelectFishReferenceId = onSelectFishReferenceId,
                onSelectOpenAiVoice = onSelectOpenAiVoice,
                onSpeechRateChange = onTtsSpeechRateChange,
                onPreviewSample = onPreviewVoiceSample,
                onStopPreview = onStopVoicePreview,
                onOpenVoiceSettings = onOpenVoiceSettings,
                onSelectEdgeVoice = onSelectEdgeVoice,
                naraDownloadStates = naraDownloadStates,
                onSelectNaraVoice = onSelectNaraVoice,
                onDownloadNaraVoice = onDownloadNaraVoice,
                onCancelNaraDownload = onCancelNaraDownload,
            )
            }

            if (!hideRecapOnlyControls && channelPresets.isNotEmpty()) {
                ChannelPresetQuickBarCard(
                    presets = channelPresets,
                    activePresetId = activeChannelPresetId,
                    enabled = !isProcessing,
                    onApplyPreset = onApplyChannelPreset,
                    onSavePreset = onSaveChannelPreset,
                )
            }

            if (!hideRecapOnlyControls) {
            // Auto-Generate Burmese Voiceover right after full-video recap completes
            Surface(
                color = PurpleCardElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (autoVoiceAfterRecap) Gold400.copy(alpha = 0.65f) else PurpleBorder,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auto_voice_recap_card"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        tint = if (autoVoiceAfterRecap) Gold400 else Slate400,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.upload_auto_voice_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = stringResource(R.string.upload_auto_voice_desc),
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate200,
                        )
                    }
                    Switch(
                        checked = autoVoiceAfterRecap,
                        onCheckedChange = onToggleAutoVoiceAfterRecap,
                        enabled = !isProcessing,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Obsidian950,
                            checkedTrackColor = Gold400,
                        ),
                        modifier = Modifier.testTag("auto_voice_recap_switch"),
                    )
                }
            }

            // Multi-Voice Cast toggle (switches voices character-by-character / line-by-line)
            Surface(
                color = if (voiceVarietyCastEnabled) PurpleTintDark else PurpleCardElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (voiceVarietyCastEnabled) Gold400.copy(alpha = 0.65f) else PurpleBorder,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("upload_multi_voice_cast_card"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (voiceVarietyCastEnabled) Gold400 else PurpleAccent300,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.nv_multi_cast_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = stringResource(R.string.nv_multi_cast_desc),
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate200,
                        )
                    }
                    Switch(
                        checked = voiceVarietyCastEnabled,
                        onCheckedChange = onToggleVoiceVarietyCast,
                        enabled = !isProcessing,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Obsidian950,
                            checkedTrackColor = Gold400,
                        ),
                        modifier = Modifier.testTag("upload_multi_voice_cast_switch"),
                    )
                }
            }
            }

            AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("error_banner"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                        if (!isProcessing) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TextButton(
                                    onClick = onOpenChatGptManualClick,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("error_banner_manual_chatgpt_btn"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.manual_chatgpt_open_btn),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldSuccessDark,
                                    )
                                }
                                TextButton(
                                    onClick = onOpenManualGeminiClick,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("error_banner_manual_gemini_btn"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.open_manual_gemini_fallback_btn),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Gold300,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isDirectDownloadMode) {
                if (urlDirectDownloadState.isDownloading) {
                    LinearProgressIndicator(
                        progress = { urlDirectDownloadState.progress.coerceIn(0f, 1f) },
                        color = Gold400,
                        trackColor = PurpleTintDark,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (urlDirectDownloadState.isSaved) {
                    Surface(
                        color = EmeraldTintDark,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldSuccessDark,
                            )
                            Text(
                                text = stringResource(R.string.msg_url_download_saved),
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite,
                            )
                        }
                    }
                } else if (!urlDirectDownloadState.errorMessage.isNullOrBlank()) {
                    Surface(
                        color = CrimsonTintDark,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, CrimsonErrorDark.copy(alpha = 0.65f)),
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
                            )
                            Text(
                                text = urlDirectDownloadState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite,
                            )
                        }
                    }
                }

                Button(
                    onClick = onDownloadUrlVideoToGallery,
                    enabled = !urlDirectDownloadState.isDownloading && !isProcessing && !isInspectingVideo,
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold400,
                        contentColor = Obsidian950,
                        disabledContainerColor = Gold400.copy(alpha = 0.45f),
                        disabledContentColor = Obsidian950.copy(alpha = 0.65f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("url_direct_download_button"),
                ) {
                    if (urlDirectDownloadState.isDownloading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = Obsidian950,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.action_download_mp4_busy),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_download_mp4_gallery),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                OutlinedButton(
                    onClick = onSubmitRecap,
                    enabled = !isProcessing && !isInspectingVideo,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.2.dp, PurpleAccent400.copy(alpha = 0.75f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PurpleTintDark.copy(alpha = 0.45f),
                        contentColor = PureWhite,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("download_secondary_srt_recap_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Subtitles,
                        contentDescription = null,
                        tint = Gold300,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_download_srt_recap_secondary),
                        style = MaterialTheme.typography.labelLarge,
                        color = PureWhite,
                    )
                }
            } else if (isDirectTtsMode) {
                Button(
                    onClick = onDirectTextToVoiceClick,
                    enabled = !isProcessing && !isInspectingVideo,
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold400,
                        contentColor = Obsidian950,
                        disabledContainerColor = Gold400.copy(alpha = 0.45f),
                        disabledContentColor = Obsidian950.copy(alpha = 0.65f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("direct_text_to_voice_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RecordVoiceOver,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_direct_text_to_voice),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            } else {
                // Quick Copyright Shield Toggle matching Screenshot flow
                Surface(
                    color = Obsidian950.copy(alpha = 0.72f),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (copyrightShieldEnabled) EmeraldSuccessDark.copy(alpha = 0.6f) else PurpleBorder,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_copyright_shield_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = if (copyrightShieldEnabled) EmeraldSuccessDark else Slate400,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.upload_copyright_shield_quick_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                            )
                            Text(
                                text = stringResource(R.string.upload_copyright_shield_quick_desc),
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400,
                            )
                        }
                        Switch(
                            checked = copyrightShieldEnabled,
                            onCheckedChange = onToggleCopyrightShield,
                            enabled = !isProcessing,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PureWhite,
                                checkedTrackColor = EmeraldSuccessDark,
                                uncheckedThumbColor = Slate200,
                                uncheckedTrackColor = Obsidian900,
                            ),
                            modifier = Modifier.testTag("upload_copyright_shield_switch"),
                        )
                    }
                }

                // Primary Gold Action CTA
                Button(
                    onClick = onSubmitRecap,
                    enabled = !isProcessing && !isInspectingVideo,
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold400,
                        contentColor = Obsidian950,
                        disabledContainerColor = Gold400.copy(alpha = 0.45f),
                        disabledContentColor = Obsidian950.copy(alpha = 0.65f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("recap_submit_button"),
                ) {
                    if (isProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = Obsidian950,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.action_recap_busy),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (activeTool == DashboardTool.ORIGINAL_TO_RECAP) {
                                stringResource(R.string.action_original_to_recap)
                            } else {
                                stringResource(R.string.action_recap)
                            },
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                // Dual 1-Tap Manual Web AI Flow: ChatGPT & Manual Gemini (Copy -> Paste -> Auto-Timed / Exact Line Check -> Continue)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onOpenChatGptManualClick,
                        enabled = !isProcessing && !isInspectingVideo,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.2.dp, EmeraldSuccessDark.copy(alpha = 0.75f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = EmeraldTintDark.copy(alpha = 0.55f),
                            contentColor = PureWhite,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("manual_chatgpt_open_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.manual_chatgpt_open_btn),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenManualGeminiClick,
                        enabled = !isProcessing && !isInspectingVideo,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.2.dp, PurpleAccent400.copy(alpha = 0.75f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = PurpleTintDark.copy(alpha = 0.45f),
                            contentColor = PureWhite,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("manual_gemini_open_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.manual_gemini_short_open_btn),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                ManualGeminiTranslateCard(
                    state = manualGeminiState,
                    onSelectPromptPreset = onSelectManualPromptPreset,
                    onSelectWebAiTarget = onSelectManualWebAiTarget,
                    onCopyAndMark = onManualGeminiCopyMarked,
                    onPastedTextChange = onManualGeminiPastedChange,
                    onContinueClick = onManualGeminiContinueClick,
                    onStopClick = onManualGeminiStopClick,
                    onToggleChunkMode = onToggleManualChunkMode,
                    onSelectChunkIndex = onSelectManualChunkIndex,
                    onToggleSpeakerContext = onToggleManualSpeakerContext,
                    onAutoTimedContinueClick = onManualGeminiAutoTimedContinueClick,
                )

                ZeroKeyFullAutoPipelineCard(
                    state = zeroKeyPipelineState,
                    hasSelectedVideo = selectedVideo != null,
                    isBusyElsewhere = isProcessing || isInspectingVideo,
                    onToggleClimaxIntro = onToggleZeroKeyClimaxIntro,
                    onToggleAutoExport = onToggleZeroKeyAutoExport,
                    onToggleKenBurns = onToggleZeroKeyKenBurns,
                    onToggleAutoHardsub = onToggleZeroKeyAutoHardsub,
                    onStartPipeline = onStartZeroKeyFullAuto,
                    onCancelPipeline = onCancelZeroKeyFullAuto,
                    onOpenTimeline = onOpenZeroKeyTimeline,
                    onSaveToGallery = onSaveZeroKeyMp4ToGallery,
                    onDiscardCheckpoint = onDiscardZeroKeyCheckpoint,
                    onOpenManualGeminiClick = onOpenManualGeminiClick,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ZeroKeyFullAutoPipelineCard(
    state: ZeroKeyAutoPipelineState,
    hasSelectedVideo: Boolean,
    isBusyElsewhere: Boolean,
    onToggleClimaxIntro: (Boolean) -> Unit,
    onToggleAutoExport: (Boolean) -> Unit,
    onToggleKenBurns: (Boolean) -> Unit,
    onToggleAutoHardsub: (Boolean) -> Unit,
    onStartPipeline: () -> Unit,
    onCancelPipeline: () -> Unit,
    onOpenTimeline: () -> Unit,
    onSaveToGallery: () -> Unit,
    onDiscardCheckpoint: () -> Unit = {},
    onOpenManualGeminiClick: () -> Unit,
) {
    val isRunning = state.status is ZeroKeyAutoPipelineStatus.Running
    val completed = state.status as? ZeroKeyAutoPipelineStatus.Completed
    val failed = state.status as? ZeroKeyAutoPipelineStatus.Failed

    Surface(
        color = Obsidian950,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = 1.2.dp,
            color = when {
                completed != null -> EmeraldSuccessDark.copy(alpha = 0.7f)
                isRunning -> Gold400
                else -> Gold400.copy(alpha = 0.55f)
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("zero_key_full_auto_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.zero_key_pipeline_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        color = GoldTintDark,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.75f)),
                    ) {
                        Text(
                            text = stringResource(R.string.zero_key_pipeline_badge),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Surface(
                        color = EmeraldTintDark,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.7f)),
                    ) {
                        Text(
                            text = stringResource(R.string.zero_key_pipeline_speed_badge),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldSuccessDark,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.zero_key_pipeline_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = Slate200,
            )

            state.renderSafetyBadge?.let { guardBadge ->
                Surface(
                    color = PurpleCardElevated,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("zero_key_device_guard_badge"),
                ) {
                    Text(
                        text = "${stringResource(R.string.render_safety_guard_prefix)} $guardBadge",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldSuccessDark,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            if (state.hasResumableCheckpoint && !isRunning) {
                Surface(
                    color = GoldTintDark.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("zero_key_checkpoint_resume_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.checkpoint_resume_banner_title,
                                state.resumableCheckpointLabel.orEmpty(),
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                        )
                        state.resumableCheckpointStageLabel?.let { stageLabel ->
                            Text(
                                text = stageLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onStartPipeline,
                                enabled = !isBusyElsewhere,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Gold400,
                                    contentColor = Obsidian950,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("zero_key_checkpoint_resume_btn"),
                            ) {
                                Text(
                                    text = stringResource(R.string.checkpoint_resume_btn),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            OutlinedButton(
                                onClick = onDiscardCheckpoint,
                                enabled = !isBusyElsewhere,
                                border = BorderStroke(1.dp, CrimsonErrorDark.copy(alpha = 0.75f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("zero_key_checkpoint_discard_btn"),
                            ) {
                                Text(
                                    text = stringResource(R.string.checkpoint_discard_btn),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrimsonErrorDark,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Compact toggles for Feature #3 (Auto 3s Climax Intro) & Final MP4 Export
            Surface(
                color = PurpleCardElevated,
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.zero_key_pipeline_toggle_climax),
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                        )
                        Switch(
                            checked = state.config.autoClimaxIntro,
                            onCheckedChange = onToggleClimaxIntro,
                            enabled = !isRunning && !isBusyElsewhere,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Obsidian950,
                                checkedTrackColor = Gold400,
                            ),
                            modifier = Modifier.testTag("zero_key_climax_intro_switch"),
                        )
                    }

                    if (hasSelectedVideo) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.zero_key_pipeline_toggle_kenburns),
                                style = MaterialTheme.typography.labelMedium,
                                color = Slate200,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                            )
                            Switch(
                                checked = state.config.autoKenBurnsZoom,
                                onCheckedChange = onToggleKenBurns,
                                enabled = !isRunning && !isBusyElsewhere,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Obsidian950,
                                    checkedTrackColor = Gold400,
                                ),
                                modifier = Modifier.testTag("zero_key_ken_burns_switch"),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.zero_key_pipeline_toggle_hardsub),
                                style = MaterialTheme.typography.labelMedium,
                                color = Slate200,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                            )
                            Switch(
                                checked = state.config.autoDetectHardsub,
                                onCheckedChange = onToggleAutoHardsub,
                                enabled = !isRunning && !isBusyElsewhere,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Obsidian950,
                                    checkedTrackColor = Gold400,
                                ),
                                modifier = Modifier.testTag("zero_key_auto_hardsub_switch"),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.zero_key_pipeline_toggle_export),
                                style = MaterialTheme.typography.labelMedium,
                                color = Slate200,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                            )
                            Switch(
                                checked = state.config.autoExportMp4,
                                onCheckedChange = onToggleAutoExport,
                                enabled = !isRunning && !isBusyElsewhere,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Obsidian950,
                                    checkedTrackColor = EmeraldSuccessDark,
                                ),
                                modifier = Modifier.testTag("zero_key_auto_export_switch"),
                            )
                        }
                    }
                }
            }

            if (state.status is ZeroKeyAutoPipelineStatus.Running) {
                val running = state.status
                Surface(
                    color = PurpleTintDark,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("zero_key_pipeline_progress_box"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${running.stepIndex}/${running.totalSteps} • ${running.stageTitle}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Gold300,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${(running.progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { running.progress.coerceIn(0f, 1f) },
                            color = Gold400,
                            trackColor = Obsidian950,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = running.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate200,
                        )
                        OutlinedButton(
                            onClick = onCancelPipeline,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, CrimsonErrorDark),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("zero_key_cancel_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.zero_key_pipeline_cancel_btn),
                                style = MaterialTheme.typography.labelLarge,
                                color = CrimsonErrorDark,
                            )
                        }
                    }
                }
            } else {
                Button(
                    onClick = onStartPipeline,
                    enabled = !isBusyElsewhere,
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PurpleAccent400,
                        contentColor = PureWhite,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("zero_key_full_auto_start_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = Gold300,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.zero_key_pipeline_start_btn),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (completed != null) {
                Surface(
                    color = EmeraldTintDark,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("zero_key_pipeline_done_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldSuccessDark,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.zero_key_pipeline_done_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccessDark,
                            )
                        }
                        Text(
                            text = completed.summaryMm,
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite,
                        )
                        if (completed.climaxIntroPlan != null) {
                            Text(
                                text = completed.climaxIntroPlan.teaserLabelMm,
                                style = MaterialTheme.typography.labelSmall,
                                color = Gold300,
                            )
                        }
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (!completed.exportedMp4Path.isNullOrBlank()) {
                                Button(
                                    onClick = onSaveToGallery,
                                    shape = MaterialTheme.shapes.small,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldSuccessDark,
                                        contentColor = Obsidian950,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("zero_key_save_gallery_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoLibrary,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.zero_key_pipeline_save_gallery_btn),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenTimeline,
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, Gold400),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("zero_key_open_timeline_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VideoSettings,
                                    contentDescription = null,
                                    tint = Gold400,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.zero_key_pipeline_open_timeline_btn),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Gold300,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            if (failed != null) {
                Surface(
                    color = CrimsonTintDark,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = failed.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonErrorDark,
                        )
                        TextButton(
                            onClick = onOpenManualGeminiClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("zero_key_failed_manual_gemini_btn"),
                        ) {
                            Text(
                                text = stringResource(R.string.open_manual_gemini_fallback_btn),
                                style = MaterialTheme.typography.labelLarge,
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

@Composable
private fun InputModeTabs(
    selectedMode: InputMode,
    enabled: Boolean,
    onModeSelected: (InputMode) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            ModeTabButton(
                label = stringResource(R.string.tab_file_short),
                icon = Icons.Rounded.VideoLibrary,
                selected = selectedMode == InputMode.FILE,
                enabled = enabled,
                onClick = { onModeSelected(InputMode.FILE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tab_file_mode"),
            )
            ModeTabButton(
                label = stringResource(R.string.tab_url_short),
                icon = Icons.Rounded.Link,
                selected = selectedMode == InputMode.URL,
                enabled = enabled,
                onClick = { onModeSelected(InputMode.URL) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tab_url_mode"),
            )
            ModeTabButton(
                label = stringResource(R.string.tab_text_short),
                icon = Icons.Rounded.EditNote,
                selected = selectedMode == InputMode.TEXT,
                enabled = enabled,
                onClick = { onModeSelected(InputMode.TEXT) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("tab_text_mode"),
            )
            ModeTabButton(
                label = stringResource(R.string.tab_comic_pdf_short),
                icon = Icons.Rounded.AutoStories,
                selected = selectedMode == InputMode.COMIC_PDF,
                enabled = enabled,
                onClick = { onModeSelected(InputMode.COMIC_PDF) },
                modifier = Modifier
                    .weight(1.1f)
                    .testTag("tab_comic_pdf_mode"),
            )
        }
    }
}

@Composable
private fun ModeTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        shadowElevation = if (selected) 1.dp else 0.dp,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .minimumInteractiveComponentSize()
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Gold500 else contentColor,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FilePickerArea(
    selectedVideo: SelectedVideoInfo?,
    isInspecting: Boolean,
    isProcessing: Boolean,
    onPickClick: () -> Unit,
    onClearClick: () -> Unit,
) {
    if (selectedVideo == null) {
        val dashColor = Gold500.copy(alpha = 0.55f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                .drawBehind {
                    drawRoundRect(
                        color = dashColor,
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(14f, 10f),
                                0f,
                            ),
                        ),
                        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                    )
                }
                .clickable(enabled = !isProcessing && !isInspecting, onClick = onPickClick)
                .padding(horizontal = 18.dp, vertical = 22.dp)
                .testTag("pick_video_card"),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (isInspecting) {
                    CircularProgressIndicator(
                        color = Gold500,
                        modifier = Modifier.size(34.dp),
                        strokeWidth = 3.dp,
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Gold400.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Movie,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.pick_video_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.pick_video_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedButton(
                    onClick = onPickClick,
                    enabled = !isProcessing && !isInspecting,
                    border = BorderStroke(1.dp, Gold500),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("pick_video_button"),
                ) {
                    Text(
                        text = stringResource(R.string.pick_video_button),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    } else {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, Gold500.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("selected_video_card"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val thumb = selectedVideo.thumbnail
                    if (thumb != null) {
                        Image(
                            bitmap = thumb.asImageBitmap(),
                            contentDescription = stringResource(R.string.video_thumbnail_cd),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(76.dp, 58.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outline,
                                    RoundedCornerShape(10.dp),
                                ),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(76.dp, 58.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Obsidian950),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Movie,
                                contentDescription = null,
                                tint = Gold400,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = selectedVideo.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape,
                            ) {
                                Text(
                                    text = if (selectedVideo.durationMs > MAX_RECAP_DURATION_MS) {
                                        "${SrtFormatter.formatDurationReadable(selectedVideo.durationMs)} • Max Recap 3:00:00"
                                    } else {
                                        SrtFormatter.formatDurationReadable(selectedVideo.durationMs)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                            selectedVideo.fileSizeBytes?.let { bytes ->
                                Text(
                                    text = formatFileSize(bytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onClearClick,
                        enabled = !isProcessing,
                        modifier = Modifier.testTag("clear_video_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.clear_video_cd),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.on_device_privacy_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    OutlinedButton(
                        onClick = onPickClick,
                        enabled = !isProcessing,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text(
                            text = stringResource(R.string.change_video_button),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UrlInputArea(
    url: String,
    enabled: Boolean,
    inspectionState: UrlInspectionState,
    onUrlChange: (String) -> Unit,
    onInspectUrl: () -> Unit,
    onUseCaptionsAsText: () -> Unit,
    onSubmit: () -> Unit,
) {
    val isInspecting = inspectionState is UrlInspectionState.Loading
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = url,
            onValueChange = onUrlChange,
            enabled = enabled,
            singleLine = true,
            label = {
                Text(
                    text = stringResource(R.string.url_input_label),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            placeholder = {
                Text(
                    text = stringResource(R.string.url_input_placeholder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = null,
                    tint = Gold500,
                )
            },
            trailingIcon = {
                if (url.isNotEmpty() && enabled) {
                    IconButton(
                        onClick = { onUrlChange("") },
                        modifier = Modifier.testTag("clear_url_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.clear_url_cd),
                        )
                    }
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Gold500,
                focusedLabelColor = Gold500,
                cursorColor = Gold500,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("video_url_input"),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.url_input_helper),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedButton(
                onClick = onInspectUrl,
                enabled = enabled && !isInspecting && url.isNotBlank(),
                border = BorderStroke(1.dp, PurpleAccent400),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("inspect_url_button"),
            ) {
                if (isInspecting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(15.dp),
                        strokeWidth = 2.dp,
                        color = Gold400,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                } else {
                    Icon(
                        imageVector = Icons.Rounded.TravelExplore,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = stringResource(R.string.url_inspect_button),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Gold300,
                )
            }
        }

        AnimatedVisibility(visible = inspectionState is UrlInspectionState.Error) {
            val errMsg = (inspectionState as? UrlInspectionState.Error)?.message.orEmpty()
            Surface(
                color = CrimsonTintDark,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, CrimsonErrorDark.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("url_inspection_error"),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = CrimsonErrorDark,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = errMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite,
                    )
                }
            }
        }

        AnimatedVisibility(visible = inspectionState is UrlInspectionState.Ready) {
            val meta = (inspectionState as? UrlInspectionState.Ready)?.metadata
            if (meta != null) {
                ExtractedUrlMetadataCard(
                    metadata = meta,
                    enabled = enabled,
                    onSendToText = onUseCaptionsAsText,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExtractedUrlMetadataCard(
    metadata: ExtractedUrlMetadata,
    enabled: Boolean,
    onSendToText: () -> Unit,
) {
    val hasCaptions = metadata.captionCues.isNotEmpty() || !metadata.captionText.isNullOrBlank()
    Surface(
        color = PurpleCardElevated,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("url_metadata_card"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    color = PurpleTintDark,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, PurpleBorder),
                ) {
                    Text(
                        text = metadata.sourceKind.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                metadata.durationMs?.takeIf { it > 0L }?.let { dur ->
                    Surface(
                        color = Obsidian950,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.4f)),
                    ) {
                        Text(
                            text = if (dur > MAX_RECAP_DURATION_MS) {
                                "${SrtFormatter.formatDurationReadable(dur)} • Max Recap 3:00:00"
                            } else {
                                SrtFormatter.formatDurationReadable(dur)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Gold400,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                Surface(
                    color = if (hasCaptions) EmeraldTintDark else GoldTintDark,
                    shape = CircleShape,
                    border = BorderStroke(
                        1.dp,
                        if (hasCaptions) EmeraldSuccessDark.copy(alpha = 0.6f) else Gold500.copy(alpha = 0.5f),
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Subtitles,
                            contentDescription = null,
                            tint = if (hasCaptions) EmeraldSuccessDark else Gold300,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = if (hasCaptions) {
                                stringResource(
                                    R.string.url_captions_found,
                                    metadata.activeCaptionLanguage ?: "Auto",
                                    metadata.captionCues.size,
                                )
                            } else {
                                stringResource(R.string.url_captions_missing)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (hasCaptions) EmeraldSuccessDark else Gold300,
                        )
                    }
                }
            }

            Text(
                text = metadata.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = PureWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            metadata.authorOrSite?.takeIf { it.isNotBlank() }?.let { author ->
                Text(
                    text = author,
                    style = MaterialTheme.typography.labelSmall,
                    color = PurpleAccent300,
                )
            }

            val previewText = metadata.captionText?.takeIf { it.isNotBlank() }
                ?: metadata.description?.takeIf { it.isNotBlank() }
            if (!previewText.isNullOrBlank()) {
                Surface(
                    color = Obsidian900,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, PurpleBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = previewText.take(280) + if (previewText.length > 280) "…" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate200,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(10.dp),
                    )
                }

                TextButton(
                    onClick = onSendToText,
                    enabled = enabled,
                    modifier = Modifier
                        .align(Alignment.End)
                        .minimumInteractiveComponentSize()
                        .testTag("url_send_to_text_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.url_use_captions_as_text),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                    )
                }
            }
            if ((metadata.durationMs ?: 0L) > MAX_RECAP_DURATION_MS) {
                Surface(
                    color = GoldTintDark,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("url_15min_limit_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.msg_recap_15min_limit_warning),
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

@Composable
private fun Recap15MinLimitWarningBanner(
    originalDurationMs: Long,
    enabled: Boolean,
    onOpenEpisodeSplitter: () -> Unit,
) {
    Surface(
        color = GoldTintDark,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("recap_15min_limit_banner"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(20.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.msg_recap_15min_limit_warning),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                    )
                    Text(
                        text = "Original: ${SrtFormatter.formatDurationReadable(originalDurationMs)} -> Recap: 00:00 – 3:00:00",
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate200,
                    )
                }
            }
            OutlinedButton(
                onClick = onOpenEpisodeSplitter,
                enabled = enabled,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("recap_limit_open_splitter_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCut,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.splitter_open_shortcut_btn),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Gold300,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ComicPdfUploadPanel(
    state: ComicPdfStudioState,
    enabled: Boolean,
    onPickImagesClick: () -> Unit,
    onPickPdfClick: () -> Unit,
    onAspectChange: (ComicAspectMode) -> Unit,
    onSecondsPerPanelChange: (Float) -> Unit,
    onNotesChange: (String) -> Unit,
    onBuildVideoClick: () -> Unit,
    onClearClick: () -> Unit,
) {
    Surface(
        color = Obsidian950,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = 1.2.dp,
            color = if (state.builtVideoInfo != null) EmeraldSuccessDark.copy(alpha = 0.7f) else Gold400.copy(alpha = 0.55f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("comic_pdf_upload_panel"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoStories,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.comic_pdf_card_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                }
                if (state.panelCount > 0 || state.builtVideoInfo != null) {
                    TextButton(
                        onClick = onClearClick,
                        enabled = enabled && !state.isBuildingVideo,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("comic_pdf_clear_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.comic_pdf_clear_btn),
                            style = MaterialTheme.typography.labelMedium,
                            color = CrimsonErrorDark,
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.comic_pdf_card_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = Slate200,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onPickImagesClick,
                    enabled = enabled && !state.isLoadingPanels && !state.isBuildingVideo,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PurpleTintDark,
                        contentColor = PureWhite,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("comic_pick_images_button"),
                ) {
                    Text(
                        text = stringResource(R.string.comic_pdf_pick_images_btn),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = onPickPdfClick,
                    enabled = enabled && !state.isLoadingPanels && !state.isBuildingVideo,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.2.dp, Gold400.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("comic_pick_pdf_button"),
                ) {
                    Text(
                        text = stringResource(R.string.comic_pdf_pick_pdf_btn),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (state.isLoadingPanels) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = Gold400,
                    trackColor = PurpleCardElevated,
                )
            }

            if (state.previewPanelBitmaps.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    itemsIndexed(state.previewPanelBitmaps) { idx, bmp ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Gold400.copy(alpha = 0.5f)),
                            color = Obsidian900,
                        ) {
                            Box {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Panel ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(width = 64.dp, height = 88.dp),
                                )
                                Surface(
                                    color = Obsidian950.copy(alpha = 0.8f),
                                    shape = RoundedCornerShape(bottomEnd = 6.dp),
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Gold300,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Aspect ratio & pacing controls
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.comic_pdf_aspect_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate400,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ComicAspectMode.entries.forEach { mode ->
                            val selected = state.aspectMode == mode
                            Surface(
                                color = if (selected) GoldTintDark else PurpleCardElevated,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .minimumInteractiveComponentSize()
                                    .clickable(enabled = enabled && !state.isBuildingVideo) {
                                        onAspectChange(mode)
                                    }
                                    .testTag("comic_aspect_${mode.name}"),
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Gold300 else Slate200,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.comic_pdf_pace_label, state.secondsPerPanel),
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate200,
                    )
                    Slider(
                        value = state.secondsPerPanel,
                        onValueChange = onSecondsPerPanelChange,
                        valueRange = 2.5f..7.0f,
                        enabled = enabled && !state.isBuildingVideo,
                        colors = SliderDefaults.colors(
                            thumbColor = Gold400,
                            activeTrackColor = Gold400,
                            inactiveTrackColor = PurpleCardElevated,
                        ),
                        modifier = Modifier.testTag("comic_panel_pace_slider"),
                    )
                }

                OutlinedTextField(
                    value = state.extraContextNotes,
                    onValueChange = onNotesChange,
                    enabled = enabled && !state.isBuildingVideo,
                    label = {
                        Text(
                            text = stringResource(R.string.comic_pdf_notes_label),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.comic_pdf_notes_placeholder),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Gold400,
                        unfocusedBorderColor = PurpleBorder,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        focusedLabelColor = Gold300,
                        unfocusedLabelColor = Slate400,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("comic_notes_input"),
                )

                Button(
                    onClick = onBuildVideoClick,
                    enabled = enabled && !state.isBuildingVideo,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.builtVideoInfo != null) EmeraldSuccessDark else Gold400,
                        contentColor = Obsidian950,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("comic_build_video_button"),
                ) {
                    if (state.isBuildingVideo) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Obsidian950,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                R.string.comic_pdf_building_btn,
                                (state.buildProgress * 100f).toInt(),
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MovieCreation,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.comic_pdf_build_video_btn, state.panelCount),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            state.builtVideoInfo?.let { built ->
                Surface(
                    color = EmeraldTintDark,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("comic_video_ready_badge"),
                ) {
                    Text(
                        text = stringResource(
                            R.string.comic_pdf_ready_badge,
                            SrtFormatter.formatDurationReadable(built.durationMs),
                            state.panelCount,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldSuccessDark,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            state.errorMessage?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.labelSmall,
                    color = CrimsonErrorDark,
                )
            }
        }
    }
}

@Composable
private fun TextScriptInputArea(
    text: String,
    enabled: Boolean,
    onTextChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(
            value = text,
            onValueChange = onTextChange,
            enabled = enabled,
            minLines = 4,
            maxLines = 8,
            label = {
                Text(
                    text = stringResource(R.string.text_input_label),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            placeholder = {
                Text(
                    text = stringResource(R.string.text_input_placeholder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                )
            },
            shape = MaterialTheme.shapes.medium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Gold400,
                focusedLabelColor = Gold400,
                cursorColor = Gold400,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("text_script_input"),
        )
        Text(
            text = stringResource(R.string.long_form_long_text_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LongFormTranslationConfigBar(
    targetLanguage: RecapTargetLanguage,
    chunkWindowMinutes: Int,
    enabled: Boolean,
    onSelectTargetLanguage: (RecapTargetLanguage) -> Unit,
    onSelectChunkWindowMinutes: (Int) -> Unit,
    onOpenEpisodeSplitter: () -> Unit = {},
) {
    Surface(
        color = Obsidian950,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("long_form_translation_bar"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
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
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.long_form_target_lang_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                }
                Surface(
                    color = GoldTintDark,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.5f)),
                ) {
                    Text(
                        text = stringResource(R.string.long_form_badge),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RecapTargetLanguage.entries.forEach { lang ->
                    val selected = lang == targetLanguage
                    Surface(
                        color = if (selected) GoldTintDark else PurpleCardElevated,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
                        modifier = Modifier
                            .clip(CircleShape)
                            .minimumInteractiveComponentSize()
                            .clickable(enabled = enabled) { onSelectTargetLanguage(lang) }
                            .testTag("target_language_chip_${lang.name}"),
                    ) {
                        Text(
                            text = lang.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Gold300 else Slate200,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.long_form_chunk_window_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        4 to stringResource(R.string.long_form_chunk_4m),
                        5 to stringResource(R.string.long_form_chunk_5m),
                        7 to stringResource(R.string.long_form_chunk_7m),
                        8 to stringResource(R.string.long_form_chunk_8m),
                        10 to stringResource(R.string.long_form_chunk_10m),
                        15 to stringResource(R.string.long_form_chunk_15m),
                    ).forEach { (mins, label) ->
                        val active = chunkWindowMinutes == mins
                        Surface(
                            color = if (active) PurpleTintDark else PurpleCardElevated,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, if (active) PurpleAccent400 else PurpleBorder),
                            modifier = Modifier
                                .clip(CircleShape)
                                .minimumInteractiveComponentSize()
                                .clickable(enabled = enabled) { onSelectChunkWindowMinutes(mins) }
                                .testTag("chunk_window_chip_$mins"),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) PureWhite else Slate400,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenEpisodeSplitter,
                enabled = enabled,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, Gold400.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("upload_open_splitter_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCut,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.splitter_open_shortcut_btn),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Gold300,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ViralScriptPreConfigBar(
    config: ViralScriptConfig,
    enabled: Boolean,
    onSelectTone: (ScriptNarrativeTone) -> Unit,
    onToggleHookBoost: (Boolean) -> Unit,
    onToggleOutro: (Boolean) -> Unit,
    onBibleChange: (String) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Surface(
        color = Obsidian950,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("viral_script_pre_config_bar"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable(enabled = enabled) { expanded = !expanded }
                    .minimumInteractiveComponentSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Psychology,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.viral_upload_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = "${config.narrativeTone.shortLabel} (${config.narrativeTone.burmeseLabel})",
                            style = MaterialTheme.typography.labelSmall,
                            color = Gold300,
                        )
                    }
                }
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
                            text = stringResource(R.string.viral_upload_badge),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = Slate400,
                    )
                }
            }

            // Always show quick tone pills for 1-tap switching before recap generation
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ScriptNarrativeTone.entries.forEach { tone ->
                    val selected = tone == config.narrativeTone
                    Surface(
                        color = if (selected) GoldTintDark else PurpleCardElevated,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
                        modifier = Modifier
                            .clip(CircleShape)
                            .minimumInteractiveComponentSize()
                            .clickable(enabled = enabled) { onSelectTone(tone) }
                            .testTag("pre_tone_chip_${tone.name}"),
                    ) {
                        Text(
                            text = "${tone.shortLabel} • ${tone.burmeseLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Gold300 else Slate200,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.viral_upload_hook_boost),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate200,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = config.enableOpeningHookBoost,
                            onCheckedChange = onToggleHookBoost,
                            enabled = enabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Obsidian950,
                                checkedTrackColor = Gold400,
                            ),
                            modifier = Modifier.testTag("viral_hook_boost_switch"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.viral_upload_outro_boost),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate200,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = config.includeCliffhangerOutro,
                            onCheckedChange = onToggleOutro,
                            enabled = enabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Obsidian950,
                                checkedTrackColor = Gold400,
                            ),
                            modifier = Modifier.testTag("viral_outro_boost_switch"),
                        )
                    }

                    OutlinedTextField(
                        value = config.characterBibleNotes,
                        onValueChange = onBibleChange,
                        enabled = enabled,
                        minLines = 1,
                        maxLines = 3,
                        label = {
                            Text(
                                text = stringResource(R.string.viral_upload_bible_label),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
                        placeholder = {
                            Text(
                                text = stringResource(R.string.viral_upload_bible_placeholder),
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate400,
                            )
                        },
                        shape = MaterialTheme.shapes.small,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Gold400,
                            focusedLabelColor = Gold400,
                            unfocusedTextColor = PureWhite,
                            focusedTextColor = PureWhite,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("viral_character_bible_input"),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TurboSpeedConfigBar(
    config: TurboPipelineConfig,
    enabled: Boolean,
    onSelectPreset: (RecapSpeedPreset) -> Unit,
    onToggleVad: (Boolean) -> Unit,
    onToggleFastCut: (Boolean) -> Unit,
    onToggleParallelTts: (Boolean) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Surface(
        color = Obsidian950,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = 1.dp,
            color = if (config.isParallelEnabled) EmeraldSuccessDark.copy(alpha = 0.55f) else PurpleBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("turbo_speed_config_bar"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable(enabled = enabled) { expanded = !expanded }
                    .minimumInteractiveComponentSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = EmeraldSuccessDark,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.turbo_speed_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = stringResource(R.string.turbo_speed_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = if (config.isParallelEnabled) EmeraldTintDark else PurpleTintDark,
                        shape = CircleShape,
                        border = BorderStroke(
                            1.dp,
                            if (config.isParallelEnabled) EmeraldSuccessDark.copy(alpha = 0.6f) else PurpleBorder,
                        ),
                    ) {
                        Text(
                            text = config.speedPreset.badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (config.isParallelEnabled) EmeraldSuccessDark else Slate200,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = Slate400,
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                RecapSpeedPreset.entries.forEach { preset ->
                    val selected = preset == config.speedPreset
                    Surface(
                        color = if (selected) EmeraldTintDark else PurpleCardElevated,
                        shape = CircleShape,
                        border = BorderStroke(
                            1.dp,
                            if (selected) EmeraldSuccessDark else PurpleBorder,
                        ),
                        modifier = Modifier
                            .clip(CircleShape)
                            .minimumInteractiveComponentSize()
                            .clickable(enabled = enabled) { onSelectPreset(preset) }
                            .testTag("turbo_preset_${preset.name}"),
                    ) {
                        Text(
                            text = "${preset.label} • ${preset.badge}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) EmeraldSuccessDark else Slate200,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.turbo_speed_vad_toggle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate200,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = config.enableVadSilenceSkip,
                            onCheckedChange = onToggleVad,
                            enabled = enabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Obsidian950,
                                checkedTrackColor = EmeraldSuccessDark,
                            ),
                            modifier = Modifier.testTag("turbo_vad_switch"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.turbo_speed_fastcut_toggle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate200,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = config.enableFastKeyframeCut,
                            onCheckedChange = onToggleFastCut,
                            enabled = enabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Obsidian950,
                                checkedTrackColor = EmeraldSuccessDark,
                            ),
                            modifier = Modifier.testTag("turbo_fastcut_switch"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.turbo_speed_parallel_tts_toggle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate200,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = config.enableParallelNeuralTts,
                            onCheckedChange = onToggleParallelTts,
                            enabled = enabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Obsidian950,
                                checkedTrackColor = EmeraldSuccessDark,
                            ),
                            modifier = Modifier.testTag("turbo_parallel_tts_switch"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SectionTitleHeader(
    stepLabel: String,
    title: String,
    subtitle: String? = null,
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(Obsidian950)
                .border(1.5.dp, Gold400, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stepLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Gold400,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) {
        String.format(java.util.Locale.US, "%.1f MB", mb)
    } else {
        val kb = (bytes / 1024L).coerceAtLeast(1L)
        "$kb KB"
    }
}
