package com.example

import com.example.data.GeminiRecapAiRepository
import com.example.data.LocalAutoRecapEngine
import com.example.data.ManualGeminiTranslateEngine
import com.example.data.SrtFormatter
import com.example.model.AudioEnergyBucket
import com.example.model.DashboardTool
import com.example.model.ExtractedUrlMetadata
import com.example.model.ManualAiPromptPreset
import com.example.model.ManualGeminiValidationStatus
import com.example.model.RecapRequest
import com.example.model.RecapSpeedPreset
import com.example.model.RecapTargetLanguage
import com.example.model.TurboPipelineConfig
import com.example.model.UrlSourceKind
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalAutoRecapAndFastPipelineTest {

    @Test
    fun offlineAutoRecap_coversFullFiveMinuteTimelineWithoutApiKey() = runBlocking {
        val fiveMinMs = 300_000L
        val buckets = (0 until 30).map { idx ->
            AudioEnergyBucket(
                startMs = idx * 10_000L,
                endMs = (idx + 1) * 10_000L,
                normalizedEnergy = if (idx in listOf(6, 15, 24)) 0.88f else 0.28f,
            )
        }
        val request = RecapRequest.VideoUrl(
            url = "https://example.com/drama-episode-5min",
            toolMode = DashboardTool.RECAP,
            targetLanguage = RecapTargetLanguage.MYANMAR,
            extractedMetadata = ExtractedUrlMetadata(
                url = "https://example.com/drama-episode-5min",
                sourceKind = UrlSourceKind.DIRECT_VIDEO,
                title = "Mystery Harbor",
                durationMs = fiveMinMs,
            ),
        )

        val result = LocalAutoRecapEngine.generateOfflineAutoRecap(
            request = request,
            context = null,
            precomputedAudioBuckets = buckets,
        )

        assertFalse("Zero-key auto recap should not be flagged as demo output", result.isDemoOutput)
        assertEquals(fiveMinMs, result.durationMs)
        assertTrue("5-min recap should have >= 18 beats, got ${result.paragraphs.size}", result.paragraphs.size >= 18)
        assertEquals(result.paragraphs.size, result.srtCues.size)
        assertEquals(0L, result.srtCues.first().startMs)
        assertEquals(fiveMinMs, result.srtCues.last().endMs)
        assertTrue("Rendered SRT must contain cues", result.srtContent.contains("-->"))
    }

    @Test
    fun manualGeminiAndChatGpt_autoTimedSceneTranscriptCoversFiveMinWithoutAssemblyKey() {
        val fiveMinMs = 300_000L
        val buckets = listOf(
            AudioEnergyBucket(startMs = 0L, endMs = 60_000L, normalizedEnergy = 0.25f),
            AudioEnergyBucket(startMs = 120_000L, endMs = 150_000L, normalizedEnergy = 0.90f),
            AudioEnergyBucket(startMs = 240_000L, endMs = 300_000L, normalizedEnergy = 0.82f),
        )

        val sourceLines = ManualGeminiTranslateEngine.buildAutoTimedSceneTranscript(
            durationMs = fiveMinMs,
            sourceTitle = "5-Min Thriller",
            audioBuckets = buckets,
            contextSummary = "Harbor confrontation",
        )

        assertTrue("5-min manual scene lines should be >= 18", sourceLines.size >= 18)
        assertEquals(0L, sourceLines.first().startMs)
        assertEquals(fiveMinMs, sourceLines.last().endMs)
        assertTrue(sourceLines.all { it.hasTimestamp && it.text.isNotBlank() })

        val payload = ManualGeminiTranslateEngine.buildCopyPromptPayload(
            sourceLines = sourceLines,
            sourceTitle = "5-Min Thriller",
            targetLanguage = RecapTargetLanguage.MYANMAR,
            toolUsed = DashboardTool.RECAP,
            promptPreset = ManualAiPromptPreset.RECAP,
        )
        assertTrue("Long prompt should request full duration coverage", payload.contains("FULL 05:00 timeline"))
    }

    @Test
    fun manualGemini_mismatchAllowsAutoTimedFallbackAcrossFullDuration() {
        val fiveMinMs = 300_000L
        val sourceLines = ManualGeminiTranslateEngine.buildAutoTimedSceneTranscript(
            durationMs = fiveMinMs,
            sourceTitle = "5-Min Recap",
        )
        // Simulate ChatGPT / Manual Gemini returning 8 rich paragraphs instead of exact line count
        val chatGptResponse = (1..8).joinToString("\n") { idx ->
            "$idx. အပိုင်း ($idx) တွင် ဇာတ်ကောင်များ၏ အဓိက လှုပ်ရှားမှုနှင့် ထိတ်လန့်စရာ အလှည့်အပြောင်းကို ရှင်းပြထားသည်။"
        }

        val parsed = ManualGeminiTranslateEngine.parseAndValidatePastedResult(
            rawPastedText = chatGptResponse,
            sourceLines = sourceLines,
            promptPreset = ManualAiPromptPreset.RECAP,
        )

        assertEquals(ManualGeminiValidationStatus.MISMATCH, parsed.validationStatus)
        assertFalse(parsed.isPassed)
        assertTrue("Auto-timed fallback should be offered on mismatch with lines", parsed.canApplyAutoTimedFallback)
        assertEquals(8, parsed.translatedLines.size)

        val alignedCues = SrtFormatter.buildCues(parsed.translatedLines, fiveMinMs)
        assertEquals(8, alignedCues.size)
        assertEquals(0L, alignedCues.first().startMs)
        assertEquals(fiveMinMs, alignedCues.last().endMs)
    }

    @Test
    fun geminiRepository_autoSplitsFiveMinVideoIntoParallelSubWindows() = runBlocking {
        val fiveMinMs = 300_000L
        val repo = GeminiRecapAiRepository(
            context = null,
            geminiFailoverCandidatesProvider = { listOf(0 to "AIzaSyTestFakeKey12345678901234567890") },
            customTextGenerator = { _, _, _ ->
                (1..6).joinToString("\n\n") { idx ->
                    "အပိုင်း ($idx) မြန်မာဇာတ်လမ်းအကျဉ်းချုပ် စာပိုဒ်ဖြစ်ပါသည်။"
                }
            },
        )

        val request = RecapRequest.VideoUrl(
            url = "https://example.com/long-5min",
            toolMode = DashboardTool.RECAP,
            targetLanguage = RecapTargetLanguage.MYANMAR,
            chunkWindowMinutes = 10,
            extractedMetadata = ExtractedUrlMetadata(
                url = "https://example.com/long-5min",
                sourceKind = UrlSourceKind.WEBPAGE_ARTICLE,
                title = "Five Minute Story",
                durationMs = fiveMinMs,
                captionText = "Opening scene. Middle conflict. Rising climax. Final twist.",
            ),
            turboConfig = TurboPipelineConfig(speedPreset = RecapSpeedPreset.TURBO_3X),
        )

        val result = repo.generateLongFormRecap(request) { _, _, _ -> }
        assertEquals(fiveMinMs, result.durationMs)
        assertTrue(
            "Expected 5-min video to split into >= 2 parallel chunks, got ${result.processedChunkCount}",
            result.processedChunkCount >= 2,
        )
        assertEquals(0L, result.srtCues.first().startMs)
        assertEquals(fiveMinMs, result.srtCues.last().endMs)
    }
}
