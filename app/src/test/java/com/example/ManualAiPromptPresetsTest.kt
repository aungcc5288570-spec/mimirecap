package com.example

import com.example.data.ManualGeminiTranslateEngine
import com.example.model.DashboardTool
import com.example.model.ExternalWebAiTarget
import com.example.model.ManualAiPromptPreset
import com.example.model.ManualGeminiValidationStatus
import com.example.model.RecapResult
import com.example.model.RecapTargetLanguage
import com.example.model.SocialPlatformPreset
import com.example.model.SrtCue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ManualAiPromptPresetsTest {

    @Test
    fun buildCopyPromptPayload_generatesTailoredReadyMadePromptsAndPreservesLineNumbersAndTimestamps() {
        val lines = ManualGeminiTranslateEngine.parseSourceTranscript(
            """
            1. [00:00 - 00:05] The detective steps into the shadowed warehouse.
            2. [00:05 - 00:11] A silver locket glints beside the broken lantern.
            3. [00:11 - 00:17] Footsteps echo rapidly toward the back exit.
            """.trimIndent()
        )

        val payloads = ManualAiPromptPreset.entries.associateWith { preset ->
            ManualGeminiTranslateEngine.buildCopyPromptPayload(
                sourceLines = lines,
                sourceTitle = "Shadowed Warehouse",
                targetLanguage = RecapTargetLanguage.MYANMAR,
                toolUsed = DashboardTool.RECAP,
                promptPreset = preset,
            )
        }

        // All 4 presets must be distinct and include preserved numbered + timestamped lines
        assertEquals(4, payloads.values.distinct().size)
        payloads.forEach { (preset, payload) ->
            assertTrue("Missing preset header for $preset", payload.contains(preset.labelMm))
            assertTrue("Missing timestamped line 1 for $preset", payload.contains("1. [00:00 - 00:05] The detective steps into the shadowed warehouse."))
            assertTrue("Missing timestamped line 3 for $preset", payload.contains("3. [00:11 - 00:17] Footsteps echo rapidly toward the back exit."))
            assertTrue("Missing titles array schema for $preset", payload.contains("\"titles\""))
        }

        assertTrue(payloads.getValue(ManualAiPromptPreset.RECAP).contains("movie/story recap"))
        assertTrue(payloads.getValue(ManualAiPromptPreset.TRANSLATE).contains("line-by-line translation"))
        assertTrue(payloads.getValue(ManualAiPromptPreset.SUBTITLES).contains(".srt subtitle lines"))
        assertTrue(payloads.getValue(ManualAiPromptPreset.HOOK_TITLES).contains("3 high-CTR viral"))
    }

    @Test
    fun buildCopyPromptPayload_preservesLineNumbersWhenTimestampsAbsent() {
        val plainLines = ManualGeminiTranslateEngine.parseSourceTranscript(
            """
            Line one without clock
            Line two without clock
            """.trimIndent()
        )

        val payload = ManualGeminiTranslateEngine.buildCopyPromptPayload(
            sourceLines = plainLines,
            sourceTitle = "Plain Script",
            promptPreset = ManualAiPromptPreset.TRANSLATE,
        )

        assertTrue(payload.contains("1. Line one without clock"))
        assertTrue(payload.contains("2. Line two without clock"))
        assertFalse(plainLines.any { it.hasTimestamp })
    }

    @Test
    fun parseAndValidatePastedResult_extractsThreeHookTitlesAndValidatesHookTitlesMode() {
        val sourceLines = ManualGeminiTranslateEngine.parseSourceTranscript(
            """
            1. [00:00 - 00:04] Scene A
            2. [00:04 - 00:08] Scene B
            3. [00:08 - 00:12] Scene C
            4. [00:12 - 00:16] Scene D
            """.trimIndent()
        )

        // Case 1: User pastes only 3 numbered hook titles while in HOOK_TITLES mode
        val plainThreeHooks = """
            1. သန်းခေါင်ယံ ဂိုဒေါင်ထဲက ပျောက်ဆုံးနေသော သဲလွန်စ
            2. တစ်စက္ကန့်နောက်ကျရင် အသက်အန္တရာယ် ကြုံရမယ့် လျှို့ဝှက်ချက်
            3. နောက်ဆုံးအခန်းမှာ မထင်မှတ်ဘဲ ပေါ်လာတဲ့ တရားခံအစစ်
        """.trimIndent()

        val hookOnlyParsed = ManualGeminiTranslateEngine.parseAndValidatePastedResult(
            rawPastedText = plainThreeHooks,
            sourceLines = sourceLines,
            promptPreset = ManualAiPromptPreset.HOOK_TITLES,
        )
        assertTrue(hookOnlyParsed.isPassed)
        assertTrue(hookOnlyParsed.hookTitlesOnlyAccepted)
        assertEquals(ManualGeminiValidationStatus.EXACT_MATCH, hookOnlyParsed.validationStatus)
        assertEquals(3, hookOnlyParsed.extractedTitles.size)

        // Same 3 lines pasted in RECAP/TRANSLATE/SUBTITLES mode still strictly enforces 4/4 line parity
        val recapMismatch = ManualGeminiTranslateEngine.parseAndValidatePastedResult(
            rawPastedText = plainThreeHooks,
            sourceLines = sourceLines,
            promptPreset = ManualAiPromptPreset.TRANSLATE,
        )
        assertFalse(recapMismatch.isPassed)
        assertEquals(ManualGeminiValidationStatus.MISMATCH, recapMismatch.validationStatus)

        // Case 2: Full JSON response with 3 hook titles propagates into SocialKit titles
        val fullJson = """
            {
              "title": "သန်းခေါင်ယံ ဂိုဒေါင် လျှို့ဝှက်ချက်",
              "titles": [
                "သန်းခေါင်ယံ ဂိုဒေါင် လျှို့ဝှက်ချက်",
                "မီးအိမ်ကျိုးဘေးက ငွေလော့ကတ်သဲလွန်စ",
                "နောက်ပေါက်ဆီ ပြေးသွားတဲ့ ခြေသံပိုင်ရှင် ဘယ်သူလဲ"
              ],
              "caption": "သည်းထိတ်ရင်ဖို ဇာတ်လမ်းအကျဉ်း",
              "hashtags": ["#MiniRecap", "#ThrillerMM"],
              "lines": ["1. တ", "2. ခ", "3. ဂ", "4. ဃ"]
            }
        """.trimIndent()
        val parsedFull = ManualGeminiTranslateEngine.parseAndValidatePastedResult(
            rawPastedText = fullJson,
            sourceLines = sourceLines,
            promptPreset = ManualAiPromptPreset.HOOK_TITLES,
        )
        assertTrue(parsedFull.isPassed)
        assertEquals(3, parsedFull.extractedTitles.size)

        val socialKit = ManualGeminiTranslateEngine.buildSocialKitFromManualGemini(
            parsed = parsedFull,
            recapResult = RecapResult(
                sourceTitle = "Test",
                durationMs = 16_000L,
                paragraphs = parsedFull.translatedLines,
                srtCues = listOf(SrtCue(1, 0L, 4_000L, "တ")),
                srtContent = "",
                isDemoOutput = false,
            ),
            platform = SocialPlatformPreset.TIKTOK_REELS,
        )
        assertEquals(3, socialKit.titles.size)
        assertEquals("မီးအိမ်ကျိုးဘေးက ငွေလော့ကတ်သဲလွန်စ", socialKit.titles[1])
        assertEquals("နောက်ပေါက်ဆီ ပြေးသွားတဲ့ ခြေသံပိုင်ရှင် ဘယ်သူလဲ", socialKit.titles[2])
    }

    @Test
    fun externalWebAiTargets_haveValidHttpsEndpointsAndLabels() {
        assertEquals("Gemini", ExternalWebAiTarget.GEMINI.label)
        assertEquals("ChatGPT", ExternalWebAiTarget.CHATGPT.label)
        assertEquals("Web AI", ExternalWebAiTarget.WEB_AI.label)
        ExternalWebAiTarget.entries.forEach { target ->
            assertTrue("${target.name} URL must start with https://", target.webUrl.startsWith("https://"))
        }
    }
}
