package com.example

import com.example.data.SmartFairUseEngine
import com.example.model.AudioVideoSyncConfig
import com.example.model.AutoDisclaimerConfig
import com.example.model.CopyrightShieldConfig
import com.example.model.FairUseCheckStatus
import com.example.model.FairUsePlatformTarget
import com.example.model.RecapResult
import com.example.model.SmartFairUseConfig
import com.example.model.TimelineClip
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartFairUseEngineTest {

    private val sampleRecap = RecapResult(
        sourceTitle = "Action Movie 2026",
        durationMs = 120_000L,
        paragraphs = listOf(
            "ဒီဇာတ်ကားအဖွင့်ပိုင်းမှာတော့ အဓိကဇာတ်ကောင်ဟာ မြို့ထဲက လျှို့ဝှက်စုံစမ်းမှုတစ်ခုကို စတင်လိုက်တာကို တွေ့ရပါတယ်။",
            "အလယ်ပိုင်းမှာတော့ ရန်သူအဖွဲ့နဲ့ ထိပ်တိုက်တွေ့ပြီး ဇာတ်လမ်းအလှည့်အပြောင်းကြီး ဖြစ်ပေါ်လာပုံကို ဝေဖန်သုံးသပ်ထားပါတယ်။",
            "နောက်ဆုံးအခန်းမှာတော့ မထင်မှတ်ထားတဲ့ လျှို့ဝှက်ချက်ပေါ်ထွက်လာပြီး ကြည့်ရှုသူတွေအတွက် သင်ခန်းစာယူစရာတွေ ကျန်ခဲ့ပါတယ်။",
        ),
        srtCues = emptyList(),
        srtContent = "",
        isDemoOutput = false,
    )

    @Test
    fun `unoptimized setup gets low fair use score with actionable warnings`() {
        val report = SmartFairUseEngine.evaluateReport(
            config = SmartFairUseConfig(
                platform = FairUsePlatformTarget.TIKTOK,
                autoSliceShortClips = false,
            ),
            recapResult = null,
            disclaimerConfig = AutoDisclaimerConfig(enabled = false, text = ""),
            syncConfig = AudioVideoSyncConfig(duckOriginalAudio = false),
            shieldConfig = CopyrightShieldConfig(enabled = false),
            timelineClips = listOf(
                TimelineClip("c1", "Uncut 25s", null, 0L, 25_000L),
            ),
        )

        assertTrue("Expected low score < 40 when unoptimized", report.overallScore < 40)
        assertTrue(report.canAutoFix)
        assertEquals(4, report.recommendedMaxClipSeconds)
        assertTrue(report.criteria.any { it.status == FairUseCheckStatus.RISK })
    }

    @Test
    fun `one-tap auto-fix optimizes shield clips audio and disclaimer to safe fair use tier`() {
        val config = SmartFairUseConfig(
            platform = FairUsePlatformTarget.FACEBOOK_REELS,
            originalWorkTitle = "Shadow Detective",
            originalCreatorOrStudio = "Neon Pictures",
            autoSliceShortClips = true,
            lowerRawMovieAudio = true,
        )
        val rawClips = listOf(
            TimelineClip("c1", "Long Part 1", null, 0L, 18_000L),
        )

        val plan = SmartFairUseEngine.buildAutoFixPlan(
            config = config,
            currentShield = CopyrightShieldConfig(enabled = false),
            currentSyncConfig = AudioVideoSyncConfig(duckOriginalAudio = false, originalAudioGain = 1.0f),
            currentClips = rawClips,
            recapResult = sampleRecap,
        )

        assertTrue(plan.disclaimerConfig.enabled)
        assertTrue(plan.disclaimerConfig.text.contains("Shadow Detective"))
        assertTrue(plan.disclaimerConfig.text.contains("Neon Pictures"))
        assertTrue(plan.shieldConfig.enabled)
        assertTrue(plan.shieldConfig.autoSliceEnabled)
        assertTrue(plan.shieldConfig.sliceIntervalSec <= FairUsePlatformTarget.FACEBOOK_REELS.maxSafeClipSeconds)
        assertTrue(plan.syncConfig.duckOriginalAudio)
        assertTrue(plan.syncConfig.duckedOriginalGain <= 0.15f)
        assertTrue("Expected sliced clips count >= 3 for 18s clip at 5s interval", plan.slicedClips.size >= 3)
        assertTrue(plan.slicedClips.all { it.rawDurationMs <= 5_600L })

        val optimizedReport = SmartFairUseEngine.evaluateReport(
            config = config,
            recapResult = sampleRecap,
            disclaimerConfig = plan.disclaimerConfig,
            syncConfig = plan.syncConfig,
            shieldConfig = plan.shieldConfig,
            timelineClips = plan.slicedClips,
        )

        assertTrue("Expected safe score >= 90 after auto-fix, got ${optimizedReport.overallScore}", optimizedReport.overallScore >= 90)
        assertFalse(optimizedReport.canAutoFix)
        assertEquals("Safe Fair Use", optimizedReport.riskTierBadge)
        assertTrue(optimizedReport.descriptionCreditBlock.contains("17 U.S.C."))
        assertTrue(optimizedReport.descriptionCreditBlock.contains("Neon Pictures"))
        assertTrue(optimizedReport.disputeAppealStatement.contains("Shadow Detective"))
    }

    @Test
    fun `youtube auto-fix selects youtube safe preset with blood filter and 5s slicing`() {
        val config = SmartFairUseConfig(
            platform = FairUsePlatformTarget.YOUTUBE,
            originalWorkTitle = "Night Runner",
            originalCreatorOrStudio = "Alpha Studio",
            autoSliceShortClips = true,
            lowerRawMovieAudio = true,
        )
        val plan = SmartFairUseEngine.buildAutoFixPlan(
            config = config,
            currentShield = CopyrightShieldConfig(enabled = false),
            currentSyncConfig = AudioVideoSyncConfig(duckOriginalAudio = false, originalAudioGain = 1.0f),
            currentClips = listOf(TimelineClip("c1", "Full Scene", null, 0L, 16_000L)),
            recapResult = sampleRecap,
        )

        assertEquals(com.example.model.CopyrightShieldPreset.YOUTUBE_SAFE, plan.shieldConfig.preset)
        assertTrue(plan.shieldConfig.enabled)
        assertTrue(plan.shieldConfig.bloodFilterEnabled)
        assertTrue(plan.shieldConfig.cinemaParallaxEnabled)
        assertEquals(5, plan.shieldConfig.sliceIntervalSec)
        assertTrue(plan.syncConfig.duckOriginalAudio)
        assertTrue(plan.syncConfig.antiFingerprintEqEnabled)
        assertTrue(plan.slicedClips.size >= 3)
    }

    @Test
    fun `youtube upload package generates valid chapters starting at 00_00 with fair use credit`() {
        val recapWithCues = sampleRecap.copy(
            durationMs = 200_000L,
            srtCues = listOf(
                com.example.model.SrtCue(1, 0L, 12_000L, "အဖွင့်ပိုင်း မြို့ထဲက လျှို့ဝှက်အမှု"),
                com.example.model.SrtCue(2, 42_000L, 58_000L, "အဓိကဇာတ်ကောင် ရန်သူနဲ့တွေ့ဆုံ"),
                com.example.model.SrtCue(3, 95_000L, 115_000L, "သစ္စာဖောက်မှု ပေါ်ပေါက်လာခြင်း"),
                com.example.model.SrtCue(4, 140_000L, 165_000L, "အလှည့်အပြောင်းကြီးနှင့် တိုက်ပွဲ"),
                com.example.model.SrtCue(5, 178_000L, 198_000L, "နောက်ဆုံးအဆုံးသတ်နှင့် သင်ခန်းစာ"),
            ),
        )
        val pkg = SmartFairUseEngine.buildYouTubeUploadPackage(
            workTitle = "Shadow Detective",
            creator = "Neon Pictures",
            recapResult = recapWithCues,
        )
        assertTrue(pkg.contains("00:00"))
        assertTrue(pkg.contains("00:42"))
        assertTrue(pkg.contains("17 U.S.C."))
        assertTrue(pkg.contains("Neon Pictures"))
        assertTrue(pkg.contains("#MovieRecap"))
        val chapterLines = SmartFairUseEngine.buildYouTubeChaptersBlock(recapWithCues).lines()
        assertTrue("Expected at least 3 YouTube chapters", chapterLines.size >= 3)
        assertTrue(chapterLines.first().startsWith("00:00 "))
    }
}
