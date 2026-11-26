package com.example

import com.example.data.AutoSocialKitGenerator
import com.example.data.SrtFormatter
import com.example.model.DashboardTool
import com.example.model.RecapResult
import com.example.model.RecapTargetLanguage
import com.example.model.SocialPlatformPreset
import com.example.model.SrtCue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoSocialKitGeneratorTest {

    @Test
    fun `parseAiSocialKitResponse parses fenced json with escaped quotes and normalizes hashtags`() {
        val raw = """
            Here is your kit:
            ```json
            {
              "titles": [
                "Title \"One\" Exposed",
                "Second Viral Title",
                "Third Title Hook"
              ],
              "openingHook": "ပထမ ၃ စက္ကန့်အတွင်း စိတ်ဝင်စားစရာ \"လျှို့ဝှက်ချက်\"!",
              "thumbnailTexts": ["SECRET EXPOSED", "FULL RECAP"],
              "captionPost": "Watch this breakdown now!\nLike & share for part 2.",
              "hashtags": ["MiniRecap", "#Movie_Summary!", "#Viral2026"]
            }
            ```
        """.trimIndent()

        val kit = AutoSocialKitGenerator.parseAiSocialKitResponse(
            rawResponse = raw,
            fallbackTitle = "Fallback Title",
            platform = SocialPlatformPreset.YOUTUBE_LONG,
            targetLanguage = RecapTargetLanguage.MYANMAR,
        )

        assertTrue(kit.isAiGenerated)
        assertEquals(SocialPlatformPreset.YOUTUBE_LONG, kit.platform)
        assertEquals(RecapTargetLanguage.MYANMAR, kit.targetLanguage)
        assertEquals(3, kit.titles.size)
        assertEquals("Title \"One\" Exposed", kit.titles[0])
        assertTrue(kit.openingHook.contains("\"လျှို့ဝှက်ချက်\""))
        assertEquals(listOf("SECRET EXPOSED", "FULL RECAP"), kit.thumbnailTexts)
        assertTrue(kit.captionPost.contains("Watch this breakdown now!"))
        assertTrue(kit.hashtags.contains("#MiniRecap"))
        assertTrue(kit.hashtags.contains("#Movie_Summary"))
        assertTrue(kit.hashtags.contains("#Viral2026"))
        assertTrue(kit.hashtags.all { it.startsWith("#") })
    }

    @Test
    fun `parseAiSocialKitResponse recovers gracefully from partial non-json prose`() {
        val prose = """
            Amazing twist inside this mystery story!
            Check out the hidden clue #MysteryRecap #BurmeseSummary
        """.trimIndent()

        val kit = AutoSocialKitGenerator.parseAiSocialKitResponse(
            rawResponse = prose,
            fallbackTitle = "Mystery Case",
            platform = SocialPlatformPreset.TIKTOK_REELS,
            targetLanguage = RecapTargetLanguage.MYANMAR,
        )

        assertTrue(kit.isAiGenerated)
        assertEquals(listOf("Mystery Case"), kit.titles)
        assertEquals("Amazing twist inside this mystery story!", kit.openingHook)
        assertTrue(kit.thumbnailTexts.isNotEmpty())
        assertTrue(kit.hashtags.contains("#MysteryRecap"))
        assertTrue(kit.hashtags.contains("#BurmeseSummary"))
    }

    @Test
    fun `buildDemoKit builds localized presets marked non-AI and formats full share text`() {
        val sampleCues = listOf(SrtCue(1, 0L, 4_000L, "ပထမအပိုဒ် ဇာတ်လမ်းမိတ်ဆက်။"))
        val myanmarResult = RecapResult(
            sourceTitle = "Ocean Mystery",
            durationMs = 180_000L,
            paragraphs = listOf("ပထမအပိုဒ် ဇာတ်လမ်းမိတ်ဆက်။"),
            srtCues = sampleCues,
            srtContent = SrtFormatter.renderSrt(sampleCues),
            isDemoOutput = true,
            toolUsed = DashboardTool.RECAP,
            targetLanguage = RecapTargetLanguage.MYANMAR,
        )

        val tiktokMmKit = AutoSocialKitGenerator.buildDemoKit(
            result = myanmarResult,
            platform = SocialPlatformPreset.TIKTOK_REELS,
        )

        assertFalse(tiktokMmKit.isAiGenerated)
        assertEquals(3, tiktokMmKit.titles.size)
        assertTrue(tiktokMmKit.titles.first().contains("Ocean Mystery"))
        assertTrue(tiktokMmKit.hashtags.contains("#TikTokRecap"))
        assertTrue(tiktokMmKit.hashtags.contains("#MyanmarRecap"))

        val shareText = tiktokMmKit.formatAllAsShareText()
        assertTrue(shareText.contains("Titles:"))
        assertTrue(shareText.contains("3s Hook:"))
        assertTrue(shareText.contains("Thumbnail Text:"))
        assertTrue(shareText.contains("Post Caption:"))
        assertTrue(shareText.contains("#MiniRecap"))

        val englishResult = myanmarResult.copy(
            paragraphs = listOf("An unexpected twist changes everything."),
            targetLanguage = RecapTargetLanguage.ENGLISH,
        )
        val fbEnKit = AutoSocialKitGenerator.buildDemoKit(
            result = englishResult,
            platform = SocialPlatformPreset.FACEBOOK_RECAP,
        )

        assertFalse(fbEnKit.isAiGenerated)
        assertTrue(fbEnKit.titles.first().contains("Complete Story Recap"))
        assertTrue(fbEnKit.hashtags.contains("#FacebookReels"))
        assertTrue(fbEnKit.hashtags.contains("#StoryExplained"))
    }
}
