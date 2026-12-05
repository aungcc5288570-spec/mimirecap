package com.example.data

import ai.onnxruntime.OnnxJavaType
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import ai.onnxruntime.TensorInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.FloatBuffer
import java.nio.IntBuffer
import java.nio.LongBuffer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Offline ONNX Runtime inference engine for `YeeNyunn/nara-mini-v1` (Kokoro Burmese + English TTS).
 *
 * Supports both:
 * 1. Split mobile export (`encoder.onnx` + `decoder_int8.onnx` / `decoder.onnx`)
 *    - Automatically handles aligned `(asr, F0_pred, N_pred)` outputs OR unaligned `(t_en, pred_dur, F0_pred, N_pred)`
 *      via duration `repeatInterleave` expansion
 * 2. Monolithic single-graph Kokoro ONNX (`model.onnx`)
 */
class NaraMiniOnnxSynthesizer(
    private val modelManager: NaraMiniModelManager,
) {
    private data class CachedVoiceSessions(
        val voiceId: String,
        val metadata: NaraMiniTextProcessor.VoiceMetadata,
        val externalLexicon: Map<String, String>,
        val encoderSession: OrtSession?,
        val decoderSession: OrtSession?,
        val monolithicSession: OrtSession?,
    ) {
        fun close() {
            runCatching { encoderSession?.close() }
            runCatching { decoderSession?.close() }
            runCatching { monolithicSession?.close() }
        }
    }

    private val env: OrtEnvironment by lazy { OrtEnvironment.getEnvironment() }
    private val sessionCache = ConcurrentHashMap<String, CachedVoiceSessions>()
    private val synthesisMutex = Mutex()

    init {
        modelManager.registerOnVoiceDeletedListener { deletedVoice ->
            closeVoice(deletedVoice)
        }
    }

    fun closeVoice(voiceId: String) {
        val clean = NaraMiniModelManager.sanitizeVoiceId(voiceId)
        sessionCache.remove(clean)?.close()
    }

    fun closeAll() {
        val keys = sessionCache.keys.toList()
        keys.forEach { key -> sessionCache.remove(key)?.close() }
    }

    /**
     * Synthesizes [text] with the downloaded Nara Mini [voiceId] into 24 kHz mono WAV bytes.
     */
    suspend fun synthesizeToWavBytes(
        voiceId: String,
        text: String,
        speed: Float = 1.0f,
    ): ByteArray = withContext(Dispatchers.IO) {
        val cleanVoice = NaraMiniModelManager.sanitizeVoiceId(voiceId)
        val cleanText = text.trim()
        require(cleanText.isNotEmpty()) { "Text for Nara Mini TTS cannot be empty" }

        synthesisMutex.withLock {
            val loaded = getOrLoadSessions(cleanVoice)
            val chunks = NaraMiniTextProcessor.splitTextIntoSynthesisChunks(cleanText, maxChars = 200)
            val allPcm = ArrayList<Short>()
            val silenceGapSamples = (loaded.metadata.sampleRate * 0.085f).roundToInt()

            chunks.forEachIndexed { idx, chunkText ->
                val phonemes = NaraMiniTextProcessor.textToPhonemes(
                    text = chunkText,
                    externalLexicon = loaded.externalLexicon,
                )
                val tokenIds = NaraMiniTextProcessor.tokenizePhonemes(
                    phonemes = phonemes,
                    vocab = loaded.metadata.vocab,
                )
                if (tokenIds.size <= 2) return@forEachIndexed

                val rawFloatWave = runKokoroGraph(
                    loaded = loaded,
                    tokenIds = tokenIds,
                    speed = speed.coerceIn(0.65f, 1.45f),
                )
                if (rawFloatWave.isNotEmpty()) {
                    val chunkPcm = floatWaveToNormalizedPcm16(rawFloatWave)
                    for (s in chunkPcm) allPcm += s
                    if (idx < chunks.lastIndex) {
                        repeat(silenceGapSamples) { allPcm += 0 }
                    }
                }
            }

            require(allPcm.isNotEmpty()) {
                "Nara Mini produced empty waveform for voice $cleanVoice"
            }

            val pcmArray = allPcm.toShortArray()
            val rawLeBytes = ByteArray(pcmArray.size * 2)
            for (i in pcmArray.indices) {
                val sample = pcmArray[i].toInt()
                rawLeBytes[i * 2] = (sample and 0xFF).toByte()
                rawLeBytes[i * 2 + 1] = ((sample ushr 8) and 0xFF).toByte()
            }
            NeuralVoiceEngine.wrapRawPcmAsWavBytes(
                rawPcmLeBytes = rawLeBytes,
                sampleRate = loaded.metadata.sampleRate,
            )
        }
    }

    private fun getOrLoadSessions(voiceId: String): CachedVoiceSessions {
        sessionCache[voiceId]?.let { return it }

        val artifacts = modelManager.resolveArtifacts(voiceId)
        check(artifacts.isComplete) {
            "Nara Mini voice '$voiceId' is not downloaded yet"
        }

        val voiceJsonText = artifacts.voiceJsonFile!!.readText()
        val configJsonText = artifacts.configJsonFile?.takeIf { it.exists() }?.readText()
        val metadata = NaraMiniTextProcessor.parseVoiceMetadata(
            voiceId = voiceId,
            voiceJsonText = voiceJsonText,
            configJsonText = configJsonText,
        )
        val lexicon = NaraMiniTextProcessor.loadExternalLexicon(artifacts.rootRepoDir)

        val opts = OrtSession.SessionOptions().apply {
            setIntraOpNumThreads(2)
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
        }

        val encoderSession = artifacts.encoderFile?.let { env.createSession(it.absolutePath, opts) }
        val decoderSession = artifacts.decoderFile?.let { env.createSession(it.absolutePath, opts) }
        val monolithicSession = if (encoderSession == null || decoderSession == null) {
            artifacts.monolithicModelFile?.let { env.createSession(it.absolutePath, opts) }
        } else {
            null
        }
        opts.close()

        val created = CachedVoiceSessions(
            voiceId = voiceId,
            metadata = metadata,
            externalLexicon = lexicon,
            encoderSession = encoderSession,
            decoderSession = decoderSession,
            monolithicSession = monolithicSession,
        )
        sessionCache[voiceId] = created
        return created
    }

    private fun runKokoroGraph(
        loaded: CachedVoiceSessions,
        tokenIds: LongArray,
        speed: Float,
    ): FloatArray {
        val phonemeCount = (tokenIds.size - 2).coerceAtLeast(1)
        val styleVec = loaded.metadata.selectStyleVector(phonemeCount)
        val refStyle = normalizeStyle256(styleVec)

        val mono = loaded.monolithicSession
        if (mono != null) {
            return runMonolithicSession(mono, tokenIds, refStyle, speed)
        }

        val encoder = checkNotNull(loaded.encoderSession) { "Missing Nara Mini encoder session" }
        val decoder = checkNotNull(loaded.decoderSession) { "Missing Nara Mini decoder session" }
        return runSplitEncoderDecoder(encoder, decoder, tokenIds, refStyle, speed)
    }

    private fun runMonolithicSession(
        session: OrtSession,
        tokenIds: LongArray,
        refStyle: FloatArray,
        speed: Float,
    ): FloatArray {
        val tensorsToClose = ArrayList<OnnxTensor>(4)
        try {
            val inputs = buildModelInputs(
                session = session,
                tokenIds = tokenIds,
                refStyle = refStyle,
                speed = speed,
                tensorsToClose = tensorsToClose,
            )
            session.run(inputs).use { result ->
                val audioTensor = pickAudioTensor(session, result)
                return readFloatArray(audioTensor)
            }
        } finally {
            tensorsToClose.forEach { runCatching { it.close() } }
        }
    }

    private fun runSplitEncoderDecoder(
        encoder: OrtSession,
        decoder: OrtSession,
        tokenIds: LongArray,
        refStyle: FloatArray,
        speed: Float,
    ): FloatArray {
        val encTensors = ArrayList<OnnxTensor>(4)
        val decTensors = ArrayList<OnnxTensor>(6)
        try {
            val encInputs = buildModelInputs(
                session = encoder,
                tokenIds = tokenIds,
                refStyle = refStyle,
                speed = speed,
                tensorsToClose = encTensors,
            )
            encoder.run(encInputs).use { encOut ->
                val namedOutputs = LinkedHashMap<String, OnnxTensor>()
                for (entry in encOut) {
                    val tensor = entry.value as? OnnxTensor
                    if (tensor != null) {
                        namedOutputs[entry.key] = tensor
                    }
                }

                // If encoder returns unaligned `t_en` + `pred_dur` (instead of pre-aligned `asr`), expand `t_en` by durations.
                val hasDirectAsr = namedOutputs.keys.any { it.equals("asr", ignoreCase = true) }
                val rawPredDur = findOutputByCandidates(namedOutputs, listOf("pred_dur", "durations", "duration", "dur"))
                val rawTEn = findOutputByCandidates(namedOutputs, listOf("t_en", "en", "encoder_hidden", "text_enc"))

                val alignedAsrTensor: Pair<FloatArray, LongArray>? = if (!hasDirectAsr && rawPredDur != null && rawTEn != null) {
                    buildAlignedAsrFromDurations(rawTEn, rawPredDur)
                } else {
                    null
                }

                val decInputs = LinkedHashMap<String, OnnxTensor>()
                for ((inName, nodeInfo) in decoder.inputInfo) {
                    val lower = inName.lowercase(Locale.US)
                    val matchedEnc = namedOutputs.entries.firstOrNull { it.key.equals(inName, ignoreCase = true) }?.value

                    when {
                        lower == "asr" && alignedAsrTensor != null -> {
                            val (data, shape) = alignedAsrTensor
                            val t = OnnxTensor.createTensor(env, FloatBuffer.wrap(data), shape)
                            decTensors += t
                            decInputs[inName] = t
                        }
                        matchedEnc != null -> {
                            decInputs[inName] = matchedEnc
                        }
                        lower.contains("style") || lower == "ref_s" || lower == "s" -> {
                            val t = createStyleTensor(nodeInfo.info as? TensorInfo, refStyle)
                            decTensors += t
                            decInputs[inName] = t
                        }
                        lower.contains("speed") -> {
                            val t = createScalarFloatTensor(nodeInfo.info as? TensorInfo, speed)
                            decTensors += t
                            decInputs[inName] = t
                        }
                        lower.contains("f0") -> {
                            findOutputByCandidates(namedOutputs, listOf("f0_pred", "f0", "pitch"))?.let {
                                decInputs[inName] = it
                            }
                        }
                        lower == "n" || lower.contains("n_pred") || lower.contains("energy") -> {
                            findOutputByCandidates(namedOutputs, listOf("n_pred", "n", "energy"))?.let {
                                decInputs[inName] = it
                            }
                        }
                        lower.contains("asr") -> {
                            findOutputByCandidates(namedOutputs, listOf("asr", "t_en", "en", "hidden"))?.let {
                                decInputs[inName] = it
                            }
                        }
                    }
                }

                decoder.run(decInputs).use { decOut ->
                    val audioTensor = pickAudioTensor(decoder, decOut)
                    return readFloatArray(audioTensor)
                }
            }
        } finally {
            encTensors.forEach { runCatching { it.close() } }
            decTensors.forEach { runCatching { it.close() } }
        }
    }

    private fun buildModelInputs(
        session: OrtSession,
        tokenIds: LongArray,
        refStyle: FloatArray,
        speed: Float,
        tensorsToClose: MutableList<OnnxTensor>,
    ): Map<String, OnnxTensor> {
        val inputs = LinkedHashMap<String, OnnxTensor>()
        for ((name, nodeInfo) in session.inputInfo) {
            val lower = name.lowercase(Locale.US)
            val tensorInfo = nodeInfo.info as? TensorInfo
            val tensor = when {
                lower.contains("token") || lower.contains("input_ids") || lower == "x" || lower == "ids" -> {
                    createTokenTensor(tensorInfo, tokenIds)
                }
                lower.contains("style") || lower == "ref_s" || lower == "s" -> {
                    createStyleTensor(tensorInfo, refStyle)
                }
                lower.contains("speed") -> {
                    createScalarFloatTensor(tensorInfo, speed)
                }
                lower.contains("length") || lower.contains("len") -> {
                    createScalarIntOrLongTensor(tensorInfo, tokenIds.size.toLong())
                }
                else -> continue
            }
            tensorsToClose += tensor
            inputs[name] = tensor
        }
        return inputs
    }

    private fun createTokenTensor(info: TensorInfo?, tokenIds: LongArray): OnnxTensor {
        val rank = info?.shape?.size ?: 2
        val shape = if (rank == 1) longArrayOf(tokenIds.size.toLong()) else longArrayOf(1L, tokenIds.size.toLong())
        return if (info?.type == OnnxJavaType.INT32) {
            val intIds = IntArray(tokenIds.size) { tokenIds[it].toInt() }
            OnnxTensor.createTensor(env, IntBuffer.wrap(intIds), shape)
        } else {
            OnnxTensor.createTensor(env, LongBuffer.wrap(tokenIds), shape)
        }
    }

    private fun createStyleTensor(info: TensorInfo?, refStyle: FloatArray): OnnxTensor {
        val shapeMeta = info?.shape
        val targetDim = shapeMeta?.lastOrNull()?.toInt()?.takeIf { it > 0 } ?: refStyle.size
        val prepared = if (targetDim == refStyle.size) {
            refStyle
        } else {
            FloatArray(targetDim) { idx -> refStyle.getOrElse(idx) { 0f } }
        }
        val rank = shapeMeta?.size ?: 2
        val tensorShape = when (rank) {
            1 -> longArrayOf(prepared.size.toLong())
            3 -> longArrayOf(1L, 1L, prepared.size.toLong())
            else -> longArrayOf(1L, prepared.size.toLong())
        }
        return OnnxTensor.createTensor(env, FloatBuffer.wrap(prepared), tensorShape)
    }

    private fun createScalarFloatTensor(info: TensorInfo?, value: Float): OnnxTensor {
        val rank = info?.shape?.size ?: 1
        val shape = if (rank == 0) longArrayOf() else longArrayOf(1L)
        return OnnxTensor.createTensor(env, FloatBuffer.wrap(floatArrayOf(value)), shape)
    }

    private fun createScalarIntOrLongTensor(info: TensorInfo?, value: Long): OnnxTensor {
        val rank = info?.shape?.size ?: 1
        val shape = if (rank == 0) longArrayOf() else longArrayOf(1L)
        return if (info?.type == OnnxJavaType.INT32) {
            OnnxTensor.createTensor(env, IntBuffer.wrap(intArrayOf(value.toInt())), shape)
        } else {
            OnnxTensor.createTensor(env, LongBuffer.wrap(longArrayOf(value)), shape)
        }
    }

    private fun findOutputByCandidates(
        outputs: Map<String, OnnxTensor>,
        candidates: List<String>,
    ): OnnxTensor? {
        for (cand in candidates) {
            outputs.entries.firstOrNull { it.key.equals(cand, ignoreCase = true) }?.let { return it.value }
        }
        for (cand in candidates) {
            outputs.entries.firstOrNull { it.key.contains(cand, ignoreCase = true) }?.let { return it.value }
        }
        return null
    }

    private fun buildAlignedAsrFromDurations(
        tEn: OnnxTensor,
        predDur: OnnxTensor,
    ): Pair<FloatArray, LongArray>? {
        val tShape = (tEn.info as? TensorInfo)?.shape ?: return null
        if (tShape.size != 3) return null
        val dim1 = tShape[1].toInt()
        val dim2 = tShape[2].toInt()
        val durations = readIntDurations(predDur)
        if (durations.isEmpty()) return null

        val rawData = readFloatArray(tEn)
        // Determine whether t_en is [1, C, T] or [1, T, C]
        val isChannelsFirst = dim2 == durations.size && dim1 != durations.size
        val seqLen = if (isChannelsFirst) dim2 else dim1
        val channels = if (isChannelsFirst) dim1 else dim2
        val totalFrames = durations.take(seqLen).sum().coerceAtLeast(1)

        // Kokoro decoder expects ASR as [1, C, totalFrames]
        val aligned = FloatArray(channels * totalFrames)
        var frameIdx = 0
        for (tokenIdx in 0 until minOf(seqLen, durations.size)) {
            val rep = durations[tokenIdx].coerceAtLeast(0)
            repeat(rep) {
                if (frameIdx < totalFrames) {
                    for (c in 0 until channels) {
                        val srcVal = if (isChannelsFirst) {
                            rawData[c * seqLen + tokenIdx]
                        } else {
                            rawData[tokenIdx * channels + c]
                        }
                        aligned[c * totalFrames + frameIdx] = srcVal
                    }
                    frameIdx++
                }
            }
        }
        return aligned to longArrayOf(1L, channels.toLong(), totalFrames.toLong())
    }

    private fun pickAudioTensor(session: OrtSession, result: OrtSession.Result): OnnxTensor {
        val preferredNames = listOf("waveform", "audio", "wav", "y", "output")
        for (cand in preferredNames) {
            for (outName in session.outputNames) {
                if (outName.equals(cand, ignoreCase = true) || outName.contains(cand, ignoreCase = true)) {
                    (result.get(outName).orElse(null) as? OnnxTensor)?.let { return it }
                }
            }
        }
        for (entry in result) {
            val tensor = entry.value as? OnnxTensor
            if (tensor != null) return tensor
        }
        error("No waveform tensor output found in Nara Mini ONNX result")
    }

    private fun readFloatArray(tensor: OnnxTensor): FloatArray {
        val fb = tensor.floatBuffer ?: return FloatArray(0)
        val out = FloatArray(fb.remaining())
        fb.get(out)
        return out
    }

    private fun readIntDurations(tensor: OnnxTensor): IntArray {
        return when ((tensor.info as? TensorInfo)?.type) {
            OnnxJavaType.INT64 -> {
                val lb = tensor.longBuffer ?: return IntArray(0)
                IntArray(lb.remaining()) { lb.get().toInt().coerceIn(0, 200) }
            }
            OnnxJavaType.INT32 -> {
                val ib = tensor.intBuffer ?: return IntArray(0)
                IntArray(ib.remaining()) { ib.get().coerceIn(0, 200) }
            }
            else -> {
                val fb = tensor.floatBuffer ?: return IntArray(0)
                IntArray(fb.remaining()) { fb.get().roundToInt().coerceIn(0, 200) }
            }
        }
    }

    private fun normalizeStyle256(raw: FloatArray): FloatArray {
        if (raw.size == 256) return raw
        return FloatArray(256) { idx -> raw.getOrElse(idx) { 0f } }
    }

    private fun floatWaveToNormalizedPcm16(wave: FloatArray): ShortArray {
        if (wave.isEmpty()) return ShortArray(0)
        var peak = 0f
        for (sample in wave) {
            val a = abs(sample)
            if (a > peak) peak = a
        }
        val gain = if (peak > 0.96f) 0.94f / peak else 1.0f
        val pcm = ShortArray(wave.size)
        val fadeSamples = minOf(120, wave.size / 6)
        for (i in wave.indices) {
            var s = (wave[i] * gain).coerceIn(-1f, 1f)
            if (fadeSamples > 0) {
                if (i < fadeSamples) s *= (i.toFloat() / fadeSamples.toFloat())
                val tailIdx = wave.lastIndex - i
                if (tailIdx < fadeSamples) s *= (tailIdx.toFloat() / fadeSamples.toFloat())
            }
            pcm[i] = (s * 32767f).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return pcm
    }
}
