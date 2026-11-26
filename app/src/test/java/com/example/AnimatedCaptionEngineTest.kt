package com.example

import com.example.data.AnimatedCaptionEngine
import com.example.model.CaptionAnimationStyle
import com.example.model.SrtCue
import com.example.model.WatermarkPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimatedCaptionEngineTest {

    @Test
    fun `tokenizeForAnimation splits English words cleanly`() {
        val tokens = AnimatedCaptionEngine.tokenizeForAnimation("Hero enters the secret vault tonight")
        assertEquals(listOf("Hero", "enters", "the", "secret", "vault", "tonight"), tokens)
    }

    @Test
    fun `tokenizeForAnimation segments unspaced Burmese sentences without breaking clusters`() {
        val burmese = "ဇာတ်လမ်းအစမှာတော့မထင်မှတ်ထားတဲ့လျှို့ဝှက်ချက်ကြီးကိုတွေ့ရှိလိုက်ရပါတယ်။"
        val tokens = AnimatedCaptionEngine.tokenizeForAnimation(burmese)
        assertTrue("Expected multi-segment Burmese tokens for animation, got $tokens", tokens.size >= 4)
        assertEquals(burmese, tokens.joinToString(separator = ""))
    }

    @Test
    fun `computeCueFrame progresses activeWordIndex monotonically across cue duration`() {
        val cue = SrtCue(
            index = 1,
            startMs = 1_000L,
            endMs = 5_000L,
            text = "One Two Three Four",
        )

        val startFrame = AnimatedCaptionEngine.computeCueFrame(cue, 1_100L, CaptionAnimationStyle.WORD_BOX)
        val midFrame = AnimatedCaptionEngine.computeCueFrame(cue, 3_100L, CaptionAnimationStyle.WORD_BOX)
        val endFrame = AnimatedCaptionEngine.computeCueFrame(cue, 4_900L, CaptionAnimationStyle.WORD_BOX)

        assertEquals(0, startFrame.activeWordIndex)
        assertEquals(2, midFrame.activeWordIndex)
        assertEquals(3, endFrame.activeWordIndex)
    }

    @Test
    fun `computeCueFrame returns inactive index for STATIC style`() {
        val cue = SrtCue(index = 1, startMs = 0L, endMs = 3_000L, text = "Hello world")
        val frame = AnimatedCaptionEngine.computeCueFrame(cue, 1_500L, CaptionAnimationStyle.STATIC)
        assertEquals(-1, frame.activeWordIndex)
        assertEquals(1.0f, frame.bounceScale)
    }

    @Test
    fun `POP_BOUNCE produces overshoot curve above 1_0 on word entry`() {
        val cue = SrtCue(index = 1, startMs = 0L, endMs = 4_000L, text = "Alpha Beta")
        // Second word starts at 2000ms, overshoot peak around 20% of 2000ms = 2440ms
        val peakFrame = AnimatedCaptionEngine.computeCueFrame(cue, 2_440L, CaptionAnimationStyle.POP_BOUNCE)
        assertEquals(1, peakFrame.activeWordIndex)
        assertTrue("Expected bounce overshoot > 1.05f, got ${peakFrame.bounceScale}", peakFrame.bounceScale > 1.05f)
    }

    @Test
    fun `computeWatermarkAnchor pins matching overlay and background corner quadrants`() {
        val topLeft = AnimatedCaptionEngine.computeWatermarkAnchor(WatermarkPosition.TOP_LEFT)
        assertEquals(-1f, topLeft.overlayAnchorX)
        assertEquals(1f, topLeft.overlayAnchorY)
        assertTrue(topLeft.backgroundAnchorX < 0f && topLeft.backgroundAnchorY > 0f)

        val bottomRight = AnimatedCaptionEngine.computeWatermarkAnchor(WatermarkPosition.BOTTOM_RIGHT)
        assertEquals(1f, bottomRight.overlayAnchorX)
        assertEquals(-1f, bottomRight.overlayAnchorY)
        assertTrue(bottomRight.backgroundAnchorX > 0f && bottomRight.backgroundAnchorY < 0f)
    }
}
