package com.example

import com.example.data.EdgeFreeTtsClient
import com.example.data.NeuralVoiceEngine
import com.example.data.PcmWavUtils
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
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

class AudioCompletenessAndCastTest {

    @Test
    fun splitTextForFreeTts_preservesAllBurmeseContentAcrossLongMultiParagraphText() {
        val sentence1 = "အပိုင်းတစ်မှာတော့ အဓိကဇာတ်ကောင်ဟာ မထင်မှတ်ဘဲ လျှို့ဝှက်ခန်းထဲကို ဝင်ရောက်သွားခဲ့ပါတယ်။ "
        val sentence2 = "သူမက \"ဒီနေရာမှာ တစ်ခုခုမှားနေပြီ\" လို့ တိုးတိုးလေးပြောလိုက်ပြီး နောက်ပြန်လှည့်ကြည့်လိုက်တယ်။ "
        val sentence3 = "ဗီလိန်ကြီးက အမှောင်ထဲကနေ ထွက်လာပြီး ခြိမ်းခြောက်လိုက်တဲ့အချိန်မှာတော့ တကယ့်တိုက်ပွဲကြီး စတင်ပါတော့တယ်။"
        val longText = (sentence1 + sentence2 + sentence3).repeat(4).trim()

        val chunks = EdgeFreeTtsClient.splitTextForFreeTts(longText, maxChars = 360)
        assertTrue("Expected multi-chunk split for ${longText.length} chars", chunks.size >= 4)
        assertTrue("Every chunk must respect maxChars=360", chunks.all { it.length <= 360 && it.isNotBlank() })

        val normalizedInput = longText.replace(Regex("""\s+"""), " ").trim()
        val normalizedJoined = chunks.joinToString(" ").replace(Regex("""\s+"""), " ").trim()
        assertEquals(normalizedInput, normalizedJoined)
    }

    @Test
    fun resolveFreeFallbackEdgeVoice_andIsFemaleVoice_coverAll14BurmesePersonas() {
        val edgePresets = NeuralVoicePresets.presetsFor(NeuralVoiceEngineType.EDGE_TTS)
        assertEquals(14, edgePresets.size)

        edgePresets.forEach { preset ->
            val profile = if (preset.isFemale) BurmeseVoiceProfile.NILA else BurmeseVoiceProfile.THIHA
            val cfg = NeuralVoiceConfig(
                engine = NeuralVoiceEngineType.EDGE_TTS,
                edgeVoiceName = preset.voiceIdOrName,
            )
            val resolved = NeuralVoiceEngine.resolveFreeFallbackEdgeVoice(cfg, profile, "မင်္ဂလာပါ ဇာတ်လမ်းစမယ်")
            assertEquals(preset.voiceIdOrName, resolved)
            assertEquals(
                preset.isFemale,
                NeuralVoicePresets.isFemaleVoice(NeuralVoiceEngineType.EDGE_TTS, preset.voiceIdOrName),
            )
        }

        // Verify distinct widened pitch separation across all Edge personas
        val pitches = edgePresets.map { it.timbre.pitchMultiplier }.distinct()
        assertEquals(14, pitches.size)
        val maleMin = edgePresets.filter { !it.isFemale }.minOf { it.timbre.pitchMultiplier }
        val maleMax = edgePresets.filter { !it.isFemale }.maxOf { it.timbre.pitchMultiplier }
        val femaleMin = edgePresets.filter { it.isFemale }.minOf { it.timbre.pitchMultiplier }
        val femaleMax = edgePresets.filter { it.isFemale }.maxOf { it.timbre.pitchMultiplier }
        assertTrue("Expected wide male pitch span (>= 0.40), got ${maleMax - maleMin}", maleMax - maleMin >= 0.40f)
        assertTrue("Expected wide female pitch span (>= 0.35), got ${femaleMax - femaleMin}", femaleMax - femaleMin >= 0.35f)

        // Check newly mapped Gemini fallbacks for villain / elder / mamachill
        val baseCfg = NeuralVoiceConfig(engine = NeuralVoiceEngineType.GEMINI_TTS)
        assertEquals(
            "my-MM-ThihaNeural#villain",
            NeuralVoiceEngine.resolveFreeFallbackEdgeVoice(baseCfg.copy(geminiVoiceName = "Alnilam"), BurmeseVoiceProfile.THIHA, "ဇာတ်လမ်း"),
        )
        assertEquals(
            "my-MM-ThihaNeural#elder",
            NeuralVoiceEngine.resolveFreeFallbackEdgeVoice(baseCfg.copy(geminiVoiceName = "Iapetus"), BurmeseVoiceProfile.THIHA, "ဇာတ်လမ်း"),
        )
        assertEquals(
            "my-MM-NilarNeural#mamachill",
            NeuralVoiceEngine.resolveFreeFallbackEdgeVoice(baseCfg.copy(geminiVoiceName = "Callirrhoe"), BurmeseVoiceProfile.NILA, "ဇာတ်လမ်း"),
        )
    }

    @Test
    fun voiceCastPlanner_castsDistinctVoicesPerSceneWhenEnabledAndRespectsManualLockWhenDisabled() {
        val paragraphs = listOf(
            "ဒီနေ့တော့ စိတ်လှုပ်ရှားစရာ ရုပ်ရှင်ဇာတ်လမ်းအကျဉ်းလေးကို ကြည့်ရှုလိုက်ရအောင်။",
            "ဗီလိန်ကြီးက အမှောင်ထဲကနေ ခြိမ်းခြောက်ပြီး သစ္စာဖောက်ကို သတ်ပစ်မယ်လို့ ပြောလိုက်တယ်။",
            "သူမက \"ကျွန်မကို ကယ်ပါဦး\" လို့ မျက်ရည်တွေနဲ့ ငိုပြီး ပြောလိုက်တယ်။",
            "မင်းသားက အပြင်းအထန် တိုက်ခိုက်ပြီး ပေါက်ကွဲနေတဲ့ ကြားထဲက ပြေးထွက်လာခဲ့တယ်။",
            "ဦးကြီးက ရှေးတုန်းက သမိုင်းကြောင်းကို တည်ငြိမ်စွာ ပြန်ပြောပြနေတယ်။",
        )
        val baseConfig = NeuralVoiceConfig(
            engine = NeuralVoiceEngineType.EDGE_TTS,
            edgeVoiceName = "my-MM-ThihaNeural",
        )

        // When disabled -> every paragraph stays pinned to manual selection
        val singleVoicePlan = VoiceCastPlanner.planParagraphCast(
            paragraphs = paragraphs,
            baseConfig = baseConfig,
            baseProfile = BurmeseVoiceProfile.THIHA,
            varietyCastEnabled = false,
        )
        assertEquals(paragraphs.size, singleVoicePlan.size)
        assertTrue(singleVoicePlan.all { it.config.edgeVoiceName == "my-MM-ThihaNeural" })
        assertTrue(singleVoicePlan.all { it.role == VoiceCastRole.NARRATOR_BASE })

        // When enabled -> contrasts character voices smoothly across cues without adjacent duplicates
        val multiCastPlan = VoiceCastPlanner.planParagraphCast(
            paragraphs = paragraphs,
            baseConfig = baseConfig,
            baseProfile = BurmeseVoiceProfile.THIHA,
            varietyCastEnabled = true,
        )
        assertEquals(paragraphs.size, multiCastPlan.size)
        val distinctVoices = multiCastPlan.map { it.config.edgeVoiceName }.toSet()
        assertTrue("Expected at least 4 distinct cast voices, got $distinctVoices", distinctVoices.size >= 4)
        assertTrue(multiCastPlan.any { it.role == VoiceCastRole.VILLAIN_DARK && it.config.edgeVoiceName == "my-MM-ThihaNeural#villain" })
        assertTrue(multiCastPlan.any { it.role == VoiceCastRole.FEMALE_DRAMA && it.profile == BurmeseVoiceProfile.NILA })
        assertTrue(multiCastPlan.any { it.role == VoiceCastRole.ACTION_HERO && it.config.edgeVoiceName == "my-MM-ThihaNeural#kyawzin" })
        assertTrue(multiCastPlan.any { it.role == VoiceCastRole.ELDER_SAGE && it.config.edgeVoiceName == "my-MM-ThihaNeural#elder" })

        for (i in 1 until multiCastPlan.size) {
            assertFalse(
                "Adjacent paragraphs $i and ${i - 1} should not collapse to identical voice",
                multiCastPlan[i].config.edgeVoiceName == multiCastPlan[i - 1].config.edgeVoiceName,
            )
        }
        assertTrue(VoiceCastPlanner.planParagraphCast(emptyList(), baseConfig, BurmeseVoiceProfile.THIHA, true).isEmpty())
    }

    @Test
    fun mixedSampleRatePcmStitching_resamplesUniformlyWithoutSpeedOrPitchDrift() {
        val srLow = 22_050
        val srHigh = 24_000
        val durationSec = 0.5
        val countLow = (srLow * durationSec).roundToInt()
        val lowWave = ShortArray(countLow) { i ->
            (sin(2.0 * PI * 300.0 * i / srLow) * 14_000.0).roundToInt().toShort()
        }

        val normalized = PcmWavUtils.resampleAndTimeScaleMono(
            samples = lowWave,
            srcRate = srLow,
            dstRate = srHigh,
            speedFactor = 1.0f,
        )
        val expectedSamples = (srHigh * durationSec).roundToInt()
        assertTrue(
            "Expected ~12000 samples after 22050->24000Hz resample, got ${normalized.size}",
            kotlin.math.abs(normalized.size - expectedSamples) <= 4,
        )
        assertTrue(normalized.any { it.toInt() != 0 })
    }

    @Test
    fun splitIntoCastBeats_splitsMultiSentenceParagraphAndAlternatesMaleFemaleVoicesImmediately() {
        val singleParagraph = "ပထမဆုံး မြို့ဟောင်းကြီးထဲကို ခရီးသွားတစ်ယောက် ရောက်လာခဲ့ပါတယ်။ " +
            "လမ်းဘေးက ဆိုင်လေးထဲမှာ လူတွေ စကားပြောနေကြပါတယ်။ " +
            "အိမ်ကြီးထဲကနေ ထူးဆန်းတဲ့ မီးရောင်တစ်ခု ထွက်ပေါ်လာပါတယ်။ " +
            "နောက်ဆုံးအခန်းမှာတော့ လျှို့ဝှက်ချက်တစ်ခု ပေါ်ပေါက်လာပါတယ်။ " +
            "အားလုံးက အဖြေကို စောင့်မျှော်နေကြပါတယ်။ " +
            "တံခါးကြီး တဖြည်းဖြည်း ပွင့်လာခဲ့ပါတယ်။ " +
            "အတွင်းထဲမှာ ရှေးဟောင်းစာအုပ်တစ်အုပ် ရှိနေပါတယ်။ " +
            "ဒီစာအုပ်က အရာအားလုံးကို ပြောင်းလဲသွားစေမှာပါ။ " +
            "ဇာတ်လမ်းရဲ့ အလှည့်အပြောင်းက အခုမှ စတင်တာပါ။ " +
            "ဘာဆက်ဖြစ်မလဲ ဆိုတာ ဆက်ကြည့်ရအောင်။ " +
            "မြစ်ကမ်းနားမှာ လှေတစ်စင်း ဆိုက်ကပ်လာပါတယ်။ " +
            "မိုးတွေ တဖြည်းဖြည်း သည်းလာခဲ့ပါတယ်။ " +
            "မြို့သူမြို့သားတွေ အိမ်ထဲဝင်သွားကြပါတယ်။"

        val singleLockedBeats = VoiceCastPlanner.splitIntoCastBeats(
            paragraphs = listOf(singleParagraph),
            varietyCastEnabled = false,
            maxChars = 360,
        )
        assertTrue("Single voice mode keeps normal ~360 char chunking", singleLockedBeats.size <= 3)

        val castBeats = VoiceCastPlanner.splitIntoCastBeats(
            paragraphs = listOf(singleParagraph),
            varietyCastEnabled = true,
            maxChars = 360,
        )
        assertTrue("Multi-voice mode must split single paragraph into sentence beats (got ${castBeats.size})", castBeats.size >= 10)

        val baseConfig = NeuralVoiceConfig(
            engine = NeuralVoiceEngineType.EDGE_TTS,
            edgeVoiceName = "my-MM-ThihaNeural",
        )
        val cast = VoiceCastPlanner.planParagraphCast(
            paragraphs = castBeats,
            baseConfig = baseConfig,
            baseProfile = BurmeseVoiceProfile.THIHA,
            varietyCastEnabled = true,
        )
        assertEquals(castBeats.size, cast.size)

        // Immediately after Beat 0 (Thiha Male), Beat 1 must contrast cleanly to Female!
        assertEquals(BurmeseVoiceProfile.THIHA, cast[0].profile)
        assertEquals("my-MM-ThihaNeural", cast[0].config.edgeVoiceName)
        assertEquals(BurmeseVoiceProfile.NILA, cast[1].profile)

        // Adjacent beats must never share the exact same voice ID
        for (i in 1 until cast.size) {
            assertFalse(
                "Beat $i and ${i - 1} duplicated voice ${cast[i].config.edgeVoiceName}",
                cast[i].config.edgeVoiceName == cast[i - 1].config.edgeVoiceName,
            )
        }

        val distinctVoices = cast.map { it.config.edgeVoiceName }.toSet()
        assertTrue(
            "Expected wide variety across Burmese personas (got ${distinctVoices.size}: $distinctVoices)",
            distinctVoices.size >= 10,
        )
    }

    @Test
    fun deviceTtsCastAssignments_varyProfileAndPitchPerRole() {
        val deviceCfg = NeuralVoiceConfig(engine = NeuralVoiceEngineType.DEVICE_TTS)
        val lines = listOf(
            "ဇာတ်လမ်းအစပိုင်း မြင်ကွင်းလေးပါ။",
            "ဗီလိန်ကြီးက အမှောင်ထဲကနေ ခြိမ်းခြောက်လိုက်တယ်။",
            "သူမက မျက်ရည်တွေနဲ့ ငိုပြီး ပြောလိုက်တယ်။",
            "မင်းသားက အပြင်းအထန် တိုက်ခိုက်လိုက်တယ်!",
        )
        val cast = VoiceCastPlanner.planParagraphCast(
            paragraphs = lines,
            baseConfig = deviceCfg,
            baseProfile = BurmeseVoiceProfile.THIHA,
            varietyCastEnabled = true,
        )
        assertEquals(4, cast.size)
        assertTrue(cast.map { it.profile }.toSet().size == 2)
        assertTrue(cast.map { it.devicePitchMultiplier }.toSet().size >= 4)
    }

    @Test
    fun googleFallbackPitchSpread_andEdgeSsmlNonCompounding_preserveClearCharacterSeparation() {
        // Base Thiha (-8%) and base Nilar (0%) remain untouched
        assertEquals(0.92f, EdgeFreeTtsClient.computeEdgeSsmlPitch("my-MM-ThihaNeural", 1.0f), 0.001f)
        assertEquals(1.00f, EdgeFreeTtsClient.computeEdgeSsmlPitch("my-MM-NilarNeural", 1.0f), 0.001f)

        // Persona variants keep SSML inside 0.84..1.14 so Edge+WSOLA never double-compounds to mud/chipmunk
        val villainSsml = EdgeFreeTtsClient.computeEdgeSsmlPitch("my-MM-ThihaNeural#villain", 1.0f)
        val zarchiSsml = EdgeFreeTtsClient.computeEdgeSsmlPitch("my-MM-NilarNeural#zarchi", 1.0f)
        assertTrue("Villain SSML pitch should clamp >= 0.84f, got $villainSsml", villainSsml in 0.84f..1.14f)
        assertTrue("Zarchi SSML pitch should clamp <= 1.14f, got $zarchiSsml", zarchiSsml in 0.84f..1.14f)

        // Google Translate fallback must separate all 14 voices widely
        val villainFallback = NeuralVoiceEngine.resolveGoogleFallbackPitch(
            "my-MM-ThihaNeural#villain",
            EdgeFreeTtsClient.resolveTimbreForVoice("my-MM-ThihaNeural#villain"),
        )
        val thihaFallback = NeuralVoiceEngine.resolveGoogleFallbackPitch(
            "my-MM-ThihaNeural",
            EdgeFreeTtsClient.resolveTimbreForVoice("my-MM-ThihaNeural"),
        )
        val kyawzinFallback = NeuralVoiceEngine.resolveGoogleFallbackPitch(
            "my-MM-ThihaNeural#kyawzin",
            EdgeFreeTtsClient.resolveTimbreForVoice("my-MM-ThihaNeural#kyawzin"),
        )
        val sumyatFallback = NeuralVoiceEngine.resolveGoogleFallbackPitch(
            "my-MM-NilarNeural#sumyat",
            EdgeFreeTtsClient.resolveTimbreForVoice("my-MM-NilarNeural#sumyat"),
        )
        val nilarFallback = NeuralVoiceEngine.resolveGoogleFallbackPitch(
            "my-MM-NilarNeural",
            EdgeFreeTtsClient.resolveTimbreForVoice("my-MM-NilarNeural"),
        )
        val zarchiFallback = NeuralVoiceEngine.resolveGoogleFallbackPitch(
            "my-MM-NilarNeural#zarchi",
            EdgeFreeTtsClient.resolveTimbreForVoice("my-MM-NilarNeural#zarchi"),
        )

        assertTrue(villainFallback < thihaFallback)
        assertTrue(thihaFallback < kyawzinFallback)
        assertTrue("Expected wide male fallback spread (>= 0.25), got ${kyawzinFallback - villainFallback}", kyawzinFallback - villainFallback >= 0.25f)
        assertTrue(sumyatFallback < nilarFallback)
        assertTrue(nilarFallback < zarchiFallback)
        assertTrue("Expected wide female fallback spread (>= 0.35), got ${zarchiFallback - sumyatFallback}", zarchiFallback - sumyatFallback >= 0.35f)
    }

    @Test
    fun splitIntoCastBeats_splitsLongSingleSentenceBurmeseClausesAndCyclesPaidVoices() {
        val longClauseParagraph =
            "ဗီလိန်ကြီးက အမှောင်ထဲကနေ ရုတ်တရက် ထွက်ပေါ်လာပြီး၊ " +
                "\"ဒီနေ့ညတော့ မင်းတို့အားလုံး ဒီအခန်းထဲကနေ ဘယ်မှထွက်ပြေးနိုင်မှာ မဟုတ်တော့ဘူး\" လို့ ခြိမ်းခြောက်ပြောဆိုလိုက်ချိန်မှာ၊ " +
                "မင်းသားက ချက်ချင်းဆိုသလို ခုန်တိုက်ခိုက်ပြီး သူမကို ကယ်တင်လိုက်ပါတယ်။"

        val beats = VoiceCastPlanner.splitIntoCastBeats(
            paragraphs = listOf(longClauseParagraph),
            varietyCastEnabled = true,
            maxChars = 360,
        )
        assertTrue("Expected long clause/quote paragraph to split into >= 2 beats, got ${beats.size}", beats.size >= 2)

        val elevenConfig = NeuralVoiceConfig(
            engine = NeuralVoiceEngineType.ELEVENLABS,
            elevenLabsKey = "sk_test_dummy_key_123456",
            elevenLabsVoiceId = "pNInz6obpgDQGcFmaJgB",
        )
        val elevenCast = VoiceCastPlanner.planParagraphCast(
            paragraphs = listOf(
                "ဇာတ်လမ်းအစပိုင်း မြင်ကွင်းလေးပါ။",
                "သူမက မျက်ရည်တွေနဲ့ ငိုပြီး ပြောလိုက်တယ်။",
                "ဗီလိန်ကြီးက အမှောင်ထဲကနေ ခြိမ်းခြောက်လိုက်တယ်။",
            ),
            baseConfig = elevenConfig,
            baseProfile = BurmeseVoiceProfile.THIHA,
            varietyCastEnabled = true,
        )
        assertTrue(
            "ElevenLabs cast should cycle distinct voice IDs across roles",
            elevenCast.map { it.config.elevenLabsVoiceId }.toSet().size >= 3,
        )
    }

    @Test
    fun ttsVoiceSelector_detectsUnlabeledSingleSystemVoiceVsExplicitGenderVoice() {
        val unlabeledOnly = listOf(
            com.example.data.VoiceDescriptor(
                name = "my-mm-language-network",
                language = "my",
                isNetworkConnectionRequired = false,
                quality = 400,
                features = emptySet(),
            ),
        )
        assertFalse(com.example.data.TtsVoiceSelector.hasExplicitGenderVoice(unlabeledOnly, BurmeseVoiceProfile.THIHA))
        assertFalse(com.example.data.TtsVoiceSelector.hasExplicitGenderVoice(unlabeledOnly, BurmeseVoiceProfile.NILA))

        val explicitVoices = listOf(
            com.example.data.VoiceDescriptor(
                name = "my-mm-thiha-male",
                language = "my",
                isNetworkConnectionRequired = false,
                quality = 400,
                features = setOf("male"),
            ),
            com.example.data.VoiceDescriptor(
                name = "my-mm-nilar-female",
                language = "my",
                isNetworkConnectionRequired = false,
                quality = 400,
                features = setOf("female"),
            ),
        )
        assertTrue(com.example.data.TtsVoiceSelector.hasExplicitGenderVoice(explicitVoices, BurmeseVoiceProfile.THIHA))
        assertTrue(com.example.data.TtsVoiceSelector.hasExplicitGenderVoice(explicitVoices, BurmeseVoiceProfile.NILA))
    }
}
