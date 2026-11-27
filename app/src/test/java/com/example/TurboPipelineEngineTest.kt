package com.example

import com.example.data.FastMp4KeyframeCutter
import com.example.data.PcmWavUtils
import com.example.data.VadAudioTrimmer
import com.example.model.AutoDisclaimerConfig
import com.example.model.BgmMixerConfig
import com.example.model.CopyrightShieldConfig
import com.example.model.CropSpec
import com.example.model.HardsubMaskConfig
import com.example.model.RecapRequest
import com.example.model.RecapSpeedPreset
import com.example.model.SrtCue
import com.example.model.TimelineClip
import com.example.model.TimelineEditorState
import com.example.model.TurboPipelineConfig
import com.example.model.WatermarkConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.sin

class TurboPipelineEngineTest {

    private fun generateTone(sampleRate: Int, durationMs: Int, amplitude: Int = 6_000): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        return ShortArray(count) { idx ->
            val angle = 2.0 * Math.PI * 440.0 * idx / sampleRate
            (sin(angle) * amplitude).toInt().toShort()
        }
    }

    @Test
    fun `vad trimmer strips long silent dead air while keeping speech`() {
        val sampleRate = 12_000
        val speechA = generateTone(sampleRate, 1_000)
        val deadSilence = ShortArray((sampleRate * 3_000) / 1000) // 3 seconds dead air
        val speechB = generateTone(sampleRate, 1_000)
        val combined = speechA + deadSilence + speechB

        val (trimmed, stats) = VadAudioTrimmer.trimSilenceFromMonoPcm(combined, sampleRate)

        assertTrue("Expected compacted PCM shorter than original", trimmed.size < combined.size)
        assertTrue("Expected significant silence savings >= 35%", stats.savedPercent >= 35)
        assertTrue("Expected at least 1 trimmed silence region", stats.trimmedSilenceRegions >= 1)
        assertEquals(5_000L, stats.originalDurationMs)
        assertTrue(stats.keptDurationMs in 1_800L..3_200L)
    }

    @Test
    fun `vad trimmer preserves short natural pauses between spoken words`() {
        val sampleRate = 12_000
        val speechA = generateTone(sampleRate, 800)
        val shortPause = ShortArray((sampleRate * 250) / 1000) // 250ms short pause
        val speechB = generateTone(sampleRate, 800)
        val combined = speechA + shortPause + speechB

        val (trimmed, stats) = VadAudioTrimmer.trimSilenceFromMonoPcm(combined, sampleRate)

        assertEquals(combined.size, trimmed.size)
        assertEquals(0, stats.savedPercent)
        assertEquals(0, stats.trimmedSilenceRegions)
    }

    @Test
    fun `vad trimmer safety net leaves ultra quiet track untouched`() {
        val sampleRate = 12_000
        val quietTrack = ShortArray(sampleRate * 4) { 20 } // very faint background noise

        val (trimmed, stats) = VadAudioTrimmer.trimSilenceFromMonoPcm(quietTrack, sampleRate)

        assertEquals(quietTrack.size, trimmed.size)
        assertEquals(0, stats.savedPercent)
    }

    @Test
    fun `vad trimmer compacts real wav file in place`() {
        val sampleRate = 12_000
        val speech = generateTone(sampleRate, 1_200)
        val silence = ShortArray(sampleRate * 3)
        val wavFile = File.createTempFile("vad_test_", ".wav")
        try {
            PcmWavUtils.writeWavFile(wavFile, speech + silence + speech, sampleRate)
            val originalBytes = wavFile.length()

            val stats = VadAudioTrimmer.trimSilenceWavFileInPlace(wavFile)
            assertNotNull(stats)
            assertTrue("Expected smaller compacted WAV file", wavFile.length() < originalBytes)
            assertTrue(stats!!.savedPercent >= 30)
        } finally {
            wavFile.delete()
        }
    }

    @Test
    fun `fast cut predicate permits clean video and disables on visual effects`() {
        assertTrue(
            FastMp4KeyframeCutter.canFastCutParts(
                clipCount = 2,
                allSameUri = true,
                allNormalSpeed = true,
                hasSubtitles = false,
                disclaimerEnabled = false,
                watermarkEnabled = false,
                hardsubMaskEnabled = false,
                bgmEnabled = false,
                shieldEnabled = false,
                hasCropOrZoom = false,
            )
        )

        assertFalse(
            FastMp4KeyframeCutter.canFastCutParts(
                clipCount = 2,
                allSameUri = true,
                allNormalSpeed = true,
                hasSubtitles = false,
                disclaimerEnabled = true,
                watermarkEnabled = false,
                hardsubMaskEnabled = false,
                bgmEnabled = false,
                shieldEnabled = false,
                hasCropOrZoom = false,
            )
        )

        assertFalse(
            FastMp4KeyframeCutter.canFastCutParts(
                clipCount = 2,
                allSameUri = true,
                allNormalSpeed = true,
                hasSubtitles = false,
                disclaimerEnabled = false,
                watermarkEnabled = false,
                hardsubMaskEnabled = false,
                bgmEnabled = false,
                shieldEnabled = true,
                hasCropOrZoom = false,
            )
        )

        val stateWithShield = TimelineEditorState(
            clips = listOf(TimelineClip("1", "Part 1", null, 0L, 5_000L)),
            subtitleCues = emptyList(),
            disclaimerConfig = AutoDisclaimerConfig(enabled = false),
            watermarkConfig = WatermarkConfig(enabled = false),
            hardsubMask = HardsubMaskConfig(enabled = false),
            bgmConfig = BgmMixerConfig(enabled = false),
            copyrightShield = CopyrightShieldConfig(enabled = true),
            cropSpec = CropSpec(),
        )
        assertFalse(FastMp4KeyframeCutter.shouldUseFastCopyCut(stateWithShield))

        val stateWithSubs = TimelineEditorState(
            clips = listOf(TimelineClip("1", "Part 1", null, 0L, 5_000L)),
            subtitleCues = listOf(SrtCue(1, 0L, 1_000L, "Hello")),
            disclaimerConfig = AutoDisclaimerConfig(enabled = false),
        )
        assertFalse(FastMp4KeyframeCutter.shouldUseFastCopyCut(stateWithSubs))
    }

    @Test
    fun `turbo config presets and request extraction behave as expected`() {
        val defaultCfg = TurboPipelineConfig()
        assertEquals(RecapSpeedPreset.TURBO_3X, defaultCfg.speedPreset)
        assertEquals(3, defaultCfg.speedPreset.maxParallelWorkers)
        assertTrue(defaultCfg.isParallelEnabled)
        assertTrue(defaultCfg.enableVadSilenceSkip)
        assertTrue(defaultCfg.enableFastKeyframeCut)
        assertTrue(defaultCfg.enableParallelNeuralTts)

        val balanced = TurboPipelineConfig(speedPreset = RecapSpeedPreset.BALANCED)
        assertEquals(1, balanced.speedPreset.maxParallelWorkers)
        assertFalse(balanced.isParallelEnabled)

        val ultra = TurboPipelineConfig(speedPreset = RecapSpeedPreset.ULTRA_4X)
        assertEquals(4, ultra.speedPreset.maxParallelWorkers)
        assertTrue(ultra.isParallelEnabled)

        val req = RecapRequest.TextInput(
            text = "Sample script",
            turboConfig = ultra,
        )
        assertEquals(ultra, VadAudioTrimmer.extractConfig(req))
    }
}
