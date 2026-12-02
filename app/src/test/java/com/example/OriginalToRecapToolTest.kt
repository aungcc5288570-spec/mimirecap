package com.example

import com.example.data.GeminiModelOption
import com.example.data.GeminiRecapAiRepository
import com.example.model.DashboardTool
import com.example.model.InputMode
import com.example.model.MAX_RECAP_DURATION_MS
import com.example.model.RecapRequest
import com.example.model.RecapTargetLanguage
import com.example.model.RecapTimeWindow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OriginalToRecapToolTest {

    @Test
    fun `ORIGINAL_TO_RECAP tool is registered separately from RECAP and RECAP_TO_RECAP`() {
        val entries = DashboardTool.entries
        assertTrue(entries.contains(DashboardTool.RECAP))
        assertTrue(entries.contains(DashboardTool.RECAP_TO_RECAP))
        assertTrue(entries.contains(DashboardTool.ORIGINAL_TO_RECAP))
        assertEquals(8, entries.size)

        assertNotEquals(DashboardTool.RECAP, DashboardTool.ORIGINAL_TO_RECAP)
        assertNotEquals(DashboardTool.RECAP_TO_RECAP, DashboardTool.ORIGINAL_TO_RECAP)
        assertEquals("original_to_recap", DashboardTool.ORIGINAL_TO_RECAP.id)
        assertEquals(InputMode.FILE, DashboardTool.ORIGINAL_TO_RECAP.defaultInputMode)
        assertEquals(InputMode.FILE, DashboardTool.RECAP.defaultInputMode)
        assertEquals(InputMode.TEXT, DashboardTool.RECAP_TO_RECAP.defaultInputMode)
    }

    @Test
    fun `buildChunkPrompt differentiates ORIGINAL_TO_RECAP storytelling from RECAP_TO_RECAP and RECAP`() {
        val repo = GeminiRecapAiRepository(context = null)
        val window = RecapTimeWindow(
            chunkIndex = 0,
            totalChunks = 1,
            startMs = 0L,
            endMs = 180_000L,
            label = "00:00 – 03:00",
        )
        val request = RecapRequest.TextInput(
            text = "Hero enters the secret vault and confronts the commander.",
            toolMode = DashboardTool.ORIGINAL_TO_RECAP,
            targetLanguage = RecapTargetLanguage.MYANMAR,
        )

        val originalPrompt = repo.buildChunkPrompt(
            request = request,
            sourceTitle = "Full_Movie_Raw.mp4",
            durationMs = 180_000L,
            toolUsed = DashboardTool.ORIGINAL_TO_RECAP,
            targetLang = RecapTargetLanguage.MYANMAR,
            window = window,
            chunkTextOverride = null,
            previousContext = "",
        )
        val remixPrompt = repo.buildChunkPrompt(
            request = request.copy(toolMode = DashboardTool.RECAP_TO_RECAP),
            sourceTitle = "Full_Movie_Raw.mp4",
            durationMs = 180_000L,
            toolUsed = DashboardTool.RECAP_TO_RECAP,
            targetLang = RecapTargetLanguage.MYANMAR,
            window = window,
            chunkTextOverride = null,
            previousContext = "",
        )
        val standardRecapPrompt = repo.buildChunkPrompt(
            request = request.copy(toolMode = DashboardTool.RECAP),
            sourceTitle = "Full_Movie_Raw.mp4",
            durationMs = 180_000L,
            toolUsed = DashboardTool.RECAP,
            targetLang = RecapTargetLanguage.MYANMAR,
            window = window,
            chunkTextOverride = null,
            previousContext = "",
        )

        assertTrue(originalPrompt.contains("Original-Video-to-Story-Recap"))
        assertTrue(originalPrompt.contains("chronological third-person storytelling recap"))
        assertTrue(originalPrompt.contains("clearly introduce each character"))
        assertFalse(remixPrompt.contains("Original-Video-to-Story-Recap"))
        assertFalse(standardRecapPrompt.contains("Original-Video-to-Story-Recap"))
    }

    @Test
    fun `generateLongFormRecap executes ORIGINAL_TO_RECAP using gemini-3_8-flash and respects 15min cap`() = runBlocking {
        var capturedModel = ""
        var capturedPrompt = ""
        val aqKey = "AQ." + "Ab8RNValidOriginalRecapKey0001"

        val repo = GeminiRecapAiRepository(
            context = null,
            modelProvider = { GeminiModelOption.FLASH_2_5 },
            geminiFailoverCandidatesProvider = { listOf(0 to aqKey) },
            customTextGenerator = { _, modelId, prompt ->
                capturedModel = modelId
                capturedPrompt = prompt
                "ဇာတ်လမ်းအစမှာတော့ အဓိကဇာတ်ကောင်ဟာ လျှို့ဝှက်ခန်းထဲကို ဝင်ရောက်လာပါတယ်။\n\nမူရင်းစကားပြောခန်းတွေအရ တင်းမာမှုတွေ မြင့်တက်လာပြီး Climax အခန်းဆီ ဦးတည်သွားပါတယ်။"
            },
        )

        val result = repo.generateLongFormRecap(
            request = RecapRequest.TextInput(
                text = "Original scene 1 dialogue and action.",
                toolMode = DashboardTool.ORIGINAL_TO_RECAP,
                targetLanguage = RecapTargetLanguage.MYANMAR,
            ),
            onProgressDetail = { _, _, _ -> },
        )

        assertEquals(DashboardTool.ORIGINAL_TO_RECAP, result.toolUsed)
        assertEquals("gemini-3.8-flash", capturedModel)
        assertTrue(capturedPrompt.contains("Original-Video-to-Story-Recap"))
        assertTrue(result.paragraphs.isNotEmpty())
        assertEquals(900_000L, MAX_RECAP_DURATION_MS)
    }
}
