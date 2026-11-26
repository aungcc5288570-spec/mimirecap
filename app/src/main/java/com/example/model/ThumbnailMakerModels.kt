package com.example.model

import android.graphics.Bitmap
import android.net.Uri

enum class ThumbnailAspectRatio(
    val label: String,
    val ratio: Float,
    val exportWidth: Int,
    val exportHeight: Int,
    val description: String,
) {
    YOUTUBE_16_9("16:9", 16f / 9f, 1280, 720, "YouTube"),
    REELS_9_16("9:16", 9f / 16f, 1080, 1920, "Shorts / TikTok"),
    SQUARE_1_1("1:1", 1f, 1080, 1080, "Square"),
    FEED_4_5("4:5", 4f / 5f, 1080, 1350, "FB / IG Post"),
}

enum class ThumbnailTemplateStyle(
    val label: String,
    val badge: String,
) {
    CINEMA_BOTTOM("Cinema", "Bottom Vignette"),
    SPLIT_POSTER("Poster", "Title Plate"),
    REELS_CENTER_POP("Center Pop", "Reels Box"),
    MINIMAL_CORNER("Minimal", "Clean Corner"),
}

enum class ThumbnailBackgroundSource {
    VIDEO_FRAME,
    CUSTOM_IMAGE,
    STUDIO_GRADIENT,
}

data class ThumbnailMakerState(
    val isOpen: Boolean = false,
    val aspectRatio: ThumbnailAspectRatio = ThumbnailAspectRatio.YOUTUBE_16_9,
    val templateStyle: ThumbnailTemplateStyle = ThumbnailTemplateStyle.CINEMA_BOTTOM,
    val backgroundSource: ThumbnailBackgroundSource = ThumbnailBackgroundSource.STUDIO_GRADIENT,
    val sourceVideoUri: Uri? = null,
    val videoDurationMs: Long = 0L,
    val frameTimestampMs: Long = 0L,
    val customImageUriString: String? = null,
    val capturedFrameBitmap: Bitmap? = null,
    val isCapturingFrame: Boolean = false,
    val headlineText: String = "",
    val badgeText: String = "MINI RECAP",
    val channelTag: String = "@MiniRecap",
    val showChannelLogo: Boolean = true,
    val logoUriString: String? = null,
    val font: BurmeseSubtitleFont = BurmeseSubtitleFont.NOTO_SANS_MYANMAR,
    val headlineColorArgb: Long = 0xFFF5C451L,
    val textScale: Float = 1.0f,
    val vignetteStrength: Float = 0.62f,
    val aiSuggestions: List<String> = emptyList(),
    val isGeneratingSuggestions: Boolean = false,
    val saveState: DeviceSaveState = DeviceSaveState.Idle,
)
