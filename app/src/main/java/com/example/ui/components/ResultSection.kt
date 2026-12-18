package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ApiKeyConfigState
import com.example.data.ApiKeySource
import com.example.data.NaraVoiceDownloadState
import com.example.data.SrtFormatter
import com.example.model.AudioOutputUiState
import com.example.model.AudioVideoSyncConfig
import com.example.model.AutoDisclaimerConfig
import com.example.model.AutoHighlightConfig
import com.example.model.AutoHighlightUiState
import com.example.model.BgmMixerConfig
import com.example.model.BurmeseVoiceProfile
import com.example.model.CapCutCaptionPreset
import com.example.model.ClimaxIntroPlan
import com.example.model.ClonedVoiceEntry
import com.example.model.ContentSegment
import com.example.model.CopyrightShieldConfig
import com.example.model.DeviceSaveState
import com.example.model.DollarSafeConfig
import com.example.model.DollarSafeReport
import com.example.model.DubbingLanguage
import com.example.model.FairUsePlatformTarget
import com.example.model.GeminiTextGenerationStyle
import com.example.model.GeminiTextUiState
import com.example.model.HighlightClipLength
import com.example.model.HighlightMoment
import com.example.model.MultiLangDubbingUiState
import com.example.model.MuxExportState
import com.example.model.NeuralVoiceConfig
import com.example.model.NeuralVoiceEngineType
import com.example.model.NeuralVoicePreset
import com.example.model.NeuralVoicePresets
import com.example.model.PacingMismatchStrategy
import com.example.model.RecapResult
import com.example.model.ScriptNarrativeTone
import com.example.model.SelectedVideoInfo
import com.example.model.SmartFairUseConfig
import com.example.model.SmartFairUseReport
import com.example.model.SocialKitUiState
import com.example.model.SocialPlatformPreset
import com.example.model.SrtCue
import com.example.model.SubtitleStyleConfig
import com.example.model.SyncTimelineReport
import com.example.model.TtsPlaybackState
import com.example.model.VideoUpscaleTarget
import com.example.model.ViralScriptConfig
import com.example.model.ViralScriptUiState
import com.example.ui.theme.CrimsonErrorDark
import com.example.ui.theme.CrimsonTintDark
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.EmeraldTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.Gold500
import com.example.ui.theme.GoldTintDark
import com.example.ui.theme.Obsidian700
import com.example.ui.theme.Obsidian800
import com.example.ui.theme.Obsidian900
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleAccent300
import com.example.ui.theme.PurpleAccent400
import com.example.ui.theme.PurpleAccent500
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCardElevated
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultSection(
    result: RecapResult?,
    selectedVideo: SelectedVideoInfo?,
    selectedVoice: BurmeseVoiceProfile,
    ttsState: TtsPlaybackState,
    showSrtPreview: Boolean,
    isSavedToWatchlist: Boolean,
    watchlistCount: Int,
    syncConfig: AudioVideoSyncConfig,
    syncReport: SyncTimelineReport?,
    muxExportState: MuxExportState,
    syncedVoiceWavPath: String?,
    playheadMs: Long,
    isTimelinePlaying: Boolean,
    activeSyncedCue: SrtCue?,
    onSelectVoice: (BurmeseVoiceProfile) -> Unit,
    onToggleListen: () -> Unit,
    onSelectPacingStrategy: (PacingMismatchStrategy) -> Unit,
    onToggleDucking: (Boolean) -> Unit,
    onDuckedGainChange: (Float) -> Unit,
    onVoiceGainChange: (Float) -> Unit,
    onOffsetChangeMs: (Long) -> Unit,
    onToggleSubtitleTrack: (Boolean) -> Unit,
    onPlayheadChange: (Long) -> Unit,
    onToggleTimelinePlay: (Boolean) -> Unit,
    onTimelineTickCueCheck: (Long) -> Unit,
    onPrepareSyncedVoice: () -> Unit,
    onMuxSyncedMp4: () -> Unit,
    onSaveMuxedMp4: () -> Unit,
    onCopyScript: (String) -> Unit,
    onDownloadSrt: () -> Unit,
    onSaveToWatchlist: () -> Unit,
    onOpenWatchlist: () -> Unit,
    onToggleSrtPreview: () -> Unit,
    onReset: () -> Unit,
    disclaimerConfig: AutoDisclaimerConfig = AutoDisclaimerConfig(),
    muxSaveState: DeviceSaveState = DeviceSaveState.Idle,
    onSaveMuxedToGallery: () -> Unit = {},
    onToggleDisclaimer: (Boolean) -> Unit = {},
    onUpdateDisclaimerText: (String) -> Unit = {},
    onResetDisclaimer: () -> Unit = {},
    onOpenApiKeySettings: () -> Unit = {},
    onOpenTimelineEditor: () -> Unit = {},
    apiKeyState: ApiKeyConfigState = ApiKeyConfigState(),
    segmentSourceDraft: String = "",
    segmentTargetCount: Int = 0,
    contentSegments: List<ContentSegment> = emptyList(),
    onSegmentSourceDraftChange: (String) -> Unit = {},
    onSelectSegmentCount: (Int) -> Unit = {},
    onSplitContentIntoSegments: () -> Unit = {},
    onSpeakSegment: (ContentSegment) -> Unit = {},
    onNotifySegmentsCopied: () -> Unit = {},
    ttsSpeechRate: Float = 1.0f,
    ttsPitch: Float = 1.0f,
    audioOutputState: AudioOutputUiState = AudioOutputUiState.Idle,
    onTtsSpeechRateChange: (Float) -> Unit = {},
    onTtsPitchChange: (Float) -> Unit = {},
    isGeneratedAudioPlaying: Boolean = false,
    onGenerateAudioWav: () -> Unit = {},
    onTogglePlayGeneratedAudio: () -> Unit = {},
    onSaveGeneratedAudioWav: () -> Unit = {},
    onSaveGeneratedAudioMp3: () -> Unit = {},
    geminiPrompt: String = "",
    geminiStyle: GeminiTextGenerationStyle = GeminiTextGenerationStyle.RECAP_SCRIPT,
    geminiIncludeContext: Boolean = true,
    geminiTextState: GeminiTextUiState = GeminiTextUiState.Idle,
    onGeminiPromptChange: (String) -> Unit = {},
    onSelectGeminiStyle: (GeminiTextGenerationStyle) -> Unit = {},
    onToggleGeminiContext: (Boolean) -> Unit = {},
    onGenerateTextWithGemini: () -> Unit = {},
    onApplyGeminiTextToSegments: () -> Unit = {},
    onSpeakGeminiText: () -> Unit = {},
    editableCues: List<SrtCue> = emptyList(),
    isInlineEditMode: Boolean = false,
    hasScriptEdits: Boolean = false,
    rewritingCueIndex: Int? = null,
    onToggleInlineEditMode: () -> Unit = {},
    onUpdateInlineCueText: (Int, String) -> Unit = { _, _ -> },
    onNudgeInlineCueTiming: (Int, Long, Long) -> Unit = { _, _, _ -> },
    onSetExactInlineCueTiming: (Int, Long, Long) -> Unit = { _, _, _ -> },
    onShiftAllInlineCues: (Long) -> Unit = {},
    onInsertInlineCueAfter: (Int) -> Unit = {},
    onDeleteInlineCue: (Int) -> Unit = {},
    onSplitInlineCue: (Int) -> Unit = {},
    onResetInlineScriptEdits: () -> Unit = {},
    onSpeakInlineCue: (String) -> Unit = {},
    onAiPolishInlineCue: (Int) -> Unit = {},
    selectedSocialPlatform: SocialPlatformPreset = SocialPlatformPreset.YOUTUBE_LONG,
    socialKitState: SocialKitUiState = SocialKitUiState.Idle,
    onSelectSocialPlatform: (SocialPlatformPreset) -> Unit = {},
    onGenerateSocialKit: () -> Unit = {},
    onSpeakSocialHook: (String) -> Unit = {},
    onOpenThumbnailMaker: () -> Unit = {},
    onSaveProjectDraft: () -> Unit = {},
    onUpdateBgm: ((BgmMixerConfig) -> BgmMixerConfig) -> Unit = {},
    onPickBgmFile: () -> Unit = {},
    onClearBgmFile: () -> Unit = {},
    onResetBgm: () -> Unit = {},
    onUseCreatorSampleBgm: (() -> Unit)? = null,
    viralScriptConfig: ViralScriptConfig = ViralScriptConfig(),
    viralScriptState: ViralScriptUiState = ViralScriptUiState.Idle,
    isRewritingFullScript: Boolean = false,
    onSelectViralTone: (ScriptNarrativeTone) -> Unit = {},
    onAnalyzeViralHooks: () -> Unit = {},
    onRewriteFullScriptWithTone: () -> Unit = {},
    onApplyOpeningHook: (String) -> Unit = {},
    onAppendCliffhangerOutro: (String) -> Unit = {},
    neuralVoiceConfig: NeuralVoiceConfig = NeuralVoiceConfig(),
    onSelectNeuralEngine: (NeuralVoiceEngineType) -> Unit = {},
    onSelectEdgeVoice: (String) -> Unit = {},
    onSelectStrictEdgeVoice: (String) -> Unit = onSelectEdgeVoice,
    onToggleStrictEdgeListen: () -> Unit = onToggleListen,
    onSelectGeminiVoice: (String) -> Unit = {},
    onSelectAzureVoice: (String) -> Unit = {},
    onSelectElevenLabsVoice: (String) -> Unit = {},
    onSelectFishReferenceId: (String) -> Unit = {},
    onSelectOpenAiVoice: (String) -> Unit = {},
    onPreviewVoiceSample: () -> Unit = {},
    onSelectPresetAndPreview: ((NeuralVoicePreset) -> Unit)? = null,
    onToggleVoiceCompressor: (Boolean) -> Unit = {},
    onVoiceCompressorStrengthChange: (Float) -> Unit = {},
    onToggleVoiceDeEsser: (Boolean) -> Unit = {},
    onVoiceDeEsserStrengthChange: (Float) -> Unit = {},
    onToggleVoiceReality: (Boolean) -> Unit = {},
    onBreathingRealismChange: (Float) -> Unit = {},
    onEmotionExpressivenessChange: (Float) -> Unit = {},
    onSelectEmotionPreset: (com.example.model.EmotionRealityPreset) -> Unit = {},
    naraDownloadStates: Map<String, NaraVoiceDownloadState> = emptyMap(),
    onSelectNaraVoice: (String) -> Unit = {},
    onDownloadNaraVoice: (String) -> Unit = {},
    onCancelNaraDownload: (String) -> Unit = {},
    voiceVarietyCastEnabled: Boolean = false,
    onToggleVoiceVarietyCast: (Boolean) -> Unit = {},
    smartFairUseConfig: SmartFairUseConfig = SmartFairUseConfig(),
    smartFairUseReport: SmartFairUseReport = SmartFairUseReport(),
    onSelectFairUsePlatform: (FairUsePlatformTarget) -> Unit = {},
    onUpdateFairUseWorkTitle: (String) -> Unit = {},
    onUpdateFairUseCreator: (String) -> Unit = {},
    onAutoFixSmartFairUse: () -> Unit = {},
    onApplySmartDisclaimer: (String) -> Unit = {},
    autoHighlightConfig: AutoHighlightConfig = AutoHighlightConfig(),
    autoHighlightState: AutoHighlightUiState = AutoHighlightUiState.Idle,
    onSelectHighlightClipLength: (HighlightClipLength) -> Unit = {},
    onScanHighlights: () -> Unit = {},
    onToggleHighlightSelection: (String) -> Unit = {},
    onJumpToHighlight: (HighlightMoment) -> Unit = {},
    onSendHighlightsToTimeline: () -> Unit = {},
    onToggleBackgroundBoost: (Boolean) -> Unit = {},
    onBackgroundBoostGainChange: (Float) -> Unit = {},
    onEnvelopeFadeMsChange: (Long) -> Unit = {},
    onOriginalPitchShiftChange: (Float) -> Unit = {},
    onToggleOriginalAntiFingerprintEq: (Boolean) -> Unit = {},
    onCancelMuxExport: () -> Unit = {},
    activeClimaxIntroPlan: ClimaxIntroPlan? = null,
    onToggleAutoClimaxIntro: () -> Unit = {},
    subtitleStyle: SubtitleStyleConfig = SubtitleStyleConfig(),
    onApplyQuickKaraokePreset: (CapCutCaptionPreset) -> Unit = {},
    onToggleBurnKaraokeInMp4: (Boolean) -> Unit = {},
    onSelectClonedVoice: ((ClonedVoiceEntry) -> Unit)? = null,
    dollarSafeConfig: DollarSafeConfig = DollarSafeConfig(),
    dollarSafeReport: DollarSafeReport = DollarSafeReport(),
    onToggleDollarSafe: (Boolean) -> Unit = {},
    onToggleDollarSafeBeep: (Boolean) -> Unit = {},
    onToggleDollarSafeSubs: (Boolean) -> Unit = {},
    onToggleDollarSafeBlood: (Boolean) -> Unit = {},
    onDollarSafeBloodStrengthChange: (Float) -> Unit = {},
    onScanDollarSafe: () -> Unit = {},
    onApplyDollarSafeToScript: () -> Unit = {},
    selectedDubLanguages: Set<DubbingLanguage> = setOf(DubbingLanguage.BURMESE, DubbingLanguage.ENGLISH),
    useDubCulturalSlang: Boolean = true,
    multiLangDubbingState: MultiLangDubbingUiState = MultiLangDubbingUiState.Idle,
    onToggleDubLanguage: (DubbingLanguage) -> Unit = {},
    onToggleDubCulturalSlang: (Boolean) -> Unit = {},
    onGenerateMultiLangDubs: () -> Unit = {},
    onTogglePlayDub: (DubbingLanguage) -> Unit = {},
    onSaveDubWav: (DubbingLanguage) -> Unit = {},
    onSaveDubSrt: (DubbingLanguage) -> Unit = {},
    onMuxDubMp4: (DubbingLanguage) -> Unit = {},
    copyrightShieldConfig: CopyrightShieldConfig = CopyrightShieldConfig(),
    isExtractingSfxPreview: Boolean = false,
    isPlayingSfxPreview: Boolean = false,
    onToggleVocalRemover: (Boolean) -> Unit = {},
    onVocalRemoverStrengthChange: (Float) -> Unit = {},
    onTogglePreviewSfxStem: () -> Unit = {},
    onToggleCinemaParallax: (Boolean) -> Unit = {},
    onCinemaParallaxStrengthChange: (Float) -> Unit = {},
    onToggleSmooth60Fps: (Boolean) -> Unit = {},
    onToggleAiSuperRes: (Boolean) -> Unit = {},
    onSuperResStrengthChange: (Float) -> Unit = {},
    onDeblockStrengthChange: (Float) -> Unit = {},
    onSelectUpscaleTarget: (VideoUpscaleTarget) -> Unit = {},
    showReturnToSplitterButton: Boolean = false,
    onReturnToEpisodeSplitter: () -> Unit = {},
    onOpenVoiceBatchStudio: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("result_section"),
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
                stepLabel = stringResource(R.string.section_result_step),
                title = stringResource(R.string.section_result_title),
            )

            if (showReturnToSplitterButton) {
                OutlinedButton(
                    onClick = onReturnToEpisodeSplitter,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.2.dp, Gold400.copy(alpha = 0.75f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PurpleTintDark.copy(alpha = 0.5f),
                        contentColor = Gold300,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("result_return_to_splitter_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCut,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.result_return_to_splitter_btn),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                    )
                }
            }

            if (result == null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("result_empty_state"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Subtitles,
                                contentDescription = null,
                                tint = Gold500,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Text(
                            text = stringResource(R.string.result_empty_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.result_empty_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Gemini Text Output / Generation Studio
                GeminiTextStudioPanel(
                    apiKeyState = apiKeyState,
                    prompt = geminiPrompt,
                    selectedStyle = geminiStyle,
                    includeContext = geminiIncludeContext,
                    hasContextAvailable = segmentSourceDraft.isNotBlank(),
                    state = geminiTextState,
                    selectedVoice = selectedVoice,
                    ttsState = ttsState,
                    onSelectVoice = onSelectVoice,
                    onSelectEdgeVoice = onSelectStrictEdgeVoice,
                    onPromptChange = onGeminiPromptChange,
                    onSelectStyle = onSelectGeminiStyle,
                    onToggleIncludeContext = onToggleGeminiContext,
                    onGenerateClick = onGenerateTextWithGemini,
                    onCopyOutput = onCopyScript,
                    onSendToSegments = onApplyGeminiTextToSegments,
                    onSpeakOutput = onSpeakGeminiText,
                    onOpenApiKeySettings = onOpenApiKeySettings,
                )

                // Content Segments / Chapters Splitter
                ContentSegmentsPanel(
                    sourceDraft = segmentSourceDraft,
                    targetPartCount = segmentTargetCount,
                    segments = contentSegments,
                    onSourceDraftChange = onSegmentSourceDraftChange,
                    onSelectTargetCount = onSelectSegmentCount,
                    onSplitClick = onSplitContentIntoSegments,
                    onCopySegment = onCopyScript,
                    onCopyAllSegments = { combined ->
                        onCopyScript(combined)
                        onNotifySegmentsCopied()
                    },
                    onSpeakSegment = onSpeakSegment,
                )

                // Audio Output / TTS Generation Controls
                TtsListenPanel(
                    selectedVoice = selectedVoice,
                    ttsState = ttsState,
                    speechRate = ttsSpeechRate,
                    pitch = ttsPitch,
                    audioOutputState = audioOutputState,
                    isGeneratedAudioPlaying = isGeneratedAudioPlaying,
                    canPlayOrGenerate = segmentSourceDraft.isNotBlank() ||
                        contentSegments.isNotEmpty() ||
                        geminiTextState is GeminiTextUiState.Ready,
                    neuralVoiceConfig = neuralVoiceConfig,
                    onSelectVoice = onSelectVoice,
                    onToggleListen = onToggleListen,
                    onSpeechRateChange = onTtsSpeechRateChange,
                    onPitchChange = onTtsPitchChange,
                    onGenerateAudioWav = onGenerateAudioWav,
                    onTogglePlayGeneratedAudio = onTogglePlayGeneratedAudio,
                    onSaveAudioWav = onSaveGeneratedAudioWav,
                    onSaveAudioMp3 = onSaveGeneratedAudioMp3,
                    onSelectNeuralEngine = onSelectNeuralEngine,
                    onSelectEdgeVoice = onSelectEdgeVoice,
                    onSelectGeminiVoice = onSelectGeminiVoice,
                    onSelectAzureVoice = onSelectAzureVoice,
                    onSelectElevenLabsVoice = onSelectElevenLabsVoice,
                    onSelectFishReferenceId = onSelectFishReferenceId,
                    onSelectOpenAiVoice = onSelectOpenAiVoice,
                    onPreviewVoiceSample = onPreviewVoiceSample,
                    onSelectPresetAndPreview = onSelectPresetAndPreview,
                    onToggleVoiceCompressor = onToggleVoiceCompressor,
                    onVoiceCompressorStrengthChange = onVoiceCompressorStrengthChange,
                    onToggleVoiceDeEsser = onToggleVoiceDeEsser,
                    onVoiceDeEsserStrengthChange = onVoiceDeEsserStrengthChange,
                    onToggleVoiceReality = onToggleVoiceReality,
                    onBreathingRealismChange = onBreathingRealismChange,
                    onEmotionExpressivenessChange = onEmotionExpressivenessChange,
                    onSelectEmotionPreset = onSelectEmotionPreset,
                    naraDownloadStates = naraDownloadStates,
                    onSelectNaraVoice = onSelectNaraVoice,
                    onDownloadNaraVoice = onDownloadNaraVoice,
                    onCancelNaraDownload = onCancelNaraDownload,
                    voiceVarietyCastEnabled = voiceVarietyCastEnabled,
                    onToggleVoiceVarietyCast = onToggleVoiceVarietyCast,
                    onOpenVoiceSettings = onOpenApiKeySettings,
                    onOpenVoiceBatchStudio = onOpenVoiceBatchStudio,
                )
            } else {
                if (result.isTruncatedAtMaxLimit) {
                    Surface(
                        color = GoldTintDark,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("result_15min_limit_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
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
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = result.limitNoticeMessage
                                        ?: stringResource(R.string.msg_recap_15min_limit_warning),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Gold300,
                                )
                                Text(
                                    text = "${SrtFormatter.formatDurationReadable(result.sourceOriginalDurationMs)} -> ${SrtFormatter.formatDurationReadable(result.durationMs)} Recap",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Slate200,
                                )
                            }
                        }
                    }
                }

                // Notice when Firebase AI Logic is not yet connected
                if (result.isDemoOutput) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, Gold500.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("firebase_demo_notice"),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = stringResource(R.string.demo_notice_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = stringResource(R.string.demo_notice_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                TextButton(
                                    onClick = onOpenApiKeySettings,
                                    modifier = Modifier.testTag("demo_open_api_keys_button"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.demo_notice_open_keys_btn),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Gold500,
                                    )
                                }
                            }
                        }
                    }
                }

                // Listen / Text-to-Speech & Audio Output Generation Card
                TtsListenPanel(
                    selectedVoice = selectedVoice,
                    ttsState = ttsState,
                    speechRate = ttsSpeechRate,
                    pitch = ttsPitch,
                    audioOutputState = audioOutputState,
                    isGeneratedAudioPlaying = isGeneratedAudioPlaying,
                    canPlayOrGenerate = result.paragraphs.isNotEmpty(),
                    neuralVoiceConfig = neuralVoiceConfig,
                    onSelectVoice = onSelectVoice,
                    onToggleListen = onToggleListen,
                    onSpeechRateChange = onTtsSpeechRateChange,
                    onPitchChange = onTtsPitchChange,
                    onGenerateAudioWav = onGenerateAudioWav,
                    onTogglePlayGeneratedAudio = onTogglePlayGeneratedAudio,
                    onSaveAudioWav = onSaveGeneratedAudioWav,
                    onSaveAudioMp3 = onSaveGeneratedAudioMp3,
                    onSelectNeuralEngine = onSelectNeuralEngine,
                    onSelectEdgeVoice = onSelectEdgeVoice,
                    onSelectGeminiVoice = onSelectGeminiVoice,
                    onSelectAzureVoice = onSelectAzureVoice,
                    onSelectElevenLabsVoice = onSelectElevenLabsVoice,
                    onSelectFishReferenceId = onSelectFishReferenceId,
                    onSelectOpenAiVoice = onSelectOpenAiVoice,
                    onPreviewVoiceSample = onPreviewVoiceSample,
                    onSelectPresetAndPreview = onSelectPresetAndPreview,
                    onToggleVoiceCompressor = onToggleVoiceCompressor,
                    onVoiceCompressorStrengthChange = onVoiceCompressorStrengthChange,
                    onToggleVoiceDeEsser = onToggleVoiceDeEsser,
                    onVoiceDeEsserStrengthChange = onVoiceDeEsserStrengthChange,
                    onToggleVoiceReality = onToggleVoiceReality,
                    onBreathingRealismChange = onBreathingRealismChange,
                    onEmotionExpressivenessChange = onEmotionExpressivenessChange,
                    onSelectEmotionPreset = onSelectEmotionPreset,
                    naraDownloadStates = naraDownloadStates,
                    onSelectNaraVoice = onSelectNaraVoice,
                    onDownloadNaraVoice = onDownloadNaraVoice,
                    onCancelNaraDownload = onCancelNaraDownload,
                    voiceVarietyCastEnabled = voiceVarietyCastEnabled,
                    onToggleVoiceVarietyCast = onToggleVoiceVarietyCast,
                    onOpenVoiceSettings = onOpenApiKeySettings,
                    onOpenVoiceBatchStudio = onOpenVoiceBatchStudio,
                )

                // Word-by-Word Viral Karaoke Subtitles Quick Card (#2)
                WordByWordViralKaraokeQuickCard(
                    subtitleStyle = subtitleStyle,
                    burnInMp4Enabled = syncConfig.burnKaraokeSubtitlesInMp4,
                    onSelectPreset = onApplyQuickKaraokePreset,
                    onToggleBurnInMp4 = onToggleBurnKaraokeInMp4,
                    onOpenTimelineEditor = onOpenTimelineEditor,
                )

                // YouTube Dollar-Safe Censorship Engine (#12)
                DollarSafeCensorCard(
                    config = dollarSafeConfig,
                    report = dollarSafeReport,
                    onToggleEnabled = onToggleDollarSafe,
                    onToggleBeep = onToggleDollarSafeBeep,
                    onToggleSubtitleMask = onToggleDollarSafeSubs,
                    onToggleBloodFilter = onToggleDollarSafeBlood,
                    onBloodStrengthChange = onDollarSafeBloodStrengthChange,
                    onScanScript = onScanDollarSafe,
                    onApplyCensorToScript = onApplyDollarSafeToScript,
                )

                // AI Vocal Remover (#1) & 2.5D Cinema Parallax + 60fps Boost (#6)
                VocalRemoverAndCinemaBoostCard(
                    syncConfig = syncConfig,
                    copyrightShieldConfig = copyrightShieldConfig,
                    hasVideoLoaded = selectedVideo != null,
                    isExtractingSfxPreview = isExtractingSfxPreview,
                    isPlayingSfxPreview = isPlayingSfxPreview,
                    onToggleVocalRemover = onToggleVocalRemover,
                    onVocalRemoverStrengthChange = onVocalRemoverStrengthChange,
                    onTogglePreviewSfxStem = onTogglePreviewSfxStem,
                    onToggleCinemaParallax = onToggleCinemaParallax,
                    onCinemaParallaxStrengthChange = onCinemaParallaxStrengthChange,
                    onToggleSmooth60Fps = onToggleSmooth60Fps,
                    onToggleAiSuperRes = onToggleAiSuperRes,
                    onSuperResStrengthChange = onSuperResStrengthChange,
                    onDeblockStrengthChange = onDeblockStrengthChange,
                    onSelectUpscaleTarget = onSelectUpscaleTarget,
                )

                // Global 5-Language Cultural Slang Studio (#8 & #15)
                MultiLangDubbingFactoryCard(
                    selectedLanguages = selectedDubLanguages,
                    useCulturalSlang = useDubCulturalSlang,
                    state = multiLangDubbingState,
                    hasVideoLoaded = selectedVideo != null,
                    onToggleLanguage = onToggleDubLanguage,
                    onToggleCulturalSlang = onToggleDubCulturalSlang,
                    onGenerateDubs = onGenerateMultiLangDubs,
                    onTogglePlayDub = onTogglePlayDub,
                    onSaveDubWav = onSaveDubWav,
                    onSaveDubSrt = onSaveDubSrt,
                    onMuxDubMp4 = onMuxDubMp4,
                    onCopyViralPack = { _, viralPackText ->
                        onCopyScript(viralPackText)
                    },
                )

                // Audio-Video Sync Studio (Timeline alignment, ducking, preview & MP4 muxing)
                AudioVideoSyncPanel(
                    result = result,
                    selectedVideo = selectedVideo,
                    syncConfig = syncConfig,
                    syncReport = syncReport,
                    muxExportState = muxExportState,
                    syncedVoiceWavPath = syncedVoiceWavPath,
                    playheadMs = playheadMs,
                    isTimelinePlaying = isTimelinePlaying,
                    activeSyncedCue = activeSyncedCue,
                    onSelectPacingStrategy = onSelectPacingStrategy,
                    onToggleDucking = onToggleDucking,
                    onDuckedGainChange = onDuckedGainChange,
                    onVoiceGainChange = onVoiceGainChange,
                    onOffsetChangeMs = onOffsetChangeMs,
                    onToggleSubtitleTrack = onToggleSubtitleTrack,
                    onPlayheadChange = onPlayheadChange,
                    onToggleTimelinePlay = onToggleTimelinePlay,
                    onTimelineTickCueCheck = onTimelineTickCueCheck,
                    onPrepareSyncedVoice = onPrepareSyncedVoice,
                    onMuxSyncedMp4 = onMuxSyncedMp4,
                    onSaveMuxedMp4 = onSaveMuxedMp4,
                    onSaveSyncedSrt = onDownloadSrt,
                    muxSaveState = muxSaveState,
                    onSaveMuxedToGallery = onSaveMuxedToGallery,
                    onOpenTimelineEditor = onOpenTimelineEditor,
                    onUpdateBgm = onUpdateBgm,
                    onPickBgmFile = onPickBgmFile,
                    onClearBgmFile = onClearBgmFile,
                    onResetBgm = onResetBgm,
                    onUseCreatorSampleBgm = onUseCreatorSampleBgm,
                    onToggleBackgroundBoost = onToggleBackgroundBoost,
                    onBackgroundBoostGainChange = onBackgroundBoostGainChange,
                    onEnvelopeFadeMsChange = onEnvelopeFadeMsChange,
                    onOriginalPitchShiftChange = onOriginalPitchShiftChange,
                    onToggleOriginalAntiFingerprintEq = onToggleOriginalAntiFingerprintEq,
                    onCancelMuxExport = onCancelMuxExport,
                    activeClimaxIntroPlan = activeClimaxIntroPlan,
                    onToggleAutoClimaxIntro = onToggleAutoClimaxIntro,
                )

                // Source summary strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = result.sourceTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = CircleShape,
                    ) {
                        val chunkBadge = if (result.processedChunkCount > 1) {
                            " • ${result.processedChunkCount} parts"
                        } else {
                            ""
                        }
                        Text(
                            text = "${result.targetLanguage.code} • ${SrtFormatter.formatDurationReadable(result.durationMs)}$chunkBadge • ${result.paragraphs.size} ပိုဒ်",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                val recommendedNaraVoice = if (selectedVoice == BurmeseVoiceProfile.NILA) {
                    NeuralVoiceConfig.DEFAULT_NARA_VOICE_FEMALE
                } else {
                    NeuralVoiceConfig.DEFAULT_NARA_VOICE_MALE
                }
                val isMatchingNaraReady = neuralVoiceConfig.readyNaraVoices.any { candidate ->
                    NeuralVoicePresets.isFemaleVoice(
                        NeuralVoiceEngineType.NARA_MINI,
                        candidate,
                        selectedVoice == BurmeseVoiceProfile.NILA,
                    ) == (selectedVoice == BurmeseVoiceProfile.NILA)
                }

                BurmeseTextTtsPlayerBar(
                    selectedVoice = selectedVoice,
                    ttsState = ttsState,
                    enabled = result.paragraphs.any { it.isNotBlank() },
                    onSelectVoice = onSelectVoice,
                    onSelectEdgeVoice = onSelectStrictEdgeVoice,
                    onTogglePlayAudio = onToggleStrictEdgeListen,
                    isNaraFallbackReady = isMatchingNaraReady,
                    naraDownloadState = naraDownloadStates[recommendedNaraVoice],
                    onDownloadNaraOffline = onDownloadNaraVoice,
                    neuralVoiceConfig = neuralVoiceConfig,
                    onSelectClonedVoice = onSelectClonedVoice,
                )

                val displayEditableCues = editableCues.ifEmpty { result.srtCues }
                InlineScriptEditorToolbar(
                    isEditMode = isInlineEditMode,
                    hasEdits = hasScriptEdits,
                    cueCount = displayEditableCues.size,
                    onToggleEditMode = onToggleInlineEditMode,
                    onShiftAllCues = onShiftAllInlineCues,
                    onResetEdits = onResetInlineScriptEdits,
                )

                if (isInlineEditMode && displayEditableCues.isNotEmpty()) {
                    InlineScriptSrtEditorList(
                        cues = displayEditableCues,
                        ttsState = ttsState,
                        disclaimerConfig = disclaimerConfig,
                        rewritingCueIndex = rewritingCueIndex,
                        isGeminiConfigured = true,
                        onUpdateCueText = onUpdateInlineCueText,
                        onNudgeCueTiming = onNudgeInlineCueTiming,
                        onSetExactCueTiming = onSetExactInlineCueTiming,
                        onInsertCueAfter = onInsertInlineCueAfter,
                        onDeleteCue = onDeleteInlineCue,
                        onSplitCue = onSplitInlineCue,
                        onSpeakCue = onSpeakInlineCue,
                        onAiPolishCue = onAiPolishInlineCue,
                    )
                } else {
                    // Burmese Spoken-Style Script (5-8 short paragraphs)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.testTag("recap_script_container"),
                    ) {
                        result.paragraphs.forEachIndexed { index, paragraph ->
                            val isCurrentlySpoken = ttsState.isSpeaking && ttsState.activeParagraphIndex == index
                            Surface(
                                color = if (isCurrentlySpoken) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                shape = MaterialTheme.shapes.small,
                                border = if (isCurrentlySpoken) {
                                    BorderStroke(1.dp, Gold500.copy(alpha = 0.6f))
                                } else {
                                    null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        horizontal = if (isCurrentlySpoken) 10.dp else 0.dp,
                                        vertical = if (isCurrentlySpoken) 8.dp else 2.dp,
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 6.dp)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isCurrentlySpoken) {
                                                    Gold400
                                                } else {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                }
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isCurrentlySpoken) {
                                                Obsidian950
                                            } else {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            },
                                        )
                                    }
                                    Text(
                                        text = paragraph,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }

                // Content Segments / Chapters Splitter
                ContentSegmentsPanel(
                    sourceDraft = segmentSourceDraft.ifBlank { result.fullScript },
                    targetPartCount = segmentTargetCount,
                    segments = contentSegments,
                    onSourceDraftChange = onSegmentSourceDraftChange,
                    onSelectTargetCount = onSelectSegmentCount,
                    onSplitClick = onSplitContentIntoSegments,
                    onCopySegment = onCopyScript,
                    onCopyAllSegments = { combined ->
                        onCopyScript(combined)
                        onNotifySegmentsCopied()
                    },
                    onSpeakSegment = onSpeakSegment,
                )

                // Gemini Text Output / Generation Studio
                GeminiTextStudioPanel(
                    apiKeyState = apiKeyState,
                    prompt = geminiPrompt,
                    selectedStyle = geminiStyle,
                    includeContext = geminiIncludeContext,
                    hasContextAvailable = true,
                    state = geminiTextState,
                    selectedVoice = selectedVoice,
                    ttsState = ttsState,
                    onSelectVoice = onSelectVoice,
                    onSelectEdgeVoice = onSelectStrictEdgeVoice,
                    onPromptChange = onGeminiPromptChange,
                    onSelectStyle = onSelectGeminiStyle,
                    onToggleIncludeContext = onToggleGeminiContext,
                    onGenerateClick = onGenerateTextWithGemini,
                    onCopyOutput = onCopyScript,
                    onSendToSegments = onApplyGeminiTextToSegments,
                    onSpeakOutput = onSpeakGeminiText,
                    onOpenApiKeySettings = onOpenApiKeySettings,
                    isNaraFallbackReady = isMatchingNaraReady,
                    naraDownloadState = naraDownloadStates[recommendedNaraVoice],
                    onDownloadNaraOffline = onDownloadNaraVoice,
                    neuralVoiceConfig = neuralVoiceConfig,
                    onSelectClonedVoice = onSelectClonedVoice,
                )

                // Viral Hook Reasoning & Script Doctor AI
                ViralHookScriptCard(
                    config = viralScriptConfig,
                    state = viralScriptState,
                    isRewritingScript = isRewritingFullScript,
                    onSelectTone = onSelectViralTone,
                    onAnalyzeHooks = onAnalyzeViralHooks,
                    onRewriteFullScript = onRewriteFullScriptWithTone,
                    onApplyOpeningHook = onApplyOpeningHook,
                    onAppendCliffhangerOutro = onAppendCliffhangerOutro,
                    onCopyText = onCopyScript,
                    onSpeakText = onSpeakSocialHook,
                )

                // Auto Social Kit (Title, 3s Hook, Thumbnail Text & Hashtags)
                AutoSocialKitCard(
                    selectedPlatform = selectedSocialPlatform,
                    state = socialKitState,
                    onSelectPlatform = onSelectSocialPlatform,
                    onGenerateClick = onGenerateSocialKit,
                    onCopyText = onCopyScript,
                    onSpeakHook = onSpeakSocialHook,
                    onCreateThumbnailClick = onOpenThumbnailMaker,
                )

                // Copy Script & Download .srt buttons
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { onCopyScript(result.fullScript) },
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Obsidian950,
                            contentColor = PureWhite,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("copy_script_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_copy_script),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }

                    OutlinedButton(
                        onClick = onDownloadSrt,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.2.dp, Gold500),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("download_srt_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = Gold500,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_download_srt),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }

                // Save to Watchlist & Explicit Save Draft row
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onSaveToWatchlist,
                        shape = MaterialTheme.shapes.medium,
                        colors = if (isSavedToWatchlist) {
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        } else {
                            ButtonDefaults.buttonColors(
                                containerColor = Gold400,
                                contentColor = Obsidian950,
                            )
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("save_to_watchlist_button"),
                    ) {
                        Icon(
                            imageVector = if (isSavedToWatchlist) {
                                Icons.Rounded.BookmarkAdded
                            } else {
                                Icons.Rounded.BookmarkAdd
                            },
                            contentDescription = null,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isSavedToWatchlist) {
                                stringResource(R.string.action_saved_in_watchlist)
                            } else {
                                stringResource(R.string.action_save_watchlist)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }

                    OutlinedButton(
                        onClick = onSaveProjectDraft,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.2.dp, PurpleAccent400),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(50.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("save_project_draft_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.draft_save_btn),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            maxLines = 1,
                        )
                    }
                }

                if (watchlistCount > 0) {
                    TextButton(
                        onClick = onOpenWatchlist,
                        modifier = Modifier
                            .align(Alignment.End)
                            .minimumInteractiveComponentSize()
                            .testTag("result_view_watchlist_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmarks,
                            contentDescription = null,
                            tint = Gold500,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.watchlist_view_all, watchlistCount),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                // Auto Highlight & Climax Finder
                AutoHighlightCard(
                    config = autoHighlightConfig,
                    state = autoHighlightState,
                    onSelectClipLength = onSelectHighlightClipLength,
                    onScanClick = onScanHighlights,
                    onToggleHighlightSelection = onToggleHighlightSelection,
                    onJumpToHighlight = onJumpToHighlight,
                    onSendToTimelineEditor = onSendHighlightsToTimeline,
                    onCopyChapters = onCopyScript,
                )

                // Smart Fair Use Compliance Audit & 1-Tap Auto-Fix
                if (smartFairUseReport.criteria.isNotEmpty()) {
                    SmartFairUseCard(
                        config = smartFairUseConfig,
                        report = smartFairUseReport,
                        onSelectPlatform = onSelectFairUsePlatform,
                        onWorkTitleChange = onUpdateFairUseWorkTitle,
                        onCreatorChange = onUpdateFairUseCreator,
                        onAutoFixClick = onAutoFixSmartFairUse,
                        onApplyVideoCardDisclaimer = onApplySmartDisclaimer,
                        onCopyLegalText = onCopyScript,
                    )
                }

                // Auto Disclaimer Configuration (Copyright / Fair-Use / Recap)
                AutoDisclaimerCard(
                    config = disclaimerConfig,
                    onToggleEnabled = onToggleDisclaimer,
                    onTextChange = onUpdateDisclaimerText,
                    onResetDefault = onResetDisclaimer,
                )

                // .srt Preview Toggle & Reset
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onToggleSrtPreview,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("toggle_srt_preview_button"),
                    ) {
                        Icon(
                            imageVector = if (showSrtPreview) {
                                Icons.Rounded.ExpandLess
                            } else {
                                Icons.Rounded.ExpandMore
                            },
                            contentDescription = null,
                            tint = Gold500,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.action_toggle_srt_preview),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    TextButton(
                        onClick = onReset,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("reset_recap_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.action_new_recap),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                AnimatedVisibility(visible = showSrtPreview) {
                    Surface(
                        color = Obsidian950,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("srt_preview_box"),
                    ) {
                        Text(
                            text = syncReport?.syncedSrtContent ?: result.srtContent,
                            style = MaterialTheme.typography.labelSmall,
                            color = Gold400,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TtsListenPanel(
    selectedVoice: BurmeseVoiceProfile,
    ttsState: TtsPlaybackState,
    speechRate: Float,
    pitch: Float,
    audioOutputState: AudioOutputUiState,
    isGeneratedAudioPlaying: Boolean = false,
    canPlayOrGenerate: Boolean,
    neuralVoiceConfig: NeuralVoiceConfig = NeuralVoiceConfig(),
    onSelectVoice: (BurmeseVoiceProfile) -> Unit,
    onToggleListen: () -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onGenerateAudioWav: () -> Unit,
    onTogglePlayGeneratedAudio: () -> Unit = {},
    onSaveAudioWav: () -> Unit,
    onSaveAudioMp3: () -> Unit = {},
    onSelectNeuralEngine: (NeuralVoiceEngineType) -> Unit = {},
    onSelectEdgeVoice: (String) -> Unit = {},
    onSelectGeminiVoice: (String) -> Unit = {},
    onSelectAzureVoice: (String) -> Unit = {},
    onSelectElevenLabsVoice: (String) -> Unit = {},
    onSelectFishReferenceId: (String) -> Unit = {},
    onSelectOpenAiVoice: (String) -> Unit = {},
    onPreviewVoiceSample: () -> Unit = {},
    onSelectPresetAndPreview: ((NeuralVoicePreset) -> Unit)? = null,
    onToggleVoiceCompressor: (Boolean) -> Unit = {},
    onVoiceCompressorStrengthChange: (Float) -> Unit = {},
    onToggleVoiceDeEsser: (Boolean) -> Unit = {},
    onVoiceDeEsserStrengthChange: (Float) -> Unit = {},
    onToggleVoiceReality: (Boolean) -> Unit = {},
    onBreathingRealismChange: (Float) -> Unit = {},
    onEmotionExpressivenessChange: (Float) -> Unit = {},
    onSelectEmotionPreset: (com.example.model.EmotionRealityPreset) -> Unit = {},
    naraDownloadStates: Map<String, NaraVoiceDownloadState> = emptyMap(),
    onSelectNaraVoice: (String) -> Unit = {},
    onDownloadNaraVoice: (String) -> Unit = {},
    onCancelNaraDownload: (String) -> Unit = {},
    voiceVarietyCastEnabled: Boolean = false,
    onToggleVoiceVarietyCast: (Boolean) -> Unit = {},
    onOpenVoiceSettings: () -> Unit = {},
    onOpenVoiceBatchStudio: () -> Unit = {},
) {
    Surface(
        color = Obsidian950,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tts_listen_panel"),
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = if (ttsState.isSpeaking) {
                            Icons.Rounded.GraphicEq
                        } else {
                            Icons.Rounded.RecordVoiceOver
                        },
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.tts_section_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                }

                Text(
                    text = stringResource(R.string.tts_voice_selector_label),
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate400,
                )
            }

            // Two Burmese speaker voice profiles: သီဟ (Thiha) & နီလာ (Nila)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                VoiceProfileChip(
                    title = stringResource(R.string.voice_thiha_name),
                    subtitle = stringResource(R.string.voice_thiha_desc),
                    selected = selectedVoice == BurmeseVoiceProfile.THIHA,
                    onClick = { onSelectVoice(BurmeseVoiceProfile.THIHA) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("voice_chip_thiha"),
                )
                VoiceProfileChip(
                    title = stringResource(R.string.voice_nila_name),
                    subtitle = stringResource(R.string.voice_nila_desc),
                    selected = selectedVoice == BurmeseVoiceProfile.NILA,
                    onClick = { onSelectVoice(BurmeseVoiceProfile.NILA) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("voice_chip_nila"),
                )
            }

            // Human-Like AI Voice Engine & Cloned Voice Quick Switcher
            NeuralVoiceQuickBar(
                config = neuralVoiceConfig,
                selectedProfile = selectedVoice,
                onSelectEngine = onSelectNeuralEngine,
                onSelectAzureVoice = onSelectAzureVoice,
                onSelectElevenLabsVoice = onSelectElevenLabsVoice,
                onSelectFishReferenceId = onSelectFishReferenceId,
                onSelectOpenAiVoice = onSelectOpenAiVoice,
                onOpenVoiceSettings = onOpenVoiceSettings,
                onSelectEdgeVoice = onSelectEdgeVoice,
                onSelectGeminiVoice = onSelectGeminiVoice,
                isPreviewSpeaking = ttsState.isSpeaking,
                isPreviewLoading = ttsState.isLoading,
                onPreviewVoice = onPreviewVoiceSample,
                onSelectPresetAndPreview = onSelectPresetAndPreview,
                naraDownloadStates = naraDownloadStates,
                onSelectNaraVoice = onSelectNaraVoice,
                onDownloadNaraVoice = onDownloadNaraVoice,
                onCancelNaraDownload = onCancelNaraDownload,
            )

            // Optional Auto Multi-Voice Cast Switch (distinct Burmese voices per dialogue/scene cue)
            Surface(
                color = if (voiceVarietyCastEnabled) PurpleTintDark else Obsidian900,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    1.dp,
                    if (voiceVarietyCastEnabled) Gold400.copy(alpha = 0.65f) else PurpleBorder,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleVoiceVarietyCast(!voiceVarietyCastEnabled) },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = if (voiceVarietyCastEnabled) Gold400 else PurpleAccent300,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.nv_multi_cast_title),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                            )
                        }
                        Text(
                            text = stringResource(R.string.nv_multi_cast_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                        )
                    }
                    Switch(
                        checked = voiceVarietyCastEnabled,
                        onCheckedChange = onToggleVoiceVarietyCast,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Obsidian950,
                            checkedTrackColor = Gold400,
                            uncheckedThumbColor = Slate200,
                            uncheckedTrackColor = Obsidian700,
                        ),
                        modifier = Modifier.testTag("voice_variety_cast_switch"),
                    )
                }
            }

            // Speech Rate & Voice Pitch Controls
            Surface(
                color = Obsidian900,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, PurpleBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = PurpleAccent300,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.audio_gen_speed_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate200,
                            )
                        }
                        Text(
                            text = String.format(Locale.US, "%.2fx", speechRate),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                        )
                    }
                    Slider(
                        value = speechRate,
                        onValueChange = onSpeechRateChange,
                        valueRange = 0.6f..1.6f,
                        colors = SliderDefaults.colors(
                            thumbColor = Gold400,
                            activeTrackColor = Gold400,
                            inactiveTrackColor = Obsidian700,
                        ),
                        modifier = Modifier.testTag("tts_speed_slider"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.audio_gen_pitch_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate200,
                        )
                        Text(
                            text = String.format(Locale.US, "%.2fx", pitch),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = PurpleAccent300,
                        )
                    }
                    Slider(
                        value = pitch,
                        onValueChange = onPitchChange,
                        valueRange = 0.7f..1.4f,
                        colors = SliderDefaults.colors(
                            thumbColor = PurpleAccent400,
                            activeTrackColor = PurpleAccent400,
                            inactiveTrackColor = Obsidian700,
                        ),
                        modifier = Modifier.testTag("tts_pitch_slider"),
                    )
                }
            }

            // Studio Voice Mastering Modes: AI Emotion & Breathing Reality + Compressor + De-Esser
            VoiceMasteringModeCard(
                config = neuralVoiceConfig,
                onToggleCompressor = onToggleVoiceCompressor,
                onCompressorStrengthChange = onVoiceCompressorStrengthChange,
                onToggleDeEsser = onToggleVoiceDeEsser,
                onDeEsserStrengthChange = onVoiceDeEsserStrengthChange,
                onToggleVoiceReality = onToggleVoiceReality,
                onBreathingRealismChange = onBreathingRealismChange,
                onEmotionExpressivenessChange = onEmotionExpressivenessChange,
                onSelectEmotionPreset = onSelectEmotionPreset,
            )

            // Listen / Stop + Generate Audio (.wav) buttons
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when {
                    ttsState.isLoading -> {
                        OutlinedButton(
                            onClick = onToggleListen,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.2.dp, Gold400),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Obsidian800,
                                contentColor = Gold300,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("tts_listen_button"),
                        ) {
                            CircularProgressIndicator(
                                color = Gold400,
                                strokeWidth = 2.dp,
                                modifier = Modifier
                                    .size(18.dp)
                                    .testTag("tts_listen_panel_spinner"),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.tts_generating_audio_spinner),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Gold300,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    ttsState.isSpeaking -> {
                        OutlinedButton(
                            onClick = onToggleListen,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.2.dp, Gold400),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Obsidian800,
                                contentColor = Gold300,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("tts_listen_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = null,
                                tint = Gold400,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.tts_stop_button),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Gold300,
                                maxLines = 1,
                            )
                        }
                    }

                    else -> {
                        Button(
                            onClick = onToggleListen,
                            enabled = canPlayOrGenerate,
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Gold400,
                                contentColor = Obsidian950,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("tts_listen_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.tts_listen_button),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onGenerateAudioWav,
                    enabled = canPlayOrGenerate && audioOutputState !is AudioOutputUiState.Generating,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.2.dp, PurpleAccent400),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = PurpleTintDark,
                        contentColor = PureWhite,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("generate_audio_wav_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LibraryMusic,
                        contentDescription = null,
                        tint = Gold300,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.audio_gen_generate_wav_btn),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            OutlinedButton(
                onClick = onOpenVoiceBatchStudio,
                enabled = canPlayOrGenerate,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.2.dp, Gold400.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Obsidian900.copy(alpha = 0.75f),
                    contentColor = Gold300,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("open_voice_batch_studio_btn"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.voice_batch_open_studio_btn),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Gold300,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (ttsState.isSpeaking) {
                val currentIdx = (ttsState.activeParagraphIndex ?: 0) + 1
                val total = ttsState.totalParagraphs.coerceAtLeast(1)
                val liveStatusText = ttsState.statusNotice?.takeIf { it.isNotBlank() }
                    ?: stringResource(
                        R.string.tts_reading_progress,
                        selectedVoice.shortBurmeseName,
                        currentIdx,
                        total,
                    )
                Text(
                    text = liveStatusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = Gold300,
                    modifier = Modifier.testTag("tts_reading_status"),
                )
            }

            when (audioOutputState) {
                is AudioOutputUiState.Generating -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "${audioOutputState.stepLabel} (${(audioOutputState.progress * 100).toInt()}%)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Gold300,
                        )
                        LinearProgressIndicator(
                            progress = { audioOutputState.progress },
                            color = Gold400,
                            trackColor = Obsidian800,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                is AudioOutputUiState.Ready -> {
                    Surface(
                        color = EmeraldTintDark,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("audio_wav_ready_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(2.dp),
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
                                    val formatLabel = if (!audioOutputState.mp3FilePath.isNullOrBlank()) {
                                        "MP3 + WAV Ready"
                                    } else {
                                        "WAV Ready"
                                    }
                                    Text(
                                        text = "$formatLabel • ${audioOutputState.voiceName} (${SrtFormatter.formatDurationMmSs(audioOutputState.durationMs)})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldSuccessDark,
                                    )
                                }
                                Text(
                                    text = "${audioOutputState.segmentCount} segments • ${audioOutputState.sampleRate} Hz PCM",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate200,
                                )
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onTogglePlayGeneratedAudio,
                                    shape = MaterialTheme.shapes.small,
                                    border = BorderStroke(
                                        1.2.dp,
                                        if (isGeneratedAudioPlaying) CrimsonErrorDark else EmeraldSuccessDark,
                                    ),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Obsidian950,
                                        contentColor = if (isGeneratedAudioPlaying) CrimsonErrorDark else EmeraldSuccessDark,
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("play_generated_audio_button"),
                                ) {
                                    Icon(
                                        imageVector = if (isGeneratedAudioPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(
                                            if (isGeneratedAudioPlaying) R.string.audio_gen_stop_btn else R.string.audio_gen_play_btn
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }

                                if (!audioOutputState.mp3FilePath.isNullOrBlank()) {
                                    Button(
                                        onClick = onSaveAudioMp3,
                                        shape = MaterialTheme.shapes.small,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Gold400,
                                            contentColor = Obsidian950,
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("save_audio_mp3_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Download,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(R.string.audio_gen_save_mp3_btn),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }

                                OutlinedButton(
                                    onClick = onSaveAudioWav,
                                    shape = MaterialTheme.shapes.small,
                                    border = BorderStroke(1.2.dp, Gold400),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Obsidian950,
                                        contentColor = Gold300,
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("save_audio_wav_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.audio_gen_save_wav_btn),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }

                is AudioOutputUiState.Error -> {
                    Surface(
                        color = CrimsonTintDark,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = audioOutputState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonErrorDark,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                AudioOutputUiState.Idle -> Unit
            }

            if (!ttsState.errorMessage.isNullOrBlank()) {
                Surface(
                    color = CrimsonTintDark,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CrimsonErrorDark.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tts_listen_panel_error_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = CrimsonErrorDark,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = ttsState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = CrimsonErrorDark,
                        )
                    }
                }
            }

            if (!ttsState.statusNotice.isNullOrBlank()) {
                Text(
                    text = ttsState.statusNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate400,
                    modifier = Modifier.testTag("tts_status_notice"),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContentSegmentsPanel(
    sourceDraft: String,
    targetPartCount: Int,
    segments: List<ContentSegment>,
    onSourceDraftChange: (String) -> Unit,
    onSelectTargetCount: (Int) -> Unit,
    onSplitClick: () -> Unit,
    onCopySegment: (String) -> Unit,
    onCopyAllSegments: (String) -> Unit,
    onSpeakSegment: (ContentSegment) -> Unit,
) {
    Surface(
        color = Obsidian950,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("content_segments_panel"),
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ViewAgenda,
                        contentDescription = null,
                        tint = PurpleAccent300,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.segments_section_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = stringResource(R.string.segments_section_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                        )
                    }
                }
                Surface(
                    color = PurpleTintDark,
                    shape = CircleShape,
                ) {
                    Text(
                        text = "${segments.size} parts",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            OutlinedTextField(
                value = sourceDraft,
                onValueChange = onSourceDraftChange,
                label = {
                    Text(
                        text = stringResource(R.string.segments_source_label),
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                placeholder = {
                    Text(
                        text = stringResource(R.string.segments_source_placeholder),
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
                    cursorColor = Gold400,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("segments_source_input"),
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.segments_target_parts_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = Slate200,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(0, 3, 4, 5, 6).forEach { count ->
                        val active = targetPartCount == count
                        val label = if (count == 0) "Auto" else "$count Parts"
                        Surface(
                            color = if (active) GoldTintDark else Obsidian900,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, if (active) Gold400 else PurpleBorder),
                            modifier = Modifier
                                .clip(CircleShape)
                                .minimumInteractiveComponentSize()
                                .clickable { onSelectTargetCount(count) }
                                .testTag("segment_count_chip_$count"),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Gold300 else Slate400,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onSplitClick,
                    shape = MaterialTheme.shapes.small,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PurpleAccent500,
                        contentColor = PureWhite,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("split_segments_button"),
                ) {
                    Text(
                        text = stringResource(R.string.segments_split_button),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }

                if (segments.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            val combined = segments.joinToString("\n\n") { seg ->
                                "[Part ${seg.partNumber}] (${SrtFormatter.formatDurationMmSs(seg.startMs)} - ${SrtFormatter.formatDurationMmSs(seg.endMs)})\n${seg.body}"
                            }
                            onCopyAllSegments(combined)
                        },
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, Gold400),
                        modifier = Modifier
                            .height(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("copy_all_segments_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.segments_copy_all_button),
                            style = MaterialTheme.typography.labelMedium,
                            color = Gold300,
                            maxLines = 1,
                        )
                    }
                }
            }

            if (segments.isEmpty()) {
                Text(
                    text = stringResource(R.string.segments_empty_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate400,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    segments.forEach { segment ->
                        Surface(
                            color = PurpleCardElevated,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, PurpleBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("segment_card_${segment.partNumber}"),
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
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Surface(
                                            color = GoldTintDark,
                                            shape = CircleShape,
                                            border = BorderStroke(1.dp, Gold400.copy(alpha = 0.5f)),
                                        ) {
                                            Text(
                                                text = "Part ${segment.partNumber}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Gold300,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                        Text(
                                            text = "${SrtFormatter.formatDurationMmSs(segment.startMs)} – ${SrtFormatter.formatDurationMmSs(segment.endMs)} • ${segment.wordCount} w",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Slate400,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onSpeakSegment(segment) },
                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                                contentDescription = "Listen Part ${segment.partNumber}",
                                                tint = Gold400,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                        IconButton(
                                            onClick = { onCopySegment(segment.body) },
                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = "Copy Part ${segment.partNumber}",
                                                tint = PurpleAccent300,
                                                modifier = Modifier.size(17.dp),
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = segment.body,
                                    style = MaterialTheme.typography.bodyMedium,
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GeminiTextStudioPanel(
    apiKeyState: ApiKeyConfigState,
    prompt: String,
    selectedStyle: GeminiTextGenerationStyle,
    includeContext: Boolean,
    hasContextAvailable: Boolean,
    state: GeminiTextUiState,
    selectedVoice: BurmeseVoiceProfile,
    ttsState: TtsPlaybackState,
    onSelectVoice: (BurmeseVoiceProfile) -> Unit,
    onSelectEdgeVoice: (String) -> Unit,
    onPromptChange: (String) -> Unit,
    onSelectStyle: (GeminiTextGenerationStyle) -> Unit,
    onToggleIncludeContext: (Boolean) -> Unit,
    onGenerateClick: () -> Unit,
    onCopyOutput: (String) -> Unit,
    onSendToSegments: () -> Unit,
    onSpeakOutput: () -> Unit,
    onOpenApiKeySettings: () -> Unit,
    isNaraFallbackReady: Boolean = false,
    naraDownloadState: NaraVoiceDownloadState? = null,
    onDownloadNaraOffline: ((String) -> Unit)? = null,
    neuralVoiceConfig: NeuralVoiceConfig? = null,
    onSelectClonedVoice: ((ClonedVoiceEntry) -> Unit)? = null,
) {
    val readyGemini = apiKeyState.readyGeminiSlotCount
    val hasGemini = readyGemini > 0 || apiKeyState.geminiSource != ApiKeySource.NONE
    val aiConfigured = true
    val activeProviderPill = if (hasGemini) {
        if (readyGemini > 0) {
            "${apiKeyState.geminiModel.displayName} ($readyGemini/7)"
        } else {
            apiKeyState.geminiModel.displayName
        }
    } else {
        stringResource(R.string.builtin_ai_pill_label)
    }
    val isGenerating = state is GeminiTextUiState.Generating

    Surface(
        color = Obsidian950,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gemini_text_studio_panel"),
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.gemini_text_section_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = stringResource(R.string.gemini_text_section_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                        )
                    }
                }
                Surface(
                    color = if (aiConfigured) EmeraldTintDark else GoldTintDark,
                    shape = CircleShape,
                    border = BorderStroke(
                        1.dp,
                        if (aiConfigured) EmeraldSuccessDark.copy(alpha = 0.55f) else Gold400.copy(alpha = 0.55f),
                    ),
                    modifier = Modifier
                        .clip(CircleShape)
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onOpenApiKeySettings),
                ) {
                    Text(
                        text = activeProviderPill,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (aiConfigured) EmeraldSuccessDark else Gold300,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            // Style chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GeminiTextGenerationStyle.entries.forEach { style ->
                    val active = selectedStyle == style
                    Surface(
                        color = if (active) PurpleTintDark else Obsidian900,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, if (active) PurpleAccent400 else PurpleBorder),
                        modifier = Modifier
                            .clip(CircleShape)
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectStyle(style) }
                            .testTag("gemini_style_chip_${style.name}"),
                    ) {
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) PureWhite else Slate400,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = prompt,
                onValueChange = onPromptChange,
                label = {
                    Text(
                        text = stringResource(R.string.gemini_text_prompt_label),
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                placeholder = {
                    Text(
                        text = stringResource(R.string.gemini_text_prompt_hint),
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
                    cursorColor = Gold400,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gemini_prompt_input"),
            )

            if (hasContextAvailable) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .minimumInteractiveComponentSize()
                        .clickable { onToggleIncludeContext(!includeContext) },
                ) {
                    Checkbox(
                        checked = includeContext,
                        onCheckedChange = onToggleIncludeContext,
                        colors = CheckboxDefaults.colors(
                            checkedColor = Gold400,
                            checkmarkColor = Obsidian950,
                            uncheckedColor = Slate400,
                        ),
                    )
                    Text(
                        text = stringResource(R.string.gemini_text_include_context),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate200,
                    )
                }
            }

            Button(
                onClick = onGenerateClick,
                enabled = !isGenerating,
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Gold400,
                    contentColor = Obsidian950,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("gemini_generate_button"),
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(
                        color = Obsidian950,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.gemini_text_generating),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.gemini_text_generate_btn),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            when (state) {
                is GeminiTextUiState.Error -> {
                    Surface(
                        color = CrimsonTintDark,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = CrimsonErrorDark,
                            )
                            if (!aiConfigured) {
                                TextButton(onClick = onOpenApiKeySettings) {
                                    Text(
                                        text = stringResource(R.string.demo_notice_open_keys_btn),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Gold300,
                                    )
                                }
                            }
                        }
                    }
                }

                is GeminiTextUiState.Ready -> {
                    Surface(
                        color = PurpleCardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gemini_text_output_box"),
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
                                Text(
                                    text = "${state.modelName} • ${state.style.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Gold300,
                                )
                                Text(
                                    text = "${state.text.length} chars",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate400,
                                )
                            }

                            SelectionContainer {
                                Text(
                                    text = state.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PureWhite,
                                )
                            }

                            HorizontalDivider(color = PurpleBorder)

                            BurmeseTextTtsPlayerBar(
                                selectedVoice = selectedVoice,
                                ttsState = ttsState,
                                enabled = state.text.isNotBlank(),
                                onSelectVoice = onSelectVoice,
                                onSelectEdgeVoice = onSelectEdgeVoice,
                                onTogglePlayAudio = onSpeakOutput,
                                dropdownTestTag = "gemini_text_voice_dropdown",
                                playButtonTestTag = "gemini_listen_output_button",
                                spinnerTestTag = "gemini_tts_loading_spinner",
                                isNaraFallbackReady = isNaraFallbackReady,
                                naraDownloadState = naraDownloadState,
                                onDownloadNaraOffline = onDownloadNaraOffline,
                                neuralVoiceConfig = neuralVoiceConfig,
                                onSelectClonedVoice = onSelectClonedVoice,
                            )

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { onCopyOutput(state.text) },
                                    shape = MaterialTheme.shapes.small,
                                    border = BorderStroke(1.dp, PurpleBorder),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("gemini_copy_output_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        tint = Gold400,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.action_copy_script),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PureWhite,
                                    )
                                }

                                OutlinedButton(
                                    onClick = onSendToSegments,
                                    shape = MaterialTheme.shapes.small,
                                    border = BorderStroke(1.dp, PurpleAccent400),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("gemini_send_to_segments_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ViewAgenda,
                                        contentDescription = null,
                                        tint = PurpleAccent300,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.gemini_text_send_to_segments),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PureWhite,
                                    )
                                }
                            }
                        }
                    }
                }

                GeminiTextUiState.Idle,
                is GeminiTextUiState.Generating -> Unit
            }
        }
    }
}

@Composable
private fun VoiceProfileChip(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor = if (selected) GoldTintDark else Obsidian900
    val borderColor = if (selected) Gold400 else Obsidian700

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .border(1.2.dp, borderColor, RoundedCornerShape(12.dp))
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (selected) Gold400 else Slate400.copy(alpha = 0.4f))
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) Gold300 else Slate200,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) Gold300.copy(alpha = 0.85f) else Slate400,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 14.dp),
            )
        }
    }
}
