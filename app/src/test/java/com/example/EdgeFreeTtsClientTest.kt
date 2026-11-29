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
    fun generateSecMsGec_produces64HexUppercaseAndIsRoundedTo5MinuteWindow() {
        val t1 = 1_700_000_110L
        val t2 = 1_700_000_350L
        val t3 = 1_700_000_450L
        val gec1 = EdgeFreeTtsClient.generateSecMsGec(t1)
        val gec2 = EdgeFreeTtsClient.generateSecMsGec(t2)
        val gec3 = EdgeFreeTtsClient.generateSecMsGec(t3)

        assertEquals(64, gec1.length)
        assertTrue(gec1.all { it in '0'..'9' || it in 'A'..'F' })
        assertEquals(gec1, gec2)
        assertFalse(gec1 == gec3)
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
        assertTrue(ssml.contains("pitch='-4Hz'"))
        assertTrue(ssml.contains("မင်္ဂလာပါ &lt;Hero&gt; &amp; &apos;Nilar&apos;"))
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
    fun freeVoicePresetsAndFallbackMapping_supportBurmeseAndGlobalVoicesWithoutKeys() {
        val edgePresets = NeuralVoicePresets.presetsFor(NeuralVoiceEngineType.EDGE_TTS)
        assertEquals(18, edgePresets.size)
        assertTrue(edgePresets.any { it.voiceIdOrName == "my-MM-ThihaNeural" })
        assertTrue(edgePresets.any { it.voiceIdOrName == "my-MM-NilarNeural" })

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
        assertEquals(
            "en-US-AndrewMultilingualNeural",
            EdgeFreeTtsClient.resolveEdgeVoiceForText("en-US-AndrewMultilingualNeural", "Hello movie recap fans"),
        )
    }
}
