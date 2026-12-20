package com.example

import com.example.model.SrtCue
import com.example.model.VoiceBatchStudioState
import com.example.model.VoiceCueGenStatus
import com.example.model.VoiceCueItemState
import com.example.model.formatVoiceCueRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceBatchStudioModelsTest {

    private fun makeItems(count: Int): List<VoiceCueItemState> =
        (0 until count).map { idx ->
            val start = idx * 9_000L
            VoiceCueItemState(
                index = idx,
                cue = SrtCue(
                    index = idx + 1,
                    startMs = start,
                    endMs = start + 9_000L,
                    text = "စာကြောင်း ${idx + 1}",
                ),
            )
        }

    @Test
    fun pagination_204CuesAt12PerPage_has17Pages() {
        val state = VoiceBatchStudioState(
            isOpen = true,
            items = makeItems(204),
            currentPage = 1,
            pageSize = 12,
        )
        assertEquals(204, state.totalCount)
        assertEquals(17, state.totalPages)
        assertEquals(12, state.pageItems.size)
        assertEquals(0, state.pageItems.first().index)
        assertEquals(11, state.pageItems.last().index)

        val lastPage = state.copy(currentPage = 17)
        assertEquals(12, lastPage.pageItems.size)
        assertEquals(192, lastPage.pageItems.first().index)
        assertEquals(203, lastPage.pageItems.last().index)

        val clamped = state.copy(currentPage = 999)
        assertEquals(17, clamped.safeCurrentPage)
    }

    @Test
    fun progressAndCompletionCounts_reflectReadyItemsOnly() {
        val base = makeItems(4).mapIndexed { idx, item ->
            when (idx) {
                0, 2 -> item.copy(status = VoiceCueGenStatus.READY, audioFilePath = "/tmp/cue_$idx.wav")
                1 -> item.copy(status = VoiceCueGenStatus.READY, audioFilePath = null) // missing path not counted
                else -> item.copy(status = VoiceCueGenStatus.ERROR, errorMessage = "network")
            }
        }
        val state = VoiceBatchStudioState(items = base)
        assertEquals(2, state.completedCount)
        assertEquals(1, state.failedCount)
        assertEquals(0.5f, state.progressFraction, 0.001f)
        assertTrue(state.hasAnyReady)
        assertFalse(state.allCompleted)
        assertEquals(1, state.firstIncompletePage)
    }

    @Test
    fun applyCueTextEdit_invalidatesAudioOnlyWhenTextChanges() {
        val items = listOf(
            VoiceCueItemState(
                index = 0,
                cue = SrtCue(index = 1, startMs = 0L, endMs = 9_000L, text = "မူရင်းစာသား"),
                status = VoiceCueGenStatus.READY,
                audioFilePath = "/tmp/cue_0.wav",
                mp3FilePath = "/tmp/cue_0.mp3",
                durationMs = 4_200L,
            ),
        )
        val readyState = VoiceBatchStudioState(
            items = items,
            mergedWavPath = "/tmp/merged.wav",
            editingCueIndex = 0,
        )

        val unchanged = readyState.applyCueTextEdit(0, "  မူရင်းစာသား  ")
        assertEquals(VoiceCueGenStatus.READY, unchanged.items[0].status)
        assertEquals("/tmp/cue_0.wav", unchanged.items[0].audioFilePath)
        assertEquals("/tmp/merged.wav", unchanged.mergedWavPath)
        assertNull(unchanged.editingCueIndex)

        val changed = readyState.applyCueTextEdit(0, "ပြင်ထားသောစာသား")
        assertEquals("ပြင်ထားသောစာသား", changed.items[0].cue.text)
        assertEquals(VoiceCueGenStatus.IDLE, changed.items[0].status)
        assertNull(changed.items[0].audioFilePath)
        assertNull(changed.items[0].mp3FilePath)
        assertNull(changed.items[0].durationMs)
        assertNull(changed.mergedWavPath)
        assertNull(changed.editingCueIndex)
    }

    @Test
    fun formatVoiceCueRange_formatsMinutesAndHoursCleanly() {
        assertEquals("00:00–00:09", formatVoiceCueRange(0L, 9_000L))
        assertEquals("09:50–10:00", formatVoiceCueRange(590_000L, 600_000L))
        assertEquals("1:20:00–1:30:00", formatVoiceCueRange(4_800_000L, 5_400_000L))
    }

    @Test
    fun progressPercent_andDubbingMode_workCorrectly() {
        val items = makeItems(4).mapIndexed { idx, item ->
            if (idx < 3) item.copy(status = VoiceCueGenStatus.READY, audioFilePath = "/tmp/$idx.wav")
            else item
        }
        val defaultState = VoiceBatchStudioState(items = items)
        assertFalse(defaultState.isDubbingMode)
        assertEquals(75, defaultState.progressPercent)

        val dubbingState = defaultState.copy(isDubbingMode = true)
        assertTrue(dubbingState.isDubbingMode)
        assertEquals(75, dubbingState.progressPercent)
    }
}
