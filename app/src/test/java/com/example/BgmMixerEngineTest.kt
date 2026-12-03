package com.example

import com.example.data.BgmMixerEngine
import com.example.model.BgmMixerConfig
import com.example.model.BgmMoodPreset
import com.example.model.OriginalAudioEnvelopeConfig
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

        val presetsToTest = BgmMoodPreset.entries.filter { it != BgmMoodPreset.CUSTOM_FILE }
        val waveforms = mutableMapOf<BgmMoodPreset, ShortArray>()

        presetsToTest.forEach { preset ->
            val pcm = BgmMixerEngine.synthesizeMoodBgmPcm(
                preset = preset,
                durationMs = durationMs,
                sampleRate = sampleRate,
            )
            waveforms[preset] = pcm
            assertEquals("Sample count mismatch for $preset", expectedSamples, pcm.size)
            val maxPeak = pcm.maxOf { abs(it.toInt()) }
            assertTrue("Expected audible signal for $preset, peak=$maxPeak", maxPeak > 1_000)
            // Soft boundary edges avoid loop clicks
            assertTrue("Expected soft loop start edge", abs(pcm.first().toInt()) < 400)
            assertTrue("Expected soft loop end edge", abs(pcm.last().toInt()) < 400)
        }

        // Verify distinct mood signatures between new presets
        val romance = waveforms[BgmMoodPreset.ROMANCE_PIANO]!!
        val horror = waveforms[BgmMoodPreset.HORROR_DARK]!!
        val avgDiff = romance.indices.sumOf { abs(romance[it] - horror[it]).toLong() } / romance.size.toDouble()
        assertTrue("Expected ROMANCE_PIANO and HORROR_DARK waveforms to differ, avgDiff=$avgDiff", avgDiff > 300.0)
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

    @Test
    fun computeOriginalBackgroundGainAtMs_ducksDuringSpeechAndSmoothlyBoostsInGapsAndEnd() {
        val windows = BgmMixerEngine.mergeAndPadWindows(
            windows = listOf(1_000L..2_000L),
            padMs = 60L,
        ) // 940..2060ms
        val config = OriginalAudioEnvelopeConfig(
            duckOriginalAudio = true,
            duckedOriginalGain = 0.20f,
            backgroundBoostEnabled = true,
            backgroundBoostGain = 0.85f,
            fadeTransitionMs = 400L,
        )

        // Initial gap well before fade-down -> full target boost 0.85
        assertEquals(0.85f, BgmMixerEngine.computeOriginalBackgroundGainAtMs(200L, windows, config), 0.001f)

        // Pre-speech fade-down (540ms..940ms) is strictly monotonically decreasing
        val fadeDownEarly = BgmMixerEngine.computeOriginalBackgroundGainAtMs(640L, windows, config)
        val fadeDownLate = BgmMixerEngine.computeOriginalBackgroundGainAtMs(840L, windows, config)
        assertTrue(fadeDownEarly in 0.21f..0.84f)
        assertTrue(fadeDownLate in 0.21f..0.84f)
        assertTrue("Expected smooth monotonic fade down: $fadeDownEarly > $fadeDownLate", fadeDownEarly > fadeDownLate)

        // Inside speech -> ducked 0.20
        assertEquals(0.20f, BgmMixerEngine.computeOriginalBackgroundGainAtMs(1_500L, windows, config), 0.001f)

        // Post-speech fade-up to end (2060ms..2460ms) is strictly monotonically increasing
        val fadeUpEarly = BgmMixerEngine.computeOriginalBackgroundGainAtMs(2_160L, windows, config)
        val fadeUpMid = BgmMixerEngine.computeOriginalBackgroundGainAtMs(2_260L, windows, config)
        val fadeUpLate = BgmMixerEngine.computeOriginalBackgroundGainAtMs(2_360L, windows, config)
        assertTrue(fadeUpEarly in 0.21f..0.84f)
        assertTrue(fadeUpMid in 0.21f..0.84f)
        assertTrue(fadeUpLate in 0.21f..0.84f)
        assertTrue("Expected smooth monotonic fade up", fadeUpEarly < fadeUpMid && fadeUpMid < fadeUpLate)

        // Video end tail remains boosted at 0.85 all the way to the end
        assertEquals(0.85f, BgmMixerEngine.computeOriginalBackgroundGainAtMs(3_000L, windows, config), 0.001f)
        assertEquals(0.85f, BgmMixerEngine.computeOriginalBackgroundGainAtMs(12_000L, windows, config), 0.001f)
    }

    @Test
    fun computeOriginalBackgroundGainAtMs_keepsDuckedWhenBoostDisabled() {
        val windows = listOf(1_000L..2_000L)
        val config = OriginalAudioEnvelopeConfig(
            duckOriginalAudio = true,
            duckedOriginalGain = 0.15f,
            backgroundBoostEnabled = false,
            backgroundBoostGain = 0.95f,
            fadeTransitionMs = 300L,
        )

        assertEquals(0.15f, BgmMixerEngine.computeOriginalBackgroundGainAtMs(300L, windows, config), 0.001f)
        assertEquals(0.15f, BgmMixerEngine.computeOriginalBackgroundGainAtMs(1_500L, windows, config), 0.001f)
        assertEquals(0.15f, BgmMixerEngine.computeOriginalBackgroundGainAtMs(5_000L, windows, config), 0.001f)
    }

    @Test
    fun mixAudioTracksWithBgm_appliesSmoothBackgroundBoostToEndEvenWhenBgmDisabled() {
        val sampleRate = 16_000
        val totalSamples = sampleRate * 4 // 4 seconds
        val primaryPcm = ShortArray(totalSamples) { 10_000 }
        val voicePcm = ShortArray(totalSamples) { idx ->
            val tMs = (idx * 1000L) / sampleRate
            if (tMs in 1_000L..2_000L) 4_000 else 0
        }
        val envelope = OriginalAudioEnvelopeConfig(
            duckOriginalAudio = true,
            duckedOriginalGain = 0.20f,
            backgroundBoostEnabled = true,
            backgroundBoostGain = 0.85f,
            fadeTransitionMs = 400L,
        )

        val mixed = BgmMixerEngine.mixAudioTracksWithBgm(
            primaryAudioPcm = primaryPcm,
            voiceOverPcm = voicePcm,
            bgmMonoPcm = null,
            sampleRate = sampleRate,
            activeSpeechWindowsMs = listOf(1_000L..2_000L),
            bgmConfig = BgmMixerConfig(enabled = false),
            voiceGain = 1.0f,
            originalEnvelopeConfig = envelope,
        )

        assertEquals(totalSamples, mixed.size)
        // t = 0.2s (silent gap before speech) -> 10_000 * 0.85 = 8_500
        assertEquals(8_500, mixed[(sampleRate * 0.2).roundToInt()].toInt())
        // t = 1.5s (speech active) -> 10_000 * 0.20 + 4_000 = 6_000
        assertEquals(6_000, mixed[(sampleRate * 1.5).roundToInt()].toInt())
        // t = 2.26s (mid post-speech ramp) -> strictly between 2_000 and 8_500
        val midRamp = mixed[(sampleRate * 2.26).roundToInt()].toInt()
        assertTrue("Expected smooth post-speech ramp sample between 2_500 and 8_000, got $midRamp", midRamp in 2_500..8_000)
        // t = 3.5s (video end tail after speech) -> boosted back to 8_500
        assertEquals(8_500, mixed[(sampleRate * 3.5).roundToInt()].toInt())
    }

    @Test
    fun applyCopyrightSafeAudioShift_preservesExactDurationAndAltersWaveformForShield() {
        val sampleRate = 16_000
        val totalSamples = sampleRate * 2 // 2 seconds
        val sineWave = ShortArray(totalSamples) { i ->
            val t = i.toDouble() / sampleRate
            (sin(2.0 * PI * 440.0 * t) * 12_000.0).roundToInt().toShort()
        }

        val untouched = BgmMixerEngine.applyCopyrightSafeAudioShift(
            pcm = sineWave,
            sampleRate = sampleRate,
            pitchFactor = 1.0f,
            antiFingerprintEq = false,
        )!!
        assertEquals(totalSamples, untouched.size)
        assertEquals(0L, sineWave.indices.sumOf { abs(sineWave[it] - untouched[it]).toLong() })

        val shiftedDown = BgmMixerEngine.applyCopyrightSafeAudioShift(
            pcm = sineWave,
            sampleRate = sampleRate,
            pitchFactor = 0.96f,
            antiFingerprintEq = true,
        )!!
        assertEquals("Duration/sample count must remain locked to preserve A/V sync", totalSamples, shiftedDown.size)
        val deltaDown = sineWave.indices.sumOf { abs(sineWave[it] - shiftedDown[it]).toLong() } / totalSamples.toDouble()
        assertTrue("Pitch shift + EQ should meaningfully alter acoustic fingerprint (delta=$deltaDown)", deltaDown > 500.0)

        val eqOnly = BgmMixerEngine.applyCopyrightSafeAudioShift(
            pcm = sineWave,
            sampleRate = sampleRate,
            pitchFactor = 1.0f,
            antiFingerprintEq = true,
        )!!
        assertEquals(totalSamples, eqOnly.size)
        val deltaEq = sineWave.indices.sumOf { abs(sineWave[it] - eqOnly[it]).toLong() } / totalSamples.toDouble()
        assertTrue("Anti-fingerprint EQ alone should alter waveform spectrum (delta=$deltaEq)", deltaEq > 50.0)

        assertTrue(
            OriginalAudioEnvelopeConfig(
                duckOriginalAudio = false,
                backgroundBoostEnabled = false,
                backgroundBoostGain = 1.0f,
                originalPitchShift = 0.97f,
            ).needsAudioProcessing()
        )
        assertTrue(
            OriginalAudioEnvelopeConfig(
                duckOriginalAudio = false,
                backgroundBoostEnabled = false,
                backgroundBoostGain = 1.0f,
                antiFingerprintEqEnabled = true,
            ).needsAudioProcessing()
        )
    }
}
