package com.example

import com.example.data.ClonedVoiceSerializer
import com.example.data.NeuralVoiceEngine
import com.example.data.PcmWavUtils
import com.example.model.BurmeseVoiceProfile
import com.example.model.ClonedVoiceEntry
import com.example.model.NeuralVoiceConfig
import com.example.model.NeuralVoiceEngineType
import com.example.model.NeuralVoicePresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NeuralVoiceEngineTest {

    @Test
    fun buildAzureSsml_escapesXmlAndFormatsRateAndPitch() {
        val ssml = NeuralVoiceEngine.buildAzureSsml(
            text = "Hero & Villain <Fight> \"Now\" 'Go'",
            voiceName = "my-MM-NilarNeural",
            speechRate = 1.15f,
            pitch = 0.90f,
        )
        assertTrue(ssml.contains("xml:lang=\"my-MM\""))
        assertTrue(ssml.contains("<voice name=\"my-MM-NilarNeural\">"))
        assertTrue(ssml.contains("rate=\"+15%\""))
        assertTrue(ssml.contains("pitch=\"-10%\""))
        assertTrue(ssml.contains("Hero &amp; Villain &lt;Fight&gt; &quot;Now&quot; &apos;Go&apos;"))
    }

    @Test
    fun wrapRawPcmAsWavBytes_producesValid24kHzMonoPcmReadableByPcmWavUtils() {
        // 480 samples (20ms at 24kHz) of alternating 16-bit PCM signal
        val rawPcm = ByteArray(480 * 2) { idx ->
            if (idx % 2 == 0) 0x34 else 0x12
        }
        val wavBytes = NeuralVoiceEngine.wrapRawPcmAsWavBytes(rawPcm, sampleRate = 24_000)

        assertTrue(NeuralVoiceEngine.isValidPcmWavBytes(wavBytes))
        val parsed = PcmWavUtils.parseWavPcm(wavBytes)
        assertEquals(24_000, parsed.sampleRate)
        assertEquals(480, parsed.samplesMono.size)
        assertEquals(0x1234.toShort(), parsed.samplesMono[0])
    }

    @Test
    fun elevenLabsPayloadAndClonedVoiceIdParsing_workCleanly() {
        val jsonPayload = NeuralVoiceEngine.buildElevenLabsJsonPayload(
            text = "Suspense \"twist\"\nin Part 2",
            modelId = "eleven_flash_v2_5",
        )
        assertTrue(jsonPayload.contains("\"model_id\":\"eleven_flash_v2_5\""))
        assertTrue(jsonPayload.contains("\"text\":\"Suspense \\\"twist\\\"\\nin Part 2\""))
        assertTrue(jsonPayload.contains("\"use_speaker_boost\":true"))
        assertFalse(jsonPayload.contains("\"language_code\""))

        val v4BurmesePayload = NeuralVoiceEngine.buildElevenLabsJsonPayload(
            text = "သန်းခေါင်ယံ ဘူတာရုံ လျှို့ဝှက်ချက်",
            modelId = com.example.model.ElevenLabsModelOption.ELEVEN_V4.modelId,
        )
        assertTrue(v4BurmesePayload.contains("\"model_id\":\"eleven_v4\""))
        assertTrue(v4BurmesePayload.contains("\"language_code\":\"my\""))
        assertFalse(v4BurmesePayload.contains("use_speaker_boost"))
        assertTrue(com.example.model.ElevenLabsModelOption.ELEVEN_V4.supportsBurmese)
        assertTrue(com.example.model.ElevenLabsModelOption.ELEVEN_V4_TURBO.supportsBurmese)
        assertFalse(com.example.model.ElevenLabsModelOption.FLASH_V2_5.supportsBurmese)

        val responseJson = """{"voice_id":"cln_9x8y7z6w","requires_verification":false}"""
        val extractedId = NeuralVoiceEngine.parseElevenLabsClonedVoiceId(responseJson)
        assertEquals("cln_9x8y7z6w", extractedId)
    }

    @Test
    fun openAiAndFishPayloads_includeStyleInstructionsAndReferenceId() {
        val openAiPayload = NeuralVoiceEngine.buildOpenAiTtsJsonPayload(
            text = "The door creaks open.",
            voice = "onyx",
            styleInstructions = "Dramatic trailer voice",
            speed = 1.12f,
        )
        assertTrue(openAiPayload.contains("\"model\":\"gpt-4o-mini-tts\""))
        assertTrue(openAiPayload.contains("\"voice\":\"onyx\""))
        assertTrue(openAiPayload.contains("\"instructions\":\"Dramatic trailer voice\""))
        assertTrue(openAiPayload.contains("\"response_format\":\"pcm\""))
        assertTrue(openAiPayload.contains("\"speed\":1.12"))

        val fishPayload = NeuralVoiceEngine.buildFishAudioJsonPayload(
            text = "Next episode!",
            referenceId = "ref_12345",
        )
        assertTrue(fishPayload.contains("\"reference_id\":\"ref_12345\""))
        assertTrue(fishPayload.contains("\"format\":\"wav\""))
    }

    @Test
    fun clonedVoiceSerializer_andConfigReadiness_behaveConsistently() {
        val entries = listOf(
            ClonedVoiceEntry(
                voiceId = "voice_abc",
                name = "Boss | Narrator",
                provider = NeuralVoiceEngineType.ELEVENLABS,
                createdAtMs = 1_700_000_000L,
            ),
            ClonedVoiceEntry(
                voiceId = "fish_xyz",
                name = "Drama Tone",
                provider = NeuralVoiceEngineType.FISH_AUDIO,
                createdAtMs = 1_700_000_500L,
            ),
        )
        val serialized = ClonedVoiceSerializer.serialize(entries)
        val restored = ClonedVoiceSerializer.deserialize(serialized)
        assertEquals(2, restored.size)
        assertEquals("voice_abc", restored[0].voiceId)
        assertEquals("Boss   Narrator", restored[0].name)
        assertEquals(NeuralVoiceEngineType.FISH_AUDIO, restored[1].provider)

        val cfg = NeuralVoiceConfig(
            engine = NeuralVoiceEngineType.ELEVENLABS,
            elevenLabsKey = "sk_test_123",
            elevenLabsVoiceId = "voice_abc",
            clonedVoices = restored,
        )
        assertTrue(cfg.isEngineReady(NeuralVoiceEngineType.DEVICE_TTS))
        assertTrue(cfg.isEngineReady(NeuralVoiceEngineType.ELEVENLABS))
        assertFalse(cfg.isEngineReady(NeuralVoiceEngineType.AZURE_NEURAL_MM))
        assertEquals("Boss   Narrator (Clone)", cfg.activeVoiceLabel(BurmeseVoiceProfile.THIHA))
    }

    @Test
    fun computeCacheKey_isDeterministicAndSensitiveToVoiceOrTextChanges() {
        val k1 = NeuralVoiceEngine.computeCacheKey(
            engine = NeuralVoiceEngineType.AZURE_NEURAL_MM,
            voiceId = "my-MM-NilarNeural",
            modelId = "azure-neural",
            speechRate = 1.0f,
            pitch = 1.0f,
            text = "မင်္ဂလာပါ",
        )
        val k2 = NeuralVoiceEngine.computeCacheKey(
            engine = NeuralVoiceEngineType.AZURE_NEURAL_MM,
            voiceId = "my-MM-NilarNeural",
            modelId = "azure-neural",
            speechRate = 1.0f,
            pitch = 1.0f,
            text = "မင်္ဂလာပါ",
        )
        val k3 = NeuralVoiceEngine.computeCacheKey(
            engine = NeuralVoiceEngineType.AZURE_NEURAL_MM,
            voiceId = "my-MM-ThihaNeural",
            modelId = "azure-neural",
            speechRate = 1.0f,
            pitch = 1.0f,
            text = "မင်္ဂလာပါ",
        )
        assertEquals(k1, k2)
        assertNotEquals(k1, k3)
    }

    @Test
    fun geminiTtsPayloadAndInlineAudioParsing_produceValidWavAndRespectActingStyle() {
        val payload = NeuralVoiceEngine.buildGeminiTtsJsonPayload(
            text = "ဇာတ်လမ်းစပြီ \"မိုးသောက်\"",
            voiceName = "Charon",
            actingStyle = "Dramatic thriller narrator",
        )
        assertTrue(payload.contains("\"responseModalities\":[\"AUDIO\"]"))
        assertTrue(payload.contains("\"voiceName\":\"Charon\""))
        assertTrue(payload.contains("Dramatic thriller narrator:"))

        // Encode 4 bytes of 16-bit LE PCM ("12 34 56 78" -> Base64 "EjRWeA==")
        val fakeJson = """{"candidates":[{"content":{"parts":[{"inlineData":{"mimeType":"audio/L16;codec=pcm;rate=24000","data":"EjRWeA=="}}]}}]}"""
        val (sampleRate, rawPcm) = NeuralVoiceEngine.parseGeminiTtsAudioPayload(fakeJson)
        assertEquals(24_000, sampleRate)
        assertEquals(4, rawPcm.size)
        assertEquals(0x12.toByte(), rawPcm[0])
        assertEquals(0x78.toByte(), rawPcm[3])

        val wavBytes = NeuralVoiceEngine.wrapRawPcmAsWavBytes(rawPcm, sampleRate)
        assertTrue(NeuralVoiceEngine.isValidPcmWavBytes(wavBytes))
        val parsed = PcmWavUtils.parseWavPcm(wavBytes)
        assertEquals(24_000, parsed.sampleRate)
        assertEquals(2, parsed.samplesMono.size)
    }

    @Test
    fun geminiTtsConfigReadiness_andVoiceLabels_workCorrectly() {
        val missingKey = NeuralVoiceConfig(
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            geminiApiKey = "",
            geminiVoiceName = "Kore",
        )
        assertFalse(missingKey.isEngineReady(NeuralVoiceEngineType.GEMINI_TTS))

        val readyConfig = missingKey.copy(geminiApiKey = "AIzaSyTestKeyValue")
        assertTrue(readyConfig.isEngineReady(NeuralVoiceEngineType.GEMINI_TTS))
        assertEquals("Kore (Firm Female)", readyConfig.activeVoiceLabel(BurmeseVoiceProfile.NILA))
        assertEquals("gemini-2.5-flash-preview-tts", NeuralVoiceEngine.resolveActiveModelId(readyConfig))

        val geminiPresets = NeuralVoicePresets.presetsFor(NeuralVoiceEngineType.GEMINI_TTS)
        assertEquals(28, geminiPresets.size)
        assertEquals(28, geminiPresets.map { it.voiceIdOrName }.distinct().size)
        assertTrue(geminiPresets.any { it.voiceIdOrName == "Algenib" })
        assertTrue(geminiPresets.any { it.voiceIdOrName == "Iapetus" })
        assertTrue(geminiPresets.any { it.voiceIdOrName == "Achernar" })
        assertTrue(geminiPresets.any { it.voiceIdOrName == "Leda" })
    }

    @Test
    fun strictGenderLock_preventsCrossGenderVoiceAcrossAllEngines() {
        // Male profile selected while female voices exist in config -> MUST lock to Male voice
        val femalePollutedConfig = NeuralVoiceConfig(
            engine = NeuralVoiceEngineType.EDGE_TTS,
            edgeVoiceName = "my-MM-NilarNeural#maythu",
            geminiVoiceName = "Kore",
            azureVoiceName = "my-MM-NilarNeural",
            elevenLabsVoiceId = "21m00Tcm4TlvDq8ikWAM", // Rachel (Female)
            fishReferenceId = "54e3a85ac9594ffa83264bc8a42f0651", // Female Fish narrator
            openAiVoice = "nova",
        )

        assertEquals("my-MM-ThihaNeural", femalePollutedConfig.effectiveVoiceId(BurmeseVoiceProfile.THIHA))
        assertEquals(
            "Charon",
            femalePollutedConfig.copy(engine = NeuralVoiceEngineType.GEMINI_TTS).effectiveVoiceId(BurmeseVoiceProfile.THIHA),
        )
        assertEquals(
            "my-MM-ThihaNeural",
            femalePollutedConfig.copy(engine = NeuralVoiceEngineType.AZURE_NEURAL_MM).effectiveVoiceId(BurmeseVoiceProfile.THIHA),
        )
        assertEquals(
            "pNInz6obpgDQGcFmaJgB", // Adam (Male)
            femalePollutedConfig.copy(engine = NeuralVoiceEngineType.ELEVENLABS).effectiveVoiceId(BurmeseVoiceProfile.THIHA),
        )
        assertEquals(
            "onyx",
            femalePollutedConfig.copy(engine = NeuralVoiceEngineType.OPENAI_TTS).effectiveVoiceId(BurmeseVoiceProfile.THIHA),
        )

        // Female profile selected while male voices exist in config -> MUST lock to Female voice
        val malePollutedConfig = NeuralVoiceConfig(
            engine = NeuralVoiceEngineType.EDGE_TTS,
            edgeVoiceName = "my-MM-ThihaNeural#minkhant",
            geminiVoiceName = "Iapetus",
            azureVoiceName = "my-MM-ThihaNeural#kyawzin",
            elevenLabsVoiceId = "pNInz6obpgDQGcFmaJgB", // Adam (Male)
            openAiVoice = "onyx",
        )

        assertEquals("my-MM-NilarNeural", malePollutedConfig.effectiveVoiceId(BurmeseVoiceProfile.NILA))
        assertEquals(
            "Kore",
            malePollutedConfig.copy(engine = NeuralVoiceEngineType.GEMINI_TTS).effectiveVoiceId(BurmeseVoiceProfile.NILA),
        )
        assertEquals(
            "my-MM-NilarNeural",
            malePollutedConfig.copy(engine = NeuralVoiceEngineType.AZURE_NEURAL_MM).effectiveVoiceId(BurmeseVoiceProfile.NILA),
        )
        assertEquals(
            "nova",
            malePollutedConfig.copy(engine = NeuralVoiceEngineType.OPENAI_TTS).effectiveVoiceId(BurmeseVoiceProfile.NILA),
        )
    }

    @Test
    fun geminiTtsPayload_enforcesStrictGenderVoiceAndCleanBurmeseTextWithoutEnglishDirectiveLeak() {
        val malePayload = NeuralVoiceEngine.buildGeminiTtsJsonPayload(
            text = "မင်္ဂလာပါ",
            voiceName = "Iapetus",
            actingStyle = "",
            isFemale = false,
        )
        assertTrue(malePayload.contains("\"voiceName\":\"Iapetus\""))
        assertTrue(malePayload.contains("\"text\":\"မင်္ဂလာပါ\""))
        assertFalse(malePayload.contains("authentic adult"))

        val legacyDefaultStripped = NeuralVoiceEngine.buildGeminiTtsJsonPayload(
            text = "မင်္ဂလာပါ",
            voiceName = "Achernar",
            actingStyle = "Narrate in natural, expressive Burmese movie recap style with engaging pacing and clear emotion.",
            isFemale = true,
        )
        assertTrue(legacyDefaultStripped.contains("\"voiceName\":\"Achernar\""))
        assertTrue(legacyDefaultStripped.contains("\"text\":\"မင်္ဂလာပါ\""))
        assertFalse(legacyDefaultStripped.contains("Narrate in natural"))

        val correctedMaleVoice = NeuralVoiceEngine.buildGeminiTtsJsonPayload(
            text = "မင်္ဂလာပါ",
            voiceName = "Kore", // Female voice accidentally passed for Male mode -> must force Male voice
            actingStyle = "",
            isFemale = false,
        )
        assertTrue(correctedMaleVoice.contains("\"voiceName\":\"Charon\""))

        val sampleRate = 24_000
        val wave = ShortArray(2400) { idx ->
            (kotlin.math.sin(2.0 * kotlin.math.PI * 220.0 * idx / sampleRate) * 14_000.0).toInt().toShort()
        }
        val shapedMale = PcmWavUtils.shapeVoiceTimbreMono(
            samples = wave,
            sampleRate = sampleRate,
            warmthDb = 4.5f,
            clarityDb = 2.0f,
            isMaleTarget = true,
        )
        assertEquals(wave.size, shapedMale.size)
        assertTrue(shapedMale.any { it.toInt() != 0 })

        val azureWithBreaks = NeuralVoiceEngine.buildAzureSsml(
            text = "မင်္ဂလာပါ။ နီလာပါ၊ ဇာတ်လမ်းစမယ်",
            voiceName = "my-MM-NilarNeural",
        )
        assertTrue(azureWithBreaks.contains("။<break time='230ms'/>"))
        assertTrue(azureWithBreaks.contains("၊<break time='120ms'/>"))

        val edgeMalePresets = NeuralVoicePresets.presetsForGender(
            engine = NeuralVoiceEngineType.EDGE_TTS,
            gender = com.example.model.VoiceGender.MALE,
            burmeseOnly = true,
        )
        val edgeFemalePresets = NeuralVoicePresets.presetsForGender(
            engine = NeuralVoiceEngineType.EDGE_TTS,
            gender = com.example.model.VoiceGender.FEMALE,
            burmeseOnly = true,
        )
        assertTrue(edgeMalePresets.all { it.timbre.googleFallbackPitch in 0.64f..0.76f })
        assertTrue(edgeFemalePresets.all { it.timbre.googleFallbackPitch >= 0.95f })
    }

    @Test
    fun resolveAlternateGeminiTtsModel_swapsFlashAndPro() {
        val flash = com.example.model.GeminiTtsModelOption.FLASH_2_5_TTS.modelId
        val pro = com.example.model.GeminiTtsModelOption.PRO_2_5_TTS.modelId
        assertEquals(pro, NeuralVoiceEngine.resolveAlternateGeminiTtsModel(flash))
        assertEquals(flash, NeuralVoiceEngine.resolveAlternateGeminiTtsModel(pro))
        assertEquals(flash, NeuralVoiceEngine.resolveAlternateGeminiTtsModel("unknown-gemini-model"))
    }
}
