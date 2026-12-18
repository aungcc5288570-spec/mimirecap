package com.example

import com.example.data.LongFormRecapEngine
import com.example.data.PlaceholderRecapAiRepository
import com.example.data.SrtFormatter
import com.example.model.MAX_RECAP_DURATION_MS
import com.example.model.MAX_VIDEO_DURATION_MS
import com.example.model.RECAP_15_MIN_LIMIT_WARNING_MM
import com.example.model.RecapRequest
import com.example.model.RecapTargetLanguage
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SrtFormatterTest {

    @Test
    fun `formatDurationMmSs formats minutes and seconds accurately`() {
        assertEquals("00:00", SrtFormatter.formatDurationMmSs(0L))
        assertEquals("01:35", SrtFormatter.formatDurationMmSs(95_000L))
        assertEquals("03:00", SrtFormatter.formatDurationMmSs(180_000L))
        assertEquals("01:00:00", SrtFormatter.formatDurationReadable(3_600_000L))
    }

    @Test
    fun `formatSrtTimestamp formats hours minutes seconds millis accurately`() {
        assertEquals("00:00:00,000", SrtFormatter.formatSrtTimestamp(0L))
        assertEquals("00:01:05,250", SrtFormatter.formatSrtTimestamp(65_250L))
        assertEquals("01:02:03,004", SrtFormatter.formatSrtTimestamp(3_723_004L))
    }

    @Test
    fun `buildCues and renderSrt produce monotonically increasing valid srt`() {
        val paragraphs = listOf(
            "ပထမအပိုဒ် ဖြစ်ပါတယ်။",
            "ဒုတိယအပိုဒ် ဖြစ်ပါတယ်။",
            "တတိယအပိုဒ် ဖြစ်ပါတယ်။",
        )
        val cues = SrtFormatter.buildCues(paragraphs, 45_000L)
        assertEquals(3, cues.size)
        for (i in cues.indices) {
            assertEquals(i + 1, cues[i].index)
            assertTrue(cues[i].endMs > cues[i].startMs)
            if (i > 0) {
                assertTrue(cues[i].startMs >= cues[i - 1].endMs)
            }
        }
        val srt = SrtFormatter.renderSrt(cues)
        assertTrue(srt.contains("00:00:00,000 -->"))
        assertTrue(srt.contains("ပထမအပိုဒ် ဖြစ်ပါတယ်။"))
    }

    @Test
    fun `placeholder repository produces 5 to 8 burmese paragraphs marked as demo`() = runTest {
        val repo = PlaceholderRecapAiRepository()
        val result = repo.generateBurmeseRecap(
            request = RecapRequest.VideoUrl("https://example.com/clip.mp4"),
            onStageChanged = { _, _ -> },
        )
        assertTrue(result.isDemoOutput)
        assertTrue(result.paragraphs.size in 5..8)
        assertTrue(result.srtCues.size == result.paragraphs.size)
        assertTrue(result.srtContent.isNotBlank())
    }

    @Test
    fun `splitContentIntoSegments splits paragraphs and chunks into requested part count`() {
        val sample = "Intro hook about the mystery.\n\nAct one begins at the station.\n\nThe twist reveals the culprit.\n\nFinal resolution and outro."
        val autoSegments = SrtFormatter.splitContentIntoSegments(sample, targetParts = 0, totalDurationMs = 80_000L)
        assertEquals(4, autoSegments.size)
        assertTrue(autoSegments.first().title.startsWith("Part 1"))
        assertTrue(autoSegments.last().title.startsWith("Part 4"))
        assertTrue(autoSegments.all { it.wordCount > 0 && it.endMs > it.startMs })

        val twoParts = SrtFormatter.splitContentIntoSegments(sample, targetParts = 2, totalDurationMs = 60_000L)
        assertEquals(2, twoParts.size)
        assertTrue(twoParts[0].body.contains("Intro hook"))
        assertTrue(twoParts[1].body.contains("Final resolution"))
    }

    @Test
    fun `3-hour recap limit supports full 3-hour media and caps 4-hour media cleanly`() = runTest {
        assertEquals(10_800_000L, MAX_VIDEO_DURATION_MS)
        assertEquals(10_800_000L, MAX_RECAP_DURATION_MS)

        val threeHoursMs = 10_800_000L
        val fourHoursMs = 14_400_000L

        // Full 3-hour windowing works end-to-end without truncating at 15 minutes
        val windows10m = LongFormRecapEngine.buildTimeWindows(threeHoursMs, windowMinutes = 10)
        assertEquals(18, windows10m.size)
        assertEquals(0L, windows10m.first().startMs)
        assertEquals(600_000L, windows10m.first().endMs)
        assertEquals(threeHoursMs, windows10m.last().endMs)

        val windows15m = LongFormRecapEngine.buildTimeWindows(threeHoursMs, windowMinutes = 15)
        assertEquals(12, windows15m.size)
        assertEquals(threeHoursMs, windows15m.last().endMs)

        // > 3 hours caps cleanly at 3 hours with notice
        val cappedPlan = LongFormRecapEngine.buildCappedRecapPlan(
            originalDurationMs = fourHoursMs,
            windowMinutes = 15,
        )
        assertTrue(cappedPlan.wasTruncatedTo15Min)
        assertEquals(fourHoursMs, cappedPlan.originalDurationMs)
        assertEquals(threeHoursMs, cappedPlan.effectiveDurationMs)
        assertEquals(12, cappedPlan.windows.size)

        val perWindowParagraphs = windows15m.map { w ->
            listOf("Opening paragraph for ${w.label}.", "Closing paragraph for ${w.label}.")
        }
        val alignedCues = LongFormRecapEngine.buildWindowedCues(perWindowParagraphs, windows15m)
        assertEquals(24, alignedCues.size)
        for (i in alignedCues.indices) {
            assertEquals(i + 1, alignedCues[i].index)
            assertTrue(alignedCues[i].endMs > alignedCues[i].startMs)
            if (i > 0) {
                assertTrue(alignedCues[i].startMs >= alignedCues[i - 1].startMs)
            }
        }
        assertTrue(alignedCues.last().endMs <= threeHoursMs)
        assertTrue(alignedCues.last().endMs > 9_900_000L)

        // Manual AI auto-timed scene beats scale across full 3 hours
        val manualBeats = com.example.data.ManualGeminiTranslateEngine.buildAutoTimedSceneTranscript(
            durationMs = threeHoursMs,
            sourceTitle = "Three Hour Epic",
        )
        assertEquals(180, manualBeats.size)
        assertEquals(0L, manualBeats.first().startMs)
        assertEquals(threeHoursMs, manualBeats.last().endMs)

        // Long .srt timestamp parsing recognizes full 1-hour & 3-hour duration without truncation
        val srtOneHour = "999\n00:59:10,000 --> 00:59:55,000\nClosing line near one hour."
        assertEquals(3_595_000L, LongFormRecapEngine.estimateTextDurationMs(srtOneHour))

        // Long text chunking + Placeholder multi-chunk translation recap processes full 1-hour text UNCAPPED
        val longText = (1..20).joinToString("\n\n") { idx ->
            "Chapter $idx source monologue explaining major turning points and character motivations in detail across scene $idx. ".repeat(4)
        }
        val textChunks = LongFormRecapEngine.splitLongTranscriptIntoChunks(longText, maxCharsPerChunk = 1_500)
        assertTrue(textChunks.size >= 4)

        val repo = PlaceholderRecapAiRepository()
        val longResult = repo.generateLongFormRecap(
            request = RecapRequest.TextInput(
                text = "$srtOneHour\n\n$longText",
                targetLanguage = RecapTargetLanguage.MYANMAR,
                chunkWindowMinutes = 10,
            ),
            onProgressDetail = { _, _, _ -> },
        )
        assertEquals(RecapTargetLanguage.MYANMAR, longResult.targetLanguage)
        assertFalse(longResult.isTruncatedAtMaxLimit)
        assertEquals(3_595_000L, longResult.durationMs)
        assertEquals(6, longResult.processedChunkCount)
        assertTrue(longResult.paragraphs.size >= 12)
        assertEquals(longResult.paragraphs.size, longResult.srtCues.size)
        assertTrue(longResult.srtCues.last().endMs <= threeHoursMs)
    }

    @Test
    fun `pcm wav bytes writer creates valid 16-bit mono wav readable by parseWavPcm`() {
        val samples = shortArrayOf(1200, -1200, 3400, -3400, 500, -500)
        val leBytes = ByteArray(samples.size * 2)
        for (i in samples.indices) {
            val s = samples[i].toInt()
            leBytes[i * 2] = (s and 0xFF).toByte()
            leBytes[i * 2 + 1] = ((s ushr 8) and 0xFF).toByte()
        }
        val tmp = java.io.File.createTempFile("pcm_bytes_test", ".wav")
        try {
            com.example.data.PcmWavUtils.writeWavPcmBytes(tmp, leBytes, 22_050)
            val parsed = com.example.data.PcmWavUtils.parseWavPcm(tmp.readBytes())
            assertEquals(22_050, parsed.sampleRate)
            assertEquals(samples.size, parsed.samplesMono.size)
            for (i in samples.indices) {
                assertEquals(samples[i], parsed.samplesMono[i])
            }
        } finally {
            tmp.delete()
        }
    }
}
