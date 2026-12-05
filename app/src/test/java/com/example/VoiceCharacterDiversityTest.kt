package com.example

import com.example.data.EdgeFreeTtsClient
import com.example.data.PcmWavUtils
import com.example.model.NeuralVoiceEngineType
import com.example.model.NeuralVoicePresets
import com.example.model.VoiceCharacterStyle
import com.example.model.VoiceGender
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

class VoiceCharacterDiversityTest {

    private fun richHarmonicVoiceWave(
        sampleRate: Int = 24_000,
        durationMs: Int = 350,
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        return ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            // Multi-band voice-like excitation spanning sub-bass, warm mid, presence & crisp high
            val signal =
                0.35 * sin(2.0 * PI * 130.0 * t) +
                    0.28 * sin(2.0 * PI * 380.0 * t) +
                    0.22 * sin(2.0 * PI * 1_400.0 * t) +
                    0.18 * sin(2.0 * PI * 2_800.0 * t) +
                    0.12 * sin(2.0 * PI * 5_200.0 * t)
            (signal * 18_000.0).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    private fun normalizedRmsDiff(a: ShortArray, b: ShortArray): Double {
        val len = minOf(a.size, b.size)
        var diffSq = 0.0
        for (i in 0 until len) {
            val d = (a[i].toDouble() - b[i].toDouble()) / 32768.0
            diffSq += d * d
        }
        return sqrt(diffSq / len.coerceAtLeast(1))
    }

    @Test
    fun edgeBurmesePresets_include14DistinctCharactersWithValidGenderPitchRanges() {
        val edgePresets = NeuralVoicePresets.presetsFor(NeuralVoiceEngineType.EDGE_TTS)
        assertEquals(14, edgePresets.size)

        val byId = edgePresets.associateBy { it.id }
        assertNotNull(byId["edge_mm_villain"])
        assertNotNull(byId["edge_mm_elder"])
        assertNotNull(byId["edge_mm_mamachill"])

        val malePresets = NeuralVoicePresets.presetsForGender(
            engine = NeuralVoiceEngineType.EDGE_TTS,
            gender = VoiceGender.MALE,
            burmeseOnly = true,
        )
        val femalePresets = NeuralVoicePresets.presetsForGender(
            engine = NeuralVoiceEngineType.EDGE_TTS,
            gender = VoiceGender.FEMALE,
            burmeseOnly = true,
        )
        assertEquals(8, malePresets.size)
        assertEquals(6, femalePresets.size)

        malePresets.forEach { preset ->
            assertTrue(
                "Male googleFallbackPitch out of range for ${preset.id}: ${preset.timbre.googleFallbackPitch}",
                preset.timbre.googleFallbackPitch in 0.64f..0.76f,
            )
        }
        femalePresets.forEach { preset ->
            assertTrue(
                "Female googleFallbackPitch too low for ${preset.id}: ${preset.timbre.googleFallbackPitch}",
                preset.timbre.googleFallbackPitch >= 0.95f,
            )
        }

        val distinctStyles = edgePresets.map { it.timbre.characterStyle }.toSet()
        assertTrue(
            "Expected >= 8 distinct VoiceCharacterStyle curves across Edge presets, got ${distinctStyles.size}",
            distinctStyles.size >= 8,
        )
        assertTrue(EdgeFreeTtsClient.isLikelyFemaleVoiceName("my-MM-NilarNeural#mamachill"))
    }

    @Test
    fun shapeVoiceCharacterMono_producesDistinctWaveformsWithoutClipping() {
        val sr = 24_000
        val base = richHarmonicVoiceWave(sampleRate = sr, durationMs = 300)

        val stylesToTest = listOf(
            VoiceCharacterStyle.CINEMA_BASS,
            VoiceCharacterStyle.VILLAIN_DARK,
            VoiceCharacterStyle.ELDER_WARM,
            VoiceCharacterStyle.NEWS_CRISP,
            VoiceCharacterStyle.LIVELY_POP,
        )

        val outputs = stylesToTest.associateWith { style ->
            PcmWavUtils.shapeVoiceCharacterMono(
                samples = base,
                sampleRate = sr,
                characterStyle = style,
                warmthDb = 1.5f,
                clarityDb = 1.0f,
                isMaleTarget = style != VoiceCharacterStyle.LIVELY_POP,
            )
        }

        outputs.forEach { (style, pcm) ->
            assertEquals(base.size, pcm.size)
            val maxAbs = pcm.maxOf { abs(it.toInt()) }
            assertTrue("Clipping risk on $style: maxAbs=$maxAbs", maxAbs <= 32_767)
            val diffFromBase = normalizedRmsDiff(base, pcm)
            assertTrue("$style must audibly alter waveform (diff=$diffFromBase)", diffFromBase > 0.03)
        }

        // Pairwise check: each character curve must produce a meaningfully distinct acoustic profile
        for (i in stylesToTest.indices) {
            for (j in i + 1 until stylesToTest.size) {
                val s1 = stylesToTest[i]
                val s2 = stylesToTest[j]
                val pairwiseDiff = normalizedRmsDiff(outputs.getValue(s1), outputs.getValue(s2))
                assertTrue(
                    "$s1 and $s2 should be acoustically distinct (diff=$pairwiseDiff)",
                    pairwiseDiff > 0.025,
                )
            }
        }
    }

    @Test
    fun pitchShiftPreserveDurationMono_handlesWidePersonaPitchRangeCleanly() {
        val sr = 24_000
        val wave = richHarmonicVoiceWave(sampleRate = sr, durationMs = 300)

        val deepBass = PcmWavUtils.pitchShiftPreserveDurationMono(wave, sr, pitchFactor = 0.72f)
        val highLively = PcmWavUtils.pitchShiftPreserveDurationMono(wave, sr, pitchFactor = 1.24f)

        assertEquals(wave.size, deepBass.size)
        assertEquals(wave.size, highLively.size)
        assertTrue(deepBass.maxOf { abs(it.toInt()) } <= 32_767)
        assertTrue(highLively.maxOf { abs(it.toInt()) } <= 32_767)
        assertTrue(normalizedRmsDiff(deepBass, highLively) > 0.05)
    }
}
