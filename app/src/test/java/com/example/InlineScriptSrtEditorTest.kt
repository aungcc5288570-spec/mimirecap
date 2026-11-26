package com.example

import com.example.data.AutoDisclaimerFormatter
import com.example.data.InlineScriptSrtEditorEngine
import com.example.data.SrtFormatter
import com.example.model.AutoDisclaimerConfig
import com.example.model.RecapResult
import com.example.model.SrtCue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InlineScriptSrtEditorTest {

    private fun sampleRecapResult(): RecapResult {
        val paragraphs = listOf(
            "ပထမအပိုဒ် ဇာတ်လမ်းမိတ်ဆက်။",
            "ဒုတိယအပိုဒ် အဓိကအလှည့်အပြောင်း။",
            "တတိယအပိုဒ် နိဂုံးချုပ်။",
        )
        val cues = listOf(
            SrtCue(index = 1, startMs = 0L, endMs = 4_000L, text = paragraphs[0]),
            SrtCue(index = 2, startMs = 4_150L, endMs = 8_500L, text = paragraphs[1]),
            SrtCue(index = 3, startMs = 8_650L, endMs = 13_000L, text = paragraphs[2]),
        )
        return RecapResult(
            sourceTitle = "Test Movie",
            durationMs = 13_000L,
            paragraphs = paragraphs,
            srtCues = cues,
            srtContent = SrtFormatter.renderSrt(cues),
            isDemoOutput = true,
        )
    }

    @Test
    fun `updateCueText updates both paragraph and srtContent preserving indices`() {
        val base = sampleRecapResult()
        val edited = InlineScriptSrtEditorEngine.updateCueText(
            result = base,
            index = 1,
            newText = "ပြင်ဆင်ပြီးသား ဒုတိယအပိုဒ် စာသား။",
        )

        assertEquals(3, edited.paragraphs.size)
        assertEquals("ပြင်ဆင်ပြီးသား ဒုတိယအပိုဒ် စာသား။", edited.paragraphs[1])
        assertEquals("ပြင်ဆင်ပြီးသား ဒုတိယအပိုဒ် စာသား။", edited.srtCues[1].text)
        assertTrue(edited.srtContent.contains("ပြင်ဆင်ပြီးသား ဒုတိယအပိုဒ် စာသား။"))
        assertEquals(4_150L, edited.srtCues[1].startMs)
        assertEquals(8_500L, edited.srtCues[1].endMs)
    }

    @Test
    fun `adjustCueTiming expands end and cascades following cues without overlap`() {
        val base = sampleRecapResult()
        // Cue 0 ends at 4000ms, Cue 1 starts at 4150ms. Nudging Cue 0 end +500ms -> 4500ms pushes Cue 1 & 2 smoothly.
        val edited = InlineScriptSrtEditorEngine.adjustCueTiming(
            result = base,
            index = 0,
            deltaStartMs = 0L,
            deltaEndMs = 500L,
            preventOverlap = true,
        )

        assertEquals(4_500L, edited.srtCues[0].endMs)
        assertTrue(edited.srtCues[1].startMs >= edited.srtCues[0].endMs + InlineScriptSrtEditorEngine.DEFAULT_GAP_MS)
        assertTrue(edited.srtCues[2].startMs >= edited.srtCues[1].endMs + InlineScriptSrtEditorEngine.DEFAULT_GAP_MS)
        assertTrue(edited.durationMs >= edited.srtCues.last().endMs)
    }

    @Test
    fun `adjustCueTiming enforces minimum duration and clamps below zero`() {
        val base = sampleRecapResult()
        val clampedNeg = InlineScriptSrtEditorEngine.adjustCueTiming(
            result = base,
            index = 0,
            deltaStartMs = -5_000L,
            deltaEndMs = -10_000L,
        )
        assertEquals(0L, clampedNeg.srtCues[0].startMs)
        assertEquals(InlineScriptSrtEditorEngine.MIN_CUE_DURATION_MS, clampedNeg.srtCues[0].endMs)
    }

    @Test
    fun `shiftAllCues shifts globally and clamps at zero safely`() {
        val shiftedForward = InlineScriptSrtEditorEngine.shiftAllCues(sampleRecapResult(), 1_000L)
        assertEquals(1_000L, shiftedForward.srtCues[0].startMs)
        assertEquals(5_150L, shiftedForward.srtCues[1].startMs)
        assertEquals(14_000L, shiftedForward.srtCues[2].endMs)

        // Shifting earlier than 0 should preserve relative gaps by clamping effective shift
        val clampedBack = InlineScriptSrtEditorEngine.shiftAllCues(shiftedForward, -2_000L)
        assertEquals(0L, clampedBack.srtCues[0].startMs)
        assertEquals(4_150L, clampedBack.srtCues[1].startMs)
        assertEquals(13_000L, clampedBack.srtCues[2].endMs)
    }

    @Test
    fun `insert delete and split cue maintain valid sequential numbering`() {
        val base = sampleRecapResult()
        val withInsert = InlineScriptSrtEditorEngine.insertCueAfter(base, afterIndex = 0, defaultText = "ကြားဖြတ် Cue")
        assertEquals(4, withInsert.srtCues.size)
        assertEquals("ကြားဖြတ် Cue", withInsert.paragraphs[1])
        assertEquals(listOf(1, 2, 3, 4), withInsert.srtCues.map { it.index })
        for (i in 1 until withInsert.srtCues.size) {
            assertTrue(withInsert.srtCues[i].startMs >= withInsert.srtCues[i - 1].endMs)
        }

        val withSplit = InlineScriptSrtEditorEngine.splitCueAtMidpoint(withInsert, index = 2)
        assertEquals(5, withSplit.srtCues.size)
        assertEquals(listOf(1, 2, 3, 4, 5), withSplit.srtCues.map { it.index })

        val afterDelete = InlineScriptSrtEditorEngine.deleteCueAt(withSplit, index = 1)
        assertEquals(4, afterDelete.srtCues.size)
        assertEquals(listOf(1, 2, 3, 4), afterDelete.srtCues.map { it.index })
    }

    @Test
    fun `deleteCueAt keeps at least one cue`() {
        val single = RecapResult(
            sourceTitle = "Single",
            durationMs = 5_000L,
            paragraphs = listOf("Only paragraph"),
            srtCues = listOf(SrtCue(1, 0L, 5_000L, "Only paragraph")),
            srtContent = "",
            isDemoOutput = true,
        )
        val result = InlineScriptSrtEditorEngine.deleteCueAt(single, 0)
        assertEquals(1, result.srtCues.size)
    }

    @Test
    fun `parseFlexibleTimestampMs parses seconds mmss and hhmmss formats accurately`() {
        assertEquals(12_500L, InlineScriptSrtEditorEngine.parseFlexibleTimestampMs("12.5"))
        assertEquals(12_500L, InlineScriptSrtEditorEngine.parseFlexibleTimestampMs("12.5s"))
        assertEquals(75_500L, InlineScriptSrtEditorEngine.parseFlexibleTimestampMs("01:15.5"))
        assertEquals(75_250L, InlineScriptSrtEditorEngine.parseFlexibleTimestampMs("01:15,250"))
        assertEquals(3_665_500L, InlineScriptSrtEditorEngine.parseFlexibleTimestampMs("01:01:05,500"))
        assertNull(InlineScriptSrtEditorEngine.parseFlexibleTimestampMs("-5.0"))
        assertNull(InlineScriptSrtEditorEngine.parseFlexibleTimestampMs("01:75.0"))
        assertNull(InlineScriptSrtEditorEngine.parseFlexibleTimestampMs("invalid"))
    }

    @Test
    fun `inline edits compose cleanly with AutoDisclaimerFormatter`() {
        val editedRaw = InlineScriptSrtEditorEngine.updateCueText(
            sampleRecapResult(),
            index = 0,
            newText = "Updated opener",
        )
        val config = AutoDisclaimerConfig(enabled = true, text = "Fair Use Notice")
        val finalResult = AutoDisclaimerFormatter.applyToRecapResult(editedRaw, config)

        assertEquals(4, finalResult.paragraphs.size)
        assertEquals("Updated opener", finalResult.paragraphs[0])
        assertEquals("Fair Use Notice", finalResult.paragraphs[3])
        assertEquals(4, finalResult.srtCues.size)
        assertEquals("Fair Use Notice", finalResult.srtCues.last().text)
    }
}
