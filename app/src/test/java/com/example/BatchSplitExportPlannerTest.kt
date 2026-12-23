package com.example

import com.example.data.BatchSplitExportPlanner
import com.example.data.VideoPartSplitterEngine
import com.example.model.AutoDisclaimerConfig
import com.example.model.BgmMixerConfig
import com.example.model.CopyrightShieldConfig
import com.example.model.HardsubMaskConfig
import com.example.model.SplitExportDurationPreset
import com.example.model.SrtCue
import com.example.model.TimelineClip
import com.example.model.TimelineEditorState
import com.example.model.WatermarkConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatchSplitExportPlannerTest {

    @Test
    fun buildPartsByDurationMs_handlesTikTok60sReels90sAndShorts3m() {
        val fiveMinutesMs = 300_000L

        val parts60s = VideoPartSplitterEngine.buildPartsByDurationMs(fiveMinutesMs, 60_000L)
        assertEquals(5, parts60s.size)
        assertEquals(0L, parts60s.first().startMs)
        assertEquals(60_000L, parts60s.first().endMs)
        assertEquals(240_000L, parts60s.last().startMs)
        assertEquals(fiveMinutesMs, parts60s.last().endMs)

        val parts90s = VideoPartSplitterEngine.buildPartsByDurationMs(fiveMinutesMs, 90_000L)
        assertEquals(4, parts90s.size) // 90s, 90s, 90s, 30s tail
        assertEquals(30_000L, parts90s.last().durationMs)

        val parts3m = VideoPartSplitterEngine.buildPartsByDurationMs(fiveMinutesMs, 180_000L)
        assertEquals(2, parts3m.size) // 180s + 120s
        assertEquals(180_000L, parts3m[0].durationMs)
        assertEquals(120_000L, parts3m[1].durationMs)
    }

    @Test
    fun estimatePartCount_computesExactCountsAndBounds() {
        assertEquals(0, BatchSplitExportPlanner.estimatePartCount(0L, 60))
        assertEquals(1, BatchSplitExportPlanner.estimatePartCount(45_000L, SplitExportDurationPreset.TIKTOK_60S.durationSec))
        assertEquals(2, BatchSplitExportPlanner.estimatePartCount(120_000L, SplitExportDurationPreset.TIKTOK_60S.durationSec))
        assertEquals(3, BatchSplitExportPlanner.estimatePartCount(121_000L, SplitExportDurationPreset.TIKTOK_60S.durationSec))
        assertEquals(2, BatchSplitExportPlanner.estimatePartCount(180_000L, SplitExportDurationPreset.REELS_90S.durationSec))
        assertEquals(2, BatchSplitExportPlanner.estimatePartCount(240_000L, SplitExportDurationPreset.SHORT_3M.durationSec))
    }

    @Test
    fun planTimelineSplitParts_slicesMultiClipWithSpeedRebasesCuesAndSetsPartBadges() {
        // Clip 1: 100s source @ 2.0x = 50s timeline [0..50s]
        // Clip 2: 100s source @ 1.0x = 100s timeline [50s..150s]
        // Total timeline = 150s -> split by 60s => 3 parts: [0..60s], [60..120s], [120..150s]
        val state = TimelineEditorState(
            sourceTitle = "Movie Highlights",
            clips = listOf(
                TimelineClip(
                    id = "c1",
                    label = "Intro Fast",
                    sourceUri = null,
                    sourceStartMs = 0L,
                    sourceEndMs = 100_000L,
                    speed = 2.0f,
                ),
                TimelineClip(
                    id = "c2",
                    label = "Main Action",
                    sourceUri = null,
                    sourceStartMs = 120_000L,
                    sourceEndMs = 220_000L,
                    speed = 1.0f,
                ),
            ),
            subtitleCues = listOf(
                SrtCue(index = 1, startMs = 5_000L, endMs = 12_000L, text = "First line"),
                SrtCue(index = 2, startMs = 65_000L, endMs = 74_000L, text = "Second part line"),
                SrtCue(index = 3, startMs = 128_000L, endMs = 140_000L, text = "Finale line"),
            ),
        )

        val planned = BatchSplitExportPlanner.planTimelineSplitParts(
            state = state,
            partDurationMs = 60_000L,
            includePartBadge = true,
            requireSourceUri = false,
        )

        assertEquals(3, planned.size)

        // Part 1: 50s from c1 + 10s from c2 = 60s
        val p1 = planned[0]
        assertEquals(1, p1.partNumber)
        assertEquals(3, p1.totalParts)
        assertEquals(60_000L, p1.durationMs)
        assertEquals(2, p1.editorState.clips.size)
        assertEquals(0L, p1.editorState.clips[0].sourceStartMs)
        assertEquals(100_000L, p1.editorState.clips[0].sourceEndMs)
        assertEquals(120_000L, p1.editorState.clips[1].sourceStartMs)
        assertEquals(130_000L, p1.editorState.clips[1].sourceEndMs)
        assertTrue(p1.editorState.partBadge.enabled)
        assertEquals(1, p1.editorState.partBadge.partNumber)
        assertEquals(3, p1.editorState.partBadge.totalParts)
        assertEquals(1, p1.editorState.subtitleCues.size)
        assertEquals(5_000L, p1.editorState.subtitleCues[0].startMs)
        assertEquals(12_000L, p1.editorState.subtitleCues[0].endMs)

        // Part 2: [60s..120s] timeline -> offsets 10s..70s into c2 => source 130_000..190_000
        val p2 = planned[1]
        assertEquals(2, p2.partNumber)
        assertEquals(60_000L, p2.durationMs)
        assertEquals(1, p2.editorState.clips.size)
        assertEquals(130_000L, p2.editorState.clips[0].sourceStartMs)
        assertEquals(190_000L, p2.editorState.clips[0].sourceEndMs)
        assertEquals(1, p2.editorState.subtitleCues.size)
        assertEquals(5_000L, p2.editorState.subtitleCues[0].startMs)
        assertEquals(14_000L, p2.editorState.subtitleCues[0].endMs)
        assertEquals("Second part line", p2.editorState.subtitleCues[0].text)

        // Part 3: [120s..150s] timeline -> offsets 70s..100s into c2 => source 190_000..220_000
        val p3 = planned[2]
        assertEquals(3, p3.partNumber)
        assertEquals(30_000L, p3.durationMs)
        assertEquals(190_000L, p3.editorState.clips[0].sourceStartMs)
        assertEquals(220_000L, p3.editorState.clips[0].sourceEndMs)
        assertEquals(1, p3.editorState.subtitleCues.size)
        assertEquals(8_000L, p3.editorState.subtitleCues[0].startMs)
        assertEquals(20_000L, p3.editorState.subtitleCues[0].endMs)
        assertEquals(3, p3.editorState.partBadge.partNumber)
    }

    @Test
    fun planSeparateSplitterParts_respectsBadgeToggleAndOrdering() {
        val parts = VideoPartSplitterEngine.buildPartsByDurationMs(200_000L, 60_000L) // 4 parts
        val selectedOutOfOrder = listOf(parts[3], parts[1]) // Part 4 and Part 2

        val planned = BatchSplitExportPlanner.planSeparateSplitterParts(
            sourceTitle = "Action Film",
            sourceUri = null,
            selectedParts = selectedOutOfOrder,
            disclaimerConfig = AutoDisclaimerConfig(),
            watermarkConfig = WatermarkConfig(),
            hardsubMask = HardsubMaskConfig(),
            bgmConfig = BgmMixerConfig(),
            copyrightShield = CopyrightShieldConfig(),
            includePartBadge = false,
        )

        assertEquals(2, planned.size)
        assertEquals(2, planned[0].partNumber)
        assertEquals(4, planned[1].partNumber)
        assertFalse(planned[0].editorState.partBadge.enabled)
        assertEquals(60_000L, planned[0].durationMs)
        assertEquals(20_000L, planned[1].durationMs)
    }

    @Test
    fun planSeparateSplitterParts_preservesAudioShieldAndResolutionPreset() {
        val parts = VideoPartSplitterEngine.buildPartsByDurationMs(120_000L, 60_000L)
        val env = com.example.model.OriginalAudioEnvelopeConfig(
            duckOriginalAudio = false,
            backgroundBoostEnabled = false,
            originalPitchShift = 0.96f,
            antiFingerprintEqEnabled = true,
        )

        val planned = BatchSplitExportPlanner.planSeparateSplitterParts(
            sourceTitle = "Recap Film",
            sourceUri = null,
            selectedParts = parts,
            disclaimerConfig = AutoDisclaimerConfig(),
            watermarkConfig = WatermarkConfig(),
            hardsubMask = HardsubMaskConfig(),
            bgmConfig = BgmMixerConfig(),
            copyrightShield = CopyrightShieldConfig(),
            includePartBadge = true,
            originalAudioEnvelope = env,
            exportResolutionPreset = com.example.model.ExportResolutionPreset.QHD_1440P,
        )

        assertEquals(2, planned.size)
        planned.forEach { part ->
            assertEquals(0.96f, part.editorState.originalAudioEnvelope.originalPitchShift, 0.001f)
            assertEquals(true, part.editorState.originalAudioEnvelope.antiFingerprintEqEnabled)
            assertFalse(part.editorState.originalAudioEnvelope.duckOriginalAudio)
            assertFalse(part.editorState.originalAudioEnvelope.backgroundBoostEnabled)
            assertEquals(com.example.model.ExportResolutionPreset.QHD_1440P, part.editorState.exportResolutionPreset)
        }
    }
}
