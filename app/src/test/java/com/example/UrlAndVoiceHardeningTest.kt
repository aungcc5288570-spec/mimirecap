package com.example

import com.example.data.AudioStemSeparatorEngine
import com.example.data.CanvasFrameGlEffect
import com.example.data.CanvasLayoutMath
import com.example.data.ComicPdfRecapEngine
import com.example.data.CopyrightShieldEngine
import com.example.data.CopyrightShieldGlEffect
import com.example.data.DeviceThermalTier
import com.example.data.DollarSafeCensorEngine
import com.example.data.EdgeFreeTtsClient
import com.example.data.FastProxyCacheEngine
import com.example.data.MultiLangDubbingEngine
import com.example.data.NaraMiniModelManager
import com.example.data.NaraMiniOnnxSynthesizer
import com.example.data.NaraMiniTextProcessor
import com.example.data.NaraVoiceArtifacts
import com.example.data.NeuralVoiceEngine
import com.example.data.PcmWavUtils
import com.example.data.RenderSafetyProfile
import com.example.data.UrlMetadataAndCaptionExtractor
import com.example.data.UrlVideoDownloader
import com.example.data.VoiceRealityEngine
import com.example.model.CanvasAspectRatio
import com.example.model.CanvasBackgroundStyle
import com.example.model.CopyrightShieldConfig
import com.example.model.CropSpec
import com.example.model.DubbingLanguage
import com.example.model.EmotionRealityPreset
import com.example.model.NeuralVoiceConfig
import com.example.model.NeuralVoiceEngineType
import com.example.model.RecapTargetLanguage
import com.example.model.SceneEmotion
import com.example.model.SrtCue
import com.example.model.VideoScaleMode
import com.example.model.VideoUpscaleTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

class UrlAndVoiceHardeningTest {

    @Test
    fun normalizeAndExtractShareUrl_extractsUrlsFromShareTextAndBareDomains() {
        val ytShare = "Check out this awesome recap!\nhttps://youtu.be/dQw4w9WgXcQ?si=abc123\n#MovieRecap"
        assertEquals(
            "https://youtu.be/dQw4w9WgXcQ?si=abc123",
            UrlMetadataAndCaptionExtractor.normalizeAndExtractShareUrl(ytShare),
        )

        val tiktokShare = "Watch part 2 here: https://www.tiktok.com/@creator/video/7390011223344556677!"
        assertEquals(
            "https://www.tiktok.com/@creator/video/7390011223344556677",
            UrlMetadataAndCaptionExtractor.normalizeAndExtractShareUrl(tiktokShare),
        )

        val bareDomain = "youtube.com/watch?v=abcDEF12345"
        assertEquals(
            "https://youtube.com/watch?v=abcDEF12345",
            UrlMetadataAndCaptionExtractor.normalizeAndExtractShareUrl(bareDomain),
        )

        assertNull(UrlMetadataAndCaptionExtractor.normalizeAndExtractShareUrl("javascript:alert(1)"))
        assertNull(UrlMetadataAndCaptionExtractor.normalizeAndExtractShareUrl("file:///sdcard/Download/clip.mp4"))
        assertNull(UrlMetadataAndCaptionExtractor.normalizeAndExtractShareUrl("   not a url   "))
    }

    @Test
    fun extractYouTubeVideoId_handlesShareTextAndShortLinks() {
        val shareText = "Movie Recap Part 1 https://youtu.be/aqz-KE-bpKQ?t=12"
        assertEquals("aqz-KE-bpKQ", UrlMetadataAndCaptionExtractor.extractYouTubeVideoId(shareText))
        assertEquals(
            "dQw4w9WgXcQ",
            UrlMetadataAndCaptionExtractor.extractYouTubeVideoId("https://www.youtube.com/shorts/dQw4w9WgXcQ"),
        )
    }

    @Test
    fun urlVideoDownloader_validatesContainersAndRejectsHtmlErrorPayloads() {
        val htmlBytes = "<!DOCTYPE html><html><body>403 Forbidden</body></html>".toByteArray()
        assertTrue(UrlVideoDownloader.isLikelyHtmlOrTextErrorBytes(htmlBytes))
        assertFalse(UrlVideoDownloader.isLikelyValidVideoContainerPrefix(htmlBytes))

        val jsonErrBytes = """{"error":"expired link"}""".toByteArray()
        assertTrue(UrlVideoDownloader.isLikelyHtmlOrTextErrorBytes(jsonErrBytes))

        // ISO BMFF ftyp box header (size 20 + "ftypisom")
        val mp4Header = byteArrayOf(
            0x00, 0x00, 0x00, 0x14,
            'f'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(), 'p'.code.toByte(),
            'i'.code.toByte(), 's'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(),
            0x00, 0x00, 0x00, 0x01,
        )
        assertFalse(UrlVideoDownloader.isLikelyHtmlOrTextErrorBytes(mp4Header))
        assertTrue(UrlVideoDownloader.isLikelyValidVideoContainerPrefix(mp4Header))

        val root = createTempDirectory("url_dl_cache_test").toFile()
        try {
            val fakeHtmlFile = File(root, "bad_video.mp4").apply {
                writeBytes(htmlBytes + ByteArray(40_000) { ' '.code.toByte() })
            }
            assertFalse(UrlVideoDownloader.isLikelyValidCachedVideoFile(fakeHtmlFile))

            val validMp4File = File(root, "good_video.mp4").apply {
                writeBytes(mp4Header + ByteArray(40_000) { 0x11 })
            }
            assertTrue(UrlVideoDownloader.isLikelyValidCachedVideoFile(validMp4File))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun naraModelValidation_rejectsHtmlAndTinyFilesAcceptsValidBinaryHeader() {
        val root = createTempDirectory("nara_model_test").toFile()
        try {
            val htmlOnnx = File(root, "model.onnx").apply {
                writeText("<html><body>Entry not found</body></html>".padEnd(8192, ' '))
            }
            assertTrue(NaraMiniModelManager.looksLikeHtmlOrErrorText(htmlOnnx))
            assertFalse(NaraMiniModelManager.isLikelyValidOnnxFile(htmlOnnx))

            val jsonAsOnnx = File(root, "json_err.onnx").apply {
                writeText("""{"error":"not found"}""".padEnd(8192, ' '))
            }
            assertFalse(NaraMiniModelManager.isLikelyValidOnnxFile(jsonAsOnnx))

            val tinyOnnx = File(root, "tiny.onnx").apply {
                writeBytes(byteArrayOf(0x08, 0x07, 0x12, 0x04))
            }
            assertFalse(NaraMiniModelManager.isLikelyValidOnnxFile(tinyOnnx))

            val validBinaryOnnx = File(root, "encoder.onnx").apply {
                writeBytes(ByteArray(8192) { (it and 0x7F).toByte() }.apply {
                    this[0] = 0x08
                    this[1] = 0x0A
                })
            }
            assertFalse(NaraMiniModelManager.looksLikeHtmlOrErrorText(validBinaryOnnx))
            assertTrue(NaraMiniModelManager.isLikelyValidOnnxFile(validBinaryOnnx))

            val decoderOnnx = File(root, "decoder.onnx").apply {
                writeBytes(ByteArray(8192) { (it and 0x7F).toByte() }.apply {
                    this[0] = 0x08
                    this[1] = 0x0A
                })
            }
            val voiceJson = File(root, "voice.json").apply {
                writeText("""{"sample_rate":24000,"style_vectors":[[0.1,0.2]]}""")
            }
            val badData = File(root, "decoder.onnx.data").apply {
                writeText("<!DOCTYPE html><html>404 Not Found</html>")
            }
            val brokenArtifacts = NaraVoiceArtifacts(
                voiceId = "ko-banyar",
                rootRepoDir = root,
                voiceDir = root,
                encoderFile = validBinaryOnnx,
                decoderFile = decoderOnnx,
                monolithicModelFile = null,
                voiceJsonFile = voiceJson,
                configJsonFile = null,
            )
            assertFalse(brokenArtifacts.hasNoBadExternalData)
            assertFalse(brokenArtifacts.isComplete)

            badData.writeBytes(ByteArray(4096) { 0x22 })
            assertTrue(brokenArtifacts.hasNoBadExternalData)
            assertTrue(brokenArtifacts.isComplete)
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun naraAudioNormalization_rejectsSilentAndNonFiniteWavesAcceptsAudibleSignal() {
        val allZero = FloatArray(1024) { 0f }
        assertTrue(NaraMiniOnnxSynthesizer.floatWaveToNormalizedPcm16(allZero).isEmpty())

        val allNaN = FloatArray(1024) { Float.NaN }
        assertTrue(NaraMiniOnnxSynthesizer.floatWaveToNormalizedPcm16(allNaN).isEmpty())

        val tooQuiet = FloatArray(1024) { 1e-6f }
        assertTrue(NaraMiniOnnxSynthesizer.floatWaveToNormalizedPcm16(tooQuiet).isEmpty())

        // Audible sine wave with a stray NaN sample mixed in
        val audibleWithNan = FloatArray(1200) { i ->
            if (i == 500) Float.NaN else sin(i * 0.1f) * 0.6f
        }
        val pcm = NaraMiniOnnxSynthesizer.floatWaveToNormalizedPcm16(audibleWithNan)
        assertEquals(1200, pcm.size)
        assertTrue(NaraMiniOnnxSynthesizer.hasAudiblePcm(pcm))
        assertTrue(NeuralVoiceEngine.hasAudiblePcmSamples(pcm))

        // Wrap PCM into WAV and verify byte-level + streaming file audibility detection
        val rawLe = ByteArray(pcm.size * 2)
        for (i in pcm.indices) {
            val s = pcm[i].toInt()
            rawLe[i * 2] = (s and 0xFF).toByte()
            rawLe[i * 2 + 1] = ((s ushr 8) and 0xFF).toByte()
        }
        val wavBytes = NeuralVoiceEngine.wrapRawPcmAsWavBytes(rawLe, 24_000)
        assertTrue(NeuralVoiceEngine.isValidPcmWavBytes(wavBytes))
        assertTrue(NeuralVoiceEngine.hasAudiblePcmSignal(wavBytes))

        val silentWav = NeuralVoiceEngine.wrapRawPcmAsWavBytes(ByteArray(2400), 24_000)
        assertTrue(NeuralVoiceEngine.isValidPcmWavBytes(silentWav))
        assertFalse(NeuralVoiceEngine.hasAudiblePcmSignal(silentWav))

        val root = createTempDirectory("wav_stream_test").toFile()
        try {
            val audibleFile1 = File(root, "seg1.wav").apply { writeBytes(wavBytes) }
            val silentFile = File(root, "silent.wav").apply { writeBytes(silentWav) }
            val corruptFile = File(root, "corrupt.wav").apply { writeText("<html>not wav</html>") }
            assertTrue(NeuralVoiceEngine.hasAudiblePcmSignal(audibleFile1))
            assertFalse(NeuralVoiceEngine.hasAudiblePcmSignal(silentFile))
            assertFalse(NeuralVoiceEngine.hasAudiblePcmSignal(corruptFile))

            // Second segment at different sample rate (16kHz) to verify streaming resampled stitch
            val raw16k = ByteArray(1600 * 2)
            for (i in 0 until 1600) {
                val s = (sin(i * 0.15) * 14_000.0).toInt().toShort()
                raw16k[i * 2] = (s.toInt() and 0xFF).toByte()
                raw16k[i * 2 + 1] = ((s.toInt() ushr 8) and 0xFF).toByte()
            }
            val seg2 = File(root, "seg2_16k.wav").apply {
                writeBytes(NeuralVoiceEngine.wrapRawPcmAsWavBytes(raw16k, 16_000))
            }
            val stitchedOut = File(root, "stitched.wav")
            val concatRes = PcmWavUtils.concatenateMonoWavFiles(
                wavFiles = listOf(audibleFile1, seg2),
                pauseMs = 100,
                targetSampleRate = 24_000,
                outWavFile = stitchedOut,
            )
            assertEquals(24_000, concatRes.sampleRate)
            // 1200 samples + 2400 pause (100ms @ 24kHz) + ~2400 resampled samples (1600 @ 16kHz -> 24kHz)
            assertTrue(concatRes.totalSamples >= 5_800L)
            assertTrue(stitchedOut.exists() && stitchedOut.length() > 44L)
            assertTrue(NeuralVoiceEngine.hasAudiblePcmSignal(stitchedOut))
        } finally {
            root.deleteRecursively()
        }

        val fallback = NaraMiniOnnxSynthesizer.buildReadableFallbackPhonemes("မင်္ဂလာပါ 2026")
        assertNotNull(fallback)
        assertTrue(fallback.isNotBlank())
    }

    @Test
    fun edgeAndNaraVoiceRouting_identifiesGendersAndClampsTokensSafely() {
        assertTrue(EdgeFreeTtsClient.isLikelyFemaleVoiceName("shoon"))
        assertTrue(EdgeFreeTtsClient.isLikelyFemaleVoiceName("thazin"))
        assertTrue(EdgeFreeTtsClient.isLikelyFemaleVoiceName("my-MM-NilarNeural"))
        assertFalse(EdgeFreeTtsClient.isLikelyFemaleVoiceName("ko-banyar"))
        assertFalse(EdgeFreeTtsClient.isLikelyFemaleVoiceName("htet-myat"))
        assertFalse(EdgeFreeTtsClient.isLikelyFemaleVoiceName("my-MM-ThihaNeural"))

        assertEquals(
            "my-MM-NilarNeural",
            EdgeFreeTtsClient.normalizeStrictEdgeVoiceId("my-MM-NilarNeural#maythu"),
        )
        assertEquals(
            "my-MM-ThihaNeural",
            EdgeFreeTtsClient.normalizeStrictEdgeVoiceId("ko-banyar"),
        )

        val longBurmese = "မင်္ဂလာပါခင်ဗျာ။ ".repeat(20)
        val chunks = NaraMiniTextProcessor.splitTextIntoSynthesisChunks(longBurmese, maxChars = 95)
        assertTrue(chunks.size >= 3)
        assertTrue(chunks.all { it.length <= 95 && it.isNotEmpty() })

        val vocab = mapOf("a" to 1, "b" to 50, "c" to 300)
        val tokens = NaraMiniTextProcessor.tokenizePhonemes("abc", vocab, maxTokenId = 100)
        assertEquals(listOf(0L, 1L, 50L, 0L), tokens.toList())
    }

    @Test
    fun freeVoiceCloning_distinguishesMaleAndFemaleF0WithSilencePadding() {
        val engine = NeuralVoiceEngine(context = null)
        // Build 1.2s mono 16kHz PCM with leading & trailing silence: 115 Hz male fundamental + 2nd harmonic
        val malePcm = ShortArray(19_200) { idx ->
            if (idx < 2_400 || idx > 16_000) 0
            else {
                val t = idx / 16_000.0
                val wave = 0.72 * sin(2.0 * PI * 115.0 * t) + 0.25 * sin(2.0 * PI * 230.0 * t)
                (wave * 15_000.0).toInt().toShort()
            }
        }
        // Build 1.2s mono 16kHz PCM: 220 Hz female fundamental + 2nd harmonic
        val femalePcm = ShortArray(19_200) { idx ->
            if (idx < 2_400 || idx > 16_000) 0
            else {
                val t = idx / 16_000.0
                val wave = 0.72 * sin(2.0 * PI * 220.0 * t) + 0.25 * sin(2.0 * PI * 440.0 * t)
                (wave * 15_000.0).toInt().toShort()
            }
        }

        val maleEntry = engine.cloneVoiceLocallyFreeBlocking(
            voiceName = "Test Speaker A",
            audioBytes = byteArrayOf(0x52, 0x49, 0x46, 0x46),
            preferMaleHint = null,
            decodedMono16kOverride = malePcm,
        )
        val femaleEntry = engine.cloneVoiceLocallyFreeBlocking(
            voiceName = "Test Speaker B",
            audioBytes = byteArrayOf(0x52, 0x49, 0x46, 0x46),
            preferMaleHint = null,
            decodedMono16kOverride = femalePcm,
        )

        assertEquals(NeuralVoiceEngineType.EDGE_TTS, maleEntry.provider)
        assertTrue(maleEntry.voiceId.startsWith("my-MM-ThihaNeural#freeclone_"))
        assertTrue(femaleEntry.voiceId.startsWith("my-MM-NilarNeural#freeclone_"))
    }

    @Test
    fun dollarSafeCensorEngine_scansMasksAndOverlaysCleanBeepTone() {
        val cues = listOf(
            SrtCue(1, 0L, 3_000L, "သူက ရန်သူကို သတ်ပစ် လိုက်ပြီး သွေးထွက် ကုန်တယ်။"),
            SrtCue(2, 3_000L, 6_000L, "What the fuck did he just say about murder?"),
            SrtCue(3, 6_000L, 9_000L, "ပြီးတော့ သူတို့ အိမ်ပြန်သွားကြတယ်။"),
        )
        val fullScript = cues.joinToString("\n") { it.text }
        val report = DollarSafeCensorEngine.scanScriptAndCues(fullScript, cues)

        assertTrue(report.totalHitCount >= 4)
        assertEquals(2, report.cueHits.size)
        assertTrue(report.flaggedTerms.any { it.contains("သတ်ပစ်") })
        assertTrue(report.flaggedTerms.any { it.equals("fuck", ignoreCase = true) })

        val masked = DollarSafeCensorEngine.maskSensitiveText(fullScript)
        assertFalse(masked.contains("သတ်ပစ်"))
        assertFalse(masked.contains("သွေးထွက်"))
        assertFalse(masked.contains("fuck", ignoreCase = true))
        assertTrue(masked.contains("***"))
        assertTrue(masked.contains("f***"))

        val beep = DollarSafeCensorEngine.synthesizeCleanBeepSamples(durationMs = 400, sampleRate = 16_000)
        assertEquals(6_400, beep.size)
        assertEquals(0, beep.first().toInt())
        assertTrue(beep.maxOf { abs(it.toInt()) } > 8_000)

        // Verify beep overlay writes clean signal into silent speech PCM
        val baseSpeech = ShortArray(16_000) { 100 }
        val beeped = DollarSafeCensorEngine.overlayBeepAtRangesMono(
            samplesMono = baseSpeech,
            sampleRate = 16_000,
            rangesMs = listOf(200L to 650L),
        )
        assertEquals(baseSpeech.size, beeped.size)
        assertTrue((4_000..5_000).maxOf { abs(beeped[it].toInt()) } > 8_000)
        assertTrue(abs(beeped[100].toInt()) <= 100)
    }

    @Test
    fun multiLangDubbingEngine_parsesNumberedTranslationsAndRoutesLocales() {
        val prompt = MultiLangDubbingEngine.buildTranslationPrompt(
            batchLines = listOf("ပထမစာကြောင်း", "ဒုတိယစာကြောင်း"),
            targetLanguage = DubbingLanguage.THAI,
        )
        assertTrue(prompt.contains("[1]"))
        assertTrue(prompt.contains("[2]"))

        val parsed = MultiLangDubbingEngine.parseNumberedTranslatedLines(
            rawResponse = """
                ```
                [1] First heroic line here.
                2) Second dramatic reveal.
                ```
            """.trimIndent(),
            expectedCount = 3,
            fallbacks = listOf("f1", "f2", "f3 fallback"),
        )
        assertEquals("First heroic line here.", parsed[0])
        assertEquals("Second dramatic reveal.", parsed[1])
        assertEquals("f3 fallback", parsed[2])

        // Non-Burmese allowed only when allowNonBurmeseLocale = true
        assertEquals(
            "my-MM-NilarNeural",
            EdgeFreeTtsClient.resolveEdgeVoiceForText("en-US-AvaNeural", "Hello", allowNonBurmeseLocale = false),
        )
        assertEquals(
            "en-US-AvaNeural",
            EdgeFreeTtsClient.resolveEdgeVoiceForText("en-US-AvaNeural", "Hello", allowNonBurmeseLocale = true),
        )
        assertEquals(
            "th-TH-NiwatNeural",
            EdgeFreeTtsClient.resolveEdgeVoiceForText("th-TH-NiwatNeural", "สวัสดี", allowNonBurmeseLocale = true),
        )
    }

    @Test
    fun audioStemSeparator_suppressesCenterVocalWhilePreservingBassAndStereoSfx() {
        val sampleRate = 24_000
        val frames = 12_000 // 0.5s

        // Case A: pure center-panned 900 Hz spoken vocal core (L == R) -> heavily suppressed
        val centerVocal = ShortArray(frames * 2)
        for (i in 0 until frames) {
            val s = (sin(2.0 * PI * 900.0 * i / sampleRate) * 14_000.0).toInt().toShort()
            centerVocal[i * 2] = s
            centerVocal[i * 2 + 1] = s
        }
        val vocalRemoved = AudioStemSeparatorEngine.extractMovieSfxStemFromInterleaved(
            interleavedPcm = centerVocal,
            channels = 2,
            sampleRate = sampleRate,
            strength = 0.90f,
        )
        fun rms(arr: ShortArray): Double = sqrt(arr.sumOf { (it.toDouble() * it.toDouble()) } / arr.size.coerceAtLeast(1))
        val vocalRemovedRms = rms(vocalRemoved)
        assertTrue("Expected center 900 Hz vocal to be suppressed (< 3500 RMS), got $vocalRemovedRms", vocalRemovedRms < 3500.0)

        // Case B: sub-bass 90 Hz explosion (center) + opposite-phase stereo SFX (L = +s, R = -s) -> strongly preserved
        val sfxMix = ShortArray(frames * 2)
        for (i in 0 until frames) {
            val bass = sin(2.0 * PI * 90.0 * i / sampleRate) * 9_000.0
            val stereoFx = sin(2.0 * PI * 320.0 * i / sampleRate) * 8_000.0
            sfxMix[i * 2] = (bass + stereoFx).toInt().toShort()
            sfxMix[i * 2 + 1] = (bass - stereoFx).toInt().toShort()
        }
        val sfxIsolated = AudioStemSeparatorEngine.extractMovieSfxStemFromInterleaved(
            interleavedPcm = sfxMix,
            channels = 2,
            sampleRate = sampleRate,
            strength = 0.90f,
        )
        val sfxRms = rms(sfxIsolated)
        assertTrue("Expected bass+side SFX to stay energetic (> 5500 RMS), got $sfxRms", sfxRms > 5500.0)
        assertTrue("SFX stem should exceed suppressed center vocal stem", sfxRms > vocalRemovedRms * 2.5)

        // Mono fallback sanity check
        val monoInput = ShortArray(frames) { i -> (sin(2.0 * PI * 80.0 * i / sampleRate) * 10_000.0).toInt().toShort() }
        val monoSfx = AudioStemSeparatorEngine.extractMovieSfxStemMonoFallback(monoInput, sampleRate, 0.85f)
        assertEquals(frames, monoSfx.size)
        assertTrue(rms(monoSfx) > 3500.0)
    }

    @Test
    fun copyrightShield_25dCinemaParallaxAnd60fpsActivationAndOverscan() {
        val baseOff = CopyrightShieldConfig()
        assertTrue(CopyrightShieldGlEffect(baseOff).isNoOp(1280, 720))

        val parallaxOnly = CopyrightShieldConfig(
            enabled = false,
            cinemaParallaxEnabled = true,
            cinemaParallaxStrength = 0.80f,
        )
        assertFalse(CopyrightShieldGlEffect(parallaxOnly).isNoOp(1280, 720))
        val params = CopyrightShieldEngine.computeShaderParams(parallaxOnly)
        assertTrue(params.cinemaParallaxEnabled)
        assertTrue("Overscan scale (${params.effectiveScale}) must exceed 1.07x to avoid black corners", params.effectiveScale > 1.07f)
        assertTrue(CopyrightShieldEngine.estimateProtectionScore(parallaxOnly) > 0)

        val fpsOnly = CopyrightShieldConfig(
            enabled = false,
            smooth60FpsEnabled = true,
        )
        assertFalse(CopyrightShieldGlEffect(fpsOnly).isNoOp(1920, 1080))
    }

    @Test
    fun globalFiveLanguageCulturalSlang_promptsParsersAndVoiceRouting() {
        assertEquals(5, DubbingLanguage.entries.size)
        assertEquals("id-ID-GadisNeural", DubbingLanguage.INDONESIAN.edgeVoiceForGender(isFemale = true))
        assertEquals("ja-JP-KeitaNeural", DubbingLanguage.JAPANESE.edgeVoiceForGender(isFemale = false))

        assertEquals(
            "id-ID-GadisNeural",
            EdgeFreeTtsClient.resolveEdgeVoiceForText("id-ID-GadisNeural", "Gila sih ini", allowNonBurmeseLocale = true),
        )
        assertEquals("id", EdgeFreeTtsClient.mapVoiceToGoogleLang("id-ID-ArdiNeural"))
        assertEquals("ja", EdgeFreeTtsClient.mapVoiceToGoogleLang("ja-JP-NanamiNeural"))

        val indoPrompt = MultiLangDubbingEngine.buildTranslationPrompt(
            batchLines = listOf("သူက နောက်ဆုံးမှာ လျှို့ဝှက်ချက်ကို ဖော်ထုတ်လိုက်တယ်"),
            targetLanguage = DubbingLanguage.INDONESIAN,
            useCulturalSlang = true,
            includeMetadataHeader = true,
        )
        assertTrue(indoPrompt.contains("Bahasa Indonesia Gaul"))
        assertTrue(indoPrompt.contains("[TITLE]"))
        assertTrue(indoPrompt.contains("[HOOK]"))
        assertTrue(indoPrompt.contains("[TAGS]"))

        val packed = MultiLangDubbingEngine.parseTranslationPack(
            rawResponse = """
                [TITLE] Gila Sih! Plot Twist Paling Bikin Merinding
                [HOOK] Jangan skip, ending-nya beneran di luar dugaan!
                [TAGS] #alurcerita #reviewfilm #plottwist #fyp
                [1] Akhirnya dia bongkar semua rahasia kelam itu!
            """.trimIndent(),
            expectedCount = 1,
            fallbacks = listOf("fallback"),
            targetLanguage = DubbingLanguage.INDONESIAN,
        )
        assertEquals("Gila Sih! Plot Twist Paling Bikin Merinding", packed.viralTitle)
        assertEquals("Jangan skip, ending-nya beneran di luar dugaan!", packed.viralHook)
        assertEquals("#alurcerita #reviewfilm #plottwist #fyp", packed.viralHashtags)
        assertEquals("Akhirnya dia bongkar semua rahasia kelam itu!", packed.lines[0])
    }

    @Test
    fun aiSuperRes_glEffectThermalGuardBitratesAndCanvasUpscaling() {
        val superResOnly = CopyrightShieldConfig(
            enabled = false,
            aiSuperResEnabled = true,
            superResStrength = 0.80f,
            deblockDenoiseStrength = 0.55f,
            upscaleTarget = VideoUpscaleTarget.UHD_4K,
        )
        assertFalse(CopyrightShieldGlEffect(superResOnly).isNoOp(854, 480))
        assertFalse(
            CanvasFrameGlEffect(
                canvasRatio = CanvasAspectRatio.ORIGINAL,
                scaleMode = VideoScaleMode.FIT,
                backgroundStyle = CanvasBackgroundStyle.BLACK_BARS,
                cropSpec = CropSpec(),
                targetLongEdgePx = 3840,
            ).isNoOp(854, 480)
        )

        val coolProfile = RenderSafetyProfile(
            availableRamMb = 3072L,
            isLowMemory = false,
            thermalTier = DeviceThermalTier.COOL,
            batteryTempCelsius = 33f,
            useChunkedRendering = false,
            segmentDurationMs = 120_000L,
            maxOutputLongEdgePx = 1920,
            cooldownPauseMs = 0L,
            summaryLabel = "COOL",
        )
        val warmProfile = coolProfile.copy(thermalTier = DeviceThermalTier.WARM, batteryTempCelsius = 41f)
        val throttlingProfile = coolProfile.copy(thermalTier = DeviceThermalTier.THROTTLING, isLowMemory = true)

        assertEquals(3840, CopyrightShieldEngine.resolveTargetUpscaleLongEdgePx(superResOnly, coolProfile))
        assertEquals(2560, CopyrightShieldEngine.resolveTargetUpscaleLongEdgePx(superResOnly, warmProfile))
        assertEquals(1280, CopyrightShieldEngine.resolveTargetUpscaleLongEdgePx(superResOnly, throttlingProfile))
        assertEquals(0, CopyrightShieldEngine.resolveTargetUpscaleLongEdgePx(superResOnly.copy(aiSuperResEnabled = false), coolProfile))

        assertEquals(18_000_000, CopyrightShieldEngine.resolveTargetEncoderBitrateBps(superResOnly))
        assertEquals(
            12_000_000,
            CopyrightShieldEngine.resolveTargetEncoderBitrateBps(superResOnly.copy(upscaleTarget = VideoUpscaleTarget.QHD_2K)),
        )
        assertEquals(
            8_500_000,
            CopyrightShieldEngine.resolveTargetEncoderBitrateBps(superResOnly.copy(upscaleTarget = VideoUpscaleTarget.FULL_HD_1080P)),
        )
        assertEquals(
            8_000_000,
            CopyrightShieldEngine.resolveTargetEncoderBitrateBps(
                superResOnly.copy(upscaleTarget = VideoUpscaleTarget.NATIVE, smooth60FpsEnabled = true)
            ),
        )

        val size4k169 = CanvasLayoutMath.computeExportDimensions(CanvasAspectRatio.RATIO_16_9, 854, 480, targetLongEdgePx = 3840)
        assertEquals(3840, size4k169.width)
        assertEquals(2160, size4k169.height)

        val size4k916 = CanvasLayoutMath.computeExportDimensions(CanvasAspectRatio.RATIO_9_16, 480, 854, targetLongEdgePx = 3840)
        assertEquals(2160, size4k916.width)
        assertEquals(3840, size4k916.height)

        val size2k11 = CanvasLayoutMath.computeExportDimensions(CanvasAspectRatio.RATIO_1_1, 640, 640, targetLongEdgePx = 2560)
        assertEquals(2560, size2k11.width)
        assertEquals(2560, size2k11.height)

        val size4kOrig = CanvasLayoutMath.computeExportDimensions(CanvasAspectRatio.ORIGINAL, 854, 480, targetLongEdgePx = 3840)
        assertEquals(3840, size4kOrig.width)
        assertEquals(2158, size4kOrig.height)
    }

    @Test
    fun voiceRealityEngine_detectsSceneEmotionsAndWeavesOrganicBreathingSafely() {
        assertEquals(
            SceneEmotion.PLOT_TWIST,
            VoiceRealityEngine.detectSceneEmotion("တကယ်တော့ မထင်မှတ်ထားတဲ့ လှည့်ကွက်တစ်ခု ဖြစ်နေခဲ့တာပါ?!"),
        )
        assertEquals(
            SceneEmotion.ACTION,
            VoiceRealityEngine.detectSceneEmotion("သူတို့နှစ်ယောက် ပြေးရင်း သေနတ်နဲ့ တိုက်ခိုက်ပေါက်ကွဲကုန်ပါပြီ!"),
        )
        assertEquals(
            SceneEmotion.SUSPENSE,
            VoiceRealityEngine.detectSceneEmotion("မှောင်မိုက်နေတဲ့ အခန်းထဲမှာ တိတ်တဆိတ် လျှို့ဝှက်အန္တရာယ်တစ်ခု စောင့်နေပါတယ်..."),
        )
        assertEquals(
            SceneEmotion.SAD,
            VoiceRealityEngine.detectSceneEmotion("အားလုံးဆုံးရှုံးသွားတဲ့အတွက် မျက်ရည်ကျပြီး ဝမ်းနည်းကြေကွဲနေပါတော့တယ်။"),
        )
        assertEquals(
            SceneEmotion.ACTION,
            VoiceRealityEngine.detectSceneEmotion("Plain neutral line", EmotionRealityPreset.HYPE_ACTION),
        )

        val suspenseTuning = VoiceRealityEngine.computeProsodyTuning(SceneEmotion.SUSPENSE, 0.85f)
        val actionTuning = VoiceRealityEngine.computeProsodyTuning(SceneEmotion.ACTION, 0.85f)
        assertTrue(suspenseTuning.rateMultiplier < actionTuning.rateMultiplier)
        assertTrue(suspenseTuning.pauseMsAfter > actionTuning.pauseMsAfter)

        val sampleRate = 24_000
        val breath = VoiceRealityEngine.synthesizeOrganicBreathSamples(
            sampleRate = sampleRate,
            durationMs = 160,
            strength = 0.70f,
        )
        assertTrue(breath.isNotEmpty())
        val maxBreathAmp = breath.maxOf { abs(it.toInt()) }
        assertTrue(maxBreathAmp in 60..1200)

        // Speech -> 220ms pause -> Speech waveform should gain soft breath intake without clipping
        val totalSamples = sampleRate * 2
        val voice = ShortArray(totalSamples) { i ->
            val t = i.toDouble() / sampleRate
            if (t in 0.1..0.75 || t in 1.05..1.85) {
                (sin(2.0 * PI * 210.0 * t) * 14_000.0).toInt().toShort()
            } else {
                0
            }
        }
        val processed = VoiceRealityEngine.applyBreathingAndEmotionRealityMono(
            samples = voice,
            sampleRate = sampleRate,
            emotion = SceneEmotion.SAD,
            breathingRealism = 0.65f,
            expressiveness = 0.75f,
        )
        assertTrue(processed.size > voice.size)
        val peakProcessed = processed.maxOf { abs(it.toInt()) }
        assertTrue(peakProcessed in 8_000..32_767)

        val baseCfg = NeuralVoiceConfig()
        val offCfg = baseCfg.copy(voiceRealityEnabled = false)
        assertFalse(baseCfg.masteringCacheKeySuffix == offCfg.masteringCacheKeySuffix)
    }

    @Test
    fun comicPdfRecapEngine_computesTimelinePanCropsAndOfflineFallbacksCleanly() {
        val spec = ComicPdfRecapEngine.computePanelTimelineSpec(
            panelCount = 10,
            secondsPerPanel = 4.0f,
        )
        assertEquals(10, spec.panelCount)
        assertEquals(40_000L, spec.totalDurationMs)
        assertEquals(0L to 4_000L, spec.panelCues.first())
        assertEquals(36_000L to 40_000L, spec.panelCues.last())

        // Standard horizontal panel crop
        val startRect = ComicPdfRecapEngine.computeKenBurnsSourceRectF(
            sourceW = 1200,
            sourceH = 900,
            targetW = 720,
            targetH = 1280,
            panelIndex = 0,
            progress = 0f,
        )
        val endRect = ComicPdfRecapEngine.computeKenBurnsSourceRectF(
            sourceW = 1200,
            sourceH = 900,
            targetW = 720,
            targetH = 1280,
            panelIndex = 0,
            progress = 1f,
        )
        assertTrue(startRect.left >= 0f && startRect.right <= 1200f)
        assertTrue(endRect.top >= 0f && endRect.bottom <= 900f)
        assertTrue(endRect.width() < startRect.width())

        // Tall vertical Manhwa strip scrolls downward safely
        val manhwaTop = ComicPdfRecapEngine.computeKenBurnsSourceRectF(
            sourceW = 800,
            sourceH = 3200,
            targetW = 720,
            targetH = 1280,
            panelIndex = 0,
            progress = 0f,
        )
        val manhwaBottom = ComicPdfRecapEngine.computeKenBurnsSourceRectF(
            sourceW = 800,
            sourceH = 3200,
            targetW = 720,
            targetH = 1280,
            panelIndex = 0,
            progress = 1f,
        )
        assertTrue(manhwaBottom.top > manhwaTop.top)
        assertTrue(manhwaBottom.bottom <= 3200f)

        val cues = ComicPdfRecapEngine.buildComicOfflineScriptFallback(
            title = "Solo Hunter Ep 1",
            panelCount = 3,
            totalDurationMs = 12_000L,
            notes = "",
            targetLanguage = RecapTargetLanguage.MYANMAR,
        )
        assertEquals(3, cues.size)
        assertTrue(cues.all { it.text.isNotBlank() && it.endMs > it.startMs })
    }

    @Test
    fun fastProxyCacheEngine_gatesHeavySourcesAndComputesEven480pDimensions() {
        assertFalse(FastProxyCacheEngine.shouldGenerateProxy(854, 480, 15_000L))
        assertFalse(FastProxyCacheEngine.shouldGenerateProxy(1920, 1080, 400L))
        assertTrue(FastProxyCacheEngine.shouldGenerateProxy(1920, 1080, 12_000L))
        assertTrue(FastProxyCacheEngine.shouldGenerateProxy(2160, 3840, 20_000L))

        val (pwLandscape, phLandscape) = FastProxyCacheEngine.computeProxyTargetDimensions(1920, 1080)
        assertEquals(854, pwLandscape)
        assertEquals(480, phLandscape)

        val (pwPortrait, phPortrait) = FastProxyCacheEngine.computeProxyTargetDimensions(1080, 1920)
        assertEquals(480, pwPortrait)
        assertEquals(854, phPortrait)

        val k1 = FastProxyCacheEngine.computeProxyCacheKey("content://media/1", 1920, 1080, 30_000L)
        val k2 = FastProxyCacheEngine.computeProxyCacheKey("content://media/1", 1920, 1080, 30_000L)
        val k3 = FastProxyCacheEngine.computeProxyCacheKey("content://media/2", 1920, 1080, 30_000L)
        assertEquals(k1, k2)
        assertFalse(k1 == k3)

        val tmpDir = createTempDirectory("proxy_evict_test").toFile()
        try {
            for (i in 1..8) {
                val f = File(tmpDir, "proxy_$i.mp4")
                f.writeBytes(byteArrayOf(1, 2, 3))
                f.setLastModified(1_000_000L + i * 1_000L)
            }
            FastProxyCacheEngine.evictOldProxiesIfNeeded(tmpDir, maxFiles = 5)
            val remaining = tmpDir.listFiles()?.size ?: 0
            assertEquals(5, remaining)
        } finally {
            tmpDir.deleteRecursively()
        }
    }
}

