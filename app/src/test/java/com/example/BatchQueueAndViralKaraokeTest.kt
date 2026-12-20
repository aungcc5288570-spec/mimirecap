package com.example

import com.example.data.AnimatedCaptionEngine
import com.example.data.DeviceResourceGuard
import com.example.data.DeviceThermalTier
import com.example.data.OvernightAutoPilotEngine
import com.example.model.AudioVideoSyncConfig
import com.example.model.AutoSocialKit
import com.example.model.BatchAutoQueueState
import com.example.model.BatchQueueConfig
import com.example.model.BatchQueueItem
import com.example.model.BatchQueueItemStatus
import com.example.model.BatchQueueSourceKind
import com.example.model.CapCutCaptionPreset
import com.example.model.CaptionAnimationStyle
import com.example.model.CaptionPhraseGrouping
import com.example.model.RecapTargetLanguage
import com.example.model.SocialPlatformPreset
import com.example.model.SrtCue
import com.example.model.SubtitleStyleConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.io.path.createTempDirectory

class BatchQueueAndViralKaraokeTest {

    @Test
    fun `KARAOKE_POP_PILL emits bounce overshoot and supports Burmese plus English rolling chunks`() {
        val cue = SrtCue(
            index = 1,
            startMs = 0L,
            endMs = 4_000L,
            text = "ဒီအခန်းမှာ Watch This Now!",
        )

        val peakFrame = AnimatedCaptionEngine.computeCueFrame(
            cue = cue,
            timeMs = 180L,
            style = CaptionAnimationStyle.KARAOKE_POP_PILL,
            phraseGrouping = CaptionPhraseGrouping.PUNCH_3_WORDS,
            highlightScaleMultiplier = 1.20f,
        )

        assertTrue("Expected non-empty visibleWords", peakFrame.visibleWords.isNotEmpty())
        assertTrue("Expected activeWordIndex >= 0", peakFrame.activeWordIndex >= 0)
        assertTrue(
            "Expected KARAOKE_POP_PILL bounceScale > 1.0f on word entry, got ${peakFrame.bounceScale}",
            peakFrame.bounceScale > 1.0f,
        )

        val karaokeKey = AnimatedCaptionEngine.computeExportCacheKey(
            cueIndex = 1,
            frame = peakFrame,
            style = CaptionAnimationStyle.KARAOKE_POP_PILL,
            phraseGrouping = CaptionPhraseGrouping.PUNCH_3_WORDS,
            uppercaseEnglish = true,
        )
        val staticKey = AnimatedCaptionEngine.computeExportCacheKey(
            cueIndex = 1,
            frame = peakFrame,
            style = CaptionAnimationStyle.STATIC,
            phraseGrouping = CaptionPhraseGrouping.PUNCH_3_WORDS,
            uppercaseEnglish = true,
        )
        assertNotEquals(karaokeKey, staticKey)
    }

    @Test
    fun `applyCapCutPreset configures VIRAL_KARAOKE_PILL and MYANMAR_REELS_POP`() {
        val base = SubtitleStyleConfig()

        val viralKaraoke = AnimatedCaptionEngine.applyCapCutPreset(base, CapCutCaptionPreset.VIRAL_KARAOKE_PILL)
        assertTrue(viralKaraoke.enabled)
        assertEquals(CaptionAnimationStyle.KARAOKE_POP_PILL, viralKaraoke.captionAnimation)
        assertEquals(0xFF34D399L, viralKaraoke.highlightColorArgb)
        assertEquals(CaptionPhraseGrouping.PUNCH_3_WORDS, viralKaraoke.phraseGrouping)
        assertTrue(viralKaraoke.emphasizeUppercaseEnglish)

        val myanmarReels = AnimatedCaptionEngine.applyCapCutPreset(base, CapCutCaptionPreset.MYANMAR_REELS_POP)
        assertTrue(myanmarReels.enabled)
        assertEquals(CaptionAnimationStyle.KARAOKE_POP_PILL, myanmarReels.captionAnimation)
        assertEquals(0xFFF5C451L, myanmarReels.highlightColorArgb)
        assertEquals(CaptionPhraseGrouping.PUNCH_2_WORDS, myanmarReels.phraseGrouping)
        assertFalse(myanmarReels.emphasizeUppercaseEnglish)
    }

    @Test
    fun `AudioVideoSyncConfig defaults burnKaraokeSubtitlesInMp4 to false and allows enabling`() {
        val defaultConfig = AudioVideoSyncConfig()
        assertFalse(defaultConfig.burnKaraokeSubtitlesInMp4)

        val enabledConfig = defaultConfig.copy(burnKaraokeSubtitlesInMp4 = true)
        assertTrue(enabledConfig.burnKaraokeSubtitlesInMp4)
    }

    @Test
    fun `BatchAutoQueueState computes item counts and finished state accurately`() {
        val pendingItem = BatchQueueItem(
            id = "ep1",
            title = "Episode 1",
            sourceKind = BatchQueueSourceKind.LOCAL_VIDEO,
            status = BatchQueueItemStatus.PENDING,
        )
        val processingItem = BatchQueueItem(
            id = "ep2",
            title = "Episode 2",
            sourceKind = BatchQueueSourceKind.VIDEO_URL,
            videoUrl = "https://example.com/ep2",
            status = BatchQueueItemStatus.PROCESSING,
            progress = 0.45f,
        )
        val completedItem = BatchQueueItem(
            id = "ep3",
            title = "Episode 3",
            sourceKind = BatchQueueSourceKind.LOCAL_VIDEO,
            status = BatchQueueItemStatus.COMPLETED,
            progress = 1.0f,
            exportedMp4Path = "/tmp/ep3.mp4",
        )
        val failedItem = BatchQueueItem(
            id = "ep4",
            title = "Episode 4",
            sourceKind = BatchQueueSourceKind.VIDEO_URL,
            status = BatchQueueItemStatus.FAILED,
            errorMessage = "Network error",
        )
        val cancelledItem = BatchQueueItem(
            id = "ep5",
            title = "Episode 5",
            sourceKind = BatchQueueSourceKind.LOCAL_VIDEO,
            status = BatchQueueItemStatus.CANCELLED,
        )

        assertFalse(pendingItem.isFinished)
        assertFalse(processingItem.isFinished)
        assertTrue(completedItem.isFinished)
        assertTrue(failedItem.isFinished)
        assertFalse(cancelledItem.isFinished)

        val state = BatchAutoQueueState(
            items = listOf(pendingItem, processingItem, completedItem, failedItem, cancelledItem),
            config = BatchQueueConfig(),
        )
        assertEquals(5, state.totalCount)
        assertEquals(1, state.pendingCount)
        assertEquals(1, state.completedCount)
        assertEquals(1, state.failedCount)
        assertTrue(state.config.burnKaraokeSubtitles)
        assertEquals(CapCutCaptionPreset.VIRAL_KARAOKE_PILL, state.config.karaokePreset)
        assertTrue(state.config.thermalSafeInterJobCooldown)
        assertTrue(state.config.autoExportThumbnailCover)
        assertTrue(state.config.autoGenerateSocialKit)
    }

    @Test
    fun `OvernightAutoPilotEngine persists queue and resets crashed PROCESSING items to PENDING`() {
        val tempDir = createTempDirectory("overnight_queue_test").toFile()
        try {
            val items = listOf(
                BatchQueueItem(
                    id = "m1",
                    title = "Movie One.mp4",
                    sourceKind = BatchQueueSourceKind.VIDEO_URL,
                    videoUrl = "https://example.com/movie1.mp4",
                    status = BatchQueueItemStatus.PROCESSING,
                    progress = 0.62f,
                    stageLabel = "Rendering MP4...",
                ),
                BatchQueueItem(
                    id = "m2",
                    title = "Movie Two.mp4",
                    sourceKind = BatchQueueSourceKind.VIDEO_URL,
                    videoUrl = "https://example.com/movie2.mp4",
                    status = BatchQueueItemStatus.COMPLETED,
                    progress = 1f,
                    socialKitCopyText = "🎬 Movie Two",
                    splitPartCount = 3,
                ),
            )
            val cfg = BatchQueueConfig(
                thermalSafeInterJobCooldown = true,
                autoExportThumbnailCover = true,
                autoGenerateSocialKit = true,
                autoSplitPartsEnabled = true,
                splitPartDurationSec = 90,
            )

            OvernightAutoPilotEngine.saveQueueState(tempDir, items, cfg)
            val loaded = OvernightAutoPilotEngine.loadQueueState(tempDir, pendingResetLabel = "Ready to Resume")

            assertNotNull(loaded)
            assertEquals(2, loaded?.items?.size)
            val resumed = loaded!!.items[0]
            assertEquals(BatchQueueItemStatus.PENDING, resumed.status)
            assertEquals(0f, resumed.progress, 0.001f)
            assertEquals("Ready to Resume", resumed.stageLabel)

            val done = loaded.items[1]
            assertEquals(BatchQueueItemStatus.COMPLETED, done.status)
            assertEquals("🎬 Movie Two", done.socialKitCopyText)
            assertEquals(3, done.splitPartCount)
            assertTrue(loaded.config.autoSplitPartsEnabled)
            assertEquals(90, loaded.config.splitPartDurationSec)
            assertTrue(loaded.config.zeroQuotaOfflineMode)
            assertTrue(loaded.config.autoRetryTransientOnce)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `OvernightAutoPilotEngine persists attached SRT and builds offline RecapResult with zero API calls`() {
        val tempDir = createTempDirectory("zero_quota_srt_test").toFile()
        val srt = """
            1
            00:00:00,000 --> 00:00:03,000
            ပထမဆုံး မြန်မာစာကြောင်း

            2
            00:00:03,100 --> 00:00:06,500
            ဒုတိယ ဇာတ်လမ်းအကျဉ်း
        """.trimIndent()
        try {
            val item = BatchQueueItem(
                id = "offline-1",
                title = "Drama Ep 1.mp4",
                sourceKind = BatchQueueSourceKind.LOCAL_VIDEO,
                durationMs = 6_500L,
                attachedSrtContent = srt,
            )
            val cfg = BatchQueueConfig(
                zeroQuotaOfflineMode = true,
                autoRetryTransientOnce = false,
            )
            OvernightAutoPilotEngine.saveQueueState(tempDir, listOf(item), cfg)
            val loaded = OvernightAutoPilotEngine.loadQueueState(tempDir)
            assertNotNull(loaded)
            assertTrue(loaded!!.config.zeroQuotaOfflineMode)
            assertEquals(false, loaded.config.autoRetryTransientOnce)
            assertTrue(loaded.items.single().hasAttachedScript)

            val recap = OvernightAutoPilotEngine.buildRecapFromAttachedSrt(
                title = item.title,
                durationMs = item.durationMs,
                srtContent = loaded.items.single().attachedSrtContent!!,
                language = com.example.model.RecapTargetLanguage.MYANMAR,
                toolMode = com.example.model.DashboardTool.RECAP,
            )
            assertNotNull(recap)
            assertEquals(2, recap!!.srtCues.size)
            assertEquals("ပထမဆုံး မြန်မာစာကြောင်း", recap.paragraphs.first())
            assertEquals(6_500L, recap.durationMs)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun `OvernightAutoPilotEngine parses multi-line URLs and computes thermal cooldowns accurately`() {
        val parsed = OvernightAutoPilotEngine.parseMultiUrlInput(
            rawText = """
                https://cdn.example.com/ep1.mp4
                not_a_valid_url
                https://cdn.example.com/ep2.mp4
                https://cdn.example.com/ep1.mp4
                http://192.168.1.50/ep3.mp4
            """.trimIndent(),
            existingUrls = setOf("http://192.168.1.50/ep3.mp4"),
        )
        assertEquals(2, parsed.size)
        assertEquals("https://cdn.example.com/ep1.mp4", parsed[0].videoUrl)
        assertEquals("https://cdn.example.com/ep2.mp4", parsed[1].videoUrl)

        val coolProfile = DeviceResourceGuard.computeProfileFromMetrics(
            totalTimelineDurationMs = 120_000L,
            availableRamMb = 2_400L,
            isLowMemory = false,
            thermalTier = DeviceThermalTier.COOL,
        )
        val warmProfile = DeviceResourceGuard.computeProfileFromMetrics(
            totalTimelineDurationMs = 120_000L,
            availableRamMb = 1_500L,
            isLowMemory = false,
            thermalTier = DeviceThermalTier.WARM,
        )
        val hotProfile = DeviceResourceGuard.computeProfileFromMetrics(
            totalTimelineDurationMs = 120_000L,
            availableRamMb = 500L,
            isLowMemory = true,
            thermalTier = DeviceThermalTier.THROTTLING,
        )

        assertEquals(0, OvernightAutoPilotEngine.computeInterJobCooldownSeconds(coolProfile))
        assertEquals(9, OvernightAutoPilotEngine.computeInterJobCooldownSeconds(warmProfile))
        assertEquals(16, OvernightAutoPilotEngine.computeInterJobCooldownSeconds(hotProfile))

        val bundle = OvernightAutoPilotEngine.formatSocialKitClipboardBundle(
            sourceTitle = "Action Ep 1",
            kit = AutoSocialKit(
                titles = listOf("မထင်မှတ်ထားတဲ့ ဇာတ်သိမ်း 🔥"),
                openingHook = "၃ စက္ကန့်အတွင်း ရင်ခုန်သွားမယ်!",
                thumbnailTexts = listOf("SECRET"),
                captionPost = "Full Burmese Recap",
                hashtags = listOf("#MiniRecap", "#MovieRecapMM"),
                platform = SocialPlatformPreset.TIKTOK_REELS,
                targetLanguage = RecapTargetLanguage.MYANMAR,
                isAiGenerated = false,
            ),
        )
        assertTrue(bundle.contains("မထင်မှတ်ထားတဲ့ ဇာတ်သိမ်း"))
        assertTrue(bundle.contains("#MiniRecap"))
    }
}
