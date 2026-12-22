package com.example.model

import android.graphics.Bitmap
import android.net.Uri

const val MAX_VIDEO_DURATION_MS = 10_800_000L // 3 hours (180 minutes) — supported for Auto Split / Timeline cutting
const val MAX_RECAP_DURATION_MS = MAX_VIDEO_DURATION_MS // 3 hours (10,800 seconds) — full-length Translation / Recap
const val LONG_FORM_THRESHOLD_MS = 240_000L // 4+ minutes switches cleanly into chunked long-form translation/recap
const val RECAP_15_MIN_LIMIT_WARNING_MM = "ဘာသာပြန်/Recap ကို ၃ နာရီ (3:00:00) အထိသာ ကန့်သတ်ထားပါသည်"

enum class InputMode {
    FILE,
    URL,
    TEXT,
    COMIC_PDF,
}

enum class AppLanguage(val code: String) {
    MM("MM"),
    EN("EN"),
}

enum class DashboardTab {
    HOME,
    TOOLS,
    WALLET,
    PROJECTS,
    ACCOUNT,
}

enum class DashboardTool(
    val id: String,
    val title: String,
    val subtitleMm: String,
    val subtitleEn: String,
    val defaultInputMode: InputMode,
) {
    RECAP(
        id = "recap",
        title = "Recap",
        subtitleMm = "မူရင်းဇာတ်လမ်း အနှစ်ချုပ်",
        subtitleEn = "Original Story Summary",
        defaultInputMode = InputMode.FILE,
    ),
    RECAP_TO_RECAP(
        id = "recap_to_recap",
        title = "Recap to Recap",
        subtitleMm = "ရှိပြီးသား Recap ပြန်ဖန်တီး",
        subtitleEn = "Remix Existing Recap",
        defaultInputMode = InputMode.TEXT,
    ),
    ORIGINAL_TO_RECAP(
        id = "original_to_recap",
        title = "Original to Recap",
        subtitleMm = "မူရင်းဗီဒီယိုမှ Storytelling Recap ပြောင်းမယ်",
        subtitleEn = "Original Video -> Story Recap",
        defaultInputMode = InputMode.FILE,
    ),
    DUBBING(
        id = "dubbing",
        title = "Dubbing",
        subtitleMm = "အသံအစားထိုး",
        subtitleEn = "Burmese Voice Dubbing",
        defaultInputMode = InputMode.TEXT,
    ),
    SUBTITLES(
        id = "subtitles",
        title = "Subtitles",
        subtitleMm = "ဗီဒီယိုစာတန်း",
        subtitleEn = "Video Captions",
        defaultInputMode = InputMode.FILE,
    ),
    SRT(
        id = "srt",
        title = "SRT",
        subtitleMm = "စာတန်းဖိုင်",
        subtitleEn = "Subtitle File (.srt)",
        defaultInputMode = InputMode.TEXT,
    ),
    DOWNLOAD(
        id = "download",
        title = "Download",
        subtitleMm = "Video / Audio",
        subtitleEn = "Video / Audio",
        defaultInputMode = InputMode.URL,
    ),
    NEWS_VIDEO(
        id = "news_video",
        title = "သတင်း ဗီဒီယို",
        subtitleMm = "သတင်း Link / စာသား -> မြန်မာ သတင်းဗီဒီယို",
        subtitleEn = "News Link / Text -> Burmese News Video",
        defaultInputMode = InputMode.TEXT,
    ),
}

enum class BurmeseVoiceProfile(
    val shortBurmeseName: String,
    val defaultPitch: Float,
    val defaultSpeechRate: Float,
) {
    THIHA(
        shortBurmeseName = "သီဟ",
        defaultPitch = 0.85f,
        defaultSpeechRate = 0.97f,
    ),
    NILA(
        shortBurmeseName = "နီလာ",
        defaultPitch = 1.04f,
        defaultSpeechRate = 0.98f,
    ),
}

data class TtsPlaybackState(
    val isReady: Boolean = false,
    val isUnavailable: Boolean = false,
    val isSpeaking: Boolean = false,
    val isLoading: Boolean = false,
    val activeParagraphIndex: Int? = null,
    val totalParagraphs: Int = 0,
    val hasBurmeseVoice: Boolean = true,
    val statusNotice: String? = null,
    val errorMessage: String? = null,
)

data class SelectedVideoInfo(
    val uri: Uri,
    val displayName: String,
    val durationMs: Long,
    val fileSizeBytes: Long?,
    val width: Int?,
    val height: Int?,
    val thumbnail: Bitmap?,
)

enum class ProcessingStage(val stepNumber: Int) {
    EXTRACTING_AUDIO(1),
    TRANSCRIBING(2),
    WRITING_BURMESE_SCRIPT(3),
    BUILDING_SUBTITLES(4),
}

data class SrtCue(
    val index: Int,
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val secondaryText: String? = null,
)

enum class RecapTargetLanguage(
    val code: String,
    val label: String,
    val promptName: String,
    val spokenRule: String,
) {
    MYANMAR(
        code = "MM",
        label = "မြန်မာ (MM)",
        promptName = "Burmese (Myanmar)",
        spokenRule = "Translate cleanly into natural, engaging spoken-style Burmese (မြန်မာစကားပြေ) suitable for video narration and subtitles.",
    ),
    ENGLISH(
        code = "EN",
        label = "English (EN)",
        promptName = "English",
        spokenRule = "Translate cleanly into crisp, engaging spoken-style English suitable for video narration and subtitles.",
    ),
    CHINESE(
        code = "ZH",
        label = "中文 (ZH)",
        promptName = "Simplified Chinese",
        spokenRule = "Translate cleanly into natural, engaging spoken-style Simplified Chinese suitable for video narration and subtitles.",
    ),
    JAPANESE(
        code = "JA",
        label = "日本語 (JA)",
        promptName = "Japanese",
        spokenRule = "Translate cleanly into natural spoken-style Japanese suitable for video narration and subtitles.",
    ),
    KOREAN(
        code = "KO",
        label = "한국어 (KO)",
        promptName = "Korean",
        spokenRule = "Translate cleanly into natural spoken-style Korean suitable for video narration and subtitles.",
    ),
    THAI(
        code = "TH",
        label = "ไทย (TH)",
        promptName = "Thai",
        spokenRule = "Translate cleanly into natural spoken-style Thai suitable for video narration and subtitles.",
    ),
}

data class RecapTimeWindow(
    val chunkIndex: Int,
    val totalChunks: Int,
    val startMs: Long,
    val endMs: Long,
    val label: String,
)

data class RecapResult(
    val sourceTitle: String,
    val durationMs: Long,
    val paragraphs: List<String>,
    val srtCues: List<SrtCue>,
    val srtContent: String,
    val isDemoOutput: Boolean,
    val toolUsed: DashboardTool = DashboardTool.RECAP,
    val targetLanguage: RecapTargetLanguage = RecapTargetLanguage.MYANMAR,
    val processedChunkCount: Int = 1,
    val isTruncatedAtMaxLimit: Boolean = false,
    val sourceOriginalDurationMs: Long = durationMs,
    val limitNoticeMessage: String? = null,
) {
    val fullScript: String
        get() = paragraphs.joinToString(separator = "\n\n")
}

sealed interface RecapRequest {
    data class LocalVideo(
        val info: SelectedVideoInfo,
        val toolMode: DashboardTool = DashboardTool.RECAP,
        val targetLanguage: RecapTargetLanguage = RecapTargetLanguage.MYANMAR,
        val chunkWindowMinutes: Int = 10,
        val selectedWindows: List<RecapTimeWindow> = emptyList(),
        val viralScriptConfig: ViralScriptConfig = ViralScriptConfig(),
        val turboConfig: TurboPipelineConfig = TurboPipelineConfig(),
    ) : RecapRequest

    data class VideoUrl(
        val url: String,
        val toolMode: DashboardTool = DashboardTool.RECAP,
        val targetLanguage: RecapTargetLanguage = RecapTargetLanguage.MYANMAR,
        val chunkWindowMinutes: Int = 10,
        val extractedMetadata: ExtractedUrlMetadata? = null,
        val selectedWindows: List<RecapTimeWindow> = emptyList(),
        val viralScriptConfig: ViralScriptConfig = ViralScriptConfig(),
        val turboConfig: TurboPipelineConfig = TurboPipelineConfig(),
    ) : RecapRequest

    data class TextInput(
        val text: String,
        val toolMode: DashboardTool = DashboardTool.RECAP_TO_RECAP,
        val targetLanguage: RecapTargetLanguage = RecapTargetLanguage.MYANMAR,
        val chunkWindowMinutes: Int = 10,
        val selectedWindows: List<RecapTimeWindow> = emptyList(),
        val viralScriptConfig: ViralScriptConfig = ViralScriptConfig(),
        val turboConfig: TurboPipelineConfig = TurboPipelineConfig(),
    ) : RecapRequest
}

enum class UrlSourceKind(val label: String) {
    YOUTUBE("YouTube"),
    DIRECT_VIDEO("Direct Video"),
    WEBPAGE_ARTICLE("Web / News"),
}

data class ExtractedCaptionTrackInfo(
    val languageCode: String,
    val label: String,
    val isAutoGenerated: Boolean,
)

data class ExtractedUrlMetadata(
    val url: String,
    val sourceKind: UrlSourceKind,
    val title: String,
    val authorOrSite: String? = null,
    val durationMs: Long? = null,
    val description: String? = null,
    val captionText: String? = null,
    val captionCues: List<SrtCue> = emptyList(),
    val activeCaptionLanguage: String? = null,
    val availableCaptions: List<ExtractedCaptionTrackInfo> = emptyList(),
    val playableVideoUrl: String? = null,
    val playableVideoHeaders: Map<String, String> = emptyMap(),
    val thumbnailUrl: String? = null,
    val fetchedAtMs: Long = System.currentTimeMillis(),
)

sealed interface UrlInspectionState {
    data object Idle : UrlInspectionState
    data object Loading : UrlInspectionState
    data class Ready(val metadata: ExtractedUrlMetadata) : UrlInspectionState
    data class Error(val message: String) : UrlInspectionState
}

sealed interface RecapUiState {
    data object Idle : RecapUiState
    data class Processing(
        val stage: ProcessingStage,
        val progress: Float,
        val statusDetail: String? = null,
        val completedChunks: Int = 0,
        val totalChunks: Int = 0,
        val currentChunkIndex: Int = 0,
        val writerLabel: String? = null,
        val speakerContextSummary: String? = null,
    ) : RecapUiState

    data class Success(val result: RecapResult) : RecapUiState
    data class Error(val message: String) : RecapUiState
}

data class AutoDisclaimerConfig(
    val enabled: Boolean = true,
    val text: String = DEFAULT_DISCLAIMER_TEXT,
) {
    companion object {
        const val DEFAULT_DISCLAIMER_TEXT =
            "Copyright Disclaimer (Fair Use): ဤဗီဒီယိုသည် မူရင်းဖန်တီးမှုကို ဝေဖန်သုံးသပ်ချက်နှင့် ပညာပေးရည်ရွယ်ချက် (Fair Use) ဖြင့် ပြန်လည်တင်ဆက်ထားသော Mini Recap ဖြစ်ပါသည်။"

        val PRESETS: List<Pair<String, String>> = listOf(
            "Fair Use (MM)" to DEFAULT_DISCLAIMER_TEXT,
            "Fair Use (EN)" to "Copyright Disclaimer under Fair Use: Commentary, review, and recap created strictly for educational & transformative entertainment purposes.",
            "News Credit" to "သတင်းအရင်းအမြစ် မှတ်ချက် — ဤဗီဒီယိုသည် အများပြည်သူဆိုင်ရာ သတင်းအချက်အလက်များကို ကိုးကားတင်ဆက်ထားပါသည်။",
        )
    }
}

sealed interface DeviceSaveState {
    data object Idle : DeviceSaveState
    data class Saving(
        val targetLabel: String,
        val progress: Float,
        val bytesCopied: Long,
        val totalBytes: Long,
    ) : DeviceSaveState

    data class Saved(
        val destinationLabel: String,
        val uriString: String,
    ) : DeviceSaveState

    data class Failed(val message: String) : DeviceSaveState
}

data class ContentSegment(
    val partNumber: Int,
    val title: String,
    val body: String,
    val startMs: Long = 0L,
    val endMs: Long = 0L,
    val wordCount: Int = 0,
)

enum class GeminiTextGenerationStyle(
    val label: String,
    val promptInstruction: String,
) {
    RECAP_SCRIPT(
        label = "Burmese Recap",
        promptInstruction = "Write a natural, engaging spoken-style Burmese recap script in clear cohesive paragraphs.",
    ),
    CHAPTER_BREAKDOWN(
        label = "Chapters",
        promptInstruction = "Break the content down into structured sequential Burmese chapters with clear chapter transitions separated by double newlines.",
    ),
    NARRATION_HOOKS(
        label = "Hooks & Intro",
        promptInstruction = "Write 4 punchy Burmese opening hooks and viral video titles followed by a short narrative bridge, separated by double newlines.",
    ),
    KEY_TAKEAWAYS(
        label = "Takeaways",
        promptInstruction = "Summarize the key insights, emotional highlights, and actionable takeaways in concise Burmese paragraphs separated by double newlines.",
    ),
}

sealed interface GeminiTextUiState {
    data object Idle : GeminiTextUiState
    data class Generating(val styleLabel: String) : GeminiTextUiState
    data class Ready(
        val text: String,
        val modelName: String,
        val style: GeminiTextGenerationStyle,
        val promptUsed: String,
    ) : GeminiTextUiState
    data class Error(val message: String) : GeminiTextUiState
}

sealed interface AudioOutputUiState {
    data object Idle : AudioOutputUiState
    data class Generating(
        val stepLabel: String,
        val progress: Float,
    ) : AudioOutputUiState
    data class Ready(
        val wavFilePath: String,
        val mp3FilePath: String? = null,
        val durationMs: Long,
        val voiceName: String,
        val sampleRate: Int,
        val segmentCount: Int,
    ) : AudioOutputUiState
    data class Error(val message: String) : AudioOutputUiState
}

enum class SocialPlatformPreset(
    val label: String,
    val aspectHint: String,
) {
    YOUTUBE_LONG("YouTube", "16:9 • SEO Title & Hook"),
    TIKTOK_REELS("TikTok / Reels", "9:16 • Fast 3s Hook"),
    FACEBOOK_RECAP("Facebook Recap", "Story & Shareable Post"),
}

data class AutoSocialKit(
    val titles: List<String>,
    val openingHook: String,
    val thumbnailTexts: List<String>,
    val captionPost: String,
    val hashtags: List<String>,
    val platform: SocialPlatformPreset = SocialPlatformPreset.YOUTUBE_LONG,
    val targetLanguage: RecapTargetLanguage = RecapTargetLanguage.MYANMAR,
    val isAiGenerated: Boolean = false,
) {
    fun formatAllAsShareText(): String = buildString {
        if (titles.isNotEmpty()) {
            append("Titles:\n")
            titles.forEachIndexed { idx, t -> append("${idx + 1}. $t\n") }
            append('\n')
        }
        if (openingHook.isNotBlank()) {
            append("3s Hook:\n$openingHook\n\n")
        }
        if (thumbnailTexts.isNotEmpty()) {
            append("Thumbnail Text:\n")
            thumbnailTexts.forEach { append("• $it\n") }
            append('\n')
        }
        if (captionPost.isNotBlank()) {
            append("Post Caption:\n$captionPost\n\n")
        }
        if (hashtags.isNotEmpty()) {
            append(hashtags.joinToString(" "))
        }
    }.trim()
}

sealed interface SocialKitUiState {
    data object Idle : SocialKitUiState
    data class Generating(val platformLabel: String) : SocialKitUiState
    data class Ready(val kit: AutoSocialKit) : SocialKitUiState
    data class Error(val message: String) : SocialKitUiState
}

data class ImportedSrtDocument(
    val fileName: String,
    val sourceTitle: String,
    val cues: List<SrtCue>,
    val plainScript: String,
    val rawSrtContent: String,
    val totalDurationMs: Long,
)

data class ProjectDraft(
    val draftId: String,
    val title: String,
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val tool: DashboardTool = DashboardTool.RECAP,
    val inputMode: InputMode = InputMode.FILE,
    val videoUriString: String? = null,
    val videoDisplayName: String? = null,
    val videoDurationMs: Long = 0L,
    val videoUrl: String = "",
    val textInput: String = "",
    val targetLanguage: RecapTargetLanguage = RecapTargetLanguage.MYANMAR,
    val chunkWindowMinutes: Int = 10,
    val selectedVoice: BurmeseVoiceProfile = BurmeseVoiceProfile.THIHA,
    val ttsSpeechRate: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    val recapResult: RecapResult? = null,
    val hasScriptEdits: Boolean = false,
    val selectedSocialPlatform: SocialPlatformPreset = SocialPlatformPreset.YOUTUBE_LONG,
    val socialKit: AutoSocialKit? = null,
    val importedSrtFileName: String? = null,
    val importedSrtCueCount: Int = 0,
) {
    val cueCount: Int
        get() = recapResult?.srtCues?.size ?: importedSrtCueCount

    val isCompletedRecap: Boolean
        get() = recapResult != null

    val previewSnippet: String
        get() = recapResult?.paragraphs?.firstOrNull()?.takeIf { it.isNotBlank() }
            ?: textInput.trim().lineSequence().firstOrNull()?.takeIf { it.isNotBlank() }
            ?: videoUrl.takeIf { it.isNotBlank() }
            ?: videoDisplayName
            ?: importedSrtFileName
            ?: tool.subtitleEn
}

enum class ComicAspectMode(
    val label: String,
    val width: Int,
    val height: Int,
) {
    PORTRAIT_9_16("9:16 Manhwa / Reels", 720, 1280),
    LANDSCAPE_16_9("16:9 Cinema / Manga", 1280, 720),
}

data class ComicPdfStudioState(
    val sourceLabel: String = "",
    val sourceTypeLabel: String = "",
    val panelCount: Int = 0,
    val totalPagesAvailable: Int = 0,
    val secondsPerPanel: Float = 4.0f,
    val aspectMode: ComicAspectMode = ComicAspectMode.PORTRAIT_9_16,
    val extraContextNotes: String = "",
    val isLoadingPanels: Boolean = false,
    val isBuildingVideo: Boolean = false,
    val buildProgress: Float = 0f,
    val buildStatusText: String = "",
    val previewPanelBitmaps: List<Bitmap> = emptyList(),
    val builtVideoInfo: SelectedVideoInfo? = null,
    val errorMessage: String? = null,
)


