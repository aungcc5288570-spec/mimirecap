package com.example

import com.example.data.ThumbnailCoverEngine
import com.example.model.AutoSocialKit
import com.example.model.SocialPlatformPreset
import com.example.model.ThumbnailAspectRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThumbnailCoverEngineTest {

    @Test
    fun computeCoverDimensions_returnsExpectedExportResolutions() {
        assertEquals(1280 to 720, ThumbnailCoverEngine.computeCoverDimensions(ThumbnailAspectRatio.YOUTUBE_16_9))
        assertEquals(1080 to 1920, ThumbnailCoverEngine.computeCoverDimensions(ThumbnailAspectRatio.REELS_9_16))
        assertEquals(1080 to 1080, ThumbnailCoverEngine.computeCoverDimensions(ThumbnailAspectRatio.SQUARE_1_1))
        assertEquals(1080 to 1350, ThumbnailCoverEngine.computeCoverDimensions(ThumbnailAspectRatio.FEED_4_5))
    }

    @Test
    fun computeCenterCropRect_cropsLandscapeToPortraitWithoutDistortion() {
        val crop = ThumbnailCoverEngine.computeCenterCropRect(
            srcWidth = 1920,
            srcHeight = 1080,
            dstWidth = 1080,
            dstHeight = 1920,
        )
        assertEquals(0, crop.top)
        assertEquals(1080, crop.bottom)
        assertTrue("Expected centered horizontal crop, left=${crop.left}", crop.left > 0)
        assertEquals(1080f * 9f / 16f, crop.width.toFloat(), 2f)
    }

    @Test
    fun computeCenterCropRect_cropsPortraitToLandscapeWithoutDistortion() {
        val crop = ThumbnailCoverEngine.computeCenterCropRect(
            srcWidth = 1080,
            srcHeight = 1920,
            dstWidth = 1280,
            dstHeight = 720,
        )
        assertEquals(0, crop.left)
        assertEquals(1080, crop.right)
        assertTrue("Expected centered vertical crop, top=${crop.top}", crop.top > 0)
        assertEquals(1080f * 9f / 16f, crop.height.toFloat(), 2f)
    }

    @Test
    fun buildDefaultHeadlineSuggestions_prioritizesSocialKitAndFallback() {
        val kit = AutoSocialKit(
            platform = SocialPlatformPreset.YOUTUBE_LONG,
            titles = listOf("မထင်မှတ်ထားတဲ့ ဇာတ်သိမ်း"),
            openingHook = "Opening hook line",
            thumbnailTexts = listOf("SECRET ENDING", "SHOCKING TWIST"),
            captionPost = "Caption",
            hashtags = listOf("#MiniRecap"),
            isAiGenerated = false,
        )
        val suggestions = ThumbnailCoverEngine.buildDefaultHeadlineSuggestions(
            sourceTitle = "mystery_movie.mp4",
            kit = kit,
            paragraphs = listOf("ဇာတ်လမ်းအစမှာတော့ ထူးဆန်းတဲ့ စာအုပ်တစ်အုပ်ကို တွေ့လိုက်ရပါတယ်။ နောက်ဆက်တွဲ..."),
        )
        assertEquals("SECRET ENDING", suggestions.first())
        assertTrue(suggestions.contains("SHOCKING TWIST"))
        assertTrue(suggestions.contains("မထင်မှတ်ထားတဲ့ ဇာတ်သိမ်း"))
        assertTrue(suggestions.size <= 6)

        val emptyFallback = ThumbnailCoverEngine.buildDefaultHeadlineSuggestions(
            sourceTitle = "",
            kit = null,
            paragraphs = emptyList(),
        )
        assertTrue(emptyFallback.isNotEmpty())
    }

    @Test
    fun formatTimestampChip_and_sanitizeHeadline_behaveCorrectly() {
        assertEquals("00:00", ThumbnailCoverEngine.formatTimestampChip(0L))
        assertEquals("02:15", ThumbnailCoverEngine.formatTimestampChip(135_000L))
        assertEquals("1:01:05", ThumbnailCoverEngine.formatTimestampChip(3_665_000L))
        assertEquals("Hello World", ThumbnailCoverEngine.sanitizeHeadline("  Hello   \n  World  "))
        assertEquals(80, ThumbnailCoverEngine.sanitizeHeadline("A".repeat(120)).length)
    }
}
