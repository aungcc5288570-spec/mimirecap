package com.example.model

import android.net.Uri
import androidx.annotation.FontRes
import com.example.R
import kotlin.math.roundToLong

enum class BurmeseSubtitleFont(
    val displayName: String,
    @FontRes val fontResId: Int,
) {
    NOTO_SANS_MYANMAR("NotoSansMyanmar", R.font.noto_sans_myanmar),
    MYANMAR_SANS_PRO("MyanmarSansPro", R.font.padauk),
    NOTO_SERIF_MYANMAR("NotoSerifMyanmar", R.font.noto_serif_myanmar),
}

enum class CanvasAspectRatio(
    val label: String,
    val ratio: Float,
    val description: String,
) {
    ORIGINAL("Original", 0f, "Match Video"),
    RATIO_16_9("16:9", 16f / 9f, "Landscape"),
    RATIO_9_16("9:16", 9f / 16f, "Reels / TikTok"),
    RATIO_1_1("1:1", 1f, "Square"),
    RATIO_4_5("4:5", 4f / 5f, "Portrait Feed"),
    ;

    fun resolveRatio(sourceWidth: Int, sourceHeight: Int): Float {
        if (this != ORIGINAL) return ratio
        if (sourceWidth <= 0 || sourceHeight <= 0) return 16f / 9f
        return (sourceWidth.toFloat() / sourceHeight.toFloat()).coerceIn(0.25f, 4.0f)
    }
}

enum class VideoScaleMode(
    val label: String,
    val description: String,
) {
    FIT("Fit", "Full video + bars/blur"),
    CROP("Crop", "Fill frame (no bars)"),
}

enum class CanvasBackgroundStyle(
    val label: String,
) {
    BLUR_BACKGROUND("Blur BG"),
    BLACK_BARS("Black Bars"),
    CUSTOM_COLOR("Solid Color"),
}

enum class TimelineToolPanel {
    CLIPS,
    SUBTITLE_STYLE,
    CANVAS,
    CROP,
    WATERMARK,
    MASK,
    BGM,
    MOTION,
    SHIELD,
}

enum class SocialSafeZonePreset(
    val label: String,
    val badge: String,
    val topUnsafeFraction: Float,
    val bottomUnsafeFraction: Float,
    val rightUnsafeFraction: Float,
    val leftUnsafeFraction: Float,
    val recommendedSubtitleY: Float,
) {
    OFF("Off", "ပိတ်", 0f, 0f, 0f, 0f, 0.75f),
    TIKTOK("TikTok", "9:16 UI", 0.12f, 0.25f, 0.15f, 0.04f, 0.66f),
    REELS_SHORTS("Reels/Shorts", "IG / YT", 0.11f, 0.23f, 0.14f, 0.04f, 0.68f),
    YOUTUBE_16_9("YouTube", "16:9 UI", 0.08f, 0.16f, 0.05f, 0.05f, 0.78f);

    fun isSubtitlePositionSafe(xFraction: Float, yFraction: Float): Boolean {
        if (this == OFF) return true
        val minY = topUnsafeFraction + 0.03f
        val maxY = 1f - bottomUnsafeFraction - 0.03f
        val minX = leftUnsafeFraction + 0.04f
        val maxX = 1f - rightUnsafeFraction - 0.04f
        return yFraction in minY..maxY && xFraction in minX..maxX
    }

    companion object {
        fun defaultForCanvasRatio(ratio: CanvasAspectRatio): SocialSafeZonePreset = when (ratio) {
            CanvasAspectRatio.RATIO_9_16,
            CanvasAspectRatio.RATIO_4_5,
            CanvasAspectRatio.RATIO_1_1 -> TIKTOK
            CanvasAspectRatio.RATIO_16_9,
            CanvasAspectRatio.ORIGINAL -> YOUTUBE_16_9
        }
    }
}

enum class KenBurnsMotionPreset(
    val label: String,
    val badge: String,
) {
    OFF("Off", "Static"),
    CINEMA_DRIFT("Cinema Drift", "Smooth"),
    REELS_DYNAMIC("Reels Dynamic", "Zoom+Beat"),
    ACTION_PUNCH("Action Punch", "Max Viral"),
}

data class KenBurnsMotionConfig(
    val enabled: Boolean = false,
    val preset: KenBurnsMotionPreset = KenBurnsMotionPreset.OFF,
    val slowZoomAmount: Float = 0.08f,
    val panDriftEnabled: Boolean = true,
    val punchZoomOnBeats: Boolean = true,
    val punchStrength: Float = 0.07f,
    val cycleDurationMs: Long = 8_000L,
)

enum class HardsubMaskMode(
    val label: String,
    val badge: String,
) {
    BLUR_MASK("Blur Box", "Soft Blur"),
    MOSAIC_PIXEL("Mosaic", "Pixelate"),
    FEATHERED_BAR("Feather", "Gradient"),
    SOLID_BAR("Cover Bar", "Matte"),
}

data class HardsubMaskConfig(
    val enabled: Boolean = false,
    val mode: HardsubMaskMode = HardsubMaskMode.BLUR_MASK,
    val centerXFraction: Float = 0.50f,
    val centerYFraction: Float = 0.85f,
    val widthFraction: Float = 0.88f,
    val heightFraction: Float = 0.14f,
    val intensity: Float = 0.85f,
    val cornerRadiusDp: Float = 10f,
    val tintColorArgb: Long = 0xE6090711L,
)

enum class CaptionAnimationStyle(
    val label: String,
    val badge: String,
) {
    STATIC("Classic", "Static"),
    KARAOKE_GLOW("Karaoke", "Glow"),
    WORD_BOX("Word Box", "Reels"),
    POP_BOUNCE("Pop Bounce", "TikTok"),
    HORMOZI_PUNCH("Hormozi", "CapCut Pop"),
    WORD_REVEAL("Type Reveal", "Word-by-Word"),
    KARAOKE_POP_PILL("Karaoke Pop", "Pop + Pill"),
}

enum class CaptionPhraseGrouping(
    val maxWords: Int,
    val label: String,
    val badge: String,
) {
    FULL_CUE(0, "Full Line", "All Words"),
    PUNCH_3_WORDS(3, "3 Words", "Reels Punch"),
    PUNCH_2_WORDS(2, "2 Words", "CapCut Fast"),
    SINGLE_WORD(1, "1 Word", "Single Pop"),
}

enum class CapCutCaptionPreset(
    val title: String,
    val subtitle: String,
    val previewAccentArgb: Long,
) {
    VIRAL_KARAOKE_PILL("Viral Karaoke", "Word Pop + Pill • 3 Words", 0xFF34D399L),
    HORMOZI_GOLD("Hormozi Gold", "Bold Yellow Pop • 3 Words", 0xFFFFEA00L),
    MYANMAR_REELS_POP("Myanmar Viral", "Gold Active Pop • 2 Words", 0xFFF5C451L),
    CAPCUT_PURPLE_BOX("CapCut Purple", "Reels Pill Box • 2 Words", 0xFFA855F7L),
    TIKTOK_NEON("TikTok Neon", "Cyber Cyan Glow • 3 Words", 0xFF22D3EEL),
    VIRAL_REVEAL("Viral Reveal", "Word-by-Word Impact", 0xFFFB7185L),
    MYANMAR_CLASSIC("Myanmar Clean", "Classic Recap Subtitle", 0xFFFFFFFFL),
}

enum class WatermarkPosition(
    val label: String,
    val ndcX: Float,
    val ndcY: Float,
) {
    TOP_LEFT("Top-L", -0.90f, 0.88f),
    TOP_RIGHT("Top-R", 0.90f, 0.88f),
    BOTTOM_LEFT("Bot-L", -0.90f, -0.84f),
    BOTTOM_RIGHT("Bot-R", 0.90f, -0.84f),
}

data class WatermarkConfig(
    val enabled: Boolean = false,
    val text: String = "@MiniRecap",
    val logoUriString: String? = null,
    val position: WatermarkPosition = WatermarkPosition.TOP_RIGHT,
    val opacity: Float = 0.82f,
    val scale: Float = 1.0f,
)

data class TimelineClip(
    val id: String,
    val label: String,
    val sourceUri: Uri?,
    val sourceStartMs: Long,
    val sourceEndMs: Long,
    val speed: Float = 1.0f,
    val isFreezeFrame: Boolean = false,
    val freezeFrameImageUri: Uri? = null,
) {
    val rawDurationMs: Long
        get() = (sourceEndMs - sourceStartMs).coerceAtLeast(250L)

    val effectiveDurationMs: Long
        get() = if (isFreezeFrame) {
            rawDurationMs
        } else {
            (rawDurationMs / speed.coerceIn(0.25f, 4.0f)).roundToLong().coerceAtLeast(250L)
        }
}

data class TimelineClipRange(
    val clip: TimelineClip,
    val timelineStartMs: Long,
    val timelineEndMs: Long,
)

enum class SubtitleLanguageMode(val labelMm: String) {
    MYANMAR_ONLY("မြန်မာ"),
    ENGLISH_ONLY("ENG"),
    BILINGUAL_MM_ENG("MM + ENG"),
}

enum class AutoColorPaletteMode(val labelMm: String) {
    SINGLE_COLOR("တစ်ရောင်တည်း"),
    AUTO_RAINBOW_WORDS("Auto စာလုံး"),
    AUTO_RAINBOW_LINES("Auto စာကြောင်း"),
}

data class SubtitleStyleConfig(
    val enabled: Boolean = true,
    val font: BurmeseSubtitleFont = BurmeseSubtitleFont.NOTO_SANS_MYANMAR,
    val fontSizeSp: Float = 16f,
    val textColorArgb: Long = 0xFFFFFFFFL,
    val backgroundColorArgb: Long = 0xB8000000L,
    val backgroundCornerRadiusDp: Float = 10f,
    val horizontalPositionFraction: Float = 0.50f,
    val verticalPositionFraction: Float = 0.75f,
    val borderSizePx: Float = 2.4f,
    val borderColorArgb: Long = 0xFF000000L,
    val captionAnimation: CaptionAnimationStyle = CaptionAnimationStyle.STATIC,
    val highlightColorArgb: Long = 0xFFF5C451L,
    val phraseGrouping: CaptionPhraseGrouping = CaptionPhraseGrouping.FULL_CUE,
    val highlightScaleMultiplier: Float = 1.18f,
    val emphasizeUppercaseEnglish: Boolean = false,
    val languageMode: SubtitleLanguageMode = SubtitleLanguageMode.MYANMAR_ONLY,
    val autoColorMode: AutoColorPaletteMode = AutoColorPaletteMode.SINGLE_COLOR,
    val secondaryTextColorArgb: Long = 0xFFFDE68AL,
    val secondaryFontSizeScale: Float = 0.78f,
    val letterSpacingSp: Float = 0f,
    val lineGapDp: Float = 2f,
    val shadowEnabled: Boolean = true,
    val showBackgroundBox: Boolean = true,
    val boldText: Boolean = true,
    val secondaryLineOnTop: Boolean = false,
)

data class CropSpec(
    val presetLabel: String = "Original",
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f,
    val zoomScale: Float = 1.0f,
    val canvasBackgroundArgb: Long = 0xFF000000,
) {
    val widthFraction: Float
        get() = (right - left).coerceIn(0.2f, 1f)

    val heightFraction: Float
        get() = (bottom - top).coerceIn(0.2f, 1f)
}

data class PartBadgeOverlayConfig(
    val enabled: Boolean = false,
    val partNumber: Int = 1,
    val totalParts: Int = 1,
    val prefixLabel: String = "PART",
    val topRight: Boolean = false,
)

enum class SplitExportDurationPreset(
    val durationSec: Int,
    val label: String,
    val subtitle: String,
) {
    TIKTOK_60S(60, "60s", "TikTok / Shorts"),
    REELS_90S(90, "90s", "IG Reels"),
    SHORT_3M(180, "3m", "Long Shorts / TikTok"),
}

enum class ExportResolutionPreset(
    val longEdgePx: Int,
    val label: String,
    val detailMm: String,
) {
    HD_720P(
        longEdgePx = 1280,
        label = "720p HD",
        detailMm = "ဖိုင်အရွယ်သေးပြီး အမြန်ထွက်ပါမယ် (Social Upload အတွက် သင့်တော်ပါတယ်)",
    ),
    FULL_HD_1080P(
        longEdgePx = 1920,
        label = "1080p Full HD",
        detailMm = "ကြည်လင်ပြတ်သားတဲ့ စံအရည်အသွေး (YouTube · TikTok · Facebook အတွက် အကောင်းဆုံး)",
    ),
    QHD_1440P(
        longEdgePx = 2560,
        label = "2K (1440p)",
        detailMm = "ပိုမိုကြည်လင်သော အရည်အသွေးဖြစ်ပြီး Export ချိန် အနည်းငယ် ပိုကြာပါမယ်",
    ),
    UHD_4K(
        longEdgePx = 3840,
        label = "4K Ultra HD",
        detailMm = "အမြင့်ဆုံး ကြည်လင်မှုဖြစ်ပြီး ဖိုင်အရွယ်ကြီးကာ အချိန်ပိုကြာပါမယ်",
    ),
}

data class BatchExportedPartItem(
    val partNumber: Int,
    val totalParts: Int,
    val durationMs: Long,
    val filePath: String,
    val savedToGallery: Boolean = false,
)

data class TimelineEditorState(
    val isOpen: Boolean = false,
    val sourceTitle: String = "",
    val sourceWidthPx: Int = 1920,
    val sourceHeightPx: Int = 1080,
    val clips: List<TimelineClip> = emptyList(),
    val selectedClipId: String? = null,
    val playheadMs: Long = 0L,
    val isPlaying: Boolean = false,
    val activeToolPanel: TimelineToolPanel = TimelineToolPanel.CLIPS,
    val subtitleCues: List<SrtCue> = emptyList(),
    val subtitleStyle: SubtitleStyleConfig = SubtitleStyleConfig(),
    val canvasRatio: CanvasAspectRatio = CanvasAspectRatio.ORIGINAL,
    val safeZonePreset: SocialSafeZonePreset = SocialSafeZonePreset.OFF,
    val scaleMode: VideoScaleMode = VideoScaleMode.FIT,
    val backgroundStyle: CanvasBackgroundStyle = CanvasBackgroundStyle.BLUR_BACKGROUND,
    val cropSpec: CropSpec = CropSpec(),
    val watermarkConfig: WatermarkConfig = WatermarkConfig(),
    val partBadge: PartBadgeOverlayConfig = PartBadgeOverlayConfig(),
    val hardsubMask: HardsubMaskConfig = HardsubMaskConfig(),
    val bgmConfig: BgmMixerConfig = BgmMixerConfig(),
    val originalAudioEnvelope: OriginalAudioEnvelopeConfig = OriginalAudioEnvelopeConfig(),
    val copyrightShield: CopyrightShieldConfig = CopyrightShieldConfig(),
    val kenBurnsConfig: KenBurnsMotionConfig = KenBurnsMotionConfig(),
    val kenBurnsBeatPeaksMs: List<Long> = emptyList(),
    val isExporting: Boolean = false,
    val exportProgress: Float = 0f,
    val exportedFilePath: String? = null,
    val exportError: String? = null,
    val batchSplitDurationPreset: SplitExportDurationPreset = SplitExportDurationPreset.TIKTOK_60S,
    val batchIncludePartBadge: Boolean = true,
    val isBatchExporting: Boolean = false,
    val batchExportProgress: Float = 0f,
    val batchExportStatusLabel: String = "",
    val batchExportedParts: List<BatchExportedPartItem> = emptyList(),
    val isBatchSavingGallery: Boolean = false,
    val batchSaveCompletedCount: Int = 0,
    val disclaimerConfig: AutoDisclaimerConfig = AutoDisclaimerConfig(),
    val voiceOverWavPath: String? = null,
    val climaxRiserIntroMs: Long = 0L,
    val voiceOverIncludesClimaxIntro: Boolean = false,
    val saveState: DeviceSaveState = DeviceSaveState.Idle,
    val fastProxyEnabled: Boolean = true,
    val proxyVideoUri: android.net.Uri? = null,
    val isGeneratingProxy: Boolean = false,
    val proxyProgress: Float = 0f,
    val proxyStatusLabel: String = "",
    val showExportCompleteScreen: Boolean = false,
    val retentionBannerDismissed: Boolean = false,
    val keepOriginalFilesConfirmed: Boolean = false,
    val exportResolutionPreset: ExportResolutionPreset = ExportResolutionPreset.FULL_HD_1080P,
    val exportDurationAudit: com.example.data.ExportDurationAuditResult? = null,
    val lastExportUsedStrictSync: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isTranslatingSubtitles: Boolean = false,
) {
    val totalDurationMs: Long
        get() = clips.sumOf { it.effectiveDurationMs }
}
