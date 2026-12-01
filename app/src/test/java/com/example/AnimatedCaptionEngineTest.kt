package com.example

import com.example.data.AnimatedCaptionEngine
import com.example.model.CapCutCaptionPreset
import com.example.model.CaptionAnimationStyle
import com.example.model.CaptionPhraseGrouping
import com.example.model.SrtCue
import com.example.model.SubtitleStyleConfig
import com.example.model.WatermarkPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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
        // Second word starts around 2078ms, overshoot peak around 2440ms
        val peakFrame = AnimatedCaptionEngine.computeCueFrame(cue, 2_440L, CaptionAnimationStyle.POP_BOUNCE)
        assertEquals(1, peakFrame.activeWordIndex)
        assertTrue("Expected bounce overshoot > 1.05f, got ${peakFrame.bounceScale}", peakFrame.bounceScale > 1.05f)
    }

    @Test
    fun `HORMOZI_PUNCH and WORD_REVEAL emit slide offset and custom bounce peak on entry`() {
        val cue = SrtCue(index = 1, startMs = 0L, endMs = 4_000L, text = "Watch This Scene Now")
        val hormoziFrame = AnimatedCaptionEngine.computeCueFrame(
            cue = cue,
            timeMs = 150L,
            style = CaptionAnimationStyle.HORMOZI_PUNCH,
            phraseGrouping = CaptionPhraseGrouping.PUNCH_2_WORDS,
            highlightScaleMultiplier = 1.28f,
        )
        assertEquals(0, hormoziFrame.activeWordIndex)
        assertTrue("Expected Hormozi overshoot > 1.05f, got ${hormoziFrame.bounceScale}", hormoziFrame.bounceScale > 1.05f)
        assertTrue("Expected slide-up entry offset > 0f, got ${hormoziFrame.slideOffsetFraction}", hormoziFrame.slideOffsetFraction > 0f)

        val revealFrame = AnimatedCaptionEngine.computeCueFrame(
            cue = cue,
            timeMs = 50L,
            style = CaptionAnimationStyle.WORD_REVEAL,
        )
        assertTrue("Expected WORD_REVEAL slide offset > 0f, got ${revealFrame.slideOffsetFraction}", revealFrame.slideOffsetFraction > 0f)
    }

    @Test
    fun `phrase grouping slices words into rolling CapCut windows with matching local active index`() {
        val cue = SrtCue(
            index = 1,
            startMs = 0L,
            endMs = 5_000L,
            text = "One Two Three Four Five",
        )
        val lateFrame2 = AnimatedCaptionEngine.computeCueFrame(
            cue = cue,
            timeMs = 3_500L,
            style = CaptionAnimationStyle.HORMOZI_PUNCH,
            phraseGrouping = CaptionPhraseGrouping.PUNCH_2_WORDS,
        )
        assertEquals(listOf("Three", "Four"), lateFrame2.visibleWords)
        assertEquals(1, lateFrame2.visibleActiveWordIndex)
        assertEquals(1, lateFrame2.chunkIndex)
        assertEquals(3, lateFrame2.totalChunks)

        val singleWordFrame = AnimatedCaptionEngine.computeCueFrame(
            cue = cue,
            timeMs = 4_500L,
            style = CaptionAnimationStyle.HORMOZI_PUNCH,
            phraseGrouping = CaptionPhraseGrouping.SINGLE_WORD,
        )
        assertEquals(listOf("Five"), singleWordFrame.visibleWords)
        assertEquals(0, singleWordFrame.visibleActiveWordIndex)
        assertEquals(5, singleWordFrame.totalChunks)
    }

    @Test
    fun `formatWordForDisplay uppercases Latin text while keeping Burmese script intact`() {
        val mixed = "ဒီအခန်းမှာ Watch This Now!"
        assertEquals("ဒီအခန်းမှာ WATCH THIS NOW!", AnimatedCaptionEngine.formatWordForDisplay(mixed, true))
        assertEquals(mixed, AnimatedCaptionEngine.formatWordForDisplay(mixed, false))
    }

    @Test
    fun `applyCapCutPreset configures all viral styles cleanly`() {
        val base = SubtitleStyleConfig()

        val hormozi = AnimatedCaptionEngine.applyCapCutPreset(base, CapCutCaptionPreset.HORMOZI_GOLD)
        assertEquals(CaptionAnimationStyle.HORMOZI_PUNCH, hormozi.captionAnimation)
        assertEquals(CaptionPhraseGrouping.PUNCH_3_WORDS, hormozi.phraseGrouping)
        assertEquals(0xFFFFEA00L, hormozi.highlightColorArgb)
        assertTrue(hormozi.emphasizeUppercaseEnglish)

        val purpleBox = AnimatedCaptionEngine.applyCapCutPreset(base, CapCutCaptionPreset.CAPCUT_PURPLE_BOX)
        assertEquals(CaptionAnimationStyle.WORD_BOX, purpleBox.captionAnimation)
        assertEquals(CaptionPhraseGrouping.PUNCH_2_WORDS, purpleBox.phraseGrouping)

        val viralReveal = AnimatedCaptionEngine.applyCapCutPreset(base, CapCutCaptionPreset.VIRAL_REVEAL)
        assertEquals(CaptionAnimationStyle.WORD_REVEAL, viralReveal.captionAnimation)
        assertTrue(viralReveal.emphasizeUppercaseEnglish)

        val neon = AnimatedCaptionEngine.applyCapCutPreset(base, CapCutCaptionPreset.TIKTOK_NEON)
        assertEquals(CaptionAnimationStyle.KARAOKE_GLOW, neon.captionAnimation)
        assertEquals(0xFF22D3EEL, neon.highlightColorArgb)

        val classic = AnimatedCaptionEngine.applyCapCutPreset(hormozi, CapCutCaptionPreset.MYANMAR_CLASSIC)
        assertEquals(CaptionAnimationStyle.STATIC, classic.captionAnimation)
        assertEquals(CaptionPhraseGrouping.FULL_CUE, classic.phraseGrouping)
    }

    @Test
    fun `computeExportCacheKey distinguishes phrase grouping and uppercase flags`() {
        val cue = SrtCue(index = 0, startMs = 0L, endMs = 2_000L, text = "Hello World")
        val frame = AnimatedCaptionEngine.computeCueFrame(cue, 500L, CaptionAnimationStyle.HORMOZI_PUNCH)

        val keyLower = AnimatedCaptionEngine.computeExportCacheKey(
            cueIndex = 0,
            frame = frame,
            style = CaptionAnimationStyle.HORMOZI_PUNCH,
            phraseGrouping = CaptionPhraseGrouping.PUNCH_3_WORDS,
            uppercaseEnglish = false,
        )
        val keyUpper = AnimatedCaptionEngine.computeExportCacheKey(
            cueIndex = 0,
            frame = frame,
            style = CaptionAnimationStyle.HORMOZI_PUNCH,
            phraseGrouping = CaptionPhraseGrouping.PUNCH_3_WORDS,
            uppercaseEnglish = true,
        )
        assertNotEquals(keyLower, keyUpper)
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

    @Test
    fun `normalizeSingleLineText collapses multi-line subtitle cues onto one line`() {
        val multiline = "  ဒီနေ့ညမှာ\nမထင်မှတ်ထားတဲ့\r\n  အဖြစ်အပျက်ကြီး\tဖြစ်သွားပါတယ်  "
        assertEquals(
            "ဒီနေ့ညမှာ မထင်မှတ်ထားတဲ့ အဖြစ်အပျက်ကြီး ဖြစ်သွားပါတယ်",
            AnimatedCaptionEngine.normalizeSingleLineText(multiline),
        )
    }

    @Test
    fun `computeAutoFitTextSize keeps desired size when text fits and shrinks long text cleanly`() {
        val fits = AnimatedCaptionEngine.computeAutoFitTextSize(
            desiredSize = 20f,
            minSize = 8f,
            availableWidth = 900f,
            measuredWidthAtDesired = 500f,
        )
        assertEquals(20f, fits, 0.01f)

        val shrunk = AnimatedCaptionEngine.computeAutoFitTextSize(
            desiredSize = 20f,
            minSize = 8f,
            availableWidth = 500f,
            measuredWidthAtDesired = 1000f,
            safetyFactor = 1.0f,
        )
        assertEquals(10f, shrunk, 0.01f)

        val clampedMin = AnimatedCaptionEngine.computeAutoFitTextSize(
            desiredSize = 20f,
            minSize = 9f,
            availableWidth = 200f,
            measuredWidthAtDesired = 2000f,
        )
        assertEquals(9f, clampedMin, 0.01f)
    }

    @Test
    fun `default SubtitleStyleConfig uses full-width dark rounded bar at bottom 25 percent`() {
        val defaults = SubtitleStyleConfig()
        assertTrue(AnimatedCaptionEngine.SUBTITLE_BAR_WIDTH_FRACTION in 0.92f..0.96f)
        assertEquals(0xB8000000L, defaults.backgroundColorArgb)
        assertEquals(0xFFFFFFFFL, defaults.textColorArgb)
        assertEquals(0xFF000000L, defaults.borderColorArgb)
        assertTrue(defaults.borderSizePx >= 2.0f)
        assertEquals(0.75f, defaults.verticalPositionFraction, 0.001f)
        assertEquals(0.50f, defaults.horizontalPositionFraction, 0.001f)
    }
}


