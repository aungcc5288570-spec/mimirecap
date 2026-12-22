package com.example

import com.example.data.PcmWavUtils
import com.example.model.NeuralVoiceConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

class VoiceMasteringDspTest {

    private fun computeRms(samples: ShortArray, start: Int = 0, end: Int = samples.size): Double {
        if (end <= start) return 0.0
        var sumSq = 0.0
        for (i in start until end) {
            val v = samples[i].toDouble() / 32768.0
            sumSq += v * v
        }
        return sqrt(sumSq / (end - start))
    }

    private fun sineWave(
        sampleRate: Int,
        durationMs: Int,
        freqHz: Double,
        amplitude: Double,
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        return ShortArray(count) { i ->
            val v = sin(2.0 * PI * freqHz * i / sampleRate) * amplitude * 32767.0
            v.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    @Test
    fun softDeEsser_attenuatesHarshSibilanceWhilePreservingVowelBody() {
        val sr = 24_000
        val vowel = sineWave(sr, durationMs = 200, freqHz = 280.0, amplitude = 0.40)
        val sibilance = sineWave(sr, durationMs = 200, freqHz = 6_800.0, amplitude = 0.45)
        val combined = ShortArray(vowel.size + sibilance.size)
        vowel.copyInto(combined, destinationOffset = 0)
        sibilance.copyInto(combined, destinationOffset = vowel.size)

        val processed = PcmWavUtils.applySoftDeEsserMono(
            samples = combined,
            sampleRate = sr,
            strength = 0.75f,
        )

        assertEquals(combined.size, processed.size)

        val rawVowelRms = computeRms(combined, 480, vowel.size)
        val outVowelRms = computeRms(processed, 480, vowel.size)
        val vowelRatio = outVowelRms / rawVowelRms
        assertTrue("Vowel body should stay preserved (ratio=$vowelRatio)", vowelRatio in 0.94..1.04)

        val rawSibRms = computeRms(combined, vowel.size + 480, combined.size)
        val outSibRms = computeRms(processed, vowel.size + 480, combined.size)
        val sibRatio = outSibRms / rawSibRms
        assertTrue("Harsh sibilance should be strongly tamed (ratio=$sibRatio)", sibRatio < 0.68)
    }

    @Test
    fun compressorAndLoudnessNormalizer_balancesQuietAndLoudSpeechWithoutClipping() {
        val sr = 24_000
        val quietPhrase = sineWave(sr, durationMs = 350, freqHz = 260.0, amplitude = 0.06)
        val loudPhrase = sineWave(sr, durationMs = 350, freqHz = 260.0, amplitude = 0.85)
        val input = ShortArray(quietPhrase.size + loudPhrase.size)
        quietPhrase.copyInto(input, destinationOffset = 0)
        loudPhrase.copyInto(input, destinationOffset = quietPhrase.size)

        val rawQuietRms = computeRms(input, 480, quietPhrase.size)
        val rawLoudRms = computeRms(input, quietPhrase.size + 1_200, input.size)
        val rawDisparityRatio = rawLoudRms / rawQuietRms

        val mastered = PcmWavUtils.applyVoiceCompressorAndNormalizeMono(
            samples = input,
            sampleRate = sr,
            strength = 0.75f,
        )

        assertEquals(input.size, mastered.size)

        val outQuietRms = computeRms(mastered, 480, quietPhrase.size)
        val outLoudRms = computeRms(mastered, quietPhrase.size + 1_200, mastered.size)
        val outDisparityRatio = outLoudRms / outQuietRms

        assertTrue(
            "Dynamic disparity between quiet and loud segments must shrink (raw=$rawDisparityRatio, out=$outDisparityRatio)",
            outDisparityRatio < rawDisparityRatio * 0.60,
        )
        assertTrue("Quiet speech should be boosted for audibility ($outQuietRms > $rawQuietRms)", outQuietRms > rawQuietRms * 1.4)

        val peak = mastered.maxOf { abs(it.toInt()) }
        assertTrue("Soft ceiling limiter must prevent hard clipping (peak=$peak)", peak < 32_000)
    }

    @Test
    fun compressorDoesNotBoostDigitalSilence() {
        val sr = 24_000
        val silence = ShortArray(sr / 2) { 0 }
        val output = PcmWavUtils.applyVoiceCompressorAndNormalizeMono(
            samples = silence,
            sampleRate = sr,
            strength = 0.85f,
        )
        val rms = computeRms(output)
        assertTrue("Silence must remain silent (rms=$rms)", rms < 0.001)
    }

    @Test
    fun masterVoiceChain_andCacheKeySuffix_behaveDeterministically() {
        val sr = 24_000
        val tone = sineWave(sr, durationMs = 250, freqHz = 320.0, amplitude = 0.12)

        val bypassed = PcmWavUtils.masterVoicePcmMono(
            samples = tone,
            sampleRate = sr,
            enableDeEsser = false,
            enableCompressor = false,
        )
        assertTrue(tone.contentEquals(bypassed))

        val mastered = PcmWavUtils.masterVoicePcmMono(
            samples = tone,
            sampleRate = sr,
            enableDeEsser = true,
            deEsserStrength = 0.65f,
            enableCompressor = true,
            compressorStrength = 0.65f,
        )
        assertEquals(tone.size, mastered.size)
        assertTrue(computeRms(mastered) > computeRms(tone))

        val cfgDefault = NeuralVoiceConfig()
        val cfgNoDeEss = cfgDefault.copy(softDeEsserEnabled = false)
        val cfgBoostComp = cfgDefault.copy(compressorStrength = 0.95f)
        assertNotEquals(cfgDefault.masteringCacheKeySuffix, cfgNoDeEss.masteringCacheKeySuffix)
        assertNotEquals(cfgDefault.masteringCacheKeySuffix, cfgBoostComp.masteringCacheKeySuffix)
    }

    @Test
    fun studioVocalClarityEq_reducesRumbleAndBoostsArticulationWithoutClipping() {
        val sr = 24_000
        val rumble = sineWave(sr, durationMs = 250, freqHz = 50.0, amplitude = 0.30)
        val presence = sineWave(sr, durationMs = 250, freqHz = 3_250.0, amplitude = 0.30)

        val eqRumble = PcmWavUtils.applyStudioVocalClarityEqMono(rumble, sr, strength = 0.85f)
        val eqPresence = PcmWavUtils.applyStudioVocalClarityEqMono(presence, sr, strength = 0.85f)

        val rawRumbleRms = computeRms(rumble, 600, rumble.size)
        val outRumbleRms = computeRms(eqRumble, 600, eqRumble.size)
        val rawPresenceRms = computeRms(presence, 600, presence.size)
        val outPresenceRms = computeRms(eqPresence, 600, eqPresence.size)

        assertTrue(
            "Sub-80Hz rumble should be cleaned (raw=$rawRumbleRms, out=$outRumbleRms)",
            outRumbleRms < rawRumbleRms * 0.72,
        )
        assertTrue(
            "3.25kHz articulation band should be lifted (raw=$rawPresenceRms, out=$outPresenceRms)",
            outPresenceRms > rawPresenceRms * 1.15,
        )
        val peak = eqPresence.maxOf { abs(it.toInt()) }
        assertTrue("Clarity EQ must stay cleanly below clipping (peak=$peak)", peak <= 31_050)
    }

    @Test
    fun geminiDefaultAndExpressiveStyle_includeStudioClarityGuidance() {
        val defaultGeminiStyle = NeuralVoiceConfig.DEFAULT_GEMINI_STYLE
        assertTrue(defaultGeminiStyle.contains("crystal-clear", ignoreCase = true))
        assertTrue(defaultGeminiStyle.contains("consonants", ignoreCase = true))

        val cfg = NeuralVoiceConfig(voiceRealityEnabled = true, breathingRealism = 0.6f)
        val expressive = com.example.data.VoiceRealityEngine.buildExpressiveActingStyle(
            baseStyle = defaultGeminiStyle,
            emotion = com.example.model.SceneEmotion.NARRATION,
            config = cfg,
        )
        assertTrue(expressive.contains("crisp studio clarity", ignoreCase = true))
        assertTrue(expressive.contains("clean consonants", ignoreCase = true))

        val sr = 24_000
        val highTone = sineWave(sr, durationMs = 200, freqHz = 3_600.0, amplitude = 0.20)
        val maleShaped = PcmWavUtils.shapeVoiceTimbreMono(
            samples = highTone,
            sampleRate = sr,
            warmthDb = 3.5f,
            clarityDb = 1.5f,
            isMaleTarget = true,
        )
        val femaleShaped = PcmWavUtils.shapeVoiceTimbreMono(
            samples = highTone,
            sampleRate = sr,
            warmthDb = 3.5f,
            clarityDb = 1.5f,
            isMaleTarget = false,
        )
        assertTrue(
            "Male timbre should preserve at least as much articulation clarity as female",
            computeRms(maleShaped, 480, maleShaped.size) >= computeRms(femaleShaped, 480, femaleShaped.size),
        )
    }
}
