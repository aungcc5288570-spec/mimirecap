package com.example

import com.example.data.NaraMiniTextProcessor
import com.example.data.NeuralVoiceEngine
import com.example.data.VoiceCastPlanner
import com.example.data.VoiceCastRole
import com.example.model.BurmeseVoiceProfile
import com.example.model.NeuralVoiceConfig
import com.example.model.NeuralVoiceEngineType
import com.example.model.NeuralVoicePresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NaraMiniTtsTest {

    @Test
    fun normalizeBurmeseText_convertsMyanmarAndArabicNumeralsAndPercent() {
        val out = NaraMiniTextProcessor.normalizeBurmeseText("၂၀၂၅ ခုနှစ်မှာ 50% နဲ့ 3.5 သိန်း")
        assertTrue("Expected spoken digits for 2025: $out", out.contains("နှစ်ထောင်") && out.contains("နှစ်ဆယ် ငါး"))
        assertTrue("Expected spoken percent: $out", out.contains("ငါးဆယ် ရာခိုင်နှုန်း"))
        assertTrue("Expected decimal word: $out", out.contains("သုံး ဒသမ ငါး"))
    }

    @Test
    fun textToPhonemesAndTokenize_producesBosEosPaddedIds() {
        val phonemes = NaraMiniTextProcessor.textToPhonemes("မင်္ဂလာပါ hello story")
        assertTrue("Phonemes should not be empty", phonemes.isNotBlank())

        val vocab = mapOf(
            "<pad>" to 0,
            "m" to 10,
            "ɪ" to 11,
            "ɴ" to 12,
            "ɡ" to 13,
            "h" to 14,
            "ə" to 15,
            "ˈ" to 16,
            "l" to 17,
            "oʊ" to 18,
            " " to 5,
        )
        val ids = NaraMiniTextProcessor.tokenizePhonemes(phonemes, vocab)
        assertTrue("Token array must contain BOS, tokens, and EOS", ids.size >= 4)
        assertEquals(0L, ids.first())
        assertEquals(0L, ids.last())
    }

    @Test
    fun parseVoiceMetadata_selectsNearestLengthBinStyleVector() {
        val voiceJson = """
            {
              "sample_rate": 24000,
              "length_bin_centers": [10, 50, 120],
              "style_vectors": [
                [${(1..256).joinToString(",") { "0.1" }}],
                [${(1..256).joinToString(",") { "0.5" }}],
                [${(1..256).joinToString(",") { "0.9" }}]
              ],
              "vocab": { "<pad>": 0, "k": 1, "a": 2 }
            }
        """.trimIndent()

        val meta = NaraMiniTextProcessor.parseVoiceMetadata("shoon", voiceJson)
        assertEquals(24_000, meta.sampleRate)
        assertEquals(3, meta.lengthBinCenters.size)
        assertEquals(0.1f, meta.selectStyleVector(8)[0], 0.001f)
        assertEquals(0.5f, meta.selectStyleVector(48)[0], 0.001f)
        assertEquals(0.9f, meta.selectStyleVector(140)[0], 0.001f)
    }

    @Test
    fun neuralVoiceModels_registersAllFourNaraMiniVoicesWithReadiness() {
        val presets = NeuralVoicePresets.presetsFor(NeuralVoiceEngineType.NARA_MINI)
        assertEquals(listOf("shoon", "thazin", "ko-banyar", "htet-myat"), presets.map { it.voiceIdOrName })

        val emptyConfig = NeuralVoiceConfig(engine = NeuralVoiceEngineType.NARA_MINI, readyNaraVoices = emptySet())
        assertFalse(emptyConfig.isEngineReady(NeuralVoiceEngineType.NARA_MINI))

        val readyConfig = emptyConfig.copy(readyNaraVoices = setOf("ko-banyar"), naraVoiceId = "ko-banyar")
        assertTrue(readyConfig.isEngineReady(NeuralVoiceEngineType.NARA_MINI))
        assertEquals("ko-banyar", readyConfig.effectiveVoiceId(BurmeseVoiceProfile.THIHA))
        assertEquals("shoon", readyConfig.effectiveVoiceId(BurmeseVoiceProfile.NILA))
    }

    @Test
    fun voiceCastPlanner_andFallbackEdgeVoice_handleNaraMiniRolesCorrectly() {
        val baseConfig = NeuralVoiceConfig(
            engine = NeuralVoiceEngineType.NARA_MINI,
            naraVoiceId = "shoon",
            readyNaraVoices = setOf("shoon", "thazin", "ko-banyar", "htet-myat"),
        )
        val cast = VoiceCastPlanner.planParagraphCast(
            paragraphs = listOf(
                "ဒီဇာတ်လမ်းကို စကြည့်ရအောင်",
                "သူက သေနတ်နဲ့ ပြင်းပြင်းထန်ထန် တိုက်ခိုက်လိုက်တယ်!",
                "မင်းသမီးက ဝမ်းနည်းစွာ မျက်ရည်ကျပြီး ငိုကြွေးနေတယ်",
                "ဦးကြီးက ရှေးတုန်းက သမိုင်းအကြောင်းကို ပြောပြခဲ့တယ်",
            ),
            baseConfig = baseConfig,
            baseProfile = BurmeseVoiceProfile.NILA,
            varietyCastEnabled = true,
        )
        assertEquals(4, cast.size)
        val assignedNaraVoices = cast.map { it.config.effectiveVoiceId(it.profile) }.toSet()
        assertTrue("Expected multiple distinct Nara voices across roles: $assignedNaraVoices", assignedNaraVoices.size >= 3)
        assertTrue("Expected male action voice htet-myat in cast: $assignedNaraVoices", "htet-myat" in assignedNaraVoices)
        assertTrue("Expected elder voice ko-banyar in cast: $assignedNaraVoices", "ko-banyar" in assignedNaraVoices)

        assertEquals("nara-mini-v1", NeuralVoiceEngine.resolveActiveModelId(baseConfig))
        assertEquals(
            "my-MM-NilarNeural#maythu",
            NeuralVoiceEngine.resolveFreeFallbackEdgeVoice(baseConfig, BurmeseVoiceProfile.NILA, "မင်္ဂလာပါ"),
        )
        assertEquals(
            "my-MM-ThihaNeural#chan",
            NeuralVoiceEngine.resolveFreeFallbackEdgeVoice(
                baseConfig.copy(naraVoiceId = "ko-banyar"),
                BurmeseVoiceProfile.THIHA,
                "မင်္ဂလာပါ",
            ),
        )
    }
}
