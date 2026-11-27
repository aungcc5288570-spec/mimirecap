package com.example

import com.example.data.AutoHighlightEngine
import com.example.model.AudioEnergyBucket
import com.example.model.HighlightCategory
import com.example.model.HighlightClipLength
import com.example.model.SrtCue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class AutoHighlightEngineTest {

    @Test
    fun `detectHighlights ranks high audio plus twist climax first and avoids duplicates`() {
        val totalMs = 180_000L // 3 minutes
        val cues = listOf(
            SrtCue(1, 5_000L, 12_000L, "မြို့ထဲမှာ ပုံမှန်အတိုင်း မနက်ခင်းစတင်ခဲ့ပါတယ်။"),
            SrtCue(2, 45_000L, 53_000L, "သူတို့နှစ်ယောက် စားသောက်ဆိုင်မှာ စကားပြောနေကြပါတယ်။"),
            SrtCue(3, 92_000L, 100_000L, "ထင်မှတ်မထားတဲ့ လျှို့ဝှက်ချက်နဲ့ သစ္စာဖောက်မှု ပေါ်ထွက်လာပါပြီ!"),
            SrtCue(4, 96_000L, 104_000L, "အကြီးဆုံး တိုက်ပွဲနဲ့ ပေါက်ကွဲမှု စတင်ဖြစ်ပွားနေပါပြီ!"),
            SrtCue(5, 145_000L, 155_000L, "နောက်ဆုံးအဆုံးသတ် ထိပ်တိုက်တွေ့ဆုံမှု ပြီးဆုံးသွားပါတယ်။"),
        )
        val audioBuckets = listOf(
            AudioEnergyBucket(0L, 30_000L, 0.25f),
            AudioEnergyBucket(30_000L, 60_000L, 0.20f),
            AudioEnergyBucket(90_000L, 120_000L, 0.98f),
            AudioEnergyBucket(140_000L, 170_000L, 0.84f),
        )

        val moments = AutoHighlightEngine.detectHighlights(
            cues = cues,
            paragraphs = emptyList(),
            totalDurationMs = totalMs,
            audioBuckets = audioBuckets,
            clipLength = HighlightClipLength.REELS_30S,
            maxCount = 4,
        )

        assertTrue(moments.isNotEmpty())
        val top = moments.first()
        assertEquals(1, top.rank)
        assertTrue("Top highlight should hit the ~92s twist/explosion peak, got ${top.startMs}", top.startMs in 70_000L..100_000L)
        assertTrue("Expected high score >= 75 for climax peak, got ${top.score}", top.score >= 75)
        assertTrue(top.category == HighlightCategory.PLOT_TWIST || top.category == HighlightCategory.ACTION_PEAK)

        // Verify non-overlapping minimum separation across picked highlights
        for (i in moments.indices) {
            for (j in i + 1 until moments.size) {
                val midA = (moments[i].startMs + moments[i].endMs) / 2L
                val midB = (moments[j].startMs + moments[j].endMs) / 2L
                assertTrue("Highlights $i and $j overlap too closely", abs(midA - midB) >= 15_000L)
            }
        }
    }

    @Test
    fun `buildTimelineClipsFromHighlights exports chronological clips and rebased captions`() {
        val cues = listOf(
            SrtCue(1, 10_000L, 14_000L, "Opening hook cue"),
            SrtCue(2, 120_000L, 126_000L, "Final showdown climax twist!"),
        )
        val moments = AutoHighlightEngine.detectHighlights(
            cues = cues,
            paragraphs = emptyList(),
            totalDurationMs = 150_000L,
            audioBuckets = emptyList(),
            clipLength = HighlightClipLength.SHORT_15S,
            maxCount = 2,
        )

        val clips = AutoHighlightEngine.buildTimelineClipsFromHighlights(
            sourceUri = null,
            moments = moments,
        )

        assertEquals(moments.count { it.isSelected }, clips.size)
        for (idx in 1 until clips.size) {
            assertTrue(clips[idx].sourceStartMs >= clips[idx - 1].sourceStartMs)
        }

        val rebased = AutoHighlightEngine.rebaseCuesForSelectedHighlights(cues, moments)
        assertTrue(rebased.isNotEmpty())
        assertEquals(1, rebased.first().index)
        assertTrue(rebased.first().startMs >= 0L)
    }
}
