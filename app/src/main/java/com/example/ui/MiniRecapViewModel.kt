package com.example.ui

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.util.Log
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.R
import com.example.data.AndroidAudioCodecHelper
import com.example.data.ApiKeyConfigState
import com.example.data.AppUpdateManager
import com.example.data.AutoDisclaimerFormatter
import com.example.data.AutoHardsubScanState
import com.example.data.AutoHardsubSpotterEngine
import com.example.data.AutoHighlightEngine
import com.example.data.AutoSocialKitGenerator
import com.example.data.BackgroundExportJobState
import com.example.data.BatchSplitExportPlanner
import com.example.data.BgmStore
import com.example.data.ChannelPresetRepository
import com.example.data.ChunkProgressAndSpeakerEngine
import com.example.data.ComicPdfRecapEngine
import com.example.data.CopyrightShieldEngine
import com.example.data.CopyrightShieldStore
import com.example.data.DeviceMediaSaver
import com.example.data.DeviceResourceGuard
import com.example.data.DisclaimerStore
import com.example.data.DollarSafeCensorEngine
import com.example.data.EdgeFreeTtsClient
import com.example.data.ExportJobRegistry
import com.example.data.ExternalSrtImporter
import com.example.data.FastMp4KeyframeCutter
import com.example.data.FastProxyCacheEngine
import com.example.data.FileProjectDraftStore
import com.example.data.FirebaseAiLogicGateway
import com.example.data.GeminiApiKeyValidator
import com.example.data.GeminiModelOption
import com.example.data.GeminiRecapAiRepository
import com.example.data.GeminiRelayRouter
import com.example.data.HardsubMaskEngine
import com.example.data.HardsubMaskPreset
import com.example.data.HardsubMaskStore
import com.example.data.InlineScriptSrtEditorEngine
import com.example.data.KenBurnsMotionEngine
import com.example.data.KenBurnsMotionStore
import com.example.data.LocalApiKeyStore
import com.example.data.LocalAutoRecapEngine
import com.example.data.LongFormRecapEngine
import com.example.data.ManualGeminiTranslateEngine
import com.example.data.MicVoiceSampleRecorder
import com.example.data.MiniRecapDatabase
import com.example.data.MultiLangDubbingEngine
import com.example.data.NaraMiniModelManager
import com.example.data.NaraVoiceDownloadState
import com.example.data.NeuralHybridTtsSpeaker
import com.example.data.NeuralVoiceEngine
import com.example.data.NeuralVoiceStore
import com.example.data.OvernightAutoPilotEngine
import com.example.data.PcmAudioData
import com.example.data.PcmWavUtils
import com.example.data.PlaceholderRecapAiRepository
import com.example.data.PreparedVoiceTimeline
import com.example.data.ProjectDraftRepository
import com.example.data.RecapAiRepository
import com.example.data.RecapCheckpointEngine
import com.example.data.RecapCheckpointRecord
import com.example.data.RecapCheckpointStage
import com.example.data.RecapTtsController
import com.example.data.RoomWatchlistRepository
import com.example.data.SharedPreferencesApiKeyStore
import com.example.data.SharedPreferencesBgmStore
import com.example.data.SharedPreferencesChannelPresetStore
import com.example.data.SharedPreferencesCopyrightShieldStore
import com.example.data.SharedPreferencesDisclaimerStore
import com.example.data.SharedPreferencesHardsubMaskStore
import com.example.data.SharedPreferencesKenBurnsStore
import com.example.data.SharedPreferencesNeuralVoiceStore
import com.example.data.SavedLongVideoRepository
import com.example.data.SharedPreferencesSavedLongVideoStore
import com.example.data.SharedPreferencesSmartFairUseStore
import com.example.data.SharedPreferencesWatermarkStore
import com.example.model.ExportResolutionPreset
import com.example.model.SavedLongVideoSession
import com.example.data.SmartFairUseEngine
import com.example.data.SmartFairUseStore
import com.example.data.SrtFormatter
import com.example.data.SyncTimelinePlanner
import com.example.data.ThumbnailCoverEngine
import com.example.data.TimelineEditorEngine
import com.example.data.TimelineVideoExporter
import com.example.data.TtsSpeaker
import com.example.data.UrlMetadataAndCaptionExtractor
import com.example.data.UrlVideoDownloader
import com.example.data.VideoAudioMuxer
import com.example.data.VideoInspectionResult
import com.example.data.VideoMetadataReader
import com.example.data.VideoPartSplitterEngine
import com.example.data.VideoSearchEngine
import com.example.data.ViralHookScriptEngine
import com.example.data.ViralPreCheckEngine
import com.example.data.ViralClimaxIntroEngine
import com.example.data.WatchlistNoteEntity
import com.example.data.WatchlistRepository
import com.example.data.WatermarkStore
import com.example.data.safeString
import com.example.model.AppLanguage
import com.example.model.AppUpdateCheckResult
import com.example.model.AppUpdateReleaseInfo
import com.example.model.AppUpdateUiState
import com.example.model.BatchExportedPartItem
import com.example.model.PartBadgeOverlayConfig
import com.example.model.SplitExportDurationPreset
import com.example.data.AnimatedCaptionEngine
import com.example.model.AudioEnergyBucket
import com.example.model.AudioOutputUiState
import com.example.model.AudioVideoSyncConfig
import com.example.model.AutoDisclaimerConfig
import com.example.model.AutoHighlightConfig
import com.example.model.AutoHighlightUiState
import com.example.model.AutoSocialKit
import com.example.model.BatchAutoQueueState
import com.example.model.BatchQueueConfig
import com.example.model.BatchQueueItem
import com.example.model.BatchQueueItemStatus
import com.example.model.BatchQueueSourceKind
import com.example.model.BgmMixerConfig
import com.example.model.BurmeseVoiceProfile
import com.example.model.CanvasAspectRatio
import com.example.model.CapCutCaptionPreset
import com.example.model.CaptionAnimationStyle
import com.example.model.ClonedVoiceEntry
import com.example.model.ComicAspectMode
import com.example.model.ComicPdfStudioState
import com.example.model.ContentSegment
import com.example.model.CopyrightShieldConfig
import com.example.model.CopyrightShieldPreset
import com.example.model.VideoUpscaleTarget
import com.example.model.DashboardTab
import com.example.model.DashboardTool
import com.example.model.DeviceSaveState
import com.example.model.DollarSafeConfig
import com.example.model.DollarSafeReport
import com.example.model.DubbedLanguageOutput
import com.example.model.DubbingActionMode
import com.example.model.DubbingLanguage
import com.example.model.DubbingWizardState
import com.example.model.ElevenLabsModelOption
import com.example.model.EmotionRealityPreset
import com.example.model.EpisodeSplitterState
import com.example.model.MultiLangDubbingUiState
import com.example.model.ExternalWebAiTarget
import com.example.model.FairUsePlatformTarget
import com.example.model.GeminiTextGenerationStyle
import com.example.model.GeminiTextUiState
import com.example.model.GeminiTtsModelOption
import com.example.model.HighlightClipLength
import com.example.model.HighlightMoment
import com.example.model.ImportedSrtDocument
import com.example.model.InputMode
import com.example.model.KenBurnsMotionConfig
import com.example.model.KenBurnsMotionPreset
import com.example.model.MAX_RECAP_DURATION_MS
import com.example.model.ManualAiPromptPreset
import com.example.model.ManualGeminiParsedResult
import com.example.model.ManualGeminiWorkflowState
import com.example.model.ManualTranscriptLine
import com.example.model.MuxExportState
import com.example.model.NeuralVoiceConfig
import com.example.model.NeuralVoiceEngineType
import com.example.model.NeuralVoicePreset
import com.example.model.NeuralVoicePresets
import com.example.model.PacingMismatchStrategy
import com.example.model.ProcessingStage
import com.example.model.ProjectDraft
import com.example.model.RecapRequest
import com.example.model.RecapResult
import com.example.model.RecapTargetLanguage
import com.example.model.RecapSpeedPreset
import com.example.model.RecapTimeWindow
import com.example.model.RecapUiState
import com.example.model.ScriptNarrativeTone
import com.example.model.SelectedVideoInfo
import com.example.model.SmartFairUseConfig
import com.example.model.SmartFairUseReport
import com.example.model.SocialKitUiState
import com.example.model.SocialPlatformPreset
import com.example.model.SocialSafeZonePreset
import com.example.model.SplitterPreviewTarget
import com.example.model.SplitterSplitMode
import com.example.model.SrtCue
import com.example.model.SubtitleStyleConfig
import com.example.model.SyncTimelineReport
import com.example.model.ThumbnailAspectRatio
import com.example.model.ThumbnailBackgroundSource
import com.example.model.ThumbnailMakerState
import com.example.model.ThumbnailTemplateStyle
import com.example.model.TimelineClip
import com.example.model.TimelineEditorState
import com.example.model.TimelineToolPanel
import com.example.model.TtsPlaybackState
import com.example.model.TurboPipelineConfig
import com.example.model.UrlDirectDownloadState
import com.example.model.UrlInspectionState
import com.example.model.VideoSearchDurationFilter
import com.example.model.VideoSearchPlatform
import com.example.model.VideoSearchPreviewInfo
import com.example.model.VideoSearchResultItem
import com.example.model.VideoSearchUiState
import com.example.model.VideoSplitPart
import com.example.model.PreCheckPlatform
import com.example.model.ViralPreCheckState
import com.example.model.ViralScriptConfig
import com.example.model.ViralScriptUiState
import com.example.model.ViralTitleSuggestion
import com.example.model.VoiceBatchStudioState
import com.example.model.VoiceCloneUiState
import com.example.model.VoiceCueGenStatus
import com.example.model.VoiceCueItemState
import com.example.model.ClimaxIntroPlan
import com.example.model.ZeroKeyAutoPipelineConfig
import com.example.model.ZeroKeyAutoPipelineState
import com.example.model.ZeroKeyAutoPipelineStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

private const val TAG = "MiniRecapViewModel"
private const val PREF_DISMISSED_UPDATE_TAG = "dismissed_update_tag"

class MiniRecapViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: RecapAiRepository? = null,
    private val metadataReader: VideoMetadataReader = VideoMetadataReader(application),
    private val ttsSpeaker: TtsSpeaker = RecapTtsController(application),
    private val watchlistRepository: WatchlistRepository = RoomWatchlistRepository(
        MiniRecapDatabase.getInstance(application).watchlistDao()
    ),
    private val apiKeyStore: LocalApiKeyStore = SharedPreferencesApiKeyStore(application),
    private val videoAudioMuxer: VideoAudioMuxer = VideoAudioMuxer(application),
    private val timelineVideoExporter: TimelineVideoExporter = TimelineVideoExporter(application),
    private val disclaimerStore: DisclaimerStore = SharedPreferencesDisclaimerStore(application),
    private val deviceMediaSaver: DeviceMediaSaver = DeviceMediaSaver(application),
    private val draftRepository: ProjectDraftRepository = FileProjectDraftStore(application),
    private val watermarkStore: WatermarkStore = SharedPreferencesWatermarkStore(application),
    private val hardsubMaskStore: HardsubMaskStore = SharedPreferencesHardsubMaskStore(application),
    private val bgmStore: BgmStore = SharedPreferencesBgmStore(application),
    private val copyrightShieldStore: CopyrightShieldStore = SharedPreferencesCopyrightShieldStore(application),
    private val neuralVoiceStore: NeuralVoiceStore = SharedPreferencesNeuralVoiceStore(application),
    private val neuralVoiceEngine: NeuralVoiceEngine = NeuralVoiceEngine(context = application),
    private val smartFairUseStore: SmartFairUseStore = SharedPreferencesSmartFairUseStore(application),
    private val channelPresetRepository: ChannelPresetRepository = SharedPreferencesChannelPresetStore(application),
) : AndroidViewModel(application) {

    private val savedLongVideoRepository: SavedLongVideoRepository = SharedPreferencesSavedLongVideoStore(application)
    val savedLongVideoSessions: StateFlow<List<SavedLongVideoSession>> = savedLongVideoRepository.sessions
    private val kenBurnsStore: KenBurnsMotionStore = SharedPreferencesKenBurnsStore(application)
    private val naraMiniManager: NaraMiniModelManager = NaraMiniModelManager.getInstance(application)
    val naraDownloadStates: StateFlow<Map<String, NaraVoiceDownloadState>> = naraMiniManager.downloadStates

    private val activeTtsSpeaker: TtsSpeaker = if (ttsSpeaker is NeuralHybridTtsSpeaker) {
        ttsSpeaker
    } else {
        NeuralHybridTtsSpeaker(
            context = application,
            fallbackTts = ttsSpeaker,
            voiceStore = neuralVoiceStore,
            neuralEngine = neuralVoiceEngine,
        )
    }

    val backgroundExportState: StateFlow<BackgroundExportJobState> = ExportJobRegistry.state

    fun cancelActiveBackgroundExport() {
        ExportJobRegistry.cancelActiveExport()
        val app = getApplication<Application>()
        _snackbarEvents.tryEmit(app.getString(R.string.export_fg_cancelled_msg))
    }

    private val vmExceptionHandler = CoroutineExceptionHandler { _, t ->
        Log.e(TAG, "Uncaught ViewModel coroutine error", t)
    }

    private val appUpdateManager: AppUpdateManager by lazy { AppUpdateManager() }
    private val updatePrefs by lazy {
        getApplication<Application>().getSharedPreferences("mini_recap_app_update_prefs", Context.MODE_PRIVATE)
    }

    private val firebaseAiGateway: FirebaseAiLogicGateway by lazy {
        FirebaseAiLogicGateway(application)
    }

    private fun hasUserGeminiKeys(): Boolean =
        apiKeyStore.getOrderedActiveGeminiKeys(advanceRoundRobin = false).isNotEmpty()

    private fun hasAnyAiBackend(): Boolean =
        hasUserGeminiKeys() ||
            firebaseAiGateway.isAvailable() ||
            apiKeyState.value.hasLocalLlmConfigured

    private val geminiRepository: GeminiRecapAiRepository by lazy {
        GeminiRecapAiRepository(
            context = application,
            apiKeyProvider = { apiKeyStore.getEffectiveGeminiKey().orEmpty() },
            modelProvider = { apiKeyState.value.geminiModel },
            assemblyKeyProvider = { apiKeyStore.getEffectiveAssemblyKey().orEmpty() },
            assemblyFailoverCandidatesProvider = {
                apiKeyStore.getOrderedActiveAssemblyKeys(advanceRoundRobin = true)
            },
            assemblyPeekProvider = {
                apiKeyStore.getOrderedActiveAssemblyKeys(advanceRoundRobin = false)
            },
            onAssemblySlotLimitReached = { limitedSlot ->
                if (limitedSlot >= 0) {
                    apiKeyStore.markAssemblyKeyLimited(limitedSlot)
                    val nextReady = apiKeyStore.getOrderedActiveAssemblyKeys(advanceRoundRobin = false)
                        .firstOrNull()?.first
                    if (nextReady != null && nextReady >= 0 && nextReady != limitedSlot) {
                        _snackbarEvents.tryEmit(
                            application.getString(
                                R.string.msg_assembly_key_auto_switched,
                                limitedSlot + 1,
                                nextReady + 1,
                            )
                        )
                    }
                }
            },
            geminiFailoverCandidatesProvider = {
                apiKeyStore.getOrderedActiveGeminiKeys(advanceRoundRobin = true)
            },
            onGeminiSlotLimitReached = { limitedSlot ->
                if (limitedSlot >= 0) {
                    apiKeyStore.markGeminiKeyLimited(limitedSlot)
                }
            },
            onGeminiKeySwitched = { fromSlot, toSlot ->
                if (fromSlot >= 0 && toSlot >= 0 && fromSlot != toSlot) {
                    _snackbarEvents.tryEmit(
                        application.getString(
                            R.string.msg_gemini_key_auto_switched,
                            fromSlot + 1,
                            toSlot + 1,
                        )
                    )
                }
            },
            quotaSaverEnabledProvider = { apiKeyState.value.geminiQuotaSaverEnabled },
            firebaseAiAvailableProvider = { firebaseAiGateway.isAvailable() },
            firebaseAiTextGenerator = { prompt, frames, audioWav ->
                firebaseAiGateway.generateText(
                    prompt = prompt,
                    visualFrames = frames,
                    inlineAudioWavBytes = audioWav,
                )
            },
            customRelayUrlProvider = { apiKeyState.value.customGeminiRelayUrl },
            autoRelayOnGeoBlockProvider = { apiKeyState.value.autoRelayOnGeoBlock },
            preferRelayFirstProvider = { apiKeyState.value.preferRelayFirst },
            localLlmEndpointProvider = { apiKeyState.value.localLlmEndpointUrl },
        )
    }
    private val placeholderRepository: PlaceholderRecapAiRepository by lazy {
        PlaceholderRecapAiRepository()
    }
    private val urlExtractor: UrlMetadataAndCaptionExtractor by lazy {
        UrlMetadataAndCaptionExtractor()
    }
    private val manualGeminiHttpClient: okhttp3.OkHttpClient by lazy {
        okhttp3.OkHttpClient.Builder()
            .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(90, java.util.concurrent.TimeUnit.SECONDS)
            .writeTimeout(90, java.util.concurrent.TimeUnit.SECONDS)
            .build()
    }

    private val _selectedTab = MutableStateFlow(DashboardTab.HOME)
    val selectedTab: StateFlow<DashboardTab> = _selectedTab.asStateFlow()

    private val _activeTool = MutableStateFlow<DashboardTool?>(null)
    val activeTool: StateFlow<DashboardTool?> = _activeTool.asStateFlow()

    private val _selectedServer = MutableStateFlow("Server 1")
    val selectedServer: StateFlow<String> = _selectedServer.asStateFlow()

    private val _appLanguage = MutableStateFlow(AppLanguage.MM)
    val appLanguage: StateFlow<AppLanguage> = _appLanguage.asStateFlow()

    private val _targetLanguage = MutableStateFlow(RecapTargetLanguage.MYANMAR)
    val targetLanguage: StateFlow<RecapTargetLanguage> = _targetLanguage.asStateFlow()

    private val _chunkWindowMinutes = MutableStateFlow(10)
    val chunkWindowMinutes: StateFlow<Int> = _chunkWindowMinutes.asStateFlow()

    private val _inputMode = MutableStateFlow(InputMode.FILE)
    val inputMode: StateFlow<InputMode> = _inputMode.asStateFlow()

    private val _videoUrl = MutableStateFlow("")
    val videoUrl: StateFlow<String> = _videoUrl.asStateFlow()

    private val _textInput = MutableStateFlow("")
    val textInput: StateFlow<String> = _textInput.asStateFlow()

    private val _selectedVideo = MutableStateFlow<SelectedVideoInfo?>(null)
    val selectedVideo: StateFlow<SelectedVideoInfo?> = _selectedVideo.asStateFlow()

    private val _comicPdfState = MutableStateFlow(ComicPdfStudioState())
    val comicPdfState: StateFlow<ComicPdfStudioState> = _comicPdfState.asStateFlow()
    private var loadedComicBitmaps: List<Bitmap> = emptyList()
    private var proxyGenerationJob: Job? = null

    private val _urlInspectionState = MutableStateFlow<UrlInspectionState>(UrlInspectionState.Idle)
    val urlInspectionState: StateFlow<UrlInspectionState> = _urlInspectionState.asStateFlow()

    private val _isInspectingVideo = MutableStateFlow(false)
    val isInspectingVideo: StateFlow<Boolean> = _isInspectingVideo.asStateFlow()

    private val _uiState = MutableStateFlow<RecapUiState>(RecapUiState.Idle)
    val uiState: StateFlow<RecapUiState> = _uiState.asStateFlow()

    private val _showSrtPreview = MutableStateFlow(false)
    val showSrtPreview: StateFlow<Boolean> = _showSrtPreview.asStateFlow()

    private val _selectedVoice = MutableStateFlow(BurmeseVoiceProfile.THIHA)
    val selectedVoice: StateFlow<BurmeseVoiceProfile> = _selectedVoice.asStateFlow()

    val ttsState: StateFlow<TtsPlaybackState> = activeTtsSpeaker.state

    val neuralVoiceConfig: StateFlow<NeuralVoiceConfig> = neuralVoiceStore.state

    private val _voiceCloneState = MutableStateFlow<VoiceCloneUiState>(VoiceCloneUiState.Idle)
    val voiceCloneState: StateFlow<VoiceCloneUiState> = _voiceCloneState.asStateFlow()

    private val micCloneRecorder = MicVoiceSampleRecorder(application)
    val isMicCloneRecording: StateFlow<Boolean> = micCloneRecorder.isRecording
    val micCloneElapsedSec: StateFlow<Int> = micCloneRecorder.elapsedSec

    private val cueMicRecorder by lazy { MicVoiceSampleRecorder(application) }
    private var cueMicElapsedJob: Job? = null

    private val _dollarSafeConfig = MutableStateFlow(
        DollarSafeConfig(
            bloodFilterEnabled = copyrightShieldStore.state.value.bloodFilterEnabled,
            bloodFilterStrength = copyrightShieldStore.state.value.bloodFilterStrength,
        )
    )
    val dollarSafeConfig: StateFlow<DollarSafeConfig> = _dollarSafeConfig.asStateFlow()

    private val _dollarSafeReport = MutableStateFlow(DollarSafeReport())
    val dollarSafeReport: StateFlow<DollarSafeReport> = _dollarSafeReport.asStateFlow()

    val copyrightShieldConfig: StateFlow<CopyrightShieldConfig> = copyrightShieldStore.state

    private val _isExtractingSfxPreview = MutableStateFlow(false)
    val isExtractingSfxPreview: StateFlow<Boolean> = _isExtractingSfxPreview.asStateFlow()

    private val _isPlayingSfxPreview = MutableStateFlow(false)
    val isPlayingSfxPreview: StateFlow<Boolean> = _isPlayingSfxPreview.asStateFlow()

    private var sfxPreviewJob: Job? = null
    private var sfxPreviewPlayer: MediaPlayer? = null
    private var sfxPreviewWavFile: File? = null

    private val _selectedDubLanguages = MutableStateFlow(
        setOf(DubbingLanguage.BURMESE, DubbingLanguage.ENGLISH)
    )
    val selectedDubLanguages: StateFlow<Set<DubbingLanguage>> = _selectedDubLanguages.asStateFlow()

    private val _useDubCulturalSlang = MutableStateFlow(true)
    val useDubCulturalSlang: StateFlow<Boolean> = _useDubCulturalSlang.asStateFlow()

    private val _multiLangDubbingState = MutableStateFlow<MultiLangDubbingUiState>(MultiLangDubbingUiState.Idle)
    val multiLangDubbingState: StateFlow<MultiLangDubbingUiState> = _multiLangDubbingState.asStateFlow()
    private var dubbingJob: Job? = null
    private var dubPlaybackPlayer: MediaPlayer? = null

    val apiKeyState: StateFlow<ApiKeyConfigState> = apiKeyStore.state

    val disclaimerConfig: StateFlow<AutoDisclaimerConfig> = disclaimerStore.state

    private var _rawSuccessResult: RecapResult? = null
    private var _initialRawSuccessResult: RecapResult? = null

    private val _editableCues = MutableStateFlow<List<SrtCue>>(emptyList())
    val editableCues: StateFlow<List<SrtCue>> = _editableCues.asStateFlow()

    private val _isInlineEditMode = MutableStateFlow(false)
    val isInlineEditMode: StateFlow<Boolean> = _isInlineEditMode.asStateFlow()

    private val _hasScriptEdits = MutableStateFlow(false)
    val hasScriptEdits: StateFlow<Boolean> = _hasScriptEdits.asStateFlow()

    private val _rewritingCueIndex = MutableStateFlow<Int?>(null)
    val rewritingCueIndex: StateFlow<Int?> = _rewritingCueIndex.asStateFlow()

    private val savedOriginalAudioShield = bgmStore.loadOriginalAudioShield()
    private val _syncConfig = MutableStateFlow(
        AudioVideoSyncConfig(
            bgmConfig = bgmStore.state.value,
            originalPitchShift = savedOriginalAudioShield.first,
            antiFingerprintEqEnabled = savedOriginalAudioShield.second,
        )
    )
    val syncConfig: StateFlow<AudioVideoSyncConfig> = _syncConfig.asStateFlow()

    private val _measuredCueDurations = MutableStateFlow<Map<Int, Long>>(emptyMap())
    private val _muxExportState = MutableStateFlow<MuxExportState>(MuxExportState.Idle)
    val muxExportState: StateFlow<MuxExportState> = _muxExportState.asStateFlow()

    private val _muxSaveState = MutableStateFlow<DeviceSaveState>(DeviceSaveState.Idle)
    val muxSaveState: StateFlow<DeviceSaveState> = _muxSaveState.asStateFlow()

    private val _syncedVoiceWavPath = MutableStateFlow<String?>(null)
    val syncedVoiceWavPath: StateFlow<String?> = _syncedVoiceWavPath.asStateFlow()

    private val _playheadMs = MutableStateFlow(0L)
    val playheadMs: StateFlow<Long> = _playheadMs.asStateFlow()

    private val _isTimelinePlaying = MutableStateFlow(false)
    val isTimelinePlaying: StateFlow<Boolean> = _isTimelinePlaying.asStateFlow()

    val channelPresets: StateFlow<List<com.example.model.ChannelStylePreset>> = channelPresetRepository.presets
    val activeChannelPresetId: StateFlow<String?> = channelPresetRepository.activePresetId

    private val initialActiveChannelPreset: com.example.model.ChannelStylePreset? =
        channelPresetRepository.activePresetId.value?.let { activeId ->
            channelPresetRepository.presets.value.firstOrNull { it.id == activeId }
        }

    private val _timelineEditorState = MutableStateFlow(
        TimelineEditorState(
            disclaimerConfig = disclaimerStore.state.value,
            subtitleStyle = initialActiveChannelPreset?.subtitleStyle ?: SubtitleStyleConfig(),
            watermarkConfig = watermarkStore.state.value,
            hardsubMask = hardsubMaskStore.state.value,
            bgmConfig = bgmStore.state.value,
            originalAudioEnvelope = _syncConfig.value.toOriginalAudioEnvelopeConfig(),
            copyrightShield = copyrightShieldStore.state.value,
            kenBurnsConfig = kenBurnsStore.state.value,
        )
    )
    val timelineEditorState: StateFlow<TimelineEditorState> = _timelineEditorState.asStateFlow()

    private data class TimelineEditableSnapshot(
        val clips: List<TimelineClip>,
        val subtitleCues: List<SrtCue>,
        val climaxRiserIntroMs: Long,
        val voiceOverIncludesClimaxIntro: Boolean,
        val selectedClipId: String?,
        val playheadMs: Long,
        val subtitleStyle: SubtitleStyleConfig,
        val canvasRatio: CanvasAspectRatio,
        val scaleMode: com.example.model.VideoScaleMode,
        val backgroundStyle: com.example.model.CanvasBackgroundStyle,
        val cropSpec: com.example.model.CropSpec,
        val watermarkConfig: com.example.model.WatermarkConfig,
        val hardsubMask: com.example.model.HardsubMaskConfig,
    )

    private val timelineUndoStack = ArrayDeque<TimelineEditableSnapshot>()
    private val timelineRedoStack = ArrayDeque<TimelineEditableSnapshot>()
    private val maxTimelineUndoSteps = 25

    private fun captureTimelineSnapshot(state: TimelineEditorState = _timelineEditorState.value): TimelineEditableSnapshot {
        return TimelineEditableSnapshot(
            clips = state.clips,
            subtitleCues = state.subtitleCues,
            climaxRiserIntroMs = state.climaxRiserIntroMs,
            voiceOverIncludesClimaxIntro = state.voiceOverIncludesClimaxIntro,
            selectedClipId = state.selectedClipId,
            playheadMs = state.playheadMs,
            subtitleStyle = state.subtitleStyle,
            canvasRatio = state.canvasRatio,
            scaleMode = state.scaleMode,
            backgroundStyle = state.backgroundStyle,
            cropSpec = state.cropSpec,
            watermarkConfig = state.watermarkConfig,
            hardsubMask = state.hardsubMask,
        )
    }

    private fun pushTimelineUndoSnapshot(state: TimelineEditorState = _timelineEditorState.value) {
        val snap = captureTimelineSnapshot(state)
        if (timelineUndoStack.lastOrNull() == snap) return
        timelineUndoStack.addLast(snap)
        while (timelineUndoStack.size > maxTimelineUndoSteps) {
            timelineUndoStack.removeFirst()
        }
        timelineRedoStack.clear()
    }

    private fun applyTimelineSnapshot(snap: TimelineEditableSnapshot) {
        _timelineEditorState.update {
            it.copy(
                clips = snap.clips,
                subtitleCues = snap.subtitleCues,
                climaxRiserIntroMs = snap.climaxRiserIntroMs,
                voiceOverIncludesClimaxIntro = snap.voiceOverIncludesClimaxIntro,
                selectedClipId = snap.selectedClipId,
                playheadMs = snap.playheadMs.coerceIn(0L, snap.clips.sumOf { c -> c.effectiveDurationMs }.coerceAtLeast(1L)),
                isPlaying = false,
                subtitleStyle = snap.subtitleStyle,
                canvasRatio = snap.canvasRatio,
                scaleMode = snap.scaleMode,
                backgroundStyle = snap.backgroundStyle,
                cropSpec = snap.cropSpec,
                watermarkConfig = snap.watermarkConfig,
                hardsubMask = snap.hardsubMask,
                exportedFilePath = null,
                exportDurationAudit = null,
                showExportCompleteScreen = false,
                exportError = null,
                canUndo = timelineUndoStack.isNotEmpty(),
                canRedo = timelineRedoStack.isNotEmpty(),
            )
        }
    }

    fun undoTimelineEdit() {
        val previous = timelineUndoStack.removeLastOrNull() ?: return
        timelineRedoStack.addLast(captureTimelineSnapshot())
        applyTimelineSnapshot(previous)
    }

    fun redoTimelineEdit() {
        val next = timelineRedoStack.removeLastOrNull() ?: return
        timelineUndoStack.addLast(captureTimelineSnapshot())
        applyTimelineSnapshot(next)
    }

    fun dismissTimelineRetentionBanner() {
        _timelineEditorState.update { it.copy(retentionBannerDismissed = true) }
    }

    fun openExportCompleteScreen() {
        if (!_timelineEditorState.value.exportedFilePath.isNullOrBlank()) {
            _timelineEditorState.update {
                it.copy(isPlaying = false, showExportCompleteScreen = true)
            }
        }
    }

    fun dismissExportCompleteScreen() {
        _timelineEditorState.update { it.copy(showExportCompleteScreen = false) }
    }

    fun confirmKeepOriginalFiles() {
        _timelineEditorState.update { it.copy(keepOriginalFilesConfirmed = true) }
        _snackbarEvents.tryEmit(
            getApplication<Application>().getString(R.string.export_complete_keep_originals_confirmed)
        )
    }

    fun returnHomeFromExportComplete() {
        proxyGenerationJob?.cancel()
        _timelineEditorState.update {
            it.copy(
                isOpen = false,
                isPlaying = false,
                showExportCompleteScreen = false,
            )
        }
        _selectedTab.value = DashboardTab.HOME
    }

    private val _autoHardsubScanState = MutableStateFlow<AutoHardsubScanState>(AutoHardsubScanState.Idle)
    val autoHardsubScanState: StateFlow<AutoHardsubScanState> = _autoHardsubScanState.asStateFlow()
    private var autoHardsubScanJob: Job? = null
    private var kenBurnsBeatScanJob: Job? = null

    private val _segmentSourceDraft = MutableStateFlow("")
    val segmentSourceDraft: StateFlow<String> = _segmentSourceDraft.asStateFlow()

    private val _segmentTargetCount = MutableStateFlow(0)
    val segmentTargetCount: StateFlow<Int> = _segmentTargetCount.asStateFlow()

    private val _contentSegments = MutableStateFlow<List<ContentSegment>>(emptyList())
    val contentSegments: StateFlow<List<ContentSegment>> = _contentSegments.asStateFlow()

    private val _ttsSpeechRate = MutableStateFlow(1.0f)
    val ttsSpeechRate: StateFlow<Float> = _ttsSpeechRate.asStateFlow()

    private val _ttsPitch = MutableStateFlow(1.0f)
    val ttsPitch: StateFlow<Float> = _ttsPitch.asStateFlow()

    private val _autoVoiceAfterRecap = MutableStateFlow(true)
    val autoVoiceAfterRecap: StateFlow<Boolean> = _autoVoiceAfterRecap.asStateFlow()

    private val _voiceVarietyCastEnabled = MutableStateFlow(false)
    val voiceVarietyCastEnabled: StateFlow<Boolean> = _voiceVarietyCastEnabled.asStateFlow()

    private val _audioOutputState = MutableStateFlow<AudioOutputUiState>(AudioOutputUiState.Idle)
    val audioOutputState: StateFlow<AudioOutputUiState> = _audioOutputState.asStateFlow()

    private var audioGenJob: Job? = null
    private val _isGeneratedAudioPlaying = MutableStateFlow(false)
    val isGeneratedAudioPlaying: StateFlow<Boolean> = _isGeneratedAudioPlaying.asStateFlow()
    private val generatedAudioLock = Any()
    private var generatedAudioPlayer: MediaPlayer? = null
    private var generatedAudioPrepared: Boolean = false
    private val generatedAudioGen = AtomicInteger(0)
    private var generatedAudioFocusRequest: AudioFocusRequest? = null

    private val _geminiPrompt = MutableStateFlow("")
    val geminiPrompt: StateFlow<String> = _geminiPrompt.asStateFlow()

    private val _geminiStyle = MutableStateFlow(GeminiTextGenerationStyle.RECAP_SCRIPT)
    val geminiStyle: StateFlow<GeminiTextGenerationStyle> = _geminiStyle.asStateFlow()

    private val _geminiIncludeContext = MutableStateFlow(true)
    val geminiIncludeContext: StateFlow<Boolean> = _geminiIncludeContext.asStateFlow()

    private val _geminiTextState = MutableStateFlow<GeminiTextUiState>(GeminiTextUiState.Idle)
    val geminiTextState: StateFlow<GeminiTextUiState> = _geminiTextState.asStateFlow()

    private val _selectedSocialPlatform = MutableStateFlow(SocialPlatformPreset.YOUTUBE_LONG)
    val selectedSocialPlatform: StateFlow<SocialPlatformPreset> = _selectedSocialPlatform.asStateFlow()

    private val _socialKitState = MutableStateFlow<SocialKitUiState>(SocialKitUiState.Idle)
    val socialKitState: StateFlow<SocialKitUiState> = _socialKitState.asStateFlow()

    private val _thumbnailMakerState = MutableStateFlow(ThumbnailMakerState())
    val thumbnailMakerState: StateFlow<ThumbnailMakerState> = _thumbnailMakerState.asStateFlow()

    private val _episodeSplitterState = MutableStateFlow(EpisodeSplitterState())
    val episodeSplitterState: StateFlow<EpisodeSplitterState> = _episodeSplitterState.asStateFlow()

    private val _viralPreCheckState = MutableStateFlow(ViralPreCheckState())
    val viralPreCheckState: StateFlow<ViralPreCheckState> = _viralPreCheckState.asStateFlow()

    private val _viralScriptConfig = MutableStateFlow(ViralScriptConfig())
    val viralScriptConfig: StateFlow<ViralScriptConfig> = _viralScriptConfig.asStateFlow()

    private val _turboConfig = MutableStateFlow(TurboPipelineConfig())
    val turboConfig: StateFlow<TurboPipelineConfig> = _turboConfig.asStateFlow()

    private val _viralScriptState = MutableStateFlow<ViralScriptUiState>(ViralScriptUiState.Idle)
    val viralScriptState: StateFlow<ViralScriptUiState> = _viralScriptState.asStateFlow()

    private val _isRewritingFullScript = MutableStateFlow(false)
    val isRewritingFullScript: StateFlow<Boolean> = _isRewritingFullScript.asStateFlow()

    private val _autoHighlightConfig = MutableStateFlow(AutoHighlightConfig())
    val autoHighlightConfig: StateFlow<AutoHighlightConfig> = _autoHighlightConfig.asStateFlow()

    private val _autoHighlightState = MutableStateFlow<AutoHighlightUiState>(AutoHighlightUiState.Idle)
    val autoHighlightState: StateFlow<AutoHighlightUiState> = _autoHighlightState.asStateFlow()

    val savedDrafts: StateFlow<List<ProjectDraft>> = draftRepository.drafts

    private val _importedSrt = MutableStateFlow<ImportedSrtDocument?>(null)
    val importedSrt: StateFlow<ImportedSrtDocument?> = _importedSrt.asStateFlow()

    private val _appUpdateState = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
    val appUpdateState: StateFlow<AppUpdateUiState> = _appUpdateState.asStateFlow()

    private val _manualGeminiState = MutableStateFlow(ManualGeminiWorkflowState())
    val manualGeminiState: StateFlow<ManualGeminiWorkflowState> = _manualGeminiState.asStateFlow()

    private val _dubbingWizardState = MutableStateFlow(DubbingWizardState())
    val dubbingWizardState: StateFlow<DubbingWizardState> = _dubbingWizardState.asStateFlow()

    private val _zeroKeyPipelineState = MutableStateFlow(ZeroKeyAutoPipelineState())
    val zeroKeyPipelineState: StateFlow<ZeroKeyAutoPipelineState> = _zeroKeyPipelineState.asStateFlow()

    private val _batchQueueState = MutableStateFlow(BatchAutoQueueState())
    val batchQueueState: StateFlow<BatchAutoQueueState> = _batchQueueState.asStateFlow()

    private val _videoSearchState = MutableStateFlow(VideoSearchUiState())
    val videoSearchState: StateFlow<VideoSearchUiState> = _videoSearchState.asStateFlow()

    private val _urlDirectDownloadState = MutableStateFlow(UrlDirectDownloadState())
    val urlDirectDownloadState: StateFlow<UrlDirectDownloadState> = _urlDirectDownloadState.asStateFlow()

    private val _cameFromEpisodeSplitter = MutableStateFlow(false)
    val cameFromEpisodeSplitter: StateFlow<Boolean> = _cameFromEpisodeSplitter.asStateFlow()

    private val _voiceBatchStudioState = MutableStateFlow(VoiceBatchStudioState())
    val voiceBatchStudioState: StateFlow<VoiceBatchStudioState> = _voiceBatchStudioState.asStateFlow()

    private val voiceBatchAudioLock = Any()
    private var voiceBatchMediaPlayer: MediaPlayer? = null
    private var voiceBatchPlaybackGen = AtomicInteger(0)
    private var voiceBatchGenJob: Job? = null

    private var currentDraftId: String = java.util.UUID.randomUUID().toString()
    private var autoSaveJob: Job? = null
    private var thumbnailFrameJob: Job? = null
    private var splitterThumbJob: Job? = null
    private var updateCheckJob: Job? = null
    private var updateDownloadJob: Job? = null
    private var manualGeminiPrepareJob: Job? = null
    private var recapProcessingJob: Job? = null
    private var zeroKeyPipelineJob: Job? = null
    private var videoSearchJob: Job? = null
    private var urlDirectDownloadJob: Job? = null
    private var pendingSplitterClips: List<TimelineClip> = emptyList()
    private var pendingSplitterPartTool: Pair<Int, DashboardTool>? = null

    private var nextClipSequence = 2
    private var lastTriggeredCueIndex: Int? = null

    val syncReport: StateFlow<SyncTimelineReport?> = combine(
        _uiState,
        _syncConfig,
        _measuredCueDurations,
    ) { state, config, measured ->
        val result = (state as? RecapUiState.Success)?.result ?: return@combine null
        SyncTimelinePlanner.planTimeline(
            cues = result.srtCues,
            measuredDurationsMs = measured,
            videoDurationMs = result.durationMs,
            config = config,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = null,
    )

    val activeSyncedCue: StateFlow<SrtCue?> = combine(syncReport, _playheadMs) { report, pos ->
        val cues = report?.syncedCues ?: return@combine null
        SyncTimelinePlanner.activeCueAt(cues, pos)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = null,
    )

    val smartFairUseConfig: StateFlow<SmartFairUseConfig> = smartFairUseStore.state

    val smartFairUseReport: StateFlow<SmartFairUseReport> = combine(
        smartFairUseStore.state,
        _uiState,
        disclaimerStore.state,
        _syncConfig,
        _timelineEditorState,
    ) { fairCfg, ui, disc, sync, timeline ->
        val recap = (ui as? RecapUiState.Success)?.result
        SmartFairUseEngine.evaluateReport(
            config = fairCfg,
            recapResult = recap,
            disclaimerConfig = disc,
            syncConfig = sync,
            shieldConfig = timeline.copyrightShield,
            timelineClips = timeline.clips,
            watermarkEnabled = timeline.watermarkConfig.enabled,
            hardsubMaskEnabled = timeline.hardsubMask.enabled,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SmartFairUseEngine.evaluateReport(
            config = smartFairUseStore.state.value,
            recapResult = null,
            disclaimerConfig = disclaimerStore.state.value,
            syncConfig = _syncConfig.value,
            shieldConfig = copyrightShieldStore.state.value,
        ),
    )

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _toastEvents = Channel<String>(Channel.BUFFERED)
    val toastEvents = _toastEvents.receiveAsFlow()

    val watchlistNotes: StateFlow<List<WatchlistNoteEntity>> = watchlistRepository.allNotes
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    val isCurrentResultSaved: StateFlow<Boolean> = combine(_uiState, watchlistNotes) { state, notes ->
        val result = (state as? RecapUiState.Success)?.result ?: return@combine false
        notes.any { it.title == result.sourceTitle && it.summary == result.fullScript }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = false,
    )

    init {
        runCatching { neuralVoiceStore.syncGeminiApiKey(apiKeyStore.getEffectiveGeminiKey().orEmpty()) }
        runCatching { neuralVoiceStore.syncFromProfile(_selectedVoice.value) }
        runCatching { neuralVoiceStore.updateReadyNaraVoices(naraMiniManager.getReadyVoices()) }
        viewModelScope.launch(vmExceptionHandler) {
            try {
                naraMiniManager.downloadStates.collect { states ->
                    val ready = states.filterValues { it is NaraVoiceDownloadState.Ready }.keys
                    neuralVoiceStore.updateReadyNaraVoices(ready)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.e(TAG, "Failed collecting Nara voice states", t)
            }
        }
        viewModelScope.launch(vmExceptionHandler) {
            var lastReportedTtsError: String? = null
            ttsState.collect { state ->
                val err = state.errorMessage?.takeIf { it.isNotBlank() }
                if (err != null && err != lastReportedTtsError) {
                    lastReportedTtsError = err
                    _snackbarEvents.tryEmit(err)
                } else if (err == null) {
                    lastReportedTtsError = null
                }
            }
        }
        checkForAppUpdate(manual = false)
        viewModelScope.launch(Dispatchers.IO + vmExceptionHandler) {
            try {
                val app = getApplication<Application>()
                val root = RecapCheckpointEngine.checkpointRootDir(app)
                RecapCheckpointEngine.pruneExpiredCheckpoints(root)
                val activeProtectedPaths = buildSet {
                    val vbs = _voiceBatchStudioState.value
                    vbs.items.forEach { item ->
                        item.audioFilePath?.takeIf { it.isNotBlank() }?.let(::add)
                        item.mp3FilePath?.takeIf { it.isNotBlank() }?.let(::add)
                    }
                    vbs.mergedWavPath?.takeIf { it.isNotBlank() }?.let(::add)
                    vbs.mergedMp3Path?.takeIf { it.isNotBlank() }?.let(::add)

                    val te = _timelineEditorState.value
                    te.clips.forEach { clip ->
                        clip.freezeFrameImageUri?.path?.takeIf { it.isNotBlank() }?.let(::add)
                    }
                    te.voiceOverWavPath?.takeIf { it.isNotBlank() }?.let(::add)
                    te.exportedFilePath?.takeIf { it.isNotBlank() }?.let(::add)
                    te.proxyVideoUri?.path?.takeIf { it.isNotBlank() }?.let(::add)

                    val ao = _audioOutputState.value as? AudioOutputUiState.Ready
                    ao?.wavFilePath?.takeIf { it.isNotBlank() }?.let(::add)
                    ao?.mp3FilePath?.takeIf { it.isNotBlank() }?.let(::add)
                }
                com.example.data.TempCacheCleaner.pruneTempMediaCaches(
                    cacheDir = app.cacheDir,
                    protectedPaths = activeProtectedPaths,
                )
                refreshZeroKeyCheckpointAndSafety()

                val queueRoot = OvernightAutoPilotEngine.queueRootDir(app)
                val savedQueue = OvernightAutoPilotEngine.loadQueueState(
                    rootDir = queueRoot,
                    pendingResetLabel = app.getString(R.string.batch_queue_item_resume_ready),
                )
                val safety = DeviceResourceGuard.evaluateRenderSafety(app, 180_000L)
                _batchQueueState.update { cur ->
                    val restoredItems = if (cur.items.isEmpty() && savedQueue != null) savedQueue.items else cur.items
                    val restoredCfg = if (cur.items.isEmpty() && savedQueue != null) savedQueue.config else cur.config
                    cur.copy(
                        items = restoredItems,
                        config = restoredCfg,
                        thermalGuardBadge = safety.summaryLabel,
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.e(TAG, "Background init restoration failed", t)
            }
        }
    }

    fun selectTab(tab: DashboardTab) {
        _selectedTab.value = tab
    }

    fun openTool(tool: DashboardTool) {
        if (_uiState.value is RecapUiState.Processing) return
        _activeTool.value = tool
        _inputMode.value = tool.defaultInputMode
        _selectedTab.value = DashboardTab.HOME
        _cameFromEpisodeSplitter.value = false
        _urlDirectDownloadState.value = UrlDirectDownloadState()
        if (tool == DashboardTool.DUBBING) {
            _dubbingWizardState.update { current ->
                current.copy(
                    currentStep = 1,
                    videoTitle = current.videoTitle.ifBlank { _selectedVideo.value?.displayName.orEmpty() },
                    aspectRatio = _timelineEditorState.value.canvasRatio,
                    oneClickCopyrightBypass = copyrightShieldStore.state.value.enabled,
                )
            }
        }
        if (_uiState.value is RecapUiState.Error) {
            _uiState.value = RecapUiState.Idle
        }
    }

    fun setDubbingWizardStep(step: Int) {
        _dubbingWizardState.update { it.copy(currentStep = step.coerceIn(1, 3)) }
    }

    fun updateDubbingWizardTitle(title: String) {
        _dubbingWizardState.update { it.copy(videoTitle = title) }
    }

    fun selectDubbingActionMode(mode: DubbingActionMode) {
        _dubbingWizardState.update { current ->
            current.copy(
                actionMode = mode,
                freezeFrameEnabled = if (mode == DubbingActionMode.FREEZE_FRAME_DUBBING) true else current.freezeFrameEnabled,
            )
        }
    }

    fun toggleDubbingLinkSection() {
        _dubbingWizardState.update { it.copy(showLinkSection = !it.showLinkSection) }
    }

    fun selectDubbingAspectRatio(ratio: CanvasAspectRatio) {
        _dubbingWizardState.update { it.copy(aspectRatio = ratio) }
        updateCanvasRatio(ratio)
    }

    fun toggleDubbingOneClickBypass(enabled: Boolean) {
        _dubbingWizardState.update { it.copy(oneClickCopyrightBypass = enabled) }
        if (enabled) {
            applyCopyrightShieldPreset(CopyrightShieldPreset.YOUTUBE_SAFE)
        } else {
            updateCopyrightShield { it.copy(enabled = false, preset = CopyrightShieldPreset.OFF) }
        }
    }

    fun toggleDubbingFreezeFrame(enabled: Boolean) {
        _dubbingWizardState.update { it.copy(freezeFrameEnabled = enabled) }
    }

    fun selectDubbingFreezeFrameCount(count: Int) {
        _dubbingWizardState.update { it.copy(freezeFrameSegmentCount = count.coerceIn(4, 24)) }
    }

    fun toggleDubbingUseOwnAiApp(enabled: Boolean) {
        _dubbingWizardState.update { it.copy(useOwnAiApp = enabled) }
    }

    fun dismissManualDubbingReadyBanner() {
        _manualGeminiState.update { it.copy(showDubbingReadyBanner = false) }
    }

    fun submitDubbingWizard() {
        val wizard = _dubbingWizardState.value
        val app = getApplication<Application>()
        if (_selectedVideo.value == null && _videoUrl.value.isBlank()) {
            _uiState.value = RecapUiState.Error(app.getString(R.string.err_no_input))
            _dubbingWizardState.update { it.copy(currentStep = 1) }
            return
        }
        // Apply selected aspect ratio cleanly
        updateCanvasRatio(wizard.aspectRatio)

        // Apply Freeze Frame / YouTube Safe settings cleanly to real stores
        val videoDurSec = ((_selectedVideo.value?.durationMs ?: 120_000L) / 1000L).toInt().coerceAtLeast(10)
        val shouldFreeze = wizard.freezeFrameEnabled || wizard.actionMode == DubbingActionMode.FREEZE_FRAME_DUBBING
        if (wizard.oneClickCopyrightBypass || shouldFreeze) {
            val segInterval = if (shouldFreeze) {
                (videoDurSec / wizard.freezeFrameSegmentCount.coerceAtLeast(1)).coerceIn(3, 12)
            } else {
                5
            }
            if (wizard.oneClickCopyrightBypass) {
                applyCopyrightShieldPreset(CopyrightShieldPreset.YOUTUBE_SAFE)
            }
            updateCopyrightShield { prev ->
                prev.copy(
                    enabled = true,
                    preset = if (wizard.oneClickCopyrightBypass) {
                        CopyrightShieldPreset.YOUTUBE_SAFE
                    } else {
                        prev.preset.takeIf { it != CopyrightShieldPreset.OFF } ?: CopyrightShieldPreset.YOUTUBE_SAFE
                    },
                    microZoomScale = prev.microZoomScale.coerceAtLeast(if (wizard.oneClickCopyrightBypass) 1.07f else 1.04f),
                    autoSliceEnabled = true,
                    sliceIntervalSec = segInterval,
                    alternateSpeedJitter = wizard.oneClickCopyrightBypass || prev.alternateSpeedJitter,
                )
            }
            if (shouldFreeze) {
                updateKenBurnsConfig { it.copy(enabled = true) }
            }
        }

        if (_selectedVideo.value != null) {
            _inputMode.value = InputMode.FILE
        } else if (_videoUrl.value.isNotBlank()) {
            _inputMode.value = InputMode.URL
        }

        if (wizard.useOwnAiApp) {
            openManualGeminiTranslate(
                initialPreset = ManualAiPromptPreset.TRANSLATE,
                initialTarget = ExternalWebAiTarget.GEMINI,
                isDubbingFlow = true,
            )
        } else {
            startRecap()
        }
    }

    fun closeToolWorkspace() {
        if (_uiState.value is RecapUiState.Processing) return
        _activeTool.value = null
        _cameFromEpisodeSplitter.value = false
    }

    fun openComicPdfQuickTool() {
        if (_uiState.value is RecapUiState.Processing) return
        _activeTool.value = DashboardTool.RECAP
        _inputMode.value = InputMode.COMIC_PDF
        _selectedTab.value = DashboardTab.HOME
        _cameFromEpisodeSplitter.value = false
        if (_uiState.value is RecapUiState.Error) {
            _uiState.value = RecapUiState.Idle
        }
    }

    fun openTextToVoiceQuickTool() {
        if (_uiState.value is RecapUiState.Processing) return
        _activeTool.value = DashboardTool.DUBBING
        _inputMode.value = InputMode.TEXT
        _selectedTab.value = DashboardTab.HOME
        _cameFromEpisodeSplitter.value = false
        if (_uiState.value is RecapUiState.Error) {
            _uiState.value = RecapUiState.Idle
        }
    }

    fun openAiPeakCutFlow() {
        val hadPlayable = _episodeSplitterState.value.hasPlayableSource
        openEpisodeSplitter()
        if (hadPlayable || _episodeSplitterState.value.hasPlayableSource) {
            _episodeSplitterState.update { it.copy(autoRunPeakCutPending = false) }
            scanSplitterPeakCut()
        } else {
            _episodeSplitterState.update { it.copy(autoRunPeakCutPending = true) }
        }
    }

    // -------------------------------------------------------------------------
    // Video Search (YouTube & Bilibili Real Search + Preview + Send to Tool)
    // -------------------------------------------------------------------------

    fun openVideoSearch() {
        _videoSearchState.update { it.copy(isOpen = true, errorMessage = null) }
    }

    fun closeVideoSearch() {
        videoSearchJob?.cancel()
        _videoSearchState.update { it.copy(isOpen = false, isSearching = false, activePreview = null) }
    }

    fun updateVideoSearchQuery(query: String) {
        _videoSearchState.update { it.copy(query = query, errorMessage = null) }
    }

    fun selectVideoSearchPlatform(platform: VideoSearchPlatform) {
        _videoSearchState.update { it.copy(selectedPlatform = platform, errorMessage = null) }
        if (_videoSearchState.value.query.isNotBlank() && _videoSearchState.value.hasSearchedOnce) {
            submitVideoSearch()
        }
    }

    fun selectVideoSearchDurationFilter(filter: VideoSearchDurationFilter) {
        _videoSearchState.update { it.copy(selectedDurationFilter = filter) }
    }

    fun clearVideoSearchHistory() {
        _videoSearchState.update { it.copy(recentQueries = emptyList()) }
    }

    fun submitVideoSearch() {
        val current = _videoSearchState.value
        val q = current.query.trim()
        if (q.isEmpty()) return
        videoSearchJob?.cancel()
        val app = getApplication<Application>()
        val updatedHistory = (listOf(q) + current.recentQueries.filterNot { it.equals(q, ignoreCase = true) }).take(6)
        videoSearchJob = viewModelScope.launch(vmExceptionHandler) {
            _videoSearchState.update {
                it.copy(
                    isSearching = true,
                    isLoadingMore = false,
                    currentPage = 1,
                    canLoadMore = false,
                    hasSearchedOnce = true,
                    recentQueries = updatedHistory,
                    errorMessage = null,
                )
            }
            runCatching {
                VideoSearchEngine.searchWithDiagnostics(
                    query = q,
                    platform = current.selectedPlatform,
                    page = 1,
                )
            }.onSuccess { outcome ->
                val allRequestedFailed = when (current.selectedPlatform) {
                    VideoSearchPlatform.ALL -> outcome.youtubeFailed && outcome.bilibiliFailed
                    VideoSearchPlatform.YOUTUBE -> outcome.youtubeFailed
                    VideoSearchPlatform.BILIBILI -> outcome.bilibiliFailed
                }
                val errMsg = if (allRequestedFailed && outcome.items.isEmpty()) {
                    app.getString(R.string.video_search_network_error)
                } else {
                    null
                }
                _videoSearchState.update {
                    it.copy(
                        isSearching = false,
                        isLoadingMore = false,
                        currentPage = 1,
                        canLoadMore = outcome.items.isNotEmpty(),
                        results = outcome.items,
                        errorMessage = errMsg,
                    )
                }
            }.onFailure { e ->
                _videoSearchState.update {
                    it.copy(
                        isSearching = false,
                        isLoadingMore = false,
                        canLoadMore = false,
                        errorMessage = e.message?.takeIf { m -> m.isNotBlank() }
                            ?: app.getString(R.string.video_search_network_error),
                    )
                }
            }
        }
    }

    fun loadMoreVideoSearchResults() {
        val current = _videoSearchState.value
        val q = current.query.trim()
        if (q.isEmpty() || current.isSearching || current.isLoadingMore || !current.canLoadMore) return
        val nextPage = current.currentPage + 1
        val app = getApplication<Application>()
        videoSearchJob?.cancel()
        videoSearchJob = viewModelScope.launch(vmExceptionHandler) {
            _videoSearchState.update { it.copy(isLoadingMore = true, errorMessage = null) }
            runCatching {
                VideoSearchEngine.searchWithDiagnostics(
                    query = q,
                    platform = current.selectedPlatform,
                    page = nextPage,
                )
            }.onSuccess { outcome ->
                val merged = (current.results + outcome.items).distinctBy { it.watchUrl }
                val addedAny = merged.size > current.results.size
                val allRequestedFailed = when (current.selectedPlatform) {
                    VideoSearchPlatform.ALL -> outcome.youtubeFailed && outcome.bilibiliFailed
                    VideoSearchPlatform.YOUTUBE -> outcome.youtubeFailed
                    VideoSearchPlatform.BILIBILI -> outcome.bilibiliFailed
                }
                if (allRequestedFailed && outcome.items.isEmpty()) {
                    _snackbarEvents.tryEmit(app.getString(R.string.video_search_network_error))
                }
                _videoSearchState.update {
                    it.copy(
                        isLoadingMore = false,
                        currentPage = if (addedAny) nextPage else it.currentPage,
                        canLoadMore = addedAny,
                        results = merged,
                    )
                }
            }.onFailure {
                _videoSearchState.update { it.copy(isLoadingMore = false) }
                _snackbarEvents.tryEmit(app.getString(R.string.video_search_network_error))
            }
        }
    }

    fun notifyVideoSearchLinkCopied() {
        _snackbarEvents.tryEmit(getApplication<Application>().getString(R.string.video_search_link_copied))
    }

    fun previewVideoSearchItem(item: VideoSearchResultItem) {
        val fallbackDur = VideoSearchEngine.parseDurationLabelToMs(item.durationLabel)
        _videoSearchState.update {
            it.copy(
                activePreview = VideoSearchPreviewInfo(
                    item = item,
                    isLoading = true,
                    durationMs = fallbackDur,
                )
            )
        }
        viewModelScope.launch(vmExceptionHandler) {
            val lang = _targetLanguage.value
            runCatching {
                urlExtractor.extract(item.watchUrl, preferredLanguage = lang)
            }.onSuccess { meta ->
                val currentItem = _videoSearchState.value.activePreview?.item
                if (currentItem?.id == item.id) {
                    _videoSearchState.update { st ->
                        st.copy(
                            activePreview = VideoSearchPreviewInfo(
                                item = item,
                                isLoading = false,
                                playableStreamUrl = meta.playableVideoUrl,
                                playableHeaders = meta.playableVideoHeaders,
                                durationMs = meta.durationMs?.takeIf { d -> d > 0L } ?: fallbackDur,
                                captionPreview = meta.captionText?.take(240),
                                errorMessage = null,
                            )
                        )
                    }
                }
            }.onFailure { e ->
                val currentItem = _videoSearchState.value.activePreview?.item
                if (currentItem?.id == item.id) {
                    _videoSearchState.update { st ->
                        st.copy(
                            activePreview = VideoSearchPreviewInfo(
                                item = item,
                                isLoading = false,
                                playableStreamUrl = null,
                                durationMs = fallbackDur,
                                errorMessage = e.message?.takeIf { m -> m.isNotBlank() },
                            )
                        )
                    }
                }
            }
        }
    }

    fun dismissVideoSearchPreview() {
        _videoSearchState.update { it.copy(activePreview = null) }
    }

    fun sendVideoSearchItemToRecap(item: VideoSearchResultItem) {
        _videoSearchState.update { it.copy(isOpen = false, activePreview = null) }
        _activeTool.value = DashboardTool.RECAP
        _inputMode.value = InputMode.URL
        _videoUrl.value = item.watchUrl
        _selectedTab.value = DashboardTab.HOME
        inspectVideoUrl()
    }

    fun sendVideoSearchItemToSplitter(item: VideoSearchResultItem) {
        _videoSearchState.update { it.copy(isOpen = false, activePreview = null) }
        openEpisodeSplitter()
        _episodeSplitterState.update { it.copy(sourceUrl = item.watchUrl, sourceTitle = item.title) }
        inspectUrlForSplitter()
    }

    fun sendVideoSearchItemToDownload(item: VideoSearchResultItem) {
        _videoSearchState.update { it.copy(isOpen = false, activePreview = null) }
        _activeTool.value = DashboardTool.DOWNLOAD
        _inputMode.value = InputMode.URL
        _videoUrl.value = item.watchUrl
        _urlDirectDownloadState.value = UrlDirectDownloadState()
        _cameFromEpisodeSplitter.value = false
        _selectedTab.value = DashboardTab.HOME
        inspectVideoUrl()
    }

    fun selectServer(serverName: String) {
        _selectedServer.value = serverName
    }

    fun setLanguage(language: AppLanguage) {
        _appLanguage.value = language
    }

    fun selectTargetLanguage(language: RecapTargetLanguage) {
        if (_uiState.value is RecapUiState.Processing) return
        _targetLanguage.value = language
    }

    fun selectChunkWindowMinutes(minutes: Int) {
        if (_uiState.value is RecapUiState.Processing) return
        _chunkWindowMinutes.value = minutes.coerceIn(1, 30)
    }

    fun setInputMode(mode: InputMode) {
        if (_uiState.value is RecapUiState.Processing) return
        _inputMode.value = mode
        if (_uiState.value is RecapUiState.Error) {
            _uiState.value = RecapUiState.Idle
        }
    }

    fun updateVideoUrl(url: String) {
        if (_uiState.value is RecapUiState.Processing) return
        _videoUrl.value = url
        _urlDirectDownloadState.value = UrlDirectDownloadState()
        val readyUrl = (_urlInspectionState.value as? UrlInspectionState.Ready)?.metadata?.url
        if (readyUrl != url.trim()) {
            _urlInspectionState.value = UrlInspectionState.Idle
        }
        if (_uiState.value is RecapUiState.Error) {
            _uiState.value = RecapUiState.Idle
        }
        scheduleDraftAutoSave()
    }

    fun downloadCurrentUrlVideoToGallery() {
        val app = getApplication<Application>()
        if (_urlDirectDownloadState.value.isDownloading) return
        val trimmed = normalizeUrlOrNull(_videoUrl.value)
        if (trimmed == null) {
            _urlDirectDownloadState.value = UrlDirectDownloadState(
                errorMessage = app.getString(R.string.err_invalid_url)
            )
            return
        }
        if (_videoUrl.value != trimmed) {
            _videoUrl.value = trimmed
        }
        urlDirectDownloadJob?.cancel()
        urlDirectDownloadJob = viewModelScope.launch(vmExceptionHandler) {
            _urlDirectDownloadState.value = UrlDirectDownloadState(isDownloading = true, progress = 0.04f)
            runCatching {
                val cachedMeta = (_urlInspectionState.value as? UrlInspectionState.Ready)
                    ?.metadata
                    ?.takeIf { it.url == trimmed && !it.playableVideoUrl.isNullOrBlank() }
                val meta = cachedMeta ?: urlExtractor.extract(trimmed, preferredLanguage = _targetLanguage.value).also {
                    _urlInspectionState.value = UrlInspectionState.Ready(it)
                }
                val streamUrl = meta.playableVideoUrl?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException(app.getString(R.string.url_extract_failed))
                if (UrlVideoDownloader.isHlsManifestUrl(streamUrl)) {
                    throw IllegalStateException(app.getString(R.string.splitter_url_hls_no_cut))
                }
                val downloadedFile = UrlVideoDownloader.downloadToCache(
                    context = app,
                    streamUrl = streamUrl,
                    headers = meta.playableVideoHeaders,
                    onProgress = { progress, _, _ ->
                        _urlDirectDownloadState.update {
                            it.copy(isDownloading = true, progress = (progress * 0.9f).coerceIn(0.05f, 0.92f))
                        }
                    },
                )
                val safeTitle = meta.title
                    .replace(Regex("""[^A-Za-z0-9._-]"""), "_")
                    .take(40)
                    .ifBlank { "mini_recap_video" }
                deviceMediaSaver.saveVideoToGallery(
                    sourceFile = downloadedFile,
                    fileName = "${safeTitle}_${System.currentTimeMillis()}.mp4",
                    onProgress = { _, _, _ -> },
                )
            }.onSuccess {
                _urlDirectDownloadState.value = UrlDirectDownloadState(
                    isDownloading = false,
                    progress = 1f,
                    isSaved = true,
                    errorMessage = null,
                )
                _snackbarEvents.tryEmit(app.getString(R.string.msg_url_download_saved))
            }.onFailure { e ->
                if (e is CancellationException) throw e
                Log.e(TAG, "Direct URL video download failed", e)
                _urlDirectDownloadState.value = UrlDirectDownloadState(
                    isDownloading = false,
                    progress = 0f,
                    isSaved = false,
                    errorMessage = e.message?.takeIf { it.isNotBlank() }
                        ?: app.getString(R.string.msg_mp4_save_failed),
                )
            }
        }
    }

    fun generateDirectTextToVoice() {
        if (_uiState.value is RecapUiState.Processing) return
        val app = getApplication<Application>()
        val trimmed = _textInput.value.trim()
        if (trimmed.isEmpty()) {
            _uiState.value = RecapUiState.Error(app.getString(R.string.err_no_text_input))
            return
        }
        activeTtsSpeaker.stop()
        _isTimelinePlaying.value = false
        _playheadMs.value = 0L
        _measuredCueDurations.value = emptyMap()
        _syncedVoiceWavPath.value = null
        _muxExportState.value = MuxExportState.Idle
        _isInlineEditMode.value = false
        _hasScriptEdits.value = false
        _rewritingCueIndex.value = null

        val doubleSplit = trimmed.split(Regex("""\n\s*\n+""")).map { it.trim() }.filter { it.isNotEmpty() }
        val paragraphs = when {
            doubleSplit.size > 1 -> doubleSplit
            else -> {
                val singleSplit = trimmed.split(Regex("""\n+""")).map { it.trim() }.filter { it.isNotEmpty() }
                if (singleSplit.size > 1) singleSplit else EdgeFreeTtsClient.splitTextForFreeTts(trimmed, maxChars = 320)
            }
        }.ifEmpty { listOf(trimmed) }

        val estDurationMs = LongFormRecapEngine.estimateTextDurationMs(trimmed, 30_000L)
        val cues = SrtFormatter.buildCues(paragraphs, estDurationMs)
        val srtContent = SrtFormatter.renderSrt(cues)
        val firstLine = paragraphs.firstOrNull().orEmpty().trim()
        val title = if (firstLine.length > 36) firstLine.take(36) + "…" else firstLine.ifBlank { "Text to Voice" }

        val rawResult = RecapResult(
            sourceTitle = title,
            durationMs = estDurationMs,
            paragraphs = paragraphs,
            srtCues = cues,
            srtContent = srtContent,
            isDemoOutput = false,
            toolUsed = DashboardTool.DUBBING,
            targetLanguage = _targetLanguage.value,
            processedChunkCount = 1,
        )
        _rawSuccessResult = rawResult
        _initialRawSuccessResult = rawResult
        _editableCues.value = cues
        val finalResult = AutoDisclaimerFormatter.applyToRecapResult(rawResult, disclaimerConfig.value)
        _uiState.value = RecapUiState.Success(finalResult)
        _segmentSourceDraft.value = rawResult.fullScript
        _contentSegments.value = SrtFormatter.splitContentIntoSegments(
            rawText = rawResult.fullScript,
            targetParts = _segmentTargetCount.value,
            totalDurationMs = rawResult.durationMs,
            existingCues = rawResult.srtCues,
        )
        scanScriptForDollarSafe()
        scheduleDraftAutoSave(immediate = true)
        generateAudioOutputWav(textOverride = rawResult.fullScript)
    }

    fun returnToEpisodeSplitterFromResult() {
        openEpisodeSplitter()
    }

    fun inspectVideoUrl() {
        if (_uiState.value is RecapUiState.Processing) return
        if (_urlInspectionState.value is UrlInspectionState.Loading) return
        val app = getApplication<Application>()
        val raw = _videoUrl.value
        val trimmed = normalizeUrlOrNull(raw)
        if (trimmed == null) {
            _urlInspectionState.value = UrlInspectionState.Error(app.getString(R.string.err_invalid_url))
            return
        }
        if (_videoUrl.value != trimmed) {
            _videoUrl.value = trimmed
        }

        val lang = _targetLanguage.value
        viewModelScope.launch(vmExceptionHandler) {
            _urlInspectionState.value = UrlInspectionState.Loading
            runCatching {
                urlExtractor.extract(trimmed, preferredLanguage = lang)
            }.onSuccess { metadata ->
                _urlInspectionState.value = UrlInspectionState.Ready(metadata)
                if ((metadata.durationMs ?: 0L) > MAX_RECAP_DURATION_MS) {
                    _snackbarEvents.tryEmit(app.getString(R.string.msg_recap_15min_limit_warning))
                }
            }.onFailure { e ->
                Log.w(TAG, "URL metadata extraction failed", e)
                _urlInspectionState.value = UrlInspectionState.Error(
                    e.message?.takeIf { it.isNotBlank() } ?: app.getString(R.string.url_extract_failed)
                )
            }
        }
    }

    fun applyExtractedCaptionsToTextMode() {
        val meta = (_urlInspectionState.value as? UrlInspectionState.Ready)?.metadata ?: return
        val textPayload = meta.captionText?.takeIf { it.isNotBlank() }
            ?: meta.description?.takeIf { it.isNotBlank() }
            ?: return
        _textInput.value = textPayload
        _inputMode.value = InputMode.TEXT
        _snackbarEvents.tryEmit(getApplication<Application>().getString(R.string.msg_url_captions_applied))
    }

    fun updateTextInput(text: String) {
        if (_uiState.value is RecapUiState.Processing) return
        _textInput.value = text
        if (_uiState.value is RecapUiState.Error) {
            _uiState.value = RecapUiState.Idle
        }
        scheduleDraftAutoSave()
    }

    // -------------------------------------------------------------------------
    // External .srt File Import & Project Draft Save / Resume
    // -------------------------------------------------------------------------

    fun importSrtFromUri(uri: Uri) {
        if (_uiState.value is RecapUiState.Processing) return
        val app = getApplication<Application>()
        viewModelScope.launch(vmExceptionHandler) {
            runCatching {
                ExternalSrtImporter.readFromUri(app, uri)
            }.onSuccess { doc ->
                _importedSrt.value = doc
                if (_uiState.value is RecapUiState.Error) {
                    _uiState.value = RecapUiState.Idle
                }
                scheduleDraftAutoSave(immediate = true)
                _snackbarEvents.tryEmit(app.getString(R.string.msg_srt_imported, doc.fileName, doc.cues.size))
            }.onFailure { e ->
                Log.e(TAG, "Failed to import external .srt/.vtt file", e)
                val msg = e.message?.takeIf { it.isNotBlank() } ?: app.getString(R.string.err_import_srt_failed)
                _uiState.value = RecapUiState.Error(msg)
            }
        }
    }

    fun loadImportedSrtIntoWorkspace() {
        val doc = _importedSrt.value ?: return
        if (_uiState.value is RecapUiState.Processing) return
        val app = getApplication<Application>()
        activeTtsSpeaker.stop()
        _isTimelinePlaying.value = false
        _playheadMs.value = 0L
        _measuredCueDurations.value = emptyMap()
        _syncedVoiceWavPath.value = null
        _muxExportState.value = MuxExportState.Idle
        _rewritingCueIndex.value = null
        _socialKitState.value = SocialKitUiState.Idle

        val rawResult = RecapResult(
            sourceTitle = doc.sourceTitle,
            durationMs = doc.totalDurationMs.coerceAtLeast(4_000L),
            paragraphs = doc.cues.map { it.text },
            srtCues = doc.cues,
            srtContent = doc.rawSrtContent,
            isDemoOutput = false,
            toolUsed = _activeTool.value ?: DashboardTool.SRT,
            targetLanguage = _targetLanguage.value,
            processedChunkCount = 1,
        )
        _rawSuccessResult = rawResult
        _initialRawSuccessResult = rawResult
        _editableCues.value = doc.cues
        _hasScriptEdits.value = false
        _isInlineEditMode.value = true

        val finalResult = AutoDisclaimerFormatter.applyToRecapResult(rawResult, disclaimerConfig.value)
        _uiState.value = RecapUiState.Success(finalResult)
        _segmentSourceDraft.value = finalResult.fullScript
        _contentSegments.value = SrtFormatter.splitContentIntoSegments(
            rawText = finalResult.fullScript,
            targetParts = _segmentTargetCount.value,
            totalDurationMs = finalResult.durationMs,
            existingCues = finalResult.srtCues,
        )
        generateSocialKit(skipRemoteInQuotaSaver = true)
        analyzeViralHooksAndScript(skipRemoteInQuotaSaver = true)
        scanScriptForDollarSafe()
        scheduleDraftAutoSave(immediate = true)
        _snackbarEvents.tryEmit(app.getString(R.string.msg_srt_loaded_studio, doc.cues.size))
    }

    fun sendImportedSrtToTextTranslate() {
        val doc = _importedSrt.value ?: return
        if (_uiState.value is RecapUiState.Processing) return
        _textInput.value = doc.plainScript
        _inputMode.value = InputMode.TEXT
        if (_uiState.value is RecapUiState.Error) {
            _uiState.value = RecapUiState.Idle
        }
        scheduleDraftAutoSave(immediate = true)
    }

    fun clearImportedSrt() {
        if (_uiState.value is RecapUiState.Processing) return
        _importedSrt.value = null
    }

    fun saveProjectDraftNow(showSnackbar: Boolean = true) {
        val app = getApplication<Application>()
        val draft = buildCurrentProjectDraftSnapshot() ?: return
        viewModelScope.launch(vmExceptionHandler) {
            draftRepository.saveDraft(draft)
            if (showSnackbar) {
                _snackbarEvents.tryEmit(app.getString(R.string.msg_draft_saved))
            }
        }
    }

    fun resumeProjectDraft(draft: ProjectDraft) {
        if (_uiState.value is RecapUiState.Processing) return
        val app = getApplication<Application>()
        activeTtsSpeaker.stop()
        _isTimelinePlaying.value = false
        _playheadMs.value = 0L
        lastTriggeredCueIndex = null
        _measuredCueDurations.value = emptyMap()
        _syncedVoiceWavPath.value = null
        _muxExportState.value = MuxExportState.Idle
        _muxSaveState.value = DeviceSaveState.Idle
        _audioOutputState.value = AudioOutputUiState.Idle
        _rewritingCueIndex.value = null

        currentDraftId = draft.draftId
        _activeTool.value = draft.tool
        _inputMode.value = draft.inputMode
        _videoUrl.value = draft.videoUrl
        _textInput.value = draft.textInput
        _targetLanguage.value = draft.targetLanguage
        _chunkWindowMinutes.value = draft.chunkWindowMinutes
        _selectedVoice.value = draft.selectedVoice
        _ttsSpeechRate.value = draft.ttsSpeechRate
        _ttsPitch.value = draft.ttsPitch
        _selectedSocialPlatform.value = draft.selectedSocialPlatform
        _syncConfig.update { it.copy(voiceProfile = draft.selectedVoice) }
        _selectedTab.value = DashboardTab.HOME

        val restoredResult = draft.recapResult
        if (restoredResult != null) {
            _rawSuccessResult = restoredResult
            _initialRawSuccessResult = restoredResult
            _editableCues.value = InlineScriptSrtEditorEngine.ensureAlignedCues(restoredResult)
            _hasScriptEdits.value = draft.hasScriptEdits
            _isInlineEditMode.value = false

            val finalResult = AutoDisclaimerFormatter.applyToRecapResult(restoredResult, disclaimerConfig.value)
            _uiState.value = RecapUiState.Success(finalResult)
            _segmentSourceDraft.value = finalResult.fullScript
            _contentSegments.value = SrtFormatter.splitContentIntoSegments(
                rawText = finalResult.fullScript,
                targetParts = _segmentTargetCount.value,
                totalDurationMs = finalResult.durationMs,
                existingCues = finalResult.srtCues,
            )
            scanScriptForDollarSafe()
        } else {
            _rawSuccessResult = null
            _initialRawSuccessResult = null
            _editableCues.value = emptyList()
            _hasScriptEdits.value = false
            _isInlineEditMode.value = false
            _segmentSourceDraft.value = draft.textInput
            _contentSegments.value = emptyList()
            _uiState.value = RecapUiState.Idle
        }

        _socialKitState.value = draft.socialKit?.let { SocialKitUiState.Ready(it) } ?: SocialKitUiState.Idle
        if (restoredResult != null) {
            analyzeViralHooksAndScript(skipRemoteInQuotaSaver = true)
        } else {
            _viralScriptState.value = ViralScriptUiState.Idle
        }

        val uriStr = draft.videoUriString
        if (!uriStr.isNullOrBlank()) {
            val parsedUri = Uri.parse(uriStr)
            _selectedVideo.value = SelectedVideoInfo(
                uri = parsedUri,
                displayName = draft.videoDisplayName ?: draft.title,
                durationMs = draft.videoDurationMs,
                fileSizeBytes = null,
                width = null,
                height = null,
                thumbnail = null,
            )
            viewModelScope.launch(vmExceptionHandler) {
                val refreshed = runCatching { metadataReader.inspect(parsedUri) }.getOrNull()
                if (refreshed is VideoInspectionResult.Valid) {
                    _selectedVideo.value = refreshed.info
                }
            }
        } else {
            _selectedVideo.value = null
        }

        _snackbarEvents.tryEmit(app.getString(R.string.msg_draft_resumed, draft.title))
    }

    fun deleteProjectDraft(draftId: String) {
        val app = getApplication<Application>()
        viewModelScope.launch(vmExceptionHandler) {
            draftRepository.deleteDraft(draftId)
            if (currentDraftId == draftId) {
                currentDraftId = java.util.UUID.randomUUID().toString()
            }
            _snackbarEvents.tryEmit(app.getString(R.string.msg_draft_deleted))
        }
    }

    private fun scheduleDraftAutoSave(immediate: Boolean = false) {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch(vmExceptionHandler) {
            if (!immediate) delay(700L)
            val snapshot = buildCurrentProjectDraftSnapshot() ?: return@launch
            draftRepository.saveDraft(snapshot)
        }
    }

    private fun buildCurrentProjectDraftSnapshot(): ProjectDraft? {
        val raw = _rawSuccessResult
        val video = _selectedVideo.value
        val url = _videoUrl.value.trim()
        val text = _textInput.value.trim()
        val imported = _importedSrt.value
        if (raw == null && video == null && url.isEmpty() && text.isEmpty() && imported == null) {
            return null
        }

        val tool = _activeTool.value ?: raw?.toolUsed ?: DashboardTool.RECAP
        val draftTitle = raw?.sourceTitle?.takeIf { it.isNotBlank() }
            ?: video?.displayName?.takeIf { it.isNotBlank() }
            ?: imported?.sourceTitle?.takeIf { it.isNotBlank() }
            ?: url.takeIf { it.isNotBlank() }
            ?: text.lineSequence().firstOrNull()?.take(48)?.takeIf { it.isNotBlank() }
            ?: tool.title

        val kit = (_socialKitState.value as? SocialKitUiState.Ready)?.kit

        return ProjectDraft(
            draftId = currentDraftId,
            title = draftTitle,
            updatedAtMillis = System.currentTimeMillis(),
            tool = tool,
            inputMode = _inputMode.value,
            videoUriString = video?.uri?.toString(),
            videoDisplayName = video?.displayName,
            videoDurationMs = video?.durationMs ?: 0L,
            videoUrl = _videoUrl.value,
            textInput = _textInput.value,
            targetLanguage = _targetLanguage.value,
            chunkWindowMinutes = _chunkWindowMinutes.value,
            selectedVoice = _selectedVoice.value,
            ttsSpeechRate = _ttsSpeechRate.value,
            ttsPitch = _ttsPitch.value,
            recapResult = raw,
            hasScriptEdits = _hasScriptEdits.value,
            selectedSocialPlatform = _selectedSocialPlatform.value,
            socialKit = kit,
            importedSrtFileName = imported?.fileName,
            importedSrtCueCount = imported?.cues?.size ?: 0,
        )
    }

    fun saveLocalApiKey(rawKey: String) {
        saveLocalGeminiKeyAtSlot(0, rawKey)
    }

    fun clearLocalApiKey() {
        clearLocalGeminiKeyAtSlot(0)
    }

    fun saveLocalGeminiKeyAtSlot(slotIndex: Int, rawKey: String) {
        val app = getApplication<Application>()
        val cleaned = rawKey.trim()
        if (cleaned.isEmpty()) {
            clearLocalGeminiKeyAtSlot(slotIndex)
            return
        }
        val saved = apiKeyStore.saveGeminiKeyAtSlot(slotIndex, cleaned)
        if (!saved) {
            _snackbarEvents.tryEmit(app.getString(R.string.err_gemini_key_invalid_format))
            return
        }
        syncNeuralGeminiKeyFromStore()
        val msg = if (slotIndex == 0) {
            app.getString(R.string.msg_api_key_saved)
        } else {
            app.getString(R.string.msg_gemini_key_slot_saved, slotIndex + 1)
        }
        _snackbarEvents.tryEmit(msg)
    }

    fun clearLocalGeminiKeyAtSlot(slotIndex: Int) {
        apiKeyStore.clearGeminiKeyAtSlot(slotIndex)
        syncNeuralGeminiKeyFromStore()
        val app = getApplication<Application>()
        val msg = if (slotIndex == 0) {
            app.getString(R.string.msg_api_key_cleared)
        } else {
            app.getString(R.string.msg_gemini_key_slot_cleared, slotIndex + 1)
        }
        _snackbarEvents.tryEmit(msg)
    }

    fun selectActiveGeminiSlot(slotIndex: Int) {
        apiKeyStore.selectActiveGeminiSlot(slotIndex)
        syncNeuralGeminiKeyFromStore()
    }

    fun resetGeminiKeyLimits() {
        apiKeyStore.resetGeminiKeyLimits()
        syncNeuralGeminiKeyFromStore()
        _snackbarEvents.tryEmit(getApplication<Application>().getString(R.string.msg_gemini_limits_reset))
    }

    fun saveLocalAssemblyKey(rawKey: String) {
        saveLocalAssemblyKeyAtSlot(0, rawKey)
    }

    fun clearLocalAssemblyKey() {
        clearLocalAssemblyKeyAtSlot(0)
    }

    fun saveLocalAssemblyKeyAtSlot(slotIndex: Int, rawKey: String) {
        apiKeyStore.saveAssemblyKeyAtSlot(slotIndex, rawKey)
        val app = getApplication<Application>()
        if (rawKey.isNotBlank()) {
            val msg = if (slotIndex == 0) {
                app.getString(R.string.msg_assembly_key_saved)
            } else {
                app.getString(R.string.msg_assembly_key_slot_saved, slotIndex + 1)
            }
            _snackbarEvents.tryEmit(msg)
        } else {
            val msg = if (slotIndex == 0) {
                app.getString(R.string.msg_assembly_key_cleared)
            } else {
                app.getString(R.string.msg_assembly_key_slot_cleared, slotIndex + 1)
            }
            _snackbarEvents.tryEmit(msg)
        }
    }

    fun clearLocalAssemblyKeyAtSlot(slotIndex: Int) {
        apiKeyStore.clearAssemblyKeyAtSlot(slotIndex)
        val app = getApplication<Application>()
        val msg = if (slotIndex == 0) {
            app.getString(R.string.msg_assembly_key_cleared)
        } else {
            app.getString(R.string.msg_assembly_key_slot_cleared, slotIndex + 1)
        }
        _snackbarEvents.tryEmit(msg)
    }

    fun selectActiveAssemblySlot(slotIndex: Int) {
        apiKeyStore.selectActiveAssemblySlot(slotIndex)
    }

    fun resetAssemblyKeyLimits() {
        apiKeyStore.resetAssemblyKeyLimits()
        _snackbarEvents.tryEmit(getApplication<Application>().getString(R.string.msg_assembly_limits_reset))
    }

    fun selectGeminiModel(model: GeminiModelOption) {
        apiKeyStore.selectGeminiModel(model)
    }

    fun toggleAutoDisclaimer(enabled: Boolean) {
        disclaimerStore.setEnabled(enabled)
        syncDisclaimerAcrossStates()
    }

    fun updateDisclaimerText(text: String) {
        disclaimerStore.updateText(text)
        syncDisclaimerAcrossStates()
    }

    fun resetDisclaimerToDefault() {
        disclaimerStore.resetDefault()
        syncDisclaimerAcrossStates()
    }

    private fun syncDisclaimerAcrossStates() {
        val currentConfig = disclaimerStore.state.value
        _timelineEditorState.update { it.copy(disclaimerConfig = currentConfig) }
        val base = _rawSuccessResult
        if (base != null && _uiState.value is RecapUiState.Success) {
            val finalResult = AutoDisclaimerFormatter.applyToRecapResult(base, currentConfig)
            _uiState.value = RecapUiState.Success(finalResult)
            _timelineEditorState.update { it.copy(subtitleCues = finalResult.srtCues) }
        }
    }

    // -------------------------------------------------------------------------
    // Smart Fair Use Guard & Auto-Optimizer
    // -------------------------------------------------------------------------

    fun selectFairUsePlatform(platform: FairUsePlatformTarget) {
        smartFairUseStore.update { it.copy(platform = platform) }
    }

    fun updateFairUseWorkTitle(title: String) {
        smartFairUseStore.update { it.copy(originalWorkTitle = title) }
    }

    fun updateFairUseCreator(creator: String) {
        smartFairUseStore.update { it.copy(originalCreatorOrStudio = creator) }
    }

    fun applySmartDisclaimerToVideo(text: String) {
        disclaimerStore.setEnabled(true)
        disclaimerStore.updateText(text)
        syncDisclaimerAcrossStates()
        _snackbarEvents.tryEmit(getApplication<Application>().getString(R.string.msg_fairuse_applied))
    }

    fun applyOneTapSmartFairUseFix() {
        val app = getApplication<Application>()
        val cfg = smartFairUseStore.state.value
        val recap = _rawSuccessResult ?: (_uiState.value as? RecapUiState.Success)?.result
        val timeline = _timelineEditorState.value
        val plan = SmartFairUseEngine.buildAutoFixPlan(
            config = cfg,
            currentShield = copyrightShieldStore.state.value,
            currentSyncConfig = _syncConfig.value,
            currentClips = timeline.clips,
            recapResult = recap,
        )

        disclaimerStore.setEnabled(plan.disclaimerConfig.enabled)
        disclaimerStore.updateText(plan.disclaimerConfig.text)
        copyrightShieldStore.update { plan.shieldConfig }
        _syncConfig.value = plan.syncConfig
        bgmStore.saveOriginalAudioShield(
            pitchShift = plan.syncConfig.originalPitchShift,
            antiFingerprintEq = plan.syncConfig.antiFingerprintEqEnabled,
        )
        _timelineEditorState.update { state ->
            state.copy(
                clips = plan.slicedClips,
                selectedClipId = plan.slicedClips.firstOrNull()?.id ?: state.selectedClipId,
                copyrightShield = plan.shieldConfig,
                disclaimerConfig = plan.disclaimerConfig,
                originalAudioEnvelope = plan.syncConfig.toOriginalAudioEnvelopeConfig(),
                exportedFilePath = null,
                exportError = null,
            )
        }
        syncDisclaimerAcrossStates()

        val updatedReport = SmartFairUseEngine.evaluateReport(
            config = cfg,
            recapResult = recap,
            disclaimerConfig = plan.disclaimerConfig,
            syncConfig = plan.syncConfig,
            shieldConfig = plan.shieldConfig,
            timelineClips = plan.slicedClips,
            watermarkEnabled = timeline.watermarkConfig.enabled,
            hardsubMaskEnabled = timeline.hardsubMask.enabled,
        )
        _snackbarEvents.tryEmit(app.getString(R.string.msg_fairuse_optimized, updatedReport.overallScore))
    }

    // -------------------------------------------------------------------------
    // AI Script & .srt Timeline Inline Editor Actions
    // -------------------------------------------------------------------------

    fun toggleInlineEditMode(enabled: Boolean? = null) {
        if (_rawSuccessResult == null) return
        val next = enabled ?: !_isInlineEditMode.value
        _isInlineEditMode.value = next
    }

    fun updateInlineCueText(index: Int, newText: String) {
        val base = _rawSuccessResult ?: return
        val updated = InlineScriptSrtEditorEngine.updateCueText(base, index, newText)
        applyInlineResultEdit(updated, stopActiveTts = false)
    }

    fun nudgeInlineCueTiming(index: Int, deltaStartMs: Long, deltaEndMs: Long) {
        val base = _rawSuccessResult ?: return
        val updated = InlineScriptSrtEditorEngine.adjustCueTiming(
            result = base,
            index = index,
            deltaStartMs = deltaStartMs,
            deltaEndMs = deltaEndMs,
            preventOverlap = true,
        )
        applyInlineResultEdit(updated, stopActiveTts = true)
    }

    fun setInlineCueTiming(index: Int, startMs: Long, endMs: Long) {
        val base = _rawSuccessResult ?: return
        val updated = InlineScriptSrtEditorEngine.setCueExactTiming(
            result = base,
            index = index,
            startMs = startMs,
            endMs = endMs,
        )
        applyInlineResultEdit(updated, stopActiveTts = true)
    }

    fun shiftAllInlineCues(offsetMs: Long) {
        val base = _rawSuccessResult ?: return
        val updated = InlineScriptSrtEditorEngine.shiftAllCues(base, offsetMs)
        applyInlineResultEdit(updated, stopActiveTts = true)
    }

    fun insertInlineCueAfter(afterIndex: Int) {
        val base = _rawSuccessResult ?: return
        val updated = InlineScriptSrtEditorEngine.insertCueAfter(base, afterIndex, defaultText = "")
        applyInlineResultEdit(updated, stopActiveTts = true)
    }

    fun deleteInlineCue(index: Int) {
        val base = _rawSuccessResult ?: return
        val updated = InlineScriptSrtEditorEngine.deleteCueAt(base, index)
        applyInlineResultEdit(updated, stopActiveTts = true)
    }

    fun splitInlineCue(index: Int) {
        val base = _rawSuccessResult ?: return
        val updated = InlineScriptSrtEditorEngine.splitCueAtMidpoint(base, index)
        applyInlineResultEdit(updated, stopActiveTts = true)
    }

    fun resetInlineScriptEdits() {
        val initial = _initialRawSuccessResult ?: return
        val app = getApplication<Application>()
        _rawSuccessResult = initial
        _editableCues.value = InlineScriptSrtEditorEngine.ensureAlignedCues(initial)
        _hasScriptEdits.value = false
        _measuredCueDurations.value = emptyMap()
        _syncedVoiceWavPath.value = null
        _muxExportState.value = MuxExportState.Idle
        _audioOutputState.value = AudioOutputUiState.Idle
        _isTimelinePlaying.value = false
        activeTtsSpeaker.stop()
        syncDisclaimerAcrossStates()
        val finalResult = (_uiState.value as? RecapUiState.Success)?.result
        if (finalResult != null) {
            _segmentSourceDraft.value = finalResult.fullScript
            _contentSegments.value = SrtFormatter.splitContentIntoSegments(
                rawText = finalResult.fullScript,
                targetParts = _segmentTargetCount.value,
                totalDurationMs = finalResult.durationMs,
                existingCues = finalResult.srtCues,
            )
        }
        _snackbarEvents.tryEmit(app.getString(R.string.msg_inline_reset_done))
    }

    fun rewriteInlineCueWithAi(index: Int) {
        if (_rewritingCueIndex.value != null) return
        val base = _rawSuccessResult ?: return
        val cues = InlineScriptSrtEditorEngine.ensureAlignedCues(base)
        if (index !in cues.indices) return
        val app = getApplication<Application>()
        if (!hasAnyAiBackend()) {
            _snackbarEvents.tryEmit(app.getString(R.string.err_gemini_key_required))
            return
        }

        val currentCueText = cues[index].text.trim()
        val langRule = base.targetLanguage.spokenRule
        val prompt = buildString {
            append("Rewrite and polish ONLY this single video narration cue (#${index + 1}) so it sounds crisp, vivid, and natural for timing. ")
            append(langRule)
            append(" Keep length similar so it fits the same subtitle duration (~${(cues[index].endMs - cues[index].startMs) / 1000.0}s). Return ONLY the refined cue text.")
        }

        viewModelScope.launch(vmExceptionHandler) {
            _rewritingCueIndex.value = index
            runCatching {
                executeTextWithGeminiPool(
                    userPrompt = prompt,
                    style = GeminiTextGenerationStyle.RECAP_SCRIPT,
                    contextText = currentCueText.ifBlank { base.sourceTitle },
                    rawMode = false,
                ).first
            }.onSuccess { polished ->
                val cleaned = polished.lineSequence()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .joinToString(" ")
                if (cleaned.isNotEmpty()) {
                    val latestBase = _rawSuccessResult ?: base
                    val updated = InlineScriptSrtEditorEngine.updateCueText(latestBase, index, cleaned)
                    applyInlineResultEdit(updated, stopActiveTts = true)
                    _snackbarEvents.tryEmit(app.getString(R.string.msg_inline_ai_polished, index + 1))
                }
            }.onFailure { e ->
                Log.e(TAG, "Inline cue AI polish failed", e)
                val msg = if (GeminiRecapAiRepository.isGeoLocationBlockedError(e)) {
                    app.getString(R.string.err_gemini_geo_blocked)
                } else {
                    e.message ?: app.getString(R.string.err_processing_failed)
                }
                _snackbarEvents.tryEmit(msg)
            }
            _rewritingCueIndex.value = null
        }
    }

    private fun applyInlineResultEdit(updatedRaw: RecapResult, stopActiveTts: Boolean) {
        _rawSuccessResult = updatedRaw
        _editableCues.value = updatedRaw.srtCues
        _hasScriptEdits.value = _initialRawSuccessResult != null && updatedRaw != _initialRawSuccessResult
        _measuredCueDurations.value = emptyMap()
        _syncedVoiceWavPath.value = null
        _muxExportState.value = MuxExportState.Idle
        _audioOutputState.value = AudioOutputUiState.Idle
        _isTimelinePlaying.value = false
        if (stopActiveTts) {
            activeTtsSpeaker.stop()
        }
        syncDisclaimerAcrossStates()
        val finalResult = (_uiState.value as? RecapUiState.Success)?.result
        if (finalResult != null) {
            _segmentSourceDraft.value = finalResult.fullScript
            _contentSegments.value = SrtFormatter.splitContentIntoSegments(
                rawText = finalResult.fullScript,
                targetParts = _segmentTargetCount.value,
                totalDurationMs = finalResult.durationMs,
                existingCues = finalResult.srtCues,
            )
            _dollarSafeReport.value = DollarSafeCensorEngine.scanScriptAndCues(
                script = finalResult.fullScript,
                cues = finalResult.srtCues,
            )
        }
        scheduleDraftAutoSave()
    }

    fun onVideoPicked(uri: Uri) {
        if (_uiState.value is RecapUiState.Processing) return
        activeTtsSpeaker.stop()
        _isTimelinePlaying.value = false
        _playheadMs.value = 0L
        _muxExportState.value = MuxExportState.Idle
        _muxSaveState.value = DeviceSaveState.Idle
        _syncedVoiceWavPath.value = null
        _rawSuccessResult = null
        _initialRawSuccessResult = null
        _editableCues.value = emptyList()
        _isInlineEditMode.value = false
        _hasScriptEdits.value = false
        _rewritingCueIndex.value = null
        _socialKitState.value = SocialKitUiState.Idle
        _viralScriptState.value = ViralScriptUiState.Idle
        viewModelScope.launch(vmExceptionHandler) {
            _isInspectingVideo.value = true
            try {
                when (val inspection = metadataReader.inspect(uri)) {
                    is VideoInspectionResult.Valid -> {
                        _selectedVideo.value = inspection.info
                        _uiState.value = RecapUiState.Idle
                        refreshZeroKeyCheckpointAndSafety(inspection.info)
                        if (inspection.info.durationMs > MAX_RECAP_DURATION_MS) {
                            _snackbarEvents.tryEmit(
                                getApplication<Application>().getString(R.string.msg_recap_15min_limit_warning)
                            )
                        }
                    }
                    is VideoInspectionResult.TooLong -> {
                        _selectedVideo.value = null
                        val formatted = SrtFormatter.formatDurationReadable(inspection.durationMs)
                        val msg = getApplication<Application>().getString(
                            R.string.err_video_too_long,
                            formatted,
                        )
                        _uiState.value = RecapUiState.Error(msg)
                    }
                    VideoInspectionResult.Unreadable -> {
                        _selectedVideo.value = null
                        val msg = getApplication<Application>().getString(R.string.err_video_unreadable)
                        _uiState.value = RecapUiState.Error(msg)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to inspect picked video", e)
                _selectedVideo.value = null
                _uiState.value = RecapUiState.Error(
                    getApplication<Application>().getString(R.string.err_video_unreadable)
                )
            } finally {
                _isInspectingVideo.value = false
            }
        }
    }

    fun clearSelectedVideo() {
        if (_uiState.value is RecapUiState.Processing) return
        activeTtsSpeaker.stop()
        _isTimelinePlaying.value = false
        _playheadMs.value = 0L
        _selectedVideo.value = null
        pendingSplitterClips = emptyList()
        _muxExportState.value = MuxExportState.Idle
        _syncedVoiceWavPath.value = null
        refreshZeroKeyCheckpointAndSafety(null)
        if (_uiState.value is RecapUiState.Error) {
            _uiState.value = RecapUiState.Idle
        }
    }

    fun startRecap(selectedWindowsOverride: List<RecapTimeWindow> = emptyList()) {
        if (_uiState.value is RecapUiState.Processing) return
        if (selectedWindowsOverride.isEmpty()) {
            pendingSplitterClips = emptyList()
        }
        activeTtsSpeaker.stop()
        _isTimelinePlaying.value = false
        _playheadMs.value = 0L
        lastTriggeredCueIndex = null
        _measuredCueDurations.value = emptyMap()
        _syncedVoiceWavPath.value = null
        _muxExportState.value = MuxExportState.Idle
        _isInlineEditMode.value = false
        _hasScriptEdits.value = false
        _rewritingCueIndex.value = null
        _initialRawSuccessResult = null
        _editableCues.value = emptyList()
        _socialKitState.value = SocialKitUiState.Idle
        _viralScriptState.value = ViralScriptUiState.Idle

        val app = getApplication<Application>()
        val currentTool = _activeTool.value ?: DashboardTool.RECAP

        val lang = _targetLanguage.value
        val chunkMinutes = _chunkWindowMinutes.value
        val viralConfig = _viralScriptConfig.value
        val turboCfg = _turboConfig.value

        val request: RecapRequest = when (_inputMode.value) {
            InputMode.FILE -> {
                val video = _selectedVideo.value
                if (video == null) {
                    _uiState.value = RecapUiState.Error(app.getString(R.string.err_no_input))
                    return
                }
                RecapRequest.LocalVideo(
                    info = video,
                    toolMode = currentTool,
                    targetLanguage = lang,
                    chunkWindowMinutes = chunkMinutes,
                    selectedWindows = selectedWindowsOverride,
                    viralScriptConfig = viralConfig,
                    turboConfig = turboCfg,
                )
            }
            InputMode.URL -> {
                val rawUrl = _videoUrl.value.trim()
                if (rawUrl.isEmpty()) {
                    _uiState.value = RecapUiState.Error(app.getString(R.string.err_no_input))
                    return
                }
                val trimmed = normalizeUrlOrNull(rawUrl)
                if (trimmed == null) {
                    _uiState.value = RecapUiState.Error(app.getString(R.string.err_invalid_url))
                    return
                }
                if (_videoUrl.value != trimmed) {
                    _videoUrl.value = trimmed
                }
                val cachedMeta = (_urlInspectionState.value as? UrlInspectionState.Ready)
                    ?.metadata
                    ?.takeIf { it.url == trimmed }
                RecapRequest.VideoUrl(
                    url = trimmed,
                    toolMode = currentTool,
                    targetLanguage = lang,
                    chunkWindowMinutes = chunkMinutes,
                    extractedMetadata = cachedMeta,
                    selectedWindows = selectedWindowsOverride,
                    viralScriptConfig = viralConfig,
                    turboConfig = turboCfg,
                )
            }
            InputMode.TEXT -> {
                val trimmed = _textInput.value.trim()
                if (trimmed.isEmpty()) {
                    _uiState.value = RecapUiState.Error(app.getString(R.string.err_no_text_input))
                    return
                }
                RecapRequest.TextInput(
                    text = trimmed,
                    toolMode = currentTool,
                    targetLanguage = lang,
                    chunkWindowMinutes = chunkMinutes,
                    selectedWindows = selectedWindowsOverride,
                    viralScriptConfig = viralConfig,
                    turboConfig = turboCfg,
                )
            }
            InputMode.COMIC_PDF -> {
                val comicState = _comicPdfState.value
                val readyComicVideo = comicState.builtVideoInfo ?: _selectedVideo.value
                if (readyComicVideo == null) {
                    if (loadedComicBitmaps.isNotEmpty()) {
                        buildVideoFromComicOrPdf(autoRunRecapAfter = true)
                    } else {
                        _uiState.value = RecapUiState.Error(app.getString(R.string.err_no_input))
                    }
                    return
                }
                val comicContextNote = ComicPdfRecapEngine.buildComicRecapContextNotes(
                    sourceLabel = comicState.sourceLabel.ifBlank { readyComicVideo.displayName },
                    sourceTypeLabel = comicState.sourceTypeLabel.ifBlank { "Manhwa / Comic Panels" },
                    panelCount = comicState.panelCount.coerceAtLeast(1),
                    totalDurationMs = readyComicVideo.durationMs,
                    userNotes = comicState.extraContextNotes,
                )
                val mergedNotes = listOf(viralConfig.characterBibleNotes.trim(), comicContextNote)
                    .filter { it.isNotEmpty() }
                    .joinToString("\n\n")
                RecapRequest.LocalVideo(
                    info = readyComicVideo,
                    toolMode = currentTool,
                    targetLanguage = lang,
                    chunkWindowMinutes = chunkMinutes,
                    selectedWindows = selectedWindowsOverride,
                    viralScriptConfig = viralConfig.copy(characterBibleNotes = mergedNotes),
                    turboConfig = turboCfg,
                )
            }
        }

        val useDirectOfflineAuto = repository == null && !hasAnyAiBackend()
        val activeRepository = resolveRepository()
        val writerLabel = if (useDirectOfflineAuto) "No-Key Auto Analyzer" else resolveWriterLabel()

        recapProcessingJob?.cancel()
        recapProcessingJob = viewModelScope.launch(vmExceptionHandler) {
            _showSrtPreview.value = false
            try {
                val finalRequest = if (request is RecapRequest.VideoUrl && request.extractedMetadata == null) {
                    _uiState.value = RecapUiState.Processing(
                        stage = ProcessingStage.EXTRACTING_AUDIO,
                        progress = 0.08f,
                        statusDetail = app.getString(R.string.url_inspect_loading),
                        completedChunks = 0,
                        totalChunks = 1,
                        currentChunkIndex = 0,
                        writerLabel = writerLabel,
                        speakerContextSummary = resolveSpeakerContextSummary(request),
                    )
                    val fetchedMeta = runCatching {
                        urlExtractor.extract(request.url, preferredLanguage = lang)
                    }.onSuccess { meta ->
                        _urlInspectionState.value = UrlInspectionState.Ready(meta)
                    }.onFailure { e ->
                        Log.w(TAG, "Auto URL extraction skipped cleanly during recap", e)
                    }.getOrNull()
                    request.copy(extractedMetadata = fetchedMeta)
                } else {
                    request
                }

                val exceeds15MinLimit = when (finalRequest) {
                    is RecapRequest.LocalVideo -> {
                        if (finalRequest.selectedWindows.isNotEmpty()) {
                            finalRequest.selectedWindows.sumOf { (it.endMs - it.startMs).coerceAtLeast(1_000L) } > MAX_RECAP_DURATION_MS
                        } else {
                            finalRequest.info.durationMs > MAX_RECAP_DURATION_MS
                        }
                    }
                    is RecapRequest.VideoUrl -> {
                        if (finalRequest.selectedWindows.isNotEmpty()) {
                            finalRequest.selectedWindows.sumOf { (it.endMs - it.startMs).coerceAtLeast(1_000L) } > MAX_RECAP_DURATION_MS
                        } else {
                            val estDur = finalRequest.extractedMetadata?.durationMs
                                ?: LongFormRecapEngine.estimateTextDurationMs(
                                    finalRequest.extractedMetadata?.captionText.orEmpty(),
                                    90_000L,
                                )
                            estDur > MAX_RECAP_DURATION_MS
                        }
                    }
                    is RecapRequest.TextInput -> {
                        if (finalRequest.selectedWindows.isNotEmpty()) {
                            finalRequest.selectedWindows.sumOf { (it.endMs - it.startMs).coerceAtLeast(1_000L) } > MAX_RECAP_DURATION_MS
                        } else {
                            LongFormRecapEngine.estimateTextDurationMs(finalRequest.text, 75_000L) > MAX_RECAP_DURATION_MS
                        }
                    }
                }
                if (exceeds15MinLimit) {
                    _snackbarEvents.tryEmit(app.getString(R.string.msg_recap_15min_limit_warning))
                }

                val speakerSummary = resolveSpeakerContextSummary(finalRequest)
                var fellBackToOfflineAuto = false
                val result = generateRecapWithZeroKeyAutoFallback(
                    request = finalRequest,
                    activeRepository = activeRepository,
                    forceOfflineAuto = useDirectOfflineAuto,
                    onFallbackTriggered = { reason ->
                        fellBackToOfflineAuto = true
                        _snackbarEvents.tryEmit(reason)
                    },
                    onProgressDetail = { stage, progress, detail ->
                        val chunkMeta = ChunkProgressAndSpeakerEngine.parseChunkProgressMeta(detail, stage, progress)
                        val cleanDetail = ChunkProgressAndSpeakerEngine.stripStructuredChunkMarker(detail)
                        _uiState.value = RecapUiState.Processing(
                            stage = stage,
                            progress = progress,
                            statusDetail = cleanDetail,
                            completedChunks = chunkMeta.completedChunks,
                            totalChunks = chunkMeta.totalChunks,
                            currentChunkIndex = chunkMeta.currentChunkIndex,
                            writerLabel = if (fellBackToOfflineAuto) "No-Key Auto Analyzer" else writerLabel,
                            speakerContextSummary = speakerSummary,
                        )
                    },
                )
                _rawSuccessResult = result
                _initialRawSuccessResult = result
                _editableCues.value = InlineScriptSrtEditorEngine.ensureAlignedCues(result)
                _hasScriptEdits.value = false
                val finalResult = AutoDisclaimerFormatter.applyToRecapResult(result, disclaimerConfig.value)
                _uiState.value = RecapUiState.Success(finalResult)
                pendingSplitterPartTool?.let { (donePart, doneTool) ->
                    pendingSplitterPartTool = null
                    val activeSid = _episodeSplitterState.value.activeSessionId
                    val updatedSessions = if (!activeSid.isNullOrBlank()) {
                        savedLongVideoRepository.markPartCompleted(activeSid, donePart)
                    } else {
                        _episodeSplitterState.value.savedSessions
                    }
                    _episodeSplitterState.update { curr ->
                        val updatedSet = curr.completedPartTools[donePart].orEmpty() + doneTool
                        curr.copy(
                            completedPartTools = curr.completedPartTools + (donePart to updatedSet),
                            savedSessions = updatedSessions,
                        )
                    }
                }
                if (finalResult.isTruncatedAtMaxLimit) {
                    _snackbarEvents.tryEmit(
                        finalResult.limitNoticeMessage ?: app.getString(R.string.msg_recap_15min_limit_warning)
                    )
                } else if (useDirectOfflineAuto) {
                    _snackbarEvents.tryEmit(app.getString(R.string.msg_auto_recap_offline_used))
                }
                _segmentSourceDraft.value = finalResult.fullScript
                _contentSegments.value = SrtFormatter.splitContentIntoSegments(
                    rawText = finalResult.fullScript,
                    targetParts = _segmentTargetCount.value,
                    totalDurationMs = finalResult.durationMs,
                    existingCues = finalResult.srtCues,
                )
                generateSocialKit(skipRemoteInQuotaSaver = true)
                analyzeViralHooksAndScript(skipRemoteInQuotaSaver = true)
                scanScriptForDollarSafe()
                scheduleDraftAutoSave(immediate = true)
                if (_autoVoiceAfterRecap.value && finalResult.paragraphs.isNotEmpty()) {
                    generateAudioOutputWav(textOverride = finalResult.fullScript)
                }
            } catch (e: CancellationException) {
                pendingSplitterPartTool = null
                throw e
            } catch (e: Exception) {
                pendingSplitterPartTool = null
                Log.e(TAG, "Recap generation failed", e)
                _rawSuccessResult = null
                _initialRawSuccessResult = null
                _editableCues.value = emptyList()
                val detail = e.localizedMessage?.takeIf { it.isNotBlank() }
                val uiError = when {
                    GeminiRecapAiRepository.isGeoLocationBlockedError(e) ->
                        app.getString(R.string.err_gemini_geo_blocked)
                    GeminiRecapAiRepository.isModelOverloadedOrUnavailableError(e) -> {
                        val baseMsg = app.getString(R.string.err_gemini_server_busy)
                        if (detail != null) "$baseMsg\n($detail)" else baseMsg
                    }
                    else -> {
                        val baseMsg = app.getString(R.string.err_processing_failed)
                        if (detail != null) "$baseMsg\n($detail)" else baseMsg
                    }
                }
                _uiState.value = RecapUiState.Error(uiError)
            }
        }
    }

    private suspend fun generateRecapWithZeroKeyAutoFallback(
        request: RecapRequest,
        activeRepository: RecapAiRepository,
        forceOfflineAuto: Boolean,
        precomputedAudioBuckets: List<AudioEnergyBucket>? = null,
        onScannedAudioBuckets: ((List<AudioEnergyBucket>) -> Unit)? = null,
        onFallbackTriggered: (String) -> Unit = {},
        skipAssemblyStt: Boolean = false,
        onProgressDetail: (ProcessingStage, Float, String?) -> Unit,
    ): RecapResult {
        val app = getApplication<Application>()
        val assemblyProvider: (suspend (RecapRequest.LocalVideo, List<RecapTimeWindow>, (ProcessingStage, Float, String?) -> Unit) -> String?)? =
            if (skipAssemblyStt) {
                null
            } else {
                { localReq, windows, progress ->
                    transcribeLocalVideoWithAssemblyAi(
                        request = localReq,
                        windows = windows,
                        onProgressDetail = progress,
                    )
                }
            }
        if (forceOfflineAuto) {
            return LocalAutoRecapEngine.generateOfflineAutoRecap(
                request = request,
                context = app,
                precomputedAudioBuckets = precomputedAudioBuckets,
                onScannedAudioBuckets = onScannedAudioBuckets,
                assemblyTranscriptProvider = assemblyProvider,
                onProgressDetail = onProgressDetail,
            )
        }
        return try {
            activeRepository.generateLongFormRecap(request, onProgressDetail)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Preserve explicit custom test/injected repository failures while rescuing real Gemini blocks/missing keys
            if (repository != null) throw e
            val isRecoverableZeroKeyCase = GeminiRecapAiRepository.isGeoLocationBlockedError(e) ||
                GeminiRecapAiRepository.isGeminiKeyLimitOrAuthError(e) ||
                GeminiRecapAiRepository.isModelOverloadedOrUnavailableError(e) ||
                e is java.io.IOException ||
                e is IllegalStateException
            if (!isRecoverableZeroKeyCase) throw e

            val notice = if (GeminiRecapAiRepository.isGeoLocationBlockedError(e)) {
                app.getString(R.string.msg_auto_recap_geo_fallback_used)
            } else {
                app.getString(R.string.msg_auto_recap_offline_used)
            }
            onFallbackTriggered(notice)
            LocalAutoRecapEngine.generateOfflineAutoRecap(
                request = request,
                context = app,
                precomputedAudioBuckets = precomputedAudioBuckets,
                onScannedAudioBuckets = onScannedAudioBuckets,
                assemblyTranscriptProvider = assemblyProvider,
                onProgressDetail = onProgressDetail,
            )
        }
    }

    private suspend fun transcribeLocalVideoWithAssemblyAi(
        request: RecapRequest.LocalVideo,
        windows: List<RecapTimeWindow>,
        onProgressDetail: (ProcessingStage, Float, String?) -> Unit,
    ): String? {
        val app = getApplication<Application>()
        val candidates = apiKeyStore.getOrderedActiveAssemblyKeys(advanceRoundRobin = true)
            .filter { it.second.isNotBlank() }
        if (candidates.isEmpty() || windows.isEmpty()) return null

        val parts = withContext(Dispatchers.IO) {
            windows.mapIndexedNotNull { idx, win ->
                val pct = 0.34f + ((idx.toFloat() / windows.size.toFloat()) * 0.42f)
                onProgressDetail(
                    ProcessingStage.TRANSCRIBING,
                    pct,
                    "AssemblyAI Speech-to-Text (${idx + 1}/${windows.size}) • ${win.label}…",
                )
                val wav = LongFormRecapEngine.extractWindowedMonoWav(
                    context = app,
                    videoUri = request.info.uri,
                    startMs = win.startMs,
                    endMs = win.endMs,
                    applyVadSilenceTrim = _turboConfig.value.enableVadSilenceSkip,
                ) ?: return@mapIndexedNotNull null
                try {
                    val rotated = if (idx == 0) {
                        candidates
                    } else {
                        val shift = idx.mod(candidates.size)
                        candidates.drop(shift) + candidates.take(shift)
                    }
                    runCatching {
                        LongFormRecapEngine.transcribeWithAssemblyAiFailover(
                            wavFile = wav,
                            candidateKeys = rotated,
                            httpClient = manualGeminiHttpClient,
                            onKeyLimitReached = { slotIdx, _ ->
                                if (slotIdx >= 0) {
                                    apiKeyStore.markAssemblyKeyLimited(slotIdx)
                                    val nextReady = apiKeyStore.getOrderedActiveAssemblyKeys(advanceRoundRobin = false)
                                        .firstOrNull()?.first
                                    if (nextReady != null && nextReady >= 0 && nextReady != slotIdx) {
                                        _snackbarEvents.tryEmit(
                                            app.getString(
                                                R.string.msg_assembly_key_auto_switched,
                                                slotIdx + 1,
                                                nextReady + 1,
                                            )
                                        )
                                    }
                                }
                            },
                        )
                    }.getOrNull()?.trim()?.takeIf { it.isNotEmpty() }
                } finally {
                    runCatching { wav.delete() }
                }
            }
        }
        return parts.joinToString("\n\n").trim().takeIf { it.isNotEmpty() }
    }

    fun stopRecapProcessing() {
        pendingSplitterPartTool = null
        recapProcessingJob?.cancel()
        recapProcessingJob = null
        zeroKeyPipelineJob?.cancel()
        zeroKeyPipelineJob = null
        audioGenJob?.cancel()
        activeTtsSpeaker.stop()
        ExportJobRegistry.cancelActiveExport()
        val wasActive = _uiState.value is RecapUiState.Processing ||
            _zeroKeyPipelineState.value.status is ZeroKeyAutoPipelineStatus.Running
        if (_uiState.value is RecapUiState.Processing) {
            _uiState.value = RecapUiState.Idle
        }
        if (_zeroKeyPipelineState.value.status is ZeroKeyAutoPipelineStatus.Running) {
            _zeroKeyPipelineState.update { it.copy(status = ZeroKeyAutoPipelineStatus.Idle) }
        }
        if (wasActive) {
            _snackbarEvents.tryEmit(getApplication<Application>().getString(R.string.processing_stopped_msg))
        }
    }

    private fun resolveWriterLabel(): String = when {
        hasUserGeminiKeys() -> "Gemini AI"
        firebaseAiGateway.isAvailable() -> "Built-in Gemini AI"
        else -> "Mini Recap AI"
    }

    private fun resolveSpeakerContextSummary(request: RecapRequest): String? {
        val notes = _viralScriptConfig.value.characterBibleNotes
        val rawTexts = when (request) {
            is RecapRequest.TextInput -> listOf(request.text)
            is RecapRequest.VideoUrl -> listOfNotNull(
                request.extractedMetadata?.captionText,
                request.extractedMetadata?.captionCues?.joinToString("\n") { it.text },
            )
            is RecapRequest.LocalVideo -> listOfNotNull(
                _importedSrt.value?.cues?.joinToString("\n") { it.text },
            )
        }
        return ChunkProgressAndSpeakerEngine.analyzeSpeakerContext(
            rawTexts = rawTexts,
            characterBibleNotes = notes,
        ).badgeSummaryMm
    }

    private fun resolveRepository(): RecapAiRepository {
        if (repository != null) return repository
        return if (hasAnyAiBackend()) {
            geminiRepository
        } else {
            placeholderRepository
        }
    }

    private fun invalidateVoiceOutputs() {
        audioGenJob?.cancel()
        audioGenJob = null
        stopGeneratedAudioPlayback()
        if (_audioOutputState.value !is AudioOutputUiState.Idle) {
            _audioOutputState.value = AudioOutputUiState.Idle
        }
        _syncedVoiceWavPath.value = null
        _muxExportState.value = MuxExportState.Idle
    }

    private fun restartActiveSpeechIfPlaying() {
        if (!ttsState.value.isSpeaking) return
        val paragraphs = resolvePlayableParagraphs()
        if (paragraphs.isNotEmpty()) {
            speakParagraphListWithCast(paragraphs)
        }
    }

    private fun speakParagraphListWithCast(paragraphs: List<String>) {
        val cleaned = paragraphs.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) return
        val castBeats = com.example.data.VoiceCastPlanner.splitIntoCastBeats(
            paragraphs = cleaned,
            varietyCastEnabled = _voiceVarietyCastEnabled.value,
            maxChars = 360,
        )
        if (castBeats.isEmpty()) return
        val hybridSpeaker = activeTtsSpeaker as? NeuralHybridTtsSpeaker
        if (hybridSpeaker != null) {
            val assignments = com.example.data.VoiceCastPlanner.planParagraphCast(
                paragraphs = castBeats,
                baseConfig = neuralVoiceStore.state.value,
                baseProfile = _selectedVoice.value,
                varietyCastEnabled = _voiceVarietyCastEnabled.value,
            )
            hybridSpeaker.speakCastParagraphsTuned(
                assignments = assignments,
                speechRateMultiplier = _ttsSpeechRate.value,
                pitchMultiplier = _ttsPitch.value,
            )
        } else {
            activeTtsSpeaker.speakParagraphsTuned(
                paragraphs = castBeats,
                profile = _selectedVoice.value,
                speechRateMultiplier = _ttsSpeechRate.value,
                pitchMultiplier = _ttsPitch.value,
            )
        }
    }

    fun selectVoice(profile: BurmeseVoiceProfile) {
        val voiceConfig = neuralVoiceStore.state.value
        val canonicalEdge = if (profile == BurmeseVoiceProfile.NILA) {
            "my-MM-NilarNeural"
        } else {
            "my-MM-ThihaNeural"
        }
        val currentEdge = voiceConfig.edgeVoiceName.trim()
        val isFreeClone = currentEdge.contains("#freeclone_", ignoreCase = true)
        val needsEdgeSnap = voiceConfig.engine == NeuralVoiceEngineType.EDGE_TTS &&
            !isFreeClone &&
            !currentEdge.equals(canonicalEdge, ignoreCase = true)
        if (_selectedVoice.value == profile && !needsEdgeSnap) return
        _selectedVoice.value = profile
        neuralVoiceStore.syncFromProfile(profile)
        _syncConfig.update { it.copy(voiceProfile = profile) }
        invalidateVoiceOutputs()
        restartActiveSpeechIfPlaying()
    }

    fun syncNeuralGeminiKeyFromStore() {
        neuralVoiceStore.syncGeminiApiKey(apiKeyStore.getEffectiveGeminiKey().orEmpty())
    }

    fun selectNeuralVoiceEngine(engine: NeuralVoiceEngineType) {
        val wasSpeaking = ttsState.value.isSpeaking
        activeTtsSpeaker.stop()
        syncNeuralGeminiKeyFromStore()
        neuralVoiceStore.selectEngine(engine)
        neuralVoiceStore.syncFromProfile(_selectedVoice.value)
        invalidateVoiceOutputs()
        if (wasSpeaking) {
            val paragraphs = resolvePlayableParagraphs()
            if (paragraphs.isNotEmpty()) {
                speakParagraphListWithCast(paragraphs)
            }
        }
    }

    fun selectGeminiTtsModel(model: GeminiTtsModelOption) {
        neuralVoiceStore.selectGeminiTtsModel(model)
        invalidateVoiceOutputs()
        restartActiveSpeechIfPlaying()
    }

    fun selectGeminiNeuralVoice(voiceName: String) {
        neuralVoiceStore.selectGeminiVoice(voiceName)
        syncProfileFromPresetOrName(NeuralVoiceEngineType.GEMINI_TTS, voiceName)
        invalidateVoiceOutputs()
        restartActiveSpeechIfPlaying()
    }

    fun selectEdgeNeuralVoice(voiceName: String) {
        val cleanName = voiceName.trim()
        val prev = neuralVoiceStore.state.value
        val isSame = prev.engine == NeuralVoiceEngineType.EDGE_TTS &&
            prev.edgeVoiceName.equals(cleanName, ignoreCase = true)
        neuralVoiceStore.selectEngine(NeuralVoiceEngineType.EDGE_TTS)
        neuralVoiceStore.selectEdgeVoice(cleanName)
        syncProfileFromPresetOrName(NeuralVoiceEngineType.EDGE_TTS, cleanName)
        if (isSame) return
        invalidateVoiceOutputs()
        restartActiveSpeechIfPlaying()
    }

    fun selectStrictEdgeVoice(voiceId: String) {
        val canonicalVoice = com.example.data.EdgeFreeTtsClient.normalizeStrictEdgeVoiceId(voiceId)
        val profile = if (canonicalVoice == "my-MM-NilarNeural") {
            BurmeseVoiceProfile.NILA
        } else {
            BurmeseVoiceProfile.THIHA
        }
        val prev = neuralVoiceStore.state.value
        val isSame = prev.engine == NeuralVoiceEngineType.EDGE_TTS &&
            prev.edgeVoiceName.equals(canonicalVoice, ignoreCase = true) &&
            _selectedVoice.value == profile
        if (isSame) return
        val wasSpeaking = ttsState.value.isSpeaking
        _selectedVoice.value = profile
        _syncConfig.update { it.copy(voiceProfile = profile) }
        neuralVoiceStore.selectEngine(NeuralVoiceEngineType.EDGE_TTS)
        neuralVoiceStore.selectEdgeVoice(canonicalVoice)
        invalidateVoiceOutputs()
        if (wasSpeaking) {
            val paragraphs = resolvePlayableParagraphs()
            if (paragraphs.isNotEmpty()) {
                speakStrictEdgeParagraphs(paragraphs, canonicalVoice)
            }
        }
    }

    /**
     * 1-tap action to lock the free, clearest native Burmese neural voice
     * (Edge Free Neural • my-MM-ThihaNeural) across all Recap, Recap-to-Recap,
     * Original-to-Recap, Dubbing, and Batch Queue pipelines.
     */
    fun activateEdgeFreeThihaForRecaps() {
        val app = getApplication<Application>()
        val targetVoice = NeuralVoiceConfig.DEFAULT_EDGE_VOICE_MALE
        activeTtsSpeaker.stop()
        _selectedVoice.value = BurmeseVoiceProfile.THIHA
        _syncConfig.update { it.copy(voiceProfile = BurmeseVoiceProfile.THIHA) }
        neuralVoiceStore.selectEngine(NeuralVoiceEngineType.EDGE_TTS)
        neuralVoiceStore.selectEdgeVoice(targetVoice)
        invalidateVoiceOutputs()
        _snackbarEvents.tryEmit(app.getString(R.string.nv_edge_thiha_connected_msg))
    }

    fun toggleStrictEdgeListen() {
        if (ttsState.value.isSpeaking || ttsState.value.isLoading) {
            activeTtsSpeaker.stop()
            return
        }
        val paragraphs = resolvePlayableParagraphs()
        if (paragraphs.isEmpty()) return
        val cfg = neuralVoiceStore.state.value
        val hasNonEdgeReady = cfg.engine != NeuralVoiceEngineType.EDGE_TTS &&
            cfg.engine != NeuralVoiceEngineType.DEVICE_TTS &&
            cfg.isEngineReady(cfg.engine)
        if (hasNonEdgeReady) {
            speakParagraphListWithCast(paragraphs)
            return
        }
        val isFreeClone = cfg.edgeVoiceName.contains("#freeclone_", ignoreCase = true)
        val matchingEdgeVoice = when {
            cfg.engine == NeuralVoiceEngineType.EDGE_TTS && isFreeClone ->
                cfg.edgeVoiceName.trim()
            cfg.engine == NeuralVoiceEngineType.EDGE_TTS &&
                EdgeFreeTtsClient.isLikelyFemaleVoiceName(cfg.edgeVoiceName) == (_selectedVoice.value == BurmeseVoiceProfile.NILA) ->
                cfg.edgeVoiceName.trim().ifEmpty { currentCanonicalEdgeVoiceId() }
            else -> currentCanonicalEdgeVoiceId()
        }
        if (cfg.engine != NeuralVoiceEngineType.EDGE_TTS) {
            neuralVoiceStore.selectEngine(NeuralVoiceEngineType.EDGE_TTS)
            neuralVoiceStore.selectEdgeVoice(matchingEdgeVoice)
        }
        speakStrictEdgeParagraphs(paragraphs, matchingEdgeVoice)
    }

    private fun currentCanonicalEdgeVoiceId(): String {
        return when (_selectedVoice.value) {
            BurmeseVoiceProfile.NILA -> "my-MM-NilarNeural"
            BurmeseVoiceProfile.THIHA -> "my-MM-ThihaNeural"
        }
    }

    private fun speakStrictEdgeParagraphs(paragraphs: List<String>, voiceId: String) {
        val canonicalVoice = com.example.data.EdgeFreeTtsClient.normalizeStrictEdgeVoiceId(voiceId)
        val hybridSpeaker = activeTtsSpeaker as? NeuralHybridTtsSpeaker
        if (hybridSpeaker != null) {
            hybridSpeaker.speakStrictEdgeBurmese(
                paragraphs = paragraphs,
                voiceId = voiceId,
                speechRateMultiplier = _ttsSpeechRate.value,
                pitchMultiplier = _ttsPitch.value,
            )
        } else {
            activeTtsSpeaker.speakParagraphsTuned(
                paragraphs = paragraphs,
                profile = if (canonicalVoice == "my-MM-NilarNeural") {
                    BurmeseVoiceProfile.NILA
                } else {
                    BurmeseVoiceProfile.THIHA
                },
                speechRateMultiplier = _ttsSpeechRate.value,
                pitchMultiplier = _ttsPitch.value,
            )
        }
    }

    fun selectNaraVoice(voiceId: String) {
        neuralVoiceStore.selectNaraVoice(voiceId)
        syncProfileFromPresetOrName(NeuralVoiceEngineType.NARA_MINI, voiceId)
        invalidateVoiceOutputs()
        restartActiveSpeechIfPlaying()
    }

    fun downloadNaraVoiceModel(voiceId: String) {
        val cleanId = NaraMiniModelManager.sanitizeVoiceId(voiceId)
        val app = getApplication<Application>()
        viewModelScope.launch(vmExceptionHandler) {
            naraMiniManager.downloadVoice(cleanId)
                .onSuccess {
                    neuralVoiceStore.updateReadyNaraVoices(naraMiniManager.getReadyVoices())
                    neuralVoiceStore.selectNaraVoice(cleanId)
                    syncProfileFromPresetOrName(NeuralVoiceEngineType.NARA_MINI, cleanId)
                    neuralVoiceStore.selectEngine(NeuralVoiceEngineType.NARA_MINI)
                    invalidateVoiceOutputs()
                    _snackbarEvents.tryEmit(app.getString(R.string.nv_nara_download_success, cleanId))
                }
                .onFailure { err ->
                    if (err !is kotlinx.coroutines.CancellationException) {
                        _snackbarEvents.tryEmit(
                            app.getString(R.string.nv_nara_download_failed, err.message ?: "Network error")
                        )
                    }
                }
        }
    }

    fun downloadNaraPairModels() {
        val app = getApplication<Application>()
        val pairVoices = listOf(
            NeuralVoiceConfig.DEFAULT_NARA_VOICE_MALE,
            NeuralVoiceConfig.DEFAULT_NARA_VOICE_FEMALE,
        )
        viewModelScope.launch(vmExceptionHandler) {
            var lastError: Throwable? = null
            for (voiceId in pairVoices) {
                if (!naraMiniManager.isVoiceReady(voiceId)) {
                    val res = naraMiniManager.downloadVoice(voiceId)
                    if (res.isFailure) {
                        val err = res.exceptionOrNull()
                        if (err is kotlinx.coroutines.CancellationException) break
                        lastError = err
                    }
                }
            }
            val ready = naraMiniManager.getReadyVoices()
            neuralVoiceStore.updateReadyNaraVoices(ready)
            if (pairVoices.all { it in ready }) {
                val activeNara = if (_selectedVoice.value == BurmeseVoiceProfile.NILA) {
                    NeuralVoiceConfig.DEFAULT_NARA_VOICE_FEMALE
                } else {
                    NeuralVoiceConfig.DEFAULT_NARA_VOICE_MALE
                }
                neuralVoiceStore.selectNaraVoice(activeNara)
                neuralVoiceStore.selectEngine(NeuralVoiceEngineType.NARA_MINI)
                invalidateVoiceOutputs()
                _snackbarEvents.tryEmit(app.getString(R.string.nv_nara_pair_success))
            } else if (lastError != null) {
                _snackbarEvents.tryEmit(
                    app.getString(R.string.nv_nara_download_failed, lastError.message ?: "Network error")
                )
            }
        }
    }

    fun downloadAllNaraVoiceModels() {
        val app = getApplication<Application>()
        viewModelScope.launch(vmExceptionHandler) {
            var lastError: Throwable? = null
            for (voiceId in NaraMiniModelManager.SUPPORTED_VOICES) {
                if (!naraMiniManager.isVoiceReady(voiceId)) {
                    val res = naraMiniManager.downloadVoice(voiceId)
                    if (res.isFailure) {
                        val err = res.exceptionOrNull()
                        if (err is kotlinx.coroutines.CancellationException) break
                        lastError = err
                    }
                }
            }
            val ready = naraMiniManager.getReadyVoices()
            neuralVoiceStore.updateReadyNaraVoices(ready)
            if (ready.isNotEmpty()) {
                neuralVoiceStore.selectEngine(NeuralVoiceEngineType.NARA_MINI)
                invalidateVoiceOutputs()
                _snackbarEvents.tryEmit(app.getString(R.string.nv_nara_download_success, "${ready.size}/4"))
            } else if (lastError != null) {
                _snackbarEvents.tryEmit(
                    app.getString(R.string.nv_nara_download_failed, lastError.message ?: "Network error")
                )
            }
        }
    }

    fun cancelNaraDownload(voiceId: String) {
        naraMiniManager.cancelDownload(voiceId)
    }

    fun deleteNaraVoiceModel(voiceId: String) {
        viewModelScope.launch(vmExceptionHandler) {
            naraMiniManager.deleteVoice(voiceId)
            neuralVoiceStore.updateReadyNaraVoices(naraMiniManager.getReadyVoices())
            invalidateVoiceOutputs()
        }
    }

    fun updateGeminiVoiceActingStyle(style: String) {
        neuralVoiceStore.updateGeminiActingStyle(style)
        invalidateVoiceOutputs()
    }

    fun toggleAutoVoiceAfterRecap(enabled: Boolean) {
        _autoVoiceAfterRecap.value = enabled
    }

    fun toggleVoiceVarietyCast(enabled: Boolean) {
        if (_voiceVarietyCastEnabled.value == enabled) return
        _voiceVarietyCastEnabled.value = enabled
        invalidateVoiceOutputs()
        restartActiveSpeechIfPlaying()
    }

    fun selectAndPreviewVoicePreset(
        preset: NeuralVoicePreset,
        sampleTextOverride: String? = null,
    ) {
        previewVoiceSample(
            sampleTextOverride = sampleTextOverride,
            presetOverride = preset,
        )
    }

    fun previewVoiceSample(
        sampleTextOverride: String? = null,
        presetOverride: NeuralVoicePreset? = null,
    ) {
        syncNeuralGeminiKeyFromStore()
        stopGeneratedAudioPlayback()
        val app = getApplication<Application>()

        if (presetOverride != null) {
            activeTtsSpeaker.stop()
            neuralVoiceStore.selectEngine(presetOverride.engine)
            when (presetOverride.engine) {
                NeuralVoiceEngineType.EDGE_TTS -> neuralVoiceStore.selectEdgeVoice(presetOverride.voiceIdOrName)
                NeuralVoiceEngineType.GEMINI_TTS -> neuralVoiceStore.selectGeminiVoice(presetOverride.voiceIdOrName)
                NeuralVoiceEngineType.AZURE_NEURAL_MM -> neuralVoiceStore.selectAzureVoice(presetOverride.voiceIdOrName)
                NeuralVoiceEngineType.ELEVENLABS -> neuralVoiceStore.selectElevenLabsVoice(presetOverride.voiceIdOrName)
                NeuralVoiceEngineType.FISH_AUDIO -> neuralVoiceStore.selectFishReferenceId(presetOverride.voiceIdOrName)
                NeuralVoiceEngineType.OPENAI_TTS -> neuralVoiceStore.selectOpenAiVoice(presetOverride.voiceIdOrName)
                NeuralVoiceEngineType.NARA_MINI -> neuralVoiceStore.selectNaraVoice(presetOverride.voiceIdOrName)
                NeuralVoiceEngineType.DEVICE_TTS -> Unit
            }
            val matchedProfile = if (presetOverride.isFemale) BurmeseVoiceProfile.NILA else BurmeseVoiceProfile.THIHA
            _selectedVoice.value = matchedProfile
            _syncConfig.update { it.copy(voiceProfile = matchedProfile) }
            invalidateVoiceOutputs()
        } else if (ttsState.value.isSpeaking) {
            activeTtsSpeaker.stop()
            return
        }

        val customSample = sampleTextOverride?.trim()?.takeIf { it.isNotEmpty() }
        if (presetOverride == null && _voiceVarietyCastEnabled.value) {
            val previewParagraphs = if (customSample != null) {
                listOf(customSample)
            } else {
                listOf(
                    app.getString(R.string.nv_preview_default_sample),
                    "သူမက \"ဒီကိစ္စကို ဘယ်သူမှ မသိသေးဘူးလား\" လို့ အံ့ဩတကြီး မေးလိုက်ပါတယ်။",
                    "ဗီလိန်ကြီးကတော့ အမှောင်ထဲကနေ တိုးတိုးလေး ခြိမ်းခြောက်ရယ်မောနေခဲ့တယ်။",
                    "မင်းသားက အချိန်မီ ရောက်လာပြီး အပြင်းအထန် တိုက်ခိုက်ကယ်တင်လိုက်ပါတယ်!",
                )
            }
            speakParagraphListWithCast(previewParagraphs)
            return
        }

        val sample = customSample ?: app.getString(R.string.nv_preview_default_sample)

        activeTtsSpeaker.speakParagraphsTuned(
            paragraphs = listOf(sample),
            profile = _selectedVoice.value,
            speechRateMultiplier = _ttsSpeechRate.value,
            pitchMultiplier = _ttsPitch.value,
        )
    }

    fun stopVoicePreview() {
        stopGeneratedAudioPlayback()
        activeTtsSpeaker.stop()
    }

    fun saveAzureVoiceCredentials(apiKey: String, region: String) {
        neuralVoiceStore.saveAzureCredentials(apiKey, region)
        if (apiKey.isNotBlank()) {
            neuralVoiceStore.selectEngine(NeuralVoiceEngineType.AZURE_NEURAL_MM)
        }
    }

    fun clearAzureVoiceCredentials() {
        neuralVoiceStore.clearAzureCredentials()
    }

    fun selectAzureNeuralVoice(voiceName: String) {
        neuralVoiceStore.selectAzureVoice(voiceName)
        syncProfileFromPresetOrName(NeuralVoiceEngineType.AZURE_NEURAL_MM, voiceName)
        invalidateVoiceOutputs()
        restartActiveSpeechIfPlaying()
    }

    fun saveElevenLabsApiKey(apiKey: String) {
        neuralVoiceStore.saveElevenLabsKey(apiKey)
        if (apiKey.isNotBlank()) {
            neuralVoiceStore.selectEngine(NeuralVoiceEngineType.ELEVENLABS)
        }
    }

    fun clearElevenLabsApiKey() {
        neuralVoiceStore.clearElevenLabsKey()
    }

    fun selectElevenLabsModel(model: ElevenLabsModelOption) {
        neuralVoiceStore.selectElevenLabsModel(model)
    }

    fun selectElevenLabsVoice(voiceId: String) {
        neuralVoiceStore.selectElevenLabsVoice(voiceId)
        syncProfileFromPresetOrName(NeuralVoiceEngineType.ELEVENLABS, voiceId)
        invalidateVoiceOutputs()
        restartActiveSpeechIfPlaying()
    }

    fun saveFishAudioCredentials(apiKey: String, referenceId: String) {
        neuralVoiceStore.saveFishAudioCredentials(apiKey, referenceId)
        if (apiKey.isNotBlank()) {
            neuralVoiceStore.selectEngine(NeuralVoiceEngineType.FISH_AUDIO)
        }
    }

    fun clearFishAudioCredentials() {
        neuralVoiceStore.clearFishAudioCredentials()
    }

    fun selectFishReferenceId(referenceId: String) {
        neuralVoiceStore.selectFishReferenceId(referenceId)
        syncProfileFromPresetOrName(NeuralVoiceEngineType.FISH_AUDIO, referenceId)
        invalidateVoiceOutputs()
        restartActiveSpeechIfPlaying()
    }

    fun saveOpenAiTtsKey(apiKey: String) {
        neuralVoiceStore.saveOpenAiKey(apiKey)
        if (apiKey.isNotBlank()) {
            neuralVoiceStore.selectEngine(NeuralVoiceEngineType.OPENAI_TTS)
        }
    }

    fun clearOpenAiTtsKey() {
        neuralVoiceStore.clearOpenAiKey()
    }

    fun selectOpenAiTtsVoice(voice: String) {
        neuralVoiceStore.selectOpenAiVoice(voice)
        syncProfileFromPresetOrName(NeuralVoiceEngineType.OPENAI_TTS, voice)
        invalidateVoiceOutputs()
        restartActiveSpeechIfPlaying()
    }

    private fun syncProfileFromPresetOrName(engine: NeuralVoiceEngineType, voiceIdOrName: String) {
        val isFemale = NeuralVoicePresets.isFemaleVoice(
            engine = engine,
            voiceIdOrName = voiceIdOrName,
            fallbackIsFemale = _selectedVoice.value == BurmeseVoiceProfile.NILA,
        )
        val matched = if (isFemale) BurmeseVoiceProfile.NILA else BurmeseVoiceProfile.THIHA
        _selectedVoice.value = matched
        _syncConfig.update { it.copy(voiceProfile = matched) }
    }

    fun updateOpenAiActingStyle(style: String) {
        neuralVoiceStore.updateOpenAiActingStyle(style)
    }

    fun toggleNeuralAutoFallback(enabled: Boolean) {
        neuralVoiceStore.setAutoFallbackToDevice(enabled)
    }

    fun toggleAutoLoudnessCompressor(enabled: Boolean) {
        neuralVoiceStore.setAutoLoudnessCompressorEnabled(enabled)
        invalidateVoiceOutputs()
        restartActiveSpeechIfPlaying()
    }

    fun updateCompressorStrength(strength: Float) {
        neuralVoiceStore.setCompressorStrength(strength)
        invalidateVoiceOutputs()
        restartActiveSpeechIfPlaying()
    }

    fun toggleSoftDeEsser(enabled: Boolean) {
        neuralVoiceStore.setSoftDeEsserEnabled(enabled)
        invalidateVoiceOutputs()
        restartActiveSpeechIfPlaying()
    }

    fun updateDeEsserStrength(strength: Float) {
        neuralVoiceStore.setDeEsserStrength(strength)
        invalidateVoiceOutputs()
        restartActiveSpeechIfPlaying()
    }

    fun toggleVoiceReality(enabled: Boolean) {
        neuralVoiceStore.setVoiceRealityEnabled(enabled)
        invalidateVoiceOutputs()
        restartActiveSpeechIfPlaying()
    }

    fun updateBreathingRealism(realism: Float) {
        neuralVoiceStore.setBreathingRealism(realism)
        invalidateVoiceOutputs()
    }

    fun updateEmotionExpressiveness(expressiveness: Float) {
        neuralVoiceStore.setEmotionExpressiveness(expressiveness)
        invalidateVoiceOutputs()
    }

    fun selectEmotionPreset(preset: EmotionRealityPreset) {
        neuralVoiceStore.selectEmotionPreset(preset)
        invalidateVoiceOutputs()
        restartActiveSpeechIfPlaying()
    }

    fun removeClonedVoice(voiceId: String) {
        neuralVoiceStore.removeClonedVoice(voiceId)
    }

    fun cloneVoiceFromAudioUri(uri: Uri, voiceName: String) {
        if (_voiceCloneState.value is VoiceCloneUiState.Cloning) return
        val app = getApplication<Application>()
        val apiKey = neuralVoiceStore.state.value.elevenLabsKey.trim()
        val cleanVoiceName = voiceName.trim().ifBlank { "My Recap Voice" }

        viewModelScope.launch(vmExceptionHandler) {
            _voiceCloneState.value = VoiceCloneUiState.Cloning(app.getString(R.string.nv_clone_in_progress))
            runCatching {
                val (wavBytes, decoded16k, mimeType, fileName) = withContext(Dispatchers.IO) {
                    val decoded = runCatching {
                        AndroidAudioCodecHelper.extractAndDecodeAudioToMono(
                            context = app,
                            sourceUri = uri,
                            targetSampleRate = 16_000,
                            maxDurationMs = 20_000L,
                        )
                    }.getOrNull()
                    if (decoded != null && decoded.isNotEmpty()) {
                        val tmpDir = File(app.cacheDir, "clone_tmp").apply { mkdirs() }
                        val tmpWav = File(tmpDir, "upload_${System.nanoTime()}.wav")
                        try {
                            PcmWavUtils.writeWavFile(tmpWav, decoded, 16_000)
                            val compactBytes = tmpWav.readBytes()
                            Quadruple(compactBytes, decoded, "audio/wav", "sample.wav")
                        } finally {
                            runCatching { tmpWav.delete() }
                        }
                    } else {
                        val mime = app.contentResolver.getType(uri).orEmpty().ifBlank { "audio/mpeg" }
                        val maxBytes = 8 * 1024 * 1024
                        val loaded = app.contentResolver.openInputStream(uri)?.use { stream ->
                            val buffer = ByteArray(16_384)
                            val out = ByteArrayOutputStream()
                            var total = 0
                            while (true) {
                                val read = stream.read(buffer)
                                if (read <= 0) break
                                val take = minOf(read, maxBytes - total)
                                if (take <= 0) break
                                out.write(buffer, 0, take)
                                total += take
                            }
                            out.toByteArray()
                        } ?: error("Cannot read selected audio/video file")
                        require(loaded.isNotEmpty()) { "Selected sample file is empty" }
                        val ext = if (mime.contains("wav")) "wav" else "mp3"
                        Quadruple(loaded, null, mime, "sample.$ext")
                    }
                }

                withContext(Dispatchers.IO) {
                    if (apiKey.isNotEmpty()) {
                        runCatching {
                            neuralVoiceEngine.cloneVoiceWithElevenLabsBlocking(
                                apiKey = apiKey,
                                voiceName = cleanVoiceName,
                                audioBytes = wavBytes,
                                fileName = fileName,
                                mimeType = mimeType,
                            )
                        }.getOrElse {
                            neuralVoiceEngine.cloneVoiceLocallyFreeBlocking(
                                voiceName = cleanVoiceName,
                                audioBytes = wavBytes,
                                preferMaleHint = null,
                                decodedMono16kOverride = decoded16k,
                            )
                        }
                    } else {
                        neuralVoiceEngine.cloneVoiceLocallyFreeBlocking(
                            voiceName = cleanVoiceName,
                            audioBytes = wavBytes,
                            preferMaleHint = null,
                            decodedMono16kOverride = decoded16k,
                        )
                    }
                }
            }.onSuccess { clonedEntry: ClonedVoiceEntry ->
                activateClonedVoiceAndPreview(clonedEntry)
            }.onFailure { e ->
                Log.e(TAG, "Voice clone failed", e)
                val msg = e.message ?: "Voice clone failed"
                _voiceCloneState.value = VoiceCloneUiState.Error(msg)
                _snackbarEvents.tryEmit(msg)
            }
        }
    }

    fun startMicCloneRecording(voiceName: String = "My Recap Voice") {
        val app = getApplication<Application>()
        if (_voiceCloneState.value is VoiceCloneUiState.Cloning) return
        activeTtsSpeaker.stop()
        stopGeneratedAudioPlayback()
        stopDubbedAudioPlayback()
        val res = micCloneRecorder.startRecording(
            onAutoStopped = {
                viewModelScope.launch(vmExceptionHandler) {
                    stopMicCloneRecordingAndClone(voiceName)
                }
            },
        )
        res.onFailure { err ->
            val msg = err.message ?: app.getString(R.string.nv_mic_permission_denied)
            _voiceCloneState.value = VoiceCloneUiState.Error(msg)
            _snackbarEvents.tryEmit(msg)
        }
    }

    fun stopMicCloneRecordingAndClone(voiceName: String = "My Recap Voice") {
        val app = getApplication<Application>()
        val cleanVoiceName = voiceName.trim().ifBlank { "My Recap Voice" }
        val apiKey = neuralVoiceStore.state.value.elevenLabsKey.trim()

        viewModelScope.launch(vmExceptionHandler) {
            val sampleRes = withContext(Dispatchers.IO) { micCloneRecorder.stopAndBuildSample() }
            val sample = sampleRes.getOrElse { err ->
                val msg = err.message ?: "Microphone capture failed"
                _voiceCloneState.value = VoiceCloneUiState.Error(msg)
                _snackbarEvents.tryEmit(msg)
                return@launch
            }
            _voiceCloneState.value = VoiceCloneUiState.Cloning(app.getString(R.string.nv_clone_in_progress))
            runCatching {
                withContext(Dispatchers.IO) {
                    if (apiKey.isNotEmpty()) {
                        runCatching {
                            neuralVoiceEngine.cloneVoiceWithElevenLabsBlocking(
                                apiKey = apiKey,
                                voiceName = cleanVoiceName,
                                audioBytes = sample.wavBytes,
                                fileName = sample.wavFile.name,
                                mimeType = "audio/wav",
                            )
                        }.getOrElse {
                            neuralVoiceEngine.cloneVoiceLocallyFreeBlocking(
                                voiceName = cleanVoiceName,
                                audioBytes = sample.wavBytes,
                                preferMaleHint = null,
                                decodedMono16kOverride = sample.mono16kPcm,
                            )
                        }
                    } else {
                        neuralVoiceEngine.cloneVoiceLocallyFreeBlocking(
                            voiceName = cleanVoiceName,
                            audioBytes = sample.wavBytes,
                            preferMaleHint = null,
                            decodedMono16kOverride = sample.mono16kPcm,
                        )
                    }
                }
            }.onSuccess { clonedEntry ->
                activateClonedVoiceAndPreview(clonedEntry)
            }.onFailure { e ->
                Log.e(TAG, "Mic voice clone failed", e)
                val msg = e.message ?: "Mic voice clone failed"
                _voiceCloneState.value = VoiceCloneUiState.Error(msg)
                _snackbarEvents.tryEmit(msg)
            }
        }
    }

    fun cancelMicCloneRecording() {
        micCloneRecorder.cancelRecording()
    }

    fun notifyMicPermissionDenied() {
        val msg = getApplication<Application>().getString(R.string.nv_mic_permission_denied)
        _voiceCloneState.value = VoiceCloneUiState.Error(msg)
        _snackbarEvents.tryEmit(msg)
    }

    fun selectClonedVoiceForRecap(
        entry: ClonedVoiceEntry,
        speakSample: Boolean = true,
    ) {
        val app = getApplication<Application>()
        activeTtsSpeaker.stop()
        stopGeneratedAudioPlayback()
        stopDubbedAudioPlayback()
        syncNeuralGeminiKeyFromStore()
        neuralVoiceStore.addClonedVoice(entry, setActive = true)
        syncProfileFromPresetOrName(entry.provider, entry.voiceId)
        invalidateVoiceOutputs()
        val refreshedCfg = neuralVoiceStore.state.value
        val refreshedLabel = refreshedCfg.activeVoiceLabel(_selectedVoice.value)
        val refreshedVoiceId = refreshedCfg.effectiveVoiceId(_selectedVoice.value)
        _voiceBatchStudioState.update { state ->
            val didSwitchVoice = state.activeVoiceId.isNotBlank() && state.activeVoiceId != refreshedVoiceId
            val hasGeneratedAiCues = state.items.any {
                !it.isUserRecorded && it.status == VoiceCueGenStatus.READY
            }
            state.copy(
                voiceLabel = refreshedLabel,
                activeVoiceId = refreshedVoiceId,
                availableClonedVoices = refreshedCfg.clonedVoices,
                voiceChangedNeedsRegen = if (didSwitchVoice && hasGeneratedAiCues) true else state.voiceChangedNeedsRegen,
            )
        }
        if (speakSample) {
            previewVoiceSample(sampleTextOverride = app.getString(R.string.nv_preview_default_sample))
        }
        _snackbarEvents.tryEmit(app.getString(R.string.voice_batch_clone_switched_msg, entry.name))
    }

    private fun activateClonedVoiceAndPreview(clonedEntry: ClonedVoiceEntry) {
        val app = getApplication<Application>()
        activeTtsSpeaker.stop()
        stopGeneratedAudioPlayback()
        stopDubbedAudioPlayback()
        syncNeuralGeminiKeyFromStore()
        neuralVoiceStore.addClonedVoice(clonedEntry, setActive = true)
        syncProfileFromPresetOrName(clonedEntry.provider, clonedEntry.voiceId)
        invalidateVoiceOutputs()
        _voiceCloneState.value = VoiceCloneUiState.Success(clonedEntry)
        val msgRes = if (clonedEntry.provider == NeuralVoiceEngineType.EDGE_TTS) {
            R.string.nv_msg_free_clone_success
        } else {
            R.string.nv_msg_clone_success
        }
        _snackbarEvents.tryEmit(app.getString(msgRes, clonedEntry.name))
        previewVoiceSample(sampleTextOverride = app.getString(R.string.nv_preview_default_sample))
    }

    private data class Quadruple<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
    )

    fun applyCreatorStoryVoicePreset() {
        val app = getApplication<Application>()
        activeTtsSpeaker.stop()
        syncNeuralGeminiKeyFromStore()
        neuralVoiceStore.selectEngine(NeuralVoiceEngineType.EDGE_TTS)
        neuralVoiceStore.selectEdgeVoice("my-MM-ThihaNeural#chan")
        _selectedVoice.value = BurmeseVoiceProfile.THIHA
        _syncConfig.update { it.copy(voiceProfile = BurmeseVoiceProfile.THIHA) }
        _syncedVoiceWavPath.value = null
        _muxExportState.value = MuxExportState.Idle
        _snackbarEvents.tryEmit(app.getString(R.string.nv_msg_creator_preset_applied))
    }

    fun cloneCreatorSampleVoice(voiceName: String = "ချမ်း (Chan)") {
        if (_voiceCloneState.value is VoiceCloneUiState.Cloning) return
        val app = getApplication<Application>()
        val apiKey = neuralVoiceStore.state.value.elevenLabsKey.trim()
        val cleanVoiceName = voiceName.trim().ifBlank { "ချမ်း (Chan)" }

        viewModelScope.launch(vmExceptionHandler) {
            _voiceCloneState.value = VoiceCloneUiState.Cloning(app.getString(R.string.nv_clone_in_progress))
            runCatching {
                val sampleBytes = withContext(Dispatchers.IO) {
                    app.resources.openRawResource(R.raw.creator_burmese_story_voice).use { input ->
                        input.readBytes()
                    }
                }
                withContext(Dispatchers.IO) {
                    if (apiKey.isNotEmpty()) {
                        runCatching {
                            neuralVoiceEngine.cloneVoiceWithElevenLabsBlocking(
                                apiKey = apiKey,
                                voiceName = cleanVoiceName,
                                audioBytes = sampleBytes,
                                fileName = "creator_burmese_story_voice.mp3",
                                mimeType = "audio/mpeg",
                            )
                        }.getOrElse {
                            neuralVoiceEngine.cloneVoiceLocallyFreeBlocking(
                                voiceName = cleanVoiceName,
                                audioBytes = sampleBytes,
                                preferMaleHint = true,
                            )
                        }
                    } else {
                        neuralVoiceEngine.cloneVoiceLocallyFreeBlocking(
                            voiceName = cleanVoiceName,
                            audioBytes = sampleBytes,
                            preferMaleHint = true,
                        )
                    }
                }
            }.onSuccess { clonedEntry: ClonedVoiceEntry ->
                activateClonedVoiceAndPreview(clonedEntry)
            }.onFailure { e ->
                Log.e(TAG, "Creator sample voice clone failed", e)
                val msg = e.message ?: "Voice clone failed"
                _voiceCloneState.value = VoiceCloneUiState.Error(msg)
                _snackbarEvents.tryEmit(msg)
            }
        }
    }

    fun toggleListen() {
        if (ttsState.value.isSpeaking) {
            activeTtsSpeaker.stop()
            return
        }
        val paragraphs = resolvePlayableParagraphs()
        if (paragraphs.isEmpty()) return
        speakParagraphListWithCast(paragraphs)
    }

    fun updateTtsSpeechRate(rate: Float) {
        _ttsSpeechRate.value = rate.coerceIn(0.6f, 1.6f)
        invalidateVoiceOutputs()
    }

    fun updateTtsPitch(pitch: Float) {
        _ttsPitch.value = pitch.coerceIn(0.7f, 1.4f)
        invalidateVoiceOutputs()
    }

    fun speakCustomText(rawText: String) {
        val paragraphs = rawText.split(Regex("""\n\s*\n+"""))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOfNotNull(rawText.trim().takeIf { it.isNotEmpty() }) }
        if (paragraphs.isEmpty()) return
        speakParagraphListWithCast(paragraphs)
    }

    private fun resolvePlayableParagraphs(): List<String> {
        val recapParagraphs = (_uiState.value as? RecapUiState.Success)?.result?.paragraphs
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
        if (!recapParagraphs.isNullOrEmpty()) return recapParagraphs
        val geminiText = (_geminiTextState.value as? GeminiTextUiState.Ready)?.text
        if (!geminiText.isNullOrBlank()) {
            return geminiText.split(Regex("""\n\s*\n+"""))
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        }
        val segmentBodies = _contentSegments.value.map { it.body.trim() }.filter { it.isNotEmpty() }
        if (segmentBodies.isNotEmpty()) return segmentBodies
        val draft = _segmentSourceDraft.value.trim()
        if (draft.isNotEmpty()) return listOf(draft)
        return _textInput.value.trim().takeIf { it.isNotEmpty() }?.let { listOf(it) } ?: emptyList()
    }

    // -------------------------------------------------------------------------
    // Content Segmentation / Chapter Splitting
    // -------------------------------------------------------------------------

    fun updateSegmentSourceDraft(text: String) {
        _segmentSourceDraft.value = text
    }

    fun setSegmentTargetCount(parts: Int) {
        _segmentTargetCount.value = parts.coerceIn(0, 8)
        val source = _segmentSourceDraft.value.ifBlank {
            (_uiState.value as? RecapUiState.Success)?.result?.fullScript
                ?: (_geminiTextState.value as? GeminiTextUiState.Ready)?.text
                ?: _textInput.value
        }
        if (source.isNotBlank()) {
            splitContentIntoSegments(source)
        }
    }

    fun splitContentIntoSegments(sourceOverride: String? = null) {
        val recapSuccess = (_uiState.value as? RecapUiState.Success)?.result
        val raw = (sourceOverride ?: _segmentSourceDraft.value).ifBlank {
            recapSuccess?.fullScript
                ?: (_geminiTextState.value as? GeminiTextUiState.Ready)?.text
                ?: _textInput.value
        }.trim()
        if (raw.isEmpty()) {
            _contentSegments.value = emptyList()
            return
        }
        _segmentSourceDraft.value = raw
        val totalMs = recapSuccess?.durationMs ?: 60_000L
        val cues = if (recapSuccess != null && raw == recapSuccess.fullScript && _segmentTargetCount.value == 0) {
            recapSuccess.srtCues
        } else {
            emptyList()
        }
        _contentSegments.value = SrtFormatter.splitContentIntoSegments(
            rawText = raw,
            targetParts = _segmentTargetCount.value,
            totalDurationMs = totalMs,
            existingCues = cues,
        )
    }

    fun speakSegment(segment: ContentSegment) {
        speakCustomText(segment.body)
    }

    fun notifySegmentsCopied() {
        _snackbarEvents.tryEmit(getApplication<Application>().getString(R.string.msg_segments_copied))
    }

    // -------------------------------------------------------------------------
    // Audio Output / WAV Generation
    // -------------------------------------------------------------------------

    fun generateAudioOutputWav(textOverride: String? = null) {
        audioGenJob?.cancel()
        stopGeneratedAudioPlayback()
        val app = getApplication<Application>()
        audioGenJob = viewModelScope.launch(vmExceptionHandler) {
            runCatching {
                synthesizeFullVoiceAudioBlocking(textOverride = textOverride)
            }.onSuccess { readyState ->
                _audioOutputState.value = readyState
                _timelineEditorState.update {
                    it.copy(
                        voiceOverWavPath = readyState.wavFilePath,
                        exportedFilePath = null,
                    )
                }
            }.onFailure { e ->
                if (e is kotlinx.coroutines.CancellationException) throw e
                Log.e(TAG, "Audio synthesis failed", e)
                _audioOutputState.value = AudioOutputUiState.Error(
                    e.message ?: app.getString(R.string.tts_unavailable)
                )
            }
        }
    }

    private suspend fun synthesizeFullVoiceAudioBlocking(
        textOverride: String? = null,
        onSegmentProgress: ((Int, Int, Float) -> Unit)? = null,
    ): AudioOutputUiState.Ready {
        val app = getApplication<Application>()
        val rawParagraphs = if (!textOverride.isNullOrBlank()) {
            val trimmed = textOverride.trim()
            val byDouble = trimmed.split(Regex("""\n\s*\n+""")).map { it.trim() }.filter { it.isNotEmpty() }
            if (byDouble.size > 1) {
                byDouble
            } else {
                val bySingle = trimmed.split(Regex("""\n+""")).map { it.trim() }.filter { it.isNotEmpty() }
                if (bySingle.size > 1) bySingle else EdgeFreeTtsClient.splitTextForFreeTts(trimmed, maxChars = 360)
            }
        } else {
            resolvePlayableParagraphs()
        }

        val varietyCast = _voiceVarietyCastEnabled.value
        val chunks = com.example.data.VoiceCastPlanner.splitIntoCastBeats(
            paragraphs = rawParagraphs,
            varietyCastEnabled = varietyCast,
            maxChars = 360,
        )
        require(chunks.isNotEmpty()) { app.getString(R.string.err_no_text_input) }

        val baseConfigSnapshot = neuralVoiceStore.state.value
        val baseProfileSnapshot = _selectedVoice.value
        val castAssignments = com.example.data.VoiceCastPlanner.planParagraphCast(
            paragraphs = chunks,
            baseConfig = baseConfigSnapshot,
            baseProfile = baseProfileSnapshot,
            varietyCastEnabled = varietyCast,
        )

        _audioOutputState.value = AudioOutputUiState.Generating(
            stepLabel = "${app.getString(R.string.audio_gen_generating)} (0/${castAssignments.size})",
            progress = 0.05f,
        )
        onSegmentProgress?.invoke(0, castAssignments.size, 0.05f)

        val outDir = File(app.cacheDir, "audio_output").apply { mkdirs() }
        val rate = _ttsSpeechRate.value
        val pitch = _ttsPitch.value
        val hybridSpeaker = activeTtsSpeaker as? NeuralHybridTtsSpeaker
        val allowParallel = baseConfigSnapshot.engine != NeuralVoiceEngineType.DEVICE_TTS &&
            baseConfigSnapshot.engine != NeuralVoiceEngineType.NARA_MINI &&
            castAssignments.size > 1

        val segWavFiles = arrayOfNulls<File>(castAssignments.size)
        val segMp3Files = arrayOfNulls<File>(castAssignments.size)
        val completedCount = AtomicInteger(0)
        val synthSemaphore = Semaphore(if (allowParallel) 2 else 1)
        val batchStamp = System.nanoTime()

        try {
            coroutineScope {
                castAssignments.mapIndexed { idx, assignment ->
                    async {
                        synthSemaphore.withPermit {
                            val segWavFile = File(outDir, "tts_seg_${idx}_$batchStamp.wav")
                            val segMp3File = File(outDir, "tts_seg_${idx}_$batchStamp.mp3")
                            var segSucceeded = false
                            try {
                                var synthesized = com.example.data.SynthesizedAudioFiles(null, null)
                                var lastSegErr: Throwable? = null
                                for (attempt in 1..2) {
                                    if (attempt > 1) delay(180L)
                                    val attemptRes = runCatching {
                                        withContext(Dispatchers.IO) {
                                            if (hybridSpeaker != null) {
                                                hybridSpeaker.synthesizeCueToMp3AndWav(
                                                    text = assignment.text,
                                                    utteranceId = "synth_audio_out_${idx}_$attempt",
                                                    outWavFile = segWavFile,
                                                    outMp3File = segMp3File,
                                                    profile = assignment.profile,
                                                    speechRateMultiplier = rate,
                                                    pitchMultiplier = pitch,
                                                    configOverride = assignment.config,
                                                    devicePitchMultiplier = assignment.devicePitchMultiplier,
                                                    deviceRateMultiplier = assignment.deviceRateMultiplier,
                                                )
                                            } else {
                                                val wav = activeTtsSpeaker.synthesizeCueToWavTuned(
                                                    text = assignment.text,
                                                    utteranceId = "synth_audio_out_${idx}_$attempt",
                                                    outFile = segWavFile,
                                                    profile = assignment.profile,
                                                    speechRateMultiplier = rate,
                                                    pitchMultiplier = pitch,
                                                )
                                                com.example.data.SynthesizedAudioFiles(wavFile = wav, mp3File = null)
                                            }
                                        }
                                    }
                                    val res = attemptRes.getOrNull()
                                    val candidateWav = res?.wavFile
                                    if (candidateWav != null && candidateWav.exists() && candidateWav.length() > 44L) {
                                        val hasAudio = withContext(Dispatchers.IO) {
                                            runCatching { NeuralVoiceEngine.hasAudiblePcmSignal(candidateWav) }.getOrDefault(false)
                                        }
                                        if (hasAudio || !assignment.text.any { it.isLetterOrDigit() }) {
                                            synthesized = res
                                            break
                                        } else {
                                            lastSegErr = IllegalStateException("Synthesized silence on segment ${idx + 1}/${castAssignments.size}")
                                        }
                                    } else {
                                        lastSegErr = attemptRes.exceptionOrNull()
                                    }
                                }

                                val wavFile = synthesized.wavFile?.takeIf { it.exists() && it.length() > 44L }
                                    ?: throw (lastSegErr ?: IllegalStateException("Audio synthesis dropped segment ${idx + 1}/${castAssignments.size}"))

                                val dollarCfg = _dollarSafeConfig.value
                                val beepApplied = if (dollarCfg.enabled && dollarCfg.censorAudioBeep) {
                                    withContext(Dispatchers.IO) {
                                        DollarSafeCensorEngine.applyBeepCensorToWavFileIfNeeded(
                                            wavFile = wavFile,
                                            text = assignment.text,
                                        )
                                    }
                                } else {
                                    false
                                }

                                segWavFiles[idx] = wavFile
                                segMp3Files[idx] = if (beepApplied) {
                                    null
                                } else {
                                    synthesized.mp3File?.takeIf {
                                        !varietyCast && it.exists() && it.length() > 128L
                                    }
                                }
                                segSucceeded = true
                            } finally {
                                if (!segSucceeded) {
                                    runCatching { segWavFile.delete() }
                                    runCatching { segMp3File.delete() }
                                }
                            }

                            val doneNow = completedCount.incrementAndGet()
                            val segProg = (doneNow.toFloat() / castAssignments.size.toFloat()).coerceIn(0.08f, 0.96f)
                            _audioOutputState.value = AudioOutputUiState.Generating(
                                stepLabel = "${app.getString(R.string.audio_gen_generating)} ($doneNow/${castAssignments.size})",
                                progress = segProg,
                            )
                            onSegmentProgress?.invoke(doneNow, castAssignments.size, segProg)
                        }
                    }
                }.awaitAll()
            }

            val validWavFiles = segWavFiles.mapIndexed { idx, file ->
                file?.takeIf { it.exists() && it.length() > 44L }
                    ?: error("Missing synthesized audio segment ${idx + 1}/${castAssignments.size}")
            }

            val stamp = System.currentTimeMillis()
            val outWav = File(outDir, "mini_recap_audio_$stamp.wav")
            val concatResult = withContext(Dispatchers.IO) {
                PcmWavUtils.concatenateMonoWavFiles(
                    wavFiles = validWavFiles,
                    pauseMs = 200,
                    targetSampleRate = null,
                    outWavFile = outWav,
                )
            }
            val finalSampleRate = concatResult.sampleRate
            val totalSamples = concatResult.totalSamples
            if (totalSamples <= 0L || !outWav.exists() || outWav.length() <= 44L) {
                runCatching { outWav.delete() }
                error(app.getString(R.string.tts_not_ready))
            }

            val mp3Inputs = if (!varietyCast && segMp3Files.all { it != null && it.exists() && it.length() > 128L }) {
                segMp3Files.filterNotNull()
            } else {
                emptyList()
            }
            val outMp3 = if (mp3Inputs.isNotEmpty()) {
                val targetMp3 = File(outDir, "mini_recap_audio_$stamp.mp3")
                withContext(Dispatchers.IO) {
                    runCatching {
                        concatenateMp3FilesStreaming(mp3Inputs, targetMp3)
                    }.onFailure {
                        runCatching { targetMp3.delete() }
                    }
                }
                targetMp3.takeIf { it.exists() && it.length() > 128L }
            } else {
                null
            }

            val durationMs = (totalSamples * 1000L) / finalSampleRate.coerceAtLeast(1)
            val labelSuffix = if (varietyCast) " • Multi-Voice Cast" else ""
            val readyState = AudioOutputUiState.Ready(
                wavFilePath = outWav.absolutePath,
                mp3FilePath = outMp3?.absolutePath,
                durationMs = durationMs,
                voiceName = "${baseConfigSnapshot.activeVoiceLabel(baseProfileSnapshot)}$labelSuffix",
                sampleRate = finalSampleRate,
                segmentCount = castAssignments.size,
            )
            _audioOutputState.value = readyState
            _timelineEditorState.update {
                it.copy(
                    voiceOverWavPath = readyState.wavFilePath,
                    exportedFilePath = null,
                )
            }
            return readyState
        } finally {
            segWavFiles.forEach { file -> runCatching { file?.delete() } }
            segMp3Files.forEach { file -> runCatching { file?.delete() } }
        }
    }

    private fun computeId3v2HeaderLength(header10: ByteArray): Int {
        if (header10.size >= 10 &&
            header10[0] == 'I'.code.toByte() &&
            header10[1] == 'D'.code.toByte() &&
            header10[2] == '3'.code.toByte()
        ) {
            val tagSize = ((header10[6].toInt() and 0x7F) shl 21) or
                ((header10[7].toInt() and 0x7F) shl 14) or
                ((header10[8].toInt() and 0x7F) shl 7) or
                (header10[9].toInt() and 0x7F)
            return 10 + tagSize
        }
        return 0
    }

    private fun concatenateMp3FilesStreaming(mp3Files: List<File>, outMp3File: File) {
        if (mp3Files.isEmpty()) return
        outMp3File.parentFile?.mkdirs()
        val buffer = ByteArray(32 * 1024)
        var wroteAny = false
        java.io.BufferedOutputStream(java.io.FileOutputStream(outMp3File), 32 * 1024).use { out ->
            mp3Files.forEachIndexed { idx, file ->
                val fileLen = file.length()
                if (fileLen <= 0L) return@forEachIndexed
                java.io.BufferedInputStream(java.io.FileInputStream(file), 32 * 1024).use { input ->
                    if (idx > 0 && wroteAny && fileLen > 10L) {
                        val hdr = ByteArray(10)
                        val hdrRead = input.read(hdr)
                        val id3Len = if (hdrRead == 10) computeId3v2HeaderLength(hdr) else 0
                        if (id3Len > 10 && id3Len.toLong() < fileLen) {
                            var remainingToSkip = (id3Len - 10).toLong()
                            while (remainingToSkip > 0L) {
                                val skipped = input.skip(remainingToSkip)
                                if (skipped > 0L) {
                                    remainingToSkip -= skipped
                                } else {
                                    if (input.read() < 0) break
                                    remainingToSkip--
                                }
                            }
                        } else if (hdrRead > 0) {
                            out.write(hdr, 0, hdrRead)
                            wroteAny = true
                        }
                    }
                    while (true) {
                        val n = input.read(buffer)
                        if (n <= 0) break
                        out.write(buffer, 0, n)
                        wroteAny = true
                    }
                }
            }
            out.flush()
        }
    }

    fun togglePlayGeneratedAudio() {
        val ready = _audioOutputState.value as? AudioOutputUiState.Ready ?: return
        val alreadyActive = synchronized(generatedAudioLock) {
            _isGeneratedAudioPlaying.value || generatedAudioPlayer != null
        }
        if (alreadyActive) {
            stopGeneratedAudioPlayback()
            return
        }
        activeTtsSpeaker.stop()
        val myGen = synchronized(generatedAudioLock) {
            generatedAudioGen.incrementAndGet()
        }
        val app = getApplication<Application>()

        viewModelScope.launch(vmExceptionHandler) {
            val playablePath = withContext(Dispatchers.IO) {
                val wavCandidate = ready.wavFilePath.takeIf { path ->
                    val f = File(path)
                    f.exists() && f.length() > 44L &&
                        runCatching { NeuralVoiceEngine.hasAudiblePcmSignal(f) }.getOrDefault(false)
                }
                wavCandidate ?: ready.mp3FilePath?.takeIf { path ->
                    val f = File(path)
                    f.exists() && f.length() > 128L
                }
            }
            if (generatedAudioGen.get() != myGen) return@launch
            if (playablePath == null) {
                _snackbarEvents.tryEmit(app.getString(R.string.tts_unavailable))
                return@launch
            }

            requestGeneratedAudioFocus()
            val player = MediaPlayer()
            val registered = synchronized(generatedAudioLock) {
                if (generatedAudioGen.get() != myGen) {
                    false
                } else {
                    generatedAudioPrepared = false
                    generatedAudioPlayer = player
                    true
                }
            }
            if (!registered) {
                runCatching { player.release() }
                return@launch
            }
            runCatching {
                player.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                player.setVolume(1.0f, 1.0f)
                player.setDataSource(playablePath)
                player.setOnPreparedListener { preparedMp ->
                    val shouldStart = synchronized(generatedAudioLock) {
                        if (generatedAudioGen.get() != myGen || generatedAudioPlayer !== preparedMp) {
                            false
                        } else {
                            generatedAudioPrepared = true
                            true
                        }
                    }
                    if (!shouldStart) {
                        runCatching { preparedMp.release() }
                        return@setOnPreparedListener
                    }
                    runCatching {
                        preparedMp.start()
                        _isGeneratedAudioPlaying.value = true
                    }.onFailure { err ->
                        Log.w(TAG, "Generated audio start failed", err)
                        stopGeneratedAudioPlayback()
                        _snackbarEvents.tryEmit(err.message ?: app.getString(R.string.tts_unavailable))
                    }
                }
                player.setOnCompletionListener {
                    if (generatedAudioGen.get() == myGen) {
                        stopGeneratedAudioPlayback()
                    }
                }
                player.setOnErrorListener { _, what, extra ->
                    Log.w(TAG, "Generated audio MediaPlayer error what=$what extra=$extra")
                    if (generatedAudioGen.get() == myGen) {
                        stopGeneratedAudioPlayback()
                        _snackbarEvents.tryEmit(app.getString(R.string.tts_unavailable))
                    }
                    true
                }
                player.prepareAsync()
            }.onFailure { e ->
                Log.w(TAG, "Generated audio playback setup failed", e)
                if (generatedAudioGen.get() == myGen) {
                    stopGeneratedAudioPlayback()
                    _snackbarEvents.tryEmit(e.message ?: app.getString(R.string.tts_unavailable))
                } else {
                    runCatching { player.release() }
                }
            }
        }
    }

    private fun requestGeneratedAudioFocus() {
        val am = getApplication<Application>().getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setOnAudioFocusChangeListener { }
                    .build()
                generatedAudioFocusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    null,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK,
                )
            }
        }
    }

    private fun abandonGeneratedAudioFocus() {
        val am = getApplication<Application>().getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                generatedAudioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                generatedAudioFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        }
    }

    private fun stopGeneratedAudioPlayback() {
        val (oldPlayer, wasPrepared) = synchronized(generatedAudioLock) {
            generatedAudioGen.incrementAndGet()
            val mp = generatedAudioPlayer
            val prep = generatedAudioPrepared
            generatedAudioPlayer = null
            generatedAudioPrepared = false
            _isGeneratedAudioPlaying.value = false
            mp to prep
        }
        if (oldPlayer != null) {
            if (wasPrepared) {
                runCatching {
                    if (oldPlayer.isPlaying) oldPlayer.stop()
                }
            }
            runCatching { oldPlayer.reset() }
            runCatching { oldPlayer.release() }
        }
        abandonGeneratedAudioFocus()
    }

    fun saveGeneratedAudioWavToUri(targetUri: Uri) {
        val ready = _audioOutputState.value as? AudioOutputUiState.Ready ?: return
        val app = getApplication<Application>()
        viewModelScope.launch(vmExceptionHandler) {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    val src = File(ready.wavFilePath)
                    require(src.exists() && src.length() > 44L)
                    app.contentResolver.openOutputStream(targetUri)?.use { out ->
                        src.inputStream().buffered(64 * 1024).use { input ->
                            input.copyTo(out, 64 * 1024)
                        }
                        out.flush()
                    } ?: error("OutputStream was null")
                }.isSuccess
            }
            _snackbarEvents.tryEmit(
                app.getString(if (saved) R.string.msg_audio_wav_saved else R.string.msg_audio_wav_save_failed)
            )
        }
    }

    fun saveGeneratedAudioMp3ToUri(targetUri: Uri) {
        val ready = _audioOutputState.value as? AudioOutputUiState.Ready ?: return
        val mp3Path = ready.mp3FilePath ?: return
        val app = getApplication<Application>()
        viewModelScope.launch(vmExceptionHandler) {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    val src = File(mp3Path)
                    require(src.exists() && src.length() > 128L)
                    app.contentResolver.openOutputStream(targetUri)?.use { out ->
                        src.inputStream().buffered(64 * 1024).use { input ->
                            input.copyTo(out, 64 * 1024)
                        }
                        out.flush()
                    } ?: error("OutputStream was null")
                }.isSuccess
            }
            _snackbarEvents.tryEmit(
                app.getString(if (saved) R.string.msg_audio_mp3_saved else R.string.msg_audio_mp3_save_failed)
            )
        }
    }

    // -------------------------------------------------------------------------
    // AI Text Output / Generation (Gemini 7-Key Round-Robin & Auto-Failover)
    // -------------------------------------------------------------------------

    private suspend fun executeTextWithGeminiPool(
        userPrompt: String,
        style: GeminiTextGenerationStyle,
        contextText: String?,
        rawMode: Boolean,
    ): Pair<String, String> {
        val app = getApplication<Application>()
        if (!hasAnyAiBackend()) {
            error(app.getString(R.string.err_gemini_key_required))
        }
        val geminiModelName = if (hasUserGeminiKeys()) {
            apiKeyState.value.geminiModel.displayName
        } else {
            "Built-in Gemini AI (No Key)"
        }
        val generated = if (rawMode) {
            geminiRepository.generateRawText(userPrompt)
        } else {
            geminiRepository.generateTextOutput(
                userPrompt = userPrompt,
                style = style,
                contextText = contextText,
            )
        }
        return generated to geminiModelName
    }

    fun updateGeminiPrompt(prompt: String) {
        _geminiPrompt.value = prompt
    }

    fun selectGeminiStyle(style: GeminiTextGenerationStyle) {
        _geminiStyle.value = style
    }

    fun toggleGeminiIncludeContext(include: Boolean) {
        _geminiIncludeContext.value = include
    }

    fun generateTextWithGemini() {
        if (_geminiTextState.value is GeminiTextUiState.Generating) return
        val app = getApplication<Application>()
        if (!hasAnyAiBackend()) {
            val msg = app.getString(R.string.err_gemini_key_required)
            _geminiTextState.value = GeminiTextUiState.Error(msg)
            _snackbarEvents.tryEmit(msg)
            return
        }

        val prompt = _geminiPrompt.value.trim()
        val contextSource = if (_geminiIncludeContext.value) {
            (_uiState.value as? RecapUiState.Success)?.result?.fullScript
                ?: _segmentSourceDraft.value.takeIf { it.isNotBlank() }
                ?: _textInput.value.takeIf { it.isNotBlank() }
        } else {
            null
        }

        if (prompt.isEmpty() && contextSource.isNullOrBlank()) {
            _geminiTextState.value = GeminiTextUiState.Error(app.getString(R.string.err_no_text_input))
            return
        }

        val style = _geminiStyle.value

        viewModelScope.launch(vmExceptionHandler) {
            _geminiTextState.value = GeminiTextUiState.Generating(style.label)
            runCatching {
                executeTextWithGeminiPool(
                    userPrompt = prompt,
                    style = style,
                    contextText = contextSource,
                    rawMode = false,
                )
            }.onSuccess { (generated, usedModelName) ->
                _geminiTextState.value = GeminiTextUiState.Ready(
                    text = generated,
                    modelName = usedModelName,
                    style = style,
                    promptUsed = prompt.ifBlank { style.label },
                )
            }.onFailure { e ->
                Log.e(TAG, "AI text generation failed", e)
                val msg = if (GeminiRecapAiRepository.isGeoLocationBlockedError(e)) {
                    app.getString(R.string.err_gemini_geo_blocked)
                } else {
                    e.message ?: app.getString(R.string.err_processing_failed)
                }
                _geminiTextState.value = GeminiTextUiState.Error(msg)
            }
        }
    }

    fun applyGeminiTextToSegments() {
        val ready = _geminiTextState.value as? GeminiTextUiState.Ready ?: return
        splitContentIntoSegments(ready.text)
    }

    fun speakGeminiText() {
        if (ttsState.value.isSpeaking || ttsState.value.isLoading) {
            activeTtsSpeaker.stop()
            return
        }
        val ready = _geminiTextState.value as? GeminiTextUiState.Ready ?: return
        val paragraphs = ready.text.split(Regex("""\n\s*\n+"""))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOfNotNull(ready.text.trim().takeIf { it.isNotEmpty() }) }
        if (paragraphs.isEmpty()) return
        val cfg = neuralVoiceStore.state.value
        val hasNonEdgeReady = cfg.engine != NeuralVoiceEngineType.EDGE_TTS &&
            cfg.engine != NeuralVoiceEngineType.DEVICE_TTS &&
            cfg.isEngineReady(cfg.engine)
        if (hasNonEdgeReady) {
            speakParagraphListWithCast(paragraphs)
            return
        }
        val isFreeClone = cfg.edgeVoiceName.contains("#freeclone_", ignoreCase = true)
        val matchingEdgeVoice = when {
            cfg.engine == NeuralVoiceEngineType.EDGE_TTS && isFreeClone ->
                cfg.edgeVoiceName.trim()
            cfg.engine == NeuralVoiceEngineType.EDGE_TTS &&
                EdgeFreeTtsClient.isLikelyFemaleVoiceName(cfg.edgeVoiceName) == (_selectedVoice.value == BurmeseVoiceProfile.NILA) ->
                cfg.edgeVoiceName.trim().ifEmpty { currentCanonicalEdgeVoiceId() }
            else -> currentCanonicalEdgeVoiceId()
        }
        if (cfg.engine != NeuralVoiceEngineType.EDGE_TTS) {
            neuralVoiceStore.selectEngine(NeuralVoiceEngineType.EDGE_TTS)
            neuralVoiceStore.selectEdgeVoice(matchingEdgeVoice)
        }
        speakStrictEdgeParagraphs(paragraphs, matchingEdgeVoice)
    }

    // -------------------------------------------------------------------------
    // Feature #12: YouTube Dollar-Safe Censorship Engine (Beep + *** + Blood Filter)
    // -------------------------------------------------------------------------

    fun toggleDollarSafeEnabled(enabled: Boolean) {
        _dollarSafeConfig.update { it.copy(enabled = enabled) }
        invalidateVoiceOutputs()
        if (enabled) scanScriptForDollarSafe()
    }

    fun toggleDollarSafeBeep(enabled: Boolean) {
        _dollarSafeConfig.update { it.copy(enabled = true, censorAudioBeep = enabled) }
        invalidateVoiceOutputs()
    }

    fun toggleDollarSafeSubtitleMask(enabled: Boolean) {
        _dollarSafeConfig.update { it.copy(enabled = true, censorSubtitles = enabled) }
    }

    fun toggleDollarSafeBloodFilter(enabled: Boolean) {
        _dollarSafeConfig.update { it.copy(bloodFilterEnabled = enabled) }
        updateCopyrightShield { it.copy(bloodFilterEnabled = enabled) }
    }

    fun updateDollarSafeBloodStrength(strength: Float) {
        val clamped = strength.coerceIn(0.20f, 1.00f)
        _dollarSafeConfig.update { it.copy(bloodFilterEnabled = true, bloodFilterStrength = clamped) }
        updateCopyrightShield { it.copy(bloodFilterEnabled = true, bloodFilterStrength = clamped) }
    }

    fun scanScriptForDollarSafe() {
        val result = (_uiState.value as? RecapUiState.Success)?.result ?: return
        val report = DollarSafeCensorEngine.scanScriptAndCues(
            script = result.fullScript,
            cues = result.srtCues,
        )
        _dollarSafeReport.value = report
    }

    fun applyDollarSafeToScript() {
        val base = _rawSuccessResult ?: return
        val app = getApplication<Application>()
        val safeParagraphs = base.paragraphs.map { DollarSafeCensorEngine.maskSensitiveText(it) }
        val safeCues = base.srtCues.map { it.copy(text = DollarSafeCensorEngine.maskSensitiveText(it.text)) }
        val updated = base.copy(
            paragraphs = safeParagraphs,
            srtCues = safeCues,
            srtContent = SrtFormatter.renderSrt(safeCues),
        )
        _dollarSafeConfig.update { it.copy(enabled = true, censorSubtitles = true) }
        applyInlineResultEdit(updated, stopActiveTts = true)
        _snackbarEvents.tryEmit(app.getString(R.string.dollar_safe_clean_badge))
    }

    // -------------------------------------------------------------------------
    // Features #1 & #6: AI Vocal Remover + SFX Stem Preview + 2.5D Parallax & 60fps
    // -------------------------------------------------------------------------

    fun toggleVocalRemover(enabled: Boolean) {
        _syncConfig.update { it.copy(vocalRemoverEnabled = enabled) }
        if (_muxExportState.value is MuxExportState.Ready) {
            _muxExportState.value = MuxExportState.Idle
        }
    }

    fun updateVocalRemoverStrength(strength: Float) {
        val clamped = strength.coerceIn(0.30f, 1.00f)
        _syncConfig.update { it.copy(vocalRemoverEnabled = true, vocalRemoverStrength = clamped) }
        if (_muxExportState.value is MuxExportState.Ready) {
            _muxExportState.value = MuxExportState.Idle
        }
    }

    fun togglePreviewMovieSfxStem() {
        if (_isPlayingSfxPreview.value) {
            stopSfxStemPreview()
            return
        }
        val app = getApplication<Application>()
        val sourceVideo = _selectedVideo.value
        if (sourceVideo == null) {
            _snackbarEvents.tryEmit(app.getString(R.string.vocal_remover_no_video_msg))
            return
        }
        if (_isExtractingSfxPreview.value) return

        stopGeneratedAudioPlayback()
        stopDubbedAudioPlayback()
        activeTtsSpeaker.stop()
        stopSfxStemPreview()

        val strength = _syncConfig.value.vocalRemoverStrength.coerceIn(0.30f, 1.00f)
        sfxPreviewJob = viewModelScope.launch(vmExceptionHandler) {
            _isExtractingSfxPreview.value = true
            try {
                val wavFile = withContext(Dispatchers.IO) {
                    val sampleRate = 24_000
                    val sfxMono = AndroidAudioCodecHelper.extractAndDecodeAudioToMono(
                        context = app,
                        sourceUri = sourceVideo.uri,
                        targetSampleRate = sampleRate,
                        maxDurationMs = 12_000L,
                        vocalRemoverEnabled = true,
                        vocalRemoverStrength = strength,
                    ) ?: return@withContext null
                    if (sfxMono.isEmpty()) return@withContext null
                    val leBytes = ByteArray(sfxMono.size * 2)
                    for (i in sfxMono.indices) {
                        val s = sfxMono[i].toInt()
                        leBytes[i * 2] = (s and 0xFF).toByte()
                        leBytes[i * 2 + 1] = ((s ushr 8) and 0xFF).toByte()
                    }
                    val wavBytes = NeuralVoiceEngine.wrapRawPcmAsWavBytes(leBytes, sampleRate)
                    File(app.cacheDir, "sfx_preview_${System.currentTimeMillis()}.wav").apply {
                        writeBytes(wavBytes)
                    }
                }
                if (wavFile == null || !wavFile.exists() || wavFile.length() <= 44L) {
                    _snackbarEvents.tryEmit(app.getString(R.string.vocal_remover_no_audio_msg))
                    return@launch
                }
                sfxPreviewWavFile = wavFile
                requestGeneratedAudioFocus()
                val mp = MediaPlayer()
                sfxPreviewPlayer = mp
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                        .build()
                )
                mp.setDataSource(wavFile.absolutePath)
                mp.setOnPreparedListener { prepared ->
                    runCatching {
                        prepared.start()
                        _isPlayingSfxPreview.value = true
                    }.onFailure { stopSfxStemPreview() }
                }
                mp.setOnCompletionListener { stopSfxStemPreview() }
                mp.setOnErrorListener { _, _, _ ->
                    stopSfxStemPreview()
                    true
                }
                mp.prepareAsync()
            } finally {
                _isExtractingSfxPreview.value = false
            }
        }
    }

    private fun stopSfxStemPreview() {
        sfxPreviewJob?.cancel()
        sfxPreviewJob = null
        val old = sfxPreviewPlayer
        sfxPreviewPlayer = null
        if (old != null) {
            runCatching { if (old.isPlaying) old.stop() }
            runCatching { old.reset() }
            runCatching { old.release() }
        }
        runCatching { sfxPreviewWavFile?.delete() }
        sfxPreviewWavFile = null
        _isPlayingSfxPreview.value = false
        _isExtractingSfxPreview.value = false
    }

    fun toggleCinemaParallax(enabled: Boolean) {
        updateCopyrightShield { it.copy(cinemaParallaxEnabled = enabled) }
        if (_muxExportState.value is MuxExportState.Ready) {
            _muxExportState.value = MuxExportState.Idle
        }
    }

    fun updateCinemaParallaxStrength(strength: Float) {
        val clamped = strength.coerceIn(0.20f, 1.00f)
        updateCopyrightShield {
            it.copy(cinemaParallaxEnabled = true, cinemaParallaxStrength = clamped)
        }
        if (_muxExportState.value is MuxExportState.Ready) {
            _muxExportState.value = MuxExportState.Idle
        }
    }

    fun toggleSmooth60Fps(enabled: Boolean) {
        updateCopyrightShield { it.copy(smooth60FpsEnabled = enabled) }
        if (_muxExportState.value is MuxExportState.Ready) {
            _muxExportState.value = MuxExportState.Idle
        }
    }

    fun toggleAiSuperRes(enabled: Boolean) {
        updateCopyrightShield { it.copy(aiSuperResEnabled = enabled) }
        if (_muxExportState.value is MuxExportState.Ready) {
            _muxExportState.value = MuxExportState.Idle
        }
    }

    fun updateSuperResStrength(strength: Float) {
        val clamped = strength.coerceIn(0.20f, 1.00f)
        updateCopyrightShield {
            it.copy(aiSuperResEnabled = true, superResStrength = clamped)
        }
        if (_muxExportState.value is MuxExportState.Ready) {
            _muxExportState.value = MuxExportState.Idle
        }
    }

    fun updateDeblockDenoiseStrength(strength: Float) {
        val clamped = strength.coerceIn(0.00f, 1.00f)
        updateCopyrightShield {
            it.copy(aiSuperResEnabled = true, deblockDenoiseStrength = clamped)
        }
        if (_muxExportState.value is MuxExportState.Ready) {
            _muxExportState.value = MuxExportState.Idle
        }
    }

    fun selectVideoUpscaleTarget(target: VideoUpscaleTarget) {
        updateCopyrightShield {
            it.copy(aiSuperResEnabled = true, upscaleTarget = target)
        }
        if (_muxExportState.value is MuxExportState.Ready) {
            _muxExportState.value = MuxExportState.Idle
        }
    }

    // -------------------------------------------------------------------------
    // Feature #8 & #15: Global 5-Language Cultural Slang Studio
    // -------------------------------------------------------------------------

    fun toggleDubbingLanguage(language: DubbingLanguage) {
        _selectedDubLanguages.update { current ->
            if (language in current && current.size > 1) {
                current - language
            } else {
                current + language
            }
        }
    }

    fun toggleDubbingCulturalSlang(enabled: Boolean) {
        _useDubCulturalSlang.value = enabled
    }

    fun generateMultiLanguageDubs() {
        val result = (_uiState.value as? RecapUiState.Success)?.result ?: return
        val langs = _selectedDubLanguages.value.ifEmpty { setOf(DubbingLanguage.BURMESE) }
        val needsRemoteTranslation = langs.any { it != DubbingLanguage.BURMESE }
        val app = getApplication<Application>()
        if (needsRemoteTranslation && !hasAnyAiBackend()) {
            _snackbarEvents.tryEmit(app.getString(R.string.err_gemini_key_required))
            return
        }
        if (_multiLangDubbingState.value is MultiLangDubbingUiState.Generating) return

        dubbingJob?.cancel()
        stopDubbedAudioPlayback()
        val voiceCfgSnapshot = neuralVoiceStore.state.value
        val profileSnapshot = _selectedVoice.value
        val rateSnapshot = _ttsSpeechRate.value
        val pitchSnapshot = _ttsPitch.value
        val dollarCfgSnapshot = _dollarSafeConfig.value
        val culturalSlangSnapshot = _useDubCulturalSlang.value

        dubbingJob = viewModelScope.launch(vmExceptionHandler) {
            runCatching {
                val outDir = File(app.cacheDir, "multi_dubs").apply { mkdirs() }
                val outputs = linkedMapOf<DubbingLanguage, DubbedLanguageOutput>()
                val ordered = DubbingLanguage.entries.filter { it in langs }
                ordered.forEachIndexed { langIdx, lang ->
                    val baseFrac = langIdx.toFloat() / ordered.size.coerceAtLeast(1)
                    _multiLangDubbingState.value = MultiLangDubbingUiState.Generating(
                        currentLanguage = lang,
                        progress = baseFrac.coerceIn(0.05f, 0.95f),
                        detail = lang.displayLabel,
                    )
                    val dubOut = MultiLangDubbingEngine.generateLanguageDubBlocking(
                        language = lang,
                        sourceScript = result.fullScript,
                        sourceCues = result.srtCues,
                        workDir = outDir,
                        neuralVoiceEngine = neuralVoiceEngine,
                        voiceConfig = voiceCfgSnapshot,
                        voiceProfile = profileSnapshot,
                        speechRate = rateSnapshot,
                        pitch = pitchSnapshot,
                        dollarSafeConfig = dollarCfgSnapshot,
                        useCulturalSlang = culturalSlangSnapshot,
                        translator = { prompt ->
                            executeTextWithGeminiPool(
                                userPrompt = prompt,
                                style = GeminiTextGenerationStyle.RECAP_SCRIPT,
                                contextText = null,
                                rawMode = true,
                            ).first
                        },
                        onSegmentProgress = { doneSeg, totalSeg ->
                            val langSpan = 1f / ordered.size.coerceAtLeast(1)
                            val overall = baseFrac + langSpan * (doneSeg.toFloat() / totalSeg.coerceAtLeast(1))
                            _multiLangDubbingState.value = MultiLangDubbingUiState.Generating(
                                currentLanguage = lang,
                                progress = overall.coerceIn(0.05f, 0.98f),
                                detail = "$doneSeg/$totalSeg",
                            )
                        },
                    )
                    outputs[lang] = dubOut
                }
                outputs
            }.onSuccess { outputs ->
                _multiLangDubbingState.value = MultiLangDubbingUiState.Ready(outputs = outputs)
                _snackbarEvents.tryEmit("✓ ${outputs.keys.joinToString(" + ") { it.flagBadge }} Dubbing ပြီးဆုံးပါပြီ")
            }.onFailure { err ->
                if (err is CancellationException) throw err
                Log.e(TAG, "Multi-language dubbing failed", err)
                val msg = err.message ?: app.getString(R.string.err_processing_failed)
                _multiLangDubbingState.value = MultiLangDubbingUiState.Error(msg)
                _snackbarEvents.tryEmit(msg)
            }
        }
    }

    fun togglePlayDubbedAudio(language: DubbingLanguage) {
        val ready = _multiLangDubbingState.value as? MultiLangDubbingUiState.Ready ?: return
        if (ready.playingLanguage == language) {
            stopDubbedAudioPlayback()
            return
        }
        val output = ready.outputs[language] ?: return
        stopGeneratedAudioPlayback()
        activeTtsSpeaker.stop()
        stopDubbedAudioPlayback()

        val app = getApplication<Application>()
        val wavFile = File(output.wavFilePath)
        if (!wavFile.exists() || wavFile.length() <= 44L) {
            _snackbarEvents.tryEmit(app.getString(R.string.tts_unavailable))
            return
        }

        requestGeneratedAudioFocus()
        val mp = MediaPlayer()
        dubPlaybackPlayer = mp
        runCatching {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mp.setDataSource(wavFile.absolutePath)
            mp.setOnPreparedListener { prepared ->
                runCatching {
                    prepared.start()
                    _multiLangDubbingState.update { state ->
                        (state as? MultiLangDubbingUiState.Ready)?.copy(playingLanguage = language) ?: state
                    }
                }.onFailure { stopDubbedAudioPlayback() }
            }
            mp.setOnCompletionListener { stopDubbedAudioPlayback() }
            mp.setOnErrorListener { _, _, _ ->
                stopDubbedAudioPlayback()
                true
            }
            mp.prepareAsync()
        }.onFailure {
            stopDubbedAudioPlayback()
        }
    }

    private fun stopDubbedAudioPlayback() {
        val old = dubPlaybackPlayer
        dubPlaybackPlayer = null
        if (old != null) {
            runCatching { if (old.isPlaying) old.stop() }
            runCatching { old.reset() }
            runCatching { old.release() }
        }
        _multiLangDubbingState.update { state ->
            (state as? MultiLangDubbingUiState.Ready)?.copy(playingLanguage = null) ?: state
        }
    }

    fun saveDubbedAudioWavToUri(language: DubbingLanguage, targetUri: Uri) {
        val ready = _multiLangDubbingState.value as? MultiLangDubbingUiState.Ready ?: return
        val output = ready.outputs[language] ?: return
        val app = getApplication<Application>()
        viewModelScope.launch(vmExceptionHandler) {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val src = File(output.wavFilePath)
                    require(src.exists() && src.length() > 44L)
                    app.contentResolver.openOutputStream(targetUri)?.use { out ->
                        src.inputStream().buffered(64 * 1024).use { it.copyTo(out, 64 * 1024) }
                        out.flush()
                    } ?: error("OutputStream was null")
                }.isSuccess
            }
            _snackbarEvents.tryEmit(
                app.getString(if (ok) R.string.msg_audio_wav_saved else R.string.msg_audio_wav_save_failed)
            )
        }
    }

    fun saveDubbedSrtToUri(language: DubbingLanguage, targetUri: Uri) {
        val ready = _multiLangDubbingState.value as? MultiLangDubbingUiState.Ready ?: return
        val output = ready.outputs[language] ?: return
        val app = getApplication<Application>()
        viewModelScope.launch(vmExceptionHandler) {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.openOutputStream(targetUri)?.use { out ->
                        out.write(output.srtContent.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: error("OutputStream was null")
                }.isSuccess
            }
            _snackbarEvents.tryEmit(
                app.getString(if (ok) R.string.msg_srt_saved else R.string.msg_audio_wav_save_failed)
            )
        }
    }

    fun muxDubbedVideoMp4(language: DubbingLanguage) {
        val ready = _multiLangDubbingState.value as? MultiLangDubbingUiState.Ready ?: return
        val output = ready.outputs[language] ?: return
        val sourceVideo = _selectedVideo.value ?: return
        if (_muxExportState.value is MuxExportState.Preparing || _muxExportState.value is MuxExportState.Muxing) return
        val app = getApplication<Application>()
        val syncSnapshot = _syncConfig.value
        val resultDur = (_uiState.value as? RecapUiState.Success)?.result?.durationMs
            ?: sourceVideo.durationMs.coerceAtLeast(1_000L)

        ExportJobRegistry.startBackgroundExport(
            context = app,
            title = "Mini Recap • ${output.language.flagBadge} Dubbed MP4",
            initialDetail = "Muxing ${output.language.displayLabel} dubbing into MP4…",
            totalParts = 1,
            onCancelled = { _muxExportState.value = MuxExportState.Idle },
        ) { reporter ->
            _muxSaveState.value = DeviceSaveState.Idle
            _muxExportState.value = MuxExportState.Muxing("Muxing ${output.language.flagBadge} MP4…", 0.25f)
            try {
                val muxResult = videoAudioMuxer.muxVideoWithExternalVoiceWav(
                    sourceVideoUri = sourceVideo.uri,
                    voiceWavFile = File(output.wavFilePath),
                    cues = output.translatedCues,
                    videoDurationMs = resultDur,
                    config = syncSnapshot,
                    onProgress = { label, p ->
                        _muxExportState.value = MuxExportState.Muxing(label, p)
                        reporter.report(label, p)
                    },
                )
                _syncedVoiceWavPath.value = output.wavFilePath
                _muxExportState.value = MuxExportState.Ready(
                    outputFilePath = muxResult.mp4File.absolutePath,
                    syncedSrtContent = output.srtContent,
                    report = muxResult.report,
                    hasSubtitleTrackInMp4 = muxResult.hasSubtitleTrackInMp4,
                )
                val doneMsg = "✓ ${output.language.flagBadge} Dubbed MP4 ပြီးဆုံးပါပြီ"
                _snackbarEvents.tryEmit(doneMsg)
                doneMsg
            } catch (e: CancellationException) {
                _muxExportState.value = MuxExportState.Idle
                throw e
            } catch (e: Exception) {
                val msg = e.message ?: app.getString(R.string.err_processing_failed)
                _muxExportState.value = MuxExportState.Error(msg)
                _snackbarEvents.tryEmit(msg)
                throw e
            }
        }
    }

    // -------------------------------------------------------------------------
    // Auto Social Kit (Title, Hook, Thumbnail Text & Hashtags)
    // -------------------------------------------------------------------------

    fun selectSocialPlatform(platform: SocialPlatformPreset) {
        if (_selectedSocialPlatform.value == platform) return
        _selectedSocialPlatform.value = platform
        val currentResult = (_uiState.value as? RecapUiState.Success)?.result ?: return
        if (_socialKitState.value is SocialKitUiState.Ready && currentResult.isDemoOutput) {
            _socialKitState.value = SocialKitUiState.Ready(
                AutoSocialKitGenerator.buildDemoKit(currentResult, platform)
            )
        }
    }

    fun toggleGeminiQuotaSaver(enabled: Boolean) {
        apiKeyStore.setGeminiQuotaSaverEnabled(enabled)
    }

    fun saveCustomGeminiRelayUrl(rawUrl: String): Boolean {
        val cleaned = rawUrl.trim()
        val app = getApplication<Application>()
        if (cleaned.isEmpty()) {
            apiKeyStore.saveCustomGeminiRelayUrl("")
            _snackbarEvents.tryEmit(app.getString(R.string.msg_relay_url_cleared))
            return true
        }
        if (!GeminiRelayRouter.isValidRelayUrl(cleaned)) {
            _snackbarEvents.tryEmit(app.getString(R.string.msg_relay_url_invalid))
            return false
        }
        apiKeyStore.saveCustomGeminiRelayUrl(cleaned)
        _snackbarEvents.tryEmit(app.getString(R.string.msg_relay_url_saved))
        return true
    }

    fun toggleAutoRelayOnGeoBlock(enabled: Boolean) {
        apiKeyStore.setAutoRelayOnGeoBlock(enabled)
    }

    fun togglePreferRelayFirst(enabled: Boolean) {
        apiKeyStore.setPreferRelayFirst(enabled)
    }

    fun saveLocalLlmEndpointUrl(rawUrl: String): Boolean {
        val cleaned = rawUrl.trim()
        val app = getApplication<Application>()
        if (cleaned.isEmpty()) {
            apiKeyStore.saveLocalLlmEndpointUrl("")
            _snackbarEvents.tryEmit(app.getString(R.string.msg_local_llm_cleared))
            return true
        }
        if (GeminiRelayRouter.normalizeLocalLlmEndpoint(cleaned).isEmpty()) {
            _snackbarEvents.tryEmit(app.getString(R.string.msg_relay_url_invalid))
            return false
        }
        apiKeyStore.saveLocalLlmEndpointUrl(cleaned)
        _snackbarEvents.tryEmit(app.getString(R.string.msg_local_llm_saved))
        return true
    }

    fun refreshZeroKeyCheckpointAndSafety(videoOverride: SelectedVideoInfo? = _selectedVideo.value) {
        viewModelScope.launch(Dispatchers.IO + vmExceptionHandler) {
            try {
                val app = getApplication<Application>()
                val root = RecapCheckpointEngine.checkpointRootDir(app)
                val tool = _activeTool.value ?: DashboardTool.RECAP
                val lang = _targetLanguage.value
                val matching = if (videoOverride != null) {
                    val fp = RecapCheckpointEngine.computeFingerprint(
                        sourceIdentifier = videoOverride.uri.toString(),
                        durationMs = videoOverride.durationMs,
                        tool = tool,
                        language = lang,
                    )
                    RecapCheckpointEngine.loadLatestResumableCheckpoint(root, fp)
                } else {
                    RecapCheckpointEngine.findMostRecentResumableCheckpoint(root)
                }
                val safetyBadge = videoOverride?.let { video ->
                    DeviceResourceGuard.evaluateRenderSafety(app, video.durationMs).summaryLabel
                }
                val stageText = matching?.let { cp ->
                    val doneSegs = cp.validSegmentFilesMap().size
                    when (cp.stage) {
                        RecapCheckpointStage.RECAP_READY -> "Recap Ready (${cp.recapResult?.paragraphs?.size ?: 0} ပိုဒ်)"
                        RecapCheckpointStage.VOICE_READY -> "Recap + Voiceover Ready"
                        RecapCheckpointStage.SEGMENTS_PARTIAL -> "Render Chunks $doneSegs/${cp.totalSegments.coerceAtLeast(1)} Ready"
                        RecapCheckpointStage.COMPLETED -> null
                    }
                }
                _zeroKeyPipelineState.update {
                    it.copy(
                        resumableCheckpointLabel = matching?.sourceLabel,
                        resumableCheckpointStageLabel = stageText,
                        renderSafetyBadge = safetyBadge,
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w(TAG, "Failed refreshing checkpoint and safety state", t)
            }
        }
    }

    fun discardResumableCheckpoint() {
        viewModelScope.launch(Dispatchers.IO + vmExceptionHandler) {
            try {
                val app = getApplication<Application>()
                val root = RecapCheckpointEngine.checkpointRootDir(app)
                val video = _selectedVideo.value
                val matching = if (video != null) {
                    val fp = RecapCheckpointEngine.computeFingerprint(
                        sourceIdentifier = video.uri.toString(),
                        durationMs = video.durationMs,
                        tool = _activeTool.value ?: DashboardTool.RECAP,
                        language = _targetLanguage.value,
                    )
                    RecapCheckpointEngine.loadLatestResumableCheckpoint(root, fp)
                        ?: RecapCheckpointEngine.findMostRecentResumableCheckpoint(root)
                } else {
                    RecapCheckpointEngine.findMostRecentResumableCheckpoint(root)
                }
                if (matching != null) {
                    RecapCheckpointEngine.clearCheckpoint(root, matching.fingerprint)
                }
                _zeroKeyPipelineState.update {
                    it.copy(
                        resumableCheckpointLabel = null,
                        resumableCheckpointStageLabel = null,
                    )
                }
                _snackbarEvents.tryEmit(app.getString(R.string.checkpoint_discarded_msg))
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w(TAG, "Failed discarding checkpoint", t)
            }
        }
    }

    fun generateSocialKit(
        platformOverride: SocialPlatformPreset? = null,
        skipRemoteInQuotaSaver: Boolean = false,
    ) {
        if (_socialKitState.value is SocialKitUiState.Generating) return
        val result = (_uiState.value as? RecapUiState.Success)?.result ?: return
        val platform = platformOverride ?: _selectedSocialPlatform.value
        val app = getApplication<Application>()

        val hasGeminiAi = hasAnyAiBackend()
        val bypassRemote = skipRemoteInQuotaSaver && apiKeyState.value.geminiQuotaSaverEnabled
        if (!hasGeminiAi || bypassRemote) {
            _socialKitState.value = SocialKitUiState.Ready(
                AutoSocialKitGenerator.buildDemoKit(result, platform)
            )
            return
        }

        val prompt = AutoSocialKitGenerator.buildPrompt(
            sourceTitle = result.sourceTitle,
            scriptText = result.fullScript,
            platform = platform,
            targetLanguage = result.targetLanguage,
        )

        viewModelScope.launch(vmExceptionHandler) {
            _socialKitState.value = SocialKitUiState.Generating(platform.label)
            runCatching {
                val rawResponse = executeTextWithGeminiPool(
                    userPrompt = prompt,
                    style = GeminiTextGenerationStyle.RECAP_SCRIPT,
                    contextText = null,
                    rawMode = true,
                ).first
                AutoSocialKitGenerator.parseAiSocialKitResponse(
                    rawResponse = rawResponse,
                    fallbackTitle = result.sourceTitle,
                    platform = platform,
                    targetLanguage = result.targetLanguage,
                )
            }.onSuccess { kit ->
                _socialKitState.value = SocialKitUiState.Ready(kit)
                scheduleDraftAutoSave()
            }.onFailure { e ->
                Log.e(TAG, "Auto Social Kit generation failed", e)
                val msg = if (GeminiRecapAiRepository.isGeoLocationBlockedError(e)) {
                    app.getString(R.string.err_gemini_geo_blocked)
                } else {
                    e.message ?: app.getString(R.string.err_processing_failed)
                }
                _socialKitState.value = SocialKitUiState.Error(msg)
            }
        }
    }

    // -------------------------------------------------------------------------
    // Viral Recap Scriptwriter & Hook Reasoning AI
    // -------------------------------------------------------------------------

    fun selectViralNarrativeTone(tone: ScriptNarrativeTone) {
        _viralScriptConfig.update { it.copy(narrativeTone = tone) }
    }

    fun toggleViralHookBoost(enabled: Boolean) {
        _viralScriptConfig.update { it.copy(enableOpeningHookBoost = enabled) }
    }

    fun toggleViralOutroBoost(enabled: Boolean) {
        _viralScriptConfig.update { it.copy(includeCliffhangerOutro = enabled) }
    }

    fun updateCharacterBibleNotes(notes: String) {
        _viralScriptConfig.update { it.copy(characterBibleNotes = notes) }
    }

    // -------------------------------------------------------------------------
    // Ultra-Fast Video Recap Speed Pipeline Config
    // -------------------------------------------------------------------------

    fun selectSpeedPreset(preset: RecapSpeedPreset) {
        _turboConfig.update { it.copy(speedPreset = preset) }
    }

    fun toggleVadSilenceSkip(enabled: Boolean) {
        _turboConfig.update { it.copy(enableVadSilenceSkip = enabled) }
    }

    fun toggleFastKeyframeCut(enabled: Boolean) {
        _turboConfig.update { it.copy(enableFastKeyframeCut = enabled) }
        _episodeSplitterState.update { it.copy(enableFastKeyframeCut = enabled) }
    }

    fun toggleParallelNeuralTts(enabled: Boolean) {
        _turboConfig.update { it.copy(enableParallelNeuralTts = enabled) }
    }

    fun analyzeViralHooksAndScript(skipRemoteInQuotaSaver: Boolean = false) {
        if (_viralScriptState.value is ViralScriptUiState.Analyzing) return
        val base = _rawSuccessResult ?: (_uiState.value as? RecapUiState.Success)?.result ?: return
        val config = _viralScriptConfig.value

        val hasGeminiAi = hasAnyAiBackend()
        val bypassRemote = skipRemoteInQuotaSaver && apiKeyState.value.geminiQuotaSaverEnabled

        val offlineAnalysis = ViralHookScriptEngine.buildOfflineHookAnalysis(
            sourceTitle = base.sourceTitle,
            paragraphs = base.paragraphs,
            config = config,
            targetLanguage = base.targetLanguage,
        )

        if (!hasGeminiAi || bypassRemote) {
            _viralScriptState.value = ViralScriptUiState.Ready(offlineAnalysis)
            return
        }

        val prompt = ViralHookScriptEngine.buildHookReasoningPrompt(
            sourceTitle = base.sourceTitle,
            scriptText = base.fullScript,
            config = config,
            targetLanguage = base.targetLanguage,
        )

        viewModelScope.launch(vmExceptionHandler) {
            _viralScriptState.value = ViralScriptUiState.Analyzing(config.narrativeTone.shortLabel)
            runCatching {
                val rawResponse = executeTextWithGeminiPool(
                    userPrompt = prompt,
                    style = GeminiTextGenerationStyle.RECAP_SCRIPT,
                    contextText = null,
                    rawMode = true,
                ).first
                ViralHookScriptEngine.parseHookAnalysisResponse(
                    rawResponse = rawResponse,
                    sourceTitle = base.sourceTitle,
                    paragraphs = base.paragraphs,
                    config = config,
                    targetLanguage = base.targetLanguage,
                )
            }.onSuccess { analysis ->
                _viralScriptState.value = ViralScriptUiState.Ready(analysis)
            }.onFailure { e ->
                Log.w(TAG, "AI Hook Reasoning fallback to local analysis", e)
                _viralScriptState.value = ViralScriptUiState.Ready(offlineAnalysis)
            }
        }
    }

    fun applyOpeningHookToScript(hookText: String) {
        val base = _rawSuccessResult ?: return
        val updated = ViralHookScriptEngine.prependOrApplyOpeningHook(base, hookText)
        applyInlineResultEdit(updated, stopActiveTts = true)
        _snackbarEvents.tryEmit(getApplication<Application>().getString(R.string.msg_hook_applied))
    }

    fun appendCliffhangerOutroToScript(outroText: String) {
        val base = _rawSuccessResult ?: return
        val updated = ViralHookScriptEngine.appendCliffhangerOutro(base, outroText)
        applyInlineResultEdit(updated, stopActiveTts = true)
        _snackbarEvents.tryEmit(getApplication<Application>().getString(R.string.msg_outro_applied))
    }

    fun rewriteFullScriptWithTone() {
        if (_isRewritingFullScript.value) return
        val base = _rawSuccessResult ?: return
        val app = getApplication<Application>()
        val config = _viralScriptConfig.value

        if (!hasAnyAiBackend()) {
            _snackbarEvents.tryEmit(app.getString(R.string.err_gemini_key_required))
            return
        }

        val prompt = ViralHookScriptEngine.buildFullScriptRewritePrompt(
            sourceTitle = base.sourceTitle,
            scriptText = base.fullScript,
            config = config,
            targetLanguage = base.targetLanguage,
        )

        viewModelScope.launch(vmExceptionHandler) {
            _isRewritingFullScript.value = true
            runCatching {
                val raw = executeTextWithGeminiPool(
                    userPrompt = prompt,
                    style = GeminiTextGenerationStyle.RECAP_SCRIPT,
                    contextText = null,
                    rawMode = true,
                ).first
                val doubleSplit = raw.split(Regex("""\n\s*\n+"""))
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                val paragraphs = if (doubleSplit.size >= 2) {
                    doubleSplit
                } else {
                    raw.lines().map { it.trim() }.filter { it.isNotEmpty() }
                }
                require(paragraphs.isNotEmpty()) { "Empty rewrite response" }
                paragraphs
            }.onSuccess { paragraphs ->
                val updated = ViralHookScriptEngine.applyRewrittenParagraphs(base, paragraphs)
                applyInlineResultEdit(updated, stopActiveTts = true)
                _isRewritingFullScript.value = false
                analyzeViralHooksAndScript(skipRemoteInQuotaSaver = true)
                _snackbarEvents.tryEmit(
                    app.getString(R.string.msg_script_rewritten, config.narrativeTone.shortLabel)
                )
            }.onFailure { e ->
                Log.e(TAG, "Full script tone rewrite failed", e)
                _isRewritingFullScript.value = false
                val msg = if (GeminiRecapAiRepository.isGeoLocationBlockedError(e)) {
                    app.getString(R.string.err_gemini_geo_blocked)
                } else {
                    e.message ?: app.getString(R.string.err_processing_failed)
                }
                _snackbarEvents.tryEmit(msg)
            }
        }
    }

    fun updatePacingStrategy(strategy: PacingMismatchStrategy) {
        _syncConfig.update { it.copy(pacingStrategy = strategy) }
        _muxExportState.value = MuxExportState.Idle
    }

    fun toggleAudioDucking(enabled: Boolean) {
        _syncConfig.update { it.copy(duckOriginalAudio = enabled) }
        val env = _syncConfig.value.toOriginalAudioEnvelopeConfig()
        _timelineEditorState.update {
            it.copy(
                originalAudioEnvelope = env,
                exportedFilePath = null,
                exportError = null,
            )
        }
        _muxExportState.value = MuxExportState.Idle
    }

    fun updateDuckedOriginalGain(gain: Float) {
        val clamped = gain.coerceIn(0f, 1f)
        _syncConfig.update { it.copy(duckedOriginalGain = clamped) }
        val env = _syncConfig.value.toOriginalAudioEnvelopeConfig()
        _timelineEditorState.update {
            it.copy(
                originalAudioEnvelope = env,
                exportedFilePath = null,
                exportError = null,
            )
        }
        _muxExportState.value = MuxExportState.Idle
    }

    fun toggleBackgroundBoost(enabled: Boolean) {
        _syncConfig.update { it.copy(backgroundBoostEnabled = enabled) }
        val env = _syncConfig.value.toOriginalAudioEnvelopeConfig()
        _timelineEditorState.update {
            it.copy(
                originalAudioEnvelope = env,
                exportedFilePath = null,
                exportError = null,
            )
        }
        _muxExportState.value = MuxExportState.Idle
    }

    fun updateBackgroundBoostGain(gain: Float) {
        val clamped = gain.coerceIn(0f, 1f)
        _syncConfig.update {
            it.copy(
                backgroundBoostGain = clamped,
                originalAudioGain = clamped,
            )
        }
        val env = _syncConfig.value.toOriginalAudioEnvelopeConfig()
        _timelineEditorState.update {
            it.copy(
                originalAudioEnvelope = env,
                exportedFilePath = null,
                exportError = null,
            )
        }
        _muxExportState.value = MuxExportState.Idle
    }

    fun updateEnvelopeFadeMs(fadeMs: Long) {
        val clamped = fadeMs.coerceIn(80L, 1_500L)
        _syncConfig.update { it.copy(envelopeFadeMs = clamped) }
        val env = _syncConfig.value.toOriginalAudioEnvelopeConfig()
        _timelineEditorState.update {
            it.copy(
                originalAudioEnvelope = env,
                exportedFilePath = null,
                exportError = null,
            )
        }
        _muxExportState.value = MuxExportState.Idle
    }

    fun updateOriginalPitchShift(pitchShift: Float) {
        val clamped = pitchShift.coerceIn(0.92f, 1.08f)
        val normalized = if (kotlin.math.abs(clamped - 1.0f) < 0.015f) 1.0f else clamped
        _syncConfig.update { it.copy(originalPitchShift = normalized) }
        val env = _syncConfig.value.toOriginalAudioEnvelopeConfig()
        bgmStore.saveOriginalAudioShield(env.originalPitchShift, env.antiFingerprintEqEnabled)
        _timelineEditorState.update {
            it.copy(
                originalAudioEnvelope = env,
                exportedFilePath = null,
                exportError = null,
            )
        }
        _muxExportState.value = MuxExportState.Idle
    }

    fun toggleOriginalAntiFingerprintEq(enabled: Boolean) {
        _syncConfig.update { it.copy(antiFingerprintEqEnabled = enabled) }
        val env = _syncConfig.value.toOriginalAudioEnvelopeConfig()
        bgmStore.saveOriginalAudioShield(env.originalPitchShift, env.antiFingerprintEqEnabled)
        _timelineEditorState.update {
            it.copy(
                originalAudioEnvelope = env,
                exportedFilePath = null,
                exportError = null,
            )
        }
        _muxExportState.value = MuxExportState.Idle
    }

    fun updateOriginalAudioEnvelope(transform: (com.example.model.OriginalAudioEnvelopeConfig) -> com.example.model.OriginalAudioEnvelopeConfig) {
        val currentEnv = _timelineEditorState.value.originalAudioEnvelope
        val nextEnv = transform(currentEnv).let {
            val clampedPitch = it.originalPitchShift.coerceIn(0.92f, 1.08f)
            val normalizedPitch = if (kotlin.math.abs(clampedPitch - 1.0f) < 0.015f) 1.0f else clampedPitch
            it.copy(
                duckedOriginalGain = it.duckedOriginalGain.coerceIn(0f, 1f),
                backgroundBoostGain = it.backgroundBoostGain.coerceIn(0f, 1f),
                fadeTransitionMs = it.fadeTransitionMs.coerceIn(80L, 1_500L),
                originalPitchShift = normalizedPitch,
            )
        }
        _syncConfig.update {
            it.copy(
                duckOriginalAudio = nextEnv.duckOriginalAudio,
                duckedOriginalGain = nextEnv.duckedOriginalGain,
                backgroundBoostEnabled = nextEnv.backgroundBoostEnabled,
                backgroundBoostGain = nextEnv.backgroundBoostGain,
                originalAudioGain = if (nextEnv.backgroundBoostEnabled) nextEnv.backgroundBoostGain else it.originalAudioGain,
                envelopeFadeMs = nextEnv.fadeTransitionMs,
                originalPitchShift = nextEnv.originalPitchShift,
                antiFingerprintEqEnabled = nextEnv.antiFingerprintEqEnabled,
            )
        }
        bgmStore.saveOriginalAudioShield(nextEnv.originalPitchShift, nextEnv.antiFingerprintEqEnabled)
        _muxExportState.value = MuxExportState.Idle
        _timelineEditorState.update {
            it.copy(
                originalAudioEnvelope = nextEnv,
                exportedFilePath = null,
                exportError = null,
            )
        }
    }

    fun updateVoiceOverGain(gain: Float) {
        _syncConfig.update { it.copy(voiceOverGain = gain.coerceIn(0.2f, 1.5f)) }
        _muxExportState.value = MuxExportState.Idle
    }

    fun updateTimelineOffsetMs(offsetMs: Long) {
        _syncConfig.update { it.copy(timelineOffsetMs = offsetMs.coerceIn(-1500L, 1500L)) }
        _muxExportState.value = MuxExportState.Idle
    }

    fun toggleIncludeSubtitleTrack(enabled: Boolean) {
        _syncConfig.update { it.copy(includeSubtitleTrack = enabled) }
        _muxExportState.value = MuxExportState.Idle
    }

    fun updatePlayheadMs(positionMs: Long) {
        _playheadMs.value = positionMs.coerceAtLeast(0L)
    }

    fun setTimelinePlaying(playing: Boolean) {
        _isTimelinePlaying.value = playing
        if (!playing) {
            lastTriggeredCueIndex = null
            activeTtsSpeaker.stop()
        }
    }

    /**
     * When live-previewing without a pre-rendered WAV file, triggers each cue via TTS
     * with its calculated speed multiplier at the exact .srt cue start timestamp.
     */
    fun triggerCueSpeechIfNeeded(positionMs: Long) {
        if (!_isTimelinePlaying.value) return
        if (_syncedVoiceWavPath.value != null) return
        val result = (_uiState.value as? RecapUiState.Success)?.result ?: return
        val report = SyncTimelinePlanner.planTimeline(
            cues = result.srtCues,
            measuredDurationsMs = _measuredCueDurations.value,
            videoDurationMs = result.durationMs,
            config = _syncConfig.value,
        )
        val seg = report.segments.firstOrNull { positionMs in it.syncedStartMs..it.syncedEndMs }
        if (seg != null && seg.cueIndex != lastTriggeredCueIndex) {
            lastTriggeredCueIndex = seg.cueIndex
            val hybridSpeaker = activeTtsSpeaker as? NeuralHybridTtsSpeaker
            val cueAssignment = if (_voiceVarietyCastEnabled.value && result.srtCues.isNotEmpty()) {
                val cues = result.srtCues
                val planned = com.example.data.VoiceCastPlanner.planParagraphCast(
                    paragraphs = cues.map { it.text },
                    baseConfig = neuralVoiceStore.state.value,
                    baseProfile = _syncConfig.value.voiceProfile,
                    varietyCastEnabled = true,
                )
                val cuePos = cues.indexOfFirst { it.index == seg.cueIndex }
                if (cuePos in planned.indices) planned[cuePos] else null
            } else {
                null
            }
            val cueProfile = cueAssignment?.profile ?: _syncConfig.value.voiceProfile
            val effectiveRate = cueProfile.defaultSpeechRate * seg.appliedPlaybackRate *
                (cueAssignment?.deviceRateMultiplier ?: 1.0f)
            val effectivePitch = _ttsPitch.value * (cueAssignment?.devicePitchMultiplier ?: 1.0f)
            if (hybridSpeaker != null && cueAssignment != null) {
                hybridSpeaker.speakCueAlignedWithConfig(
                    text = seg.text,
                    utteranceId = "timeline_cue_${seg.cueIndex}",
                    profile = cueProfile,
                    speechRateOverride = effectiveRate,
                    pitchMultiplier = effectivePitch,
                    configOverride = cueAssignment.config,
                )
            } else {
                activeTtsSpeaker.speakCueAligned(
                    text = seg.text,
                    utteranceId = "timeline_cue_${seg.cueIndex}",
                    profile = cueProfile,
                    speechRateOverride = effectiveRate,
                    pitchMultiplier = effectivePitch,
                )
            }
        } else if (seg == null) {
            lastTriggeredCueIndex = null
        }
    }

    fun prepareSyncedVoicePreview() {
        val result = (_uiState.value as? RecapUiState.Success)?.result ?: return
        if (_muxExportState.value is MuxExportState.Preparing || _muxExportState.value is MuxExportState.Muxing) return
        val app = getApplication<Application>()

        val useParallelTts = _turboConfig.value.enableParallelNeuralTts &&
            neuralVoiceConfig.value.engine != NeuralVoiceEngineType.DEVICE_TTS
        val varietyCast = _voiceVarietyCastEnabled.value
        val baseConfig = neuralVoiceStore.state.value

        viewModelScope.launch(vmExceptionHandler) {
            _muxExportState.value = MuxExportState.Preparing("Synthesizing voice-over segments…", 0.1f)
            runCatching {
                videoAudioMuxer.prepareVoiceTimeline(
                    result = result,
                    config = _syncConfig.value,
                    ttsSpeaker = activeTtsSpeaker,
                    allowParallelSynthesis = useParallelTts,
                    varietyCastEnabled = varietyCast,
                    baseVoiceConfig = baseConfig,
                    dollarSafeConfig = _dollarSafeConfig.value,
                    onProgress = { label, p ->
                        _muxExportState.value = MuxExportState.Preparing(label, p)
                    },
                )
            }.onSuccess { prepared ->
                val measured = prepared.report.segments.associate { it.cueIndex to it.measuredSpeechMs }
                _measuredCueDurations.value = measured
                _syncedVoiceWavPath.value = prepared.wavFile?.absolutePath
                _muxExportState.value = MuxExportState.Idle
                _snackbarEvents.tryEmit(
                    app.getString(R.string.msg_voice_sync_ready, prepared.report.segments.size)
                )
            }.onFailure { e ->
                Log.e(TAG, "Failed to prepare synced voice preview", e)
                _muxExportState.value = MuxExportState.Error(
                    e.message ?: app.getString(R.string.err_processing_failed)
                )
            }
        }
    }

    fun exportSyncedVideoMp4() {
        val result = (_uiState.value as? RecapUiState.Success)?.result ?: return
        val app = getApplication<Application>()
        val sourceVideo = _selectedVideo.value
        if (sourceVideo == null) {
            _snackbarEvents.tryEmit(app.getString(R.string.sync_mux_no_video))
            return
        }
        if (_muxExportState.value is MuxExportState.Preparing || _muxExportState.value is MuxExportState.Muxing) return
        val useParallelTts = _turboConfig.value.enableParallelNeuralTts &&
            neuralVoiceConfig.value.engine != NeuralVoiceEngineType.DEVICE_TTS
        val varietyCast = _voiceVarietyCastEnabled.value
        val baseConfig = neuralVoiceStore.state.value
        val activeIntroPlan = _zeroKeyPipelineState.value.activeClimaxIntro
            ?.takeIf { _zeroKeyPipelineState.value.config.autoClimaxIntro }
        val includeImpactSfx = _zeroKeyPipelineState.value.config.includeImpactSfx

        val burnKaraokeSubtitles = _syncConfig.value.burnKaraokeSubtitlesInMp4
        val syncConfigSnapshot = _syncConfig.value
        val shieldSnapshot = copyrightShieldStore.state.value
        val needsVisualGlExport = burnKaraokeSubtitles ||
            shieldSnapshot.enabled ||
            shieldSnapshot.bloodFilterEnabled ||
            shieldSnapshot.cinemaParallaxEnabled ||
            shieldSnapshot.smooth60FpsEnabled ||
            shieldSnapshot.aiSuperResEnabled

        ExportJobRegistry.startBackgroundExport(
            context = app,
            title = if (burnKaraokeSubtitles) "Mini Recap • Karaoke MP4" else "Mini Recap • Synced MP4",
            initialDetail = if (needsVisualGlExport) {
                "Preparing Visual GL + Synced MP4 export…"
            } else {
                "Preparing audio-video mux pipeline…"
            },
            totalParts = 1,
            onCancelled = {
                _muxExportState.value = MuxExportState.Idle
            },
        ) { reporter ->
            _muxSaveState.value = DeviceSaveState.Idle
            _muxExportState.value = MuxExportState.Muxing(
                if (needsVisualGlExport) "Preparing Burmese Voice + Pro Visual Effects MP4…" else "Starting Audio-Video mux pipeline…",
                0.05f,
            )
            try {
                if (needsVisualGlExport) {
                    val effectiveForTimeline = if (activeIntroPlan != null) {
                        val rebasedCues = ViralClimaxIntroEngine.buildRebasedCuesWithClimaxIntro(
                            mainCues = result.srtCues,
                            introPlan = activeIntroPlan,
                        )
                        result.copy(
                            srtCues = rebasedCues,
                            srtContent = SrtFormatter.renderSrt(rebasedCues),
                            durationMs = result.durationMs + activeIntroPlan.durationMs,
                        )
                    } else {
                        result
                    }
                    val preparedTimeline = videoAudioMuxer.prepareVoiceTimeline(
                        result = effectiveForTimeline,
                        config = syncConfigSnapshot,
                        ttsSpeaker = activeTtsSpeaker,
                        allowParallelSynthesis = useParallelTts,
                        varietyCastEnabled = varietyCast,
                        baseVoiceConfig = baseConfig,
                        dollarSafeConfig = _dollarSafeConfig.value,
                        onProgress = { label, p ->
                            val scaled = (p * 0.48f).coerceIn(0.05f, 0.50f)
                            _muxExportState.value = MuxExportState.Muxing(label, scaled)
                            reporter.report(label, scaled)
                        },
                    )
                    val measured = preparedTimeline.report.segments.associate { it.cueIndex to it.measuredSpeechMs }
                    _measuredCueDurations.value = measured
                    val voiceWavPath = preparedTimeline.wavFile?.absolutePath
                    _syncedVoiceWavPath.value = voiceWavPath

                    val timelineSnapshot = _timelineEditorState.value
                    val baseClips = if (
                        timelineSnapshot.clips.isNotEmpty() &&
                        timelineSnapshot.clips.firstOrNull()?.sourceUri == sourceVideo.uri
                    ) {
                        timelineSnapshot.clips
                    } else {
                        listOf(
                            TimelineClip(
                                id = "clip_1",
                                label = "Clip 1",
                                sourceUri = sourceVideo.uri,
                                sourceStartMs = 0L,
                                sourceEndMs = sourceVideo.durationMs.coerceAtLeast(3_000L),
                                speed = 1.0f,
                            )
                        )
                    }
                    val finalClips = if (activeIntroPlan != null) {
                        ViralClimaxIntroEngine.buildClimaxIntroPrependedClips(
                            mainClips = baseClips,
                            sourceUri = sourceVideo.uri,
                            introPlan = activeIntroPlan,
                        )
                    } else {
                        baseClips
                    }
                    val baseStyle = timelineSnapshot.subtitleStyle
                    val resolvedSubtitleStyle = if (burnKaraokeSubtitles) {
                        if (baseStyle.captionAnimation == CaptionAnimationStyle.STATIC) {
                            AnimatedCaptionEngine.applyCapCutPreset(baseStyle, CapCutCaptionPreset.VIRAL_KARAOKE_PILL)
                        } else {
                            baseStyle.copy(enabled = true)
                        }
                    } else {
                        baseStyle
                    }
                    val burnState = timelineSnapshot.copy(
                        sourceTitle = sourceVideo.displayName.ifBlank { result.sourceTitle },
                        sourceWidthPx = sourceVideo.width?.takeIf { it > 0 } ?: timelineSnapshot.sourceWidthPx,
                        sourceHeightPx = sourceVideo.height?.takeIf { it > 0 } ?: timelineSnapshot.sourceHeightPx,
                        clips = finalClips,
                        subtitleCues = preparedTimeline.report.syncedCues,
                        subtitleStyle = resolvedSubtitleStyle,
                        voiceOverWavPath = voiceWavPath ?: timelineSnapshot.voiceOverWavPath,
                        disclaimerConfig = disclaimerStore.state.value,
                        watermarkConfig = watermarkStore.state.value,
                        hardsubMask = hardsubMaskStore.state.value,
                        bgmConfig = bgmStore.state.value,
                        originalAudioEnvelope = syncConfigSnapshot.toOriginalAudioEnvelopeConfig(),
                        copyrightShield = shieldSnapshot,
                        kenBurnsConfig = kenBurnsStore.state.value,
                        climaxRiserIntroMs = if (activeIntroPlan != null && includeImpactSfx) activeIntroPlan.durationMs else 0L,
                    )
                    val outFile = timelineVideoExporter.exportTimelineVideo(burnState) { renderProg ->
                        val totalProg = (0.50f + renderProg * 0.50f).coerceIn(0.50f, 1f)
                        val label = "Rendering Pro Visual MP4 (${(renderProg * 100).toInt()}%)…"
                        _muxExportState.value = MuxExportState.Muxing(label, totalProg)
                        reporter.report(label, totalProg)
                    }
                    _muxExportState.value = MuxExportState.Ready(
                        outputFilePath = outFile.absolutePath,
                        syncedSrtContent = preparedTimeline.report.syncedSrtContent,
                        report = preparedTimeline.report,
                        hasSubtitleTrackInMp4 = burnKaraokeSubtitles || resolvedSubtitleStyle.enabled,
                    )
                    val doneMsg = app.getString(R.string.msg_mux_ready)
                    _snackbarEvents.tryEmit(doneMsg)
                    doneMsg
                } else {
                    val muxResult = videoAudioMuxer.muxSyncedVideo(
                        sourceVideoUri = sourceVideo.uri,
                        result = result,
                        config = syncConfigSnapshot,
                        ttsSpeaker = activeTtsSpeaker,
                        allowParallelSynthesis = useParallelTts,
                        varietyCastEnabled = varietyCast,
                        baseVoiceConfig = baseConfig,
                        climaxIntroPlan = activeIntroPlan,
                        includeImpactSfx = includeImpactSfx,
                        dollarSafeConfig = _dollarSafeConfig.value,
                        onProgress = { label, p ->
                            _muxExportState.value = MuxExportState.Muxing(label, p)
                            reporter.report(label, p)
                        },
                    )
                    val measured = muxResult.report.segments.associate { it.cueIndex to it.measuredSpeechMs }
                    _measuredCueDurations.value = measured
                    _muxExportState.value = MuxExportState.Ready(
                        outputFilePath = muxResult.mp4File.absolutePath,
                        syncedSrtContent = muxResult.report.syncedSrtContent,
                        report = muxResult.report,
                        hasSubtitleTrackInMp4 = muxResult.hasSubtitleTrackInMp4,
                    )
                    val doneMsg = app.getString(R.string.msg_mux_ready)
                    _snackbarEvents.tryEmit(doneMsg)
                    doneMsg
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                _muxExportState.value = MuxExportState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "MP4 muxing failed", e)
                val errMsg = e.message ?: app.getString(R.string.err_processing_failed)
                _muxExportState.value = MuxExportState.Error(errMsg)
                throw e
            }
        }
    }

    fun saveMuxedVideoToGallery() {
        val ready = _muxExportState.value as? MuxExportState.Ready ?: return
        val app = getApplication<Application>()
        if (_muxSaveState.value is DeviceSaveState.Saving) return

        viewModelScope.launch(vmExceptionHandler) {
            runCatching {
                deviceMediaSaver.saveVideoToGallery(
                    sourceFile = File(ready.outputFilePath),
                    fileName = "mini_recap_synced_${System.currentTimeMillis()}.mp4",
                    onProgress = { progress, copied, total ->
                        _muxSaveState.value = DeviceSaveState.Saving(
                            targetLabel = app.getString(R.string.save_in_progress_label),
                            progress = progress,
                            bytesCopied = copied,
                            totalBytes = total,
                        )
                    },
                )
            }.onSuccess { location ->
                _muxSaveState.value = DeviceSaveState.Saved(
                    destinationLabel = location.destinationLabel,
                    uriString = location.uriString,
                )
                _snackbarEvents.tryEmit(app.getString(R.string.save_completed_gallery))
            }.onFailure { e ->
                Log.e(TAG, "Failed to save synced MP4 to Gallery", e)
                _muxSaveState.value = DeviceSaveState.Failed(
                    e.message ?: app.getString(R.string.msg_mp4_save_failed)
                )
                _snackbarEvents.tryEmit(app.getString(R.string.msg_mp4_save_failed))
            }
        }
    }

    fun saveMuxedVideoToUri(targetUri: Uri) {
        val ready = _muxExportState.value as? MuxExportState.Ready ?: return
        val app = getApplication<Application>()
        if (_muxSaveState.value is DeviceSaveState.Saving) return

        viewModelScope.launch(vmExceptionHandler) {
            runCatching {
                deviceMediaSaver.saveVideoToUri(
                    sourceFile = File(ready.outputFilePath),
                    targetUri = targetUri,
                    onProgress = { progress, copied, total ->
                        _muxSaveState.value = DeviceSaveState.Saving(
                            targetLabel = "Saving MP4 to Device Storage…",
                            progress = progress,
                            bytesCopied = copied,
                            totalBytes = total,
                        )
                    },
                )
            }.onSuccess { location ->
                _muxSaveState.value = DeviceSaveState.Saved(
                    destinationLabel = location.destinationLabel,
                    uriString = location.uriString,
                )
                _snackbarEvents.tryEmit(app.getString(R.string.save_completed_files))
            }.onFailure { e ->
                Log.e(TAG, "Failed to save synced MP4 to SAF Uri", e)
                _muxSaveState.value = DeviceSaveState.Failed(
                    e.message ?: app.getString(R.string.msg_mp4_save_failed)
                )
                _snackbarEvents.tryEmit(app.getString(R.string.msg_mp4_save_failed))
            }
        }
    }

    fun toggleSrtPreview() {
        _showSrtPreview.value = !_showSrtPreview.value
    }

    fun notifyCopied() {
        val msg = getApplication<Application>().getString(R.string.msg_copied)
        _snackbarEvents.tryEmit(msg)
    }

    fun saveSrtToUri(targetUri: Uri) {
        val successState = _uiState.value as? RecapUiState.Success ?: return
        val syncedSrt = syncReport.value?.syncedSrtContent ?: successState.result.srtContent
        val app = getApplication<Application>()
        viewModelScope.launch(vmExceptionHandler) {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.openOutputStream(targetUri)?.use { stream ->
                        stream.write(syncedSrt.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: error("OutputStream was null")
                }.isSuccess
            }
            val msg = if (saved) {
                app.getString(R.string.msg_srt_saved)
            } else {
                app.getString(R.string.msg_srt_save_failed)
            }
            _snackbarEvents.tryEmit(msg)
        }
    }

    fun saveCurrentToWatchlist() {
        val successState = _uiState.value as? RecapUiState.Success ?: return
        val result = successState.result
        val app = getApplication<Application>()

        val alreadySaved = watchlistNotes.value.any {
            it.title == result.sourceTitle && it.summary == result.fullScript
        }
        if (alreadySaved) {
            _snackbarEvents.tryEmit(app.getString(R.string.msg_watchlist_already_saved))
            return
        }

        viewModelScope.launch(vmExceptionHandler) {
            runCatching {
                watchlistRepository.saveNote(
                    title = result.sourceTitle,
                    summary = result.fullScript,
                    durationMs = result.durationMs,
                )
            }.onSuccess {
                _snackbarEvents.tryEmit(app.getString(R.string.msg_watchlist_saved))
            }.onFailure { e ->
                Log.e(TAG, "Failed to save note to watchlist", e)
            }
        }
    }

    fun deleteWatchlistNote(noteId: Long) {
        val app = getApplication<Application>()
        viewModelScope.launch(vmExceptionHandler) {
            runCatching {
                watchlistRepository.deleteNote(noteId)
            }.onSuccess {
                _snackbarEvents.tryEmit(app.getString(R.string.msg_watchlist_deleted))
            }.onFailure { e ->
                Log.e(TAG, "Failed to delete watchlist note", e)
            }
        }
    }

    // -------------------------------------------------------------------------
    // Video Timeline Editor Actions
    // -------------------------------------------------------------------------

    fun openTimelineEditor() {
        val app = getApplication<Application>()
        val successResult = (_uiState.value as? RecapUiState.Success)?.result
        val pickedVideo = _selectedVideo.value
        val readyUrlMeta = if (pickedVideo == null && _inputMode.value == InputMode.URL) {
            (_urlInspectionState.value as? UrlInspectionState.Ready)?.metadata
        } else {
            null
        }
        val urlPlayable = readyUrlMeta?.playableVideoUrl?.takeIf { it.isNotBlank() }
        val resolvedUrlUri = urlPlayable?.let { streamUrl ->
            val cached = UrlVideoDownloader.cacheFileForUrl(app, streamUrl)
                .takeIf { UrlVideoDownloader.isLikelyValidCachedVideoFile(it) }
            cached?.let { Uri.fromFile(it) } ?: Uri.parse(streamUrl)
        }
        val effectiveSourceUri = pickedVideo?.uri ?: resolvedUrlUri
        val cues = syncReport.value?.syncedCues
            ?: successResult?.srtCues
            ?: defaultEditorSampleCues()
        val totalMs = (pickedVideo?.durationMs
            ?: readyUrlMeta?.durationMs?.takeIf { it > 0L }
            ?: successResult?.durationMs
            ?: cues.lastOrNull()?.endMs
            ?: 24_000L).coerceAtLeast(3_000L)
        val sourceTitle = pickedVideo?.displayName
            ?: readyUrlMeta?.title?.takeIf { it.isNotBlank() }
            ?: successResult?.sourceTitle
            ?: "Mini Recap Studio Clip"

        val existing = _timelineEditorState.value
        val splitterOverride = pendingSplitterClips.takeIf { clips ->
            clips.isNotEmpty() && clips.firstOrNull()?.sourceUri == effectiveSourceUri
        }
        val activeIntro = _zeroKeyPipelineState.value.activeClimaxIntro
            ?.takeIf { _zeroKeyPipelineState.value.config.autoClimaxIntro }
        val baseClips = if (splitterOverride != null) {
            splitterOverride
        } else if (existing.clips.isNotEmpty() &&
            existing.clips.firstOrNull()?.sourceUri == effectiveSourceUri
        ) {
            existing.clips
        } else {
            nextClipSequence = 2
            listOf(
                TimelineClip(
                    id = "clip_1",
                    label = "Clip 1",
                    sourceUri = effectiveSourceUri,
                    sourceStartMs = 0L,
                    sourceEndMs = totalMs,
                    speed = 1.0f,
                )
            )
        }
        val initializedClips = if (activeIntro != null && effectiveSourceUri != null && splitterOverride == null) {
            ViralClimaxIntroEngine.buildClimaxIntroPrependedClips(
                mainClips = baseClips,
                sourceUri = effectiveSourceUri,
                introPlan = activeIntro,
            )
        } else {
            baseClips
        }
        val effectiveCues = if (activeIntro != null && effectiveSourceUri != null && splitterOverride == null) {
            ViralClimaxIntroEngine.buildRebasedCuesWithClimaxIntro(
                mainCues = cues,
                introPlan = activeIntro,
            )
        } else {
            cues
        }

        val sourceW = pickedVideo?.width?.takeIf { it > 0 } ?: 1920
        val sourceH = pickedVideo?.height?.takeIf { it > 0 } ?: 1080
        val isSameSource = existing.clips.isNotEmpty() &&
            existing.clips.firstOrNull()?.sourceUri == effectiveSourceUri
        val readyVoicePath = (_audioOutputState.value as? AudioOutputUiState.Ready)?.wavFilePath
            ?: _syncedVoiceWavPath.value
            ?: existing.voiceOverWavPath
        val introRiserMs = if (activeIntro != null && _zeroKeyPipelineState.value.config.includeImpactSfx) {
            activeIntro.durationMs
        } else {
            existing.climaxRiserIntroMs
        }

        if (!isSameSource) {
            timelineUndoStack.clear()
            timelineRedoStack.clear()
        }
        _isTimelinePlaying.value = false
        activeTtsSpeaker.stop()
        _timelineEditorState.value = existing.copy(
            isOpen = true,
            sourceTitle = sourceTitle,
            sourceWidthPx = sourceW,
            sourceHeightPx = sourceH,
            clips = initializedClips,
            selectedClipId = existing.selectedClipId
                ?.takeIf { id -> initializedClips.any { it.id == id } }
                ?: initializedClips.firstOrNull()?.id,
            playheadMs = existing.playheadMs.coerceIn(0L, initializedClips.sumOf { it.effectiveDurationMs }),
            isPlaying = false,
            subtitleCues = effectiveCues,
            canvasRatio = if (isSameSource) existing.canvasRatio else CanvasAspectRatio.ORIGINAL,
            cropSpec = if (isSameSource) existing.cropSpec else com.example.model.CropSpec(canvasBackgroundArgb = existing.cropSpec.canvasBackgroundArgb),
            exportedFilePath = null,
            showExportCompleteScreen = false,
            keepOriginalFilesConfirmed = false,
            canUndo = timelineUndoStack.isNotEmpty(),
            canRedo = timelineRedoStack.isNotEmpty(),
            exportError = null,
            disclaimerConfig = disclaimerStore.state.value,
            watermarkConfig = watermarkStore.state.value,
            hardsubMask = hardsubMaskStore.state.value,
            bgmConfig = bgmStore.state.value,
            originalAudioEnvelope = _syncConfig.value.toOriginalAudioEnvelopeConfig(),
            copyrightShield = copyrightShieldStore.state.value,
            kenBurnsConfig = kenBurnsStore.state.value,
            kenBurnsBeatPeaksMs = if (isSameSource && existing.kenBurnsBeatPeaksMs.isNotEmpty()) {
                existing.kenBurnsBeatPeaksMs
            } else if (initializedClips.none { it.sourceUri != null }) {
                KenBurnsMotionEngine.extractBeatPeaks(
                    audioBuckets = emptyList(),
                    cues = effectiveCues,
                    totalDurationMs = initializedClips.sumOf { it.effectiveDurationMs },
                )
            } else {
                emptyList()
            },
            voiceOverWavPath = readyVoicePath,
            climaxRiserIntroMs = introRiserMs,
            saveState = DeviceSaveState.Idle,
            proxyVideoUri = if (isSameSource) existing.proxyVideoUri else null,
            isGeneratingProxy = false,
            proxyProgress = if (isSameSource && existing.proxyVideoUri != null) 1f else 0f,
        )
        if (kenBurnsStore.state.value.enabled && kenBurnsStore.state.value.punchZoomOnBeats) {
            refreshKenBurnsBeatPeaks(silent = true)
        }
        maybeStartFastProxyGeneration(
            sourceUri = effectiveSourceUri,
            sourceWidthPx = sourceW,
            sourceHeightPx = sourceH,
            durationMs = totalMs,
        )
    }

    private fun maybeStartFastProxyGeneration(
        sourceUri: Uri?,
        sourceWidthPx: Int,
        sourceHeightPx: Int,
        durationMs: Long,
    ) {
        proxyGenerationJob?.cancel()
        if (sourceUri == null || sourceUri.scheme?.startsWith("http", ignoreCase = true) == true) {
            return
        }
        if (!_timelineEditorState.value.fastProxyEnabled ||
            !FastProxyCacheEngine.shouldGenerateProxy(sourceWidthPx, sourceHeightPx, durationMs)
        ) {
            return
        }
        val app = getApplication<Application>()
        proxyGenerationJob = viewModelScope.launch(vmExceptionHandler) {
            _timelineEditorState.update {
                it.copy(
                    isGeneratingProxy = true,
                    proxyProgress = 0.02f,
                    proxyStatusLabel = "Building 480p Proxy...",
                )
            }
            runCatching {
                FastProxyCacheEngine.getOrBuildFastProxy(
                    context = app,
                    sourceUri = sourceUri,
                    sourceWidthPx = sourceWidthPx,
                    sourceHeightPx = sourceHeightPx,
                    durationMs = durationMs,
                    onProgress = { prog ->
                        _timelineEditorState.update { st ->
                            st.copy(proxyProgress = prog)
                        }
                    },
                )
            }.onSuccess { proxyFile ->
                val proxyUri = Uri.fromFile(proxyFile)
                _timelineEditorState.update { st ->
                    if (st.clips.firstOrNull { it.sourceUri != null }?.sourceUri == sourceUri) {
                        st.copy(
                            proxyVideoUri = proxyUri,
                            isGeneratingProxy = false,
                            proxyProgress = 1f,
                            proxyStatusLabel = "480p Proxy Ready",
                        )
                    } else {
                        st.copy(isGeneratingProxy = false)
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "Fast proxy generation skipped; using original video preview", err)
                _timelineEditorState.update {
                    it.copy(
                        isGeneratingProxy = false,
                        proxyStatusLabel = "Full Res Preview",
                    )
                }
            }
        }
    }

    fun toggleTimelineFastProxy() {
        val nextEnabled = !_timelineEditorState.value.fastProxyEnabled
        _timelineEditorState.update {
            it.copy(fastProxyEnabled = nextEnabled)
        }
        if (nextEnabled && _timelineEditorState.value.proxyVideoUri == null && !_timelineEditorState.value.isGeneratingProxy) {
            val st = _timelineEditorState.value
            val firstUri = st.clips.firstOrNull { it.sourceUri != null }?.sourceUri
            maybeStartFastProxyGeneration(
                sourceUri = firstUri,
                sourceWidthPx = st.sourceWidthPx,
                sourceHeightPx = st.sourceHeightPx,
                durationMs = st.totalDurationMs,
            )
        }
    }

    fun closeTimelineEditor() {
        proxyGenerationJob?.cancel()
        _timelineEditorState.update { it.copy(isOpen = false, isPlaying = false) }
    }

    fun selectTimelineToolPanel(panel: TimelineToolPanel) {
        _timelineEditorState.update { it.copy(activeToolPanel = panel) }
    }

    fun selectTimelineClip(clipId: String) {
        _timelineEditorState.update { state ->
            if (state.clips.any { it.id == clipId }) {
                state.copy(selectedClipId = clipId)
            } else {
                state
            }
        }
    }

    fun updateTimelineEditorPlayhead(positionMs: Long) {
        _timelineEditorState.update { state ->
            val maxMs = state.totalDurationMs.coerceAtLeast(1L)
            state.copy(playheadMs = positionMs.coerceIn(0L, maxMs))
        }
    }

    fun setTimelineEditorPlaying(playing: Boolean) {
        _timelineEditorState.update { it.copy(isPlaying = playing) }
    }

    fun splitTimelineClipAtPlayhead() {
        val current = _timelineEditorState.value
        val split = TimelineEditorEngine.splitClipAtPlayhead(
            clips = current.clips,
            playheadMs = current.playheadMs,
            nextClipIdGenerator = { "clip_${nextClipSequence++}" },
        )
        if (!split.didSplit) {
            _snackbarEvents.tryEmit(
                getApplication<Application>().getString(R.string.timeline_split_too_short)
            )
            return
        }
        pushTimelineUndoSnapshot(current)
        _timelineEditorState.update {
            it.copy(
                clips = split.clips,
                selectedClipId = split.selectedClipId,
                exportedFilePath = null,
                showExportCompleteScreen = false,
                exportError = null,
                canUndo = timelineUndoStack.isNotEmpty(),
                canRedo = timelineRedoStack.isNotEmpty(),
            )
        }
    }

    fun freezeFrameAtPlayhead(freezeDurationMs: Long = 2_000L) {
        val current = _timelineEditorState.value
        val app = getApplication<Application>()
        val ranges = TimelineEditorEngine.computeClipRanges(current.clips)
        val targetRange = ranges.firstOrNull { current.playheadMs in it.timelineStartMs..it.timelineEndMs }
            ?: ranges.lastOrNull()
        val sourceUri = targetRange?.clip?.sourceUri
        if (sourceUri == null) {
            _snackbarEvents.tryEmit(app.getString(R.string.timeline_freeze_failed_msg))
            return
        }
        val mappedSourceMs = TimelineEditorEngine.mapTimelineMsToSourceMs(
            clips = current.clips,
            playheadMs = current.playheadMs,
        )?.sourcePositionMs ?: targetRange.clip.sourceStartMs

        viewModelScope.launch(vmExceptionHandler) {
            val frameUri = withContext(Dispatchers.IO) {
                runCatching {
                    val retriever = android.media.MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(app, sourceUri)
                        val bitmap = retriever.getFrameAtTime(
                            mappedSourceMs * 1_000L,
                            android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        ) ?: retriever.frameAtTime
                        if (bitmap != null) {
                            val outDir = File(app.cacheDir, "freeze_frames").apply { mkdirs() }
                            val outFile = File(outDir, "freeze_${System.currentTimeMillis()}.png")
                            outFile.outputStream().use { stream ->
                                bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 92, stream)
                            }
                            bitmap.recycle()
                            android.net.Uri.fromFile(outFile)
                        } else {
                            null
                        }
                    } finally {
                        runCatching { retriever.release() }
                    }
                }.getOrNull()
            }

            if (frameUri == null) {
                _snackbarEvents.tryEmit(app.getString(R.string.timeline_freeze_failed_msg))
                return@launch
            }

            val latest = _timelineEditorState.value
            val inserted = TimelineEditorEngine.insertFreezeFrameAtPlayhead(
                clips = latest.clips,
                playheadMs = latest.playheadMs,
                freezeDurationMs = freezeDurationMs,
                freezeImageUri = frameUri,
                nextClipIdGenerator = { "clip_${nextClipSequence++}" },
            )
            if (!inserted.didSplit) {
                _snackbarEvents.tryEmit(app.getString(R.string.timeline_freeze_failed_msg))
                return@launch
            }
            pushTimelineUndoSnapshot(latest)
            _timelineEditorState.update {
                it.copy(
                    clips = inserted.clips,
                    selectedClipId = inserted.selectedClipId,
                    exportedFilePath = null,
                    exportDurationAudit = null,
                    showExportCompleteScreen = false,
                    exportError = null,
                    canUndo = timelineUndoStack.isNotEmpty(),
                    canRedo = timelineRedoStack.isNotEmpty(),
                )
            }
            _snackbarEvents.tryEmit(app.getString(R.string.timeline_freeze_inserted_msg))
        }
    }

    fun applyAiHookInTimelineEditor() {
        val current = _timelineEditorState.value
        val app = getApplication<Application>()
        val baseClips = current.clips.filterNot { it.id == ViralClimaxIntroEngine.CLIMAX_INTRO_CLIP_ID }
        val baseTotalMs = baseClips.sumOf { it.effectiveDurationMs }.coerceAtLeast(current.totalDurationMs)
        val cues = current.subtitleCues
        val paragraphs = cues.map { it.text }.filter { it.isNotBlank() }
        val plan = ViralClimaxIntroEngine.selectBestClimaxIntroMoment(
            cues = cues,
            paragraphs = paragraphs,
            totalDurationMs = baseTotalMs,
        )
        if (plan == null) {
            _snackbarEvents.tryEmit(app.getString(R.string.timeline_ai_hook_no_cues_msg))
            return
        }
        val sourceUri = baseClips.firstOrNull { it.sourceUri != null }?.sourceUri
        val prependedClips = ViralClimaxIntroEngine.buildClimaxIntroPrependedClips(
            mainClips = baseClips,
            sourceUri = sourceUri,
            introPlan = plan,
        )
        val rebasedCues = if (cues.isNotEmpty()) {
            ViralClimaxIntroEngine.buildRebasedCuesWithClimaxIntro(
                mainCues = cues,
                introPlan = plan,
            )
        } else {
            cues
        }
        pushTimelineUndoSnapshot(current)
        _timelineEditorState.update {
            it.copy(
                clips = prependedClips,
                subtitleCues = rebasedCues,
                climaxRiserIntroMs = plan.durationMs,
                voiceOverIncludesClimaxIntro = false,
                playheadMs = 0L,
                selectedClipId = ViralClimaxIntroEngine.CLIMAX_INTRO_CLIP_ID,
                isPlaying = false,
                exportedFilePath = null,
                exportDurationAudit = null,
                showExportCompleteScreen = false,
                exportError = null,
                canUndo = timelineUndoStack.isNotEmpty(),
                canRedo = timelineRedoStack.isNotEmpty(),
            )
        }
        _snackbarEvents.tryEmit(
            app.getString(R.string.timeline_ai_hook_prepended_msg, plan.score)
        )
    }

    fun removeAiHookFromTimelineEditor() {
        val current = _timelineEditorState.value
        val app = getApplication<Application>()
        val introClip = current.clips.firstOrNull { it.id == ViralClimaxIntroEngine.CLIMAX_INTRO_CLIP_ID }
        if (introClip == null && current.climaxRiserIntroMs <= 0L) return

        val shiftMs = current.climaxRiserIntroMs.takeIf { it > 0L } ?: introClip?.effectiveDurationMs ?: 0L
        val remainingClips = current.clips.filterNot { it.id == ViralClimaxIntroEngine.CLIMAX_INTRO_CLIP_ID }
        val hasInjectedHookCue = current.subtitleCues.firstOrNull()?.let { cue ->
            cue.index == 1 && cue.startMs <= 500L && cue.text.startsWith("🔥 ")
        } == true
        val restoredCues = if (hasInjectedHookCue) {
            current.subtitleCues.drop(1).mapIndexed { idx, cue ->
                val unshiftedStart = (cue.startMs - shiftMs).coerceAtLeast(0L)
                val unshiftedEnd = (cue.endMs - shiftMs).coerceAtLeast(unshiftedStart + 600L)
                cue.copy(
                    index = idx + 1,
                    startMs = unshiftedStart,
                    endMs = unshiftedEnd,
                )
            }
        } else {
            current.subtitleCues
        }

        pushTimelineUndoSnapshot(current)
        _timelineEditorState.update {
            it.copy(
                clips = remainingClips,
                subtitleCues = restoredCues,
                climaxRiserIntroMs = 0L,
                voiceOverIncludesClimaxIntro = false,
                playheadMs = 0L,
                selectedClipId = remainingClips.firstOrNull()?.id,
                isPlaying = false,
                exportedFilePath = null,
                exportDurationAudit = null,
                showExportCompleteScreen = false,
                exportError = null,
                canUndo = timelineUndoStack.isNotEmpty(),
                canRedo = timelineRedoStack.isNotEmpty(),
            )
        }
        _snackbarEvents.tryEmit(app.getString(R.string.timeline_ai_hook_removed_msg))
    }

    fun deleteSelectedTimelineClip() {
        val current = _timelineEditorState.value
        if (current.clips.size <= 1) {
            _snackbarEvents.tryEmit(
                getApplication<Application>().getString(R.string.timeline_delete_last_clip)
            )
            return
        }
        pushTimelineUndoSnapshot(current)
        val (remaining, nextSelected) = TimelineEditorEngine.deleteClip(
            clips = current.clips,
            clipId = current.selectedClipId,
        )
        val newTotal = remaining.sumOf { it.effectiveDurationMs }.coerceAtLeast(1L)
        _timelineEditorState.update {
            it.copy(
                clips = remaining,
                selectedClipId = nextSelected,
                playheadMs = it.playheadMs.coerceIn(0L, newTotal),
                isPlaying = false,
                exportedFilePath = null,
                showExportCompleteScreen = false,
                exportError = null,
                canUndo = timelineUndoStack.isNotEmpty(),
                canRedo = timelineRedoStack.isNotEmpty(),
            )
        }
    }

    fun setSelectedClipSpeed(speed: Float) {
        val snapped = (kotlin.math.round(speed.coerceIn(0.5f, 2.0f) * 20f) / 20f)
        pushTimelineUndoSnapshot()
        _timelineEditorState.update { state ->
            val updatedClips = TimelineEditorEngine.updateClipSpeed(
                clips = state.clips,
                clipId = state.selectedClipId,
                speed = snapped,
            )
            val newTotal = updatedClips.sumOf { it.effectiveDurationMs }.coerceAtLeast(1L)
            state.copy(
                clips = updatedClips,
                playheadMs = state.playheadMs.coerceIn(0L, newTotal),
                exportedFilePath = null,
                showExportCompleteScreen = false,
                exportError = null,
                canUndo = timelineUndoStack.isNotEmpty(),
                canRedo = timelineRedoStack.isNotEmpty(),
            )
        }
    }

    fun updateSubtitleStyle(transform: (SubtitleStyleConfig) -> SubtitleStyleConfig) {
        _timelineEditorState.update {
            it.copy(
                subtitleStyle = transform(it.subtitleStyle),
                exportedFilePath = null,
                exportError = null,
            )
        }
    }

    fun dragSubtitlePosition(dxFraction: Float, dyFraction: Float) {
        updateSubtitleStyle {
            com.example.data.AnimatedCaptionEngine.applySubtitleDragDelta(
                style = it,
                dxFraction = dxFraction,
                dyFraction = dyFraction,
            )
        }
    }

    fun updateTimelineCueText(
        cueIndex: Int,
        mmText: String,
        enText: String,
    ) {
        val app = getApplication<Application>()
        val cleanMm = mmText.trim()
        val cleanEn = enText.trim()
        pushTimelineUndoSnapshot()
        _timelineEditorState.update { state ->
            val updatedCues = state.subtitleCues.map { cue ->
                if (cue.index == cueIndex) {
                    cue.copy(
                        text = cleanMm.ifEmpty { cue.text },
                        secondaryText = cleanEn.ifEmpty { null },
                    )
                } else {
                    cue
                }
            }
            state.copy(
                subtitleCues = updatedCues,
                exportedFilePath = null,
                exportError = null,
                canUndo = timelineUndoStack.isNotEmpty(),
                canRedo = timelineRedoStack.isNotEmpty(),
            )
        }
        _snackbarEvents.tryEmit(app.getString(R.string.subtitle_edit_saved_msg))
    }

    fun translateTimelineCuesToEnglish() {
        val app = getApplication<Application>()
        val currentState = _timelineEditorState.value
        if (currentState.isTranslatingSubtitles) return
        val cues = currentState.subtitleCues
        if (cues.isEmpty()) {
            _snackbarEvents.tryEmit(app.getString(R.string.subtitle_no_cues_to_edit_msg))
            return
        }
        _timelineEditorState.update { it.copy(isTranslatingSubtitles = true) }
        _snackbarEvents.tryEmit(app.getString(R.string.subtitle_translating_msg))
        viewModelScope.launch(vmExceptionHandler) {
            val result = runCatching {
                val sourceLines = cues.map { cue ->
                    com.example.data.AnimatedCaptionEngine.extractBilingualPair(cue).first
                        .ifBlank { cue.text.trim() }
                }
                val translated = MultiLangDubbingEngine.translateLinesForDubbing(
                    lines = sourceLines,
                    targetLanguage = DubbingLanguage.ENGLISH,
                    useCulturalSlang = false,
                    translator = { prompt ->
                        executeTextWithGeminiPool(
                            userPrompt = prompt,
                            style = GeminiTextGenerationStyle.RECAP_SCRIPT,
                            contextText = null,
                            rawMode = true,
                        ).first
                    },
                )
                translated
            }
            result.onSuccess { translatedLines ->
                pushTimelineUndoSnapshot()
                _timelineEditorState.update { state ->
                    val updatedCues = state.subtitleCues.mapIndexed { idx, cue ->
                        val en = translatedLines.getOrNull(idx)?.trim().orEmpty()
                        if (en.isNotEmpty()) {
                            cue.copy(secondaryText = en)
                        } else {
                            cue
                        }
                    }
                    state.copy(
                        subtitleCues = updatedCues,
                        subtitleStyle = state.subtitleStyle.copy(
                            enabled = true,
                            languageMode = com.example.model.SubtitleLanguageMode.BILINGUAL_MM_ENG,
                        ),
                        isTranslatingSubtitles = false,
                        exportedFilePath = null,
                        exportError = null,
                        canUndo = timelineUndoStack.isNotEmpty(),
                        canRedo = timelineRedoStack.isNotEmpty(),
                    )
                }
                _snackbarEvents.tryEmit(app.getString(R.string.subtitle_translated_success_msg, translatedLines.size))
            }.onFailure {
                _timelineEditorState.update { it.copy(isTranslatingSubtitles = false) }
                _snackbarEvents.tryEmit(app.getString(R.string.subtitle_translate_failed_msg))
            }
        }
    }

    fun updateCanvasRatio(ratio: CanvasAspectRatio) {
        pushTimelineUndoSnapshot()
        _timelineEditorState.update {
            it.copy(
                canvasRatio = ratio,
                exportedFilePath = null,
                showExportCompleteScreen = false,
                exportError = null,
                canUndo = timelineUndoStack.isNotEmpty(),
                canRedo = timelineRedoStack.isNotEmpty(),
            )
        }
    }

    fun selectTimelineSafeZonePreset(preset: SocialSafeZonePreset) {
        _timelineEditorState.update { it.copy(safeZonePreset = preset) }
    }

    fun cycleTimelineSafeZonePreset() {
        _timelineEditorState.update { state ->
            val next = when (state.safeZonePreset) {
                SocialSafeZonePreset.OFF -> SocialSafeZonePreset.defaultForCanvasRatio(state.canvasRatio)
                SocialSafeZonePreset.TIKTOK -> SocialSafeZonePreset.REELS_SHORTS
                SocialSafeZonePreset.REELS_SHORTS -> SocialSafeZonePreset.YOUTUBE_16_9
                SocialSafeZonePreset.YOUTUBE_16_9 -> SocialSafeZonePreset.OFF
            }
            state.copy(safeZonePreset = next)
        }
    }

    fun snapSubtitleToSafeZone() {
        _timelineEditorState.update { state ->
            val preset = if (state.safeZonePreset == SocialSafeZonePreset.OFF) {
                SocialSafeZonePreset.defaultForCanvasRatio(state.canvasRatio)
            } else {
                state.safeZonePreset
            }
            val safeX = if (preset == SocialSafeZonePreset.TIKTOK || preset == SocialSafeZonePreset.REELS_SHORTS) {
                0.45f
            } else {
                0.50f
            }
            state.copy(
                safeZonePreset = preset,
                subtitleStyle = state.subtitleStyle.copy(
                    enabled = true,
                    horizontalPositionFraction = safeX,
                    verticalPositionFraction = preset.recommendedSubtitleY,
                ),
                exportedFilePath = null,
                exportError = null,
            )
        }
    }

    fun updateScaleMode(mode: com.example.model.VideoScaleMode) {
        pushTimelineUndoSnapshot()
        _timelineEditorState.update {
            it.copy(
                scaleMode = mode,
                exportedFilePath = null,
                showExportCompleteScreen = false,
                exportError = null,
                canUndo = timelineUndoStack.isNotEmpty(),
                canRedo = timelineRedoStack.isNotEmpty(),
            )
        }
    }

    fun updateBackgroundStyle(style: com.example.model.CanvasBackgroundStyle) {
        pushTimelineUndoSnapshot()
        _timelineEditorState.update {
            it.copy(
                backgroundStyle = style,
                exportedFilePath = null,
                showExportCompleteScreen = false,
                exportError = null,
                canUndo = timelineUndoStack.isNotEmpty(),
                canRedo = timelineRedoStack.isNotEmpty(),
            )
        }
    }

    fun updateResolvedSourceDimensions(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        _timelineEditorState.update { state ->
            if (state.sourceWidthPx == width && state.sourceHeightPx == height) {
                state
            } else {
                state.copy(
                    sourceWidthPx = width,
                    sourceHeightPx = height,
                )
            }
        }
    }

    fun updateCanvasBackground(colorArgb: Long) {
        pushTimelineUndoSnapshot()
        _timelineEditorState.update {
            it.copy(
                backgroundStyle = com.example.model.CanvasBackgroundStyle.CUSTOM_COLOR,
                cropSpec = it.cropSpec.copy(canvasBackgroundArgb = colorArgb),
                exportedFilePath = null,
                showExportCompleteScreen = false,
                exportError = null,
                canUndo = timelineUndoStack.isNotEmpty(),
                canRedo = timelineRedoStack.isNotEmpty(),
            )
        }
    }

    fun applyCropPreset(presetLabel: String, targetAspect: Float?) {
        pushTimelineUndoSnapshot()
        _timelineEditorState.update { state ->
            val srcAspect = (state.sourceWidthPx.toFloat() / state.sourceHeightPx.toFloat().coerceAtLeast(1f))
                .coerceIn(0.25f, 4.0f)
            val newCrop = TimelineEditorEngine.buildCenteredCrop(
                presetLabel = presetLabel,
                targetAspect = targetAspect,
                sourceAspect = srcAspect,
                existingBgColor = state.cropSpec.canvasBackgroundArgb,
            )
            state.copy(
                cropSpec = newCrop,
                exportedFilePath = null,
                showExportCompleteScreen = false,
                exportError = null,
                canUndo = timelineUndoStack.isNotEmpty(),
                canRedo = timelineRedoStack.isNotEmpty(),
            )
        }
    }

    fun adjustCropBounds(horizontalTrim: Float, verticalTrim: Float, zoomScale: Float) {
        _timelineEditorState.update { state ->
            state.copy(
                cropSpec = TimelineEditorEngine.adjustCropInsets(
                    current = state.cropSpec,
                    horizontalTrim = horizontalTrim,
                    verticalTrim = verticalTrim,
                    zoomScale = zoomScale,
                ),
                exportedFilePath = null,
                exportError = null,
            )
        }
    }

    fun resetCrop() {
        applyCropPreset(presetLabel = "Original", targetAspect = null)
    }

    fun updateWatermarkConfig(transform: (com.example.model.WatermarkConfig) -> com.example.model.WatermarkConfig) {
        watermarkStore.update(transform)
        val updated = watermarkStore.state.value
        _timelineEditorState.update {
            it.copy(
                watermarkConfig = updated,
                exportedFilePath = null,
                exportError = null,
            )
        }
    }

    fun importWatermarkLogoFromUri(uri: Uri) {
        val app = getApplication<Application>()
        viewModelScope.launch(vmExceptionHandler) {
            val saved = withContext(Dispatchers.IO) {
                watermarkStore.saveLogoFromUri(uri)
            }
            if (saved) {
                val updated = watermarkStore.state.value
                _timelineEditorState.update {
                    it.copy(
                        watermarkConfig = updated,
                        exportedFilePath = null,
                        exportError = null,
                    )
                }
                _snackbarEvents.tryEmit(app.getString(R.string.msg_watermark_logo_saved))
            } else {
                _snackbarEvents.tryEmit(app.getString(R.string.err_watermark_logo_failed))
            }
        }
    }

    fun clearWatermarkLogo() {
        watermarkStore.clearLogo()
        val updated = watermarkStore.state.value
        _timelineEditorState.update {
            it.copy(
                watermarkConfig = updated,
                exportedFilePath = null,
                exportError = null,
            )
        }
    }

    fun updateHardsubMask(transform: (com.example.model.HardsubMaskConfig) -> com.example.model.HardsubMaskConfig) {
        hardsubMaskStore.update(transform)
        val updated = hardsubMaskStore.state.value
        _timelineEditorState.update {
            it.copy(
                hardsubMask = updated,
                exportedFilePath = null,
                exportError = null,
            )
        }
    }

    fun dragHardsubMask(dxFraction: Float, dyFraction: Float) {
        updateHardsubMask { HardsubMaskEngine.applyDragDelta(it, dxFraction, dyFraction) }
    }

    fun applyHardsubMaskPreset(preset: HardsubMaskPreset) {
        updateHardsubMask { HardsubMaskEngine.applyPreset(it, preset) }
    }

    fun resetHardsubMask() {
        hardsubMaskStore.resetDefault()
        _autoHardsubScanState.value = AutoHardsubScanState.Idle
        val updated = hardsubMaskStore.state.value
        _timelineEditorState.update {
            it.copy(
                hardsubMask = updated,
                exportedFilePath = null,
                exportError = null,
            )
        }
    }

    fun scanAndApplyAutoHardsubMask() {
        val app = getApplication<Application>()
        val timelineUri = _timelineEditorState.value.clips.firstOrNull { it.sourceUri != null }?.sourceUri
        val selected = _selectedVideo.value
        val targetUri = timelineUri ?: selected?.uri
        if (targetUri == null) {
            val msg = app.getString(R.string.mask_auto_spotter_no_video)
            _autoHardsubScanState.value = AutoHardsubScanState.Failed(msg)
            _snackbarEvents.tryEmit(msg)
            return
        }
        if (_autoHardsubScanState.value is AutoHardsubScanState.Scanning) return

        autoHardsubScanJob?.cancel()
        autoHardsubScanJob = viewModelScope.launch(vmExceptionHandler) {
            _autoHardsubScanState.value = AutoHardsubScanState.Scanning
            val currentMask = hardsubMaskStore.state.value
            val durationHint = _timelineEditorState.value.totalDurationMs
                .takeIf { it > 0L }
                ?: selected?.durationMs
                ?: 0L
            val detected = AutoHardsubSpotterEngine.scanVideoForHardsubBand(
                context = app,
                videoUri = targetUri,
                durationMsHint = durationHint,
                preferredMode = currentMask.mode,
                tintColorArgb = currentMask.tintColorArgb,
            )
            if (detected != null) {
                hardsubMaskStore.update { detected.maskConfig }
                val applied = hardsubMaskStore.state.value
                _timelineEditorState.update {
                    it.copy(
                        hardsubMask = applied,
                        exportedFilePath = null,
                        exportError = null,
                    )
                }
                _autoHardsubScanState.value = AutoHardsubScanState.Detected(detected)
                _snackbarEvents.tryEmit(
                    app.getString(R.string.mask_auto_spotter_found_badge, detected.summaryMm)
                )
            } else {
                _autoHardsubScanState.value = AutoHardsubScanState.NotFound
                _snackbarEvents.tryEmit(app.getString(R.string.mask_auto_spotter_not_found))
            }
        }
    }

    fun updateKenBurnsConfig(transform: (KenBurnsMotionConfig) -> KenBurnsMotionConfig) {
        val prev = kenBurnsStore.state.value
        kenBurnsStore.update(transform)
        val updated = kenBurnsStore.state.value
        val hasLocalSource = _timelineEditorState.value.clips.any { it.sourceUri != null }
        _timelineEditorState.update { state ->
            val beats = when {
                state.kenBurnsBeatPeaksMs.isNotEmpty() -> state.kenBurnsBeatPeaksMs
                !hasLocalSource -> KenBurnsMotionEngine.extractBeatPeaks(
                    audioBuckets = emptyList(),
                    cues = state.subtitleCues,
                    totalDurationMs = state.totalDurationMs,
                )
                else -> emptyList()
            }
            state.copy(
                kenBurnsConfig = updated,
                kenBurnsBeatPeaksMs = beats,
                exportedFilePath = null,
                exportError = null,
            )
        }
        val needsAudioScan = updated.enabled && updated.punchZoomOnBeats && (
            !prev.enabled || !prev.punchZoomOnBeats || _timelineEditorState.value.kenBurnsBeatPeaksMs.isEmpty()
        )
        if (needsAudioScan && hasLocalSource) {
            refreshKenBurnsBeatPeaks(silent = true)
        }
    }

    fun applyKenBurnsPreset(preset: KenBurnsMotionPreset) {
        kenBurnsStore.applyPreset(preset)
        val updated = kenBurnsStore.state.value
        _timelineEditorState.update { state ->
            state.copy(
                kenBurnsConfig = updated,
                exportedFilePath = null,
                exportError = null,
            )
        }
        if (updated.enabled && updated.punchZoomOnBeats) {
            refreshKenBurnsBeatPeaks(silent = true)
        }
    }

    fun refreshKenBurnsBeatPeaks(silent: Boolean = false) {
        val app = getApplication<Application>()
        val timeline = _timelineEditorState.value
        val sourceUri = timeline.clips.firstOrNull { it.sourceUri != null }?.sourceUri
            ?: _selectedVideo.value?.uri
        val totalMs = timeline.totalDurationMs.takeIf { it > 0L }
            ?: _selectedVideo.value?.durationMs
            ?: 15_000L

        kenBurnsBeatScanJob?.cancel()
        kenBurnsBeatScanJob = viewModelScope.launch(vmExceptionHandler) {
            val buckets = if (sourceUri != null) {
                withContext(Dispatchers.IO) {
                    AutoHighlightEngine.scanVideoAudioEnergyBuckets(
                        context = app,
                        videoUri = sourceUri,
                        durationMsHint = totalMs,
                        bucketCount = 48,
                    )
                }
            } else {
                emptyList()
            }
            val peaks = KenBurnsMotionEngine.extractBeatPeaks(
                audioBuckets = buckets,
                cues = _timelineEditorState.value.subtitleCues,
                totalDurationMs = totalMs,
            )
            _timelineEditorState.update {
                it.copy(
                    kenBurnsBeatPeaksMs = peaks,
                    exportedFilePath = null,
                )
            }
            if (!silent) {
                _snackbarEvents.tryEmit(app.getString(R.string.kenburns_beats_refreshed_msg, peaks.size))
            }
        }
    }

    fun resetKenBurnsConfig() {
        kenBurnsStore.resetDefault()
        val updated = kenBurnsStore.state.value
        _timelineEditorState.update {
            it.copy(
                kenBurnsConfig = updated,
                exportedFilePath = null,
                exportError = null,
            )
        }
    }

    fun updateBgmConfig(transform: (BgmMixerConfig) -> BgmMixerConfig) {
        bgmStore.update(transform)
        val updated = bgmStore.state.value
        _syncConfig.update { it.copy(bgmConfig = updated) }
        _muxExportState.value = MuxExportState.Idle
        _timelineEditorState.update {
            it.copy(
                bgmConfig = updated,
                exportedFilePath = null,
                exportError = null,
            )
        }
    }

    fun importBgmAudioFromUri(uri: Uri) {
        val app = getApplication<Application>()
        viewModelScope.launch(vmExceptionHandler) {
            val importedName = bgmStore.importCustomAudioFromUri(uri)
            if (importedName != null) {
                val updated = bgmStore.state.value
                _syncConfig.update { it.copy(bgmConfig = updated) }
                _muxExportState.value = MuxExportState.Idle
                _timelineEditorState.update {
                    it.copy(
                        bgmConfig = updated,
                        exportedFilePath = null,
                        exportError = null,
                    )
                }
                _snackbarEvents.tryEmit(app.getString(R.string.msg_bgm_file_imported, importedName))
            } else {
                _snackbarEvents.tryEmit(app.getString(R.string.err_bgm_file_failed))
            }
        }
    }

    fun useCreatorSampleAsBgmAudio() {
        val app = getApplication<Application>()
        viewModelScope.launch(vmExceptionHandler) {
            val destFile = withContext(Dispatchers.IO) {
                runCatching {
                    val dir = File(app.filesDir, "bgm_custom").apply { mkdirs() }
                    val out = File(dir, "creator_burmese_story_voice.mp3")
                    app.resources.openRawResource(R.raw.creator_burmese_story_voice).use { input ->
                        out.outputStream().use { output ->
                            input.copyTo(output)
                            output.flush()
                        }
                    }
                    out.takeIf { it.exists() && it.length() > 0L }
                }.getOrNull()
            }
            if (destFile != null) {
                bgmStore.update {
                    it.copy(
                        enabled = true,
                        moodPreset = com.example.model.BgmMoodPreset.CUSTOM_FILE,
                        customAudioPath = destFile.absolutePath,
                        customAudioDisplayName = "ချမ်း (Chan) အသံဖိုင် (.mp3)",
                    )
                }
                val updated = bgmStore.state.value
                _syncConfig.update { it.copy(bgmConfig = updated) }
                _muxExportState.value = MuxExportState.Idle
                _timelineEditorState.update {
                    it.copy(
                        bgmConfig = updated,
                        exportedFilePath = null,
                        exportError = null,
                    )
                }
                _snackbarEvents.tryEmit(app.getString(R.string.nv_msg_creator_bgm_loaded))
            } else {
                _snackbarEvents.tryEmit(app.getString(R.string.err_bgm_file_failed))
            }
        }
    }

    fun clearCustomBgmAudio() {
        bgmStore.clearCustomAudio()
        val updated = bgmStore.state.value
        _syncConfig.update { it.copy(bgmConfig = updated) }
        _muxExportState.value = MuxExportState.Idle
        _timelineEditorState.update {
            it.copy(
                bgmConfig = updated,
                exportedFilePath = null,
                exportError = null,
            )
        }
    }

    fun resetBgmConfig() {
        bgmStore.resetDefault()
        val updated = bgmStore.state.value
        _syncConfig.update { it.copy(bgmConfig = updated) }
        _muxExportState.value = MuxExportState.Idle
        _timelineEditorState.update {
            it.copy(
                bgmConfig = updated,
                exportedFilePath = null,
                exportError = null,
            )
        }
    }

    fun updateCopyrightShield(transform: (CopyrightShieldConfig) -> CopyrightShieldConfig) {
        val previous = copyrightShieldStore.state.value
        copyrightShieldStore.update(transform)
        val updated = copyrightShieldStore.state.value
        val syncedPreset = if (updated.aiSuperResEnabled &&
            (updated.upscaleTarget != previous.upscaleTarget || !previous.aiSuperResEnabled)
        ) {
            when (updated.upscaleTarget) {
                VideoUpscaleTarget.FULL_HD_1080P -> ExportResolutionPreset.FULL_HD_1080P
                VideoUpscaleTarget.QHD_2K -> ExportResolutionPreset.QHD_1440P
                VideoUpscaleTarget.UHD_4K -> ExportResolutionPreset.UHD_4K
                VideoUpscaleTarget.NATIVE -> null
            }
        } else {
            null
        }
        _timelineEditorState.update {
            it.copy(
                copyrightShield = updated,
                exportResolutionPreset = syncedPreset ?: it.exportResolutionPreset,
                exportedFilePath = null,
                exportError = null,
            )
        }
    }

    fun applyCopyrightShieldPreset(preset: CopyrightShieldPreset) {
        copyrightShieldStore.applyPreset(preset)
        val updated = copyrightShieldStore.state.value
        if (preset == CopyrightShieldPreset.YOUTUBE_SAFE) {
            smartFairUseStore.update { it.copy(platform = com.example.model.FairUsePlatformTarget.YOUTUBE) }
            val currentSync = _syncConfig.value
            val ytSafeSync = currentSync.copy(
                duckOriginalAudio = true,
                duckedOriginalGain = kotlin.math.min(currentSync.duckedOriginalGain, 0.14f).coerceIn(0.0f, 0.25f),
                voiceOverGain = currentSync.voiceOverGain.coerceAtLeast(1.05f),
                originalPitchShift = if (kotlin.math.abs(currentSync.originalPitchShift - 1.0f) >= 0.015f) {
                    currentSync.originalPitchShift
                } else {
                    0.97f
                },
                antiFingerprintEqEnabled = true,
            )
            _syncConfig.value = ytSafeSync
            bgmStore.saveOriginalAudioShield(
                pitchShift = ytSafeSync.originalPitchShift,
                antiFingerprintEq = ytSafeSync.antiFingerprintEqEnabled,
            )
            _timelineEditorState.update {
                it.copy(
                    copyrightShield = updated,
                    originalAudioEnvelope = ytSafeSync.toOriginalAudioEnvelopeConfig(),
                    exportedFilePath = null,
                    exportError = null,
                )
            }
        } else {
            _timelineEditorState.update {
                it.copy(
                    copyrightShield = updated,
                    exportedFilePath = null,
                    exportError = null,
                )
            }
        }
    }

    fun sliceTimelineClipsWithShield() {
        val shield = copyrightShieldStore.state.value.let { current ->
            if (current.enabled) current else current.copy(enabled = true)
        }
        copyrightShieldStore.update { shield }
        val app = getApplication<Application>()
        _timelineEditorState.update { state ->
            val sliced = CopyrightShieldEngine.sliceClipsForCopyrightBypass(
                clips = state.clips,
                intervalSec = shield.sliceIntervalSec,
                baseSpeed = shield.bypassSpeedMultiplier,
                alternateJitter = shield.alternateSpeedJitter,
            )
            state.copy(
                clips = sliced,
                selectedClipId = sliced.firstOrNull()?.id,
                playheadMs = 0L,
                isPlaying = false,
                copyrightShield = shield.copy(autoSliceEnabled = true),
                exportedFilePath = null,
                exportError = null,
            )
        }
        val count = _timelineEditorState.value.clips.size
        _snackbarEvents.tryEmit(app.getString(R.string.msg_shield_sliced, count))
    }

    fun resetCopyrightShield() {
        copyrightShieldStore.resetDefault()
        val updated = copyrightShieldStore.state.value
        _timelineEditorState.update {
            it.copy(
                copyrightShield = updated,
                exportedFilePath = null,
                exportError = null,
            )
        }
    }

    fun retryExportWithExactSync() {
        dismissExportCompleteScreen()
        exportTimelineVideo(strictDurationSync = true)
    }

    fun notifyExportDetailsCopied() {
        _snackbarEvents.tryEmit(
            getApplication<Application>().getString(R.string.export_duration_copied_msg)
        )
    }

    fun exportTimelineVideo(strictDurationSync: Boolean = false) {
        val current = _timelineEditorState.value
        val app = getApplication<Application>()
        if (current.clips.none { it.sourceUri != null }) {
            _timelineEditorState.update {
                it.copy(exportError = app.getString(R.string.timeline_export_no_video))
            }
            _snackbarEvents.tryEmit(app.getString(R.string.timeline_export_no_video))
            return
        }
        if (current.isExporting || current.isBatchExporting) return

        val snapshotState = current.copy(
            isExporting = true,
            exportProgress = 0.05f,
            exportError = null,
            exportDurationAudit = null,
            lastExportUsedStrictSync = strictDurationSync,
            showExportCompleteScreen = true,
            saveState = DeviceSaveState.Idle,
            disclaimerConfig = disclaimerStore.state.value,
            watermarkConfig = watermarkStore.state.value,
            hardsubMask = hardsubMaskStore.state.value,
            bgmConfig = bgmStore.state.value,
            originalAudioEnvelope = current.originalAudioEnvelope,
            copyrightShield = copyrightShieldStore.state.value,
            kenBurnsConfig = kenBurnsStore.state.value,
        )
        _timelineEditorState.value = snapshotState

        ExportJobRegistry.startBackgroundExport(
            context = app,
            title = if (strictDurationSync) {
                "Mini Recap • Sync-Safe Export"
            } else {
                "Mini Recap • Timeline Export"
            },
            initialDetail = if (strictDurationSync) {
                "Re-exporting with exact A/V sync…"
            } else {
                "Rendering edited MP4…"
            },
            totalParts = 1,
            onCancelled = {
                _timelineEditorState.update {
                    it.copy(isExporting = false, exportProgress = 0f, showExportCompleteScreen = false)
                }
            },
        ) { reporter ->
            try {
                val file = timelineVideoExporter.exportTimelineVideo(
                    state = snapshotState,
                    strictDurationSync = strictDurationSync,
                ) { progress ->
                    _timelineEditorState.update { it.copy(exportProgress = progress) }
                    reporter.report(
                        if (strictDurationSync) "Re-exporting with exact A/V sync…" else "Rendering edited MP4…",
                        progress,
                    )
                }
                val durationAudit = withContext(Dispatchers.IO) {
                    com.example.data.ExportDurationAuditEngine.inspectExportedFile(
                        filePath = file.absolutePath,
                        targetDurationMs = snapshotState.totalDurationMs,
                    )
                }
                _timelineEditorState.update {
                    it.copy(
                        isExporting = false,
                        exportProgress = 1f,
                        exportedFilePath = file.absolutePath,
                        exportDurationAudit = durationAudit,
                        lastExportUsedStrictSync = strictDurationSync,
                        showExportCompleteScreen = true,
                        keepOriginalFilesConfirmed = false,
                        exportError = null,
                    )
                }
                val doneMsg = app.getString(R.string.timeline_export_done)
                _snackbarEvents.tryEmit(doneMsg)
                doneMsg
            } catch (e: kotlinx.coroutines.CancellationException) {
                _timelineEditorState.update {
                    it.copy(isExporting = false, exportProgress = 0f, showExportCompleteScreen = false)
                }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Timeline video export failed", e)
                val errMsg = e.message ?: app.getString(R.string.err_processing_failed)
                _timelineEditorState.update {
                    it.copy(isExporting = false, showExportCompleteScreen = false, exportError = errMsg)
                }
                throw e
            }
        }
    }

    fun selectTimelineBatchPreset(preset: SplitExportDurationPreset) {
        _timelineEditorState.update { it.copy(batchSplitDurationPreset = preset) }
    }

    fun toggleTimelineBatchPartBadge(enabled: Boolean) {
        _timelineEditorState.update {
            it.copy(
                batchIncludePartBadge = enabled,
                partBadge = it.partBadge.copy(enabled = enabled),
            )
        }
    }

    fun exportTimelineBatchSplitParts() {
        val current = _timelineEditorState.value
        val app = getApplication<Application>()
        if (current.clips.none { it.sourceUri != null }) {
            _timelineEditorState.update {
                it.copy(exportError = app.getString(R.string.timeline_export_no_video))
            }
            _snackbarEvents.tryEmit(app.getString(R.string.timeline_export_no_video))
            return
        }
        if (current.isExporting || current.isBatchExporting) return

        val hydratedState = current.copy(
            disclaimerConfig = disclaimerStore.state.value,
            watermarkConfig = watermarkStore.state.value,
            hardsubMask = hardsubMaskStore.state.value,
            bgmConfig = bgmStore.state.value,
            copyrightShield = copyrightShieldStore.state.value,
            kenBurnsConfig = kenBurnsStore.state.value,
        )
        val partDurationMs = hydratedState.batchSplitDurationPreset.durationSec * 1000L
        val plannedParts = BatchSplitExportPlanner.planTimelineSplitParts(
            state = hydratedState,
            partDurationMs = partDurationMs,
            includePartBadge = hydratedState.batchIncludePartBadge,
        )
        if (plannedParts.isEmpty()) return

        val totalParts = plannedParts.size
        _timelineEditorState.update {
            it.copy(
                isBatchExporting = true,
                batchExportProgress = 0.02f,
                batchExportStatusLabel = app.getString(R.string.batch_split_exporting_part, 1, totalParts, 0),
                batchExportedParts = emptyList(),
                exportError = null,
            )
        }

        ExportJobRegistry.startBackgroundExport(
            context = app,
            title = "Mini Recap • Batch Split (${hydratedState.batchSplitDurationPreset.label})",
            initialDetail = "Preparing $totalParts MP4 parts…",
            totalParts = totalParts,
            onCancelled = {
                _timelineEditorState.update {
                    it.copy(isBatchExporting = false, batchExportProgress = 0f, batchExportStatusLabel = "")
                }
            },
        ) { reporter ->
            try {
                val exportedItems = mutableListOf<BatchExportedPartItem>()
                plannedParts.forEachIndexed { idx, planned ->
                    val prefix = "mini_recap_part_${planned.partNumber}_of_${totalParts}"
                    val outFile = timelineVideoExporter.exportTimelineVideo(
                        state = planned.editorState,
                        outputFilePrefix = prefix,
                    ) { partProgress ->
                        val overall = ((idx + partProgress.coerceIn(0f, 1f)) / totalParts.toFloat()).coerceIn(0f, 1f)
                        val pct = (partProgress * 100f).toInt().coerceIn(0, 100)
                        val statusText = app.getString(
                            R.string.batch_split_exporting_part,
                            planned.partNumber,
                            totalParts,
                            pct,
                        )
                        _timelineEditorState.update {
                            it.copy(
                                batchExportProgress = overall,
                                batchExportStatusLabel = statusText,
                            )
                        }
                        reporter.report(
                            detail = "Rendering Part ${planned.partNumber}/$totalParts…",
                            progress = overall,
                            currentPart = planned.partNumber,
                            totalParts = totalParts,
                        )
                    }
                    exportedItems += BatchExportedPartItem(
                        partNumber = planned.partNumber,
                        totalParts = totalParts,
                        durationMs = planned.durationMs,
                        filePath = outFile.absolutePath,
                    )
                    _timelineEditorState.update {
                        it.copy(batchExportedParts = exportedItems.toList())
                    }
                }
                _timelineEditorState.update {
                    it.copy(
                        isBatchExporting = false,
                        batchExportProgress = 1f,
                        batchExportStatusLabel = app.getString(R.string.batch_split_ready_title, exportedItems.size),
                        batchExportedParts = exportedItems.toList(),
                    )
                }
                val doneMsg = app.getString(R.string.batch_split_ready_title, exportedItems.size)
                _snackbarEvents.tryEmit(doneMsg)
                doneMsg
            } catch (e: kotlinx.coroutines.CancellationException) {
                _timelineEditorState.update {
                    it.copy(isBatchExporting = false, batchExportProgress = 0f, batchExportStatusLabel = "")
                }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Batch split timeline export failed", e)
                val errMsg = e.message ?: app.getString(R.string.err_processing_failed)
                _timelineEditorState.update {
                    it.copy(isBatchExporting = false, exportError = errMsg)
                }
                throw e
            }
        }
    }

    fun saveAllTimelineBatchPartsToGallery() {
        val current = _timelineEditorState.value
        val parts = current.batchExportedParts
        if (parts.isEmpty() || current.isBatchSavingGallery) return
        val app = getApplication<Application>()

        viewModelScope.launch(vmExceptionHandler) {
            _timelineEditorState.update {
                it.copy(isBatchSavingGallery = true, batchSaveCompletedCount = 0)
            }
            var savedCount = 0
            val updatedList = parts.toMutableList()
            for (idx in updatedList.indices) {
                val item = updatedList[idx]
                if (item.savedToGallery) {
                    savedCount++
                    continue
                }
                val res = runCatching {
                    deviceMediaSaver.saveVideoToGallery(
                        sourceFile = File(item.filePath),
                        fileName = "mini_recap_part_${item.partNumber}_of_${item.totalParts}_${System.currentTimeMillis()}.mp4",
                        onProgress = { _, _, _ -> },
                    )
                }
                if (res.isSuccess) {
                    savedCount++
                    updatedList[idx] = item.copy(savedToGallery = true)
                    _timelineEditorState.update {
                        it.copy(
                            batchExportedParts = updatedList.toList(),
                            batchSaveCompletedCount = savedCount,
                        )
                    }
                }
            }
            _timelineEditorState.update { it.copy(isBatchSavingGallery = false) }
            if (savedCount > 0) {
                _snackbarEvents.tryEmit(app.getString(R.string.batch_split_saved_all_toast, savedCount))
            } else {
                _snackbarEvents.tryEmit(app.getString(R.string.msg_mp4_save_failed))
            }
        }
    }

    fun saveSingleTimelineBatchPartToGallery(partNumber: Int) {
        val current = _timelineEditorState.value
        val item = current.batchExportedParts.firstOrNull { it.partNumber == partNumber } ?: return
        if (current.isBatchSavingGallery) return
        val app = getApplication<Application>()

        viewModelScope.launch(vmExceptionHandler) {
            runCatching {
                deviceMediaSaver.saveVideoToGallery(
                    sourceFile = File(item.filePath),
                    fileName = "mini_recap_part_${item.partNumber}_of_${item.totalParts}_${System.currentTimeMillis()}.mp4",
                    onProgress = { _, _, _ -> },
                )
            }.onSuccess {
                _timelineEditorState.update { state ->
                    state.copy(
                        batchExportedParts = state.batchExportedParts.map {
                            if (it.partNumber == partNumber) it.copy(savedToGallery = true) else it
                        }
                    )
                }
                _snackbarEvents.tryEmit(app.getString(R.string.save_completed_gallery))
            }.onFailure {
                _snackbarEvents.tryEmit(app.getString(R.string.msg_mp4_save_failed))
            }
        }
    }

    fun saveExportedTimelineToGallery() {
        val path = _timelineEditorState.value.exportedFilePath ?: return
        val app = getApplication<Application>()
        if (_timelineEditorState.value.saveState is DeviceSaveState.Saving) return

        viewModelScope.launch(vmExceptionHandler) {
            runCatching {
                deviceMediaSaver.saveVideoToGallery(
                    sourceFile = File(path),
                    fileName = "mini_recap_timeline_${System.currentTimeMillis()}.mp4",
                    onProgress = { progress, copied, total ->
                        _timelineEditorState.update {
                            it.copy(
                                saveState = DeviceSaveState.Saving(
                                    targetLabel = app.getString(R.string.save_in_progress_label),
                                    progress = progress,
                                    bytesCopied = copied,
                                    totalBytes = total,
                                )
                            )
                        }
                    },
                )
            }.onSuccess { location ->
                _timelineEditorState.update {
                    it.copy(
                        saveState = DeviceSaveState.Saved(
                            destinationLabel = location.destinationLabel,
                            uriString = location.uriString,
                        )
                    )
                }
                _snackbarEvents.tryEmit(app.getString(R.string.save_completed_gallery))
            }.onFailure { e ->
                Log.e(TAG, "Failed to save edited MP4 to Gallery", e)
                _timelineEditorState.update {
                    it.copy(
                        saveState = DeviceSaveState.Failed(
                            e.message ?: app.getString(R.string.msg_mp4_save_failed)
                        )
                    )
                }
                _snackbarEvents.tryEmit(app.getString(R.string.msg_mp4_save_failed))
            }
        }
    }

    fun saveExportedTimelineToUri(targetUri: Uri) {
        val path = _timelineEditorState.value.exportedFilePath ?: return
        val app = getApplication<Application>()
        if (_timelineEditorState.value.saveState is DeviceSaveState.Saving) return

        viewModelScope.launch(vmExceptionHandler) {
            runCatching {
                deviceMediaSaver.saveVideoToUri(
                    sourceFile = File(path),
                    targetUri = targetUri,
                    onProgress = { progress, copied, total ->
                        _timelineEditorState.update {
                            it.copy(
                                saveState = DeviceSaveState.Saving(
                                    targetLabel = "Saving MP4 to Device Storage…",
                                    progress = progress,
                                    bytesCopied = copied,
                                    totalBytes = total,
                                )
                            )
                        }
                    },
                )
            }.onSuccess { location ->
                _timelineEditorState.update {
                    it.copy(
                        saveState = DeviceSaveState.Saved(
                            destinationLabel = location.destinationLabel,
                            uriString = location.uriString,
                        )
                    )
                }
                _snackbarEvents.tryEmit(app.getString(R.string.save_completed_files))
            }.onFailure { e ->
                Log.e(TAG, "Failed to save edited MP4 to SAF", e)
                _timelineEditorState.update {
                    it.copy(
                        saveState = DeviceSaveState.Failed(
                            e.message ?: app.getString(R.string.msg_mp4_save_failed)
                        )
                    )
                }
                _snackbarEvents.tryEmit(app.getString(R.string.msg_mp4_save_failed))
            }
        }
    }

    private fun defaultEditorSampleCues(): List<SrtCue> = listOf(
        SrtCue(
            index = 1,
            startMs = 0L,
            endMs = 7_500L,
            text = "ဇာတ်လမ်းအစမှာတော့ မထင်မှတ်ထားတဲ့ လျှို့ဝှက်ချက်ကြီးကို တွေ့ရှိလိုက်ရပါတယ်။",
        ),
        SrtCue(
            index = 2,
            startMs = 8_000L,
            endMs = 15_500L,
            text = "အဓိကဇာတ်ကောင်ဟာ အချိန်မီ တားဆီးနိုင်ဖို့ အပြေးအလွှား ကြိုးစားနေပါတယ်။",
        ),
        SrtCue(
            index = 3,
            startMs = 16_000L,
            endMs = 23_500L,
            text = "နောက်ဆုံးမှာတော့ အမှန်တရားပေါ်ပေါက်သွားပြီး ဇာတ်သိမ်းသွားပါတယ်။",
        ),
    )

    // -------------------------------------------------------------------------
    // AI Video Thumbnail & Frame Cover Studio
    // -------------------------------------------------------------------------

    fun openThumbnailMaker(initialTimestampMs: Long? = null) {
        val pickedVideo = _selectedVideo.value
        val timelineClips = _timelineEditorState.value.clips
        val fallbackClipUri = timelineClips.firstOrNull { it.sourceUri != null }?.sourceUri
        val sourceUri = pickedVideo?.uri ?: fallbackClipUri

        val result = (_uiState.value as? RecapUiState.Success)?.result
        val durationMs = (pickedVideo?.durationMs
            ?: result?.durationMs
            ?: _timelineEditorState.value.totalDurationMs).coerceAtLeast(0L)
        val kit = (_socialKitState.value as? SocialKitUiState.Ready)?.kit
        val sourceTitle = pickedVideo?.displayName
            ?: result?.sourceTitle
            ?: _timelineEditorState.value.sourceTitle
        val suggestions = ThumbnailCoverEngine.buildDefaultHeadlineSuggestions(
            sourceTitle = sourceTitle,
            kit = kit,
            paragraphs = result?.paragraphs.orEmpty(),
        )
        val targetTimestamp = (initialTimestampMs ?: (durationMs / 4L))
            .coerceIn(0L, durationMs.coerceAtLeast(0L))

        val current = _thumbnailMakerState.value
        val watermark = watermarkStore.state.value
        val defaultBgSource = when {
            sourceUri != null -> ThumbnailBackgroundSource.VIDEO_FRAME
            !current.customImageUriString.isNullOrBlank() -> ThumbnailBackgroundSource.CUSTOM_IMAGE
            else -> ThumbnailBackgroundSource.STUDIO_GRADIENT
        }
        val preferredAspect = when {
            _timelineEditorState.value.isOpen &&
                _timelineEditorState.value.canvasRatio == CanvasAspectRatio.RATIO_9_16 -> {
                ThumbnailAspectRatio.REELS_9_16
            }
            _timelineEditorState.value.isOpen &&
                _timelineEditorState.value.canvasRatio == CanvasAspectRatio.RATIO_1_1 -> {
                ThumbnailAspectRatio.SQUARE_1_1
            }
            _timelineEditorState.value.isOpen &&
                _timelineEditorState.value.canvasRatio == CanvasAspectRatio.RATIO_4_5 -> {
                ThumbnailAspectRatio.FEED_4_5
            }
            kit?.platform == SocialPlatformPreset.TIKTOK_REELS -> {
                ThumbnailAspectRatio.REELS_9_16
            }
            kit?.platform == SocialPlatformPreset.FACEBOOK_RECAP -> {
                ThumbnailAspectRatio.FEED_4_5
            }
            else -> current.aspectRatio
        }

        _thumbnailMakerState.value = current.copy(
            isOpen = true,
            aspectRatio = preferredAspect,
            backgroundSource = defaultBgSource,
            sourceVideoUri = sourceUri,
            videoDurationMs = durationMs,
            frameTimestampMs = targetTimestamp,
            headlineText = current.headlineText.ifBlank { suggestions.firstOrNull().orEmpty() },
            channelTag = current.channelTag.ifBlank { watermark.text.ifBlank { "@MiniRecap" } },
            logoUriString = watermark.logoUriString,
            font = _timelineEditorState.value.subtitleStyle.font,
            aiSuggestions = suggestions,
            saveState = DeviceSaveState.Idle,
        )

        if (sourceUri != null && defaultBgSource == ThumbnailBackgroundSource.VIDEO_FRAME) {
            captureThumbnailFrameInternal(sourceUri, targetTimestamp, debounceMs = 0L)
        }
    }

    fun closeThumbnailMaker() {
        thumbnailFrameJob?.cancel()
        _thumbnailMakerState.update { it.copy(isOpen = false) }
    }

    fun updateThumbnailState(transform: (ThumbnailMakerState) -> ThumbnailMakerState) {
        _thumbnailMakerState.update { current ->
            transform(current).copy(saveState = DeviceSaveState.Idle)
        }
    }

    fun selectThumbnailBackgroundSource(source: ThumbnailBackgroundSource) {
        val current = _thumbnailMakerState.value
        _thumbnailMakerState.update {
            it.copy(
                backgroundSource = source,
                saveState = DeviceSaveState.Idle,
            )
        }
        if (source == ThumbnailBackgroundSource.VIDEO_FRAME) {
            val uri = current.sourceVideoUri ?: return
            if (current.capturedFrameBitmap == null) {
                captureThumbnailFrameInternal(uri, current.frameTimestampMs, debounceMs = 0L)
            }
        }
    }

    fun scrubThumbnailFrame(timestampMs: Long) {
        val current = _thumbnailMakerState.value
        val maxMs = current.videoDurationMs.coerceAtLeast(1_000L)
        val clamped = timestampMs.coerceIn(0L, maxMs)
        _thumbnailMakerState.update {
            it.copy(
                backgroundSource = ThumbnailBackgroundSource.VIDEO_FRAME,
                frameTimestampMs = clamped,
                saveState = DeviceSaveState.Idle,
            )
        }
        val uri = current.sourceVideoUri ?: return
        captureThumbnailFrameInternal(uri, clamped, debounceMs = 110L)
    }

    fun selectThumbnailCustomImageUri(uri: Uri) {
        _thumbnailMakerState.update {
            it.copy(
                backgroundSource = ThumbnailBackgroundSource.CUSTOM_IMAGE,
                customImageUriString = uri.toString(),
                saveState = DeviceSaveState.Idle,
            )
        }
    }

    fun generateAiThumbnailHeadlines() {
        if (_thumbnailMakerState.value.isGeneratingSuggestions) return
        val app = getApplication<Application>()
        val result = (_uiState.value as? RecapUiState.Success)?.result
        val kit = (_socialKitState.value as? SocialKitUiState.Ready)?.kit
        val sourceTitle = _selectedVideo.value?.displayName
            ?: result?.sourceTitle
            ?: _timelineEditorState.value.sourceTitle
        val baseSuggestions = ThumbnailCoverEngine.buildDefaultHeadlineSuggestions(
            sourceTitle = sourceTitle,
            kit = kit,
            paragraphs = result?.paragraphs.orEmpty(),
        )

        if (!hasAnyAiBackend()) {
            _thumbnailMakerState.update { it.copy(aiSuggestions = baseSuggestions) }
            return
        }

        val targetLang = result?.targetLanguage ?: _targetLanguage.value
        val scriptContext = (result?.fullScript ?: _textInput.value).take(1400)
        val prompt = buildString {
            appendLine("Create 5 short, high-CTR video thumbnail cover headlines for this video recap.")
            appendLine("Language rule: ${targetLang.spokenRule}")
            appendLine("Constraints: Maximum 6 words per headline, super punchy, no numbering, one headline per line.")
            appendLine("Title: $sourceTitle")
            if (scriptContext.isNotBlank()) {
                appendLine("Context: $scriptContext")
            }
        }

        viewModelScope.launch(vmExceptionHandler) {
            _thumbnailMakerState.update { it.copy(isGeneratingSuggestions = true) }
            runCatching {
                val raw = executeTextWithGeminiPool(
                    userPrompt = prompt,
                    style = GeminiTextGenerationStyle.RECAP_SCRIPT,
                    contextText = null,
                    rawMode = true,
                ).first
                raw.lineSequence()
                    .map { line ->
                        line.trim()
                            .replace(Regex("^[-*•\\d.)\\s]+"), "")
                            .trim('"', '\'', '`')
                    }
                    .map(ThumbnailCoverEngine::sanitizeHeadline)
                    .filter { it.length >= 4 }
                    .distinct()
                    .take(6)
                    .toList()
            }.onSuccess { aiLines ->
                val merged = (aiLines + baseSuggestions).distinct().take(6)
                _thumbnailMakerState.update {
                    it.copy(
                        aiSuggestions = merged.ifEmpty { baseSuggestions },
                        isGeneratingSuggestions = false,
                    )
                }
            }.onFailure { e ->
                Log.w(TAG, "AI thumbnail headline suggestions failed, using fallback", e)
                _thumbnailMakerState.update {
                    it.copy(
                        aiSuggestions = baseSuggestions,
                        isGeneratingSuggestions = false,
                    )
                }
                val msg = if (GeminiRecapAiRepository.isGeoLocationBlockedError(e)) {
                    app.getString(R.string.err_gemini_geo_blocked)
                } else {
                    e.message ?: app.getString(R.string.err_processing_failed)
                }
                _snackbarEvents.tryEmit(msg)
            }
        }
    }

    fun saveThumbnailToGallery() {
        val state = _thumbnailMakerState.value
        if (state.saveState is DeviceSaveState.Saving) return
        val app = getApplication<Application>()

        viewModelScope.launch(vmExceptionHandler) {
            _thumbnailMakerState.update {
                it.copy(
                    saveState = DeviceSaveState.Saving(
                        targetLabel = app.getString(R.string.save_in_progress_label),
                        progress = 0.1f,
                        bytesCopied = 0L,
                        totalBytes = 0L,
                    )
                )
            }
            runCatching {
                val bitmap = ThumbnailCoverEngine.renderHighResThumbnailBitmap(app, state)
                try {
                    deviceMediaSaver.saveImageBitmapToGallery(
                        bitmap = bitmap,
                        fileName = "mini_recap_cover_${System.currentTimeMillis()}.png",
                        onProgress = { progress, copied, total ->
                            _thumbnailMakerState.update {
                                it.copy(
                                    saveState = DeviceSaveState.Saving(
                                        targetLabel = app.getString(R.string.save_in_progress_label),
                                        progress = progress,
                                        bytesCopied = copied,
                                        totalBytes = total,
                                    )
                                )
                            }
                        },
                    )
                } finally {
                    bitmap.recycle()
                }
            }.onSuccess { location ->
                _thumbnailMakerState.update {
                    it.copy(
                        saveState = DeviceSaveState.Saved(
                            destinationLabel = location.destinationLabel,
                            uriString = location.uriString,
                        )
                    )
                }
                _snackbarEvents.tryEmit(app.getString(R.string.msg_thumbnail_saved_gallery))
            }.onFailure { e ->
                Log.e(TAG, "Failed to save thumbnail to Gallery", e)
                _thumbnailMakerState.update {
                    it.copy(
                        saveState = DeviceSaveState.Failed(
                            e.message ?: app.getString(R.string.err_thumbnail_save_failed)
                        )
                    )
                }
                _snackbarEvents.tryEmit(app.getString(R.string.err_thumbnail_save_failed))
            }
        }
    }

    fun saveThumbnailToUri(targetUri: Uri) {
        val state = _thumbnailMakerState.value
        if (state.saveState is DeviceSaveState.Saving) return
        val app = getApplication<Application>()

        viewModelScope.launch(vmExceptionHandler) {
            _thumbnailMakerState.update {
                it.copy(
                    saveState = DeviceSaveState.Saving(
                        targetLabel = app.getString(R.string.save_in_progress_label),
                        progress = 0.1f,
                        bytesCopied = 0L,
                        totalBytes = 0L,
                    )
                )
            }
            runCatching {
                val bitmap = ThumbnailCoverEngine.renderHighResThumbnailBitmap(app, state)
                try {
                    deviceMediaSaver.saveImageBitmapToUri(
                        bitmap = bitmap,
                        targetUri = targetUri,
                        onProgress = { progress, copied, total ->
                            _thumbnailMakerState.update {
                                it.copy(
                                    saveState = DeviceSaveState.Saving(
                                        targetLabel = "Saving PNG to Device Storage…",
                                        progress = progress,
                                        bytesCopied = copied,
                                        totalBytes = total,
                                    )
                                )
                            }
                        },
                    )
                } finally {
                    bitmap.recycle()
                }
            }.onSuccess { location ->
                _thumbnailMakerState.update {
                    it.copy(
                        saveState = DeviceSaveState.Saved(
                            destinationLabel = location.destinationLabel,
                            uriString = location.uriString,
                        )
                    )
                }
                _snackbarEvents.tryEmit(app.getString(R.string.msg_thumbnail_saved_files))
            }.onFailure { e ->
                Log.e(TAG, "Failed to save thumbnail PNG to SAF Uri", e)
                _thumbnailMakerState.update {
                    it.copy(
                        saveState = DeviceSaveState.Failed(
                            e.message ?: app.getString(R.string.err_thumbnail_save_failed)
                        )
                    )
                }
                _snackbarEvents.tryEmit(app.getString(R.string.err_thumbnail_save_failed))
            }
        }
    }

    private fun captureThumbnailFrameInternal(
        videoUri: Uri,
        timestampMs: Long,
        debounceMs: Long,
    ) {
        val app = getApplication<Application>()
        thumbnailFrameJob?.cancel()
        thumbnailFrameJob = viewModelScope.launch(vmExceptionHandler) {
            if (debounceMs > 0L) delay(debounceMs)
            _thumbnailMakerState.update { it.copy(isCapturingFrame = true) }
            val captured = ThumbnailCoverEngine.captureVideoFrame(
                context = app,
                videoUri = videoUri,
                timestampMs = timestampMs,
            )
            _thumbnailMakerState.update {
                it.copy(
                    capturedFrameBitmap = captured ?: it.capturedFrameBitmap,
                    isCapturingFrame = false,
                )
            }
        }
    }

    // -------------------------------------------------------------------------
    // Dedicated Episode / Part Splitter Studio (2-Hour Long Video Part Picker)
    // -------------------------------------------------------------------------

    private fun rebuildSplitterPartsForState(
        totalDurationMs: Long,
        splitMode: SplitterSplitMode,
        chunkDurationSec: Int,
        targetPartCount: Int,
    ): List<VideoSplitPart> {
        if (totalDurationMs <= 0L) return emptyList()
        return when (splitMode) {
            SplitterSplitMode.BY_PART_COUNT -> VideoPartSplitterEngine.buildPartsByCount(
                totalDurationMs = totalDurationMs,
                targetPartCount = targetPartCount,
            )
            SplitterSplitMode.BY_DURATION -> VideoPartSplitterEngine.buildPartsByDurationMs(
                totalDurationMs = totalDurationMs,
                partDurationMs = chunkDurationSec.coerceIn(30, 1800) * 1000L,
            )
        }
    }

    fun openEpisodeSplitter() {
        val app = getApplication<Application>()
        val picked = _selectedVideo.value
        val readyUrlMeta = (_urlInspectionState.value as? UrlInspectionState.Ready)?.metadata
        val totalMs = when {
            picked != null && picked.durationMs > 0L -> picked.durationMs
            readyUrlMeta?.durationMs != null && readyUrlMeta.durationMs > 0L -> readyUrlMeta.durationMs
            else -> 0L
        }
        val sourceTitle = picked?.displayName
            ?: readyUrlMeta?.title
            ?: ""
        val urlPlayable = if (picked == null) readyUrlMeta?.playableVideoUrl else null
        val resolvedUri = when {
            picked != null -> picked.uri
            !urlPlayable.isNullOrBlank() -> {
                val cached = UrlVideoDownloader.cacheFileForUrl(app, urlPlayable)
                if (UrlVideoDownloader.isLikelyValidCachedVideoFile(cached)) Uri.fromFile(cached) else Uri.parse(urlPlayable)
            }
            else -> null
        }

        val currentState = _episodeSplitterState.value
        val chunkMins = currentState.chunkMinutes.coerceIn(1, 90)
        val builtParts = rebuildSplitterPartsForState(
            totalDurationMs = totalMs,
            splitMode = currentState.splitMode,
            chunkDurationSec = currentState.chunkDurationSec,
            targetPartCount = currentState.targetPartCount,
        )
        val defaultSelection = currentState.selectedPartNumbers
            .filter { num -> builtParts.any { it.partNumber == num } }
            .toSet()
            .ifEmpty { if (builtParts.isNotEmpty()) setOf(1) else emptySet() }

        _episodeSplitterState.value = currentState.copy(
            isOpen = true,
            sourceTitle = sourceTitle,
            sourceVideoUri = resolvedUri,
            sourceUrl = readyUrlMeta?.url ?: _videoUrl.value,
            playableStreamUrl = urlPlayable,
            playableStreamHeaders = readyUrlMeta?.playableVideoHeaders.orEmpty(),
            videoThumbnailUrl = readyUrlMeta?.thumbnailUrl,
            urlSourceKind = if (picked == null) readyUrlMeta?.sourceKind else null,
            isDownloadingSourceVideo = false,
            sourceDownloadProgress = 0f,
            totalDurationMs = totalMs,
            chunkMinutes = chunkMins,
            parts = builtParts,
            selectedPartNumbers = defaultSelection,
            targetLanguage = _targetLanguage.value,
            errorMessage = null,
            previewTarget = null,
            saveState = DeviceSaveState.Idle,
            savedSessions = savedLongVideoRepository.sessions.value,
        )
    }

    fun selectTimelineExportResolution(preset: ExportResolutionPreset) {
        _timelineEditorState.update { it.copy(exportResolutionPreset = preset) }
        val shield = copyrightShieldStore.state.value
        if (shield.aiSuperResEnabled) {
            val mappedUpscale = when (preset) {
                ExportResolutionPreset.HD_720P -> VideoUpscaleTarget.NATIVE
                ExportResolutionPreset.FULL_HD_1080P -> VideoUpscaleTarget.FULL_HD_1080P
                ExportResolutionPreset.QHD_1440P -> VideoUpscaleTarget.QHD_2K
                ExportResolutionPreset.UHD_4K -> VideoUpscaleTarget.UHD_4K
            }
            if (shield.upscaleTarget != mappedUpscale) {
                copyrightShieldStore.update { it.copy(upscaleTarget = mappedUpscale) }
                _timelineEditorState.update { it.copy(copyrightShield = copyrightShieldStore.state.value) }
            }
        }
    }

    private fun saveCurrentSplitterSession(
        title: String,
        sourceUri: Uri?,
        sourceUrl: String,
        playableStreamUrl: String?,
        durationMs: Long,
        splitMode: SplitterSplitMode,
        chunkMinutes: Int,
        chunkDurationSec: Int,
        targetPartCount: Int,
        partsCount: Int,
    ) {
        if (durationMs <= 0L || (sourceUri == null && sourceUrl.isBlank())) return
        val keyBase = sourceUri?.toString()?.takeIf { it.isNotBlank() } ?: sourceUrl
        val sessionId = keyBase.hashCode().toUInt().toString(16)
        val existing = savedLongVideoRepository.getSession(sessionId)
        val session = SavedLongVideoSession(
            id = sessionId,
            title = title.ifBlank { existing?.title ?: "Long Video" },
            sourceUriString = sourceUri?.toString() ?: existing?.sourceUriString,
            sourceUrl = sourceUrl.ifBlank { existing?.sourceUrl.orEmpty() },
            playableStreamUrl = playableStreamUrl ?: existing?.playableStreamUrl,
            durationMs = durationMs,
            splitMode = splitMode,
            chunkMinutes = chunkMinutes,
            chunkDurationSec = chunkDurationSec,
            targetPartCount = targetPartCount,
            totalPartsCount = partsCount,
            completedPartNumbers = existing?.completedPartNumbers.orEmpty(),
            lastUpdatedMs = System.currentTimeMillis(),
        )
        val updated = savedLongVideoRepository.upsertSession(session)
        _episodeSplitterState.update {
            it.copy(
                savedSessions = updated,
                activeSessionId = sessionId,
            )
        }
    }

    fun openSavedLongVideoSession(session: SavedLongVideoSession) {
        val builtParts = rebuildSplitterPartsForState(
            totalDurationMs = session.durationMs,
            splitMode = session.splitMode,
            chunkDurationSec = session.chunkDurationSec,
            targetPartCount = session.targetPartCount,
        )
        val restoredUri = session.sourceUriString?.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
        val nextPart = session.nextPartNumber.coerceIn(1, builtParts.size.coerceAtLeast(1))
        val completedMap = session.completedPartNumbers.associateWith { setOf(DashboardTool.RECAP) }
        _episodeSplitterState.update { curr ->
            curr.copy(
                isOpen = true,
                activeSessionId = session.id,
                sourceTitle = session.title,
                sourceVideoUri = restoredUri,
                sourceUrl = session.sourceUrl,
                playableStreamUrl = session.playableStreamUrl,
                totalDurationMs = session.durationMs,
                splitMode = session.splitMode,
                chunkMinutes = session.chunkMinutes,
                chunkDurationSec = session.chunkDurationSec,
                targetPartCount = session.targetPartCount,
                parts = builtParts,
                selectedPartNumbers = if (builtParts.isNotEmpty()) setOf(nextPart) else emptySet(),
                completedPartTools = completedMap,
                savedSessions = savedLongVideoRepository.sessions.value,
                errorMessage = null,
                previewTarget = null,
                saveState = DeviceSaveState.Idle,
            )
        }
    }

    fun deleteSavedLongVideoSession(sessionId: String) {
        val updated = savedLongVideoRepository.deleteSession(sessionId)
        _episodeSplitterState.update { curr ->
            curr.copy(
                savedSessions = updated,
                activeSessionId = if (curr.activeSessionId == sessionId) null else curr.activeSessionId,
            )
        }
    }

    fun closeEpisodeSplitter() {
        splitterThumbJob?.cancel()
        _episodeSplitterState.update { it.copy(isOpen = false, previewTarget = null) }
    }

    fun onVideoPickedForSplitter(uri: Uri) {
        val app = getApplication<Application>()
        viewModelScope.launch(vmExceptionHandler) {
            _episodeSplitterState.update {
                it.copy(
                    isInspectingSource = true,
                    errorMessage = null,
                    exportedCutFilePath = null,
                    batchSeparateParts = emptyList(),
                    previewTarget = null,
                    saveState = DeviceSaveState.Idle,
                    playableStreamUrl = null,
                    playableStreamHeaders = emptyMap(),
                    videoThumbnailUrl = null,
                    urlSourceKind = null,
                    isDownloadingSourceVideo = false,
                    sourceDownloadProgress = 0f,
                    isFullUrlVideoSavedToPhone = false,
                )
            }
            when (val inspection = metadataReader.inspect(uri)) {
                is VideoInspectionResult.Valid -> {
                    val info = inspection.info
                    _selectedVideo.value = info
                    pendingSplitterClips = emptyList()
                    val curr = _episodeSplitterState.value
                    val parts = rebuildSplitterPartsForState(
                        totalDurationMs = info.durationMs,
                        splitMode = curr.splitMode,
                        chunkDurationSec = curr.chunkDurationSec,
                        targetPartCount = curr.targetPartCount,
                    )
                    val shouldAutoPeakCut = curr.autoRunPeakCutPending
                    _episodeSplitterState.update {
                        it.copy(
                            sourceTitle = info.displayName,
                            sourceVideoUri = info.uri,
                            totalDurationMs = info.durationMs,
                            parts = parts,
                            partThumbnails = emptyMap(),
                            selectedPartNumbers = if (parts.isNotEmpty()) setOf(1) else emptySet(),
                            isInspectingSource = false,
                            autoRunPeakCutPending = false,
                            errorMessage = null,
                        )
                    }
                    saveCurrentSplitterSession(
                        title = _episodeSplitterState.value.sourceTitle.ifBlank { info.displayName },
                        sourceUri = info.uri,
                        sourceUrl = "",
                        playableStreamUrl = null,
                        durationMs = info.durationMs,
                        splitMode = curr.splitMode,
                        chunkMinutes = curr.chunkMinutes,
                        chunkDurationSec = curr.chunkDurationSec,
                        targetPartCount = curr.targetPartCount,
                        partsCount = parts.size,
                    )
                    if (shouldAutoPeakCut) {
                        scanSplitterPeakCut()
                    }
                }
                is VideoInspectionResult.TooLong -> {
                    val formatted = SrtFormatter.formatDurationReadable(inspection.durationMs)
                    _episodeSplitterState.update {
                        it.copy(
                            isInspectingSource = false,
                            errorMessage = app.getString(R.string.err_video_too_long, formatted),
                        )
                    }
                }
                VideoInspectionResult.Unreadable -> {
                    _episodeSplitterState.update {
                        it.copy(
                            isInspectingSource = false,
                            errorMessage = app.getString(R.string.err_video_unreadable),
                        )
                    }
                }
            }
        }
    }

    fun updateSplitterUrl(url: String) {
        _episodeSplitterState.update { it.copy(sourceUrl = url, errorMessage = null) }
    }

    fun inspectUrlForSplitter() {
        val app = getApplication<Application>()
        val trimmed = normalizeUrlOrNull(_episodeSplitterState.value.sourceUrl)
        if (trimmed == null) {
            _episodeSplitterState.update {
                it.copy(errorMessage = app.getString(R.string.err_invalid_url))
            }
            return
        }
        _episodeSplitterState.update { it.copy(sourceUrl = trimmed, errorMessage = null) }
        val lang = _episodeSplitterState.value.targetLanguage
        viewModelScope.launch(vmExceptionHandler) {
            _episodeSplitterState.update {
                it.copy(
                    isInspectingSource = true,
                    errorMessage = null,
                    exportedCutFilePath = null,
                    batchSeparateParts = emptyList(),
                    previewTarget = null,
                    isDownloadingSourceVideo = false,
                    sourceDownloadProgress = 0f,
                    isFullUrlVideoSavedToPhone = false,
                )
            }
            runCatching {
                urlExtractor.extract(trimmed, preferredLanguage = lang)
            }.onSuccess { meta ->
                _videoUrl.value = trimmed
                _urlInspectionState.value = UrlInspectionState.Ready(meta)
                val resolvedStreamUrl = meta.playableVideoUrl?.takeIf { it.isNotBlank() }
                val cachedLocal = resolvedStreamUrl?.let { stream ->
                    UrlVideoDownloader.cacheFileForUrl(app, stream)
                        .takeIf { UrlVideoDownloader.isLikelyValidCachedVideoFile(it) }
                }
                val streamUri = when {
                    cachedLocal != null -> Uri.fromFile(cachedLocal)
                    resolvedStreamUrl != null -> Uri.parse(resolvedStreamUrl)
                    else -> null
                }
                val resolvedDuration = (meta.durationMs?.takeIf { it > 0L }
                    ?: LongFormRecapEngine.estimateTextDurationMs(meta.captionText.orEmpty(), 600_000L))
                val curr = _episodeSplitterState.value
                val parts = rebuildSplitterPartsForState(
                    totalDurationMs = resolvedDuration,
                    splitMode = curr.splitMode,
                    chunkDurationSec = curr.chunkDurationSec,
                    targetPartCount = curr.targetPartCount,
                )
                val noStreamWarning = if (streamUri == null) {
                    app.getString(R.string.splitter_url_no_playable_stream)
                } else {
                    null
                }
                val shouldAutoPeakCut = curr.autoRunPeakCutPending
                _episodeSplitterState.update {
                    it.copy(
                        sourceTitle = meta.title.ifBlank { trimmed },
                        sourceVideoUri = streamUri,
                        playableStreamUrl = resolvedStreamUrl,
                        playableStreamHeaders = meta.playableVideoHeaders,
                        videoThumbnailUrl = meta.thumbnailUrl,
                        urlSourceKind = meta.sourceKind,
                        totalDurationMs = resolvedDuration,
                        parts = parts,
                        partThumbnails = emptyMap(),
                        selectedPartNumbers = if (parts.isNotEmpty()) setOf(1) else emptySet(),
                        isInspectingSource = false,
                        autoRunPeakCutPending = false,
                        errorMessage = noStreamWarning,
                    )
                }
                saveCurrentSplitterSession(
                    title = meta.title.ifBlank { trimmed },
                    sourceUri = streamUri,
                    sourceUrl = trimmed,
                    playableStreamUrl = resolvedStreamUrl,
                    durationMs = resolvedDuration,
                    splitMode = curr.splitMode,
                    chunkMinutes = curr.chunkMinutes,
                    chunkDurationSec = curr.chunkDurationSec,
                    targetPartCount = curr.targetPartCount,
                    partsCount = parts.size,
                )
                if (streamUri != null && noStreamWarning == null) {
                    _snackbarEvents.tryEmit(app.getString(R.string.splitter_url_video_ready))
                    if (shouldAutoPeakCut) {
                        scanSplitterPeakCut()
                    }
                }
            }.onFailure { e ->
                _episodeSplitterState.update {
                    it.copy(
                        isInspectingSource = false,
                        errorMessage = e.message?.takeIf { m -> m.isNotBlank() }
                            ?: app.getString(R.string.url_extract_failed),
                    )
                }
            }
        }
    }

    fun setSplitterSplitMode(mode: SplitterSplitMode) {
        val current = _episodeSplitterState.value
        if (current.splitMode == mode) return
        val rebuilt = rebuildSplitterPartsForState(
            totalDurationMs = current.totalDurationMs,
            splitMode = mode,
            chunkDurationSec = current.chunkDurationSec,
            targetPartCount = current.targetPartCount,
        )
        _episodeSplitterState.update {
            it.copy(
                splitMode = mode,
                parts = rebuilt,
                partThumbnails = emptyMap(),
                selectedPartNumbers = if (rebuilt.isNotEmpty()) setOf(1) else emptySet(),
                exportedCutFilePath = null,
                batchSeparateParts = emptyList(),
                previewTarget = null,
                saveState = DeviceSaveState.Idle,
            )
        }
    }

    fun setSplitterTargetPartCount(partCount: Int) {
        val safeCount = partCount.coerceIn(2, 120)
        val current = _episodeSplitterState.value
        val rebuilt = if (current.totalDurationMs > 0L) {
            VideoPartSplitterEngine.buildPartsByCount(current.totalDurationMs, safeCount)
        } else {
            emptyList()
        }
        _episodeSplitterState.update {
            it.copy(
                splitMode = SplitterSplitMode.BY_PART_COUNT,
                targetPartCount = safeCount,
                parts = rebuilt,
                partThumbnails = emptyMap(),
                selectedPartNumbers = if (rebuilt.isNotEmpty()) setOf(1) else emptySet(),
                exportedCutFilePath = null,
                batchSeparateParts = emptyList(),
                previewTarget = null,
                saveState = DeviceSaveState.Idle,
            )
        }
    }

    fun setSplitterChunkMinutes(minutes: Int) {
        val safeMinutes = minutes.coerceIn(1, 90)
        _chunkWindowMinutes.value = safeMinutes
        val current = _episodeSplitterState.value
        val rebuilt = if (current.totalDurationMs > 0L) {
            VideoPartSplitterEngine.buildParts(current.totalDurationMs, safeMinutes)
        } else {
            emptyList()
        }
        _episodeSplitterState.update {
            it.copy(
                splitMode = SplitterSplitMode.BY_DURATION,
                chunkMinutes = safeMinutes,
                chunkDurationSec = safeMinutes * 60,
                parts = rebuilt,
                partThumbnails = emptyMap(),
                selectedPartNumbers = if (rebuilt.isNotEmpty()) setOf(1) else emptySet(),
                exportedCutFilePath = null,
                batchSeparateParts = emptyList(),
                previewTarget = null,
                saveState = DeviceSaveState.Idle,
            )
        }
    }

    fun setSplitterChunkDurationSec(seconds: Int) {
        val safeSec = seconds.coerceIn(30, 5400)
        val approxMin = (safeSec / 60).coerceAtLeast(1)
        _chunkWindowMinutes.value = approxMin
        val current = _episodeSplitterState.value
        val rebuilt = if (current.totalDurationMs > 0L) {
            VideoPartSplitterEngine.buildPartsByDurationMs(current.totalDurationMs, safeSec * 1000L)
        } else {
            emptyList()
        }
        _episodeSplitterState.update {
            it.copy(
                splitMode = SplitterSplitMode.BY_DURATION,
                chunkMinutes = approxMin,
                chunkDurationSec = safeSec,
                parts = rebuilt,
                partThumbnails = emptyMap(),
                selectedPartNumbers = if (rebuilt.isNotEmpty()) setOf(1) else emptySet(),
                exportedCutFilePath = null,
                batchSeparateParts = emptyList(),
                previewTarget = null,
                saveState = DeviceSaveState.Idle,
            )
        }
    }

    fun updateSplitterSourceTitle(title: String) {
        _episodeSplitterState.update { it.copy(sourceTitle = title) }
    }

    fun scanSplitterPeakCut() {
        val app = getApplication<Application>()
        val state = _episodeSplitterState.value
        if (!state.hasPlayableSource) {
            _episodeSplitterState.update {
                it.copy(peakCutError = app.getString(R.string.splitter_peakcut_no_video_msg))
            }
            return
        }
        if (state.isScanningPeakCut) return

        viewModelScope.launch(vmExceptionHandler) {
            _episodeSplitterState.update { it.copy(isScanningPeakCut = true, peakCutError = null) }
            runCatching {
                val localUri = ensureLocalSplitterVideoUri()
                val refreshed = _episodeSplitterState.value
                val durationMs = refreshed.totalDurationMs.coerceAtLeast(20_000L)
                val audioBuckets = withContext(Dispatchers.IO) {
                    AutoHighlightEngine.scanVideoAudioEnergyBuckets(
                        context = app,
                        videoUri = localUri,
                        durationMsHint = durationMs,
                        bucketCount = 48,
                    )
                }
                withContext(Dispatchers.Default) {
                    AutoHighlightEngine.detectHighlights(
                        cues = emptyList(),
                        paragraphs = emptyList(),
                        totalDurationMs = durationMs,
                        audioBuckets = audioBuckets,
                        clipLength = HighlightClipLength.RECAP_45S,
                        maxCount = 5,
                    )
                }
            }.onSuccess { moments ->
                _episodeSplitterState.update {
                    it.copy(
                        isScanningPeakCut = false,
                        peakCutMoments = moments,
                        peakCutError = if (moments.isEmpty()) app.getString(R.string.splitter_peakcut_empty_msg) else null,
                    )
                }
                if (moments.isNotEmpty()) {
                    _snackbarEvents.tryEmit(app.getString(R.string.splitter_peakcut_found_msg, moments.size))
                }
            }.onFailure { e ->
                _episodeSplitterState.update {
                    it.copy(
                        isScanningPeakCut = false,
                        peakCutError = e.message?.takeIf { m -> m.isNotBlank() }
                            ?: app.getString(R.string.splitter_peakcut_empty_msg),
                    )
                }
            }
        }
    }

    fun previewSplitterPeakCutMoment(moment: HighlightMoment) {
        val state = _episodeSplitterState.value
        val fallbackUri = state.sourceVideoUri ?: state.playableStreamUrl?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
            ?: return
        val headers = if (fallbackUri.scheme?.startsWith("http", ignoreCase = true) == true) {
            state.playableStreamHeaders
        } else {
            emptyMap()
        }
                val timeRange = "${SrtFormatter.formatDurationReadable(moment.startMs)} – ${SrtFormatter.formatDurationReadable(moment.endMs)}"
        _episodeSplitterState.update {
            it.copy(
                previewTarget = SplitterPreviewTarget(
                    partNumber = 0,
                    title = "${moment.titleMm} ($timeRange)",
                    startMs = moment.startMs,
                    endMs = moment.endMs,
                    exportedFilePath = null,
                    sourceUri = fallbackUri,
                    sourceHeaders = headers,
                )
            )
        }
    }

    fun downloadSplitterPeakCutMoment(moment: HighlightMoment) {
        val app = getApplication<Application>()
        val state = _episodeSplitterState.value
        if (!state.hasPlayableSource) {
            _episodeSplitterState.update {
                it.copy(peakCutError = app.getString(R.string.splitter_peakcut_no_video_msg))
            }
            return
        }
        if (state.isExportingCutParts || state.isBatchExportingSeparate || state.isDownloadingSourceVideo) return

        viewModelScope.launch(vmExceptionHandler) {
            _episodeSplitterState.update { it.copy(isExportingCutParts = true, cutExportProgress = 0.08f, errorMessage = null) }
            runCatching {
                val uri = ensureLocalSplitterVideoUri()
                val timeRange = "${SrtFormatter.formatDurationReadable(moment.startMs)} – ${SrtFormatter.formatDurationReadable(moment.endMs)}"
                val pseudoPart = VideoSplitPart(
                    partNumber = 1,
                    startMs = moment.startMs,
                    endMs = moment.endMs,
                    label = timeRange,
                )
                val syncEnv = _syncConfig.value
                val planned = BatchSplitExportPlanner.planSeparateSplitterParts(
                    sourceTitle = state.sourceTitle,
                    sourceUri = uri,
                    selectedParts = listOf(pseudoPart),
                    disclaimerConfig = disclaimerStore.state.value,
                    watermarkConfig = watermarkStore.state.value,
                    hardsubMask = hardsubMaskStore.state.value,
                    bgmConfig = bgmStore.state.value,
                    copyrightShield = copyrightShieldStore.state.value,
                    includePartBadge = false,
                    originalAudioEnvelope = com.example.model.OriginalAudioEnvelopeConfig(
                        duckOriginalAudio = false,
                        backgroundBoostEnabled = false,
                        originalPitchShift = syncEnv.originalPitchShift,
                        antiFingerprintEqEnabled = syncEnv.antiFingerprintEqEnabled,
                    ),
                    exportResolutionPreset = _timelineEditorState.value.exportResolutionPreset,
                ).firstOrNull() ?: throw IllegalStateException("Unable to plan clip")

                val outFile = timelineVideoExporter.exportTimelineVideo(
                    state = planned.editorState,
                    outputFilePrefix = "mini_recap_peakcut_${moment.startMs}",
                    onProgress = { p ->
                        _episodeSplitterState.update { it.copy(cutExportProgress = p) }
                    },
                )
                deviceMediaSaver.saveVideoToGallery(
                    sourceFile = outFile,
                    fileName = "mini_recap_peakcut_${System.currentTimeMillis()}.mp4",
                    onProgress = { _, _, _ -> },
                )
            }.onSuccess {
                _episodeSplitterState.update { it.copy(isExportingCutParts = false, cutExportProgress = 1f) }
                _snackbarEvents.tryEmit(app.getString(R.string.msg_splitter_saved_gallery))
            }.onFailure { e ->
                _episodeSplitterState.update {
                    it.copy(
                        isExportingCutParts = false,
                        errorMessage = e.message ?: app.getString(R.string.msg_mp4_save_failed),
                    )
                }
            }
        }
    }

    fun recapSplitterPeakCutMoment(moment: HighlightMoment) {
        val state = _episodeSplitterState.value
        val timeRange = "${SrtFormatter.formatDurationReadable(moment.startMs)} – ${SrtFormatter.formatDurationReadable(moment.endMs)}"
        val window = RecapTimeWindow(
            chunkIndex = 0,
            totalChunks = 1,
            startMs = moment.startMs,
            endMs = moment.endMs,
            label = timeRange,
        )
        val pseudoPart = VideoSplitPart(
            partNumber = 1,
            startMs = moment.startMs,
            endMs = moment.endMs,
            label = timeRange,
        )
        val uri = state.sourceVideoUri
        if (uri != null && uri.scheme?.startsWith("http", ignoreCase = true) != true) {
            pendingSplitterClips = VideoPartSplitterEngine.buildTimelineClipsFromParts(uri, listOf(pseudoPart))
            _inputMode.value = InputMode.FILE
        } else if (state.sourceUrl.isNotBlank()) {
            pendingSplitterClips = emptyList()
            _videoUrl.value = state.sourceUrl
            _inputMode.value = InputMode.URL
        }
        _targetLanguage.value = state.targetLanguage
        _activeTool.value = DashboardTool.RECAP
        _selectedTab.value = DashboardTab.HOME
        _cameFromEpisodeSplitter.value = true
        _episodeSplitterState.update { it.copy(isOpen = false, errorMessage = null) }
        startRecap(selectedWindowsOverride = listOf(window))
    }

    fun runSplitterToolForPart(partNumber: Int, tool: DashboardTool) {
        val state = _episodeSplitterState.value
        val part = state.parts.firstOrNull { it.partNumber == partNumber } ?: return
        val windows = VideoPartSplitterEngine.buildSelectedRecapWindows(listOf(part))
        val uri = state.sourceVideoUri
        if (uri != null && uri.scheme?.startsWith("http", ignoreCase = true) != true) {
            pendingSplitterClips = VideoPartSplitterEngine.buildTimelineClipsFromParts(uri, listOf(part))
            _inputMode.value = InputMode.FILE
        } else if (state.sourceUrl.isNotBlank()) {
            pendingSplitterClips = emptyList()
            _videoUrl.value = state.sourceUrl
            _inputMode.value = InputMode.URL
        }

        pendingSplitterPartTool = partNumber to tool
        _cameFromEpisodeSplitter.value = true
        _episodeSplitterState.update { curr ->
            curr.copy(
                selectedPartNumbers = setOf(partNumber),
                isOpen = false,
                errorMessage = null,
            )
        }
        _targetLanguage.value = state.targetLanguage
        _chunkWindowMinutes.value = state.chunkMinutes
        _activeTool.value = tool
        _selectedTab.value = DashboardTab.HOME
        startRecap(selectedWindowsOverride = windows)
    }

    fun toggleSplitterPartBadge(enabled: Boolean) {
        _episodeSplitterState.update { it.copy(addPartBadgeOverlay = enabled) }
    }

    fun selectSplitterTargetLanguage(lang: RecapTargetLanguage) {
        _targetLanguage.value = lang
        _episodeSplitterState.update { it.copy(targetLanguage = lang) }
    }

    fun toggleSplitterPartSelection(partNumber: Int) {
        _episodeSplitterState.update { state ->
            val next = if (partNumber in state.selectedPartNumbers) {
                state.selectedPartNumbers - partNumber
            } else {
                state.selectedPartNumbers + partNumber
            }
            state.copy(
                selectedPartNumbers = next,
                exportedCutFilePath = null,
                saveState = DeviceSaveState.Idle,
                errorMessage = null,
            )
        }
    }

    fun selectSingleSplitterPart(partNumber: Int) {
        _episodeSplitterState.update {
            it.copy(
                selectedPartNumbers = setOf(partNumber),
                exportedCutFilePath = null,
                saveState = DeviceSaveState.Idle,
                errorMessage = null,
            )
        }
    }

    fun selectAllSplitterParts() {
        _episodeSplitterState.update { state ->
            state.copy(
                selectedPartNumbers = state.parts.map { it.partNumber }.toSet(),
                exportedCutFilePath = null,
                saveState = DeviceSaveState.Idle,
                errorMessage = null,
            )
        }
    }

    fun clearSplitterSelection() {
        _episodeSplitterState.update {
            it.copy(
                selectedPartNumbers = emptySet(),
                exportedCutFilePath = null,
                saveState = DeviceSaveState.Idle,
            )
        }
    }

    fun selectFirstThreeSplitterParts() {
        _episodeSplitterState.update { state ->
            state.copy(
                selectedPartNumbers = state.parts.take(3).map { it.partNumber }.toSet(),
                exportedCutFilePath = null,
                saveState = DeviceSaveState.Idle,
                errorMessage = null,
            )
        }
    }

    fun requestSplitterPartThumbnail(partNumber: Int) {
        val state = _episodeSplitterState.value
        val uri = state.sourceVideoUri ?: return
        if (state.partThumbnails.containsKey(partNumber)) return
        val part = state.parts.firstOrNull { it.partNumber == partNumber } ?: return
        val app = getApplication<Application>()
        val headers = if (uri.scheme?.startsWith("http", ignoreCase = true) == true) {
            state.playableStreamHeaders
        } else {
            emptyMap()
        }

        viewModelScope.launch(vmExceptionHandler) {
            val bitmap = VideoPartSplitterEngine.capturePartThumbnail(
                context = app,
                videoUri = uri,
                timestampMs = (part.startMs + 2_000L).coerceAtMost(part.endMs),
                headers = headers,
            )
            if (bitmap != null) {
                _episodeSplitterState.update { curr ->
                    if (curr.sourceVideoUri == uri && !curr.partThumbnails.containsKey(partNumber)) {
                        curr.copy(partThumbnails = curr.partThumbnails + (partNumber to bitmap))
                    } else {
                        curr
                    }
                }
            }
        }
    }

    private suspend fun ensureLocalSplitterVideoUri(): Uri {
        val app = getApplication<Application>()
        val state = _episodeSplitterState.value
        val existingUri = state.sourceVideoUri
        val isRemoteUri = existingUri?.scheme?.startsWith("http", ignoreCase = true) == true
        if (existingUri != null && !isRemoteUri) {
            return existingUri
        }

        val streamUrl = state.playableStreamUrl?.takeIf { it.isNotBlank() }
            ?: existingUri?.takeIf { isRemoteUri }?.toString()
            ?: throw IllegalStateException(app.getString(R.string.err_splitter_no_video_for_cut))

        if (UrlVideoDownloader.isHlsManifestUrl(streamUrl)) {
            throw IllegalStateException(app.getString(R.string.splitter_url_hls_no_cut))
        }

        _episodeSplitterState.update {
            it.copy(
                isDownloadingSourceVideo = true,
                sourceDownloadProgress = 0.02f,
                errorMessage = null,
            )
        }

        try {
            val localFile = UrlVideoDownloader.downloadToCache(
                context = app,
                streamUrl = streamUrl,
                headers = state.playableStreamHeaders,
                onProgress = { progress, _, _ ->
                    _episodeSplitterState.update { it.copy(sourceDownloadProgress = progress) }
                },
            )
            val localUri = Uri.fromFile(localFile)
            val inspected = metadataReader.inspect(localUri)
            if (inspected is VideoInspectionResult.Valid) {
                _selectedVideo.value = inspected.info
                val curr = _episodeSplitterState.value
                val durationChanged = kotlin.math.abs(inspected.info.durationMs - curr.totalDurationMs) > 3_000L
                val updatedParts = if (durationChanged || curr.parts.isEmpty()) {
                    rebuildSplitterPartsForState(
                        totalDurationMs = inspected.info.durationMs,
                        splitMode = curr.splitMode,
                        chunkDurationSec = curr.chunkDurationSec,
                        targetPartCount = curr.targetPartCount,
                    )
                } else {
                    curr.parts
                }
                val validSelection = curr.selectedPartNumbers
                    .filter { num -> updatedParts.any { it.partNumber == num } }
                    .toSet()
                    .ifEmpty { if (updatedParts.isNotEmpty()) setOf(1) else emptySet() }

                _episodeSplitterState.update {
                    it.copy(
                        sourceVideoUri = localUri,
                        totalDurationMs = inspected.info.durationMs,
                        parts = updatedParts,
                        selectedPartNumbers = validSelection,
                        isDownloadingSourceVideo = false,
                        sourceDownloadProgress = 1f,
                    )
                }
            } else {
                _episodeSplitterState.update {
                    it.copy(
                        sourceVideoUri = localUri,
                        isDownloadingSourceVideo = false,
                        sourceDownloadProgress = 1f,
                    )
                }
            }
            return localUri
        } catch (ce: CancellationException) {
            _episodeSplitterState.update {
                it.copy(isDownloadingSourceVideo = false, sourceDownloadProgress = 0f)
            }
            throw ce
        } catch (e: Throwable) {
            _episodeSplitterState.update {
                it.copy(isDownloadingSourceVideo = false, sourceDownloadProgress = 0f)
            }
            throw e
        }
    }

    fun downloadFullSplitterUrlVideoToPhone() {
        val state = _episodeSplitterState.value
        val app = getApplication<Application>()
        if (state.isDownloadingSourceVideo || state.isExportingCutParts || state.isBatchExportingSeparate) return
        if (!state.hasPlayableSource) {
            _episodeSplitterState.update {
                it.copy(errorMessage = app.getString(R.string.err_splitter_no_video_for_cut))
            }
            return
        }

        viewModelScope.launch(vmExceptionHandler) {
            runCatching {
                val localUri = ensureLocalSplitterVideoUri()
                val file = localUri.path?.let { File(it) }?.takeIf { it.exists() }
                    ?: throw IllegalStateException(app.getString(R.string.msg_mp4_save_failed))
                val safeTitle = state.sourceTitle
                    .replace(Regex("""[^A-Za-z0-9._-]"""), "_")
                    .take(40)
                    .ifBlank { "mini_recap_url_video" }
                deviceMediaSaver.saveVideoToGallery(
                    sourceFile = file,
                    fileName = "${safeTitle}_${System.currentTimeMillis()}.mp4",
                    onProgress = { _, _, _ -> },
                )
            }.onSuccess {
                _episodeSplitterState.update {
                    it.copy(
                        isDownloadingSourceVideo = false,
                        sourceDownloadProgress = 1f,
                        isFullUrlVideoSavedToPhone = true,
                        errorMessage = null,
                    )
                }
                _snackbarEvents.tryEmit(app.getString(R.string.splitter_full_video_saved_msg))
            }.onFailure { e ->
                _episodeSplitterState.update {
                    it.copy(
                        isDownloadingSourceVideo = false,
                        errorMessage = e.message ?: app.getString(R.string.msg_mp4_save_failed),
                    )
                }
            }
        }
    }

    fun recapSelectedParts() {
        val state = _episodeSplitterState.value
        val app = getApplication<Application>()
        val chosen = state.selectedParts
        if (chosen.isEmpty()) {
            _episodeSplitterState.update {
                it.copy(errorMessage = app.getString(R.string.err_splitter_no_part_selected))
            }
            return
        }

        val windows = VideoPartSplitterEngine.buildSelectedRecapWindows(chosen)
        val uri = state.sourceVideoUri
        if (uri != null && uri.scheme?.startsWith("http", ignoreCase = true) != true) {
            pendingSplitterClips = VideoPartSplitterEngine.buildTimelineClipsFromParts(uri, chosen)
            _inputMode.value = InputMode.FILE
        } else if (state.sourceUrl.isNotBlank()) {
            pendingSplitterClips = emptyList()
            _videoUrl.value = state.sourceUrl
            _inputMode.value = InputMode.URL
        }

        _targetLanguage.value = state.targetLanguage
        _chunkWindowMinutes.value = state.chunkMinutes
        _activeTool.value = DashboardTool.RECAP
        _selectedTab.value = DashboardTab.HOME
        _cameFromEpisodeSplitter.value = true
        _episodeSplitterState.update { it.copy(isOpen = false, errorMessage = null) }

        startRecap(selectedWindowsOverride = windows)
    }

    fun openSelectedPartsInTimelineEditor() {
        val state = _episodeSplitterState.value
        val app = getApplication<Application>()
        val chosen = state.selectedParts
        if (!state.hasPlayableSource) {
            _episodeSplitterState.update {
                it.copy(errorMessage = app.getString(R.string.err_splitter_no_video_for_cut))
            }
            return
        }
        if (chosen.isEmpty()) {
            _episodeSplitterState.update {
                it.copy(errorMessage = app.getString(R.string.err_splitter_no_part_selected))
            }
            return
        }
        viewModelScope.launch(vmExceptionHandler) {
            runCatching {
                val localUri = ensureLocalSplitterVideoUri()
                val latestChosen = _episodeSplitterState.value.selectedParts.ifEmpty { chosen }
                pendingSplitterClips = VideoPartSplitterEngine.buildTimelineClipsFromParts(localUri, latestChosen)
                _episodeSplitterState.update { it.copy(isOpen = false, errorMessage = null) }
                openTimelineEditor()
            }.onFailure { e ->
                _episodeSplitterState.update {
                    it.copy(errorMessage = e.message ?: app.getString(R.string.err_splitter_no_video_for_cut))
                }
            }
        }
    }

    fun exportSelectedPartsMp4() {
        val state = _episodeSplitterState.value
        val app = getApplication<Application>()
        val chosen = state.selectedParts
        if (!state.hasPlayableSource) {
            _episodeSplitterState.update {
                it.copy(errorMessage = app.getString(R.string.err_splitter_no_video_for_cut))
            }
            return
        }
        if (chosen.isEmpty()) {
            _episodeSplitterState.update {
                it.copy(errorMessage = app.getString(R.string.err_splitter_no_part_selected))
            }
            return
        }
        if (state.isExportingCutParts || state.isBatchExportingSeparate || state.isDownloadingSourceVideo) return

        _episodeSplitterState.update {
            it.copy(
                isExportingCutParts = true,
                cutExportProgress = 0.03f,
                exportedCutFilePath = null,
                usedFastKeyframeCut = false,
                saveState = DeviceSaveState.Idle,
                errorMessage = null,
            )
        }

        ExportJobRegistry.startBackgroundExport(
            context = app,
            title = "Mini Recap • Part Cut Export",
            initialDetail = "Preparing video parts for export…",
            totalParts = 1,
            onCancelled = {
                _episodeSplitterState.update {
                    it.copy(isExportingCutParts = false, cutExportProgress = 0f, isDownloadingSourceVideo = false)
                }
            },
        ) { reporter ->
            var usedFastCut = false
            try {
                val uri = ensureLocalSplitterVideoUri()
                val currentState = _episodeSplitterState.value
                val finalChosen = currentState.selectedParts.ifEmpty { chosen }
                val clips = VideoPartSplitterEngine.buildTimelineClipsFromParts(uri, finalChosen)
                val syncEnv = _syncConfig.value
                val cutState = TimelineEditorState(
                    sourceTitle = currentState.sourceTitle,
                    clips = clips,
                    selectedClipId = clips.firstOrNull()?.id,
                    subtitleCues = emptyList(),
                    disclaimerConfig = disclaimerStore.state.value,
                    watermarkConfig = watermarkStore.state.value,
                    hardsubMask = hardsubMaskStore.state.value,
                    bgmConfig = bgmStore.state.value,
                    originalAudioEnvelope = com.example.model.OriginalAudioEnvelopeConfig(
                        duckOriginalAudio = false,
                        backgroundBoostEnabled = false,
                        originalPitchShift = syncEnv.originalPitchShift,
                        antiFingerprintEqEnabled = syncEnv.antiFingerprintEqEnabled,
                    ),
                    copyrightShield = copyrightShieldStore.state.value,
                    exportResolutionPreset = _timelineEditorState.value.exportResolutionPreset,
                )

                val canAttemptFastCut = currentState.enableFastKeyframeCut &&
                    _turboConfig.value.enableFastKeyframeCut &&
                    FastMp4KeyframeCutter.shouldUseFastCopyCut(cutState)

                val outFile = if (canAttemptFastCut) {
                    val fastResult = runCatching {
                        FastMp4KeyframeCutter.fastCutPartsToMp4(
                            context = app,
                            sourceUri = uri,
                            clips = clips,
                            onProgress = { p ->
                                _episodeSplitterState.update { it.copy(cutExportProgress = p) }
                                reporter.report("Instant Keyframe Cut…", p)
                            },
                        )
                    }
                    if (fastResult.isSuccess) {
                        usedFastCut = true
                        fastResult.getOrThrow()
                    } else {
                        Log.w(TAG, "Fast keyframe cut fallback to Media3 exporter", fastResult.exceptionOrNull())
                        timelineVideoExporter.exportTimelineVideo(cutState) { p ->
                            _episodeSplitterState.update { it.copy(cutExportProgress = p) }
                            reporter.report("Rendering MP4 parts…", p)
                        }
                    }
                } else {
                    timelineVideoExporter.exportTimelineVideo(cutState) { p ->
                        _episodeSplitterState.update { it.copy(cutExportProgress = p) }
                        reporter.report("Rendering MP4 parts…", p)
                    }
                }
                _episodeSplitterState.update {
                    it.copy(
                        isExportingCutParts = false,
                        cutExportProgress = 1f,
                        exportedCutFilePath = outFile.absolutePath,
                        usedFastKeyframeCut = usedFastCut,
                    )
                }
                val msg = if (usedFastCut) {
                    app.getString(R.string.msg_splitter_fastcut_ready)
                } else {
                    app.getString(R.string.msg_splitter_mp4_ready)
                }
                _snackbarEvents.tryEmit(msg)
                msg
            } catch (e: kotlinx.coroutines.CancellationException) {
                _episodeSplitterState.update {
                    it.copy(isExportingCutParts = false, cutExportProgress = 0f, usedFastKeyframeCut = false)
                }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Part splitter MP4 export failed", e)
                val errMsg = e.message ?: app.getString(R.string.err_processing_failed)
                _episodeSplitterState.update {
                    it.copy(
                        isExportingCutParts = false,
                        usedFastKeyframeCut = false,
                        errorMessage = errMsg,
                    )
                }
                throw e
            }
        }
    }

    fun exportSplitterSeparatePartsMp4() {
        val state = _episodeSplitterState.value
        val app = getApplication<Application>()
        val chosen = state.selectedParts
        if (!state.hasPlayableSource) {
            _episodeSplitterState.update {
                it.copy(errorMessage = app.getString(R.string.err_splitter_no_video_for_cut))
            }
            return
        }
        if (chosen.isEmpty()) {
            _episodeSplitterState.update {
                it.copy(errorMessage = app.getString(R.string.err_splitter_no_part_selected))
            }
            return
        }
        if (state.isExportingCutParts || state.isBatchExportingSeparate || state.isDownloadingSourceVideo) return

        val totalPartsHint = chosen.size
        _episodeSplitterState.update {
            it.copy(
                isBatchExportingSeparate = true,
                batchExportProgress = 0.02f,
                batchExportStatusLabel = app.getString(R.string.batch_split_exporting_part, 1, totalPartsHint, 0),
                batchSeparateParts = emptyList(),
                errorMessage = null,
            )
        }

        ExportJobRegistry.startBackgroundExport(
            context = app,
            title = "Mini Recap • Batch Parts ($totalPartsHint MP4s)",
            initialDetail = "Preparing $totalPartsHint separate MP4 parts…",
            totalParts = totalPartsHint,
            onCancelled = {
                _episodeSplitterState.update {
                    it.copy(
                        isBatchExportingSeparate = false,
                        batchExportProgress = 0f,
                        batchExportStatusLabel = "",
                        isDownloadingSourceVideo = false,
                    )
                }
            },
        ) { reporter ->
            try {
                val uri = ensureLocalSplitterVideoUri()
                val currentState = _episodeSplitterState.value
                val finalChosen = currentState.selectedParts.ifEmpty { chosen }
                val syncEnv = _syncConfig.value
                val plannedParts = BatchSplitExportPlanner.planSeparateSplitterParts(
                    sourceTitle = currentState.sourceTitle,
                    sourceUri = uri,
                    selectedParts = finalChosen,
                    disclaimerConfig = disclaimerStore.state.value,
                    watermarkConfig = watermarkStore.state.value,
                    hardsubMask = hardsubMaskStore.state.value,
                    bgmConfig = bgmStore.state.value,
                    copyrightShield = copyrightShieldStore.state.value,
                    includePartBadge = currentState.addPartBadgeOverlay,
                    originalAudioEnvelope = com.example.model.OriginalAudioEnvelopeConfig(
                        duckOriginalAudio = false,
                        backgroundBoostEnabled = false,
                        originalPitchShift = syncEnv.originalPitchShift,
                        antiFingerprintEqEnabled = syncEnv.antiFingerprintEqEnabled,
                    ),
                    exportResolutionPreset = _timelineEditorState.value.exportResolutionPreset,
                )
                val totalParts = plannedParts.size.coerceAtLeast(1)
                val results = mutableListOf<BatchExportedPartItem>()
                plannedParts.forEachIndexed { idx, planned ->
                    val canFastCopy = currentState.enableFastKeyframeCut &&
                        !currentState.addPartBadgeOverlay &&
                        _turboConfig.value.enableFastKeyframeCut &&
                        FastMp4KeyframeCutter.shouldUseFastCopyCut(planned.editorState)

                    val outFile = if (canFastCopy) {
                        val fastRes = runCatching {
                            FastMp4KeyframeCutter.fastCutPartsToMp4(
                                context = app,
                                sourceUri = uri,
                                clips = planned.editorState.clips,
                                onProgress = { p ->
                                    val overall = ((idx + p.coerceIn(0f, 1f)) / totalParts.toFloat()).coerceIn(0f, 1f)
                                    val pct = (p * 100f).toInt().coerceIn(0, 100)
                                    _episodeSplitterState.update {
                                        it.copy(
                                            batchExportProgress = overall,
                                            batchExportStatusLabel = app.getString(
                                                R.string.batch_split_exporting_part,
                                                idx + 1,
                                                totalParts,
                                                pct,
                                            ),
                                        )
                                    }
                                    reporter.report("Part ${planned.partNumber} ($pct%)", overall, idx + 1, totalParts)
                                },
                            )
                        }
                        if (fastRes.isSuccess) {
                            fastRes.getOrThrow()
                        } else {
                            timelineVideoExporter.exportTimelineVideo(
                                state = planned.editorState,
                                outputFilePrefix = "mini_recap_split_part_${planned.partNumber}",
                            ) { p ->
                                val overall = ((idx + p.coerceIn(0f, 1f)) / totalParts.toFloat()).coerceIn(0f, 1f)
                                val pct = (p * 100f).toInt().coerceIn(0, 100)
                                _episodeSplitterState.update {
                                    it.copy(
                                        batchExportProgress = overall,
                                        batchExportStatusLabel = app.getString(
                                            R.string.batch_split_exporting_part,
                                            idx + 1,
                                            totalParts,
                                            pct,
                                        ),
                                    )
                                }
                                reporter.report("Part ${planned.partNumber} ($pct%)", overall, idx + 1, totalParts)
                            }
                        }
                    } else {
                        timelineVideoExporter.exportTimelineVideo(
                            state = planned.editorState,
                            outputFilePrefix = "mini_recap_split_part_${planned.partNumber}",
                        ) { p ->
                            val overall = ((idx + p.coerceIn(0f, 1f)) / totalParts.toFloat()).coerceIn(0f, 1f)
                            val pct = (p * 100f).toInt().coerceIn(0, 100)
                            _episodeSplitterState.update {
                                it.copy(
                                    batchExportProgress = overall,
                                    batchExportStatusLabel = app.getString(
                                        R.string.batch_split_exporting_part,
                                        idx + 1,
                                        totalParts,
                                        pct,
                                    ),
                                )
                            }
                            reporter.report("Part ${planned.partNumber} ($pct%)", overall, idx + 1, totalParts)
                        }
                    }

                    results += BatchExportedPartItem(
                        partNumber = planned.partNumber,
                        totalParts = totalParts,
                        durationMs = planned.durationMs,
                        filePath = outFile.absolutePath,
                    )
                    _episodeSplitterState.update { it.copy(batchSeparateParts = results.toList()) }
                }

                _episodeSplitterState.update {
                    it.copy(
                        isBatchExportingSeparate = false,
                        batchExportProgress = 1f,
                        batchExportStatusLabel = app.getString(R.string.batch_split_ready_title, results.size),
                        batchSeparateParts = results.toList(),
                    )
                }
                val doneMsg = app.getString(R.string.batch_split_ready_title, results.size)
                _snackbarEvents.tryEmit(doneMsg)
                doneMsg
            } catch (e: kotlinx.coroutines.CancellationException) {
                _episodeSplitterState.update {
                    it.copy(isBatchExportingSeparate = false, batchExportProgress = 0f, batchExportStatusLabel = "")
                }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Batch separate part MP4 export failed", e)
                val errMsg = e.message ?: app.getString(R.string.err_processing_failed)
                _episodeSplitterState.update {
                    it.copy(isBatchExportingSeparate = false, errorMessage = errMsg)
                }
                throw e
            }
        }
    }

    fun saveAllSplitterBatchPartsToGallery() {
        val current = _episodeSplitterState.value
        val parts = current.batchSeparateParts
        if (parts.isEmpty() || current.isSavingBatchGallery) return
        val app = getApplication<Application>()

        viewModelScope.launch(vmExceptionHandler) {
            _episodeSplitterState.update {
                it.copy(isSavingBatchGallery = true, batchSaveCompletedCount = 0)
            }
            var savedCount = 0
            val updated = parts.toMutableList()
            for (idx in updated.indices) {
                val item = updated[idx]
                if (item.savedToGallery) {
                    savedCount++
                    continue
                }
                val res = runCatching {
                    deviceMediaSaver.saveVideoToGallery(
                        sourceFile = File(item.filePath),
                        fileName = "mini_recap_part_${item.partNumber}_${System.currentTimeMillis()}.mp4",
                        onProgress = { _, _, _ -> },
                    )
                }
                if (res.isSuccess) {
                    savedCount++
                    updated[idx] = item.copy(savedToGallery = true)
                    _episodeSplitterState.update {
                        it.copy(
                            batchSeparateParts = updated.toList(),
                            batchSaveCompletedCount = savedCount,
                        )
                    }
                }
            }
            _episodeSplitterState.update { it.copy(isSavingBatchGallery = false) }
            if (savedCount > 0) {
                _snackbarEvents.tryEmit(app.getString(R.string.batch_split_saved_all_toast, savedCount))
            } else {
                _snackbarEvents.tryEmit(app.getString(R.string.msg_mp4_save_failed))
            }
        }
    }

    fun previewSplitterPart(partNumber: Int) {
        val state = _episodeSplitterState.value
        val app = getApplication<Application>()
        val exported = state.batchSeparateParts.firstOrNull { it.partNumber == partNumber }
        val part = state.parts.firstOrNull { it.partNumber == partNumber }
        val exportedFile = exported?.filePath?.let { File(it) }?.takeIf { it.exists() }
        val fallbackUri = state.sourceVideoUri ?: state.playableStreamUrl?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
        val headers = if (fallbackUri?.scheme?.startsWith("http", ignoreCase = true) == true) {
            state.playableStreamHeaders
        } else {
            emptyMap()
        }
        if (exportedFile != null) {
            _episodeSplitterState.update {
                it.copy(
                    previewTarget = SplitterPreviewTarget(
                        partNumber = partNumber,
                        title = "Part $partNumber / ${exported.totalParts}",
                        startMs = 0L,
                        endMs = exported.durationMs,
                        exportedFilePath = exportedFile.absolutePath,
                        sourceUri = fallbackUri,
                        sourceHeaders = headers,
                    )
                )
            }
            return
        }
        if (part != null && fallbackUri != null) {
            _episodeSplitterState.update {
                it.copy(
                    previewTarget = SplitterPreviewTarget(
                        partNumber = part.partNumber,
                        title = "Part ${part.partNumber} (${part.label})",
                        startMs = part.startMs,
                        endMs = part.endMs,
                        exportedFilePath = null,
                        sourceUri = fallbackUri,
                        sourceHeaders = headers,
                    )
                )
            }
            return
        }
        _episodeSplitterState.update {
            it.copy(errorMessage = app.getString(R.string.err_splitter_no_video_for_cut))
        }
    }

    fun previewSplitterBatchExportedPart(item: BatchExportedPartItem) {
        _episodeSplitterState.update { state ->
            state.copy(
                previewTarget = SplitterPreviewTarget(
                    partNumber = item.partNumber,
                    title = "Part ${item.partNumber} / ${item.totalParts}",
                    startMs = 0L,
                    endMs = item.durationMs,
                    exportedFilePath = item.filePath,
                    sourceUri = state.sourceVideoUri,
                    sourceHeaders = if (state.sourceVideoUri?.scheme?.startsWith("http", ignoreCase = true) == true) {
                        state.playableStreamHeaders
                    } else {
                        emptyMap()
                    },
                )
            )
        }
    }

    fun dismissSplitterPreview() {
        _episodeSplitterState.update { it.copy(previewTarget = null) }
    }

    fun saveSingleSplitterBatchPartToGallery(partNumber: Int) {
        val current = _episodeSplitterState.value
        val item = current.batchSeparateParts.firstOrNull { it.partNumber == partNumber }
        if (item == null) {
            downloadSingleSplitterPartToPhone(partNumber)
            return
        }
        if (current.isSavingBatchGallery || current.singlePartActionPartNumber != null) return
        val app = getApplication<Application>()

        viewModelScope.launch(vmExceptionHandler) {
            _episodeSplitterState.update { it.copy(singlePartActionPartNumber = partNumber, errorMessage = null) }
            runCatching {
                deviceMediaSaver.saveVideoToGallery(
                    sourceFile = File(item.filePath),
                    fileName = "mini_recap_part_${item.partNumber}_of_${item.totalParts}_${System.currentTimeMillis()}.mp4",
                    onProgress = { _, _, _ -> },
                )
            }.onSuccess {
                _episodeSplitterState.update { state ->
                    val updatedList = state.batchSeparateParts.map {
                        if (it.partNumber == partNumber) it.copy(savedToGallery = true) else it
                    }
                    state.copy(
                        batchSeparateParts = updatedList,
                        batchSaveCompletedCount = updatedList.count { it.savedToGallery },
                        singlePartActionPartNumber = null,
                    )
                }
                _snackbarEvents.tryEmit(app.getString(R.string.msg_splitter_single_part_saved, partNumber))
            }.onFailure {
                _episodeSplitterState.update { it.copy(singlePartActionPartNumber = null) }
                _snackbarEvents.tryEmit(app.getString(R.string.msg_mp4_save_failed))
            }
        }
    }

    fun downloadSingleSplitterPartToPhone(partNumber: Int) {
        val state = _episodeSplitterState.value
        val app = getApplication<Application>()
        val existing = state.batchSeparateParts.firstOrNull {
            it.partNumber == partNumber && File(it.filePath).exists()
        }
        if (existing != null) {
            saveSingleSplitterBatchPartToGallery(partNumber)
            return
        }
        val initialPart = state.parts.firstOrNull { it.partNumber == partNumber }
        if (!state.hasPlayableSource || initialPart == null) {
            _episodeSplitterState.update {
                it.copy(errorMessage = app.getString(R.string.err_splitter_no_video_for_cut))
            }
            return
        }
        if (state.isExportingCutParts || state.isBatchExportingSeparate || state.singlePartActionPartNumber != null) return

        viewModelScope.launch(vmExceptionHandler) {
            _episodeSplitterState.update {
                it.copy(singlePartActionPartNumber = partNumber, errorMessage = null)
            }
            runCatching {
                val uri = ensureLocalSplitterVideoUri()
                val refreshedState = _episodeSplitterState.value
                val part = refreshedState.parts.firstOrNull { it.partNumber == partNumber }
                    ?: refreshedState.parts.lastOrNull()
                    ?: initialPart
                val syncEnv = _syncConfig.value
                val planned = BatchSplitExportPlanner.planSeparateSplitterParts(
                    sourceTitle = refreshedState.sourceTitle,
                    sourceUri = uri,
                    selectedParts = listOf(part),
                    disclaimerConfig = disclaimerStore.state.value,
                    watermarkConfig = watermarkStore.state.value,
                    hardsubMask = hardsubMaskStore.state.value,
                    bgmConfig = bgmStore.state.value,
                    copyrightShield = copyrightShieldStore.state.value,
                    includePartBadge = refreshedState.addPartBadgeOverlay,
                    originalAudioEnvelope = com.example.model.OriginalAudioEnvelopeConfig(
                        duckOriginalAudio = false,
                        backgroundBoostEnabled = false,
                        originalPitchShift = syncEnv.originalPitchShift,
                        antiFingerprintEqEnabled = syncEnv.antiFingerprintEqEnabled,
                    ),
                    exportResolutionPreset = _timelineEditorState.value.exportResolutionPreset,
                ).firstOrNull() ?: throw IllegalStateException(app.getString(R.string.err_splitter_no_part_selected))

                val canFastCopy = refreshedState.enableFastKeyframeCut &&
                    !refreshedState.addPartBadgeOverlay &&
                    _turboConfig.value.enableFastKeyframeCut &&
                    FastMp4KeyframeCutter.shouldUseFastCopyCut(planned.editorState)

                val outFile = if (canFastCopy) {
                    runCatching {
                        FastMp4KeyframeCutter.fastCutPartsToMp4(
                            context = app,
                            sourceUri = uri,
                            clips = planned.editorState.clips,
                            onProgress = {},
                        )
                    }.getOrElse {
                        timelineVideoExporter.exportTimelineVideo(
                            state = planned.editorState,
                            outputFilePrefix = "mini_recap_split_part_$partNumber",
                            onProgress = {},
                        )
                    }
                } else {
                    timelineVideoExporter.exportTimelineVideo(
                        state = planned.editorState,
                        outputFilePrefix = "mini_recap_split_part_$partNumber",
                        onProgress = {},
                    )
                }

                deviceMediaSaver.saveVideoToGallery(
                    sourceFile = outFile,
                    fileName = "mini_recap_part_${partNumber}_of_${refreshedState.parts.size.coerceAtLeast(1)}_${System.currentTimeMillis()}.mp4",
                    onProgress = { _, _, _ -> },
                )
                outFile to part.durationMs
            }.onSuccess { (outFile, resolvedDurMs) ->
                _episodeSplitterState.update { curr ->
                    val filtered = curr.batchSeparateParts.filterNot { it.partNumber == partNumber }
                    val updated = (filtered + BatchExportedPartItem(
                        partNumber = partNumber,
                        totalParts = curr.parts.size.coerceAtLeast(1),
                        durationMs = resolvedDurMs,
                        filePath = outFile.absolutePath,
                        savedToGallery = true,
                    )).sortedBy { it.partNumber }
                    curr.copy(
                        batchSeparateParts = updated,
                        batchSaveCompletedCount = updated.count { it.savedToGallery },
                        singlePartActionPartNumber = null,
                    )
                }
                _snackbarEvents.tryEmit(app.getString(R.string.msg_splitter_single_part_saved, partNumber))
            }.onFailure { e ->
                Log.e(TAG, "Single part cut & download failed for part $partNumber", e)
                _episodeSplitterState.update {
                    it.copy(
                        singlePartActionPartNumber = null,
                        errorMessage = e.message ?: app.getString(R.string.msg_mp4_save_failed),
                    )
                }
                _snackbarEvents.tryEmit(app.getString(R.string.msg_mp4_save_failed))
            }
        }
    }

    fun saveExportedSplitMp4ToGallery() {
        val path = _episodeSplitterState.value.exportedCutFilePath ?: return
        val app = getApplication<Application>()
        if (_episodeSplitterState.value.saveState is DeviceSaveState.Saving) return

        viewModelScope.launch(vmExceptionHandler) {
            runCatching {
                deviceMediaSaver.saveVideoToGallery(
                    sourceFile = File(path),
                    fileName = "mini_recap_part_${System.currentTimeMillis()}.mp4",
                    onProgress = { progress, copied, total ->
                        _episodeSplitterState.update {
                            it.copy(
                                saveState = DeviceSaveState.Saving(
                                    targetLabel = app.getString(R.string.save_in_progress_label),
                                    progress = progress,
                                    bytesCopied = copied,
                                    totalBytes = total,
                                )
                            )
                        }
                    },
                )
            }.onSuccess { loc ->
                _episodeSplitterState.update {
                    it.copy(
                        saveState = DeviceSaveState.Saved(
                            destinationLabel = loc.destinationLabel,
                            uriString = loc.uriString,
                        )
                    )
                }
                _snackbarEvents.tryEmit(app.getString(R.string.msg_splitter_saved_gallery))
            }.onFailure { e ->
                _episodeSplitterState.update {
                    it.copy(saveState = DeviceSaveState.Failed(e.message ?: app.getString(R.string.msg_mp4_save_failed)))
                }
                _snackbarEvents.tryEmit(app.getString(R.string.msg_mp4_save_failed))
            }
        }
    }

    fun saveExportedSplitMp4ToUri(targetUri: Uri) {
        val path = _episodeSplitterState.value.exportedCutFilePath ?: return
        val app = getApplication<Application>()
        if (_episodeSplitterState.value.saveState is DeviceSaveState.Saving) return

        viewModelScope.launch(vmExceptionHandler) {
            runCatching {
                deviceMediaSaver.saveVideoToUri(
                    sourceFile = File(path),
                    targetUri = targetUri,
                    onProgress = { progress, copied, total ->
                        _episodeSplitterState.update {
                            it.copy(
                                saveState = DeviceSaveState.Saving(
                                    targetLabel = app.getString(R.string.save_in_progress_label),
                                    progress = progress,
                                    bytesCopied = copied,
                                    totalBytes = total,
                                )
                            )
                        }
                    },
                )
            }.onSuccess { loc ->
                _episodeSplitterState.update {
                    it.copy(
                        saveState = DeviceSaveState.Saved(
                            destinationLabel = loc.destinationLabel,
                            uriString = loc.uriString,
                        )
                    )
                }
                _snackbarEvents.tryEmit(app.getString(R.string.save_completed_files))
            }.onFailure { e ->
                _episodeSplitterState.update {
                    it.copy(saveState = DeviceSaveState.Failed(e.message ?: app.getString(R.string.msg_mp4_save_failed)))
                }
                _snackbarEvents.tryEmit(app.getString(R.string.msg_mp4_save_failed))
            }
        }
    }

    fun resetAll() {
        if (_uiState.value is RecapUiState.Processing) return
        stopGeneratedAudioPlayback()
        activeTtsSpeaker.stop()
        thumbnailFrameJob?.cancel()
        splitterThumbJob?.cancel()
        zeroKeyPipelineJob?.cancel()
        zeroKeyPipelineJob = null
        urlDirectDownloadJob?.cancel()
        urlDirectDownloadJob = null
        _urlDirectDownloadState.value = UrlDirectDownloadState()
        _cameFromEpisodeSplitter.value = false
        _zeroKeyPipelineState.update {
            it.copy(
                status = ZeroKeyAutoPipelineStatus.Idle,
                activeClimaxIntro = null,
            )
        }
        pendingSplitterClips = emptyList()
        _thumbnailMakerState.value = ThumbnailMakerState()
        _episodeSplitterState.value = EpisodeSplitterState()
        _isTimelinePlaying.value = false
        _playheadMs.value = 0L
        _selectedVideo.value = null
        _videoUrl.value = ""
        _urlInspectionState.value = UrlInspectionState.Idle
        _showSrtPreview.value = false
        _measuredCueDurations.value = emptyMap()
        _syncedVoiceWavPath.value = null
        _muxExportState.value = MuxExportState.Idle
        _muxSaveState.value = DeviceSaveState.Idle
        _segmentSourceDraft.value = ""
        _contentSegments.value = emptyList()
        _audioOutputState.value = AudioOutputUiState.Idle
        _geminiTextState.value = GeminiTextUiState.Idle
        _socialKitState.value = SocialKitUiState.Idle
        _viralScriptState.value = ViralScriptUiState.Idle
        _isRewritingFullScript.value = false
        _autoHighlightState.value = AutoHighlightUiState.Idle
        _importedSrt.value = null
        currentDraftId = java.util.UUID.randomUUID().toString()
        _rawSuccessResult = null
        _initialRawSuccessResult = null
        _editableCues.value = emptyList()
        _isInlineEditMode.value = false
        _hasScriptEdits.value = false
        _rewritingCueIndex.value = null
        _syncConfig.update { it.copy(bgmConfig = bgmStore.state.value) }
        _timelineEditorState.value = TimelineEditorState(
            disclaimerConfig = disclaimerStore.state.value,
            watermarkConfig = watermarkStore.state.value,
            hardsubMask = hardsubMaskStore.state.value,
            bgmConfig = bgmStore.state.value,
            originalAudioEnvelope = _syncConfig.value.toOriginalAudioEnvelopeConfig(),
            copyrightShield = copyrightShieldStore.state.value,
            kenBurnsConfig = kenBurnsStore.state.value,
            exportResolutionPreset = _timelineEditorState.value.exportResolutionPreset,
        )
        _autoHardsubScanState.value = AutoHardsubScanState.Idle
        _uiState.value = RecapUiState.Idle
    }

    override fun onCleared() {
        super.onCleared()
        runCatching { autoSaveJob?.cancel() }
        runCatching { recapProcessingJob?.cancel() }
        runCatching { audioGenJob?.cancel() }
        runCatching { zeroKeyPipelineJob?.cancel() }
        runCatching { updateCheckJob?.cancel() }
        runCatching { updateDownloadJob?.cancel() }
        runCatching { autoHardsubScanJob?.cancel() }
        runCatching { kenBurnsBeatScanJob?.cancel() }
        runCatching { thumbnailFrameJob?.cancel() }
        runCatching { manualGeminiPrepareJob?.cancel() }
        runCatching { voiceBatchGenJob?.cancel() }
        runCatching { dubbingJob?.cancel() }
        runCatching { micCloneRecorder.cancelRecording() }
        runCatching {
            cueMicElapsedJob?.cancel()
            cueMicRecorder.cancelRecording()
        }
        runCatching { stopGeneratedAudioPlayback() }
        runCatching { stopDubbedAudioPlayback() }
        runCatching { stopVoiceBatchCuePlayback() }
        runCatching { stopSfxStemPreview() }
        runCatching { activeTtsSpeaker.shutdown() }
    }

    fun selectHighlightClipLength(length: HighlightClipLength) {
        _autoHighlightConfig.update { it.copy(clipLength = length) }
        if (_autoHighlightState.value is AutoHighlightUiState.Ready) {
            scanHighlightsAndClimaxes()
        }
    }

    fun scanHighlightsAndClimaxes() {
        val app = getApplication<Application>()
        val result = (_uiState.value as? RecapUiState.Success)?.result
        val pickedVideo = _selectedVideo.value
        val config = _autoHighlightConfig.value

        val cues = syncReport.value?.syncedCues
            ?: result?.srtCues
            ?: emptyList()
        val paragraphs = result?.paragraphs ?: emptyList()
        val durationMs = (pickedVideo?.durationMs
            ?: result?.durationMs
            ?: cues.lastOrNull()?.endMs
            ?: 60_000L).coerceAtLeast(15_000L)

        viewModelScope.launch(vmExceptionHandler) {
            try {
                _autoHighlightState.value = AutoHighlightUiState.Scanning(
                    progress = 0.25f,
                    message = "Audio Peak နှင့် Climax အခန်းများကို စစ်ဆေးနေသည်...",
                )

                val audioBuckets = if (pickedVideo != null) {
                    withContext(Dispatchers.IO) {
                        AutoHighlightEngine.scanVideoAudioEnergyBuckets(
                            context = app,
                            videoUri = pickedVideo.uri,
                            durationMsHint = durationMs,
                        )
                    }
                } else {
                    emptyList()
                }

                _autoHighlightState.value = AutoHighlightUiState.Scanning(
                    progress = 0.75f,
                    message = "Plot-Twist နှင့် Action Peak များကို အဆင့်သတ်မှတ်နေသည်...",
                )

                val moments = withContext(Dispatchers.Default) {
                    AutoHighlightEngine.detectHighlights(
                        cues = cues,
                        paragraphs = paragraphs,
                        totalDurationMs = durationMs,
                        audioBuckets = audioBuckets,
                        clipLength = config.clipLength,
                        maxCount = config.maxHighlights,
                    )
                }

                _autoHighlightState.value = AutoHighlightUiState.Ready(
                    moments = moments,
                    scannedAudioBuckets = audioBuckets.size,
                    usedAudioWaveAnalysis = audioBuckets.isNotEmpty(),
                )
                _snackbarEvents.tryEmit(app.getString(R.string.msg_highlights_found, moments.size))
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w(TAG, "Highlight scan failed", t)
                _autoHighlightState.value = AutoHighlightUiState.Idle
            }
        }
    }

    fun toggleHighlightSelection(highlightId: String) {
        val current = _autoHighlightState.value as? AutoHighlightUiState.Ready ?: return
        _autoHighlightState.value = current.copy(
            moments = current.moments.map { m ->
                if (m.id == highlightId) m.copy(isSelected = !m.isSelected) else m
            }
        )
    }

    fun jumpToHighlightMoment(moment: HighlightMoment) {
        val app = getApplication<Application>()
        _playheadMs.value = moment.startMs.coerceAtLeast(0L)
        if (moment.matchedCueText.isNotBlank()) {
            speakCustomText(moment.matchedCueText)
        }
        val ts = SrtFormatter.formatDurationReadable(moment.startMs)
        _snackbarEvents.tryEmit(app.getString(R.string.msg_highlight_jumped, moment.rank, ts))
    }

    fun openSelectedHighlightsInTimelineEditor() {
        val app = getApplication<Application>()
        val ready = _autoHighlightState.value as? AutoHighlightUiState.Ready ?: return
        val selectedMoments = ready.moments.filter { it.isSelected }
        if (selectedMoments.isEmpty()) {
            _snackbarEvents.tryEmit(app.getString(R.string.err_highlight_no_selection))
            return
        }

        val pickedVideo = _selectedVideo.value
        val successResult = (_uiState.value as? RecapUiState.Success)?.result
        val sourceCues = syncReport.value?.syncedCues
            ?: successResult?.srtCues
            ?: defaultEditorSampleCues()
        val sourceTitle = pickedVideo?.displayName
            ?: successResult?.sourceTitle
            ?: "Mini Recap Highlights"

        val highlightClips = AutoHighlightEngine.buildTimelineClipsFromHighlights(
            sourceUri = pickedVideo?.uri,
            moments = selectedMoments,
        )
        val rebasedCues = AutoHighlightEngine.rebaseCuesForSelectedHighlights(
            cues = sourceCues,
            selectedMoments = selectedMoments,
        )

        _isTimelinePlaying.value = false
        activeTtsSpeaker.stop()
        pendingSplitterClips = emptyList()
        nextClipSequence = highlightClips.size + 1

        _timelineEditorState.update { existing ->
            existing.copy(
                isOpen = true,
                sourceTitle = sourceTitle,
                clips = highlightClips,
                selectedClipId = highlightClips.firstOrNull()?.id,
                playheadMs = 0L,
                isPlaying = false,
                subtitleCues = rebasedCues,
                exportedFilePath = null,
                exportError = null,
                disclaimerConfig = disclaimerStore.state.value,
                watermarkConfig = watermarkStore.state.value,
                hardsubMask = hardsubMaskStore.state.value,
                bgmConfig = bgmStore.state.value,
                originalAudioEnvelope = _syncConfig.value.toOriginalAudioEnvelopeConfig(),
                copyrightShield = copyrightShieldStore.state.value,
                kenBurnsConfig = kenBurnsStore.state.value,
                kenBurnsBeatPeaksMs = if (highlightClips.none { it.sourceUri != null }) {
                    KenBurnsMotionEngine.extractBeatPeaks(
                        audioBuckets = emptyList(),
                        cues = rebasedCues,
                        totalDurationMs = highlightClips.sumOf { it.effectiveDurationMs },
                    )
                } else {
                    emptyList()
                },
                saveState = DeviceSaveState.Idle,
            )
        }
        if (kenBurnsStore.state.value.enabled && kenBurnsStore.state.value.punchZoomOnBeats) {
            refreshKenBurnsBeatPeaks(silent = true)
        }
        _snackbarEvents.tryEmit(app.getString(R.string.msg_highlights_sent_timeline, selectedMoments.size))
    }

    // -------------------------------------------------------------------------
    // Feature #2 & #3: Zero-Key Full Auto Pipeline & Auto 3s Viral Climax Intro
    // -------------------------------------------------------------------------

    fun toggleZeroKeyAutoClimaxIntro(enabled: Boolean) {
        _zeroKeyPipelineState.update { state ->
            state.copy(
                config = state.config.copy(autoClimaxIntro = enabled),
                activeClimaxIntro = if (enabled) state.activeClimaxIntro else null,
            )
        }
        if (!enabled) {
            _timelineEditorState.update { existing ->
                val strippedClips = existing.clips.filterNot { it.id == ViralClimaxIntroEngine.CLIMAX_INTRO_CLIP_ID }
                existing.copy(
                    clips = strippedClips,
                    climaxRiserIntroMs = 0L,
                    exportedFilePath = null,
                )
            }
            _muxExportState.value = MuxExportState.Idle
        }
    }

    fun toggleZeroKeyAutoExportMp4(enabled: Boolean) {
        _zeroKeyPipelineState.update { state ->
            state.copy(config = state.config.copy(autoExportMp4 = enabled))
        }
    }

    fun toggleZeroKeyImpactSfx(enabled: Boolean) {
        _zeroKeyPipelineState.update { state ->
            state.copy(config = state.config.copy(includeImpactSfx = enabled))
        }
        _timelineEditorState.update { existing ->
            val introDur = _zeroKeyPipelineState.value.activeClimaxIntro?.durationMs ?: 0L
            existing.copy(
                climaxRiserIntroMs = if (enabled) introDur else 0L,
                exportedFilePath = null,
            )
        }
        _muxExportState.value = MuxExportState.Idle
    }

    fun toggleZeroKeyKenBurnsZoom(enabled: Boolean) {
        _zeroKeyPipelineState.update { state ->
            state.copy(config = state.config.copy(autoKenBurnsZoom = enabled))
        }
        if (enabled && !kenBurnsStore.state.value.enabled) {
            applyKenBurnsPreset(KenBurnsMotionPreset.REELS_DYNAMIC)
        } else if (!enabled && kenBurnsStore.state.value.enabled) {
            updateKenBurnsConfig { it.copy(enabled = false) }
        }
    }

    fun toggleZeroKeyAutoHardsub(enabled: Boolean) {
        _zeroKeyPipelineState.update { state ->
            state.copy(config = state.config.copy(autoDetectHardsub = enabled))
        }
    }

    fun cancelZeroKeyFullAutoPipeline() {
        zeroKeyPipelineJob?.cancel()
        zeroKeyPipelineJob = null
        audioGenJob?.cancel()
        activeTtsSpeaker.stop()
        ExportJobRegistry.cancelActiveExport()
        if (_uiState.value is RecapUiState.Processing) {
            _uiState.value = RecapUiState.Idle
        }
        _zeroKeyPipelineState.update {
            it.copy(status = ZeroKeyAutoPipelineStatus.Idle)
        }
    }

    private fun ensureFreeBurmeseVoiceReadyForPipeline() {
        val cfg = neuralVoiceStore.state.value
        val needsSwitch = (cfg.engine.requiresKey && !cfg.isEngineReady(cfg.engine)) ||
            cfg.engine == NeuralVoiceEngineType.DEVICE_TTS
        if (needsSwitch) {
            val canonicalVoice = if (_selectedVoice.value == BurmeseVoiceProfile.NILA) {
                NeuralVoiceConfig.DEFAULT_EDGE_VOICE_FEMALE
            } else {
                NeuralVoiceConfig.DEFAULT_EDGE_VOICE_MALE
            }
            neuralVoiceStore.selectEngine(NeuralVoiceEngineType.EDGE_TTS)
            neuralVoiceStore.selectEdgeVoice(canonicalVoice)
            neuralVoiceStore.syncFromProfile(_selectedVoice.value)
            _snackbarEvents.tryEmit(
                getApplication<Application>().getString(R.string.zero_key_pipeline_voice_fallback_msg)
            )
            return
        }
        if (cfg.engine == NeuralVoiceEngineType.EDGE_TTS) {
            val currentEdge = cfg.edgeVoiceName.trim()
            val isLegacyPersona = currentEdge.contains('#') &&
                !currentEdge.contains("#freeclone_", ignoreCase = true)
            if (currentEdge.isBlank() || isLegacyPersona) {
                val canonicalVoice = EdgeFreeTtsClient.normalizeStrictEdgeVoiceId(
                    currentEdge.ifBlank {
                        if (_selectedVoice.value == BurmeseVoiceProfile.NILA) {
                            NeuralVoiceConfig.DEFAULT_EDGE_VOICE_FEMALE
                        } else {
                            NeuralVoiceConfig.DEFAULT_EDGE_VOICE_MALE
                        }
                    }
                )
                neuralVoiceStore.selectEdgeVoice(canonicalVoice)
            }
        }
    }

    private suspend fun detectClimaxIntroPlan(
        result: RecapResult,
        pickedVideo: SelectedVideoInfo?,
        precomputedAudioBuckets: List<AudioEnergyBucket>? = null,
    ): ClimaxIntroPlan? {
        val app = getApplication<Application>()
        val durationMs = pickedVideo?.durationMs?.takeIf { it > 0L }
            ?: result.durationMs.takeIf { it > 0L }
            ?: result.srtCues.lastOrNull()?.endMs
            ?: 0L
        if (durationMs < 8_000L) return null

        val audioBuckets = when {
            !precomputedAudioBuckets.isNullOrEmpty() -> precomputedAudioBuckets
            pickedVideo != null -> withContext(Dispatchers.IO) {
                AutoHighlightEngine.scanVideoAudioEnergyBuckets(
                    context = app,
                    videoUri = pickedVideo.uri,
                    durationMsHint = durationMs,
                )
            }
            else -> emptyList()
        }

        val hookCandidate = (_socialKitState.value as? SocialKitUiState.Ready)?.kit?.openingHook
            ?.takeIf { it.isNotBlank() }
            ?: _manualGeminiState.value.parsedResult.extractedTitles.firstOrNull()
                ?.takeIf { it.isNotBlank() }
            ?: ""

        return withContext(Dispatchers.Default) {
            ViralClimaxIntroEngine.selectBestClimaxIntroMoment(
                cues = result.srtCues,
                paragraphs = result.paragraphs,
                totalDurationMs = durationMs,
                audioBuckets = audioBuckets,
                hookTitle = hookCandidate,
            )
        }
    }

    fun applyAutoClimaxIntroToCurrentProject() {
        val app = getApplication<Application>()
        val pickedVideo = _selectedVideo.value
        val result = (_uiState.value as? RecapUiState.Success)?.result
        if (pickedVideo == null || result == null) {
            _snackbarEvents.tryEmit(app.getString(R.string.climax_intro_no_video_msg))
            return
        }

        val currentActive = _zeroKeyPipelineState.value.activeClimaxIntro
        if (currentActive != null) {
            _zeroKeyPipelineState.update { it.copy(activeClimaxIntro = null) }
            _timelineEditorState.update { existing ->
                existing.copy(
                    clips = existing.clips.filterNot { it.id == ViralClimaxIntroEngine.CLIMAX_INTRO_CLIP_ID },
                    climaxRiserIntroMs = 0L,
                    exportedFilePath = null,
                )
            }
            _muxExportState.value = MuxExportState.Idle
            _snackbarEvents.tryEmit(app.getString(R.string.climax_intro_removed_msg))
            return
        }

        viewModelScope.launch(vmExceptionHandler) {
            val plan = detectClimaxIntroPlan(result = result, pickedVideo = pickedVideo)
            if (plan == null) {
                _snackbarEvents.tryEmit(app.getString(R.string.climax_intro_no_video_msg))
                return@launch
            }
            _zeroKeyPipelineState.update { state ->
                state.copy(
                    config = state.config.copy(autoClimaxIntro = true),
                    activeClimaxIntro = plan,
                )
            }
            applyClimaxIntroToTimelineState(
                plan = plan,
                result = result,
                pickedVideo = pickedVideo,
                voiceWavPath = (_audioOutputState.value as? AudioOutputUiState.Ready)?.wavFilePath,
                includeImpactSfx = _zeroKeyPipelineState.value.config.includeImpactSfx,
            )
            _muxExportState.value = MuxExportState.Idle
            _snackbarEvents.tryEmit(
                app.getString(
                    R.string.climax_intro_applied_msg,
                    SrtFormatter.formatDurationReadable(plan.sourceStartMs),
                )
            )
        }
    }

    private fun applyClimaxIntroToTimelineState(
        plan: ClimaxIntroPlan,
        result: RecapResult,
        pickedVideo: SelectedVideoInfo,
        voiceWavPath: String?,
        includeImpactSfx: Boolean,
    ) {
        val baseCues = syncReport.value?.syncedCues ?: result.srtCues
        val rebasedCues = ViralClimaxIntroEngine.buildRebasedCuesWithClimaxIntro(
            mainCues = baseCues,
            introPlan = plan,
        )
        val totalMs = pickedVideo.durationMs.coerceAtLeast(3_000L)
        _timelineEditorState.update { existing ->
            val mainClips = if (existing.clips.any { it.sourceUri == pickedVideo.uri }) {
                existing.clips
            } else {
                listOf(
                    TimelineClip(
                        id = "clip_1",
                        label = "Clip 1",
                        sourceUri = pickedVideo.uri,
                        sourceStartMs = 0L,
                        sourceEndMs = totalMs,
                        speed = 1.0f,
                    )
                )
            }
            val mergedClips = ViralClimaxIntroEngine.buildClimaxIntroPrependedClips(
                mainClips = mainClips,
                sourceUri = pickedVideo.uri,
                introPlan = plan,
            )
            existing.copy(
                sourceTitle = pickedVideo.displayName.ifBlank { result.sourceTitle },
                sourceWidthPx = pickedVideo.width?.takeIf { it > 0 } ?: existing.sourceWidthPx,
                sourceHeightPx = pickedVideo.height?.takeIf { it > 0 } ?: existing.sourceHeightPx,
                clips = mergedClips,
                selectedClipId = mergedClips.firstOrNull()?.id,
                subtitleCues = rebasedCues,
                voiceOverWavPath = voiceWavPath ?: existing.voiceOverWavPath,
                climaxRiserIntroMs = if (includeImpactSfx) plan.durationMs else 0L,
                exportedFilePath = null,
                exportError = null,
            )
        }
    }

    fun startZeroKeyFullAutoPipeline(selectedWindowsOverride: List<RecapTimeWindow> = emptyList()) {
        if (_zeroKeyPipelineState.value.isRunning || _uiState.value is RecapUiState.Processing) return
        val app = getApplication<Application>()
        val currentTool = _activeTool.value ?: DashboardTool.RECAP
        val lang = _targetLanguage.value
        val chunkMinutes = _chunkWindowMinutes.value
        val viralConfig = _viralScriptConfig.value
        val turboCfg = _turboConfig.value

        val request: RecapRequest = when (_inputMode.value) {
            InputMode.FILE -> {
                val video = _selectedVideo.value
                if (video == null) {
                    val msg = app.getString(R.string.err_no_input)
                    _uiState.value = RecapUiState.Error(msg)
                    _zeroKeyPipelineState.update { it.copy(status = ZeroKeyAutoPipelineStatus.Failed(msg)) }
                    return
                }
                RecapRequest.LocalVideo(
                    info = video,
                    toolMode = currentTool,
                    targetLanguage = lang,
                    chunkWindowMinutes = chunkMinutes,
                    selectedWindows = selectedWindowsOverride,
                    viralScriptConfig = viralConfig,
                    turboConfig = turboCfg,
                )
            }
            InputMode.URL -> {
                val rawUrl = _videoUrl.value.trim()
                if (rawUrl.isEmpty()) {
                    val msg = app.getString(R.string.err_no_input)
                    _uiState.value = RecapUiState.Error(msg)
                    _zeroKeyPipelineState.update { it.copy(status = ZeroKeyAutoPipelineStatus.Failed(msg)) }
                    return
                }
                val trimmed = normalizeUrlOrNull(rawUrl)
                if (trimmed == null) {
                    val msg = app.getString(R.string.err_invalid_url)
                    _uiState.value = RecapUiState.Error(msg)
                    _zeroKeyPipelineState.update { it.copy(status = ZeroKeyAutoPipelineStatus.Failed(msg)) }
                    return
                }
                if (_videoUrl.value != trimmed) {
                    _videoUrl.value = trimmed
                }
                val cachedMeta = (_urlInspectionState.value as? UrlInspectionState.Ready)
                    ?.metadata
                    ?.takeIf { it.url == trimmed }
                RecapRequest.VideoUrl(
                    url = trimmed,
                    toolMode = currentTool,
                    targetLanguage = lang,
                    chunkWindowMinutes = chunkMinutes,
                    extractedMetadata = cachedMeta,
                    selectedWindows = selectedWindowsOverride,
                    viralScriptConfig = viralConfig,
                    turboConfig = turboCfg,
                )
            }
            InputMode.TEXT -> {
                val trimmed = _textInput.value.trim()
                if (trimmed.isEmpty()) {
                    val msg = app.getString(R.string.err_no_text_input)
                    _uiState.value = RecapUiState.Error(msg)
                    _zeroKeyPipelineState.update { it.copy(status = ZeroKeyAutoPipelineStatus.Failed(msg)) }
                    return
                }
                RecapRequest.TextInput(
                    text = trimmed,
                    toolMode = currentTool,
                    targetLanguage = lang,
                    chunkWindowMinutes = chunkMinutes,
                    selectedWindows = selectedWindowsOverride,
                    viralScriptConfig = viralConfig,
                    turboConfig = turboCfg,
                )
            }
            InputMode.COMIC_PDF -> {
                val comicState = _comicPdfState.value
                val readyComicVideo = comicState.builtVideoInfo ?: _selectedVideo.value
                if (readyComicVideo == null) {
                    val msg = app.getString(R.string.err_no_input)
                    _uiState.value = RecapUiState.Error(msg)
                    _zeroKeyPipelineState.update { it.copy(status = ZeroKeyAutoPipelineStatus.Failed(msg)) }
                    return
                }
                RecapRequest.LocalVideo(
                    info = readyComicVideo,
                    toolMode = currentTool,
                    targetLanguage = lang,
                    chunkWindowMinutes = chunkMinutes,
                    selectedWindows = selectedWindowsOverride,
                    viralScriptConfig = viralConfig,
                    turboConfig = turboCfg,
                )
            }
        }

        val useDirectOfflineAuto = repository == null && !hasAnyAiBackend()
        val activeRepository = resolveRepository()
        val pickedVideo = _selectedVideo.value
        val cfgSnapshot = _zeroKeyPipelineState.value.config
        val hasVideoExport = cfgSnapshot.autoExportMp4 && pickedVideo != null
        val hasClimaxStep = cfgSnapshot.autoClimaxIntro && pickedVideo != null
        val totalSteps = 2 + (if (hasClimaxStep) 1 else 0) + (if (hasVideoExport) 1 else 0)

        activeTtsSpeaker.stop()
        audioGenJob?.cancel()
        stopGeneratedAudioPlayback()
        _isTimelinePlaying.value = false
        _playheadMs.value = 0L
        lastTriggeredCueIndex = null
        _measuredCueDurations.value = emptyMap()
        _syncedVoiceWavPath.value = null
        _muxExportState.value = MuxExportState.Idle
        _muxSaveState.value = DeviceSaveState.Idle
        _audioOutputState.value = AudioOutputUiState.Idle
        _isInlineEditMode.value = false
        _hasScriptEdits.value = false
        _rewritingCueIndex.value = null
        _initialRawSuccessResult = null
        _editableCues.value = emptyList()
        _socialKitState.value = SocialKitUiState.Idle
        _viralScriptState.value = ViralScriptUiState.Idle
        _showSrtPreview.value = false

        val checkpointRoot = RecapCheckpointEngine.checkpointRootDir(app)
        val sourceIdentifier = when (request) {
            is RecapRequest.LocalVideo -> request.info.uri.toString()
            is RecapRequest.VideoUrl -> request.url
            is RecapRequest.TextInput -> request.text.take(256)
        }
        val sourceLabel = when (request) {
            is RecapRequest.LocalVideo -> request.info.displayName
            is RecapRequest.VideoUrl -> request.url.take(64)
            is RecapRequest.TextInput -> request.text.lineSequence().firstOrNull().orEmpty().take(48)
        }.ifBlank { currentTool.title }
        val sourceDurationHint = when (request) {
            is RecapRequest.LocalVideo -> request.info.durationMs
            is RecapRequest.VideoUrl -> request.extractedMetadata?.durationMs ?: 60_000L
            is RecapRequest.TextInput -> LongFormRecapEngine.estimateTextDurationMs(request.text, 60_000L)
        }
        val checkpointFingerprint = RecapCheckpointEngine.computeFingerprint(
            sourceIdentifier = sourceIdentifier,
            durationMs = sourceDurationHint,
            tool = currentTool,
            language = lang,
        )

        zeroKeyPipelineJob?.cancel()
        zeroKeyPipelineJob = viewModelScope.launch(vmExceptionHandler) {
            RecapCheckpointEngine.pruneExpiredCheckpoints(checkpointRoot)
            val existingCheckpoint = withContext(Dispatchers.IO) {
                RecapCheckpointEngine.loadLatestResumableCheckpoint(checkpointRoot, checkpointFingerprint)
            }
            val safetyBadge = if (pickedVideo != null) {
                DeviceResourceGuard.evaluateRenderSafety(app, pickedVideo.durationMs).summaryLabel
            } else {
                null
            }
            val stage1Title = app.getString(R.string.zero_key_stage_recap)
            _zeroKeyPipelineState.update {
                it.copy(
                    activeClimaxIntro = null,
                    renderSafetyBadge = safetyBadge,
                    status = ZeroKeyAutoPipelineStatus.Running(
                        stepIndex = 1,
                        totalSteps = totalSteps,
                        stageTitle = stage1Title,
                        detail = stage1Title,
                        progress = 0.04f,
                    ),
                )
            }

            try {
                var writerLabel = if (useDirectOfflineAuto) "No-Key Auto Analyzer" else resolveWriterLabel()
                var cachedAudioBuckets: List<AudioEnergyBucket> = emptyList()
                val restoredRecap = existingCheckpoint?.recapResult
                val result: RecapResult = if (restoredRecap != null) {
                    _snackbarEvents.tryEmit(
                        app.getString(R.string.checkpoint_restored_recap_msg, restoredRecap.paragraphs.size)
                    )
                    restoredRecap
                } else {
                    // Step 1: Multimodal Audio + Visual Recap (with automatic zero-key/geo-block fallback)
                    val finalRequest = if (request is RecapRequest.VideoUrl && request.extractedMetadata == null) {
                        _uiState.value = RecapUiState.Processing(
                            stage = ProcessingStage.EXTRACTING_AUDIO,
                            progress = 0.08f,
                            statusDetail = app.getString(R.string.url_inspect_loading),
                            completedChunks = 0,
                            totalChunks = 1,
                            currentChunkIndex = 0,
                            writerLabel = writerLabel,
                            speakerContextSummary = resolveSpeakerContextSummary(request),
                        )
                        val fetchedMeta = runCatching {
                            urlExtractor.extract(request.url, preferredLanguage = lang)
                        }.onSuccess { meta ->
                            _urlInspectionState.value = UrlInspectionState.Ready(meta)
                        }.getOrNull()
                        request.copy(extractedMetadata = fetchedMeta)
                    } else {
                        request
                    }

                    val speakerSummary = resolveSpeakerContextSummary(finalRequest)
                    generateRecapWithZeroKeyAutoFallback(
                        request = finalRequest,
                        activeRepository = activeRepository,
                        forceOfflineAuto = useDirectOfflineAuto,
                        onScannedAudioBuckets = { buckets ->
                            cachedAudioBuckets = buckets
                        },
                        onFallbackTriggered = { reason ->
                            writerLabel = "No-Key Auto Analyzer"
                            _snackbarEvents.tryEmit(reason)
                        },
                        onProgressDetail = { stage, progress, detail ->
                            val chunkMeta = ChunkProgressAndSpeakerEngine.parseChunkProgressMeta(detail, stage, progress)
                            val cleanDetail = ChunkProgressAndSpeakerEngine.stripStructuredChunkMarker(detail)
                            _uiState.value = RecapUiState.Processing(
                                stage = stage,
                                progress = progress,
                                statusDetail = cleanDetail,
                                completedChunks = chunkMeta.completedChunks,
                                totalChunks = chunkMeta.totalChunks,
                                currentChunkIndex = chunkMeta.currentChunkIndex,
                                writerLabel = writerLabel,
                                speakerContextSummary = speakerSummary,
                            )
                            val overall = (progress * (1f / totalSteps.toFloat())).coerceIn(0.04f, 0.34f)
                            _zeroKeyPipelineState.update {
                                it.copy(
                                    status = ZeroKeyAutoPipelineStatus.Running(
                                        stepIndex = 1,
                                        totalSteps = totalSteps,
                                        stageTitle = stage1Title,
                                        detail = cleanDetail ?: stage1Title,
                                        progress = overall,
                                    )
                                )
                            }
                        },
                    )
                }

                _rawSuccessResult = result
                _initialRawSuccessResult = result
                _editableCues.value = InlineScriptSrtEditorEngine.ensureAlignedCues(result)
                _hasScriptEdits.value = false
                val finalResult = AutoDisclaimerFormatter.applyToRecapResult(result, disclaimerConfig.value)
                _uiState.value = RecapUiState.Success(finalResult)
                _segmentSourceDraft.value = finalResult.fullScript
                _contentSegments.value = SrtFormatter.splitContentIntoSegments(
                    rawText = finalResult.fullScript,
                    targetParts = _segmentTargetCount.value,
                    totalDurationMs = finalResult.durationMs,
                    existingCues = finalResult.srtCues,
                )
                generateSocialKit(skipRemoteInQuotaSaver = true)
                analyzeViralHooksAndScript(skipRemoteInQuotaSaver = true)
                scanScriptForDollarSafe()
                scheduleDraftAutoSave(immediate = true)

                var activeCheckpointRecord = withContext(Dispatchers.IO) {
                    val preservedSegs = existingCheckpoint?.completedSegmentPaths ?: emptyMap()
                    val preservedWav = existingCheckpoint?.voiceWavPath
                    val nextStage = when {
                        preservedSegs.isNotEmpty() -> RecapCheckpointStage.SEGMENTS_PARTIAL
                        !preservedWav.isNullOrBlank() -> RecapCheckpointStage.VOICE_READY
                        else -> RecapCheckpointStage.RECAP_READY
                    }
                    RecapCheckpointRecord(
                        fingerprint = checkpointFingerprint,
                        sourceLabel = sourceLabel,
                        stage = nextStage,
                        updatedAtMs = System.currentTimeMillis(),
                        recapResult = result,
                        voiceWavPath = preservedWav,
                        completedSegmentPaths = preservedSegs,
                        totalSegments = existingCheckpoint?.totalSegments ?: 0,
                    ).also { rec ->
                        RecapCheckpointEngine.saveCheckpoint(checkpointRoot, rec)
                    }
                }

                var currentStep = 2

                // Step 2: Run Climax Intro scan + Hardsub Spotter concurrently & reuse audio buckets for Ken Burns beats
                val stage2Title = app.getString(R.string.zero_key_stage_climax)
                if (pickedVideo != null && (hasClimaxStep || cfgSnapshot.autoDetectHardsub || cfgSnapshot.autoKenBurnsZoom)) {
                    _zeroKeyPipelineState.update {
                        it.copy(
                            status = ZeroKeyAutoPipelineStatus.Running(
                                stepIndex = currentStep,
                                totalSteps = totalSteps,
                                stageTitle = stage2Title,
                                detail = "Audio Peak + Hardsub နှင့် Beat Motion များကို တပြိုင်နက် စကင်န်ဖတ်နေသည်…",
                                progress = 0.36f,
                            )
                        )
                    }
                }

                val existingMask = hardsubMaskStore.state.value
                val (sharedBuckets, detectedHardsub) = if (pickedVideo != null) {
                    coroutineScope {
                        val bucketsDeferred = async(Dispatchers.IO) {
                            if (cachedAudioBuckets.isNotEmpty()) {
                                cachedAudioBuckets
                            } else if (hasClimaxStep || cfgSnapshot.autoKenBurnsZoom) {
                                runCatching {
                                    AutoHighlightEngine.scanVideoAudioEnergyBuckets(
                                        context = app,
                                        videoUri = pickedVideo.uri,
                                        durationMsHint = pickedVideo.durationMs,
                                        bucketCount = 48,
                                    )
                                }.getOrDefault(emptyList())
                            } else {
                                emptyList()
                            }
                        }
                        val hardsubDeferred = async(Dispatchers.IO) {
                            if (cfgSnapshot.autoDetectHardsub) {
                                runCatching {
                                    AutoHardsubSpotterEngine.scanVideoForHardsubBand(
                                        context = app,
                                        videoUri = pickedVideo.uri,
                                        durationMsHint = pickedVideo.durationMs,
                                        preferredMode = existingMask.mode,
                                        tintColorArgb = existingMask.tintColorArgb,
                                    )
                                }.getOrNull()
                            } else {
                                null
                            }
                        }
                        bucketsDeferred.await() to hardsubDeferred.await()
                    }
                } else {
                    emptyList<AudioEnergyBucket>() to null
                }

                if (detectedHardsub != null) {
                    hardsubMaskStore.update { detectedHardsub.maskConfig }
                    _autoHardsubScanState.value = AutoHardsubScanState.Detected(detectedHardsub)
                    _timelineEditorState.update {
                        it.copy(hardsubMask = hardsubMaskStore.state.value)
                    }
                }

                val climaxPlan = if (cfgSnapshot.autoClimaxIntro && pickedVideo != null) {
                    val plan = detectClimaxIntroPlan(
                        result = finalResult,
                        pickedVideo = pickedVideo,
                        precomputedAudioBuckets = sharedBuckets,
                    )
                    if (plan != null) {
                        _zeroKeyPipelineState.update { it.copy(activeClimaxIntro = plan) }
                        applyClimaxIntroToTimelineState(
                            plan = plan,
                            result = finalResult,
                            pickedVideo = pickedVideo,
                            voiceWavPath = null,
                            includeImpactSfx = cfgSnapshot.includeImpactSfx,
                        )
                    }
                    currentStep += 1
                    plan
                } else {
                    null
                }

                if (pickedVideo != null && cfgSnapshot.autoKenBurnsZoom) {
                    if (!kenBurnsStore.state.value.enabled) {
                        kenBurnsStore.applyPreset(KenBurnsMotionPreset.REELS_DYNAMIC)
                    }
                    val beatPeaks = withContext(Dispatchers.Default) {
                        KenBurnsMotionEngine.extractBeatPeaks(
                            audioBuckets = sharedBuckets,
                            cues = _timelineEditorState.value.subtitleCues,
                            totalDurationMs = pickedVideo.durationMs.coerceAtLeast(15_000L),
                        )
                    }
                    _timelineEditorState.update {
                        it.copy(
                            kenBurnsConfig = kenBurnsStore.state.value,
                            kenBurnsBeatPeaksMs = beatPeaks,
                            exportedFilePath = null,
                        )
                    }
                }

                // Step 3: Free Burmese Voiceover Synthesis (သီဟ / နီလာ) — Single-pass synthesis!
                val voiceStepIndex = currentStep
                val stageVoiceTitle = app.getString(R.string.zero_key_stage_voice)
                ensureFreeBurmeseVoiceReadyForPipeline()
                _zeroKeyPipelineState.update {
                    it.copy(
                        status = ZeroKeyAutoPipelineStatus.Running(
                            stepIndex = voiceStepIndex,
                            totalSteps = totalSteps,
                            stageTitle = stageVoiceTitle,
                            detail = "${_selectedVoice.value.shortBurmeseName} မြန်မာအသံ ဖန်တီးနေသည်…",
                            progress = 0.44f,
                        )
                    )
                }

                var exportedMp4Path: String? = null
                var finalVoiceWavPath: String? = null
                var finalVoiceLabel = neuralVoiceStore.state.value.activeVoiceLabel(_selectedVoice.value)

                if (cfgSnapshot.autoExportMp4 && pickedVideo != null) {
                    // Synthesize voice cues ONCE via prepareVoiceTimeline and reuse directly for MP4 muxing!
                    val useParallelTts = _turboConfig.value.enableParallelNeuralTts &&
                        neuralVoiceConfig.value.engine != NeuralVoiceEngineType.DEVICE_TTS
                    val varietyCast = _voiceVarietyCastEnabled.value
                    val baseConfig = neuralVoiceStore.state.value
                    val effectiveForTimeline = if (climaxPlan != null) {
                        val rebasedCues = ViralClimaxIntroEngine.buildRebasedCuesWithClimaxIntro(
                            mainCues = finalResult.srtCues,
                            introPlan = climaxPlan,
                        )
                        finalResult.copy(
                            srtCues = rebasedCues,
                            srtContent = SrtFormatter.renderSrt(rebasedCues),
                            durationMs = finalResult.durationMs + climaxPlan.durationMs,
                        )
                    } else {
                        finalResult
                    }

                    val cachedVoicePcm = withContext(Dispatchers.IO) {
                        val wavPath = activeCheckpointRecord.voiceWavPath?.takeIf { it.isNotBlank() }
                        val wavFile = wavPath?.let { java.io.File(it) }?.takeIf { it.exists() && it.length() > 44L }
                        if (wavFile != null) {
                            runCatching { wavFile to PcmWavUtils.readWavPcmFromFile(wavFile) }.getOrNull()
                        } else {
                            null
                        }
                    }

                    val preparedTimeline = if (cachedVoicePcm != null) {
                        val (cachedWavFile, parsedPcm) = cachedVoicePcm
                        val rebuiltReport = SyncTimelinePlanner.planTimeline(
                            cues = effectiveForTimeline.srtCues,
                            measuredDurationsMs = emptyMap(),
                            videoDurationMs = effectiveForTimeline.durationMs,
                            config = _syncConfig.value,
                        )
                        _snackbarEvents.tryEmit(app.getString(R.string.checkpoint_restored_voice_msg))
                        PreparedVoiceTimeline(
                            wavFile = cachedWavFile,
                            voiceTrackPcm = parsedPcm.samplesMono,
                            sampleRate = parsedPcm.sampleRate,
                            report = rebuiltReport,
                            synthesizedCueCount = effectiveForTimeline.srtCues.size,
                        )
                    } else {
                        videoAudioMuxer.prepareVoiceTimeline(
                            result = effectiveForTimeline,
                            config = _syncConfig.value,
                            ttsSpeaker = activeTtsSpeaker,
                            allowParallelSynthesis = useParallelTts,
                            varietyCastEnabled = varietyCast,
                            baseVoiceConfig = baseConfig,
                            dollarSafeConfig = _dollarSafeConfig.value,
                            onProgress = { label, p ->
                                val scaledProg = (0.44f + (p / 0.52f).coerceIn(0f, 1f) * 0.28f).coerceIn(0.44f, 0.72f)
                                _zeroKeyPipelineState.update {
                                    it.copy(
                                        status = ZeroKeyAutoPipelineStatus.Running(
                                            stepIndex = voiceStepIndex,
                                            totalSteps = totalSteps,
                                            stageTitle = stageVoiceTitle,
                                            detail = label,
                                            progress = scaledProg,
                                        )
                                    )
                                }
                            },
                        )
                    }
                    finalVoiceWavPath = preparedTimeline.wavFile?.absolutePath
                    if (finalVoiceWavPath != null) {
                        activeCheckpointRecord = withContext(Dispatchers.IO) {
                            val cpDir = RecapCheckpointEngine.checkpointDirFor(checkpointRoot, checkpointFingerprint)
                            val stableWav = java.io.File(cpDir, "voiceover.wav")
                            val srcFile = java.io.File(finalVoiceWavPath)
                            if (srcFile.absolutePath != stableWav.absolutePath && srcFile.exists()) {
                                runCatching { srcFile.copyTo(stableWav, overwrite = true) }
                            }
                            val savedWavPath = if (stableWav.exists() && stableWav.length() > 44L) {
                                stableWav.absolutePath
                            } else {
                                finalVoiceWavPath
                            }
                            activeCheckpointRecord.copy(
                                stage = if (activeCheckpointRecord.completedSegmentPaths.isNotEmpty()) {
                                    RecapCheckpointStage.SEGMENTS_PARTIAL
                                } else {
                                    RecapCheckpointStage.VOICE_READY
                                },
                                updatedAtMs = System.currentTimeMillis(),
                                voiceWavPath = savedWavPath,
                            ).also { rec ->
                                RecapCheckpointEngine.saveCheckpoint(checkpointRoot, rec)
                            }
                        }
                    }
                    _syncedVoiceWavPath.value = finalVoiceWavPath
                    _measuredCueDurations.value = preparedTimeline.report.segments.associate { it.cueIndex to it.measuredSpeechMs }
                    if (finalVoiceWavPath != null) {
                        val readyAudio = AudioOutputUiState.Ready(
                            wavFilePath = finalVoiceWavPath,
                            mp3FilePath = null,
                            durationMs = preparedTimeline.report.totalTimelineMs,
                            voiceName = finalVoiceLabel + if (varietyCast) " • Multi-Voice Cast" else "",
                            sampleRate = preparedTimeline.sampleRate,
                            segmentCount = preparedTimeline.synthesizedCueCount.coerceAtLeast(1),
                        )
                        _audioOutputState.value = readyAudio
                        finalVoiceLabel = readyAudio.voiceName
                    }
                    if (climaxPlan != null) {
                        applyClimaxIntroToTimelineState(
                            plan = climaxPlan,
                            result = finalResult,
                            pickedVideo = pickedVideo,
                            voiceWavPath = finalVoiceWavPath,
                            includeImpactSfx = cfgSnapshot.includeImpactSfx,
                        )
                    } else if (finalVoiceWavPath != null) {
                        _timelineEditorState.update {
                            it.copy(
                                voiceOverWavPath = finalVoiceWavPath,
                                exportedFilePath = null,
                            )
                        }
                    }
                    currentStep += 1

                    // Step 4: Render Karaoke/Ken Burns MP4 if enabled, else fast lossless audio mux
                    val stageMuxTitle = app.getString(R.string.zero_key_stage_mux)
                    _muxExportState.value = MuxExportState.Muxing(stageMuxTitle, 0.55f)
                    if (_syncConfig.value.burnKaraokeSubtitlesInMp4 || cfgSnapshot.autoKenBurnsZoom) {
                        val snapshotTimeline = _timelineEditorState.value
                        val resolvedStyle = if (_syncConfig.value.burnKaraokeSubtitlesInMp4 &&
                            snapshotTimeline.subtitleStyle.captionAnimation == CaptionAnimationStyle.STATIC
                        ) {
                            AnimatedCaptionEngine.applyCapCutPreset(
                                snapshotTimeline.subtitleStyle,
                                CapCutCaptionPreset.VIRAL_KARAOKE_PILL,
                            )
                        } else {
                            snapshotTimeline.subtitleStyle
                        }
                        val baseClips = if (
                            snapshotTimeline.clips.isNotEmpty() &&
                            snapshotTimeline.clips.firstOrNull()?.sourceUri == pickedVideo.uri
                        ) {
                            snapshotTimeline.clips
                        } else {
                            val rawClip = listOf(
                                TimelineClip(
                                    id = "clip_1",
                                    label = "Clip 1",
                                    sourceUri = pickedVideo.uri,
                                    sourceStartMs = 0L,
                                    sourceEndMs = pickedVideo.durationMs.coerceAtLeast(3_000L),
                                    speed = 1.0f,
                                )
                            )
                            if (climaxPlan != null) {
                                ViralClimaxIntroEngine.buildClimaxIntroPrependedClips(
                                    mainClips = rawClip,
                                    sourceUri = pickedVideo.uri,
                                    introPlan = climaxPlan,
                                )
                            } else {
                                rawClip
                            }
                        }
                        val renderState = snapshotTimeline.copy(
                            sourceTitle = pickedVideo.displayName.ifBlank { finalResult.sourceTitle },
                            sourceWidthPx = pickedVideo.width?.takeIf { it > 0 } ?: snapshotTimeline.sourceWidthPx,
                            sourceHeightPx = pickedVideo.height?.takeIf { it > 0 } ?: snapshotTimeline.sourceHeightPx,
                            clips = baseClips,
                            subtitleCues = preparedTimeline.report.syncedCues,
                            subtitleStyle = resolvedStyle,
                            voiceOverWavPath = finalVoiceWavPath ?: snapshotTimeline.voiceOverWavPath,
                            disclaimerConfig = disclaimerStore.state.value,
                            watermarkConfig = watermarkStore.state.value,
                            hardsubMask = hardsubMaskStore.state.value,
                            bgmConfig = bgmStore.state.value,
                            originalAudioEnvelope = _syncConfig.value.toOriginalAudioEnvelopeConfig(),
                            copyrightShield = copyrightShieldStore.state.value,
                            kenBurnsConfig = kenBurnsStore.state.value,
                            climaxRiserIntroMs = if (climaxPlan != null && cfgSnapshot.includeImpactSfx) climaxPlan.durationMs else 0L,
                        )
                        val outFile = timelineVideoExporter.exportTimelineVideo(
                            state = renderState,
                            checkpointFingerprint = checkpointFingerprint,
                            onSegmentCheckpointSaved = { segIdx, totalSeg, segFile ->
                                val updatedSegs = activeCheckpointRecord.completedSegmentPaths + (segIdx to segFile.absolutePath)
                                activeCheckpointRecord = activeCheckpointRecord.copy(
                                    stage = RecapCheckpointStage.SEGMENTS_PARTIAL,
                                    updatedAtMs = System.currentTimeMillis(),
                                    completedSegmentPaths = updatedSegs,
                                    totalSegments = totalSeg,
                                )
                                RecapCheckpointEngine.saveCheckpoint(checkpointRoot, activeCheckpointRecord)
                            },
                        ) { p ->
                            val label = "Viral Karaoke + Motion MP4 (${(p * 100).toInt()}%)…"
                            _muxExportState.value = MuxExportState.Muxing(label, 0.55f + p * 0.45f)
                            _zeroKeyPipelineState.update {
                                it.copy(
                                    status = ZeroKeyAutoPipelineStatus.Running(
                                        stepIndex = currentStep,
                                        totalSteps = totalSteps,
                                        stageTitle = stageMuxTitle,
                                        detail = label,
                                        progress = (0.72f + p * 0.27f).coerceIn(0.72f, 0.99f),
                                    )
                                )
                            }
                        }
                        _measuredCueDurations.value = preparedTimeline.report.segments.associate { it.cueIndex to it.measuredSpeechMs }
                        _muxExportState.value = MuxExportState.Ready(
                            outputFilePath = outFile.absolutePath,
                            syncedSrtContent = preparedTimeline.report.syncedSrtContent,
                            report = preparedTimeline.report,
                            hasSubtitleTrackInMp4 = true,
                        )
                        exportedMp4Path = outFile.absolutePath
                    } else {
                        val muxResult = videoAudioMuxer.muxVideoWithPreparedTimeline(
                            sourceVideoUri = pickedVideo.uri,
                            prepared = preparedTimeline,
                            config = _syncConfig.value,
                            climaxIntroPlan = climaxPlan,
                            includeImpactSfx = cfgSnapshot.includeImpactSfx,
                            onProgress = { label, p ->
                                _muxExportState.value = MuxExportState.Muxing(label, p)
                                val remapped = ((p - 0.55f) / 0.45f).coerceIn(0f, 1f)
                                _zeroKeyPipelineState.update {
                                    it.copy(
                                        status = ZeroKeyAutoPipelineStatus.Running(
                                            stepIndex = currentStep,
                                            totalSteps = totalSteps,
                                            stageTitle = stageMuxTitle,
                                            detail = label,
                                            progress = (0.72f + remapped * 0.27f).coerceIn(0.72f, 0.99f),
                                        )
                                    )
                                }
                            },
                        )
                        val measured = muxResult.report.segments.associate { it.cueIndex to it.measuredSpeechMs }
                        _measuredCueDurations.value = measured
                        _muxExportState.value = MuxExportState.Ready(
                            outputFilePath = muxResult.mp4File.absolutePath,
                            syncedSrtContent = muxResult.report.syncedSrtContent,
                            report = muxResult.report,
                            hasSubtitleTrackInMp4 = muxResult.hasSubtitleTrackInMp4,
                        )
                        exportedMp4Path = muxResult.mp4File.absolutePath
                    }
                } else {
                    val readyVoice = synthesizeFullVoiceAudioBlocking(
                        textOverride = finalResult.fullScript,
                    ) { doneSeg, totalSeg, segProg ->
                        val overallBase = 0.44f + segProg * 0.52f
                        _zeroKeyPipelineState.update {
                            it.copy(
                                status = ZeroKeyAutoPipelineStatus.Running(
                                    stepIndex = voiceStepIndex,
                                    totalSteps = totalSteps,
                                    stageTitle = stageVoiceTitle,
                                    detail = "${_selectedVoice.value.shortBurmeseName} ($doneSeg/$totalSeg)",
                                    progress = overallBase.coerceIn(0.44f, 0.96f),
                                )
                            )
                        }
                    }
                    finalVoiceWavPath = readyVoice.wavFilePath
                    finalVoiceLabel = readyVoice.voiceName
                    if (climaxPlan != null && pickedVideo != null) {
                        applyClimaxIntroToTimelineState(
                            plan = climaxPlan,
                            result = finalResult,
                            pickedVideo = pickedVideo,
                            voiceWavPath = finalVoiceWavPath,
                            includeImpactSfx = cfgSnapshot.includeImpactSfx,
                        )
                    }
                }

                withContext(Dispatchers.IO) {
                    RecapCheckpointEngine.clearCheckpoint(checkpointRoot, checkpointFingerprint)
                }

                val climaxTag = if (climaxPlan != null) " • 🔥 3s Intro" else ""
                val doneSummary = if (exportedMp4Path != null) {
                    "Recap (${finalResult.paragraphs.size} ပိုဒ်)$climaxTag + $finalVoiceLabel + Synced MP4 ပြီးဆုံးပါပြီ"
                } else {
                    "Recap (${finalResult.paragraphs.size} ပိုဒ်) + $finalVoiceLabel အသံ ပြီးဆုံးပါပြီ"
                }
                _zeroKeyPipelineState.update {
                    it.copy(
                        resumableCheckpointLabel = null,
                        resumableCheckpointStageLabel = null,
                        status = ZeroKeyAutoPipelineStatus.Completed(
                            summaryMm = doneSummary,
                            exportedMp4Path = exportedMp4Path,
                            voiceWavPath = finalVoiceWavPath,
                            climaxIntroPlan = climaxPlan,
                            isZeroKeyPath = !hasUserGeminiKeys(),
                        )
                    )
                }
                _snackbarEvents.tryEmit(doneSummary)
            } catch (e: CancellationException) {
                refreshZeroKeyCheckpointAndSafety()
                throw e
            } catch (e: Exception) {
                refreshZeroKeyCheckpointAndSafety()
                Log.e(TAG, "Zero-Key Full Auto Pipeline failed", e)
                val msg = when {
                    GeminiRecapAiRepository.isGeoLocationBlockedError(e) ->
                        app.getString(R.string.err_gemini_geo_blocked)
                    GeminiRecapAiRepository.isModelOverloadedOrUnavailableError(e) ->
                        app.getString(R.string.err_gemini_server_busy)
                    else -> e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: app.getString(R.string.err_processing_failed)
                }
                if (_uiState.value is RecapUiState.Processing) {
                    _uiState.value = RecapUiState.Error(msg)
                }
                _zeroKeyPipelineState.update {
                    it.copy(status = ZeroKeyAutoPipelineStatus.Failed(msg))
                }
                _snackbarEvents.tryEmit(msg)
            }
        }
    }

    // -------------------------------------------------------------------------
    // Word-by-Word Viral Karaoke Quick Presets & MP4 Burn-In Controls
    // -------------------------------------------------------------------------

    fun applyQuickKaraokePreset(preset: CapCutCaptionPreset) {
        val nextStyle = AnimatedCaptionEngine.applyCapCutPreset(
            current = _timelineEditorState.value.subtitleStyle,
            preset = preset,
        )
        val shouldBurn = preset != CapCutCaptionPreset.MYANMAR_CLASSIC
        _timelineEditorState.update { state ->
            state.copy(
                subtitleStyle = nextStyle,
                exportedFilePath = null,
                exportError = null,
            )
        }
        _syncConfig.update { it.copy(burnKaraokeSubtitlesInMp4 = shouldBurn) }
        _batchQueueState.update { state ->
            state.copy(
                config = state.config.copy(
                    karaokePreset = preset,
                    burnKaraokeSubtitles = shouldBurn,
                )
            )
        }
        _muxExportState.value = MuxExportState.Idle
        _snackbarEvents.tryEmit(
            getApplication<Application>().getString(R.string.karaoke_quick_applied_msg, preset.title)
        )
    }

    fun toggleBurnKaraokeInMuxExport(enabled: Boolean) {
        _syncConfig.update { it.copy(burnKaraokeSubtitlesInMp4 = enabled) }
        if (enabled) {
            _timelineEditorState.update { state ->
                val upgraded = if (state.subtitleStyle.captionAnimation == CaptionAnimationStyle.STATIC) {
                    AnimatedCaptionEngine.applyCapCutPreset(
                        state.subtitleStyle,
                        CapCutCaptionPreset.VIRAL_KARAOKE_PILL,
                    )
                } else {
                    state.subtitleStyle.copy(enabled = true)
                }
                state.copy(subtitleStyle = upgraded, exportedFilePath = null)
            }
        }
        _muxExportState.value = MuxExportState.Idle
    }

    // -------------------------------------------------------------------------
    // Overnight Auto-Pilot Multi-Movie Queue + Foreground Background Export (#5)
    // -------------------------------------------------------------------------

    private fun persistBatchQueueState() {
        val snapshot = _batchQueueState.value
        val app = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO + vmExceptionHandler) {
            runCatching {
                OvernightAutoPilotEngine.saveQueueState(
                    rootDir = OvernightAutoPilotEngine.queueRootDir(app),
                    items = snapshot.items,
                    config = snapshot.config,
                )
            }
        }
    }

    private fun refreshBatchThermalBadge() {
        val app = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO + vmExceptionHandler) {
            val safety = DeviceResourceGuard.evaluateRenderSafety(app, 180_000L)
            _batchQueueState.update { it.copy(thermalGuardBadge = safety.summaryLabel) }
        }
    }

    fun openBatchAutoQueue() {
        _batchQueueState.update { it.copy(isOpen = true, lastError = null) }
        refreshBatchThermalBadge()
    }

    fun closeBatchAutoQueue() {
        _batchQueueState.update { it.copy(isOpen = false) }
    }

    fun updateBatchQueueConfig(transform: (BatchQueueConfig) -> BatchQueueConfig) {
        _batchQueueState.update { it.copy(config = transform(it.config)) }
        persistBatchQueueState()
    }

    fun enqueueVideosToBatchQueue(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val app = getApplication<Application>()
        viewModelScope.launch(vmExceptionHandler) {
            val addedItems = mutableListOf<BatchQueueItem>()
            var invalidCount = 0
            val existingUris = _batchQueueState.value.items
                .mapNotNull { it.videoInfo?.uri?.toString() }
                .toHashSet()

            for (uri in uris) {
                if (existingUris.contains(uri.toString())) continue
                when (val inspected = withContext(Dispatchers.IO) { metadataReader.inspect(uri) }) {
                    is VideoInspectionResult.Valid -> {
                        val info = inspected.info
                        addedItems += BatchQueueItem(
                            id = java.util.UUID.randomUUID().toString(),
                            title = info.displayName,
                            sourceKind = BatchQueueSourceKind.LOCAL_VIDEO,
                            videoInfo = info,
                            durationMs = info.durationMs,
                            stageLabel = app.getString(R.string.batch_queue_item_pending),
                        )
                        existingUris += uri.toString()
                    }
                    is VideoInspectionResult.TooLong,
                    is VideoInspectionResult.Unreadable -> {
                        invalidCount++
                    }
                }
            }

            if (addedItems.isNotEmpty()) {
                _batchQueueState.update { state ->
                    state.copy(
                        items = state.items + addedItems,
                        lastError = null,
                    )
                }
                persistBatchQueueState()
                _snackbarEvents.tryEmit(
                    app.getString(R.string.batch_queue_added_videos_msg, addedItems.size)
                )
            } else if (invalidCount > 0) {
                _snackbarEvents.tryEmit(app.getString(R.string.err_video_unreadable))
            }
        }
    }

    fun enqueueBatchUrlsToQueue(rawMultiLineUrls: String) {
        val app = getApplication<Application>()
        val existingUrls = _batchQueueState.value.items
            .mapNotNull { it.videoUrl?.trim() }
            .toSet()
        val parsed = OvernightAutoPilotEngine.parseMultiUrlInput(
            rawText = rawMultiLineUrls,
            existingUrls = existingUrls,
        ).map {
            it.copy(stageLabel = app.getString(R.string.batch_queue_item_pending))
        }
        if (parsed.isEmpty()) {
            _snackbarEvents.tryEmit(app.getString(R.string.batch_queue_add_urls_none_valid))
            return
        }
        _batchQueueState.update { state ->
            state.copy(
                items = state.items + parsed,
                lastError = null,
            )
        }
        persistBatchQueueState()
        _snackbarEvents.tryEmit(app.getString(R.string.batch_queue_added_videos_msg, parsed.size))
    }

    fun enqueueCurrentInputToBatchQueue() {
        val app = getApplication<Application>()
        val selected = _selectedVideo.value
        val rawUrlText = _videoUrl.value.trim()
        val normalizedUrl = normalizeUrlOrNull(rawUrlText)
        when {
            selected != null -> {
                val alreadyExists = _batchQueueState.value.items.any {
                    it.videoInfo?.uri == selected.uri && it.status == BatchQueueItemStatus.PENDING
                }
                if (!alreadyExists) {
                    val activeSrt = (_uiState.value as? RecapUiState.Success)?.result?.srtContent
                        ?.takeIf { it.isNotBlank() }
                        ?: _timelineEditorState.value.subtitleCues
                            .takeIf { it.isNotEmpty() }
                            ?.let { SrtFormatter.renderSrt(it) }
                    val item = BatchQueueItem(
                        id = java.util.UUID.randomUUID().toString(),
                        title = selected.displayName,
                        sourceKind = BatchQueueSourceKind.LOCAL_VIDEO,
                        videoInfo = selected,
                        durationMs = selected.durationMs,
                        stageLabel = app.getString(R.string.batch_queue_item_pending),
                        attachedSrtContent = activeSrt,
                    )
                    _batchQueueState.update { it.copy(items = it.items + item, lastError = null) }
                    persistBatchQueueState()
                    _snackbarEvents.tryEmit(app.getString(R.string.batch_queue_added_videos_msg, 1))
                }
            }
            normalizedUrl != null -> {
                val item = BatchQueueItem(
                    id = java.util.UUID.randomUUID().toString(),
                    title = normalizedUrl.substringAfterLast('/').ifBlank { normalizedUrl }.take(48),
                    sourceKind = BatchQueueSourceKind.VIDEO_URL,
                    videoUrl = normalizedUrl,
                    stageLabel = app.getString(R.string.batch_queue_item_pending),
                )
                _batchQueueState.update { it.copy(items = it.items + item, lastError = null) }
                persistBatchQueueState()
                _snackbarEvents.tryEmit(app.getString(R.string.batch_queue_added_videos_msg, 1))
            }
            else -> {
                _snackbarEvents.tryEmit(app.getString(R.string.err_no_input))
            }
        }
    }

    fun copyBatchItemSocialKit(itemId: String) {
        val app = getApplication<Application>()
        val item = _batchQueueState.value.items.firstOrNull { it.id == itemId } ?: return
        val text = item.socialKitCopyText?.takeIf { it.isNotBlank() } ?: return
        val clipboard = app.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("${item.title} Social Kit", text))
        _snackbarEvents.tryEmit(app.getString(R.string.batch_queue_social_copied_msg))
    }

    fun removeBatchQueueItem(itemId: String) {
        if (_batchQueueState.value.isRunning) return
        _batchQueueState.update { state ->
            state.copy(items = state.items.filterNot { it.id == itemId })
        }
        persistBatchQueueState()
    }

    fun moveBatchQueueItem(itemId: String, delta: Int) {
        if (_batchQueueState.value.isRunning) return
        _batchQueueState.update { state ->
            val list = state.items.toMutableList()
            val idx = list.indexOfFirst { it.id == itemId }
            val targetIdx = (idx + delta).coerceIn(0, (list.size - 1).coerceAtLeast(0))
            if (idx >= 0 && idx != targetIdx) {
                val moved = list.removeAt(idx)
                list.add(targetIdx, moved)
            }
            state.copy(items = list)
        }
        persistBatchQueueState()
    }

    fun clearCompletedBatchItems() {
        _batchQueueState.update { state ->
            state.copy(
                items = state.items.filterNot {
                    it.status == BatchQueueItemStatus.COMPLETED || it.status == BatchQueueItemStatus.CANCELLED
                }
            )
        }
        persistBatchQueueState()
    }

    fun retryFailedBatchItems() {
        val app = getApplication<Application>()
        _batchQueueState.update { state ->
            state.copy(
                items = state.items.map { item ->
                    if (item.status == BatchQueueItemStatus.FAILED || item.status == BatchQueueItemStatus.CANCELLED) {
                        item.copy(
                            status = BatchQueueItemStatus.PENDING,
                            progress = 0f,
                            stageLabel = app.getString(R.string.batch_queue_item_pending),
                            errorMessage = null,
                        )
                    } else {
                        item
                    }
                },
                lastError = null,
            )
        }
        persistBatchQueueState()
    }

    fun startBatchAutoQueueProcessing() {
        val snapshot = _batchQueueState.value
        if (snapshot.isRunning) return
        val app = getApplication<Application>()
        val pendingIds = snapshot.items
            .filter { it.status == BatchQueueItemStatus.PENDING }
            .map { it.id }
        if (pendingIds.isEmpty()) {
            _snackbarEvents.tryEmit(app.getString(R.string.batch_queue_empty_pending_msg))
            return
        }

        ensureFreeBurmeseVoiceReadyForPipeline()
        val cfg = snapshot.config
        val lang = _targetLanguage.value
        val chunkMinutes = _chunkWindowMinutes.value
        val viralConfig = _viralScriptConfig.value
        val turboCfg = _turboConfig.value
        val useDirectOfflineAuto = cfg.zeroQuotaOfflineMode || (repository == null && !hasAnyAiBackend())
        val activeRepository = resolveRepository()
        val useParallelTts = turboCfg.enableParallelNeuralTts &&
            neuralVoiceConfig.value.engine != NeuralVoiceEngineType.DEVICE_TTS
        val varietyCast = _voiceVarietyCastEnabled.value
        val baseVoiceCfg = neuralVoiceStore.state.value
        val syncSnapshot = _syncConfig.value
        val checkpointRoot = RecapCheckpointEngine.checkpointRootDir(app)

        _batchQueueState.update { state ->
            state.copy(
                isRunning = true,
                currentItemIndex = 1,
                overallProgress = 0.02f,
                statusSummary = app.getString(R.string.batch_queue_starting_msg, pendingIds.size),
                lastError = null,
                lastCompletedSummary = null,
                cooldownRemainingSec = 0,
                cooldownBannerMessage = null,
            )
        }

        ExportJobRegistry.startBackgroundExport(
            context = app,
            title = "Overnight Auto-Pilot (${pendingIds.size} Videos)",
            initialDetail = app.getString(R.string.batch_queue_starting_msg, pendingIds.size),
            totalParts = pendingIds.size,
            startForegroundService = true,
            onCancelled = {
                _batchQueueState.update { state ->
                    state.copy(
                        isRunning = false,
                        statusSummary = app.getString(R.string.batch_queue_cancelled_msg),
                        cooldownRemainingSec = 0,
                        cooldownBannerMessage = null,
                        items = state.items.map { item ->
                            when (item.status) {
                                BatchQueueItemStatus.PROCESSING -> item.copy(
                                    status = BatchQueueItemStatus.CANCELLED,
                                    stageLabel = "Cancelled",
                                )
                                else -> item
                            }
                        },
                    )
                }
                persistBatchQueueState()
            },
        ) { reporter ->
            var succeeded = 0
            var failed = 0
            val total = pendingIds.size

            pendingIds.forEachIndexed { index, itemId ->
                val itemNumber = index + 1
                val currentItem = _batchQueueState.value.items.firstOrNull { it.id == itemId }
                    ?: return@forEachIndexed

                fun updateItem(transform: (BatchQueueItem) -> BatchQueueItem) {
                    _batchQueueState.update { st ->
                        val updatedItems = st.items.map { existing ->
                            if (existing.id == itemId) transform(existing) else existing
                        }
                        val itemProg = updatedItems.firstOrNull { it.id == itemId }?.progress ?: 0f
                        val overall = ((index.toFloat() + itemProg) / total.toFloat()).coerceIn(0f, 1f)
                        st.copy(
                            items = updatedItems,
                            currentItemIndex = itemNumber,
                            overallProgress = overall,
                            statusSummary = "${currentItem.title} ($itemNumber/$total)",
                        )
                    }
                }

                // Refresh Device Guard badge before starting each item
                val preJobSafety = withContext(Dispatchers.IO) {
                    DeviceResourceGuard.evaluateRenderSafety(
                        context = app,
                        totalTimelineDurationMs = currentItem.durationMs.coerceAtLeast(60_000L),
                    )
                }
                _batchQueueState.update { it.copy(thermalGuardBadge = preJobSafety.summaryLabel) }

                updateItem {
                    it.copy(
                        status = BatchQueueItemStatus.PROCESSING,
                        progress = 0.03f,
                        stageLabel = "Analyzing video & audio…",
                        errorMessage = null,
                    )
                }
                reporter.report("${currentItem.title}: Analyzing…", index.toFloat() / total, itemNumber, total)

                try {
                    val toolMode = _activeTool.value ?: DashboardTool.RECAP
                    val sourceId = currentItem.videoInfo?.uri?.toString()
                        ?: currentItem.videoUrl
                        ?: currentItem.title
                    val checkpointFingerprint = RecapCheckpointEngine.computeFingerprint(
                        sourceIdentifier = sourceId,
                        durationMs = currentItem.durationMs,
                        tool = toolMode,
                        language = lang,
                        extraTag = "batch_autopilot",
                    )
                    val loadedCheckpoint = withContext(Dispatchers.IO) {
                        RecapCheckpointEngine.loadLatestResumableCheckpoint(checkpointRoot, checkpointFingerprint)
                    }

                    val request: RecapRequest = when (currentItem.sourceKind) {
                        BatchQueueSourceKind.LOCAL_VIDEO -> {
                            val info = currentItem.videoInfo
                                ?: error("Video info missing for ${currentItem.title}")
                            RecapRequest.LocalVideo(
                                info = info,
                                toolMode = toolMode,
                                targetLanguage = lang,
                                chunkWindowMinutes = chunkMinutes,
                                viralScriptConfig = viralConfig,
                                turboConfig = turboCfg,
                            )
                        }
                        BatchQueueSourceKind.VIDEO_URL -> {
                            if (cfg.zeroQuotaOfflineMode && !currentItem.hasAttachedScript) {
                                error(app.getString(R.string.batch_queue_offline_url_error))
                            }
                            val url = currentItem.videoUrl ?: error("URL missing")
                            val fetchedMeta = if (cfg.zeroQuotaOfflineMode) {
                                null
                            } else {
                                runCatching {
                                    urlExtractor.extract(url, preferredLanguage = lang)
                                }.getOrNull()
                            }
                            RecapRequest.VideoUrl(
                                url = url,
                                toolMode = toolMode,
                                targetLanguage = lang,
                                chunkWindowMinutes = chunkMinutes,
                                extractedMetadata = fetchedMeta,
                                viralScriptConfig = viralConfig,
                                turboConfig = turboCfg,
                            )
                        }
                    }

                    var cachedBuckets: List<AudioEnergyBucket> = emptyList()
                    val attachedOfflineRecap = currentItem.attachedSrtContent?.takeIf { it.isNotBlank() }?.let { srt ->
                        OvernightAutoPilotEngine.buildRecapFromAttachedSrt(
                            title = currentItem.title,
                            durationMs = currentItem.durationMs,
                            srtContent = srt,
                            language = lang,
                            toolMode = toolMode,
                        )
                    }
                    val finalRecap = attachedOfflineRecap?.also { cached ->
                        updateItem {
                            it.copy(
                                progress = 0.35f,
                                stageLabel = "SRT Script Attached • 0 Quota (${cached.srtCues.size} cues)",
                            )
                        }
                    } ?: loadedCheckpoint?.recapResult?.also { cached ->
                        updateItem {
                            it.copy(
                                progress = 0.35f,
                                stageLabel = "♻️ Resumed Recap from Checkpoint (${cached.paragraphs.size} beats)",
                            )
                        }
                    } ?: run {
                        var attempt = 0
                        var lastErr: Throwable? = null
                        var resolved: RecapResult? = null
                        val maxAttempts = if (cfg.autoRetryTransientOnce) 2 else 1
                        while (attempt < maxAttempts && resolved == null) {
                            attempt++
                            try {
                                resolved = generateRecapWithZeroKeyAutoFallback(
                                    request = request,
                                    activeRepository = activeRepository,
                                    forceOfflineAuto = useDirectOfflineAuto,
                                    skipAssemblyStt = cfg.zeroQuotaOfflineMode,
                                    onScannedAudioBuckets = { buckets -> cachedBuckets = buckets },
                                    onProgressDetail = { _, stageProgress, detail ->
                                        val scaled = (stageProgress * 0.35f).coerceIn(0.04f, 0.36f)
                                        val label = ChunkProgressAndSpeakerEngine.stripStructuredChunkMarker(detail)
                                            ?.takeIf { it.isNotBlank() }
                                            ?: if (cfg.zeroQuotaOfflineMode) {
                                                "Offline Local Analysis (0 Quota)…"
                                            } else {
                                                "Writing Burmese Recap…"
                                            }
                                        updateItem { it.copy(progress = scaled, stageLabel = label) }
                                        val overall = ((index + scaled) / total).coerceIn(0f, 1f)
                                        reporter.report("${currentItem.title}: $label", overall, itemNumber, total)
                                    },
                                )
                            } catch (ce: CancellationException) {
                                throw ce
                            } catch (t: Throwable) {
                                lastErr = t
                                if (attempt < maxAttempts) {
                                    updateItem { it.copy(stageLabel = "Retrying once automatically…") }
                                    delay(1_200L)
                                }
                            }
                        }
                        val rawRecap = resolved ?: throw (lastErr ?: IllegalStateException("Recap generation failed"))
                        AutoDisclaimerFormatter.applyToRecapResult(rawRecap, disclaimerStore.state.value)
                    }

                    var activeCheckpoint = withContext(Dispatchers.IO) {
                        (loadedCheckpoint ?: RecapCheckpointRecord(
                            fingerprint = checkpointFingerprint,
                            sourceLabel = currentItem.title,
                            stage = RecapCheckpointStage.RECAP_READY,
                            updatedAtMs = System.currentTimeMillis(),
                            recapResult = finalRecap,
                        )).copy(
                            recapResult = finalRecap,
                            updatedAtMs = System.currentTimeMillis(),
                        ).also { rec ->
                            RecapCheckpointEngine.saveCheckpoint(checkpointRoot, rec)
                        }
                    }

                    val pickedVideo = currentItem.videoInfo
                    var hardsubMask = hardsubMaskStore.state.value
                    var kenBurnsCfg = kenBurnsStore.state.value
                    var climaxPlan: ClimaxIntroPlan? = null
                    var beatPeaks: List<Long> = emptyList()
                    var audioBuckets: List<AudioEnergyBucket> = cachedBuckets

                    if (pickedVideo != null) {
                        updateItem {
                            it.copy(
                                progress = 0.38f,
                                stageLabel = "Climax Intro, Hardsub & Motion scan…",
                            )
                        }
                        val (buckets, detectedBand) = coroutineScope {
                            val bDef = async(Dispatchers.IO) {
                                if (cachedBuckets.isNotEmpty()) {
                                    cachedBuckets
                                } else if (cfg.autoClimaxIntro || cfg.autoKenBurnsZoom) {
                                    runCatching {
                                        AutoHighlightEngine.scanVideoAudioEnergyBuckets(
                                            context = app,
                                            videoUri = pickedVideo.uri,
                                            durationMsHint = pickedVideo.durationMs,
                                            bucketCount = 48,
                                        )
                                    }.getOrDefault(emptyList())
                                } else {
                                    emptyList()
                                }
                            }
                            val hDef = async(Dispatchers.IO) {
                                if (cfg.autoDetectHardsub) {
                                    runCatching {
                                        AutoHardsubSpotterEngine.scanVideoForHardsubBand(
                                            context = app,
                                            videoUri = pickedVideo.uri,
                                            durationMsHint = pickedVideo.durationMs,
                                            preferredMode = hardsubMask.mode,
                                            tintColorArgb = hardsubMask.tintColorArgb,
                                        )
                                    }.getOrNull()
                                } else {
                                    null
                                }
                            }
                            bDef.await() to hDef.await()
                        }
                        audioBuckets = buckets
                        if (detectedBand != null) {
                            hardsubMask = detectedBand.maskConfig
                        }
                        if (cfg.autoClimaxIntro) {
                            climaxPlan = detectClimaxIntroPlan(
                                result = finalRecap,
                                pickedVideo = pickedVideo,
                                precomputedAudioBuckets = audioBuckets,
                            )
                        }
                        if (cfg.autoKenBurnsZoom) {
                            kenBurnsCfg = KenBurnsMotionEngine.applyPreset(KenBurnsMotionPreset.REELS_DYNAMIC)
                            beatPeaks = withContext(Dispatchers.Default) {
                                KenBurnsMotionEngine.extractBeatPeaks(
                                    audioBuckets = audioBuckets,
                                    cues = finalRecap.srtCues,
                                    totalDurationMs = pickedVideo.durationMs.coerceAtLeast(15_000L),
                                )
                            }
                        }
                    }

                    val timelineRecap = if (climaxPlan != null) {
                        val rebasedCues = ViralClimaxIntroEngine.buildRebasedCuesWithClimaxIntro(
                            mainCues = finalRecap.srtCues,
                            introPlan = climaxPlan,
                        )
                        finalRecap.copy(
                            srtCues = rebasedCues,
                            srtContent = SrtFormatter.renderSrt(rebasedCues),
                            durationMs = finalRecap.durationMs + climaxPlan.durationMs,
                        )
                    } else {
                        finalRecap
                    }

                    updateItem { it.copy(progress = 0.44f, stageLabel = "Synthesizing Burmese Voiceover…") }
                    val cachedVoicePcm = withContext(Dispatchers.IO) {
                        val wavPath = activeCheckpoint.voiceWavPath?.takeIf { it.isNotBlank() }
                        val wavFile = wavPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 44L }
                        if (wavFile != null) {
                            runCatching { wavFile to PcmWavUtils.readWavPcmFromFile(wavFile) }.getOrNull()
                        } else {
                            null
                        }
                    }

                    val preparedVoice = if (cachedVoicePcm != null) {
                        val (cachedWavFile, parsedPcm) = cachedVoicePcm
                        val rebuiltReport = SyncTimelinePlanner.planTimeline(
                            cues = timelineRecap.srtCues,
                            measuredDurationsMs = emptyMap(),
                            videoDurationMs = timelineRecap.durationMs,
                            config = syncSnapshot,
                        )
                        updateItem {
                            it.copy(progress = 0.66f, stageLabel = "♻️ Restored Voiceover WAV from Checkpoint")
                        }
                        PreparedVoiceTimeline(
                            wavFile = cachedWavFile,
                            voiceTrackPcm = parsedPcm.samplesMono,
                            sampleRate = parsedPcm.sampleRate,
                            report = rebuiltReport,
                            synthesizedCueCount = timelineRecap.srtCues.size,
                        )
                    } else {
                        videoAudioMuxer.prepareVoiceTimeline(
                            result = timelineRecap,
                            config = syncSnapshot,
                            ttsSpeaker = activeTtsSpeaker,
                            allowParallelSynthesis = useParallelTts,
                            varietyCastEnabled = varietyCast,
                            baseVoiceConfig = baseVoiceCfg,
                            dollarSafeConfig = _dollarSafeConfig.value,
                            onProgress = { label, p ->
                                val scaled = (0.44f + (p / 0.52f).coerceIn(0f, 1f) * 0.22f).coerceIn(0.44f, 0.66f)
                                updateItem { it.copy(progress = scaled, stageLabel = label) }
                                val overall = ((index + scaled) / total).coerceIn(0f, 1f)
                                reporter.report("${currentItem.title}: $label", overall, itemNumber, total)
                            },
                        )
                    }

                    var voiceWavPath = preparedVoice.wavFile?.absolutePath
                    val initialWavPath = voiceWavPath
                    if (initialWavPath != null) {
                        activeCheckpoint = withContext(Dispatchers.IO) {
                            val cpDir = RecapCheckpointEngine.checkpointDirFor(checkpointRoot, checkpointFingerprint)
                            val stableWav = File(cpDir, "voiceover.wav")
                            val srcFile = File(initialWavPath)
                            if (srcFile.absolutePath != stableWav.absolutePath && srcFile.exists()) {
                                runCatching { srcFile.copyTo(stableWav, overwrite = true) }
                            }
                            val savedWavPath = if (stableWav.exists() && stableWav.length() > 44L) {
                                stableWav.absolutePath
                            } else {
                                initialWavPath
                            }
                            voiceWavPath = savedWavPath
                            activeCheckpoint.copy(
                                stage = if (activeCheckpoint.completedSegmentPaths.isNotEmpty()) {
                                    RecapCheckpointStage.SEGMENTS_PARTIAL
                                } else {
                                    RecapCheckpointStage.VOICE_READY
                                },
                                updatedAtMs = System.currentTimeMillis(),
                                voiceWavPath = savedWavPath,
                            ).also { rec ->
                                RecapCheckpointEngine.saveCheckpoint(checkpointRoot, rec)
                            }
                        }
                    }

                    var exportedMp4Path: String? = null
                    var savedGallery = false
                    var generatedSocialKitBundle: String? = null
                    var generatedSocialKit: AutoSocialKit? = null
                    var generatedThumbPath: String? = null
                    var thumbSavedGallery = false
                    var splitPartCount = 0

                    // Optional Deliverable A: Auto Social Kit (Titles + Hook + Caption + Hashtags)
                    if (cfg.autoGenerateSocialKit) {
                        updateItem { it.copy(progress = 0.67f, stageLabel = "Writing Viral Social Kit…") }
                        val platform = _selectedSocialPlatform.value
                        val useAiKit = hasAnyAiBackend() && !apiKeyState.value.geminiQuotaSaverEnabled
                        val kit = if (useAiKit) {
                            runCatching {
                                val prompt = AutoSocialKitGenerator.buildPrompt(
                                    sourceTitle = finalRecap.sourceTitle,
                                    scriptText = finalRecap.fullScript,
                                    platform = platform,
                                    targetLanguage = finalRecap.targetLanguage,
                                )
                                val raw = executeTextWithGeminiPool(
                                    userPrompt = prompt,
                                    style = GeminiTextGenerationStyle.RECAP_SCRIPT,
                                    contextText = null,
                                    rawMode = true,
                                ).first
                                AutoSocialKitGenerator.parseAiSocialKitResponse(
                                    rawResponse = raw,
                                    fallbackTitle = finalRecap.sourceTitle,
                                    platform = platform,
                                    targetLanguage = finalRecap.targetLanguage,
                                )
                            }.getOrElse {
                                AutoSocialKitGenerator.buildDemoKit(finalRecap, platform)
                            }
                        } else {
                            AutoSocialKitGenerator.buildDemoKit(finalRecap, platform)
                        }
                        generatedSocialKit = kit
                        generatedSocialKitBundle = OvernightAutoPilotEngine.formatSocialKitClipboardBundle(
                            sourceTitle = currentItem.title,
                            kit = kit,
                        )
                    }

                    if (pickedVideo != null) {
                        val useTimelineRenderer = cfg.burnKaraokeSubtitles || cfg.autoKenBurnsZoom || cfg.autoDetectHardsub
                        if (useTimelineRenderer) {
                            val rawClip = listOf(
                                TimelineClip(
                                    id = "clip_1",
                                    label = "Clip 1",
                                    sourceUri = pickedVideo.uri,
                                    sourceStartMs = 0L,
                                    sourceEndMs = pickedVideo.durationMs.coerceAtLeast(3_000L),
                                    speed = 1.0f,
                                )
                            )
                            val clips = if (climaxPlan != null) {
                                ViralClimaxIntroEngine.buildClimaxIntroPrependedClips(
                                    mainClips = rawClip,
                                    sourceUri = pickedVideo.uri,
                                    introPlan = climaxPlan,
                                )
                            } else {
                                rawClip
                            }
                            val subtitleStyle = if (cfg.burnKaraokeSubtitles) {
                                AnimatedCaptionEngine.applyCapCutPreset(
                                    _timelineEditorState.value.subtitleStyle,
                                    cfg.karaokePreset,
                                )
                            } else {
                                SubtitleStyleConfig(enabled = false)
                            }
                            val renderState = TimelineEditorState(
                                sourceTitle = pickedVideo.displayName,
                                sourceWidthPx = pickedVideo.width?.takeIf { it > 0 } ?: 1920,
                                sourceHeightPx = pickedVideo.height?.takeIf { it > 0 } ?: 1080,
                                clips = clips,
                                subtitleCues = preparedVoice.report.syncedCues,
                                subtitleStyle = subtitleStyle,
                                voiceOverWavPath = voiceWavPath,
                                disclaimerConfig = disclaimerStore.state.value,
                                watermarkConfig = watermarkStore.state.value,
                                hardsubMask = hardsubMask,
                                bgmConfig = bgmStore.state.value,
                                originalAudioEnvelope = syncSnapshot.toOriginalAudioEnvelopeConfig(),
                                copyrightShield = copyrightShieldStore.state.value,
                                kenBurnsConfig = kenBurnsCfg,
                                kenBurnsBeatPeaksMs = beatPeaks,
                                climaxRiserIntroMs = climaxPlan?.durationMs ?: 0L,
                                exportResolutionPreset = _timelineEditorState.value.exportResolutionPreset,
                            )
                            val renderedFile = timelineVideoExporter.exportTimelineVideo(
                                state = renderState,
                                checkpointFingerprint = checkpointFingerprint,
                                onSegmentCheckpointSaved = { segIdx, totalSeg, segFile ->
                                    val updatedSegs = activeCheckpoint.completedSegmentPaths + (segIdx to segFile.absolutePath)
                                    activeCheckpoint = activeCheckpoint.copy(
                                        stage = RecapCheckpointStage.SEGMENTS_PARTIAL,
                                        updatedAtMs = System.currentTimeMillis(),
                                        completedSegmentPaths = updatedSegs,
                                        totalSegments = totalSeg,
                                    )
                                    RecapCheckpointEngine.saveCheckpoint(checkpointRoot, activeCheckpoint)
                                },
                            ) { p ->
                                val scaled = (0.68f + p * 0.24f).coerceIn(0.68f, 0.92f)
                                val label = "Exporting Viral MP4 (${(p * 100).toInt()}%)…"
                                updateItem { it.copy(progress = scaled, stageLabel = label) }
                                val overall = ((index + scaled) / total).coerceIn(0f, 1f)
                                reporter.report("${currentItem.title}: $label", overall, itemNumber, total)
                            }
                            exportedMp4Path = renderedFile.absolutePath
                        } else {
                            val muxResult = videoAudioMuxer.muxVideoWithPreparedTimeline(
                                sourceVideoUri = pickedVideo.uri,
                                prepared = preparedVoice,
                                config = syncSnapshot,
                                climaxIntroPlan = climaxPlan,
                                includeImpactSfx = true,
                                onProgress = { label, p ->
                                    val scaled = (0.68f + ((p - 0.55f) / 0.45f).coerceIn(0f, 1f) * 0.24f).coerceIn(0.68f, 0.92f)
                                    updateItem { it.copy(progress = scaled, stageLabel = label) }
                                    val overall = ((index + scaled) / total).coerceIn(0f, 1f)
                                    reporter.report("${currentItem.title}: $label", overall, itemNumber, total)
                                },
                            )
                            exportedMp4Path = muxResult.mp4File.absolutePath
                        }

                        val safeName = currentItem.title
                            .substringBeforeLast('.')
                            .replace(Regex("[^A-Za-z0-9_\\-]"), "_")
                            .take(28)
                            .ifBlank { "episode_$itemNumber" }

                        // Optional Deliverable B: Climax Cover Thumbnail PNG
                        if (cfg.autoExportThumbnailCover) {
                            updateItem { it.copy(progress = 0.93f, stageLabel = "Rendering Cover Thumbnail PNG…") }
                            runCatching {
                                val climaxCaptureMs = climaxPlan?.sourceStartMs
                                    ?: ((pickedVideo.durationMs * 0.45f).toLong().coerceAtLeast(1_000L))
                                val frameBmp = ThumbnailCoverEngine.captureVideoFrame(
                                    context = app,
                                    videoUri = pickedVideo.uri,
                                    timestampMs = climaxCaptureMs,
                                    maxDimensionPx = 1280,
                                )
                                val isPortrait = (pickedVideo.height ?: 0) > (pickedVideo.width ?: 0)
                                val aspect = if (isPortrait) ThumbnailAspectRatio.REELS_9_16 else ThumbnailAspectRatio.YOUTUBE_16_9
                                val headline = ThumbnailCoverEngine.buildDefaultHeadlineSuggestions(
                                    sourceTitle = currentItem.title,
                                    kit = generatedSocialKit,
                                    paragraphs = finalRecap.paragraphs,
                                ).firstOrNull() ?: currentItem.title
                                val wm = watermarkStore.state.value
                                val thumbState = ThumbnailMakerState(
                                    aspectRatio = aspect,
                                    templateStyle = ThumbnailTemplateStyle.CINEMA_BOTTOM,
                                    backgroundSource = if (frameBmp != null) {
                                        ThumbnailBackgroundSource.VIDEO_FRAME
                                    } else {
                                        ThumbnailBackgroundSource.STUDIO_GRADIENT
                                    },
                                    capturedFrameBitmap = frameBmp,
                                    headlineText = headline,
                                    badgeText = generatedSocialKit?.thumbnailTexts?.firstOrNull() ?: "MINI RECAP",
                                    channelTag = wm.text.ifBlank { "@MiniRecap" },
                                    showChannelLogo = wm.logoUriString != null,
                                    logoUriString = wm.logoUriString,
                                )
                                val coverBmp = ThumbnailCoverEngine.renderHighResThumbnailBitmap(app, thumbState)
                                try {
                                    val coverDir = File(
                                        OvernightAutoPilotEngine.queueRootDir(app),
                                        "covers",
                                    ).apply { mkdirs() }
                                    val coverFile = File(coverDir, "${safeName}_${itemId.take(6)}_cover.png")
                                    withContext(Dispatchers.IO) {
                                        coverFile.outputStream().use { out ->
                                            coverBmp.compress(Bitmap.CompressFormat.PNG, 95, out)
                                        }
                                    }
                                    generatedThumbPath = coverFile.absolutePath
                                    if (cfg.autoSaveToGallery) {
                                        thumbSavedGallery = runCatching {
                                            deviceMediaSaver.saveImageBitmapToGallery(
                                                bitmap = coverBmp,
                                                fileName = "mini_recap_cover_${safeName}_${System.currentTimeMillis()}.png",
                                            )
                                            true
                                        }.getOrDefault(false)
                                    }
                                } finally {
                                    runCatching { frameBmp?.recycle() }
                                    runCatching { coverBmp.recycle() }
                                }
                            }
                        }

                        // Optional Deliverable C: Auto-Split finished MP4 into TikTok/Reels parts
                        val renderedOutPath = exportedMp4Path
                        if (cfg.autoSplitPartsEnabled && renderedOutPath != null) {
                            val renderedFile = File(renderedOutPath)
                            val totalTimelineMs = preparedVoice.report.totalTimelineMs.coerceAtLeast(pickedVideo.durationMs)
                            val splitChunkMs = cfg.splitPartDurationSec.coerceIn(30, 600) * 1000L
                            if (renderedFile.exists() && totalTimelineMs > splitChunkMs + 5_000L) {
                                updateItem { it.copy(progress = 0.95f, stageLabel = "Splitting TikTok/Reels Parts…") }
                                val totalPartsCount = BatchSplitExportPlanner.estimatePartCount(
                                    totalDurationMs = totalTimelineMs,
                                    partDurationSec = cfg.splitPartDurationSec,
                                )
                                val srcUri = Uri.fromFile(renderedFile)
                                for (pIdx in 0 until totalPartsCount) {
                                    val startMs = pIdx * splitChunkMs
                                    val endMs = minOf(totalTimelineMs, (pIdx + 1) * splitChunkMs)
                                    if (endMs - startMs < 2_000L) continue
                                    val partClip = TimelineClip(
                                        id = "split_${pIdx + 1}",
                                        label = "Part ${pIdx + 1}",
                                        sourceUri = srcUri,
                                        sourceStartMs = startMs,
                                        sourceEndMs = endMs,
                                        speed = 1.0f,
                                    )
                                    val partFile = runCatching {
                                        FastMp4KeyframeCutter.fastCutPartsToMp4(
                                            context = app,
                                            sourceUri = srcUri,
                                            clips = listOf(partClip),
                                            onProgress = {},
                                        )
                                    }.getOrNull()
                                    if (partFile != null) {
                                        splitPartCount++
                                        if (cfg.autoSaveToGallery) {
                                            runCatching {
                                                deviceMediaSaver.saveVideoToGallery(
                                                    sourceFile = partFile,
                                                    fileName = "mini_recap_${safeName}_part${pIdx + 1}of${totalPartsCount}.mp4",
                                                    onProgress = { _, _, _ -> },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (cfg.autoSaveToGallery && renderedOutPath != null) {
                            updateItem { it.copy(progress = 0.97f, stageLabel = "Saving to Gallery…") }
                            savedGallery = runCatching {
                                deviceMediaSaver.saveVideoToGallery(
                                    sourceFile = File(renderedOutPath),
                                    fileName = "mini_recap_batch_${safeName}_${System.currentTimeMillis()}.mp4",
                                    onProgress = { _, _, _ -> },
                                )
                                true
                            }.getOrDefault(false)
                        }
                    }

                    // Clear per-movie stage checkpoint upon successful completion
                    withContext(Dispatchers.IO) {
                        RecapCheckpointEngine.clearCheckpoint(checkpointRoot, checkpointFingerprint)
                    }

                    succeeded++
                    updateItem {
                        it.copy(
                            status = BatchQueueItemStatus.COMPLETED,
                            progress = 1f,
                            stageLabel = if (savedGallery) "Saved to Gallery ✓" else "Ready ✓",
                            exportedMp4Path = exportedMp4Path,
                            voiceWavPath = voiceWavPath,
                            savedToGallery = savedGallery,
                            cueCount = finalRecap.srtCues.size,
                            recapResult = finalRecap,
                            thumbnailPath = generatedThumbPath,
                            thumbnailSavedToGallery = thumbSavedGallery,
                            socialKitCopyText = generatedSocialKitBundle,
                            splitPartCount = splitPartCount,
                        )
                    }
                    persistBatchQueueState()
                } catch (e: CancellationException) {
                    updateItem { it.copy(status = BatchQueueItemStatus.CANCELLED, stageLabel = "Cancelled") }
                    persistBatchQueueState()
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Batch queue item failed: ${currentItem.title}", e)
                    failed++
                    val err = e.message?.takeIf { it.isNotBlank() } ?: app.getString(R.string.err_processing_failed)
                    updateItem {
                        it.copy(
                            status = BatchQueueItemStatus.FAILED,
                            stageLabel = "Failed",
                            errorMessage = err,
                        )
                    }
                    _batchQueueState.update { it.copy(lastError = err) }
                    persistBatchQueueState()
                }

                // Inter-job Thermal & RAM Cooldown Guard before next movie
                if (cfg.thermalSafeInterJobCooldown && index < pendingIds.lastIndex) {
                    val postJobSafety = withContext(Dispatchers.IO) {
                        DeviceResourceGuard.evaluateRenderSafety(app, 180_000L)
                    }
                    val cooldownSec = OvernightAutoPilotEngine.computeInterJobCooldownSeconds(postJobSafety)
                    _batchQueueState.update { it.copy(thermalGuardBadge = postJobSafety.summaryLabel) }
                    if (cooldownSec > 0) {
                        for (secLeft in cooldownSec downTo 1) {
                            val msg = app.getString(R.string.batch_queue_cooldown_banner, secLeft)
                            _batchQueueState.update {
                                it.copy(
                                    cooldownRemainingSec = secLeft,
                                    cooldownBannerMessage = msg,
                                )
                            }
                            reporter.report(
                                detail = msg,
                                progress = ((index + 1f) / total).coerceIn(0f, 1f),
                                currentPart = itemNumber,
                                totalParts = total,
                            )
                            delay(1_000L)
                        }
                        _batchQueueState.update {
                            it.copy(
                                cooldownRemainingSec = 0,
                                cooldownBannerMessage = null,
                            )
                        }
                    }
                }
            }

            val doneMsg = app.getString(R.string.batch_queue_completed_summary, succeeded, total, failed)
            _batchQueueState.update { state ->
                state.copy(
                    isRunning = false,
                    overallProgress = 1f,
                    statusSummary = doneMsg,
                    lastCompletedSummary = doneMsg,
                    cooldownRemainingSec = 0,
                    cooldownBannerMessage = null,
                )
            }
            persistBatchQueueState()
            _snackbarEvents.tryEmit(doneMsg)
            doneMsg
        }
    }

    fun cancelBatchAutoQueueProcessing() {
        ExportJobRegistry.cancelActiveExport()
    }

    fun saveBatchQueueItemToGallery(itemId: String) {
        val item = _batchQueueState.value.items.firstOrNull { it.id == itemId } ?: return
        val path = item.exportedMp4Path ?: return
        val app = getApplication<Application>()
        viewModelScope.launch(vmExceptionHandler) {
            val saved = runCatching {
                val safeName = item.title
                    .substringBeforeLast('.')
                    .replace(Regex("[^A-Za-z0-9_\\-]"), "_")
                    .take(28)
                    .ifBlank { "batch_recap" }
                deviceMediaSaver.saveVideoToGallery(
                    sourceFile = File(path),
                    fileName = "mini_recap_${safeName}_${System.currentTimeMillis()}.mp4",
                    onProgress = { _, _, _ -> },
                )
                true
            }.getOrDefault(false)
            if (saved) {
                _batchQueueState.update { st ->
                    st.copy(
                        items = st.items.map {
                            if (it.id == itemId) it.copy(savedToGallery = true, stageLabel = "Saved to Gallery ✓") else it
                        }
                    )
                }
                _snackbarEvents.tryEmit(app.getString(R.string.save_completed_gallery))
            } else {
                _snackbarEvents.tryEmit(app.getString(R.string.msg_mp4_save_failed))
            }
        }
    }

    fun openBatchQueueItemInTimeline(itemId: String) {
        val item = _batchQueueState.value.items.firstOrNull { it.id == itemId } ?: return
        val recap = item.recapResult
        _measuredCueDurations.value = emptyMap()
        _audioOutputState.value = AudioOutputUiState.Idle
        _selectedVideo.value = item.videoInfo
        _syncedVoiceWavPath.value = item.voiceWavPath
        if (recap != null) {
            _rawSuccessResult = recap
            _initialRawSuccessResult = recap
            _editableCues.value = InlineScriptSrtEditorEngine.ensureAlignedCues(recap)
            _hasScriptEdits.value = false
            _uiState.value = RecapUiState.Success(recap)
            _segmentSourceDraft.value = recap.fullScript
        }
        val preset = _batchQueueState.value.config.karaokePreset
        closeBatchAutoQueue()
        openTimelineEditor()
        _timelineEditorState.update { st ->
            st.copy(
                subtitleStyle = AnimatedCaptionEngine.applyCapCutPreset(st.subtitleStyle, preset),
                voiceOverWavPath = item.voiceWavPath ?: st.voiceOverWavPath,
                exportedFilePath = item.exportedMp4Path,
            )
        }
    }

    fun checkForAppUpdate(manual: Boolean = true) {
        val currentState = _appUpdateState.value
        if (currentState is AppUpdateUiState.Downloading) return
        if (!manual && (currentState is AppUpdateUiState.Available || currentState is AppUpdateUiState.ReadyToInstall)) {
            return
        }

        updateCheckJob?.cancel()
        updateCheckJob = viewModelScope.launch(Dispatchers.IO + vmExceptionHandler) {
            try {
                if (manual) {
                    _appUpdateState.value = AppUpdateUiState.Checking
                }
                val app = getApplication<Application>()
                val result = appUpdateManager.checkLatestReleaseDetailedBlocking(
                    currentVersionName = BuildConfig.VERSION_NAME,
                    currentVersionCode = BuildConfig.VERSION_CODE,
                )

                when (result) {
                    is AppUpdateCheckResult.UpdateAvailable -> {
                        Log.i(
                            TAG,
                            "App update available: remote=${result.release.tagName}, local=${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                        )
                        if (manual) {
                            clearDismissedUpdateTag()
                            _appUpdateState.value = AppUpdateUiState.Available(result.release)
                        } else if (isUpdateTagDismissed(result.release.tagName)) {
                            _appUpdateState.value = AppUpdateUiState.Dismissed(result.release)
                        } else {
                            _appUpdateState.value = AppUpdateUiState.Available(result.release)
                        }
                    }

                    is AppUpdateCheckResult.UpToDate -> {
                        Log.d(
                            TAG,
                            "App is up to date: remote=${result.latestTagName}, noReleases=${result.noReleasesPublished}, local=${result.currentVersionName} (${result.currentVersionCode})",
                        )
                        clearDismissedUpdateTag()
                        _appUpdateState.value = AppUpdateUiState.UpToDate(
                            latestTagName = result.latestTagName,
                            noReleasesPublished = result.noReleasesPublished,
                        )
                        if (manual) {
                            val upToDateMsg = if (result.noReleasesPublished) {
                                app.getString(R.string.update_no_releases_up_to_date_msg)
                            } else {
                                app.getString(
                                    R.string.update_up_to_date_msg,
                                    "v${BuildConfig.VERSION_NAME}",
                                )
                            }
                            _snackbarEvents.tryEmit(upToDateMsg)
                            _toastEvents.trySend(upToDateMsg)
                        }
                    }

                    is AppUpdateCheckResult.MissingApkAsset -> {
                        Log.w(
                            TAG,
                            "Newer GitHub release ${result.releaseTag} has no .apk asset (${result.releaseUrl})",
                        )
                        val msg = app.getString(R.string.update_missing_apk_toast, result.releaseTag)
                        if (manual) {
                            _appUpdateState.value = AppUpdateUiState.CheckFailed(message = msg)
                            _toastEvents.trySend(msg)
                            _snackbarEvents.tryEmit(msg)
                        } else {
                            _appUpdateState.value = AppUpdateUiState.Idle
                        }
                    }

                    is AppUpdateCheckResult.Error -> {
                        Log.e(
                            TAG,
                            "App update check failed (http=${result.httpCode}): ${result.message}",
                        )
                        val errorToast = app.getString(R.string.update_check_error_toast, result.message)
                        if (manual) {
                            _appUpdateState.value = AppUpdateUiState.CheckFailed(
                                message = result.message,
                                httpCode = result.httpCode,
                            )
                            _toastEvents.trySend(errorToast)
                            _snackbarEvents.tryEmit(errorToast)
                        } else {
                            _appUpdateState.value = AppUpdateUiState.Idle
                        }
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w(TAG, "Unexpected update check error", t)
                if (!manual) {
                    _appUpdateState.value = AppUpdateUiState.Idle
                } else {
                    _appUpdateState.value = AppUpdateUiState.CheckFailed(message = t.message ?: "Update check failed")
                }
            }
        }
    }

    fun startAppUpdateDownload(release: AppUpdateReleaseInfo) {
        if (_appUpdateState.value is AppUpdateUiState.Downloading) return
        clearDismissedUpdateTag()
        val app = getApplication<Application>()
        updateDownloadJob?.cancel()
        _appUpdateState.value = AppUpdateUiState.Downloading(
            release = release,
            progressPercent = 0,
            downloadedBytes = 0L,
            totalBytes = release.apkSizeBytes,
        )

        updateDownloadJob = viewModelScope.launch(Dispatchers.IO + vmExceptionHandler) {
            try {
                val apkFile = appUpdateManager.downloadApkBlocking(
                    release = release,
                    cacheDir = app.cacheDir,
                    onProgress = { percent, downloaded, total ->
                        _appUpdateState.value = AppUpdateUiState.Downloading(
                            release = release,
                            progressPercent = percent,
                            downloadedBytes = downloaded,
                            totalBytes = total,
                        )
                    },
                )
                _appUpdateState.value = AppUpdateUiState.ReadyToInstall(
                    release = release,
                    apkFilePath = apkFile.absolutePath,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "APK update download failed", e)
                _appUpdateState.value = AppUpdateUiState.Error(
                    release = release,
                    message = e.message ?: "APK download failed",
                )
            }
        }
    }

    fun dismissAppUpdateDialog() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        val release = when (val current = _appUpdateState.value) {
            is AppUpdateUiState.Available -> current.release
            is AppUpdateUiState.Downloading -> current.release
            is AppUpdateUiState.ReadyToInstall -> current.release
            is AppUpdateUiState.Error -> current.release
            else -> null
        }
        _appUpdateState.value = if (release != null) {
            saveDismissedUpdateTag(release.tagName)
            AppUpdateUiState.Dismissed(release)
        } else {
            AppUpdateUiState.Idle
        }
    }

    private fun isUpdateTagDismissed(remoteTag: String): Boolean {
        val dismissed = updatePrefs.safeString(PREF_DISMISSED_UPDATE_TAG, null)?.trim().orEmpty()
        return dismissed.isNotEmpty() && dismissed.equals(remoteTag.trim(), ignoreCase = true)
    }

    private fun saveDismissedUpdateTag(tagName: String) {
        val cleaned = tagName.trim()
        if (cleaned.isNotEmpty()) {
            updatePrefs.edit().putString(PREF_DISMISSED_UPDATE_TAG, cleaned).apply()
        }
    }

    private fun clearDismissedUpdateTag() {
        if (updatePrefs.contains(PREF_DISMISSED_UPDATE_TAG)) {
            updatePrefs.edit().remove(PREF_DISMISSED_UPDATE_TAG).apply()
        }
    }

    fun notifyUnknownSourcesPermissionNeeded() {
        val app = getApplication<Application>()
        _snackbarEvents.tryEmit(app.getString(R.string.update_perm_hint))
    }

    fun notifyApkInstallError(message: String) {
        val current = _appUpdateState.value
        val release = when (current) {
            is AppUpdateUiState.ReadyToInstall -> current.release
            is AppUpdateUiState.Error -> current.release
            else -> return
        }
        _appUpdateState.value = AppUpdateUiState.Error(
            release = release,
            message = message,
        )
    }

    // -------------------------------------------------------------------------
    // Viral Title & Copyright Pre-Check Studio
    // -------------------------------------------------------------------------

    fun openViralPreCheck() {
        val current = _viralPreCheckState.value
        val hasSeed = hasActiveProjectDataForPreCheck()
        val seeded = if (current.draftTitle.isBlank() && current.descriptionOrScript.isBlank() && hasSeed) {
            buildSeededPreCheckState(base = current, isOpen = true)
        } else {
            val withReport = if (current.report == null && (current.draftTitle.isNotBlank() || current.descriptionOrScript.isNotBlank())) {
                current.copy(
                    isOpen = true,
                    hasActiveProjectSeed = hasSeed,
                    errorMessage = null,
                    report = ViralPreCheckEngine.analyzeLocally(current),
                )
            } else {
                current.copy(
                    isOpen = true,
                    hasActiveProjectSeed = hasSeed,
                    errorMessage = null,
                )
            }
            withReport
        }
        _viralPreCheckState.value = seeded
    }

    fun closeViralPreCheck() {
        _viralPreCheckState.update { it.copy(isOpen = false, isAnalyzingAi = false) }
    }

    fun autoFillViralPreCheckFromProject() {
        val updated = buildSeededPreCheckState(base = _viralPreCheckState.value, isOpen = true)
        _viralPreCheckState.value = updated
        _snackbarEvents.tryEmit(getApplication<Application>().getString(R.string.precheck_autofilled_msg))
    }

    fun selectViralPreCheckPlatform(platform: PreCheckPlatform) {
        _viralPreCheckState.update { state ->
            val next = state.copy(platform = platform, errorMessage = null)
            next.copy(report = ViralPreCheckEngine.analyzeLocally(next))
        }
    }

    fun updateViralPreCheckTitle(title: String) {
        _viralPreCheckState.update { it.copy(draftTitle = title, errorMessage = null) }
    }

    fun updateViralPreCheckHook(hook: String) {
        _viralPreCheckState.update { it.copy(openingHook = hook, errorMessage = null) }
    }

    fun updateViralPreCheckDescription(description: String) {
        _viralPreCheckState.update { it.copy(descriptionOrScript = description, errorMessage = null) }
    }

    fun updateViralPreCheckHashtags(hashtags: String) {
        _viralPreCheckState.update { it.copy(hashtags = hashtags, errorMessage = null) }
    }

    fun toggleViralPreCheckVoiceover(enabled: Boolean) {
        _viralPreCheckState.update { state ->
            val next = state.copy(hasVoiceover = enabled)
            if (state.report != null) next.copy(report = ViralPreCheckEngine.analyzeLocally(next)) else next
        }
    }

    fun toggleViralPreCheckShield(enabled: Boolean) {
        _viralPreCheckState.update { state ->
            val next = state.copy(hasVisualShield = enabled)
            if (state.report != null) next.copy(report = ViralPreCheckEngine.analyzeLocally(next)) else next
        }
    }

    fun toggleViralPreCheckSubtitles(enabled: Boolean) {
        _viralPreCheckState.update { state ->
            val next = state.copy(hasSubtitles = enabled)
            if (state.report != null) next.copy(report = ViralPreCheckEngine.analyzeLocally(next)) else next
        }
    }

    fun toggleViralPreCheckDisclaimer(enabled: Boolean) {
        _viralPreCheckState.update { state ->
            val next = state.copy(includeFairUseDisclaimer = enabled)
            if (state.report != null) next.copy(report = ViralPreCheckEngine.analyzeLocally(next)) else next
        }
    }

    fun runLocalViralPreCheck() {
        val current = _viralPreCheckState.value
        val evaluated = ViralPreCheckEngine.analyzeLocally(current)
        _viralPreCheckState.value = current.copy(
            errorMessage = null,
            report = evaluated,
        )
    }

    fun runAiViralPreCheck() {
        val current = _viralPreCheckState.value
        if (current.isAnalyzingAi) return
        val app = getApplication<Application>()

        val hasGeminiAi = hasAnyAiBackend()
        if (!hasGeminiAi) {
            val localReport = ViralPreCheckEngine.analyzeLocally(current)
            _viralPreCheckState.value = current.copy(
                errorMessage = app.getString(R.string.err_gemini_key_required),
                report = localReport,
            )
            _snackbarEvents.tryEmit(app.getString(R.string.err_gemini_key_required))
            return
        }

        val prompt = ViralPreCheckEngine.buildAiPrompt(current)
        viewModelScope.launch(vmExceptionHandler) {
            _viralPreCheckState.update { it.copy(isAnalyzingAi = true, errorMessage = null) }
            runCatching {
                val rawResponse = executeTextWithGeminiPool(
                    userPrompt = prompt,
                    style = GeminiTextGenerationStyle.RECAP_SCRIPT,
                    contextText = null,
                    rawMode = true,
                ).first
                ViralPreCheckEngine.parseAiResponse(
                    rawResponse = rawResponse,
                    baselineState = _viralPreCheckState.value,
                )
            }.onSuccess { aiReport ->
                _viralPreCheckState.update {
                    it.copy(
                        isAnalyzingAi = false,
                        errorMessage = null,
                        report = aiReport,
                    )
                }
            }.onFailure { e ->
                Log.w(TAG, "AI Viral Pre-Check fell back to local audit", e)
                val fallback = ViralPreCheckEngine.analyzeLocally(_viralPreCheckState.value)
                _viralPreCheckState.update {
                    it.copy(
                        isAnalyzingAi = false,
                        errorMessage = e.message ?: app.getString(R.string.err_processing_failed),
                        report = fallback,
                    )
                }
            }
        }
    }

    fun applyViralPreCheckSuggestedTitle(suggestion: ViralTitleSuggestion) {
        _viralPreCheckState.update { state ->
            val next = state.copy(draftTitle = suggestion.title, errorMessage = null)
            next.copy(report = ViralPreCheckEngine.analyzeLocally(next))
        }
        val kitReady = _socialKitState.value as? SocialKitUiState.Ready
        if (kitReady != null) {
            val updatedTitles = (listOf(suggestion.title) + kitReady.kit.titles)
                .distinct()
                .take(4)
            _socialKitState.value = SocialKitUiState.Ready(kitReady.kit.copy(titles = updatedTitles))
            scheduleDraftAutoSave()
        }
        _snackbarEvents.tryEmit(getApplication<Application>().getString(R.string.precheck_applied_title_msg))
    }

    fun applyViralPreCheckSuggestedHook(hookText: String) {
        _viralPreCheckState.update { state ->
            val next = state.copy(openingHook = hookText, errorMessage = null)
            next.copy(report = ViralPreCheckEngine.analyzeLocally(next))
        }
        val base = _rawSuccessResult
        if (base != null) {
            val updated = ViralHookScriptEngine.prependOrApplyOpeningHook(base, hookText)
            applyInlineResultEdit(updated, stopActiveTts = true)
        }
        _snackbarEvents.tryEmit(getApplication<Application>().getString(R.string.precheck_applied_hook_msg))
    }

    fun applyViralPreCheckRecommendedHashtags(tags: List<String>) {
        if (tags.isEmpty()) return
        val joined = tags.joinToString(" ")
        _viralPreCheckState.update { state ->
            val next = state.copy(hashtags = joined, errorMessage = null)
            next.copy(report = ViralPreCheckEngine.analyzeLocally(next))
        }
    }

    private fun hasActiveProjectDataForPreCheck(): Boolean {
        val result = _rawSuccessResult ?: (_uiState.value as? RecapUiState.Success)?.result
        return result != null ||
            _textInput.value.isNotBlank() ||
            _selectedVideo.value != null ||
            _socialKitState.value is SocialKitUiState.Ready
    }

    private fun buildSeededPreCheckState(
        base: ViralPreCheckState,
        isOpen: Boolean,
    ): ViralPreCheckState {
        val result = _rawSuccessResult ?: (_uiState.value as? RecapUiState.Success)?.result
        val kit = (_socialKitState.value as? SocialKitUiState.Ready)?.kit
        val viralReady = (_viralScriptState.value as? ViralScriptUiState.Ready)?.analysis
        val timeline = _timelineEditorState.value
        val videoInfo = _selectedVideo.value

        val platform = when (kit?.platform ?: _selectedSocialPlatform.value) {
            SocialPlatformPreset.YOUTUBE_LONG -> PreCheckPlatform.YOUTUBE
            SocialPlatformPreset.TIKTOK_REELS -> PreCheckPlatform.TIKTOK_REELS
            SocialPlatformPreset.FACEBOOK_RECAP -> PreCheckPlatform.FACEBOOK_REELS
        }
        val seedTitle = kit?.titles?.firstOrNull()?.takeIf { it.isNotBlank() }
            ?: result?.sourceTitle?.takeIf { it.isNotBlank() }
            ?: videoInfo?.displayName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
            ?: ""
        val seedHook = kit?.openingHook?.takeIf { it.isNotBlank() }
            ?: viralReady?.hooks?.firstOrNull()?.hookText?.takeIf { it.isNotBlank() }
            ?: result?.paragraphs?.firstOrNull()?.take(140)
            ?: ""
        val seedDesc = kit?.captionPost?.takeIf { it.isNotBlank() }
            ?: result?.fullScript?.take(600)
            ?: _textInput.value.take(600)
        val seedTags = kit?.hashtags?.joinToString(" ").orEmpty()
        val durationSec = ((videoInfo?.durationMs ?: 180_000L) / 1000L).toInt().coerceAtLeast(15)
        val hasVoiceover = _audioOutputState.value is AudioOutputUiState.Ready ||
            result?.fullScript?.isNotBlank() == true ||
            !_syncedVoiceWavPath.value.isNullOrBlank()
        val hasShield = timeline.copyrightShield.enabled ||
            timeline.watermarkConfig.enabled ||
            timeline.hardsubMask.enabled
        val hasSubtitles = (result?.srtContent?.isNotBlank() == true) || _editableCues.value.isNotEmpty()

        val candidate = base.copy(
            isOpen = isOpen,
            platform = platform,
            draftTitle = seedTitle,
            openingHook = seedHook,
            descriptionOrScript = seedDesc,
            hashtags = seedTags,
            durationSec = durationSec,
            hasVoiceover = hasVoiceover,
            hasVisualShield = hasShield,
            hasSubtitles = hasSubtitles,
            includeFairUseDisclaimer = disclaimerConfig.value.enabled,
            hasActiveProjectSeed = hasActiveProjectDataForPreCheck(),
            errorMessage = null,
        )
        return candidate.copy(report = ViralPreCheckEngine.analyzeLocally(candidate))
    }

    // -------------------------------------------------------------------------
    // Manual Gemini Translation (Copy -> Paste -> Line Check -> Continue)
    // -------------------------------------------------------------------------

    fun openManualGeminiTranslate(
        preferImportedSrt: Boolean = false,
        initialPreset: ManualAiPromptPreset? = null,
        initialTarget: ExternalWebAiTarget? = null,
        allowStandaloneIfEmpty: Boolean = false,
        isDubbingFlow: Boolean = false,
    ) {
        if (_uiState.value is RecapUiState.Processing) return
        manualGeminiPrepareJob?.cancel()
        val app = getApplication<Application>()
        val activeToolUsed = _activeTool.value ?: DashboardTool.RECAP
        val effectiveDubbingMode = isDubbingFlow || activeToolUsed == DashboardTool.DUBBING
        val targetLang = _targetLanguage.value
        val tone = _viralScriptConfig.value.narrativeTone
        val importedDoc = _importedSrt.value
        val resolvedPreset = initialPreset ?: ManualGeminiTranslateEngine.defaultPresetForTool(activeToolUsed)
        val preservedTarget = initialTarget ?: _manualGeminiState.value.selectedWebAiTarget
        val initialGlossary = _manualGeminiState.value.characterGlossaryNotes.ifBlank {
            _viralScriptConfig.value.characterBibleNotes
        }

        manualGeminiPrepareJob = viewModelScope.launch(vmExceptionHandler) {
            _manualGeminiState.value = ManualGeminiWorkflowState(
                isOpen = true,
                isPreparingTranscript = true,
                prepareStatusMessage = app.getString(R.string.manual_gemini_preparing),
                selectedPromptPreset = resolvedPreset,
                selectedWebAiTarget = preservedTarget,
                characterGlossaryNotes = initialGlossary,
                isDubbingMode = effectiveDubbingMode,
                showDubbingReadyBanner = effectiveDubbingMode,
            )

            try {
                var resolvedTitle = activeToolUsed.title
                var resolvedDurationMs = 75_000L
                val sourceLines: List<ManualTranscriptLine> = when {
                    preferImportedSrt && importedDoc != null -> {
                        resolvedTitle = importedDoc.sourceTitle
                        resolvedDurationMs = importedDoc.totalDurationMs.coerceAtLeast(4_000L)
                        val cappedCues = importedDoc.cues.filter { it.startMs < MAX_RECAP_DURATION_MS }
                            .ifEmpty { importedDoc.cues }
                        ManualGeminiTranslateEngine.fromCues(cappedCues)
                    }

                    _inputMode.value == InputMode.TEXT -> {
                        val rawText = _textInput.value.trim()
                        if (rawText.isEmpty() && importedDoc != null) {
                            resolvedTitle = importedDoc.sourceTitle
                            resolvedDurationMs = importedDoc.totalDurationMs.coerceAtLeast(4_000L)
                            val cappedCues = importedDoc.cues.filter { it.startMs < MAX_RECAP_DURATION_MS }
                                .ifEmpty { importedDoc.cues }
                            ManualGeminiTranslateEngine.fromCues(cappedCues)
                        } else if (rawText.isEmpty() && allowStandaloneIfEmpty) {
                            emptyList()
                        } else if (rawText.isEmpty()) {
                            throw IllegalStateException(app.getString(R.string.err_no_text_input))
                        } else {
                            val estDur = LongFormRecapEngine.estimateTextDurationMs(rawText, 75_000L)
                            val cappedPlan = LongFormRecapEngine.buildCappedRecapPlan(
                                originalDurationMs = estDur,
                                windowMinutes = _chunkWindowMinutes.value,
                                maxRecapDurationMs = MAX_RECAP_DURATION_MS,
                            )
                            val cappedText = LongFormRecapEngine.sliceTextToRecapCap(
                                rawText = rawText,
                                originalDurationMs = cappedPlan.originalDurationMs,
                                effectiveDurationMs = cappedPlan.effectiveDurationMs,
                                maxRecapDurationMs = MAX_RECAP_DURATION_MS,
                            )
                            resolvedTitle = cappedText.lineSequence().firstOrNull().orEmpty().take(42)
                                .ifBlank { activeToolUsed.title }
                            resolvedDurationMs = cappedPlan.effectiveDurationMs
                            ManualGeminiTranslateEngine.parseSourceTranscript(
                                rawText = cappedText,
                                estimatedDurationMs = resolvedDurationMs,
                            )
                        }
                    }

                    _inputMode.value == InputMode.URL -> {
                        val trimmedUrl = normalizeUrlOrNull(_videoUrl.value)
                        if (trimmedUrl == null && allowStandaloneIfEmpty) {
                            emptyList()
                        } else {
                            val validUrl = trimmedUrl
                                ?: throw IllegalStateException(app.getString(R.string.err_invalid_url))
                            if (_videoUrl.value != validUrl) {
                                _videoUrl.value = validUrl
                            }
                            val cached = (_urlInspectionState.value as? UrlInspectionState.Ready)
                                ?.metadata
                                ?.takeIf { it.url == validUrl }
                            val meta = cached ?: withContext(Dispatchers.IO) {
                                urlExtractor.extract(validUrl, preferredLanguage = targetLang).also { fetched ->
                                    _urlInspectionState.value = UrlInspectionState.Ready(fetched)
                                }
                            }
                            resolvedTitle = meta.title.ifBlank { activeToolUsed.title }
                            val rawDur = meta.durationMs?.takeIf { it > 0L }
                                ?: LongFormRecapEngine.estimateTextDurationMs(meta.captionText.orEmpty(), 90_000L)
                            val cappedPlan = LongFormRecapEngine.buildCappedRecapPlan(
                                originalDurationMs = rawDur,
                                windowMinutes = _chunkWindowMinutes.value,
                                maxRecapDurationMs = MAX_RECAP_DURATION_MS,
                            )
                            resolvedDurationMs = cappedPlan.effectiveDurationMs

                            if (meta.captionCues.isNotEmpty()) {
                                val cappedCues = meta.captionCues.filter { it.startMs < MAX_RECAP_DURATION_MS }
                                    .ifEmpty { meta.captionCues }
                                ManualGeminiTranslateEngine.fromCues(cappedCues)
                            } else {
                                val fallbackBody = meta.captionText?.takeIf { it.isNotBlank() }
                                    ?: meta.description?.takeIf { it.isNotBlank() }
                                if (fallbackBody != null) {
                                    val cappedText = LongFormRecapEngine.sliceTextToRecapCap(
                                        rawText = fallbackBody,
                                        originalDurationMs = cappedPlan.originalDurationMs,
                                        effectiveDurationMs = cappedPlan.effectiveDurationMs,
                                        maxRecapDurationMs = MAX_RECAP_DURATION_MS,
                                    )
                                    ManualGeminiTranslateEngine.parseSourceTranscript(
                                        rawText = cappedText,
                                        estimatedDurationMs = resolvedDurationMs,
                                    )
                                } else {
                                    ManualGeminiTranslateEngine.buildAutoTimedSceneTranscript(
                                        durationMs = resolvedDurationMs,
                                        sourceTitle = resolvedTitle,
                                        contextSummary = meta.authorOrSite.orEmpty(),
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        // InputMode.FILE: prefer imported SRT, existing cues, AssemblyAI, or No-Key Timed Scene Beats
                        val video = _selectedVideo.value
                        if (importedDoc != null && video == null) {
                            resolvedTitle = importedDoc.sourceTitle
                            resolvedDurationMs = importedDoc.totalDurationMs.coerceAtLeast(4_000L)
                            ManualGeminiTranslateEngine.fromCues(
                                importedDoc.cues.filter { it.startMs < MAX_RECAP_DURATION_MS }
                                    .ifEmpty { importedDoc.cues }
                            )
                        } else if (importedDoc != null && apiKeyStore.getOrderedActiveAssemblyKeys(false).isEmpty()) {
                            resolvedTitle = importedDoc.sourceTitle
                            resolvedDurationMs = (video?.durationMs ?: importedDoc.totalDurationMs)
                                .coerceAtMost(MAX_RECAP_DURATION_MS)
                            ManualGeminiTranslateEngine.fromCues(
                                importedDoc.cues.filter { it.startMs < MAX_RECAP_DURATION_MS }
                                    .ifEmpty { importedDoc.cues }
                            )
                        } else if (_rawSuccessResult != null && apiKeyStore.getOrderedActiveAssemblyKeys(false).isEmpty()) {
                            val existing = _rawSuccessResult
                            if (existing != null) {
                                resolvedTitle = existing.sourceTitle
                                resolvedDurationMs = existing.durationMs.coerceAtMost(MAX_RECAP_DURATION_MS)
                                ManualGeminiTranslateEngine.fromCues(
                                    existing.srtCues.filter { it.startMs < MAX_RECAP_DURATION_MS }
                                        .ifEmpty { existing.srtCues }
                                )
                            } else if (allowStandaloneIfEmpty) {
                                emptyList()
                            } else {
                                error(app.getString(R.string.err_no_input))
                            }
                        } else if (_inputMode.value == InputMode.COMIC_PDF && _comicPdfState.value.panelCount > 0) {
                            val comicState = _comicPdfState.value
                            val built = comicState.builtVideoInfo ?: video
                            resolvedTitle = comicState.sourceLabel.ifBlank {
                                built?.displayName ?: "Manhwa / PDF Recap"
                            }
                            resolvedDurationMs = (built?.durationMs ?: 20_000L).coerceAtMost(MAX_RECAP_DURATION_MS)
                            val cues = ComicPdfRecapEngine.buildComicOfflineScriptFallback(
                                title = resolvedTitle,
                                panelCount = comicState.panelCount,
                                totalDurationMs = resolvedDurationMs,
                                notes = comicState.extraContextNotes,
                                targetLanguage = targetLang,
                            )
                            ManualGeminiTranslateEngine.fromCues(cues)
                        } else if (video == null && allowStandaloneIfEmpty) {
                            emptyList()
                        } else {
                            val selected = video ?: throw IllegalStateException(app.getString(R.string.err_no_input))
                            resolvedTitle = selected.displayName.substringBeforeLast('.').ifBlank { selected.displayName }
                            val cappedPlan = LongFormRecapEngine.buildCappedRecapPlan(
                                originalDurationMs = selected.durationMs,
                                windowMinutes = _chunkWindowMinutes.value,
                                maxRecapDurationMs = MAX_RECAP_DURATION_MS,
                            )
                            resolvedDurationMs = cappedPlan.effectiveDurationMs
                            val assemblyKeys = apiKeyStore.getOrderedActiveAssemblyKeys(advanceRoundRobin = true)
                            if (assemblyKeys.isEmpty()) {
                                val buckets = withContext(Dispatchers.IO) {
                                    runCatching {
                                        AutoHighlightEngine.scanVideoAudioEnergyBuckets(
                                            context = app,
                                            videoUri = selected.uri,
                                            durationMsHint = resolvedDurationMs,
                                            bucketCount = 36,
                                        )
                                    }.getOrDefault(emptyList())
                                }
                                ManualGeminiTranslateEngine.buildAutoTimedSceneTranscript(
                                    durationMs = resolvedDurationMs,
                                    sourceTitle = resolvedTitle,
                                    audioBuckets = buckets,
                                )
                            } else {
                                val windows = cappedPlan.windows
                                val windowTexts = withContext(Dispatchers.IO) {
                                    windows.mapIndexedNotNull { idx, win ->
                                        _manualGeminiState.update {
                                            it.copy(
                                                prepareStatusMessage = "Transcribing ${idx + 1}/${windows.size} (${win.label})…",
                                            )
                                        }
                                        val wav = LongFormRecapEngine.extractWindowedMonoWav(
                                            context = app,
                                            videoUri = selected.uri,
                                            startMs = win.startMs,
                                            endMs = win.endMs,
                                            applyVadSilenceTrim = _turboConfig.value.enableVadSilenceSkip,
                                        ) ?: return@mapIndexedNotNull null
                                        try {
                                            val transcript = LongFormRecapEngine.transcribeWithAssemblyAiFailover(
                                                wavFile = wav,
                                                candidateKeys = assemblyKeys,
                                                httpClient = manualGeminiHttpClient,
                                                onKeyLimitReached = { slotIdx, _ ->
                                                    if (slotIdx >= 0) {
                                                        apiKeyStore.markAssemblyKeyLimited(slotIdx)
                                                        val nextReady = apiKeyStore.getOrderedActiveAssemblyKeys(advanceRoundRobin = false)
                                                            .firstOrNull()?.first
                                                        if (nextReady != null && nextReady >= 0 && nextReady != slotIdx) {
                                                            _snackbarEvents.tryEmit(
                                                                app.getString(
                                                                    R.string.msg_assembly_key_auto_switched,
                                                                    slotIdx + 1,
                                                                    nextReady + 1,
                                                                )
                                                            )
                                                        }
                                                    }
                                                },
                                            )
                                            (win.startMs to win.endMs) to transcript
                                        } finally {
                                            runCatching { wav.delete() }
                                        }
                                    }
                                }
                                ManualGeminiTranslateEngine.buildTimedTranscriptFromWindowTexts(windowTexts)
                                    .ifEmpty {
                                        ManualGeminiTranslateEngine.buildAutoTimedSceneTranscript(
                                            durationMs = resolvedDurationMs,
                                            sourceTitle = resolvedTitle,
                                        )
                                    }
                            }
                        }
                    }
                }

                if (sourceLines.isEmpty() && !allowStandaloneIfEmpty) {
                    throw IllegalStateException(app.getString(R.string.err_no_text_input))
                }

                val chunkSize = 18
                val autoChunkMode = sourceLines.size > chunkSize
                val totalChunks = if (autoChunkMode) {
                    ManualGeminiTranslateEngine.computeTotalChunks(sourceLines.size, chunkSize)
                } else {
                    1
                }
                val speakerSummary = if (sourceLines.isNotEmpty()) {
                    ChunkProgressAndSpeakerEngine.analyzeSpeakerContextFromLines(
                        lines = sourceLines,
                        characterBibleNotes = initialGlossary,
                    ).badgeSummaryMm
                } else {
                    null
                }
                val activeLines = if (autoChunkMode && totalChunks > 1) {
                    ManualGeminiTranslateEngine.sliceLinesForChunk(sourceLines, 0, chunkSize)
                } else {
                    sourceLines
                }

                val payload = if (activeLines.isNotEmpty()) {
                    ManualGeminiTranslateEngine.buildCopyPromptPayload(
                        sourceLines = activeLines,
                        sourceTitle = resolvedTitle,
                        targetLanguage = targetLang,
                        toolUsed = activeToolUsed,
                        narrativeTone = tone,
                        promptPreset = resolvedPreset,
                        includeSpeakerContext = true,
                        characterBibleNotes = initialGlossary,
                        chunkIndex = 0,
                        totalChunks = totalChunks,
                    )
                } else {
                    ManualGeminiTranslateEngine.buildStandaloneTopicPrompt(
                        topicOrNotes = _manualGeminiState.value.standaloneTopicInput,
                        targetLanguage = targetLang,
                        narrativeTone = tone,
                        promptPreset = resolvedPreset,
                        characterGlossaryNotes = initialGlossary,
                    )
                }
                val parsed = ManualGeminiTranslateEngine.parseAndValidatePastedResult(
                    rawPastedText = "",
                    sourceLines = activeLines,
                    promptPreset = resolvedPreset,
                )

                _manualGeminiState.value = ManualGeminiWorkflowState(
                    isOpen = true,
                    isPreparingTranscript = false,
                    prepareStatusMessage = null,
                    prepareError = null,
                    sourceTitle = _dubbingWizardState.value.videoTitle.takeIf { effectiveDubbingMode && it.isNotBlank() } ?: resolvedTitle,
                    sourceDurationMs = resolvedDurationMs,
                    hasTimestamps = sourceLines.any { it.hasTimestamp },
                    speakerContextSummary = speakerSummary,
                    includeSpeakerContextInPrompt = true,
                    selectedPromptPreset = resolvedPreset,
                    selectedWebAiTarget = preservedTarget,
                    sourceLines = sourceLines,
                    chunkModeEnabled = autoChunkMode,
                    chunkSizeLines = chunkSize,
                    currentChunkIndex = 0,
                    totalChunks = totalChunks,
                    completedChunkResponses = emptyMap(),
                    copyPayloadText = payload,
                    hasCopiedToGemini = false,
                    pastedResponseText = "",
                    characterGlossaryNotes = initialGlossary,
                    standaloneTopicInput = _manualGeminiState.value.standaloneTopicInput,
                    parsedResult = parsed,
                    isDubbingMode = effectiveDubbingMode,
                    showDubbingReadyBanner = effectiveDubbingMode,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Manual Gemini transcript preparation failed", e)
                _manualGeminiState.value = ManualGeminiWorkflowState(
                    isOpen = true,
                    isPreparingTranscript = false,
                    selectedPromptPreset = resolvedPreset,
                    selectedWebAiTarget = preservedTarget,
                    characterGlossaryNotes = initialGlossary,
                    prepareError = e.message?.takeIf { it.isNotBlank() }
                        ?: app.getString(R.string.err_processing_failed),
                    isDubbingMode = effectiveDubbingMode,
                )
            }
        }
    }

    fun updateManualStandaloneTopic(topic: String) {
        _manualGeminiState.update { current ->
            val next = current.copy(standaloneTopicInput = topic)
            val (_, _, payload) = buildManualActiveLinesAndPayload(state = next)
            next.copy(copyPayloadText = payload)
        }
    }

    fun updateManualCharacterGlossary(notes: String) {
        _viralScriptConfig.update { it.copy(characterBibleNotes = notes) }
        _manualGeminiState.update { current ->
            val next = current.copy(characterGlossaryNotes = notes)
            val (_, _, payload) = buildManualActiveLinesAndPayload(state = next)
            next.copy(copyPayloadText = payload)
        }
    }

    private fun buildManualActiveLinesAndPayload(
        state: ManualGeminiWorkflowState,
        preset: ManualAiPromptPreset = state.selectedPromptPreset,
        includeSpeaker: Boolean = state.includeSpeakerContextInPrompt,
        chunkEnabled: Boolean = state.chunkModeEnabled,
        chunkIndex: Int = state.currentChunkIndex,
    ): Triple<List<ManualTranscriptLine>, Int, String> {
        val total = if (chunkEnabled) {
            ManualGeminiTranslateEngine.computeTotalChunks(state.sourceLines.size, state.chunkSizeLines)
        } else {
            1
        }
        val safeIdx = chunkIndex.coerceIn(0, total - 1)
        val activeLines = if (chunkEnabled && total > 1) {
            ManualGeminiTranslateEngine.sliceLinesForChunk(state.sourceLines, safeIdx, state.chunkSizeLines)
        } else {
            state.sourceLines
        }
        val activeToolUsed = _activeTool.value ?: DashboardTool.RECAP
        val mergedGlossary = state.characterGlossaryNotes.ifBlank {
            _viralScriptConfig.value.characterBibleNotes
        }
        val payload = if (activeLines.isNotEmpty()) {
            ManualGeminiTranslateEngine.buildCopyPromptPayload(
                sourceLines = activeLines,
                sourceTitle = state.sourceTitle,
                targetLanguage = _targetLanguage.value,
                toolUsed = activeToolUsed,
                narrativeTone = _viralScriptConfig.value.narrativeTone,
                promptPreset = preset,
                includeSpeakerContext = includeSpeaker,
                characterBibleNotes = mergedGlossary,
                chunkIndex = if (chunkEnabled && total > 1) safeIdx else 0,
                totalChunks = if (chunkEnabled && total > 1) total else 1,
            )
        } else {
            ManualGeminiTranslateEngine.buildStandaloneTopicPrompt(
                topicOrNotes = state.standaloneTopicInput,
                targetLanguage = _targetLanguage.value,
                narrativeTone = _viralScriptConfig.value.narrativeTone,
                promptPreset = preset,
                characterGlossaryNotes = mergedGlossary,
            )
        }
        return Triple(activeLines, total, payload)
    }

    fun selectManualPromptPreset(preset: ManualAiPromptPreset) {
        _manualGeminiState.update { current ->
            val (activeLines, _, payload) = buildManualActiveLinesAndPayload(
                state = current,
                preset = preset,
            )
            val reparsed = ManualGeminiTranslateEngine.parseAndValidatePastedResult(
                rawPastedText = current.pastedResponseText,
                sourceLines = activeLines,
                promptPreset = preset,
            )
            current.copy(
                selectedPromptPreset = preset,
                copyPayloadText = payload,
                parsedResult = reparsed,
            )
        }
    }

    fun toggleManualSpeakerContext(enabled: Boolean) {
        _manualGeminiState.update { current ->
            val (_, _, payload) = buildManualActiveLinesAndPayload(
                state = current,
                includeSpeaker = enabled,
            )
            current.copy(
                includeSpeakerContextInPrompt = enabled,
                copyPayloadText = payload,
            )
        }
    }

    fun toggleManualChunkMode(enabled: Boolean) {
        _manualGeminiState.update { current ->
            val (activeLines, total, payload) = buildManualActiveLinesAndPayload(
                state = current,
                chunkEnabled = enabled,
                chunkIndex = 0,
            )
            val reparsed = ManualGeminiTranslateEngine.parseAndValidatePastedResult(
                rawPastedText = current.pastedResponseText,
                sourceLines = activeLines,
                promptPreset = current.selectedPromptPreset,
            )
            current.copy(
                chunkModeEnabled = enabled,
                currentChunkIndex = 0,
                totalChunks = total,
                copyPayloadText = payload,
                parsedResult = reparsed,
            )
        }
    }

    fun selectManualChunkIndex(index: Int) {
        _manualGeminiState.update { current ->
            val total = if (current.chunkModeEnabled) {
                ManualGeminiTranslateEngine.computeTotalChunks(current.sourceLines.size, current.chunkSizeLines)
            } else {
                1
            }
            val safeIdx = index.coerceIn(0, total - 1)
            val savedLinesForIdx = current.completedChunkResponses[safeIdx]
            val prefillPasted = if (!savedLinesForIdx.isNullOrEmpty()) {
                savedLinesForIdx.mapIndexed { i, line -> "${i + 1}. $line" }.joinToString("\n")
            } else {
                ""
            }
            val (activeLines, _, payload) = buildManualActiveLinesAndPayload(
                state = current,
                chunkIndex = safeIdx,
            )
            val reparsed = ManualGeminiTranslateEngine.parseAndValidatePastedResult(
                rawPastedText = prefillPasted,
                sourceLines = activeLines,
                promptPreset = current.selectedPromptPreset,
            )
            current.copy(
                currentChunkIndex = safeIdx,
                totalChunks = total,
                copyPayloadText = payload,
                hasCopiedToGemini = false,
                pastedResponseText = prefillPasted,
                parsedResult = reparsed,
            )
        }
    }

    fun selectManualWebAiTarget(target: ExternalWebAiTarget) {
        _manualGeminiState.update { it.copy(selectedWebAiTarget = target) }
    }

    fun updateManualGeminiPastedResponse(text: String) {
        _manualGeminiState.update { current ->
            val activeLines = if (current.chunkModeEnabled && current.totalChunks > 1) {
                ManualGeminiTranslateEngine.sliceLinesForChunk(
                    current.sourceLines,
                    current.currentChunkIndex,
                    current.chunkSizeLines,
                )
            } else {
                current.sourceLines
            }
            val parsed = ManualGeminiTranslateEngine.parseAndValidatePastedResult(
                rawPastedText = text,
                sourceLines = activeLines,
                promptPreset = current.selectedPromptPreset,
            )
            current.copy(
                pastedResponseText = text,
                parsedResult = parsed,
            )
        }
    }

    fun markManualGeminiCopied(openedExternal: Boolean) {
        val app = getApplication<Application>()
        val targetLabel = _manualGeminiState.value.selectedWebAiTarget.label
        _manualGeminiState.update { it.copy(hasCopiedToGemini = true) }
        _snackbarEvents.tryEmit(
            if (openedExternal) {
                app.getString(R.string.manual_ai_msg_copied_opened_target, targetLabel)
            } else {
                app.getString(R.string.manual_gemini_msg_copied_only)
            }
        )
    }

    fun applyManualGeminiTranslationAndContinue() {
        val state = _manualGeminiState.value
        val parsed = state.parsedResult
        val isMultiChunk = state.chunkModeEnabled && state.totalChunks > 1

        val updatedChunkResponses = if (isMultiChunk && parsed.isPassed && parsed.translatedLines.isNotEmpty()) {
            state.completedChunkResponses + (state.currentChunkIndex to parsed.translatedLines)
        } else {
            state.completedChunkResponses
        }

        if (isMultiChunk) {
            val nextIncomplete = (0 until state.totalChunks).firstOrNull { idx ->
                idx > state.currentChunkIndex && !updatedChunkResponses.containsKey(idx)
            } ?: (0 until state.totalChunks).firstOrNull { idx ->
                !updatedChunkResponses.containsKey(idx)
            }

            if (state.currentChunkIndex < state.totalChunks - 1 && nextIncomplete != null) {
                if (!parsed.isPassed) return
                val (nextLines, total, nextPayload) = buildManualActiveLinesAndPayload(
                    state = state,
                    chunkIndex = nextIncomplete,
                )
                val nextReparsed = ManualGeminiTranslateEngine.parseAndValidatePastedResult(
                    rawPastedText = "",
                    sourceLines = nextLines,
                    promptPreset = state.selectedPromptPreset,
                )
                _manualGeminiState.update {
                    it.copy(
                        currentChunkIndex = nextIncomplete,
                        totalChunks = total,
                        completedChunkResponses = updatedChunkResponses,
                        copyPayloadText = nextPayload,
                        hasCopiedToGemini = false,
                        pastedResponseText = "",
                        parsedResult = nextReparsed,
                    )
                }
                return
            }

            if (updatedChunkResponses.size < state.totalChunks && !parsed.isPassed) {
                return
            }
        } else if (!parsed.isPassed) {
            return
        }

        val effectiveLines = if (isMultiChunk) {
            (0 until state.totalChunks).flatMap { idx ->
                val chunkSrc = ManualGeminiTranslateEngine.sliceLinesForChunk(
                    state.sourceLines,
                    idx,
                    state.chunkSizeLines,
                )
                val done = updatedChunkResponses[idx]
                if (!done.isNullOrEmpty()) {
                    done
                } else {
                    chunkSrc.map { it.text }.filter { it.isNotBlank() }
                }
            }
        } else if (parsed.translatedLines.isNotEmpty()) {
            parsed.translatedLines
        } else if (parsed.hookTitlesOnlyAccepted) {
            state.sourceLines.map { it.text }.filter { it.isNotBlank() }
                .ifEmpty {
                    parsed.extractedTitles.filter { it.isNotBlank() }
                        .ifEmpty { listOfNotNull(parsed.extractedTitle?.takeIf { it.isNotBlank() }) }
                }
        } else {
            emptyList()
        }
        if (effectiveLines.isEmpty()) return

        _manualGeminiState.update {
            it.copy(
                completedChunkResponses = updatedChunkResponses,
                isAllPartsCompletedReview = true,
                pendingConfirmedLines = effectiveLines,
                pendingConfirmedIsMultiChunk = isMultiChunk,
                pendingConfirmedParsedResult = parsed,
            )
        }
    }

    /**
     * Flexible Auto-Timed apply for ChatGPT / Manual Gemini outputs whose paragraph count
     * differs from the source transcript count: aligns pasted paragraphs proportionally
     * across the entire video duration (`sourceDurationMs`).
     */
    fun applyManualGeminiAutoTimedAndContinue() {
        val state = _manualGeminiState.value
        val parsed = state.parsedResult
        if (parsed.translatedLines.isEmpty()) return

        val isMultiChunk = state.chunkModeEnabled && state.totalChunks > 1
        if (isMultiChunk) {
            val updatedChunkResponses = state.completedChunkResponses + (state.currentChunkIndex to parsed.translatedLines)
            val nextIncomplete = (0 until state.totalChunks).firstOrNull { idx ->
                idx > state.currentChunkIndex && !updatedChunkResponses.containsKey(idx)
            } ?: (0 until state.totalChunks).firstOrNull { idx ->
                !updatedChunkResponses.containsKey(idx)
            }
            if (state.currentChunkIndex < state.totalChunks - 1 && nextIncomplete != null) {
                val (nextLines, total, nextPayload) = buildManualActiveLinesAndPayload(
                    state = state,
                    chunkIndex = nextIncomplete,
                )
                val nextReparsed = ManualGeminiTranslateEngine.parseAndValidatePastedResult(
                    rawPastedText = "",
                    sourceLines = nextLines,
                    promptPreset = state.selectedPromptPreset,
                )
                _manualGeminiState.update {
                    it.copy(
                        currentChunkIndex = nextIncomplete,
                        totalChunks = total,
                        completedChunkResponses = updatedChunkResponses,
                        copyPayloadText = nextPayload,
                        hasCopiedToGemini = false,
                        pastedResponseText = "",
                        parsedResult = nextReparsed,
                    )
                }
                return
            }

            val mergedLines = (0 until state.totalChunks).flatMap { idx ->
                updatedChunkResponses[idx].orEmpty()
            }.ifEmpty { parsed.translatedLines }
            _manualGeminiState.update {
                it.copy(
                    completedChunkResponses = updatedChunkResponses,
                    isAllPartsCompletedReview = true,
                    pendingConfirmedLines = mergedLines,
                    pendingConfirmedIsMultiChunk = true,
                    pendingConfirmedParsedResult = parsed,
                )
            }
            return
        }

        _manualGeminiState.update {
            it.copy(
                isAllPartsCompletedReview = true,
                pendingConfirmedLines = parsed.translatedLines,
                pendingConfirmedIsMultiChunk = false,
                pendingConfirmedParsedResult = parsed,
            )
        }
    }

    fun confirmManualGeminiFinal(openVoiceStudio: Boolean = false) {
        val state = _manualGeminiState.value
        val lines = state.pendingConfirmedLines
        val parsed = state.pendingConfirmedParsedResult ?: state.parsedResult
        if (lines.isEmpty()) return
        val shouldOpenVoiceStudio = openVoiceStudio || state.isDubbingMode
        finalizeManualGeminiApplication(
            state = state,
            parsed = parsed,
            effectiveLines = lines,
            isMultiChunk = state.pendingConfirmedIsMultiChunk,
            suppressAutoVoice = shouldOpenVoiceStudio,
        )
        if (shouldOpenVoiceStudio) {
            openVoiceBatchStudioInternal(isDubbingModeOverride = state.isDubbingMode || _activeTool.value == DashboardTool.DUBBING)
        }
    }

    fun reviewManualGeminiSavedParts() {
        _manualGeminiState.update { it.copy(isAllPartsCompletedReview = false) }
        selectManualChunkIndex(0)
    }

    private fun finalizeManualGeminiApplication(
        state: ManualGeminiWorkflowState,
        parsed: ManualGeminiParsedResult,
        effectiveLines: List<String>,
        isMultiChunk: Boolean,
        suppressAutoVoice: Boolean = false,
    ) {
        if (effectiveLines.isEmpty()) return
        val app = getApplication<Application>()
        activeTtsSpeaker.stop()
        _isTimelinePlaying.value = false
        _playheadMs.value = 0L
        lastTriggeredCueIndex = null
        _measuredCueDurations.value = emptyMap()
        _syncedVoiceWavPath.value = null
        _muxExportState.value = MuxExportState.Idle
        _isInlineEditMode.value = false
        _hasScriptEdits.value = false
        _rewritingCueIndex.value = null

        val cues = ManualGeminiTranslateEngine.buildCuesFromVerifiedTranslation(
            sourceLines = state.sourceLines,
            translatedLines = effectiveLines,
            fallbackDurationMs = state.sourceDurationMs.coerceAtLeast(15_000L),
        )
        val totalDurationMs = maxOf(
            state.sourceDurationMs,
            cues.maxOfOrNull { it.endMs } ?: 0L,
            15_000L,
        ).coerceAtMost(MAX_RECAP_DURATION_MS)
        val activeToolUsed = _activeTool.value ?: DashboardTool.RECAP
        val resolvedTitle = parsed.extractedTitle?.takeIf { it.isNotBlank() }
            ?: parsed.extractedTitles.firstOrNull()?.takeIf { it.isNotBlank() }
            ?: state.sourceTitle.ifBlank { activeToolUsed.title }

        val rawResult = RecapResult(
            sourceTitle = resolvedTitle,
            durationMs = totalDurationMs,
            paragraphs = effectiveLines,
            srtCues = cues,
            srtContent = SrtFormatter.renderSrt(cues),
            isDemoOutput = false,
            toolUsed = activeToolUsed,
            targetLanguage = _targetLanguage.value,
            processedChunkCount = if (isMultiChunk) state.totalChunks else 1,
        )

        _rawSuccessResult = rawResult
        _initialRawSuccessResult = rawResult
        _editableCues.value = InlineScriptSrtEditorEngine.ensureAlignedCues(rawResult)
        val finalResult = AutoDisclaimerFormatter.applyToRecapResult(rawResult, disclaimerConfig.value)
        _uiState.value = RecapUiState.Success(finalResult)
        _segmentSourceDraft.value = finalResult.fullScript
        _contentSegments.value = SrtFormatter.splitContentIntoSegments(
            rawText = finalResult.fullScript,
            targetParts = _segmentTargetCount.value,
            totalDurationMs = finalResult.durationMs,
            existingCues = finalResult.srtCues,
        )

        val socialKit = ManualGeminiTranslateEngine.buildSocialKitFromManualGemini(
            parsed = parsed,
            recapResult = finalResult,
            platform = _selectedSocialPlatform.value,
        )
        _socialKitState.value = SocialKitUiState.Ready(socialKit)

        // Seed Thumbnail headline/suggestions cleanly if JSON Hook Titles were provided (preserving 9:16 design untouched)
        val incomingTitles = parsed.extractedTitles.ifEmpty {
            listOfNotNull(parsed.extractedTitle?.takeIf { it.isNotBlank() })
        }
        if (incomingTitles.isNotEmpty()) {
            _thumbnailMakerState.update { thumb ->
                val newHeadline = incomingTitles.first().trim()
                val mergedSuggestions = (incomingTitles + thumb.aiSuggestions.filterNot { existing ->
                    incomingTitles.any { it.equals(existing, ignoreCase = true) }
                }).distinct().take(6)
                thumb.copy(
                    headlineText = newHeadline,
                    aiSuggestions = mergedSuggestions,
                )
            }
        }

        analyzeViralHooksAndScript(skipRemoteInQuotaSaver = true)
        scanScriptForDollarSafe()
        scheduleDraftAutoSave(immediate = true)
        _manualGeminiState.update { it.copy(isOpen = false) }
        val appliedCount = effectiveLines.size
        _snackbarEvents.tryEmit(app.getString(R.string.manual_gemini_msg_applied, appliedCount))

        if (!suppressAutoVoice && _autoVoiceAfterRecap.value && finalResult.paragraphs.isNotEmpty()) {
            generateAudioOutputWav(textOverride = finalResult.fullScript)
        }
    }

    fun stopManualGeminiWorkflow() {
        manualGeminiPrepareJob?.cancel()
        manualGeminiPrepareJob = null
        val wasOpen = _manualGeminiState.value.isOpen
        _manualGeminiState.value = ManualGeminiWorkflowState()
        if (wasOpen) {
            _snackbarEvents.tryEmit(getApplication<Application>().getString(R.string.manual_gemini_msg_stopped))
        }
    }

    // -------------------------------------------------------------------------
    // Line-by-Line Voice Generation Studio (အသံထုတ်မယ်)
    // -------------------------------------------------------------------------

    fun openVoiceBatchStudio() {
        openVoiceBatchStudioInternal(isDubbingModeOverride = null)
    }

    private fun openVoiceBatchStudioInternal(isDubbingModeOverride: Boolean?) {
        val currentResult = _rawSuccessResult ?: (_uiState.value as? RecapUiState.Success)?.result
        val cuesSource = _editableCues.value.ifEmpty {
            currentResult?.srtCues.orEmpty()
        }
        val activeCues = if (cuesSource.isNotEmpty()) {
            cuesSource
        } else {
            val fallbackLines = resolvePlayableParagraphs()
            fallbackLines.mapIndexed { idx, line ->
                val start = idx * 6_000L
                SrtCue(index = idx + 1, startMs = start, endMs = start + 6_000L, text = line)
            }
        }
        val baseConfig = neuralVoiceStore.state.value
        val voiceLabel = baseConfig.activeVoiceLabel(_selectedVoice.value)
        val sourceTitle = currentResult?.sourceTitle?.takeIf { it.isNotBlank() }
            ?: _selectedVideo.value?.displayName.orEmpty()
        val effectiveDubbingMode = isDubbingModeOverride
            ?: (currentResult?.toolUsed == DashboardTool.DUBBING || _activeTool.value == DashboardTool.DUBBING)

        val existing = _voiceBatchStudioState.value
        val canReuseExisting = existing.items.size == activeCues.size &&
            existing.items.zip(activeCues).all { (prev, next) -> prev.cue.text.trim() == next.text.trim() }

        val items = if (canReuseExisting) {
            existing.items.mapIndexed { idx, prev ->
                val stillExists = !prev.audioFilePath.isNullOrBlank() && File(prev.audioFilePath).exists()
                prev.copy(
                    index = idx,
                    cue = activeCues[idx],
                    status = if (prev.status == VoiceCueGenStatus.READY && !stillExists) {
                        VoiceCueGenStatus.IDLE
                    } else {
                        prev.status
                    },
                    audioFilePath = prev.audioFilePath.takeIf { stillExists },
                )
            }
        } else {
            activeCues.mapIndexed { idx, cue ->
                VoiceCueItemState(index = idx, cue = cue)
            }
        }

        _voiceBatchStudioState.value = VoiceBatchStudioState(
            isOpen = true,
            sourceTitle = sourceTitle,
            voiceLabel = voiceLabel,
            items = items,
            currentPage = if (canReuseExisting) existing.safeCurrentPage else 1,
            mergedWavPath = if (canReuseExisting) existing.mergedWavPath else null,
            mergedMp3Path = if (canReuseExisting) existing.mergedMp3Path else null,
            isDubbingMode = effectiveDubbingMode,
            activeVoiceId = baseConfig.effectiveVoiceId(_selectedVoice.value),
            availableClonedVoices = baseConfig.clonedVoices,
            voiceChangedNeedsRegen = if (canReuseExisting) existing.voiceChangedNeedsRegen else false,
        )
    }

    fun selectVoiceBatchClonedVoice(entry: ClonedVoiceEntry) {
        selectClonedVoiceForRecap(entry = entry, speakSample = false)
    }

    fun regenerateAiCuesForNewVoice() {
        _voiceBatchStudioState.update { it.resetAiCuesForNewVoice() }
        generateAllVoiceBatchCues()
    }

    fun startRecordVoiceBatchCue(index: Int) {
        val app = getApplication<Application>()
        val target = _voiceBatchStudioState.value.items.firstOrNull { it.index == index } ?: return
        if (_voiceBatchStudioState.value.isGeneratingAll) {
            stopVoiceBatchGeneration()
        }
        stopVoiceBatchCuePlayback()
        activeTtsSpeaker.stop()
        cancelRecordVoiceBatchCue()
        val res = cueMicRecorder.startRecording(
            onAutoStopped = {
                viewModelScope.launch(vmExceptionHandler) {
                    stopRecordVoiceBatchCue(index)
                }
            },
        )
        res.onSuccess {
            _voiceBatchStudioState.update {
                it.copy(
                    recordingCueIndex = target.index,
                    recordingElapsedSec = 0,
                    errorMessage = null,
                )
            }
            cueMicElapsedJob?.cancel()
            cueMicElapsedJob = viewModelScope.launch {
                cueMicRecorder.elapsedSec.collect { sec ->
                    _voiceBatchStudioState.update { state ->
                        if (state.recordingCueIndex == index) {
                            state.copy(recordingElapsedSec = sec)
                        } else {
                            state
                        }
                    }
                }
            }
        }.onFailure { err ->
            val msg = err.message ?: app.getString(R.string.voice_batch_record_perm_needed)
            _snackbarEvents.tryEmit(msg)
        }
    }

    fun stopRecordVoiceBatchCue(index: Int) {
        val app = getApplication<Application>()
        cueMicElapsedJob?.cancel()
        cueMicElapsedJob = null
        val activeIdx = _voiceBatchStudioState.value.recordingCueIndex
        if (activeIdx != null && activeIdx != index) {
            cancelRecordVoiceBatchCue()
            return
        }
        viewModelScope.launch(vmExceptionHandler) {
            val sampleRes = withContext(Dispatchers.IO) { cueMicRecorder.stopAndBuildSample() }
            sampleRes.onSuccess { sample ->
                val saved = withContext(Dispatchers.IO) {
                    val outDir = File(app.cacheDir, "voice_batch_cues").apply { mkdirs() }
                    val destFile = File(outDir, "cue_mic_${index}_${System.currentTimeMillis()}.wav")
                    sample.wavFile.copyTo(destFile, overwrite = true)
                    runCatching { sample.wavFile.delete() }
                    val parsedDur = PcmWavUtils.readWavDurationMs(destFile) ?: sample.durationMs
                    destFile.absolutePath to parsedDur
                }
                val (wavPath, durMs) = saved
                _voiceBatchStudioState.update { state ->
                    state.copy(
                        recordingCueIndex = null,
                        recordingElapsedSec = 0,
                        mergedWavPath = null,
                        mergedMp3Path = null,
                        items = state.items.map { item ->
                            if (item.index == index) {
                                item.copy(
                                    status = VoiceCueGenStatus.READY,
                                    audioFilePath = wavPath,
                                    mp3FilePath = null,
                                    errorMessage = null,
                                    durationMs = durMs,
                                    isUserRecorded = true,
                                )
                            } else {
                                item
                            }
                        },
                    )
                }
                _snackbarEvents.tryEmit(
                    app.getString(R.string.voice_batch_record_saved_msg, index + 1, durMs / 1000f)
                )
            }.onFailure { err ->
                _voiceBatchStudioState.update { state ->
                    state.copy(recordingCueIndex = null, recordingElapsedSec = 0)
                }
                val msg = err.message ?: app.getString(R.string.voice_batch_record_perm_needed)
                _snackbarEvents.tryEmit(msg)
            }
        }
    }

    fun cancelRecordVoiceBatchCue() {
        cueMicElapsedJob?.cancel()
        cueMicElapsedJob = null
        cueMicRecorder.cancelRecording()
        _voiceBatchStudioState.update {
            it.copy(recordingCueIndex = null, recordingElapsedSec = 0)
        }
    }

    fun notifyVoiceBatchMicPermissionDenied() {
        val msg = getApplication<Application>().getString(R.string.voice_batch_record_perm_needed)
        _snackbarEvents.tryEmit(msg)
    }

    fun closeVoiceBatchStudio() {
        stopVoiceBatchCuePlayback()
        cancelRecordVoiceBatchCue()
        _voiceBatchStudioState.update { it.copy(isOpen = false, editingCueIndex = null, editingDraftText = "") }
    }

    fun setVoiceBatchStudioPage(page: Int) {
        _voiceBatchStudioState.update { current ->
            current.copy(currentPage = page.coerceIn(1, current.totalPages))
        }
    }

    fun startEditVoiceBatchCue(index: Int) {
        val target = _voiceBatchStudioState.value.items.firstOrNull { it.index == index } ?: return
        _voiceBatchStudioState.update {
            it.copy(
                editingCueIndex = index,
                editingDraftText = target.cue.text,
            )
        }
    }

    fun updateVoiceBatchEditDraft(text: String) {
        _voiceBatchStudioState.update { it.copy(editingDraftText = text) }
    }

    fun dismissVoiceBatchCueEdit() {
        _voiceBatchStudioState.update { it.copy(editingCueIndex = null, editingDraftText = "") }
    }

    fun saveVoiceBatchCueEdit() {
        val current = _voiceBatchStudioState.value
        val idx = current.editingCueIndex ?: return
        val newText = current.editingDraftText.trim()
        if (newText.isEmpty()) return
        if (current.playingCueIndex == idx) {
            stopVoiceBatchCuePlayback()
        }
        val oldPath = current.items.firstOrNull { it.index == idx }?.audioFilePath
        val oldMp3 = current.items.firstOrNull { it.index == idx }?.mp3FilePath
        val oldText = current.items.firstOrNull { it.index == idx }?.cue?.text?.trim()
        val updatedState = current.applyCueTextEdit(idx, newText)
        _voiceBatchStudioState.value = updatedState
        if (oldText != newText) {
            if (!oldPath.isNullOrBlank()) runCatching { File(oldPath).delete() }
            if (!oldMp3.isNullOrBlank()) runCatching { File(oldMp3).delete() }
            if (_rawSuccessResult != null) {
                updateInlineCueText(idx, newText)
            }
        }
    }

    fun generateSingleVoiceBatchCue(index: Int) {
        if (_voiceBatchStudioState.value.isGeneratingAll) return
        val target = _voiceBatchStudioState.value.items.firstOrNull { it.index == index } ?: return
        if (target.cue.text.isBlank()) return
        if (_voiceBatchStudioState.value.playingCueIndex == index) {
            stopVoiceBatchCuePlayback()
        }
        voiceBatchGenJob?.cancel()
        voiceBatchGenJob = viewModelScope.launch(vmExceptionHandler) {
            synthesizeAndStoreBatchCue(index = index, autoJumpToPage = false)
        }
    }

    fun generateAllVoiceBatchCues() {
        val snapshot = _voiceBatchStudioState.value
        if (snapshot.items.isEmpty() || snapshot.isGeneratingAll) return
        stopVoiceBatchCuePlayback()
        val pendingIndices = if (snapshot.allCompleted) {
            snapshot.items.map { it.index }
        } else {
            snapshot.items
                .filter { it.status != VoiceCueGenStatus.READY || it.audioFilePath.isNullOrBlank() }
                .map { it.index }
        }
        if (pendingIndices.isEmpty()) return

        voiceBatchGenJob?.cancel()
        voiceBatchGenJob = viewModelScope.launch(vmExceptionHandler) {
            val app = getApplication<Application>()
            _voiceBatchStudioState.update {
                it.copy(
                    isGeneratingAll = true,
                    errorMessage = null,
                    statusMessage = null,
                )
            }
            try {
                for (idx in pendingIndices) {
                    if (coroutineContext[Job]?.isActive != true) break
                    val text = _voiceBatchStudioState.value.items.firstOrNull { it.index == idx }?.cue?.text.orEmpty()
                    if (text.isBlank()) continue
                    synthesizeAndStoreBatchCue(index = idx, autoJumpToPage = false)
                }
                val after = _voiceBatchStudioState.value
                _voiceBatchStudioState.update {
                    it.copy(
                        isGeneratingAll = false,
                        activeGeneratingIndex = null,
                        statusMessage = app.getString(
                            R.string.voice_batch_all_done_snackbar,
                            after.completedCount,
                            after.totalCount,
                        ),
                    )
                }
                _snackbarEvents.tryEmit(
                    app.getString(R.string.voice_batch_all_done_snackbar, after.completedCount, after.totalCount)
                )
            } catch (e: CancellationException) {
                _voiceBatchStudioState.update { state ->
                    state.copy(
                        isGeneratingAll = false,
                        activeGeneratingIndex = null,
                        items = state.items.map { item ->
                            if (item.status == VoiceCueGenStatus.GENERATING) {
                                item.copy(status = VoiceCueGenStatus.IDLE)
                            } else {
                                item
                            }
                        },
                    )
                }
                throw e
            }
        }
    }

    fun stopVoiceBatchGeneration() {
        voiceBatchGenJob?.cancel()
        voiceBatchGenJob = null
        _voiceBatchStudioState.update { state ->
            state.copy(
                isGeneratingAll = false,
                activeGeneratingIndex = null,
                items = state.items.map { item ->
                    if (item.status == VoiceCueGenStatus.GENERATING) {
                        item.copy(status = VoiceCueGenStatus.IDLE)
                    } else {
                        item
                    }
                },
            )
        }
    }

    private suspend fun synthesizeAndStoreBatchCue(index: Int, autoJumpToPage: Boolean) {
        val app = getApplication<Application>()
        val targetItem = _voiceBatchStudioState.value.items.firstOrNull { it.index == index } ?: return
        val cueText = targetItem.cue.text.trim()
        if (cueText.isEmpty()) return

        _voiceBatchStudioState.update { state ->
            val targetPage = if (autoJumpToPage) (index / state.safePageSize) + 1 else state.safeCurrentPage
            state.copy(
                activeGeneratingIndex = index,
                currentPage = targetPage,
                errorMessage = null,
                items = state.items.map { item ->
                    if (item.index == index) {
                        item.copy(status = VoiceCueGenStatus.GENERATING, errorMessage = null)
                    } else {
                        item
                    }
                },
            )
        }

        val outDir = File(app.cacheDir, "voice_batch_cues").apply { mkdirs() }
        val stamp = System.nanoTime()
        val segWavFile = File(outDir, "cue_${index}_$stamp.wav")
        val segMp3File = File(outDir, "cue_${index}_$stamp.mp3")
        val baseConfig = neuralVoiceStore.state.value
        val baseProfile = _selectedVoice.value
        val rate = _ttsSpeechRate.value
        val pitch = _ttsPitch.value
        val hybridSpeaker = activeTtsSpeaker as? NeuralHybridTtsSpeaker
        val dollarCfg = _dollarSafeConfig.value

        val result = runCatching {
            withContext(Dispatchers.IO) {
                val synthesized = if (hybridSpeaker != null) {
                    hybridSpeaker.synthesizeCueToMp3AndWav(
                        text = cueText,
                        utteranceId = "voice_batch_${index}_$stamp",
                        outWavFile = segWavFile,
                        outMp3File = segMp3File,
                        profile = baseProfile,
                        speechRateMultiplier = rate,
                        pitchMultiplier = pitch,
                        configOverride = baseConfig,
                    )
                } else {
                    val wav = activeTtsSpeaker.synthesizeCueToWavTuned(
                        text = cueText,
                        utteranceId = "voice_batch_${index}_$stamp",
                        outFile = segWavFile,
                        profile = baseProfile,
                        speechRateMultiplier = rate,
                        pitchMultiplier = pitch,
                    )
                    com.example.data.SynthesizedAudioFiles(wavFile = wav, mp3File = null)
                }

                val wavFile = synthesized.wavFile?.takeIf { it.exists() && it.length() > 44L }
                    ?: error(app.getString(R.string.tts_unavailable))
                val hasAudio = runCatching { NeuralVoiceEngine.hasAudiblePcmSignal(wavFile) }.getOrDefault(false)
                if (!hasAudio && cueText.any { it.isLetterOrDigit() }) {
                    error("Empty audio signal generated")
                }

                val beepApplied = if (dollarCfg.enabled && dollarCfg.censorAudioBeep) {
                    DollarSafeCensorEngine.applyBeepCensorToWavFileIfNeeded(wavFile = wavFile, text = cueText)
                } else {
                    false
                }

                val durationMs = PcmWavUtils.readWavDurationMs(wavFile)

                Triple(
                    wavFile.absolutePath,
                    if (beepApplied) null else synthesized.mp3File?.takeIf { it.exists() && it.length() > 128L }?.absolutePath,
                    durationMs,
                )
            }
        }

        result.onSuccess { (wavPath, mp3Path, durMs) ->
            _voiceBatchStudioState.update { state ->
                state.copy(
                    activeGeneratingIndex = if (state.isGeneratingAll) state.activeGeneratingIndex else null,
                    mergedWavPath = null,
                    mergedMp3Path = null,
                    items = state.items.map { item ->
                        if (item.index == index) {
                            item.copy(
                                status = VoiceCueGenStatus.READY,
                                audioFilePath = wavPath,
                                mp3FilePath = mp3Path,
                                errorMessage = null,
                                durationMs = durMs,
                                isUserRecorded = false,
                            )
                        } else {
                            item
                        }
                    },
                )
            }
        }.onFailure { err ->
            runCatching { segWavFile.delete() }
            runCatching { segMp3File.delete() }
            if (err is CancellationException) throw err
            Log.e(TAG, "Voice batch cue $index failed", err)
            _voiceBatchStudioState.update { state ->
                state.copy(
                    activeGeneratingIndex = if (state.isGeneratingAll) state.activeGeneratingIndex else null,
                    items = state.items.map { item ->
                        if (item.index == index) {
                            item.copy(
                                status = VoiceCueGenStatus.ERROR,
                                errorMessage = err.message ?: app.getString(R.string.tts_unavailable),
                            )
                        } else {
                            item
                        }
                    },
                )
            }
        }
    }

    fun playOrStopVoiceBatchCue(index: Int) {
        val current = _voiceBatchStudioState.value
        if (current.playingCueIndex == index) {
            stopVoiceBatchCuePlayback()
            return
        }
        val item = current.items.firstOrNull { it.index == index } ?: return
        val path = item.audioFilePath ?: return
        val file = File(path)
        if (!file.exists() || file.length() <= 44L) {
            _snackbarEvents.tryEmit(getApplication<Application>().getString(R.string.tts_unavailable))
            return
        }

        stopVoiceBatchCuePlayback()
        stopGeneratedAudioPlayback()
        activeTtsSpeaker.stop()

        val myGen = synchronized(voiceBatchAudioLock) {
            voiceBatchPlaybackGen.incrementAndGet()
        }
        val player = MediaPlayer()
        synchronized(voiceBatchAudioLock) {
            voiceBatchMediaPlayer = player
        }
        _voiceBatchStudioState.update { it.copy(playingCueIndex = index) }

        runCatching {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            player.setDataSource(file.absolutePath)
            player.setOnPreparedListener { mp ->
                if (voiceBatchPlaybackGen.get() == myGen) {
                    runCatching { mp.start() }
                } else {
                    runCatching { mp.release() }
                }
            }
            player.setOnCompletionListener {
                if (voiceBatchPlaybackGen.get() == myGen) {
                    stopVoiceBatchCuePlayback()
                }
            }
            player.setOnErrorListener { _, _, _ ->
                if (voiceBatchPlaybackGen.get() == myGen) {
                    stopVoiceBatchCuePlayback()
                }
                true
            }
            player.prepareAsync()
        }.onFailure {
            stopVoiceBatchCuePlayback()
            _snackbarEvents.tryEmit(getApplication<Application>().getString(R.string.tts_unavailable))
        }
    }

    fun stopVoiceBatchCuePlayback() {
        val toRelease = synchronized(voiceBatchAudioLock) {
            voiceBatchPlaybackGen.incrementAndGet()
            val p = voiceBatchMediaPlayer
            voiceBatchMediaPlayer = null
            p
        }
        if (toRelease != null) {
            runCatching {
                if (toRelease.isPlaying) toRelease.stop()
            }
            runCatching { toRelease.release() }
        }
        _voiceBatchStudioState.update { state ->
            if (state.playingCueIndex != null) state.copy(playingCueIndex = null) else state
        }
    }

    fun mergeVoiceBatchCuesToFinalWav() {
        val snapshot = _voiceBatchStudioState.value
        val readyItems = snapshot.items.filter { it.isReady }.sortedBy { it.index }
        if (readyItems.isEmpty() || snapshot.isMergingFinalWav) return

        val app = getApplication<Application>()
        _voiceBatchStudioState.update { it.copy(isMergingFinalWav = true, errorMessage = null) }

        viewModelScope.launch(vmExceptionHandler) {
            val outDir = File(app.cacheDir, "audio_output").apply { mkdirs() }
            val stamp = System.currentTimeMillis()
            val outWav = File(outDir, "mini_recap_batch_voice_$stamp.wav")
            val outMp3 = File(outDir, "mini_recap_batch_voice_$stamp.mp3")

            val mergeRes = runCatching {
                withContext(Dispatchers.IO) {
                    val wavFiles = readyItems.mapNotNull { item ->
                        item.audioFilePath?.let { File(it) }?.takeIf { it.exists() && it.length() > 44L }
                    }
                    require(wavFiles.isNotEmpty()) { app.getString(R.string.tts_unavailable) }
                    val concat = PcmWavUtils.concatenateMonoWavFiles(
                        wavFiles = wavFiles,
                        pauseMs = 180,
                        targetSampleRate = 24_000,
                        outWavFile = outWav,
                    )
                    require(concat.totalSamples > 0L && outWav.exists() && outWav.length() > 44L) {
                        app.getString(R.string.tts_not_ready)
                    }
                    val mp3Files = readyItems.mapNotNull { item ->
                        item.mp3FilePath?.let { File(it) }?.takeIf { it.exists() && it.length() > 128L }
                    }
                    val mergedMp3Path = if (mp3Files.size == wavFiles.size) {
                        runCatching {
                            concatenateMp3FilesStreaming(mp3Files, outMp3)
                            outMp3.takeIf { it.exists() && it.length() > 128L }?.absolutePath
                        }.getOrNull()
                    } else {
                        null
                    }
                    val durationMs = (concat.totalSamples * 1000L) / concat.sampleRate.coerceAtLeast(1)
                    Triple(outWav.absolutePath, mergedMp3Path, Pair(concat.sampleRate, durationMs))
                }
            }

            mergeRes.onSuccess { (wavPath, mp3Path, srAndDur) ->
                val readyState = AudioOutputUiState.Ready(
                    wavFilePath = wavPath,
                    mp3FilePath = mp3Path,
                    durationMs = srAndDur.second,
                    voiceName = snapshot.voiceLabel.ifBlank { neuralVoiceStore.state.value.activeVoiceLabel(_selectedVoice.value) },
                    sampleRate = srAndDur.first,
                    segmentCount = readyItems.size,
                )
                _audioOutputState.value = readyState
                _timelineEditorState.update {
                    it.copy(
                        voiceOverWavPath = wavPath,
                        exportedFilePath = null,
                    )
                }
                _voiceBatchStudioState.update {
                    it.copy(
                        isMergingFinalWav = false,
                        mergedWavPath = wavPath,
                        mergedMp3Path = mp3Path,
                        statusMessage = app.getString(R.string.voice_batch_merged_snackbar, readyItems.size),
                    )
                }
                _snackbarEvents.tryEmit(app.getString(R.string.voice_batch_merged_snackbar, readyItems.size))
            }.onFailure { err ->
                runCatching { outWav.delete() }
                runCatching { outMp3.delete() }
                _voiceBatchStudioState.update {
                    it.copy(
                        isMergingFinalWav = false,
                        errorMessage = err.message ?: app.getString(R.string.tts_unavailable),
                    )
                }
            }
        }
    }

    fun saveMergedVoiceBatchToUri(targetUri: Uri, preferMp3: Boolean) {
        val snapshot = _voiceBatchStudioState.value
        val srcPath = if (preferMp3 && !snapshot.mergedMp3Path.isNullOrBlank()) {
            snapshot.mergedMp3Path
        } else {
            snapshot.mergedWavPath ?: snapshot.mergedMp3Path
        } ?: return
        val app = getApplication<Application>()
        viewModelScope.launch(vmExceptionHandler) {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    val src = File(srcPath)
                    require(src.exists() && src.length() > 44L)
                    app.contentResolver.openOutputStream(targetUri)?.use { out ->
                        src.inputStream().buffered(64 * 1024).use { input ->
                            input.copyTo(out, 64 * 1024)
                        }
                        out.flush()
                    } ?: error("OutputStream was null")
                }.isSuccess
            }
            _snackbarEvents.tryEmit(
                app.getString(
                    if (saved) R.string.voice_batch_audio_saved_msg
                    else if (preferMp3) R.string.msg_audio_mp3_save_failed
                    else R.string.msg_audio_wav_save_failed,
                )
            )
        }
    }

    fun notifyVoiceBatchMergeFirstForShareOrSave() {
        val app = getApplication<Application>()
        _snackbarEvents.tryEmit(app.getString(R.string.voice_batch_no_merged_audio_msg))
    }

    fun mergeVoiceBatchAndOpenEditor() {
        val snapshot = _voiceBatchStudioState.value
        val readyItems = snapshot.items.filter { it.isReady }.sortedBy { it.index }
        if (snapshot.isMergingFinalWav) return

        if (readyItems.isEmpty()) {
            closeVoiceBatchStudio()
            openTimelineEditor()
            return
        }

        val app = getApplication<Application>()
        _voiceBatchStudioState.update { it.copy(isMergingFinalWav = true, errorMessage = null) }

        viewModelScope.launch(vmExceptionHandler) {
            val outDir = File(app.cacheDir, "audio_output").apply { mkdirs() }
            val stamp = System.currentTimeMillis()
            val outWav = File(outDir, "editor_synced_voice_$stamp.wav")
            val targetDurationMs = _timelineEditorState.value.totalDurationMs.coerceAtLeast(0L)

            val mergeRes = runCatching {
                withContext(Dispatchers.IO) {
                    val cueAndWavEntries = readyItems.mapNotNull { item ->
                        val f = item.audioFilePath?.let { File(it) }?.takeIf { it.exists() && it.length() > 44L }
                        f?.let { item.cue to it }
                    }
                    require(cueAndWavEntries.isNotEmpty()) { app.getString(R.string.tts_unavailable) }
                    val aligned = PcmWavUtils.buildSrtAlignedVoiceTrackFromWavFiles(
                        entries = cueAndWavEntries,
                        totalDurationMs = targetDurationMs,
                        targetSampleRate = 24_000,
                        outWavFile = outWav,
                    )
                    require(aligned.totalSamples > 0L && outWav.exists() && outWav.length() > 44L) {
                        app.getString(R.string.tts_not_ready)
                    }
                    val durationMs = (aligned.totalSamples * 1000L) / aligned.sampleRate.coerceAtLeast(1)
                    Triple(outWav.absolutePath, aligned.sampleRate, durationMs)
                }
            }

            mergeRes.onSuccess { (wavPath, sampleRate, durationMs) ->
                val keptMp3Path = snapshot.mergedMp3Path
                    ?.takeIf { File(it).let { f -> f.exists() && f.length() > 128L } }
                _audioOutputState.value = AudioOutputUiState.Ready(
                    wavFilePath = wavPath,
                    mp3FilePath = keptMp3Path,
                    durationMs = durationMs,
                    voiceName = snapshot.voiceLabel.ifBlank { neuralVoiceStore.state.value.activeVoiceLabel(_selectedVoice.value) },
                    sampleRate = sampleRate,
                    segmentCount = readyItems.size,
                )
                val editorIntroMs = _timelineEditorState.value.climaxRiserIntroMs
                val earliestCueStartMs = readyItems.minOfOrNull { it.cue.startMs } ?: 0L
                val voiceAlreadyAlignedToIntro = editorIntroMs > 0L && (
                    earliestCueStartMs >= (editorIntroMs - 250L) ||
                        _timelineEditorState.value.subtitleCues.firstOrNull()?.let { cue ->
                            cue.index == 1 && cue.startMs <= 500L && cue.text.startsWith("🔥 ")
                        } == true
                    )
                _timelineEditorState.update {
                    it.copy(
                        voiceOverWavPath = wavPath,
                        voiceOverIncludesClimaxIntro = voiceAlreadyAlignedToIntro,
                        exportedFilePath = null,
                        exportDurationAudit = null,
                        showExportCompleteScreen = false,
                    )
                }
                _voiceBatchStudioState.update {
                    it.copy(
                        isMergingFinalWav = false,
                        mergedWavPath = snapshot.mergedWavPath ?: wavPath,
                        statusMessage = app.getString(R.string.voice_batch_merged_snackbar, readyItems.size),
                    )
                }
                closeVoiceBatchStudio()
                openTimelineEditor()
            }.onFailure { err ->
                runCatching { outWav.delete() }
                _voiceBatchStudioState.update {
                    it.copy(
                        isMergingFinalWav = false,
                        errorMessage = err.message ?: app.getString(R.string.tts_unavailable),
                    )
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Channel Style Preset Profiles (Voice + BGM + Watermark + Subtitle + Shield)
    // -------------------------------------------------------------------------

    fun saveCurrentChannelPreset(
        name: String,
        overwritePresetId: String? = null,
    ) {
        val app = getApplication<Application>()
        val cleanName = name.trim().take(36).ifEmpty {
            app.getString(R.string.channel_preset_default_name)
        }
        val existingCustom = overwritePresetId?.let { targetId ->
            channelPresets.value.firstOrNull { it.id == targetId && !it.isBuiltInStarter }
        }
        val targetId = existingCustom?.id
            ?: "ch_${java.util.UUID.randomUUID().toString().replace("-", "").take(10)}"

        val neural = neuralVoiceStore.state.value
        val profile = _selectedVoice.value
        val sync = _syncConfig.value
        val bgm = bgmStore.state.value
        val wm = watermarkStore.state.value
        val subStyle = _timelineEditorState.value.subtitleStyle
        val shield = copyrightShieldStore.state.value

        val taglineParts = buildList {
            add(profile.shortBurmeseName)
            add(if (bgm.enabled) bgm.moodPreset.displayName else "No BGM")
            if (shield.enabled) add(shield.preset.label)
        }

        val preset = com.example.model.ChannelStylePreset(
            id = targetId,
            name = cleanName,
            tagline = taglineParts.joinToString(" • "),
            isBuiltInStarter = false,
            voice = com.example.model.ChannelVoicePresetConfig(
                voiceProfile = profile,
                neuralEngine = neural.engine,
                selectedVoiceId = com.example.model.ChannelStylePreset.resolveActiveVoiceId(
                    config = neural,
                    profile = profile,
                ),
                geminiTtsModel = neural.geminiTtsModel,
                speechRate = _ttsSpeechRate.value.coerceIn(0.6f, 1.8f),
                pitch = _ttsPitch.value.coerceIn(0.6f, 1.5f),
                voiceVarietyCastEnabled = _voiceVarietyCastEnabled.value,
                autoLoudnessCompressorEnabled = neural.autoLoudnessCompressorEnabled,
                compressorStrength = neural.compressorStrength,
                softDeEsserEnabled = neural.softDeEsserEnabled,
                deEsserStrength = neural.deEsserStrength,
            ),
            bgm = bgm,
            audioMix = com.example.model.ChannelAudioMixPresetConfig(
                voiceOverGain = sync.voiceOverGain.coerceIn(0.5f, 1.6f),
                duckOriginalAudio = sync.duckOriginalAudio,
                duckedOriginalGain = sync.duckedOriginalGain.coerceIn(0f, 1f),
                backgroundBoostEnabled = sync.backgroundBoostEnabled,
                backgroundBoostGain = sync.backgroundBoostGain.coerceIn(0f, 1f),
                originalPitchShift = sync.originalPitchShift.coerceIn(0.92f, 1.08f),
                antiFingerprintEqEnabled = sync.antiFingerprintEqEnabled,
            ),
            watermark = wm,
            subtitleStyle = subStyle,
            copyrightShield = shield,
            exportResolutionPreset = _timelineEditorState.value.exportResolutionPreset,
            updatedAtMs = System.currentTimeMillis(),
        )

        val saved = channelPresetRepository.savePreset(preset)
        _snackbarEvents.tryEmit(app.getString(R.string.channel_preset_msg_saved, saved.name))
    }

    fun overwriteChannelPresetWithCurrent(presetId: String) {
        val target = channelPresets.value.firstOrNull { it.id == presetId && !it.isBuiltInStarter } ?: return
        saveCurrentChannelPreset(name = target.name, overwritePresetId = target.id)
    }

    fun applyChannelPreset(presetId: String) {
        val preset = channelPresets.value.firstOrNull { it.id == presetId } ?: return
        val app = getApplication<Application>()

        activeTtsSpeaker.stop()
        syncNeuralGeminiKeyFromStore()

        // 1. Voice & Mastering
        _selectedVoice.value = preset.voice.voiceProfile
        neuralVoiceStore.selectEngine(preset.voice.neuralEngine)
        neuralVoiceStore.selectGeminiTtsModel(preset.voice.geminiTtsModel)
        val voiceId = preset.voice.selectedVoiceId.trim()
        if (voiceId.isNotEmpty()) {
            when (preset.voice.neuralEngine) {
                NeuralVoiceEngineType.EDGE_TTS -> neuralVoiceStore.selectEdgeVoice(voiceId)
                NeuralVoiceEngineType.DEVICE_TTS -> neuralVoiceStore.syncFromProfile(preset.voice.voiceProfile)
                NeuralVoiceEngineType.GEMINI_TTS -> neuralVoiceStore.selectGeminiVoice(voiceId)
                NeuralVoiceEngineType.AZURE_NEURAL_MM -> neuralVoiceStore.selectAzureVoice(voiceId)
                NeuralVoiceEngineType.ELEVENLABS -> neuralVoiceStore.selectElevenLabsVoice(voiceId)
                NeuralVoiceEngineType.FISH_AUDIO -> neuralVoiceStore.selectFishReferenceId(voiceId)
                NeuralVoiceEngineType.OPENAI_TTS -> neuralVoiceStore.selectOpenAiVoice(voiceId)
                NeuralVoiceEngineType.NARA_MINI -> neuralVoiceStore.selectNaraVoice(voiceId)
            }
        } else {
            neuralVoiceStore.syncFromProfile(preset.voice.voiceProfile)
        }
        neuralVoiceStore.setAutoLoudnessCompressorEnabled(preset.voice.autoLoudnessCompressorEnabled)
        neuralVoiceStore.setCompressorStrength(preset.voice.compressorStrength)
        neuralVoiceStore.setSoftDeEsserEnabled(preset.voice.softDeEsserEnabled)
        neuralVoiceStore.setDeEsserStrength(preset.voice.deEsserStrength)
        _ttsSpeechRate.value = preset.voice.speechRate.coerceIn(0.6f, 1.8f)
        _ttsPitch.value = preset.voice.pitch.coerceIn(0.6f, 1.5f)
        _voiceVarietyCastEnabled.value = preset.voice.voiceVarietyCastEnabled

        // 2. BGM & Original Audio Mix
        bgmStore.update { preset.bgm }
        bgmStore.saveOriginalAudioShield(
            pitchShift = preset.audioMix.originalPitchShift,
            antiFingerprintEq = preset.audioMix.antiFingerprintEqEnabled,
        )
        val updatedBgm = bgmStore.state.value
        _syncConfig.update { currentSync ->
            currentSync.copy(
                voiceProfile = preset.voice.voiceProfile,
                bgmConfig = updatedBgm,
                voiceOverGain = preset.audioMix.voiceOverGain.coerceIn(0.5f, 1.6f),
                duckOriginalAudio = preset.audioMix.duckOriginalAudio,
                duckedOriginalGain = preset.audioMix.duckedOriginalGain.coerceIn(0f, 1f),
                backgroundBoostEnabled = preset.audioMix.backgroundBoostEnabled,
                backgroundBoostGain = preset.audioMix.backgroundBoostGain.coerceIn(0f, 1f),
                originalPitchShift = preset.audioMix.originalPitchShift.coerceIn(0.92f, 1.08f),
                antiFingerprintEqEnabled = preset.audioMix.antiFingerprintEqEnabled,
            )
        }

        // 3. Watermark
        watermarkStore.update { preset.watermark }
        val updatedWm = watermarkStore.state.value

        // 4. Copyright Shield
        copyrightShieldStore.update { preset.copyrightShield }
        val updatedShield = copyrightShieldStore.state.value

        // 5. Subtitle Style & Timeline Sync
        _timelineEditorState.update { state ->
            state.copy(
                subtitleStyle = preset.subtitleStyle,
                watermarkConfig = updatedWm,
                bgmConfig = updatedBgm,
                originalAudioEnvelope = _syncConfig.value.toOriginalAudioEnvelopeConfig(),
                copyrightShield = updatedShield,
                exportResolutionPreset = preset.exportResolutionPreset,
                exportedFilePath = null,
                exportError = null,
            )
        }

        invalidateVoiceOutputs()
        channelPresetRepository.setActivePresetId(preset.id)
        _snackbarEvents.tryEmit(app.getString(R.string.channel_preset_msg_applied, preset.name))
    }

    fun deleteChannelPreset(presetId: String) {
        val target = channelPresets.value.firstOrNull { it.id == presetId } ?: return
        if (target.isBuiltInStarter) return
        channelPresetRepository.deletePreset(presetId)
        _snackbarEvents.tryEmit(
            getApplication<Application>().getString(R.string.channel_preset_msg_deleted, target.name)
        )
    }

    fun clearActiveChannelPreset() {
        channelPresetRepository.setActivePresetId(null)
    }

    private fun normalizeUrlOrNull(raw: String): String? {
        val extracted = UrlMetadataAndCaptionExtractor.normalizeAndExtractShareUrl(raw) ?: return null
        return extracted.takeIf { isValidHttpUrl(it) }
    }

    private fun isValidHttpUrl(url: String): Boolean {
        val lower = url.lowercase()
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) return false
        return Patterns.WEB_URL.matcher(url).matches()
    }

    // Feature #10: PDF / Novel / Manhwa-Comic Panel to Video Recap actions
    fun onComicImagesPicked(uris: List<Uri>) {
        if (uris.isEmpty() || _comicPdfState.value.isBuildingVideo) return
        val app = getApplication<Application>()
        viewModelScope.launch(vmExceptionHandler) {
            _comicPdfState.update { it.copy(isLoadingPanels = true, errorMessage = null, builtVideoInfo = null) }
            runCatching {
                withContext(Dispatchers.IO) {
                    ComicPdfRecapEngine.loadImagePanels(app, uris)
                }
            }.onSuccess { loaded ->
                loadedComicBitmaps = loaded.bitmaps
                _inputMode.value = InputMode.COMIC_PDF
                _comicPdfState.update {
                    it.copy(
                        sourceLabel = loaded.title,
                        sourceTypeLabel = loaded.sourceTypeLabel,
                        panelCount = loaded.bitmaps.size,
                        totalPagesAvailable = loaded.totalPagesAvailable,
                        isLoadingPanels = false,
                        previewPanelBitmaps = loaded.bitmaps,
                        builtVideoInfo = null,
                        errorMessage = null,
                    )
                }
            }.onFailure { err ->
                _comicPdfState.update {
                    it.copy(
                        isLoadingPanels = false,
                        errorMessage = err.message ?: app.getString(R.string.err_processing_failed),
                    )
                }
            }
        }
    }

    fun onPdfDocumentPicked(uri: Uri) {
        if (_comicPdfState.value.isBuildingVideo) return
        val app = getApplication<Application>()
        viewModelScope.launch(vmExceptionHandler) {
            _comicPdfState.update { it.copy(isLoadingPanels = true, errorMessage = null, builtVideoInfo = null) }
            runCatching {
                withContext(Dispatchers.IO) {
                    ComicPdfRecapEngine.loadPdfPages(app, uri)
                }
            }.onSuccess { loaded ->
                loadedComicBitmaps = loaded.bitmaps
                _inputMode.value = InputMode.COMIC_PDF
                _comicPdfState.update {
                    it.copy(
                        sourceLabel = loaded.title,
                        sourceTypeLabel = loaded.sourceTypeLabel,
                        panelCount = loaded.bitmaps.size,
                        totalPagesAvailable = loaded.totalPagesAvailable,
                        isLoadingPanels = false,
                        previewPanelBitmaps = loaded.bitmaps,
                        builtVideoInfo = null,
                        errorMessage = null,
                    )
                }
            }.onFailure { err ->
                _comicPdfState.update {
                    it.copy(
                        isLoadingPanels = false,
                        errorMessage = err.message ?: app.getString(R.string.err_processing_failed),
                    )
                }
            }
        }
    }

    fun updateComicAspectMode(mode: ComicAspectMode) {
        _comicPdfState.update { it.copy(aspectMode = mode, builtVideoInfo = null) }
    }

    fun updateComicSecondsPerPanel(seconds: Float) {
        _comicPdfState.update { it.copy(secondsPerPanel = seconds.coerceIn(2.5f, 7.0f), builtVideoInfo = null) }
    }

    fun updateComicExtraNotes(notes: String) {
        _comicPdfState.update { it.copy(extraContextNotes = notes) }
    }

    fun clearComicPdfSession() {
        loadedComicBitmaps = emptyList()
        _comicPdfState.value = ComicPdfStudioState()
        _selectedVideo.value = null
    }

    fun buildVideoFromComicOrPdf(autoRunRecapAfter: Boolean = false) {
        if (loadedComicBitmaps.isEmpty() || _comicPdfState.value.isBuildingVideo) return
        val app = getApplication<Application>()
        val snapshot = _comicPdfState.value
        val bitmaps = loadedComicBitmaps
        viewModelScope.launch(vmExceptionHandler) {
            _comicPdfState.update {
                it.copy(
                    isBuildingVideo = true,
                    buildProgress = 0.02f,
                    errorMessage = null,
                )
            }
            runCatching {
                val mp4File = withContext(Dispatchers.IO) {
                    ComicPdfRecapEngine.synthesizeKenBurnsSlideshowMp4(
                        cacheDir = app.cacheDir,
                        title = snapshot.sourceLabel.ifBlank { "comic_recap" },
                        bitmaps = bitmaps,
                        aspectMode = snapshot.aspectMode,
                        secondsPerPanel = snapshot.secondsPerPanel,
                        onProgress = { prog ->
                            _comicPdfState.update { st -> st.copy(buildProgress = prog) }
                        },
                    )
                }
                val spec = ComicPdfRecapEngine.computePanelTimelineSpec(
                    panelCount = bitmaps.size,
                    secondsPerPanel = snapshot.secondsPerPanel,
                )
                val info = SelectedVideoInfo(
                    uri = Uri.fromFile(mp4File),
                    displayName = "${snapshot.sourceLabel.ifBlank { "Comic" }}.mp4",
                    durationMs = spec.totalDurationMs,
                    fileSizeBytes = mp4File.length(),
                    width = snapshot.aspectMode.width,
                    height = snapshot.aspectMode.height,
                    thumbnail = bitmaps.firstOrNull(),
                )
                info
            }.onSuccess { info ->
                _selectedVideo.value = info
                _comicPdfState.update {
                    it.copy(
                        isBuildingVideo = false,
                        buildProgress = 1f,
                        builtVideoInfo = info,
                        errorMessage = null,
                    )
                }
                refreshZeroKeyCheckpointAndSafety(info)
                if (autoRunRecapAfter) {
                    startRecap()
                }
            }.onFailure { err ->
                _comicPdfState.update {
                    it.copy(
                        isBuildingVideo = false,
                        buildProgress = 0f,
                        errorMessage = err.message ?: app.getString(R.string.err_processing_failed),
                    )
                }
            }
        }
    }
}
