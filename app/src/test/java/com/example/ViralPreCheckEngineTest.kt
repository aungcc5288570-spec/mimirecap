package com.example

import com.example.data.ViralPreCheckEngine
import com.example.model.CopyrightRiskLevel
import com.example.model.PreCheckPlatform
import com.example.model.PreCheckSeverity
import com.example.model.ViralPreCheckState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ViralPreCheckEngineTest {

    @Test
    fun piracyKeywordsAndMissingVoiceoverTriggerHighCopyrightRisk() {
        val riskyState = ViralPreCheckState(
            platform = PreCheckPlatform.YOUTUBE,
            draftTitle = "Spider Man Full Movie Free Download 1080p",
            openingHook = "Hello guys welcome back",
            descriptionOrScript = "Watch online telegram link free download",
            hashtags = "#FullMovie #FreeDownload",
            hasVoiceover = false,
            hasVisualShield = false,
            hasSubtitles = false,
            includeFairUseDisclaimer = false,
        )

        val report = ViralPreCheckEngine.analyzeLocally(riskyState)

        assertEquals(CopyrightRiskLevel.HIGH, report.riskLevel)
        assertTrue(report.copyrightSafetyScore < 50)
        assertTrue(report.copyrightFlags.any { it.severity == PreCheckSeverity.CRITICAL })
        assertTrue(report.suggestedTitles.isNotEmpty())
        report.suggestedTitles.forEach { suggestion ->
            assertFalse(suggestion.title.lowercase().contains("full movie"))
            assertFalse(suggestion.title.lowercase().contains("free download"))
        }
    }

    @Test
    fun strongBurmeseRecapTitleAndSafeguardsAchieveHighScoresAndLowRisk() {
        val strongState = ViralPreCheckState(
            platform = PreCheckPlatform.YOUTUBE,
            draftTitle = "ဘာကြောင့် သူတို့အားလုံး ဖုံးကွယ်ထားကြတာလဲ? | မထင်မှတ်ထားတဲ့ ဇာတ်လမ်းအကျဉ်း",
            openingHook = "ပထမ ၃ စက္ကန့်အတွင်းမှာတင် မထင်မှတ်ထားတဲ့ လျှို့ဝှက်ချက် ပေါ်သွားခဲ့ပါတယ်?",
            descriptionOrScript = "မြန်မာစကားပြော ဇာတ်လမ်းသုံးသပ်ချက် Recap",
            hashtags = "#MovieRecapMM #ဇာတ်လမ်းအကျဉ်း #MyanmarRecap",
            hasVoiceover = true,
            hasVisualShield = true,
            hasSubtitles = true,
            includeFairUseDisclaimer = true,
        )

        val report = ViralPreCheckEngine.analyzeLocally(strongState)

        assertEquals(CopyrightRiskLevel.LOW, report.riskLevel)
        assertTrue("Expected CTR >= 75, got ${report.ctrScore}", report.ctrScore >= 75)
        assertTrue("Expected Safety >= 85, got ${report.copyrightSafetyScore}", report.copyrightSafetyScore >= 85)
        assertTrue(report.safeDescriptionDraft.contains("Fair Use Disclaimer"))
        assertTrue(report.titleStrengths.isNotEmpty())
    }

    @Test
    fun parseAiResponseHandlesMarkdownFencedJsonAndEnforcesCriticalSafetyCeiling() {
        val riskyState = ViralPreCheckState(
            platform = PreCheckPlatform.TIKTOK_REELS,
            draftTitle = "Full Movie Free Download",
            openingHook = "Test",
            hasVoiceover = false,
            hasVisualShield = true,
        )

        val mockAiJson = """
            ```json
            {
              "ctrScore": 84,
              "copyrightSafetyScore": 96,
              "overallReadinessLabel": "Title ဆွဲဆောင်မှုရှိသော်လည်း Full Movie စကားလုံး ဖယ်ရှားပါ",
              "hookFeedback": "အစ ၃ စက္ကန့်ကို မေးခွန်းဖြင့် စတင်ပါ",
              "titleStrengths": ["တိုတောင်းပြီး ထိမိသည်"],
              "titleWarnings": ["Full Movie စကားလုံး ဖယ်ရှားသင့်သည်"],
              "copyrightFlags": [
                {"title": "Bot Trigger", "detail": "High risk tag", "severity": "WARNING", "fixHint": "Use Recap"}
              ],
              "suggestedTitles": [
                {"styleLabel": "Curiosity", "title": "မထင်မှတ်ဘဲ ပြောင်းလဲသွားတဲ့ ည | ဇာတ်လမ်းအကျဉ်း", "estimatedCtrScore": 92, "reason": "High curiosity"}
              ],
              "suggestedHooks": ["မထင်မှတ်ထားတဲ့ ညတစ်ညမှာ ဘာဖြစ်သွားလဲ?"],
              "recommendedHashtags": ["#MovieRecapMM", "MyanmarRecap"],
              "safeDescriptionDraft": "Safe description body"
            }
            ```
        """.trimIndent()

        val report = ViralPreCheckEngine.parseAiResponse(mockAiJson, riskyState)

        assertTrue(report.usedAiDeepAnalysis)
        assertEquals(84, report.ctrScore)
        // Safety must NOT be allowed to stay 96 when critical local triggers exist!
        assertTrue("Safety should be capped below 70, got ${report.copyrightSafetyScore}", report.copyrightSafetyScore <= 69)
        assertEquals(CopyrightRiskLevel.HIGH, report.riskLevel)
        assertEquals("မထင်မှတ်ဘဲ ပြောင်းလဲသွားတဲ့ ည | ဇာတ်လမ်းအကျဉ်း", report.suggestedTitles.first().title)
        assertTrue(report.recommendedHashtags.contains("#MyanmarRecap"))
    }

    @Test
    fun parseAiResponseFallsBackCleanlyOnMalformedText() {
        val state = ViralPreCheckState(
            platform = PreCheckPlatform.FACEBOOK_REELS,
            draftTitle = "လျှို့ဝှက်ဇာတ်လမ်း Recap — ဘာကြောင့်လဲ?",
            hasVoiceover = true,
            hasVisualShield = true,
        )

        val fallbackReport = ViralPreCheckEngine.parseAiResponse("Not valid JSON at all", state)
        val localReport = ViralPreCheckEngine.analyzeLocally(state)

        assertEquals(localReport.ctrScore, fallbackReport.ctrScore)
        assertEquals(localReport.copyrightSafetyScore, fallbackReport.copyrightSafetyScore)
        assertEquals(localReport.suggestedTitles.size, fallbackReport.suggestedTitles.size)
    }

    @Test
    fun overMaxTitleCharsProducesTruncationWarning() {
        val longTitle = "A".repeat(PreCheckPlatform.YOUTUBE.maxTitleChars + 15)
        val state = ViralPreCheckState(
            platform = PreCheckPlatform.YOUTUBE,
            draftTitle = longTitle,
            hasVoiceover = true,
            hasVisualShield = true,
        )

        val report = ViralPreCheckEngine.analyzeLocally(state)
        assertTrue(report.titleWarnings.any { it.contains("${PreCheckPlatform.YOUTUBE.maxTitleChars}") })
    }
}
