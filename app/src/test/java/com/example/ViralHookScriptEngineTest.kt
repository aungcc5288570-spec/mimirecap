package com.example

import com.example.data.ViralHookScriptEngine
import com.example.model.HookAngleType
import com.example.model.RecapResult
import com.example.model.RecapTargetLanguage
import com.example.model.ScriptNarrativeTone
import com.example.model.SrtCue
import com.example.model.ViralScriptConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ViralHookScriptEngineTest {

    @Test
    fun buildScriptDirective_includesOpeningHookFirstChunkAndCharacterBible() {
        val config = ViralScriptConfig(
            narrativeTone = ScriptNarrativeTone.HORROR_MYSTERY,
            enableOpeningHookBoost = true,
            includeCliffhangerOutro = true,
            characterBibleNotes = "Lin (Hero), Shadow (Villain)",
        )
        val firstChunkDirective = ViralHookScriptEngine.buildScriptDirective(
            config = config,
            targetLanguage = RecapTargetLanguage.MYANMAR,
            isFirstChunk = true,
            isLastChunk = false,
        )
        assertTrue(firstChunkDirective.contains("Horror"))
        assertTrue(firstChunkDirective.contains("3-second viral opening hook"))
        assertTrue(firstChunkDirective.contains("Lin (Hero), Shadow (Villain)"))

        val lastChunkDirective = ViralHookScriptEngine.buildScriptDirective(
            config = config,
            targetLanguage = RecapTargetLanguage.MYANMAR,
            isFirstChunk = false,
            isLastChunk = true,
        )
        assertTrue(lastChunkDirective.contains("ENDING RULE"))
    }

    @Test
    fun extractContinuityMemory_tracksCharacterBibleNamesAndLatestBeat() {
        val memory = ViralHookScriptEngine.extractContinuityMemory(
            previousMemory = "",
            chunkParagraphs = listOf(
                "Marcus enters the vault while Elena watches the security monitors.",
                "Marcus discovers the ledger is missing.",
            ),
            userBibleNotes = "Marcus = Ex-Agent, Elena = Hacker",
        )
        assertTrue(memory.contains("Marcus = Ex-Agent"))
        assertTrue(memory.contains("Marcus"))
        assertTrue(memory.contains("ledger is missing"))
    }

    @Test
    fun parseHookAnalysisResponse_extractsStructuredJsonEvenInsideMarkdownFence() {
        val raw = """
            ```json
            {
              "retentionScore": 91,
              "hookStrengthLabel": "Elite Mystery Hook",
              "mysteryHook": "Why did Marcus lock the safe from the inside?",
              "mysteryReason": "Opens a logical paradox immediately",
              "climaxHook": "Five minutes later, the entire building explodes.",
              "climaxReason": "Raises high stakes upfront",
              "twistHook": "Elena was never his partner.",
              "twistReason": "Betrayal tension",
              "cliffhangerOutro": "Who opened the back door? Comment below!",
              "characters": ["Marcus", "Elena"],
              "pacingTips": ["Cut slower dialogue frames after beat 2"]
            }
            ```
        """.trimIndent()

        val analysis = ViralHookScriptEngine.parseHookAnalysisResponse(
            rawResponse = raw,
            sourceTitle = "The Vault",
            paragraphs = listOf("Marcus opens the door."),
            config = ViralScriptConfig(narrativeTone = ScriptNarrativeTone.VIRAL_SUSPENSE),
            targetLanguage = RecapTargetLanguage.ENGLISH,
        )

        assertTrue(analysis.isAiGenerated)
        assertEquals(91, analysis.retentionScore)
        assertEquals("Elite Mystery Hook", analysis.hookStrengthLabel)
        assertEquals(3, analysis.hooks.size)
        assertEquals(HookAngleType.MYSTERY_QUESTION, analysis.hooks[0].angle)
        assertEquals("Why did Marcus lock the safe from the inside?", analysis.hooks[0].hookText)
        assertEquals("Who opened the back door? Comment below!", analysis.cliffhangerOutro)
        assertEquals(listOf("Marcus", "Elena"), analysis.detectedCharacters)
    }

    @Test
    fun prependOrApplyOpeningHook_andAppendOutro_realignsSrtCues() {
        val initial = RecapResult(
            sourceTitle = "Test Movie",
            durationMs = 30_000L,
            paragraphs = listOf(
                "Opening background scene.",
                "Middle chase sequence.",
            ),
            srtCues = listOf(
                SrtCue(1, 0L, 15_000L, "Opening background scene."),
                SrtCue(2, 15_000L, 30_000L, "Middle chase sequence."),
            ),
            srtContent = "",
            isDemoOutput = false,
            targetLanguage = RecapTargetLanguage.ENGLISH,
        )

        val withHook = ViralHookScriptEngine.prependOrApplyOpeningHook(
            result = initial,
            hookText = "What happened in those missing 3 seconds?",
        )
        assertEquals(3, withHook.paragraphs.size)
        assertEquals("What happened in those missing 3 seconds?", withHook.paragraphs.first())
        assertEquals(3, withHook.srtCues.size)
        assertTrue(withHook.srtContent.contains("What happened in those missing 3 seconds?"))

        val withOutro = ViralHookScriptEngine.appendCliffhangerOutro(
            result = withHook,
            outroText = "Follow for Part 2!",
        )
        assertEquals(4, withOutro.paragraphs.size)
        assertEquals("Follow for Part 2!", withOutro.paragraphs.last())
        assertEquals(4, withOutro.srtCues.size)
    }
}
