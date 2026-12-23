package com.example.data

import android.content.Context
import android.net.Uri
import com.example.model.BurmeseVoiceProfile
import com.example.model.ClonedVoiceEntry
import com.example.model.GeminiTtsModelOption
import com.example.model.NeuralVoiceConfig
import com.example.model.NeuralVoiceEngineType
import com.example.model.NeuralVoicePresets
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class SynthesizedAudioFiles(
    val wavFile: File?,
    val mp3File: File?,
)

/**
 * Pure-Kotlin + OkHttp engine for ultra-human Neural AI Voice synthesis and Voice Cloning.
 * Supports:
 * - Edge Free Neural TTS (Zero API Key: `my-MM-ThihaNeural`, `my-MM-NilarNeural` + 16 global voices)
 * - Automatic Free Edge Neural fallback when paid engines have no API key or fail
 * - Gemini Native TTS (`Charon`, `Kore`, etc.), Azure Burmese Neural, ElevenLabs + Clone, Fish Audio, OpenAI `gpt-4o-mini-tts`
 */
class NeuralVoiceEngine @JvmOverloads constructor(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build(),
    private val context: Context? = null,
) {
    private val edgeFreeTts = EdgeFreeTtsClient(httpClient)
    private val naraMiniManager: NaraMiniModelManager? by lazy {
        context?.let { NaraMiniModelManager.getInstance(it, httpClient) }
    }
    private val naraMiniSynthesizer: NaraMiniOnnxSynthesizer? by lazy {
        naraMiniManager?.let { NaraMiniOnnxSynthesizer(it) }
    }

    fun synthesizeToWavFileBlocking(
        text: String,
        outFile: File,
        config: NeuralVoiceConfig,
        profile: BurmeseVoiceProfile,
        speechRate: Float = 1.0f,
        pitch: Float = 1.0f,
        cacheDir: File? = null,
    ): File {
        val result = synthesizeToAudioFilesBlocking(
            text = text,
            outWavFile = outFile,
            outMp3File = null,
            config = config,
            profile = profile,
            speechRate = speechRate,
            pitch = pitch,
            cacheDir = cacheDir,
        )
        return result.wavFile ?: error("Failed to synthesize WAV file")
    }

    fun synthesizeStrictEdgeMp3ToFileBlocking(
        text: String,
        outMp3File: File,
        voiceId: String,
        speechRate: Float = 1.0f,
        pitch: Float = 1.0f,
        cacheDir: File? = null,
    ): File {
        val canonicalVoice = EdgeFreeTtsClient.normalizeStrictEdgeVoiceId(voiceId)
        return edgeFreeTts.synthesizeToMp3FileBlocking(
            text = text,
            outMp3File = outMp3File,
            voiceName = canonicalVoice,
            speechRate = speechRate,
            pitch = pitch,
            cacheDir = cacheDir,
            strictEdgeOnly = true,
        )
    }

    fun synthesizeToAudioFilesBlocking(
        text: String,
        outWavFile: File?,
        outMp3File: File?,
        config: NeuralVoiceConfig,
        profile: BurmeseVoiceProfile,
        speechRate: Float = 1.0f,
        pitch: Float = 1.0f,
        cacheDir: File? = null,
    ): SynthesizedAudioFiles {
        val rawCleaned = text.trim()
        require(rawCleaned.isNotEmpty()) { "Text must not be empty" }
        val cleaned = EdgeFreeTtsClient.normalizeSpeechTextForNaturalPronunciation(rawCleaned)
            .ifBlank { rawCleaned }
        require(config.engine != NeuralVoiceEngineType.DEVICE_TTS) { "Device TTS does not use cloud synthesis" }

        val requestedVoiceId = resolveActiveVoiceId(config, profile)
        val activeVoiceId = if (config.engine == NeuralVoiceEngineType.NARA_MINI) {
            resolveDiskReadyNaraVoice(requestedVoiceId, profile) ?: requestedVoiceId
        } else {
            requestedVoiceId
        }
        val isNaraReadyOnDisk = config.engine == NeuralVoiceEngineType.NARA_MINI &&
            (naraMiniManager?.isVoiceReady(activeVoiceId) == true)
        val shouldUseFreeEdge = config.engine == NeuralVoiceEngineType.EDGE_TTS ||
            (config.engine == NeuralVoiceEngineType.NARA_MINI && !isNaraReadyOnDisk) ||
            (config.engine != NeuralVoiceEngineType.NARA_MINI && !config.isEngineReady(config.engine))
        if (shouldUseFreeEdge) {
            return synthesizeViaEdgeFreeBlocking(
                text = cleaned,
                outWavFile = outWavFile,
                outMp3File = outMp3File,
                config = config,
                profile = profile,
                speechRate = speechRate,
                pitch = pitch,
                cacheDir = cacheDir,
            )
        }
        val modelId = resolveActiveModelId(config)
        val baseVariant = when (config.engine) {
            NeuralVoiceEngineType.GEMINI_TTS -> config.geminiActingStyle.trim()
            NeuralVoiceEngineType.OPENAI_TTS -> config.openAiActingStyle.trim()
            else -> ""
        }
        val extraVariant = "$baseVariant|${config.masteringCacheKeySuffix}"
        val cacheKey = computeCacheKey(
            engine = config.engine,
            voiceId = activeVoiceId,
            modelId = modelId,
            speechRate = speechRate,
            pitch = pitch,
            text = cleaned,
            extraVariant = extraVariant,
        )

        val cachedWav = cacheDir?.let { File(it, "nv7_$cacheKey.wav") }
        if (outWavFile != null && cachedWav != null && cachedWav.exists() && cachedWav.length() > 44L) {
            if (hasAudiblePcmSignal(cachedWav)) {
                outWavFile.parentFile?.mkdirs()
                cachedWav.copyTo(outWavFile, overwrite = true)
                return SynthesizedAudioFiles(wavFile = outWavFile, mp3File = null)
            } else {
                runCatching { cachedWav.delete() }
            }
        }

        val synthTargetFemale = (profile == BurmeseVoiceProfile.NILA)
        val overallEmotion = if (config.voiceRealityEnabled) {
            VoiceRealityEngine.detectSceneEmotion(cleaned, config.emotionPreset)
        } else {
            com.example.model.SceneEmotion.NARRATION
        }
        val overallTuning = if (config.voiceRealityEnabled) {
            VoiceRealityEngine.computeProsodyTuning(overallEmotion, config.emotionExpressiveness)
        } else {
            VoiceRealityEngine.computeProsodyTuning(com.example.model.SceneEmotion.NARRATION, 0f)
        }
        val paidSubChunks = EdgeFreeTtsClient.splitTextForFreeTts(cleaned, maxChars = 360)
            .ifEmpty { listOf(cleaned) }
        val paidResult = runCatching {
            val pauseGap = ShortArray((NEURAL_PCM_SAMPLE_RATE * overallTuning.pauseMsAfter) / 1000)
            val stitchedPaidPcm = mutableListOf<ShortArray>()
            for ((subIdx, subText) in paidSubChunks.withIndex()) {
                val chunkEmotion = if (config.voiceRealityEnabled) {
                    VoiceRealityEngine.detectSceneEmotion(subText, config.emotionPreset)
                } else {
                    com.example.model.SceneEmotion.NARRATION
                }
                val chunkTuning = if (config.voiceRealityEnabled) {
                    VoiceRealityEngine.computeProsodyTuning(chunkEmotion, config.emotionExpressiveness)
                } else {
                    overallTuning
                }
                val expressiveRate = (speechRate * chunkTuning.rateMultiplier).coerceIn(0.65f, 1.50f)
                val expressivePitch = (pitch * chunkTuning.pitchMultiplier).coerceIn(0.70f, 1.40f)
                val effectiveGeminiBaseStyle = config.geminiActingStyle.ifBlank {
                    NeuralVoiceConfig.DEFAULT_GEMINI_STYLE
                }
                val expressiveGeminiStyle = VoiceRealityEngine.buildExpressiveActingStyle(
                    baseStyle = effectiveGeminiBaseStyle,
                    emotion = chunkEmotion,
                    config = config,
                )
                val effectiveOpenAiBaseStyle = config.openAiActingStyle.ifBlank {
                    NeuralVoiceConfig.DEFAULT_OPENAI_STYLE
                }
                val expressiveOpenAiStyle = VoiceRealityEngine.buildExpressiveActingStyle(
                    baseStyle = effectiveOpenAiBaseStyle,
                    emotion = chunkEmotion,
                    config = config,
                )

                var subBytes: ByteArray? = null
                var subErr: Throwable? = null
                for (attempt in 1..2) {
                    val attemptGeminiModelId = if (attempt == 1) {
                        modelId
                    } else {
                        resolveAlternateGeminiTtsModel(modelId)
                    }
                    val attemptRes = runCatching {
                        when (config.engine) {
                            NeuralVoiceEngineType.GEMINI_TTS -> synthesizeGeminiWavBytes(
                                text = subText,
                                apiKey = config.geminiApiKey.trim(),
                                modelId = attemptGeminiModelId,
                                voiceName = activeVoiceId,
                                actingStyle = expressiveGeminiStyle,
                                isFemale = synthTargetFemale,
                            )
                            NeuralVoiceEngineType.AZURE_NEURAL_MM -> synthesizeAzureWavBytes(
                                text = subText,
                                apiKey = config.azureKey.trim(),
                                region = config.azureRegion.trim(),
                                voiceName = activeVoiceId,
                                speechRate = expressiveRate,
                                pitch = expressivePitch,
                            )
                            NeuralVoiceEngineType.ELEVENLABS -> synthesizeElevenLabsWavBytes(
                                text = subText,
                                apiKey = config.elevenLabsKey.trim(),
                                voiceId = activeVoiceId,
                                modelId = modelId,
                            )
                            NeuralVoiceEngineType.FISH_AUDIO -> synthesizeFishAudioWavBytes(
                                text = subText,
                                apiKey = config.fishAudioKey.trim(),
                                referenceId = activeVoiceId,
                            )
                            NeuralVoiceEngineType.OPENAI_TTS -> synthesizeOpenAiWavBytes(
                                text = subText,
                                apiKey = config.openAiKey.trim(),
                                voice = activeVoiceId,
                                instructions = expressiveOpenAiStyle,
                                speed = expressiveRate,
                            )
                            NeuralVoiceEngineType.NARA_MINI -> synthesizeNaraMiniWavBytes(
                                text = subText,
                                voiceId = activeVoiceId,
                                speechRate = expressiveRate,
                            )
                            NeuralVoiceEngineType.EDGE_TTS,
                            NeuralVoiceEngineType.DEVICE_TTS -> error("Unsupported")
                        }
                    }
                    subBytes = attemptRes.getOrNull()?.takeIf { hasAudiblePcmSignal(it) }
                    if (subBytes != null) break
                    subErr = attemptRes.exceptionOrNull()
                }
                val validBytes = subBytes?.takeIf { hasAudiblePcmSignal(it) }
                    ?: throw (subErr ?: IllegalStateException("TTS produced empty or silent audio on chunk ${subIdx + 1}"))
                val parsed = PcmWavUtils.parseWavPcm(validBytes)
                require(parsed.samplesMono.isNotEmpty() && hasAudiblePcmSamples(parsed.samplesMono)) {
                    "TTS decoded silent samples on chunk ${subIdx + 1}"
                }
                val uniform = if (parsed.sampleRate != NEURAL_PCM_SAMPLE_RATE) {
                    PcmWavUtils.resampleAndTimeScaleMono(
                        samples = parsed.samplesMono,
                        srcRate = parsed.sampleRate,
                        dstRate = NEURAL_PCM_SAMPLE_RATE,
                        speedFactor = 1.0f,
                    )
                } else {
                    parsed.samplesMono
                }
                if (stitchedPaidPcm.isNotEmpty() && pauseGap.isNotEmpty()) {
                    stitchedPaidPcm += pauseGap
                }
                stitchedPaidPcm += uniform
            }

            val totalSamples = stitchedPaidPcm.sumOf { it.size }
            val mergedMono = ShortArray(totalSamples)
            var cursor = 0
            stitchedPaidPcm.forEach { block ->
                block.copyInto(mergedMono, destinationOffset = cursor)
                cursor += block.size
            }
            val realityAppliedMono = if (config.voiceRealityEnabled && mergedMono.isNotEmpty()) {
                VoiceRealityEngine.applyBreathingAndEmotionRealityMono(
                    samples = mergedMono,
                    sampleRate = NEURAL_PCM_SAMPLE_RATE,
                    emotion = overallEmotion,
                    breathingRealism = config.breathingRealism,
                    expressiveness = config.emotionExpressiveness,
                )
            } else {
                mergedMono
            }
            val finalMono = if ((config.autoLoudnessCompressorEnabled || config.softDeEsserEnabled) && realityAppliedMono.isNotEmpty()) {
                PcmWavUtils.masterVoicePcmMono(
                    samples = realityAppliedMono,
                    sampleRate = NEURAL_PCM_SAMPLE_RATE,
                    enableDeEsser = config.softDeEsserEnabled,
                    deEsserStrength = config.deEsserStrength,
                    enableCompressor = config.autoLoudnessCompressorEnabled,
                    compressorStrength = config.compressorStrength,
                )
            } else {
                realityAppliedMono
            }
            require(hasAudiblePcmSamples(finalMono)) { "Mastered voice PCM was silent" }
            val pcmBytes = ByteArray(finalMono.size * 2)
            for (i in finalMono.indices) {
                val s = finalMono[i].toInt()
                pcmBytes[i * 2] = (s and 0xFF).toByte()
                pcmBytes[i * 2 + 1] = ((s ushr 8) and 0xFF).toByte()
            }
            wrapRawPcmAsWavBytes(pcmBytes, NEURAL_PCM_SAMPLE_RATE)
        }

        val synthBytes = paidResult.getOrNull()
        if (synthBytes != null && hasAudiblePcmSignal(synthBytes)) {
            val resolvedWav = outWavFile ?: File(cacheDir ?: File("."), "paid_$cacheKey.wav")
            resolvedWav.parentFile?.mkdirs()
            resolvedWav.writeBytes(synthBytes)
            if (cachedWav != null) {
                runCatching {
                    cacheDir.mkdirs()
                    resolvedWav.copyTo(cachedWav, overwrite = true)
                }
            }
            return SynthesizedAudioFiles(wavFile = resolvedWav, mp3File = null)
        }

        // Paid or offline Nara engine failed/silent -> transparently route to Free Edge Neural TTS
        return synthesizeViaEdgeFreeBlocking(
            text = cleaned,
            outWavFile = outWavFile,
            outMp3File = outMp3File,
            config = config,
            profile = profile,
            speechRate = speechRate,
            pitch = pitch,
            cacheDir = cacheDir,
        )
    }

    private fun synthesizeViaEdgeFreeBlocking(
        text: String,
        outWavFile: File?,
        outMp3File: File?,
        config: NeuralVoiceConfig,
        profile: BurmeseVoiceProfile,
        speechRate: Float,
        pitch: Float,
        cacheDir: File?,
    ): SynthesizedAudioFiles {
        val targetIsFemale = (profile == BurmeseVoiceProfile.NILA)
        val edgeVoice = resolveFreeFallbackEdgeVoice(config, profile, text)
        val timbre = EdgeFreeTtsClient.resolveTimbreForVoice(edgeVoice)
        val overallEmotion = if (config.voiceRealityEnabled) {
            VoiceRealityEngine.detectSceneEmotion(text, config.emotionPreset)
        } else {
            com.example.model.SceneEmotion.NARRATION
        }
        val overallTuning = if (config.voiceRealityEnabled) {
            VoiceRealityEngine.computeProsodyTuning(overallEmotion, config.emotionExpressiveness)
        } else {
            VoiceRealityEngine.computeProsodyTuning(com.example.model.SceneEmotion.NARRATION, 0f)
        }
        val emotionAdjustedSpeechRate = (speechRate * overallTuning.rateMultiplier).coerceIn(0.65f, 1.50f)
        val emotionAdjustedPitch = (pitch * overallTuning.pitchMultiplier).coerceIn(0.70f, 1.40f)
        val effectiveRate = (emotionAdjustedSpeechRate * timbre.rateMultiplier).coerceIn(0.70f, 1.50f)
        val hasPersonaOrClone = edgeVoice.contains('#')
        val desiredTotalPitch = (emotionAdjustedPitch * timbre.pitchMultiplier).coerceIn(0.56f, 1.38f)
        val sentEdgeSsmlPitch = EdgeFreeTtsClient.computeEdgeSsmlPitch(edgeVoice, emotionAdjustedPitch)
        val residualEdgeDspPitch = (desiredTotalPitch / sentEdgeSsmlPitch).coerceIn(0.58f, 1.38f)

        val ctx = context
        val textChunks = EdgeFreeTtsClient.splitTextForFreeTts(text, maxChars = 360)
            .ifEmpty { listOf(text.trim()) }

        // Decode & process EVERY sub-chunk individually so mixed Edge/Google frames never corrupt MediaExtractor
        // and wide character pitch/EQ profiles + Emotion/Breathing reality apply cleanly without silent drops.
        if (ctx != null && (outWavFile != null || textChunks.size > 1 || timbre.hasCustomEq || hasPersonaOrClone || !targetIsFemale || config.voiceRealityEnabled || kotlin.math.abs(emotionAdjustedPitch - 1.0f) > 0.015f)) {
            val effectiveOutWav = outWavFile ?: File(
                cacheDir ?: outMp3File?.parentFile ?: File("."),
                if (targetIsFemale) "edge_female_${System.nanoTime()}.wav" else "edge_male_${System.nanoTime()}.wav",
            )
            val pauseGap = ShortArray((NEURAL_PCM_SAMPLE_RATE * overallTuning.pauseMsAfter) / 1000)
            val chunkPcmList = mutableListOf<ShortArray>()
            val combinedMp3Out = if (outMp3File != null) java.io.ByteArrayOutputStream() else null
            var anyGoogleFallback = false

            for ((idx, subChunk) in textChunks.withIndex()) {
                val subEmotion = if (config.voiceRealityEnabled) {
                    VoiceRealityEngine.detectSceneEmotion(subChunk, config.emotionPreset)
                } else {
                    overallEmotion
                }
                val subTuning = if (config.voiceRealityEnabled) {
                    VoiceRealityEngine.computeProsodyTuning(subEmotion, config.emotionExpressiveness)
                } else {
                    overallTuning
                }
                val subSpeechRate = (speechRate * subTuning.rateMultiplier).coerceIn(0.65f, 1.50f)
                val subPitch = (pitch * subTuning.pitchMultiplier).coerceIn(0.70f, 1.40f)
                val tmpMp3 = File(cacheDir ?: effectiveOutWav.parentFile ?: File("."), "edge_seg_${idx}_${System.nanoTime()}.mp3")
                try {
                    val edgeAttempt = runCatching {
                        var edgeResult = edgeFreeTts.synthesizeFileWithSourceBlocking(
                            text = subChunk,
                            outMp3File = tmpMp3,
                            voiceName = edgeVoice,
                            speechRate = subSpeechRate,
                            pitch = subPitch,
                            cacheDir = cacheDir,
                        )
                        var decodedMono = AndroidAudioCodecHelper.extractAndDecodeAudioToMono(
                            context = ctx,
                            sourceUri = Uri.fromFile(edgeResult.mp3File),
                            targetSampleRate = NEURAL_PCM_SAMPLE_RATE,
                        )
                        if (decodedMono == null || decodedMono.isEmpty()) {
                            // Retry once in case transient corrupt/incomplete cache or socket stream
                            runCatching { tmpMp3.delete() }
                            val freshResult = edgeFreeTts.synthesizeWithSourceBlocking(
                                text = subChunk,
                                voiceName = edgeVoice,
                                speechRate = subSpeechRate,
                                pitch = subPitch,
                            )
                            tmpMp3.writeBytes(freshResult.mp3Bytes)
                            edgeResult = EdgeSynthesizedFileResult(tmpMp3, freshResult.usedGoogleFallback)
                            decodedMono = AndroidAudioCodecHelper.extractAndDecodeAudioToMono(
                                context = ctx,
                                sourceUri = Uri.fromFile(tmpMp3),
                                targetSampleRate = NEURAL_PCM_SAMPLE_RATE,
                            )
                        }
                        edgeResult to (decodedMono?.takeIf { it.isNotEmpty() }
                            ?: error("Failed to decode Edge/Free audio for chunk ${idx + 1}/${textChunks.size}"))
                    }

                    val pair = edgeAttempt.getOrNull()
                    if (pair == null) {
                        val readyOfflineNara = findReadyNaraVoiceForProfile(profile)
                        if (readyOfflineNara != null) {
                            val naraWavBytes = synthesizeNaraMiniWavBytes(
                                text = subChunk,
                                voiceId = readyOfflineNara,
                                speechRate = speechRate,
                            )
                            val parsedNara = PcmWavUtils.parseWavPcm(naraWavBytes)
                            val uniformNara = if (parsedNara.sampleRate != NEURAL_PCM_SAMPLE_RATE) {
                                PcmWavUtils.resampleAndTimeScaleMono(
                                    samples = parsedNara.samplesMono,
                                    srcRate = parsedNara.sampleRate,
                                    dstRate = NEURAL_PCM_SAMPLE_RATE,
                                    speedFactor = 1.0f,
                                )
                            } else {
                                parsedNara.samplesMono
                            }
                            if (uniformNara.isNotEmpty()) {
                                anyGoogleFallback = true
                                if (chunkPcmList.isNotEmpty() && pauseGap.isNotEmpty()) {
                                    chunkPcmList += pauseGap
                                }
                                chunkPcmList += uniformNara
                                continue
                            }
                        }
                        throw (edgeAttempt.exceptionOrNull() ?: IllegalStateException("Edge TTS chunk ${idx + 1} failed"))
                    }

                    val edgeResult = pair.first
                    val rawChunkMono = pair.second

                    if (edgeResult.usedGoogleFallback) anyGoogleFallback = true
                    if (combinedMp3Out != null && !edgeResult.usedGoogleFallback && edgeResult.mp3File.exists() && edgeResult.mp3File.length() > 0L) {
                        edgeResult.mp3File.inputStream().buffered(16 * 1024).use { input ->
                            input.copyTo(combinedMp3Out, bufferSize = 16 * 1024)
                        }
                    }

                    val needsMaleFallbackPitchShift = edgeResult.usedGoogleFallback && !targetIsFemale
                    val googleTargetPitch = resolveGoogleFallbackPitch(
                        voiceId = edgeVoice,
                        timbre = timbre,
                        userPitch = pitch,
                        isFemaleTarget = targetIsFemale,
                    )
                    val needsFemaleFallbackPitchShift = edgeResult.usedGoogleFallback && targetIsFemale &&
                        kotlin.math.abs(googleTargetPitch - 1.0f) > 0.015f
                    val needsFallbackRateScale = edgeResult.usedGoogleFallback &&
                        kotlin.math.abs(effectiveRate - 1.0f) > 0.02f
                    val edgePersonaDspPitch = if (!edgeResult.usedGoogleFallback) {
                        residualEdgeDspPitch
                    } else {
                        1.0f
                    }
                    val needsEdgeDspPitch = !edgeResult.usedGoogleFallback &&
                        kotlin.math.abs(edgePersonaDspPitch - 1.0f) > 0.015f

                    val pitchProcessedMono = when {
                        needsMaleFallbackPitchShift || needsFemaleFallbackPitchShift -> {
                            PcmWavUtils.pitchShiftPreserveDurationMono(
                                samples = rawChunkMono,
                                sampleRate = NEURAL_PCM_SAMPLE_RATE,
                                pitchFactor = googleTargetPitch,
                            )
                        }
                        needsEdgeDspPitch -> {
                            PcmWavUtils.pitchShiftPreserveDurationMono(
                                samples = rawChunkMono,
                                sampleRate = NEURAL_PCM_SAMPLE_RATE,
                                pitchFactor = edgePersonaDspPitch,
                            )
                        }
                        else -> rawChunkMono
                    }
                    val rateAdjustedMono = if (needsFallbackRateScale) {
                        PcmWavUtils.resampleAndTimeScaleMono(
                            samples = pitchProcessedMono,
                            srcRate = NEURAL_PCM_SAMPLE_RATE,
                            dstRate = NEURAL_PCM_SAMPLE_RATE,
                            speedFactor = effectiveRate,
                        )
                    } else {
                        pitchProcessedMono
                    }
                    val shapedMono = if (needsMaleFallbackPitchShift || timbre.hasCustomEq || hasPersonaOrClone || edgeResult.usedGoogleFallback) {
                        PcmWavUtils.shapeVoiceCharacterMono(
                            samples = rateAdjustedMono,
                            sampleRate = NEURAL_PCM_SAMPLE_RATE,
                            characterStyle = timbre.characterStyle,
                            warmthDb = if (needsMaleFallbackPitchShift) timbre.warmthDb.coerceAtLeast(3.2f) else timbre.warmthDb,
                            clarityDb = timbre.clarityDb,
                            isMaleTarget = !targetIsFemale,
                        )
                    } else {
                        rateAdjustedMono
                    }
                    if (chunkPcmList.isNotEmpty() && pauseGap.isNotEmpty()) {
                        chunkPcmList += pauseGap
                    }
                    chunkPcmList += shapedMono
                } finally {
                    runCatching { tmpMp3.delete() }
                }
            }

            val totalSamples = chunkPcmList.sumOf { it.size }
            require(totalSamples > 0) { "Edge TTS produced empty stitched PCM audio" }
            val stitchedMono = ShortArray(totalSamples)
            var cursor = 0
            chunkPcmList.forEach { block ->
                block.copyInto(stitchedMono, destinationOffset = cursor)
                cursor += block.size
            }
            val realityMono = if (config.voiceRealityEnabled) {
                VoiceRealityEngine.applyBreathingAndEmotionRealityMono(
                    samples = stitchedMono,
                    sampleRate = NEURAL_PCM_SAMPLE_RATE,
                    emotion = overallEmotion,
                    breathingRealism = config.breathingRealism,
                    expressiveness = config.emotionExpressiveness,
                )
            } else {
                stitchedMono
            }
            val needsDspMastering = config.autoLoudnessCompressorEnabled ||
                config.softDeEsserEnabled ||
                anyGoogleFallback ||
                timbre.hasCustomEq ||
                hasPersonaOrClone ||
                config.voiceRealityEnabled
            val masteredMono = if (needsDspMastering && (config.autoLoudnessCompressorEnabled || config.softDeEsserEnabled)) {
                PcmWavUtils.masterVoicePcmMono(
                    samples = realityMono,
                    sampleRate = NEURAL_PCM_SAMPLE_RATE,
                    enableDeEsser = config.softDeEsserEnabled,
                    deEsserStrength = config.deEsserStrength,
                    enableCompressor = config.autoLoudnessCompressorEnabled,
                    compressorStrength = config.compressorStrength,
                )
            } else {
                realityMono
            }
            require(hasAudiblePcmSamples(masteredMono)) {
                "Synthesized Edge audio produced silent waveform"
            }
            val leBytes = ByteArray(masteredMono.size * 2)
            for (i in masteredMono.indices) {
                val s = masteredMono[i].toInt()
                leBytes[i * 2] = (s and 0xFF).toByte()
                leBytes[i * 2 + 1] = ((s ushr 8) and 0xFF).toByte()
            }
            effectiveOutWav.parentFile?.mkdirs()
            effectiveOutWav.writeBytes(wrapRawPcmAsWavBytes(leBytes, NEURAL_PCM_SAMPLE_RATE))

            val resolvedMp3 = if (outMp3File != null && !anyGoogleFallback && combinedMp3Out != null && combinedMp3Out.size() > 128) {
                outMp3File.parentFile?.mkdirs()
                outMp3File.writeBytes(combinedMp3Out.toByteArray())
                outMp3File
            } else {
                null
            }
            return SynthesizedAudioFiles(wavFile = effectiveOutWav, mp3File = resolvedMp3)
        }

        // Pure-MP3 fast path (only used when Android context/decoder is unavailable and no WAV output requested)
        val workingMp3 = outMp3File
            ?: File(cacheDir ?: outWavFile?.parentFile ?: File("."), "edge_tmp_${System.nanoTime()}.mp3")
        val edgeResult = edgeFreeTts.synthesizeFileWithSourceBlocking(
            text = text,
            outMp3File = workingMp3,
            voiceName = edgeVoice,
            speechRate = speechRate,
            pitch = pitch,
            cacheDir = cacheDir,
        )
        val needsMaleFallbackPitchShift = edgeResult.usedGoogleFallback && !targetIsFemale
        if (needsMaleFallbackPitchShift) {
            runCatching { edgeResult.mp3File.delete() }
            error("Cannot pitch-shift female fallback audio into male WAV without decoder")
        }
        if (outWavFile != null) {
            runCatching { edgeResult.mp3File.delete() }
            error("MP3 to WAV decode unavailable for Edge TTS")
        }
        return SynthesizedAudioFiles(
            wavFile = null,
            mp3File = edgeResult.mp3File,
        )
    }

    /**
     * Synthesizes multi-language speech (`my`, `en`, `th`) for Multi-Language Dubbing Factory (#15).
     * For Burmese, routes through [synthesizeToAudioFilesBlocking] so Cloned/Nara/Edge voices work identically.
     * For English/Thai, uses Edge Read Aloud neural voices (`en-US-*`, `th-TH-*`) with Google TTS fallback.
     */
    fun synthesizeMultiLangAudioBlocking(
        text: String,
        languageCode: String,
        preferredEdgeVoiceId: String,
        outWavFile: File,
        outMp3File: File? = null,
        config: NeuralVoiceConfig,
        profile: BurmeseVoiceProfile,
        speechRate: Float = 1.0f,
        pitch: Float = 1.0f,
        cacheDir: File? = null,
    ): SynthesizedAudioFiles {
        val cleaned = text.trim()
        require(cleaned.isNotEmpty()) { "Dubbing text must not be empty" }
        val langLower = languageCode.trim().lowercase(Locale.US)
        if (langLower.startsWith("my")) {
            return synthesizeToAudioFilesBlocking(
                text = cleaned,
                outWavFile = outWavFile,
                outMp3File = outMp3File,
                config = config,
                profile = profile,
                speechRate = speechRate,
                pitch = pitch,
                cacheDir = cacheDir,
            )
        }

        val ctx = context ?: error("Android context required to decode multi-language TTS audio")
        val tmpMp3 = outMp3File ?: File(cacheDir ?: outWavFile.parentFile ?: File("."), "dub_tmp_${System.nanoTime()}.mp3")
        val edgeResult = edgeFreeTts.synthesizeFileWithSourceBlocking(
            text = cleaned,
            outMp3File = tmpMp3,
            voiceName = preferredEdgeVoiceId,
            speechRate = speechRate.coerceIn(0.65f, 1.50f),
            pitch = pitch.coerceIn(0.70f, 1.40f),
            cacheDir = cacheDir,
            strictEdgeOnly = false,
            allowNonBurmeseLocale = true,
        )
        val decodedMono = AndroidAudioCodecHelper.extractAndDecodeAudioToMono(
            context = ctx,
            sourceUri = Uri.fromFile(edgeResult.mp3File),
            targetSampleRate = NEURAL_PCM_SAMPLE_RATE,
        ) ?: error("Failed to decode $languageCode audio stream")
        val processed = if (config.isVoiceMasteringEnabled && decodedMono.isNotEmpty()) {
            PcmWavUtils.masterVoicePcmMono(
                samples = decodedMono,
                sampleRate = NEURAL_PCM_SAMPLE_RATE,
                enableDeEsser = config.softDeEsserEnabled,
                deEsserStrength = config.deEsserStrength,
                enableCompressor = config.autoLoudnessCompressorEnabled,
                compressorStrength = config.compressorStrength,
            )
        } else {
            decodedMono
        }
        require(hasAudiblePcmSamples(processed)) { "Multi-language TTS audio was silent for $languageCode" }
        val leBytes = ByteArray(processed.size * 2)
        for (i in processed.indices) {
            val s = processed[i].toInt()
            leBytes[i * 2] = (s and 0xFF).toByte()
            leBytes[i * 2 + 1] = ((s ushr 8) and 0xFF).toByte()
        }
        outWavFile.parentFile?.mkdirs()
        outWavFile.writeBytes(wrapRawPcmAsWavBytes(leBytes, NEURAL_PCM_SAMPLE_RATE))
        val validMp3 = outMp3File?.takeIf { it.exists() && it.length() > 128L }
        return SynthesizedAudioFiles(wavFile = outWavFile, mp3File = validMp3)
    }

    /**
     * Zero-API-Key 1-Tap Local Voice Cloning.
     * Extracts voiced fundamental pitch (F0 via autocorrelation), speaking cadence, and spectral warmth
     * from the provided audio/video sample and generates a calibrated Free Edge Neural voice profile
     * (`my-MM-ThihaNeural` or `my-MM-NilarNeural` + `#freeclone_...`) with 0 ElevenLabs key or cloud cost.
     */
    fun cloneVoiceLocallyFreeBlocking(
        voiceName: String,
        audioBytes: ByteArray,
        preferMaleHint: Boolean? = null,
        decodedMono16kOverride: ShortArray? = null,
    ): ClonedVoiceEntry {
        val cleanedName = voiceName.trim().ifBlank { "My Free Voice" }
        require(audioBytes.isNotEmpty() || (decodedMono16kOverride != null && decodedMono16kOverride.isNotEmpty())) {
            "Voice sample file is empty"
        }

        val decodedSamples: ShortArray? = decodedMono16kOverride?.takeIf { it.isNotEmpty() } ?: context?.let { ctx ->
            var tempFile: File? = null
            try {
                tempFile = File(ctx.cacheDir, "clone_probe_${System.nanoTime()}.bin").apply {
                    writeBytes(audioBytes)
                }
                AndroidAudioCodecHelper.extractAndDecodeAudioToMono(
                    context = ctx,
                    sourceUri = Uri.fromFile(tempFile),
                    targetSampleRate = 16_000,
                    maxDurationMs = 20_000L,
                )
            } catch (_: Throwable) {
                null
            } finally {
                runCatching { tempFile?.delete() }
            }
        }

        val (isFemale, pitchMultiplier, rateMultiplier, warmthDb, clarityDb) = extractLocalAcousticTimbre(
            audioBytes = audioBytes,
            decodedMono16k = decodedSamples,
            voiceName = cleanedName,
            preferMaleHint = preferMaleHint,
        )

        val pitchPct = (pitchMultiplier * 100f).roundToInt().coerceIn(80, 118)
        val ratePct = (rateMultiplier * 100f).roundToInt().coerceIn(82, 125)
        val warmthTenth = (warmthDb * 10f).roundToInt().coerceIn(-20, 60)
        val clarityTenth = (clarityDb * 10f).roundToInt().coerceIn(-20, 60)

        val asciiSlug = cleanedName.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "")
            .take(12)
        val digestSource = if (audioBytes.isNotEmpty()) {
            audioBytes.take(32_768).toByteArray()
        } else {
            val pcm = decodedSamples!!
            val cap = minOf(pcm.size, 8_192)
            ByteArray(cap * 2).also { out ->
                for (i in 0 until cap) {
                    val v = pcm[i].toInt()
                    out[i * 2] = (v and 0xFF).toByte()
                    out[i * 2 + 1] = ((v ushr 8) and 0xFF).toByte()
                }
            }
        }
        val digestHex = MessageDigest.getInstance("SHA-256")
            .digest(digestSource)
            .take(4)
            .joinToString("") { "%02x".format(it) }
        val safeSlug = if (asciiSlug.isNotEmpty()) "${asciiSlug}_$digestHex" else "mm_$digestHex"

        val baseVoice = if (isFemale) {
            NeuralVoiceConfig.DEFAULT_EDGE_VOICE_FEMALE
        } else {
            NeuralVoiceConfig.DEFAULT_EDGE_VOICE_MALE
        }
        val voiceId = "${baseVoice}#freeclone_p${pitchPct}_r${ratePct}_w${warmthTenth}_c${clarityTenth}_$safeSlug"

        return ClonedVoiceEntry(
            voiceId = voiceId,
            name = cleanedName,
            provider = NeuralVoiceEngineType.EDGE_TTS,
        )
    }

    internal fun extractLocalAcousticTimbre(
        audioBytes: ByteArray,
        decodedMono16k: ShortArray?,
        voiceName: String,
        preferMaleHint: Boolean?,
    ): AcousticTimbreFingerprint {
        val nameLower = voiceName.lowercase(Locale.US)
        val explicitNameMale = nameLower.contains("chan") || voiceName.contains("ချမ်း") ||
            voiceName.contains("ကို") || voiceName.contains("မောင်") ||
            nameLower.contains("thiha") || nameLower.contains("banyar") ||
            nameLower.contains("male") || nameLower.contains("bro")
        val explicitNameFemale = nameLower.contains("nilar") || nameLower.contains("nila") ||
            nameLower.contains("shoon") || nameLower.contains("thazin") ||
            nameLower.contains("may") || nameLower.contains("su") ||
            voiceName.contains("မေ") || voiceName.contains("နီလာ") || voiceName.contains("စု") ||
            voiceName.contains("မမ") || nameLower.contains("female") || nameLower.contains("girl")

        val brightnessNorm: Float
        val cadenceNorm: Float
        val detectedFemaleByAudio: Boolean?
        val detectedPitchHz: Float?

        if (decodedMono16k != null && decodedMono16k.size >= 1_600) {
            val limit = decodedMono16k.size.coerceAtMost(16_000 * 20)
            // Find adaptive RMS threshold from peak so quiet mics & loud studio audio both work
            var peakAbs = 0
            for (i in 0 until limit) {
                val a = kotlin.math.abs(decodedMono16k[i].toInt())
                if (a > peakAbs) peakAbs = a
            }
            val rmsThreshold = (peakAbs * 0.08).coerceIn(220.0, 1_400.0)

            val frameSize = 480 // 30ms @ 16kHz
            val hopSize = 320   // 20ms hop
            var frameCount = 0
            var activeFrames = 0
            var activeZcrSum = 0.0
            val f0Candidates = ArrayList<Float>(128)

            var offset = 0
            while (offset + frameSize <= limit) {
                var frameEnergy = 0.0
                var zc = 0
                for (i in offset until (offset + frameSize)) {
                    val s = decodedMono16k[i].toDouble()
                    frameEnergy += s * s
                    if (i > offset && ((decodedMono16k[i - 1] < 0 && decodedMono16k[i] >= 0) ||
                            (decodedMono16k[i - 1] >= 0 && decodedMono16k[i] < 0))
                    ) {
                        zc++
                    }
                }
                val rms = kotlin.math.sqrt(frameEnergy / frameSize)
                if (rms > rmsThreshold) {
                    activeFrames++
                    val frameZcrHz = (zc / 2.0) / (frameSize / 16_000.0)
                    activeZcrSum += frameZcrHz

                    // Autocorrelation F0 estimation (75 Hz .. 320 Hz -> lags 50 .. 213)
                    var bestLag = -1
                    var bestCorr = 0.38 // minimum periodicity threshold
                    for (lag in 50..213) {
                        var num = 0.0
                        var denA = 0.0
                        var denB = 0.0
                        val winLen = frameSize - lag
                        for (k in 0 until winLen) {
                            val a = decodedMono16k[offset + k].toDouble()
                            val b = decodedMono16k[offset + k + lag].toDouble()
                            num += a * b
                            denA += a * a
                            denB += b * b
                        }
                        val denom = kotlin.math.sqrt(denA * denB)
                        if (denom > 1.0) {
                            val r = num / denom
                            if (r > bestCorr) {
                                bestCorr = r
                                bestLag = lag
                            }
                        }
                    }
                    if (bestLag > 0) {
                        f0Candidates += (16_000f / bestLag.toFloat())
                    }
                }
                frameCount++
                offset += hopSize
            }

            val medianF0 = if (f0Candidates.isNotEmpty()) {
                f0Candidates.sort()
                f0Candidates[f0Candidates.size / 2]
            } else {
                null
            }
            val avgActiveZcrHz = if (activeFrames > 0) activeZcrSum / activeFrames else 950.0
            val activeRatio = if (frameCount > 0) activeFrames.toFloat() / frameCount else 0.62f

            detectedPitchHz = medianF0
            brightnessNorm = if (medianF0 != null) {
                val f0Factor = ((medianF0 - 95f) / 145f).coerceIn(0f, 1f)
                val zcrFactor = ((avgActiveZcrHz - 600.0) / 1_500.0).toFloat().coerceIn(0f, 1f)
                (f0Factor * 0.65f + zcrFactor * 0.35f).coerceIn(0f, 1f)
            } else {
                ((avgActiveZcrHz - 600.0) / 1_500.0).toFloat().coerceIn(0f, 1f)
            }
            cadenceNorm = ((activeRatio - 0.30f) / 0.58f).coerceIn(0f, 1f)
            detectedFemaleByAudio = when {
                medianF0 != null -> medianF0 >= 166f
                else -> avgActiveZcrHz > 1_260.0
            }
        } else {
            // Pure-JVM fallback fingerprint from compressed byte variance & energy signature
            val sliceLen = audioBytes.size.coerceAtMost(24_576)
            var diffAcc = 0L
            for (i in 1 until sliceLen) {
                diffAcc += kotlin.math.abs((audioBytes[i].toInt() and 0xFF) - (audioBytes[i - 1].toInt() and 0xFF))
            }
            val avgDiff = diffAcc.toFloat() / (sliceLen - 1).coerceAtLeast(1)
            brightnessNorm = ((avgDiff - 32f) / 64f).coerceIn(0f, 1f)
            cadenceNorm = ((audioBytes[sliceLen / 2].toInt() and 0xFF) / 255f).coerceIn(0f, 1f)
            detectedFemaleByAudio = null
            detectedPitchHz = null
        }

        val isFemale = when {
            preferMaleHint != null -> !preferMaleHint
            explicitNameFemale && !explicitNameMale -> true
            explicitNameMale && !explicitNameFemale -> false
            else -> detectedFemaleByAudio ?: false
        }

        val pitch = if (detectedPitchHz != null) {
            if (isFemale) {
                (detectedPitchHz / 205f).coerceIn(0.92f, 1.16f)
            } else {
                (detectedPitchHz / 128f).coerceIn(0.80f, 1.06f)
            }
        } else {
            if (isFemale) {
                0.97f + (brightnessNorm * 0.11f)
            } else {
                0.84f + (brightnessNorm * 0.12f)
            }
        }
        val rate = 0.90f + (cadenceNorm * 0.14f)
        val warmth = if (isFemale) {
            0.8f + ((1f - brightnessNorm) * 2.0f)
        } else {
            2.0f + ((1f - brightnessNorm) * 2.0f)
        }
        val clarity = 0.8f + (brightnessNorm * 2.0f)

        return AcousticTimbreFingerprint(
            isFemale = isFemale,
            pitchMultiplier = pitch,
            rateMultiplier = rate,
            warmthDb = warmth,
            clarityDb = clarity,
        )
    }

    internal data class AcousticTimbreFingerprint(
        val isFemale: Boolean,
        val pitchMultiplier: Float,
        val rateMultiplier: Float,
        val warmthDb: Float,
        val clarityDb: Float,
    )

    fun cloneVoiceWithElevenLabsBlocking(
        apiKey: String,
        voiceName: String,
        audioBytes: ByteArray,
        fileName: String,
        mimeType: String,
    ): ClonedVoiceEntry {
        val cleanedKey = apiKey.trim()
        val cleanedName = voiceName.trim().ifBlank { "My Custom Voice" }
        require(cleanedKey.isNotEmpty()) { "ElevenLabs API key is required for voice cloning" }
        require(audioBytes.isNotEmpty()) { "Voice sample file is empty" }

        val safeMime = mimeType.ifBlank { "audio/mpeg" }
        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("name", cleanedName)
            .addFormDataPart("description", "Mini Recap Studio instant voice clone")
            .addFormDataPart(
                "files",
                fileName.ifBlank { "voice_sample.mp3" },
                audioBytes.toRequestBody(safeMime.toMediaType()),
            )
            .build()

        val request = Request.Builder()
            .url(ELEVENLABS_VOICE_ADD_URL)
            .header("xi-api-key", cleanedKey)
            .post(requestBody)
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyText = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException(
                    "ElevenLabs clone failed (${response.code}): ${extractErrorMessage(bodyText)}"
                )
            }
            val voiceId = parseElevenLabsClonedVoiceId(bodyText)
                ?: throw IllegalStateException("ElevenLabs response missing voice_id")
            return ClonedVoiceEntry(
                voiceId = voiceId,
                name = cleanedName,
                provider = NeuralVoiceEngineType.ELEVENLABS,
            )
        }
    }

    private fun synthesizeGeminiWavBytes(
        text: String,
        apiKey: String,
        modelId: String,
        voiceName: String,
        actingStyle: String,
        isFemale: Boolean,
    ): ByteArray {
        val cleanedKey = apiKey.trim()
        require(cleanedKey.isNotEmpty()) { "Gemini API key required" }
        val safeModel = modelId.ifBlank { NeuralVoiceConfig().geminiTtsModel.modelId }
        val payload = buildGeminiTtsJsonPayload(
            text = text,
            voiceName = voiceName,
            actingStyle = actingStyle,
            isFemale = isFemale,
        )
        val encodedKey = java.net.URLEncoder.encode(cleanedKey, "UTF-8")
        val url = "$GEMINI_API_BASE/$safeModel:generateContent?key=$encodedKey"
        val request = Request.Builder()
            .url(url)
            .header("Content-Type", "application/json")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bodyText = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Gemini TTS error (${response.code}): ${extractErrorMessage(bodyText)}")
            }
            val (sampleRate, decodedAudio) = parseGeminiTtsAudioPayload(bodyText)
            require(decodedAudio.size >= 4) { "Gemini TTS returned empty audio stream" }
            return if (isValidPcmWavBytes(decodedAudio)) {
                decodedAudio
            } else {
                wrapRawPcmAsWavBytes(decodedAudio, sampleRate)
            }
        }
    }

    private fun synthesizeAzureWavBytes(
        text: String,
        apiKey: String,
        region: String,
        voiceName: String,
        speechRate: Float,
        pitch: Float,
    ): ByteArray {
        require(apiKey.isNotEmpty() && region.isNotEmpty()) { "Azure Speech Key & Region required" }
        val ssml = buildAzureSsml(
            text = text,
            voiceName = voiceName,
            speechRate = speechRate,
            pitch = pitch,
        )
        val endpoint = "https://$region.tts.speech.microsoft.com/cognitiveservices/v1"
        val request = Request.Builder()
            .url(endpoint)
            .header("Ocp-Apim-Subscription-Key", apiKey)
            .header("Content-Type", "application/ssml+xml; charset=utf-8")
            .header("X-Microsoft-OutputFormat", AZURE_PCM_WAV_FORMAT)
            .header("User-Agent", "MiniRecapStudio")
            .post(ssml.toRequestBody("application/ssml+xml; charset=utf-8".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bytes = response.body?.bytes() ?: ByteArray(0)
            if (!response.isSuccessful) {
                throw IllegalStateException("Azure TTS error (${response.code}): ${bytes.decodeToString().take(180)}")
            }
            require(isValidPcmWavBytes(bytes)) { "Azure TTS returned non-WAV audio payload" }
            return bytes
        }
    }

    private fun synthesizeElevenLabsWavBytes(
        text: String,
        apiKey: String,
        voiceId: String,
        modelId: String,
    ): ByteArray {
        require(apiKey.isNotEmpty()) { "ElevenLabs API key required" }
        val payload = buildElevenLabsJsonPayload(text = text, modelId = modelId)
        val url = "https://api.elevenlabs.io/v1/text-to-speech/$voiceId?output_format=pcm_24000"
        val request = Request.Builder()
            .url(url)
            .header("xi-api-key", apiKey)
            .header("Accept", "application/octet-stream")
            .header("Content-Type", "application/json")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bytes = response.body?.bytes() ?: ByteArray(0)
            if (!response.isSuccessful) {
                throw IllegalStateException("ElevenLabs error (${response.code}): ${extractErrorMessage(bytes.decodeToString())}")
            }
            require(bytes.size >= 4) { "ElevenLabs returned empty PCM stream" }
            return wrapRawPcmAsWavBytes(bytes, NEURAL_PCM_SAMPLE_RATE)
        }
    }

    private fun synthesizeFishAudioWavBytes(
        text: String,
        apiKey: String,
        referenceId: String,
    ): ByteArray {
        require(apiKey.isNotEmpty()) { "Fish Audio API key required" }
        val payload = buildFishAudioJsonPayload(text = text, referenceId = referenceId)
        val request = Request.Builder()
            .url(FISH_AUDIO_TTS_URL)
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bytes = response.body?.bytes() ?: ByteArray(0)
            if (!response.isSuccessful) {
                throw IllegalStateException("Fish Audio error (${response.code}): ${extractErrorMessage(bytes.decodeToString())}")
            }
            if (isValidPcmWavBytes(bytes)) {
                return bytes
            }
            throw IllegalStateException("Fish Audio response was not valid 16-bit PCM WAV")
        }
    }

    private fun synthesizeOpenAiWavBytes(
        text: String,
        apiKey: String,
        voice: String,
        instructions: String,
        speed: Float,
    ): ByteArray {
        require(apiKey.isNotEmpty()) { "OpenAI API key required" }
        val payload = buildOpenAiTtsJsonPayload(
            text = text,
            voice = voice,
            styleInstructions = instructions,
            speed = speed,
        )
        val request = Request.Builder()
            .url(OPENAI_TTS_URL)
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val bytes = response.body?.bytes() ?: ByteArray(0)
            if (!response.isSuccessful) {
                throw IllegalStateException("OpenAI TTS error (${response.code}): ${extractErrorMessage(bytes.decodeToString())}")
            }
            require(bytes.size >= 4) { "OpenAI TTS returned empty PCM stream" }
            return wrapRawPcmAsWavBytes(bytes, NEURAL_PCM_SAMPLE_RATE)
        }
    }

    fun findReadyNaraVoiceForProfile(profile: BurmeseVoiceProfile): String? {
        val manager = naraMiniManager ?: return null
        val wantFemale = profile == BurmeseVoiceProfile.NILA
        val preferredOrder = if (wantFemale) {
            listOf("shoon", "thazin")
        } else {
            listOf("ko-banyar", "htet-myat")
        }
        return preferredOrder.firstOrNull { manager.isVoiceReady(it) }
    }

    private fun resolveDiskReadyNaraVoice(
        preferredVoiceId: String,
        profile: BurmeseVoiceProfile,
    ): String? {
        val manager = naraMiniManager ?: return null
        if (manager.isVoiceReady(preferredVoiceId)) return preferredVoiceId
        return findReadyNaraVoiceForProfile(profile)
    }

    private fun synthesizeNaraMiniWavBytes(
        text: String,
        voiceId: String,
        speechRate: Float,
    ): ByteArray {
        val synth = checkNotNull(naraMiniSynthesizer) {
            "Android Context is required for Nara Mini v1 offline ONNX engine"
        }
        return try {
            kotlinx.coroutines.runBlocking {
                synth.synthesizeToWavBytes(
                    voiceId = voiceId,
                    text = text,
                    speed = speechRate,
                )
            }
        } catch (t: Throwable) {
            if (t is java.util.concurrent.CancellationException) throw t
            throw IllegalStateException("Nara Mini synthesis error: ${t.message ?: t.javaClass.simpleName}", t)
        }
    }

    companion object {
        const val NEURAL_PCM_SAMPLE_RATE = 24_000
        const val AZURE_PCM_WAV_FORMAT = "riff-24khz-16bit-mono-pcm"
        const val GEMINI_API_BASE = "https://generativelanguage.googleapis.com/v1beta/models"
        const val ELEVENLABS_VOICE_ADD_URL = "https://api.elevenlabs.io/v1/voices/add"
        const val FISH_AUDIO_TTS_URL = "https://api.fish.audio/v1/tts"
        const val OPENAI_TTS_URL = "https://api.openai.com/v1/audio/speech"

        fun resolveActiveVoiceId(
            config: NeuralVoiceConfig,
            profile: BurmeseVoiceProfile,
        ): String = config.effectiveVoiceId(profile)

        fun resolveActiveModelId(config: NeuralVoiceConfig): String = when (config.engine) {
            NeuralVoiceEngineType.EDGE_TTS -> "edge-free-neural"
            NeuralVoiceEngineType.DEVICE_TTS -> "device"
            NeuralVoiceEngineType.GEMINI_TTS -> config.geminiTtsModel.modelId
            NeuralVoiceEngineType.AZURE_NEURAL_MM -> "azure-neural"
            NeuralVoiceEngineType.ELEVENLABS -> config.elevenLabsModel.modelId
            NeuralVoiceEngineType.FISH_AUDIO -> "fish-speech-1.5"
            NeuralVoiceEngineType.OPENAI_TTS -> "gpt-4o-mini-tts"
            NeuralVoiceEngineType.NARA_MINI -> "nara-mini-v1"
        }

        fun resolveFreeFallbackEdgeVoice(
            config: NeuralVoiceConfig,
            profile: BurmeseVoiceProfile,
            text: String,
        ): String {
            val preferFemale = (profile == BurmeseVoiceProfile.NILA)
            val selected = config.effectiveVoiceId(profile)
            if (config.engine == NeuralVoiceEngineType.EDGE_TTS) {
                return EdgeFreeTtsClient.resolveEdgeVoiceForText(selected, text, preferFemale = preferFemale)
            }
            if (config.engine == NeuralVoiceEngineType.AZURE_NEURAL_MM && selected.contains("Neural")) {
                return EdgeFreeTtsClient.resolveEdgeVoiceForText(selected, text, preferFemale = preferFemale)
            }
            // Map non-default Gemini / OpenAI / ElevenLabs / Fish voice presets to distinct Burmese personas
            // while keeping each engine's neutral default pinned to base Thiha / Nilar.
            val key = selected.trim().lowercase(Locale.US)
            return if (preferFemale) {
                when (key) {
                    "kore", "21m00tcm4tlvdq8ikwam", "54e3a85ac9594ffa83264bc8a42f0651", "nova", "" ->
                        NeuralVoiceConfig.DEFAULT_EDGE_VOICE_FEMALE
                    "leda", "autonoe", "coral", "laomedeia" -> "my-MM-NilarNeural#zarchi"
                    "zephyr", "aoede", "pulcherrima", "exavitqu4vr4xnsdxmal", "shoon" -> "my-MM-NilarNeural#maythu"
                    "sulafat", "despina", "vindemiatrix", "achernar", "shimmer", "thazin" -> "my-MM-NilarNeural#sumyat"
                    "callirrhoe", "erinome" -> "my-MM-NilarNeural#mamachill"
                    "gacrux", "sage" -> "my-MM-NilarNeural#hninwai"
                    else -> {
                        val variants = listOf(
                            NeuralVoiceConfig.DEFAULT_EDGE_VOICE_FEMALE,
                            "my-MM-NilarNeural#maythu",
                            "my-MM-NilarNeural#sumyat",
                            "my-MM-NilarNeural#mamachill",
                            "my-MM-NilarNeural#hninwai",
                            "my-MM-NilarNeural#zarchi",
                        )
                        variants[(key.hashCode() and 0x7FFFFFFF) % variants.size]
                    }
                }
            } else {
                when (key) {
                    "charon", "pninz6obpgdqgcfmajgb", "7f92f8afb8ec43bf81429cc1c9199cb1", "onyx", "" ->
                        NeuralVoiceConfig.DEFAULT_EDGE_VOICE_MALE
                    "algenib", "orus", "sadaltager", "2eiwwnxfnvu5jabpnv8n", "ash" ->
                        "my-MM-ThihaNeural#minkhant"
                    "alnilam", "schedar" -> "my-MM-ThihaNeural#villain"
                    "iapetus", "rasalgethi" -> "my-MM-ThihaNeural#elder"
                    "fenrir", "puck", "sadachbia", "htet-myat" -> "my-MM-ThihaNeural#kyawzin"
                    "enceladus", "umbriel", "ko-banyar" -> "my-MM-ThihaNeural#chan"
                    "algieba", "echo" -> "my-MM-ThihaNeural#kohtet"
                    "achird" -> "my-MM-ThihaNeural#aungmyo"
                    else -> {
                        val variants = listOf(
                            NeuralVoiceConfig.DEFAULT_EDGE_VOICE_MALE,
                            "my-MM-ThihaNeural#chan",
                            "my-MM-ThihaNeural#minkhant",
                            "my-MM-ThihaNeural#villain",
                            "my-MM-ThihaNeural#elder",
                            "my-MM-ThihaNeural#kyawzin",
                            "my-MM-ThihaNeural#kohtet",
                            "my-MM-ThihaNeural#aungmyo",
                        )
                        variants[(key.hashCode() and 0x7FFFFFFF) % variants.size]
                    }
                }
            }
        }

        /**
         * Computes a wide, distinctly audible pitch target when Edge WebSocket falls back to single-voice
         * Google Translate TTS (`my`), preserving distinct gender & persona separation across all 14 voices.
         */
        fun resolveGoogleFallbackPitch(
            voiceId: String,
            timbre: com.example.model.BurmeseVoiceTimbreProfile,
            userPitch: Float = 1.0f,
            isFemaleTarget: Boolean = EdgeFreeTtsClient.isLikelyFemaleVoiceName(voiceId),
        ): Float {
            val lower = voiceId.trim().lowercase(Locale.US)
            val baseTarget = when {
                lower.endsWith("#villain") -> 0.56f
                lower.endsWith("#minkhant") -> 0.60f
                lower.endsWith("#elder") -> 0.64f
                lower.endsWith("#kohtet") -> 0.67f
                lower.endsWith("#chan") -> 0.73f
                lower.endsWith("#aungmyo") -> 0.79f
                lower.endsWith("#kyawzin") -> 0.86f
                lower.endsWith("#sumyat") -> 0.86f
                lower.endsWith("#mamachill") -> 0.93f
                lower.endsWith("#hninwai") -> 1.07f
                lower.endsWith("#maythu") -> 1.16f
                lower.endsWith("#zarchi") -> 1.26f
                !isFemaleTarget -> (0.70f * (timbre.pitchMultiplier / 0.92f)).coerceIn(0.56f, 0.88f)
                else -> timbre.pitchMultiplier.coerceIn(0.84f, 1.30f)
            }
            val scaled = baseTarget * userPitch
            return if (!isFemaleTarget) {
                scaled.coerceIn(0.55f, 0.90f)
            } else {
                scaled.coerceIn(0.84f, 1.34f)
            }
        }

        fun escapeXml(raw: String): String {
            return buildString(raw.length + 16) {
                raw.forEach { ch ->
                    when (ch) {
                        '&' -> append("&amp;")
                        '<' -> append("&lt;")
                        '>' -> append("&gt;")
                        '"' -> append("&quot;")
                        '\'' -> append("&apos;")
                        else -> append(ch)
                    }
                }
            }
        }

        fun formatSsmlRatePercent(rateMultiplier: Float): String {
            val pct = ((rateMultiplier.coerceIn(0.6f, 1.6f) - 1.0f) * 100f).roundToInt()
            return if (pct >= 0) "+$pct%" else "$pct%"
        }

        fun formatSsmlPitchPercent(pitchMultiplier: Float): String {
            val pct = ((pitchMultiplier.coerceIn(0.6f, 1.5f) - 1.0f) * 100f).roundToInt()
            return if (pct >= 0) "+$pct%" else "$pct%"
        }

        fun buildAzureSsml(
            text: String,
            voiceName: String,
            speechRate: Float = 1.0f,
            pitch: Float = 1.0f,
        ): String {
            val candidateBase = EdgeFreeTtsClient.baseVoiceId(voiceName)
            val rawVoice = if (candidateBase.startsWith("my-MM", ignoreCase = true)) {
                candidateBase
            } else if (EdgeFreeTtsClient.isLikelyFemaleVoiceName(voiceName)) {
                NeuralVoiceConfig.DEFAULT_AZURE_VOICE_FEMALE
            } else {
                NeuralVoiceConfig.DEFAULT_AZURE_VOICE_MALE
            }
            val timbre = EdgeFreeTtsClient.resolveTimbreForVoice(voiceName)
            val effectiveRate = (speechRate * timbre.rateMultiplier).coerceIn(0.70f, 1.45f)
            val effectivePitch = (pitch * timbre.pitchMultiplier).coerceIn(0.80f, 1.25f)
            val localeTag = "my-MM"
            val rateStr = formatSsmlRatePercent(effectiveRate)
            val pitchStr = formatSsmlPitchPercent(effectivePitch)
            val escapedText = EdgeFreeTtsClient.injectNaturalBurmeseSsmlBreaks(escapeXml(text.trim()))
            return """
                |<speak version="1.0" xmlns="http://www.w3.org/2001/10/synthesis" xml:lang="$localeTag">
                |  <voice name="$rawVoice">
                |    <prosody rate="$rateStr" pitch="$pitchStr">$escapedText</prosody>
                |  </voice>
                |</speak>
            """.trimMargin()
        }

        fun escapeJsonString(raw: String): String {
            return buildString(raw.length + 16) {
                raw.forEach { ch ->
                    when (ch) {
                        '\\' -> append("\\\\")
                        '"' -> append("\\\"")
                        '\n' -> append("\\n")
                        '\r' -> append("\\r")
                        '\t' -> append("\\t")
                        else -> {
                            if (ch.code < 0x20) {
                                append(String.format(Locale.US, "\\u%04x", ch.code))
                            } else {
                                append(ch)
                            }
                        }
                    }
                }
            }
        }

        fun buildElevenLabsJsonPayload(
            text: String,
            modelId: String,
            stability: Float = 0.50f,
            similarityBoost: Float = 0.75f,
            languageCode: String? = if (
                (modelId.startsWith("eleven_v4", ignoreCase = true) ||
                    modelId.startsWith("eleven_v3", ignoreCase = true)) &&
                EdgeFreeTtsClient.containsMyanmarScript(text)
            ) {
                "my"
            } else {
                null
            },
        ): String {
            val safeText = escapeJsonString(text.trim())
            val safeModel = escapeJsonString(modelId.trim())
            val st = String.format(Locale.US, "%.2f", stability.coerceIn(0f, 1f))
            val sim = String.format(Locale.US, "%.2f", similarityBoost.coerceIn(0f, 1f))
            val isV3OrV4 = modelId.startsWith("eleven_v4", ignoreCase = true) ||
                modelId.startsWith("eleven_v3", ignoreCase = true)
            val langField = languageCode?.trim()?.takeIf { it.isNotEmpty() }
                ?.let { ""","language_code":"${escapeJsonString(it)}"""" }
                .orEmpty()
            val settingsJson = if (isV3OrV4) {
                """{"stability":$st,"similarity_boost":$sim}"""
            } else {
                """{"stability":$st,"similarity_boost":$sim,"use_speaker_boost":true}"""
            }
            return """{"text":"$safeText","model_id":"$safeModel"$langField,"voice_settings":$settingsJson}"""
        }

        fun buildFishAudioJsonPayload(
            text: String,
            referenceId: String,
        ): String {
            val safeText = escapeJsonString(text.trim())
            val safeRef = escapeJsonString(referenceId.trim())
            return if (safeRef.isNotEmpty()) {
                """{"text":"$safeText","reference_id":"$safeRef","format":"wav","normalize":true}"""
            } else {
                """{"text":"$safeText","format":"wav","normalize":true}"""
            }
        }

        fun buildOpenAiTtsJsonPayload(
            text: String,
            voice: String,
            styleInstructions: String,
            speed: Float = 1.0f,
        ): String {
            val safeText = escapeJsonString(text.trim())
            val safeVoice = escapeJsonString(voice.trim())
            val safeInstr = escapeJsonString(styleInstructions.trim())
            val safeSpeed = String.format(Locale.US, "%.2f", speed.coerceIn(0.6f, 1.6f))
            return """{"model":"gpt-4o-mini-tts","input":"$safeText","voice":"$safeVoice","instructions":"$safeInstr","response_format":"pcm","speed":$safeSpeed}"""
        }

        fun buildGeminiTtsJsonPayload(
            text: String,
            voiceName: String,
            actingStyle: String = "",
            isFemale: Boolean = EdgeFreeTtsClient.isLikelyFemaleVoiceName(voiceName),
        ): String {
            val cleanedText = text.trim()
            val cleanedStyle = actingStyle.trim()
            val composedPrompt = if (cleanedStyle.isNotEmpty() && !cleanedStyle.equals(
                    "Narrate in natural, expressive Burmese movie recap style with engaging pacing and clear emotion.",
                    ignoreCase = true,
                )
            ) {
                "$cleanedStyle: $cleanedText"
            } else {
                // Keep pure Burmese transcript without English bracket prefixes so Gemini TTS speaks naturally in Burmese
                cleanedText
            }
            val safePrompt = escapeJsonString(composedPrompt)
            val candidateVoice = voiceName.trim().ifEmpty {
                if (isFemale) NeuralVoiceConfig.DEFAULT_GEMINI_VOICE_FEMALE else NeuralVoiceConfig.DEFAULT_GEMINI_VOICE
            }
            val safeVoice = escapeJsonString(
                if (EdgeFreeTtsClient.isLikelyFemaleVoiceName(candidateVoice) != isFemale) {
                    if (isFemale) NeuralVoiceConfig.DEFAULT_GEMINI_VOICE_FEMALE else NeuralVoiceConfig.DEFAULT_GEMINI_VOICE
                } else {
                    candidateVoice
                }
            )
            return """{"contents":[{"parts":[{"text":"$safePrompt"}]}],"generationConfig":{"responseModalities":["AUDIO"],"speechConfig":{"voiceConfig":{"prebuiltVoiceConfig":{"voiceName":"$safeVoice"}}}}}"""
        }

        fun parseGeminiTtsAudioPayload(jsonBody: String): Pair<Int, ByteArray> {
            val mimeMatch = Regex(""""mimeType"\s*:\s*"([^"]+)"""").find(jsonBody)?.groupValues?.getOrNull(1).orEmpty()
            val rateMatch = Regex("""rate=(\d+)""").find(mimeMatch)?.groupValues?.getOrNull(1)?.toIntOrNull()
            val sampleRate = rateMatch?.takeIf { it in 8_000..96_000 } ?: NEURAL_PCM_SAMPLE_RATE

            val dataB64 = Regex(""""data"\s*:\s*"([A-Za-z0-9+/=_\-\s]+)"""")
                .find(jsonBody)
                ?.groupValues
                ?.getOrNull(1)
                ?.filterNot { it.isWhitespace() }
                .orEmpty()

            require(dataB64.isNotEmpty()) {
                val errHint = extractErrorMessage(jsonBody)
                "Gemini TTS returned no inline audio data ($errHint)"
            }
            return sampleRate to decodeBase64PureKotlin(dataB64)
        }

        fun decodeBase64PureKotlin(encoded: String): ByteArray {
            val clean = encoded.trim()
                .replace('-', '+')
                .replace('_', '/')
                .filterNot { it.isWhitespace() }
            if (clean.isEmpty()) return ByteArray(0)

            val out = java.io.ByteArrayOutputStream((clean.length * 3) / 4)
            var buffer = 0
            var bitsCollected = 0
            for (ch in clean) {
                if (ch == '=') break
                val value = when (ch) {
                    in 'A'..'Z' -> ch.code - 'A'.code
                    in 'a'..'z' -> ch.code - 'a'.code + 26
                    in '0'..'9' -> ch.code - '0'.code + 52
                    '+' -> 62
                    '/' -> 63
                    else -> continue
                }
                buffer = (buffer shl 6) or value
                bitsCollected += 6
                if (bitsCollected >= 8) {
                    bitsCollected -= 8
                    out.write((buffer ushr bitsCollected) and 0xFF)
                }
            }
            return out.toByteArray()
        }

        fun parseElevenLabsClonedVoiceId(jsonBody: String): String? {
            val regex = Regex(""""voice_id"\s*:\s*"([^"]+)"""")
            return regex.find(jsonBody)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
        }

        fun extractErrorMessage(bodyText: String): String {
            val jsonMessage = runCatching {
                val root = org.json.JSONObject(bodyText)
                val errObj = root.optJSONObject("error") ?: root
                errObj.optString("message", "").trim().takeIf { it.isNotEmpty() }
            }.getOrNull()
            if (jsonMessage != null) return jsonMessage
            val msgRegex = Regex(""""message"\s*:\s*"([^"]+)"""")
            return msgRegex.find(bodyText)?.groupValues?.getOrNull(1)
                ?: bodyText.replace('\n', ' ').trim().take(160).ifEmpty { "Unknown network error" }
        }

        fun isValidPcmWavBytes(bytes: ByteArray): Boolean {
            if (bytes.size <= 44) return false
            val riff = String(bytes, 0, 4, Charsets.US_ASCII)
            val wave = String(bytes, 8, 4, Charsets.US_ASCII)
            return riff == "RIFF" && wave == "WAVE"
        }

        fun hasAudiblePcmSamples(samples: ShortArray): Boolean {
            if (samples.isEmpty()) return false
            var maxAbs = 0
            for (sample in samples) {
                val a = kotlin.math.abs(sample.toInt())
                if (a > maxAbs) {
                    maxAbs = a
                    if (maxAbs >= 12) return true
                }
            }
            return false
        }

        fun hasAudiblePcmSignal(wavBytes: ByteArray): Boolean {
            if (!isValidPcmWavBytes(wavBytes) || wavBytes.size < 64) return false
            val parsed = runCatching { PcmWavUtils.parseWavPcm(wavBytes) }.getOrNull() ?: return false
            return hasAudiblePcmSamples(parsed.samplesMono)
        }

        fun hasAudiblePcmSignal(wavFile: File): Boolean {
            if (!wavFile.exists() || !wavFile.isFile || wavFile.length() <= 64L) return false
            return runCatching {
                java.io.BufferedInputStream(wavFile.inputStream(), 16 * 1024).use { input ->
                    val riffHeader = ByteArray(12)
                    if (readFullyCount(input, riffHeader, 12) < 12) return false
                    if (String(riffHeader, 0, 4, Charsets.US_ASCII) != "RIFF" ||
                        String(riffHeader, 8, 4, Charsets.US_ASCII) != "WAVE"
                    ) {
                        return false
                    }
                    val subHeader = ByteArray(8)
                    val chunkBuf = ByteArray(16 * 1024)
                    var bitsPerSample = 16
                    while (readFullyCount(input, subHeader, 8) == 8) {
                        val id = String(subHeader, 0, 4, Charsets.US_ASCII)
                        val chunkSize = ((subHeader[4].toInt() and 0xFF) or
                            ((subHeader[5].toInt() and 0xFF) shl 8) or
                            ((subHeader[6].toInt() and 0xFF) shl 16) or
                            ((subHeader[7].toInt() and 0xFF) shl 24)).toLong().coerceAtLeast(0L)
                        if (id == "fmt ") {
                            val toRead = minOf(chunkSize, chunkBuf.size.toLong()).toInt()
                            val got = readFullyCount(input, chunkBuf, toRead)
                            if (got >= 16) {
                                bitsPerSample = (chunkBuf[14].toInt() and 0xFF) or ((chunkBuf[15].toInt() and 0xFF) shl 8)
                            }
                            val skipRest = chunkSize - got + (chunkSize and 1L)
                            if (skipRest > 0L) skipFullyBytes(input, skipRest)
                            if (bitsPerSample != 16) return false
                        } else if (id == "data") {
                            var remaining = chunkSize
                            var carryOddByte = -1
                            while (remaining > 0L) {
                                val want = minOf(remaining, chunkBuf.size.toLong()).toInt()
                                val n = input.read(chunkBuf, 0, want)
                                if (n <= 0) break
                                var i = 0
                                if (carryOddByte >= 0) {
                                    val s = ((chunkBuf[0].toInt() shl 8) or (carryOddByte and 0xFF))
                                    if (kotlin.math.abs(s) >= 12) return true
                                    carryOddByte = -1
                                    i = 1
                                }
                                while (i + 1 < n) {
                                    val s = ((chunkBuf[i + 1].toInt() shl 8) or (chunkBuf[i].toInt() and 0xFF))
                                    if (kotlin.math.abs(s) >= 12) return true
                                    i += 2
                                }
                                if (i < n) {
                                    carryOddByte = chunkBuf[i].toInt() and 0xFF
                                }
                                remaining -= n.toLong()
                            }
                            return false
                        } else {
                            skipFullyBytes(input, chunkSize + (chunkSize and 1L))
                        }
                    }
                    false
                }
            }.getOrDefault(false)
        }

        private fun readFullyCount(input: java.io.InputStream, dest: ByteArray, len: Int): Int {
            var total = 0
            while (total < len) {
                val n = input.read(dest, total, len - total)
                if (n <= 0) break
                total += n
            }
            return total
        }

        private fun skipFullyBytes(input: java.io.InputStream, bytesToSkip: Long) {
            var rem = bytesToSkip
            while (rem > 0L) {
                val skipped = input.skip(rem)
                if (skipped > 0L) {
                    rem -= skipped
                } else {
                    if (input.read() < 0) break
                    rem--
                }
            }
        }

        fun wrapRawPcmAsWavBytes(
            rawPcmLeBytes: ByteArray,
            sampleRate: Int = NEURAL_PCM_SAMPLE_RATE,
        ): ByteArray {
            val dataBytes = rawPcmLeBytes.size
            val totalSize = 36 + dataBytes
            val out = ByteArray(44 + dataBytes)
            // RIFF header
            "RIFF".toByteArray(Charsets.US_ASCII).copyInto(out, 0)
            writeLeInt(out, 4, totalSize)
            "WAVE".toByteArray(Charsets.US_ASCII).copyInto(out, 8)
            "fmt ".toByteArray(Charsets.US_ASCII).copyInto(out, 12)
            writeLeInt(out, 16, 16) // PCM chunk size
            writeLeShort(out, 20, 1) // AudioFormat = 1 (PCM)
            writeLeShort(out, 22, 1) // Mono
            writeLeInt(out, 24, sampleRate)
            writeLeInt(out, 28, sampleRate * 2)
            writeLeShort(out, 32, 2) // BlockAlign
            writeLeShort(out, 34, 16) // BitsPerSample
            "data".toByteArray(Charsets.US_ASCII).copyInto(out, 36)
            writeLeInt(out, 40, dataBytes)
            rawPcmLeBytes.copyInto(out, 44)
            return out
        }

        private fun writeLeInt(dest: ByteArray, offset: Int, value: Int) {
            dest[offset] = (value and 0xFF).toByte()
            dest[offset + 1] = ((value ushr 8) and 0xFF).toByte()
            dest[offset + 2] = ((value ushr 16) and 0xFF).toByte()
            dest[offset + 3] = ((value ushr 24) and 0xFF).toByte()
        }

        private fun writeLeShort(dest: ByteArray, offset: Int, value: Int) {
            dest[offset] = (value and 0xFF).toByte()
            dest[offset + 1] = ((value ushr 8) and 0xFF).toByte()
        }

        internal fun resolveAlternateGeminiTtsModel(currentModelId: String): String {
            return if (currentModelId == GeminiTtsModelOption.FLASH_2_5_TTS.modelId) {
                GeminiTtsModelOption.PRO_2_5_TTS.modelId
            } else {
                GeminiTtsModelOption.FLASH_2_5_TTS.modelId
            }
        }

        fun computeCacheKey(
            engine: NeuralVoiceEngineType,
            voiceId: String,
            modelId: String,
            speechRate: Float,
            pitch: Float,
            text: String,
            extraVariant: String = "",
        ): String {
            val raw = "NV7|${engine.name}|$voiceId|$modelId|${formatSsmlRatePercent(speechRate)}|${formatSsmlPitchPercent(pitch)}|$extraVariant|$text"
            val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
            return digest.take(12).joinToString("") { "%02x".format(it) }
        }
    }
}
