package com.example

import com.example.data.GeminiRecapAiRepository
import com.example.data.LongFormRecapEngine
import com.example.model.DashboardTool
import com.example.model.RecapRequest
import com.example.model.RecapTargetLanguage
import com.example.model.RecapTimeWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class GeminiMultimodalPayloadTest {

    @Test
    fun encodeBase64PureKotlin_matchesStandardBase64AcrossByteLengths() {
        val sampleInputs = listOf(
            byteArrayOf(),
            byteArrayOf(0x42),
            byteArrayOf(0x42, 0x7A),
            byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte()),
            "MiniRecap-SceneFrame-JPEG-Header-Test-2026".toByteArray(Charsets.UTF_8),
        )
        sampleInputs.forEach { input ->
            val expected = Base64.getEncoder().encodeToString(input)
            val actual = GeminiRecapAiRepository.encodeBase64PureKotlin(input)
            assertEquals(expected, actual)
        }
    }

    @Test
    fun buildMultimodalPayload_fallsBackToSingleTextWhenFramesEmptyAndAppendsInlineDataWhenPresent() {
        val prompt = "Narrate \"Scene 1\" carefully."
        val textOnlyFromSingle = GeminiRecapAiRepository.buildGenerateContentJsonPayload(prompt)
        val textOnlyFromMultimodal = GeminiRecapAiRepository.buildMultimodalGenerateContentJsonPayload(
            prompt = prompt,
            visualFrames = emptyList(),
        )
        assertEquals(textOnlyFromSingle, textOnlyFromMultimodal)
        assertFalse(textOnlyFromMultimodal.contains("inlineData"))

        val frameBytes1 = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0x11, 0x22)
        val frameBytes2 = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0x33, 0x44, 0x55)
        val frames = listOf(
            LongFormRecapEngine.VideoSceneFrame(
                timestampLabel = "00:05",
                timestampMs = 5_000L,
                jpegBytes = frameBytes1,
            ),
            LongFormRecapEngine.VideoSceneFrame(
                timestampLabel = "01:20",
                timestampMs = 80_000L,
                jpegBytes = frameBytes2,
            ),
        )

        val multimodalJson = GeminiRecapAiRepository.buildMultimodalGenerateContentJsonPayload(
            prompt = prompt,
            visualFrames = frames,
        )

        assertTrue(multimodalJson.contains("""{"text":"Narrate \"Scene 1\" carefully."}"""))
        assertTrue(multimodalJson.contains("""{"text":"[Scene Frame @ 00:05]"}"""))
        assertTrue(multimodalJson.contains("""{"text":"[Scene Frame @ 01:20]"}"""))
        val expectedB64First = Base64.getEncoder().encodeToString(frameBytes1)
        val expectedB64Second = Base64.getEncoder().encodeToString(frameBytes2)
        assertTrue(multimodalJson.contains("""{"inlineData":{"mimeType":"image/jpeg","data":"$expectedB64First"}}"""))
        assertTrue(multimodalJson.contains("""{"inlineData":{"mimeType":"image/jpeg","data":"$expectedB64Second"}}"""))
    }

    @Test
    fun buildChunkPrompt_includesChronologicalVisionDirectiveOnlyWhenVisualFramesPresent() {
        val repo = GeminiRecapAiRepository(context = null)
        val window = RecapTimeWindow(
            chunkIndex = 0,
            totalChunks = 2,
            startMs = 0L,
            endMs = 120_000L,
            label = "00:00 – 02:00",
        )
        val req = RecapRequest.TextInput(
            text = "Hero opens the locked door.",
            toolMode = DashboardTool.RECAP,
            targetLanguage = RecapTargetLanguage.MYANMAR,
        )

        val withoutVision = repo.buildChunkPrompt(
            request = req,
            sourceTitle = "Mystery Clip",
            durationMs = 240_000L,
            toolUsed = DashboardTool.RECAP,
            targetLang = RecapTargetLanguage.MYANMAR,
            window = window,
            chunkTextOverride = "Hero opens the locked door.",
            previousContext = "",
            hasVisualFrames = false,
        )
        val withVision = repo.buildChunkPrompt(
            request = req,
            sourceTitle = "Mystery Clip",
            durationMs = 240_000L,
            toolUsed = DashboardTool.RECAP,
            targetLang = RecapTargetLanguage.MYANMAR,
            window = window,
            chunkTextOverride = "Hero opens the locked door.",
            previousContext = "",
            hasVisualFrames = true,
        )

        assertFalse(withoutVision.contains("CHRONOLOGICAL VISUAL FRAMES ARE ATTACHED"))
        assertTrue(withVision.contains("CHRONOLOGICAL VISUAL FRAMES ARE ATTACHED across 00:00 – 02:00"))
        assertTrue(withVision.contains("Watch every attached scene frame carefully in order"))
    }
}
