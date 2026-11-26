package com.example

import com.example.data.BgmMixerEngine
import com.example.model.BgmMixerConfig
import com.example.model.BgmMoodPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

class BgmMixerEngineTest {

    @Test
    fun synthesizeMoodBgmPcm_generatesNonSilentSmoothLoopForAllPresets() {
        val sampleRate = 16_000
        val durationMs = 4_000L
        val expectedSamples = 64_000

        listOf(
            BgmMoodPreset.SUSPENSE_PULSE,
            BgmMoodPreset.LOFI_CHILL,
            BgmMoodPreset.EPIC_DRAMA,
            BgmMoodPreset.ACTION_DRIVE,
        ).forEach { preset ->
            val pcm = BgmMixerEngine.synthesizeMoodBgmPcm(
                preset = preset,
                durationMs = durationMs,
                sampleRate = sampleRate,
            )
            assertEquals("Sample count mismatch for $preset", expectedSamples, pcm.size)
            val maxPeak = pcm.maxOf { abs(it.toInt()) }
            assertTrue("Expected audible signal for $preset, peak=$maxPeak", maxPeak > 1_000)
            // Soft boundary edges avoid loop clicks
            assertTrue("Expected soft loop start edge", abs(pcm.first().toInt()) < 400)
            assertTrue("Expected soft loop end edge", abs(pcm.last().toInt()) < 400)
        }
    }

    @Test
    fun tileOrTrimBgmPcm_handlesLoopAndNonLoopModesCorrectly() {
        val sampleRate = 16_000
        val loopBed = ShortArray(8_000) { 4_000 }
        val tiledLoop = BgmMixerEngine.tileOrTrimBgmPcm(
            bgmMono = loopBed,
            targetSamples = 20_000,
            sampleRate = sampleRate,
            loop = true,
        )
        assertEquals(20_000, tiledLoop.size)
        // Mid-point of second repetition stays loud
        assertTrue(abs(tiledLoop[12_000].toInt()) > 3_500)

        val nonLooped = BgmMixerEngine.tileOrTrimBgmPcm(
            bgmMono = loopBed,
            targetSamples = 20_000,
            sampleRate = sampleRate,
            loop = false,
        )
        assertEquals(20_000, nonLooped.size)
        // Past the 8_000-sample bed, non-looped audio remains silent
        assertEquals(0, nonLooped[15_000].toInt())
    }

    @Test
    fun detectSpeechEnvelopeWindows_separatesSpeechBurstsFromSilence() {
        val sampleRate = 16_000
        val totalSamples = sampleRate * 4 // 4 seconds
        val voice = ShortArray(totalSamples) { i ->
            val tSec = i.toDouble() / sampleRate
            // Speak between 1.0s and 2.2s
            if (tSec in 1.0..2.2) {
                (sin(2.0 * PI * 320.0 * tSec) * 14_000.0).roundToInt().toShort()
            } else {
                0
            }
        }

        val windows = BgmMixerEngine.detectSpeechEnvelopeWindows(voice, sampleRate)
        assertEquals(1, windows.size)
        val range = windows.first()
        assertTrue("Window start should be near 920..1050ms, was ${range.first}", range.first in 850L..1050L)
        assertTrue("Window end should exceed 2200ms, was ${range.last}", range.last >= 2200L)
    }

    @Test
    fun computeBgmSampleGain_appliesFadeAndAutoDuckingInsideSpeechWindows() {
        val sampleRate = 16_000
        val totalSamples = sampleRate * 6 // 6 seconds
        val config = BgmMixerConfig(
            enabled = true,
            bgmVolume = 0.50f,
            autoDuckEnabled = true,
            duckedBgmScale = 0.20f, // 0.10 effective gain inside window
            fadeInMs = 500L,
            fadeOutMs = 500L,
            duckRampMs = 150L,
        )
        // Speech window from 2.0s to 3.5s
        val speechWindow = listOf((2 * sampleRate)..(3.5 * sampleRate).roundToInt())

        // Start sample = 0 -> fade-in gain should be 0
        val gainStart = BgmMixerEngine.computeBgmSampleGain(0, totalSamples, sampleRate, speechWindow, config)
        assertEquals(0f, gainStart, 0.001f)

        // At 1.0s (outside fade & outside speech window) -> full bgmVolume = 0.50
        val gainOutside = BgmMixerEngine.computeBgmSampleGain(sampleRate, totalSamples, sampleRate, speechWindow, config)
        assertEquals(0.50f, gainOutside, 0.02f)

        // At 2.75s (inside speech window) -> ducked gain = 0.50 * 0.20 = 0.10
        val gainDucked = BgmMixerEngine.computeBgmSampleGain((2.75 * sampleRate).roundToInt(), totalSamples, sampleRate, speechWindow, config)
        assertEquals(0.10f, gainDucked, 0.01f)
        assertTrue("Ducked BGM gain must be lower than normal gain", gainDucked < gainOutside)
    }

    @Test
    fun mixAudioTracksWithBgm_attenuatesBgmUnderSpeechWhilePreservingVoice() {
        val sampleRate = 16_000
        val totalSamples = sampleRate * 4 // 4 seconds
        val constantBgm = ShortArray(totalSamples) { 10_000 }
        // Voice speaks cleanly between 1.5s and 2.5s
        val voicePcm = ShortArray(totalSamples) { idx ->
            val t = idx.toDouble() / sampleRate
            if (t in 1.5..2.5) 8_000 else 0
        }
        val config = BgmMixerConfig(
            enabled = true,
            bgmVolume = 0.40f,
            autoDuckEnabled = true,
            duckedBgmScale = 0.25f, // 0.10 effective gain inside cue -> 1_000 contribution vs 4_000 outside
            fadeInMs = 0L,
            fadeOutMs = 0L,
            duckRampMs = 100L,
        )

        val mixed = BgmMixerEngine.mixAudioTracksWithBgm(
            primaryAudioPcm = null,
            voiceOverPcm = voicePcm,
            bgmMonoPcm = constantBgm,
            sampleRate = sampleRate,
            activeSpeechWindowsMs = listOf(1_500L..2_500L),
            bgmConfig = config,
            voiceGain = 1.0f,
        )

        assertEquals(totalSamples, mixed.size)
        // At 0.5s (no voice): expected = 10_000 * 0.40 = 4_000
        assertEquals(4_000, mixed[sampleRate / 2].toInt())
        // At 2.0s (voice active = 8_000, ducked BGM = 10_000 * 0.10 = 1_000): expected = 9_000
        assertEquals(9_000, mixed[sampleRate * 2].toInt())
    }
}
