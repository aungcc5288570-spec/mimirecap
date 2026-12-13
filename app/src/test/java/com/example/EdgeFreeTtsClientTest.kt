package com.example

import com.example.data.EdgeFreeTtsClient
import com.example.data.NeuralVoiceEngine
import com.example.model.BurmeseVoiceProfile
import com.example.model.NeuralVoiceConfig
import com.example.model.NeuralVoiceEngineType
import com.example.model.NeuralVoicePresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EdgeFreeTtsClientTest {

    @Test
    fun generateSecMsGec_producesV2TokenAndMatchesReferenceVectors() {
        val t1 = 1_700_000_110L
        val t2 = 1_700_000_350L
        val t3 = 1_700_000_450L
        val gec1 = EdgeFreeTtsClient.generateSecMsGec(t1)
        val gec2 = EdgeFreeTtsClient.generateSecMsGec(t2)
        val gec3 = EdgeFreeTtsClient.generateSecMsGec(t3)

        assertEquals(81, gec1.length)
        assertEquals('-', gec1[16])
        val hexOnly = gec1.substring(0, 16) + gec1.substring(17)
        assertTrue(hexOnly.all { it in '0'..'9' || it in 'A'..'F' })
        assertEquals(gec1, gec2)
        assertFalse(gec1 == gec3)

        // Exact reference vectors from rany2/edge-tts drm.generate_sec_ms_gec_v2
        assertEquals(
            "2CD23A2CA0B2595A-F3C846C370E05F9CC83ACC5F995C5F5D87A4D0F14CE8936A0F902E64099E38A2",
            EdgeFreeTtsClient.generateSecMsGec(1_700_000_000L),
        )
        assertEquals(
            "13A529BB85FC8743-1CE99A58621D0639270013A2E9793B897036D350CA6FBDD39B0384CB38E5FD02",
            EdgeFreeTtsClient.generateSecMsGec(1_733_800_000L),
        )
        assertEquals(
            "96C96E3524F5675B-5F3A5AF3F4E0D558A6A28AB0CF66DE29935A1FF2D637D1E59EEFF140CE938F5C",
            EdgeFreeTtsClient.generateSecMsGec(1_796_895_856L),
        )
    }

    @Test
    fun buildEdgeSsml_includesMyMmVoiceAndFormattedProsodyAndXmlEscaping() {
        val ssml = EdgeFreeTtsClient.buildEdgeSsml(
            text = "မင်္ဂလာပါ <Hero> & 'Nilar'",
            voiceName = "my-MM-NilarNeural",
            speechRate = 1.20f,
            pitch = 0.90f,
        )
        assertTrue(ssml.contains("xml:lang='my-MM'"))
        assertTrue(ssml.contains("<voice name='my-MM-NilarNeural'>"))
        assertTrue(ssml.contains("rate='+20%'"))
        assertTrue(ssml.contains("pitch='-10%'"))
        assertTrue(ssml.contains("မင်္ဂလာပါ &lt;Hero&gt; &amp; &apos;Nilar&apos;"))

        val thihaTimbre = EdgeFreeTtsClient.resolveTimbreForVoice("my-MM-ThihaNeural")
        val ssmlThiha = EdgeFreeTtsClient.buildEdgeSsml(
            text = "မင်္ဂလာပါ။ နီလာပါ၊ ဇာတ်လမ်းစမယ်",
            voiceName = "my-MM-ThihaNeural",
            speechRate = thihaTimbre.rateMultiplier,
            pitch = thihaTimbre.pitchMultiplier,
        )
        assertFalse(ssmlThiha.contains("<break"))
        assertTrue(ssmlThiha.contains("<voice name='my-MM-ThihaNeural'>"))
        assertTrue(ssmlThiha.contains("pitch='-8%'"))
        assertTrue(ssmlThiha.contains("မင်္ဂလာပါ။ နီလာပါ၊ ဇာတ်လမ်းစမယ်"))
    }

    @Test
    fun extractBinaryAudioFromEdgeFrame_readsAudioPayloadAfterHeader() {
        val header = "X-RequestId:abc\r\nContent-Type:audio/mpeg\r\nPath:audio\r\n".toByteArray(Charsets.US_ASCII)
        val payload = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x00)
        val frame = ByteArray(2 + header.size + payload.size)
        frame[0] = ((header.size ushr 8) and 0xFF).toByte()
        frame[1] = (header.size and 0xFF).toByte()
        header.copyInto(frame, destinationOffset = 2)
        payload.copyInto(frame, destinationOffset = 2 + header.size)

        val extracted = EdgeFreeTtsClient.extractBinaryAudioFromEdgeFrame(frame)
        assertEquals(payload.toList(), extracted.toList())
    }

    @Test
    fun freeVoicePresetsAndFallbackMapping_supportOnlyBurmeseMaleAndFemaleVoicesWithoutKeys() {
        val edgePresets = NeuralVoicePresets.presetsFor(NeuralVoiceEngineType.EDGE_TTS)
        assertEquals(14, edgePresets.size)
        assertTrue(edgePresets.all { it.isBurmeseNative && it.voiceIdOrName.startsWith("my-MM-") })
        val burmeseMale = NeuralVoicePresets.presetsForGender(
            engine = NeuralVoiceEngineType.EDGE_TTS,
            gender = com.example.model.VoiceGender.MALE,
            burmeseOnly = true,
        )
        val burmeseFemale = NeuralVoicePresets.presetsForGender(
            engine = NeuralVoiceEngineType.EDGE_TTS,
            gender = com.example.model.VoiceGender.FEMALE,
            burmeseOnly = true,
        )
        assertEquals(8, burmeseMale.size)
        assertEquals(6, burmeseFemale.size)
        assertTrue(burmeseMale.all { !it.isFemale && it.isBurmeseNative })
        assertTrue(burmeseFemale.all { it.isFemale && it.isBurmeseNative })
        assertTrue(edgePresets.any { it.voiceIdOrName == "my-MM-ThihaNeural#minkhant" })
        assertTrue(edgePresets.any { it.voiceIdOrName == "my-MM-ThihaNeural#chan" })
        assertTrue(edgePresets.any { it.voiceIdOrName == "my-MM-NilarNeural#maythu" })
        assertFalse(
            NeuralVoicePresets.isFemaleVoice(
                engine = NeuralVoiceEngineType.EDGE_TTS,
                voiceIdOrName = "my-MM-ThihaNeural#chan",
                fallbackIsFemale = true,
            )
        )
        val chanTimbre = EdgeFreeTtsClient.resolveTimbreForVoice("my-MM-ThihaNeural#chan")
        assertEquals(0.85f, chanTimbre.pitchMultiplier, 0.001f)
        assertEquals(0.90f, chanTimbre.rateMultiplier, 0.001f)
        assertEquals("my-MM-ThihaNeural", EdgeFreeTtsClient.baseVoiceId("my-MM-ThihaNeural#chan"))

        val defaultConfig = NeuralVoiceConfig()
        assertEquals(NeuralVoiceEngineType.EDGE_TTS, defaultConfig.engine)
        assertTrue(defaultConfig.isEngineReady(NeuralVoiceEngineType.EDGE_TTS))
        assertFalse(defaultConfig.isEngineReady(NeuralVoiceEngineType.ELEVENLABS))

        val fallbackThiha = NeuralVoiceEngine.resolveFreeFallbackEdgeVoice(
            config = defaultConfig.copy(engine = NeuralVoiceEngineType.ELEVENLABS),
            profile = BurmeseVoiceProfile.THIHA,
            text = "ဒီဇာတ်ကားက အရမ်းကောင်းတယ်",
        )
        assertEquals("my-MM-ThihaNeural", fallbackThiha)

        val fallbackNilar = NeuralVoiceEngine.resolveFreeFallbackEdgeVoice(
            config = defaultConfig.copy(engine = NeuralVoiceEngineType.GEMINI_TTS, geminiVoiceName = "Kore"),
            profile = BurmeseVoiceProfile.NILA,
            text = "မင်္ဂလာပါ",
        )
        assertEquals("my-MM-NilarNeural", fallbackNilar)

        // Expressive non-default presets must map to distinct Burmese voice personas in free fallback mode
        assertEquals(
            "my-MM-ThihaNeural#kyawzin",
            NeuralVoiceEngine.resolveFreeFallbackEdgeVoice(
                config = defaultConfig.copy(engine = NeuralVoiceEngineType.GEMINI_TTS, geminiVoiceName = "Fenrir"),
                profile = BurmeseVoiceProfile.THIHA,
                text = "ဇာတ်လမ်း",
            ),
        )
        assertEquals(
            "my-MM-ThihaNeural#minkhant",
            NeuralVoiceEngine.resolveFreeFallbackEdgeVoice(
                config = defaultConfig.copy(engine = NeuralVoiceEngineType.GEMINI_TTS, geminiVoiceName = "Algenib"),
                profile = BurmeseVoiceProfile.THIHA,
                text = "ဇာတ်လမ်း",
            ),
        )
        assertEquals(
            "my-MM-NilarNeural#zarchi",
            NeuralVoiceEngine.resolveFreeFallbackEdgeVoice(
                config = defaultConfig.copy(engine = NeuralVoiceEngineType.OPENAI_TTS, openAiVoice = "coral"),
                profile = BurmeseVoiceProfile.NILA,
                text = "ဇာတ်လမ်း",
            ),
        )
        assertEquals(
            "my-MM-NilarNeural#sumyat",
            NeuralVoiceEngine.resolveFreeFallbackEdgeVoice(
                config = defaultConfig.copy(engine = NeuralVoiceEngineType.GEMINI_TTS, geminiVoiceName = "Sulafat"),
                profile = BurmeseVoiceProfile.NILA,
                text = "ဇာတ်လမ်း",
            ),
        )

        val minkhantTimbre = EdgeFreeTtsClient.resolveTimbreForVoice("my-MM-ThihaNeural#minkhant")
        val kyawzinTimbre = EdgeFreeTtsClient.resolveTimbreForVoice("my-MM-ThihaNeural#kyawzin")
        val kohtetTimbre = EdgeFreeTtsClient.resolveTimbreForVoice("my-MM-ThihaNeural#kohtet")
        assertTrue(minkhantTimbre.pitchMultiplier < kohtetTimbre.pitchMultiplier)
        assertTrue(kohtetTimbre.pitchMultiplier < kyawzinTimbre.pitchMultiplier)
        assertTrue(minkhantTimbre.rateMultiplier < kyawzinTimbre.rateMultiplier)

        assertEquals("my", EdgeFreeTtsClient.mapVoiceToGoogleLang("my-MM-NilarNeural", "မင်္ဂလာပါ"))
        assertEquals("th", EdgeFreeTtsClient.mapVoiceToGoogleLang("th-TH-PremwadeeNeural", "สวัสดี"))
    }

    @Test
    fun normalizeSpeechTextForNaturalPronunciation_cleansMarkdownEmojisAndAddsBurmesePauses() {
        val raw = "## 🎬 **အပိုင်း (၁)** 🚀\n- မင်္ဂလာပါ။နီလာပါ၊အားလုံးကောင်းကြလား✨"
        val cleaned = EdgeFreeTtsClient.normalizeSpeechTextForNaturalPronunciation(raw)

        assertFalse(cleaned.contains("##"))
        assertFalse(cleaned.contains("**"))
        assertFalse(cleaned.contains("🎬"))
        assertFalse(cleaned.contains("🚀"))
        assertTrue(cleaned.contains("အပိုင်း (၁)"))
        assertTrue(cleaned.contains("မင်္ဂလာပါ။ နီလာပါ၊ အားလုံးကောင်းကြလား"))
    }

    @Test
    fun splitTextForFreeTts_neverSplitsInsideMyanmarSyllablesOrCombiningMarks() {
        // Long unspaced Burmese syllable sequence where naive index slicing would chop combining vowels/medials
        val repeatedSyllables = "ကျောင်းသားများကြိုးစားကြ".repeat(12)
        val chunks = EdgeFreeTtsClient.splitTextForFreeTts(repeatedSyllables, maxChars = 45)

        assertTrue(chunks.size > 2)
        assertEquals(repeatedSyllables, chunks.joinToString(""))
        chunks.forEach { chunk ->
            val firstChar = chunk.first()
            val lastChar = chunk.last()
            assertFalse(
                "Chunk must not start with Myanmar dependent combining mark: $chunk",
                firstChar in '\u102B'..'\u103E',
            )
            assertFalse(
                "Chunk must not end on stacked virama: $chunk",
                lastChar == '\u1039',
            )
        }
    }

    @Test
    fun resolveEdgeVoiceForText_routesMyanmarTextToNativeMyMmNeuralVoice() {
        assertEquals(
            "my-MM-ThihaNeural",
            EdgeFreeTtsClient.resolveEdgeVoiceForText("en-US-AndrewMultilingualNeural", "ဒီဇာတ်ကားအရမ်းမိုက်တယ်"),
        )
        assertEquals(
            "my-MM-NilarNeural",
            EdgeFreeTtsClient.resolveEdgeVoiceForText("en-US-AvaMultilingualNeural", "မင်္ဂလာပါရှင်"),
        )
        // Strict gender enforcement overrides mismatched Burmese persona IDs too
        assertEquals(
            "my-MM-ThihaNeural",
            EdgeFreeTtsClient.resolveEdgeVoiceForText("my-MM-NilarNeural", "မင်္ဂလာပါ", preferFemale = false),
        )
        assertEquals(
            "my-MM-NilarNeural",
            EdgeFreeTtsClient.resolveEdgeVoiceForText("my-MM-ThihaNeural#minkhant", "မင်္ဂလာပါ", preferFemale = true),
        )
        assertEquals(
            "my-MM-ThihaNeural#minkhant",
            EdgeFreeTtsClient.resolveEdgeVoiceForText("my-MM-ThihaNeural#minkhant", "ဒီဇာတ်ကား", preferFemale = false),
        )
        assertEquals(
            "my-MM-ThihaNeural",
            EdgeFreeTtsClient.resolveEdgeVoiceForText("en-US-AndrewMultilingualNeural", "Hello movie recap fans", preferFemale = false),
        )
        assertEquals(
            "my-MM-NilarNeural",
            EdgeFreeTtsClient.resolveEdgeVoiceForText("en-US-AndrewMultilingualNeural", "Hello movie recap fans", preferFemale = true),
        )
    }

    @Test
    fun buildEdgeSsmlMessage_andVoiceGenderClassification_avoidFemaleTimestampOrNameLeak() {
        val ts = "Mon Nov 30 2026 00:00:00 GMT+0000 (Coordinated Universal Time)"
        val msg = EdgeFreeTtsClient.buildEdgeSsmlMessage("req123", ts, "<speak/>")
        assertTrue(msg.contains("X-Timestamp:$ts\r\nPath:ssml\r\n"))
        assertFalse(msg.contains("${ts}Z"))

        assertFalse(EdgeFreeTtsClient.isLikelyFemaleVoiceName("my-MM-ThihaNeural"))
        assertFalse(EdgeFreeTtsClient.isLikelyFemaleVoiceName("my-MM-ThihaNeural#minkhant"))
        assertFalse(EdgeFreeTtsClient.isLikelyFemaleVoiceName("my-MM-ThihaNeural#kyawzin"))
        assertFalse(EdgeFreeTtsClient.isLikelyFemaleVoiceName("Iapetus"))
        assertFalse(EdgeFreeTtsClient.isLikelyFemaleVoiceName("Charon"))
        assertFalse(EdgeFreeTtsClient.isLikelyFemaleVoiceName("onyx"))
        assertTrue(EdgeFreeTtsClient.isLikelyFemaleVoiceName("my-MM-NilarNeural"))
        assertTrue(EdgeFreeTtsClient.isLikelyFemaleVoiceName("my-MM-NilarNeural#maythu"))
        assertTrue(EdgeFreeTtsClient.isLikelyFemaleVoiceName("my-MM-NilarNeural#sumyat"))
        assertTrue(EdgeFreeTtsClient.isLikelyFemaleVoiceName("Achernar"))
        assertTrue(EdgeFreeTtsClient.isLikelyFemaleVoiceName("Zephyr"))
        assertTrue(EdgeFreeTtsClient.isLikelyFemaleVoiceName("en-US-AvaMultilingualNeural"))

        // Virtual persona #suffix must be stripped inside Edge SSML <voice name='...'>
        val ssmlVariant = EdgeFreeTtsClient.buildEdgeSsml(
            text = "ဇာတ်လမ်းစပြီ",
            voiceName = "my-MM-ThihaNeural#minkhant",
            speechRate = 1.0f,
            pitch = 0.74f,
        )
        assertTrue(ssmlVariant.contains("<voice name='my-MM-ThihaNeural'>"))
        assertFalse(ssmlVariant.contains("#minkhant"))

        assertTrue(BurmeseVoiceProfile.THIHA.defaultPitch <= 0.86f)
        assertTrue(BurmeseVoiceProfile.THIHA.defaultPitch < BurmeseVoiceProfile.NILA.defaultPitch)
    }

    @Test
    fun pitchShiftPreserveDurationMono_lowersPitchForMaleFallbackWhilePreservingDuration() {
        val sampleRate = 24_000
        val durationSec = 0.5
        val count = (sampleRate * durationSec).toInt()
        val freqHz = 440.0
        val sineWave = ShortArray(count) { i ->
            (kotlin.math.sin(2.0 * kotlin.math.PI * freqHz * i / sampleRate) * 12_000.0).toInt().toShort()
        }

        val shifted = com.example.data.PcmWavUtils.pitchShiftPreserveDurationMono(
            samples = sineWave,
            sampleRate = sampleRate,
            pitchFactor = 0.72f,
        )

        assertEquals(sineWave.size, shifted.size)

        fun countZeroCrossings(buf: ShortArray): Int {
            var crossings = 0
            for (i in 1 until buf.size) {
                if ((buf[i - 1] < 0 && buf[i] >= 0) || (buf[i - 1] >= 0 && buf[i] < 0)) {
                    crossings++
                }
            }
            return crossings
        }

        val origCrossings = countZeroCrossings(sineWave)
        val shiftedCrossings = countZeroCrossings(shifted)
        val ratio = shiftedCrossings.toDouble() / origCrossings.toDouble()
        assertTrue("Expected lower frequency near 0.72x, got ratio=$ratio", ratio in 0.62..0.82)
    }

    @Test
    fun resolveTimbreForVoice_andFreeLocalClone_workWithoutElevenLabsKey() {
        val customMaleId = "my-MM-ThihaNeural#freeclone_p89_r94_w32_c10_chan"
        val customFemaleId = "my-MM-NilarNeural#freeclone_p102_r98_w14_c21_nilar"

        val maleTimbre = EdgeFreeTtsClient.resolveTimbreForVoice(customMaleId)
        assertEquals(0.89f, maleTimbre.pitchMultiplier, 0.001f)
        assertEquals(0.94f, maleTimbre.rateMultiplier, 0.001f)
        assertEquals(3.2f, maleTimbre.warmthDb, 0.05f)
        assertEquals(1.0f, maleTimbre.clarityDb, 0.05f)
        assertFalse(EdgeFreeTtsClient.isLikelyFemaleVoiceName(customMaleId))
        assertTrue(EdgeFreeTtsClient.isLikelyFemaleVoiceName(customFemaleId))

        val engine = NeuralVoiceEngine(context = null)
        val fakeAudioBytes = ByteArray(4096) { idx -> ((idx * 17) and 0xFF).toByte() }

        val maleClone = engine.cloneVoiceLocallyFreeBlocking(
            voiceName = "ချမ်း (Chan)",
            audioBytes = fakeAudioBytes,
            preferMaleHint = true,
        )
        assertEquals(NeuralVoiceEngineType.EDGE_TTS, maleClone.provider)
        assertTrue(maleClone.voiceId.startsWith("my-MM-ThihaNeural#freeclone_"))

        val femaleClone = engine.cloneVoiceLocallyFreeBlocking(
            voiceName = "Nilar Story",
            audioBytes = fakeAudioBytes,
            preferMaleHint = false,
        )
        assertEquals(NeuralVoiceEngineType.EDGE_TTS, femaleClone.provider)
        assertTrue(femaleClone.voiceId.startsWith("my-MM-NilarNeural#freeclone_"))

        val cfg = NeuralVoiceConfig(
            engine = NeuralVoiceEngineType.EDGE_TTS,
            edgeVoiceName = maleClone.voiceId,
            clonedVoices = listOf(maleClone),
        )
        assertTrue(cfg.activeVoiceLabel(BurmeseVoiceProfile.THIHA).contains("Free Clone"))
    }

    @Test
    fun mapVoiceToGoogleLang_andLocaleTag_neverSwitchThihaOrNilarToEnglish() {
        assertEquals("my", EdgeFreeTtsClient.mapVoiceToGoogleLang("my-MM-ThihaNeural", ""))
        assertEquals("my", EdgeFreeTtsClient.mapVoiceToGoogleLang("my-MM-NilarNeural", ""))
        assertEquals("my", EdgeFreeTtsClient.mapVoiceToGoogleLang("Thiha", ""))
        assertEquals("my", EdgeFreeTtsClient.mapVoiceToGoogleLang("Nilar", ""))
        assertEquals("my", EdgeFreeTtsClient.mapVoiceToGoogleLang("unknown-voice", ""))
        assertEquals("my", EdgeFreeTtsClient.mapVoiceToGoogleLang("en-US-AndrewMultilingualNeural", "မင်္ဂလာပါ"))
        assertEquals("en", EdgeFreeTtsClient.mapVoiceToGoogleLang("en-US-AndrewMultilingualNeural", "Hello world"))
        assertEquals("my-MM", EdgeFreeTtsClient.extractLocaleTag("thiha"))
        assertEquals("my-MM", EdgeFreeTtsClient.extractLocaleTag("my-MM-ThihaNeural"))
        assertEquals("my-MM", EdgeFreeTtsClient.extractLocaleTag("my-MM-NilarNeural"))
    }

    @Test
    fun generateSecMsGecV1_producesStandardSha256TokenRoundedTo5Minutes() {
        val t1 = 1_700_000_110L
        val t2 = 1_700_000_350L
        val t3 = 1_700_000_450L
        val v1a = EdgeFreeTtsClient.generateSecMsGecV1(t1)
        val v1b = EdgeFreeTtsClient.generateSecMsGecV1(t2)
        val v1c = EdgeFreeTtsClient.generateSecMsGecV1(t3)

        assertEquals(64, v1a.length)
        assertTrue(v1a.all { it in '0'..'9' || it in 'A'..'F' })
        assertEquals(v1a, v1b)
        assertFalse(v1a == v1c)

        // 1_700_000_000 + 11_644_473_600 = 13_344_473_600 -> rounded down to 300s = 13_344_473_400
        val expectedInput = "133444734000000000${EdgeFreeTtsClient.TRUSTED_CLIENT_TOKEN}"
        val expectedSha256 = java.security.MessageDigest.getInstance("SHA-256")
            .digest(expectedInput.toByteArray(Charsets.US_ASCII))
            .joinToString("") { "%02X".format(it) }
        assertEquals(expectedSha256, EdgeFreeTtsClient.generateSecMsGecV1(1_700_000_000L))
    }

    @Test
    fun ttsPlaybackState_andBurmeseVoiceDropdownIds_preservePitchLoadingAndErrorState() {
        val idle = com.example.model.TtsPlaybackState()
        assertFalse(idle.isSpeaking)
        assertFalse(idle.isLoading)
        assertEquals(null, idle.errorMessage)

        val loading = com.example.model.TtsPlaybackState(isSpeaking = true, isLoading = true)
        assertTrue(loading.isSpeaking)
        assertTrue(loading.isLoading)

        val errored = com.example.model.TtsPlaybackState(errorMessage = "Edge TTS WebSocket failed (HTTP 403)")
        assertEquals("Edge TTS WebSocket failed (HTTP 403)", errored.errorMessage)

        assertEquals(
            "my-MM-ThihaNeural",
            EdgeFreeTtsClient.resolveEdgeVoiceForText("my-MM-ThihaNeural", "မင်္ဂလာပါ", preferFemale = false),
        )
        assertEquals(
            "my-MM-NilarNeural",
            EdgeFreeTtsClient.resolveEdgeVoiceForText("my-MM-NilarNeural", "မင်္ဂလာပါ", preferFemale = true),
        )
        assertEquals(
            "my-MM-ThihaNeural",
            EdgeFreeTtsClient.normalizeStrictEdgeVoiceId("my-MM-ThihaNeural"),
        )
        assertEquals(
            "my-MM-ThihaNeural",
            EdgeFreeTtsClient.normalizeStrictEdgeVoiceId("my-MM-ThihaNeural#minkhant"),
        )
        assertEquals(
            "my-MM-NilarNeural",
            EdgeFreeTtsClient.normalizeStrictEdgeVoiceId("my-MM-NilarNeural"),
        )
        assertEquals(
            "my-MM-NilarNeural",
            EdgeFreeTtsClient.normalizeStrictEdgeVoiceId("my-MM-NilarNeural#maythu"),
        )
        assertEquals(0.92f, EdgeFreeTtsClient.computeEdgeSsmlPitch("my-MM-ThihaNeural", 1.0f), 0.001f)
        assertEquals(1.00f, EdgeFreeTtsClient.computeEdgeSsmlPitch("my-MM-NilarNeural", 1.0f), 0.001f)
    }

    @Test
    fun naraMini_isSelectableAndResolvesReadyMaleAndFemaleVoices() {
        val freshConfig = NeuralVoiceConfig()
        val selectable = NeuralVoicePresets.selectableEnginesFor(freshConfig)
        assertTrue(NeuralVoiceEngineType.EDGE_TTS in selectable)
        assertTrue(NeuralVoiceEngineType.NARA_MINI in selectable)

        val htetReadyConfig = NeuralVoiceConfig(
            engine = NeuralVoiceEngineType.NARA_MINI,
            naraVoiceId = "shoon",
            readyNaraVoices = setOf("htet-myat"),
        )
        assertEquals("htet-myat", htetReadyConfig.effectiveVoiceId(BurmeseVoiceProfile.THIHA))
        assertEquals("shoon", htetReadyConfig.effectiveVoiceId(BurmeseVoiceProfile.NILA))

        val pairReadyConfig = NeuralVoiceConfig(
            engine = NeuralVoiceEngineType.NARA_MINI,
            naraVoiceId = "ko-banyar",
            readyNaraVoices = setOf("ko-banyar", "shoon"),
        )
        assertEquals("ko-banyar", pairReadyConfig.effectiveVoiceId(BurmeseVoiceProfile.THIHA))
        assertEquals("shoon", pairReadyConfig.effectiveVoiceId(BurmeseVoiceProfile.NILA))
        assertEquals("ko-banyar", com.example.data.NaraMiniModelManager.sanitizeVoiceId("KO-BANYAR"))
        assertEquals("htet-myat", com.example.data.NaraMiniModelManager.sanitizeVoiceId("htet-myat"))
    }
}
