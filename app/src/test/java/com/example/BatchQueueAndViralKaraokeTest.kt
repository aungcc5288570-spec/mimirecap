package com.example

import com.example.data.AnimatedCaptionEngine
import com.example.model.AudioVideoSyncConfig
import com.example.model.BatchAutoQueueState
import com.example.model.BatchQueueConfig
import com.example.model.BatchQueueItem
import com.example.model.BatchQueueItemStatus
import com.example.model.BatchQueueSourceKind
import com.example.model.CapCutCaptionPreset
import com.example.model.CaptionAnimationStyle
import com.example.model.CaptionPhraseGrouping
import com.example.model.SrtCue
import com.example.model.SubtitleStyleConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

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
    }
}
