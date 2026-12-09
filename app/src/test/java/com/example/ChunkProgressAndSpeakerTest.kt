package com.example

import com.example.data.ChunkProgressAndSpeakerEngine
import com.example.data.ManualGeminiTranslateEngine
import com.example.model.DashboardTool
import com.example.model.ProcessingStage
import com.example.model.RecapTargetLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChunkProgressAndSpeakerTest {

    @Test
    fun extractSpeakerLabelAndAnalyzeContext_detectsCharactersAndIgnoresTimestampsOrUrls() {
        val sampleLines = listOf(
            "[Detective Kyaw] Look at the broken clock on the wall.",
            "Nilar: Wait, didn't that stop at midnight?",
            "https://example.com/scene/1",
            "01:20 - silence",
            "Plain narration without a speaker prefix.",
        )

        val analysis = ChunkProgressAndSpeakerEngine.analyzeSpeakerContext(
            rawTexts = sampleLines,
            characterBibleNotes = "Min Min = Suspect",
        )

        assertTrue(analysis.hasSpeakerContext)
        assertTrue(analysis.detectedSpeakers.contains("Detective Kyaw"))
        assertTrue(analysis.detectedSpeakers.contains("Nilar"))
        assertTrue(analysis.detectedSpeakers.contains("Min Min"))
        assertFalse(analysis.detectedSpeakers.any { it.contains("http") || it.startsWith("01") })
        assertTrue(analysis.promptDirective.contains("SPEAKER / CHARACTER CONTEXT DETECTED"))
        assertTrue(analysis.promptDirective.contains("Detective Kyaw"))
        assertTrue(analysis.badgeSummaryMm?.contains("3 ဦး") == true)
    }

    @Test
    fun buildCopyPromptPayload_respectsSpeakerContextAndBatchSegmentMetadata() {
        val raw = """
            1. [00:00 - 00:04] [John] Where is the key?
            2. [00:04 - 00:08] [Mary] Check inside the iron drawer.
        """.trimIndent()
        val parsedLines = ManualGeminiTranslateEngine.parseSourceTranscript(raw)

        val payloadWithSpeaker = ManualGeminiTranslateEngine.buildCopyPromptPayload(
            sourceLines = parsedLines,
            sourceTitle = "The Iron Drawer",
            targetLanguage = RecapTargetLanguage.MYANMAR,
            toolUsed = DashboardTool.RECAP,
            includeSpeakerContext = true,
            characterBibleNotes = "John = Investigator, Mary = Sister",
            chunkIndex = 2,
            totalChunks = 29,
        )
        assertTrue(payloadWithSpeaker.contains("Batch Segment: Part 3 of 29"))
        assertTrue(payloadWithSpeaker.contains("SPEAKER / CHARACTER CONTEXT DETECTED"))
        assertTrue(payloadWithSpeaker.contains("Character Reference Notes: John = Investigator, Mary = Sister"))

        val payloadWithoutSpeaker = ManualGeminiTranslateEngine.buildCopyPromptPayload(
            sourceLines = parsedLines,
            sourceTitle = "The Iron Drawer",
            targetLanguage = RecapTargetLanguage.MYANMAR,
            toolUsed = DashboardTool.RECAP,
            includeSpeakerContext = false,
            characterBibleNotes = "John = Investigator",
            chunkIndex = 0,
            totalChunks = 1,
        )
        assertFalse(payloadWithoutSpeaker.contains("SPEAKER / CHARACTER CONTEXT DETECTED"))
        assertFalse(payloadWithoutSpeaker.contains("Batch Segment:"))
    }

    @Test
    fun chunkProgressMarker_encodesStripsAndParsesAccurately() {
        val marked = ChunkProgressAndSpeakerEngine.formatStructuredChunkMarker(
            completedChunks = 0,
            totalChunks = 29,
            currentChunkIndex = 0,
            cleanDetail = "ChatGPT / Gemini AI အပိုင်း ၁/၂၉ ရေးနေသည်…",
        )
        assertTrue(marked.startsWith("[[CHUNK:0/29:0]]"))

        val stripped = ChunkProgressAndSpeakerEngine.stripStructuredChunkMarker(marked)
        assertEquals("ChatGPT / Gemini AI အပိုင်း ၁/၂၉ ရေးနေသည်…", stripped)

        val meta = ChunkProgressAndSpeakerEngine.parseChunkProgressMeta(
            detail = marked,
            stage = ProcessingStage.WRITING_BURMESE_SCRIPT,
            progress = 0.01f,
        )
        assertEquals(0, meta.completedChunks)
        assertEquals(29, meta.totalChunks)
        assertEquals(0, meta.currentChunkIndex)

        val fallbackMeta = ChunkProgressAndSpeakerEngine.parseChunkProgressMeta(
            detail = "Turbo Script 5/29 (212 chars)",
            stage = ProcessingStage.WRITING_BURMESE_SCRIPT,
            progress = 0.25f,
        )
        assertEquals(5, fallbackMeta.completedChunks)
        assertEquals(29, fallbackMeta.totalChunks)

        assertNull(ChunkProgressAndSpeakerEngine.stripStructuredChunkMarker("[[CHUNK:1/2:0]]"))
    }

    @Test
    fun manualChunkSlicing_splitsLongTranscriptIntoExactParts() {
        val raw = (1..522).joinToString("\n") { idx -> "$idx. Scene dialogue line number $idx" }
        val lines = ManualGeminiTranslateEngine.parseSourceTranscript(raw)
        assertEquals(522, lines.size)

        val totalChunks = ManualGeminiTranslateEngine.computeTotalChunks(lines.size, chunkSize = 18)
        assertEquals(29, totalChunks)

        val firstChunk = ManualGeminiTranslateEngine.sliceLinesForChunk(lines, chunkIndex = 0, chunkSize = 18)
        val lastChunk = ManualGeminiTranslateEngine.sliceLinesForChunk(lines, chunkIndex = 28, chunkSize = 18)

        assertEquals(18, firstChunk.size)
        assertEquals(1, firstChunk.first().lineNumber)
        assertEquals(18, lastChunk.size)
        assertEquals(522, lastChunk.last().lineNumber)
    }
}
