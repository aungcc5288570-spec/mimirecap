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

    private val env: OrtEnvironment by lazy {
        try {
            OrtEnvironment.getEnvironment()
        } catch (t: Throwable) {
            throw IllegalStateException("ONNX Runtime failed to initialize: ${t.message ?: t.javaClass.simpleName}", t)
        }
    }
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
            val chunks = NaraMiniTextProcessor.splitTextIntoSynthesisChunks(cleanText, maxChars = 95)
            val pcmChunks = ArrayList<ShortArray>(chunks.size * 2)
            val silenceGap = ShortArray((loaded.metadata.sampleRate * 0.085f).roundToInt().coerceAtLeast(0))
            var totalSamples = 0
            var hasAudibleSample = false
            var lastChunkError: Throwable? = null

            try {
                chunks.forEachIndexed { idx, chunkText ->
                    val phonemes = NaraMiniTextProcessor.textToPhonemes(
                        text = chunkText,
                        externalLexicon = loaded.externalLexicon,
                    )
                    var tokenIds = NaraMiniTextProcessor.tokenizePhonemes(
                        phonemes = phonemes,
                        vocab = loaded.metadata.vocab,
                        maxTokenId = loaded.metadata.maxVocabId,
                    )
                    if (tokenIds.size <= 2) {
                        val fallbackPhonemes = buildReadableFallbackPhonemes(chunkText)
                        if (fallbackPhonemes.isNotEmpty()) {
                            tokenIds = NaraMiniTextProcessor.tokenizePhonemes(
                                phonemes = fallbackPhonemes,
                                vocab = loaded.metadata.vocab,
                                maxTokenId = loaded.metadata.maxVocabId,
                            )
                        }
                    }
                    if (tokenIds.size <= 2) return@forEachIndexed

                    val rawFloatWave = try {
                        runKokoroGraph(
                            loaded = loaded,
                            tokenIds = tokenIds,
                            speed = speed.coerceIn(0.65f, 1.45f),
                        )
                    } catch (t: Throwable) {
                        lastChunkError = t
                        closeVoice(cleanVoice)
                        throw IllegalStateException(
                            "Nara Mini inference failed for voice $cleanVoice: ${t.message ?: t.javaClass.simpleName}",
                            t,
                        )
                    }
                    if (rawFloatWave.isNotEmpty()) {
                        val chunkPcm = floatWaveToNormalizedPcm16(rawFloatWave)
                        if (chunkPcm.isNotEmpty()) {
                            if (!hasAudibleSample && hasAudiblePcm(chunkPcm)) {
                                hasAudibleSample = true
                            }
                            pcmChunks += chunkPcm
                            totalSamples += chunkPcm.size
                            if (idx < chunks.lastIndex && silenceGap.isNotEmpty()) {
                                pcmChunks += silenceGap
                                totalSamples += silenceGap.size
                            }
                        }
                    }
                }
            } catch (t: Throwable) {
                closeVoice(cleanVoice)
                throw t
            }

            if (totalSamples == 0 && lastChunkError != null) {
                throw lastChunkError!!
            }
            require(totalSamples > 0) {
                "Nara Mini produced empty/silent waveform for voice $cleanVoice"
            }
            require(hasAudibleSample) {
                "Nara Mini produced dead-silent audio for voice $cleanVoice"
            }

            val rawLeBytes = ByteArray(totalSamples * 2)
            var outByteIdx = 0
            for (chunk in pcmChunks) {
                for (i in chunk.indices) {
                    val sample = chunk[i].toInt()
                    rawLeBytes[outByteIdx++] = (sample and 0xFF).toByte()
                    rawLeBytes[outByteIdx++] = ((sample ushr 8) and 0xFF).toByte()
                }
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
            "Nara Mini voice '$voiceId' is not downloaded or incomplete"
        }

        val voiceJsonFile = checkNotNull(artifacts.voiceJsonFile) {
            "Nara Mini voice '$voiceId' is missing voice.json metadata"
        }
        val voiceJsonText = voiceJsonFile.readText()
        val configJsonText = artifacts.configJsonFile?.takeIf { it.exists() }?.readText()
        val metadata = try {
            NaraMiniTextProcessor.parseVoiceMetadata(
                voiceId = voiceId,
                voiceJsonText = voiceJsonText,
                configJsonText = configJsonText,
            )
        } catch (t: Throwable) {
            modelManager.invalidateCorruptVoice(voiceId)
            throw IllegalStateException("Corrupt voice.json for '$voiceId': ${t.message}", t)
        }
        val lexicon = NaraMiniTextProcessor.loadExternalLexicon(artifacts.rootRepoDir)

        var opts: OrtSession.SessionOptions? = null
        var encoderSession: OrtSession? = null
        var decoderSession: OrtSession? = null
        var monolithicSession: OrtSession? = null
        try {
            opts = OrtSession.SessionOptions().apply {
                setIntraOpNumThreads(2)
                setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
            }
            encoderSession = artifacts.encoderFile?.let { env.createSession(it.absolutePath, opts) }
            decoderSession = artifacts.decoderFile?.let { env.createSession(it.absolutePath, opts) }
            monolithicSession = if (encoderSession == null || decoderSession == null) {
                artifacts.monolithicModelFile?.let { env.createSession(it.absolutePath, opts) }
            } else {
                null
            }
            check(monolithicSession != null || (encoderSession != null && decoderSession != null)) {
                "Nara Mini ONNX graph missing encoder/decoder or monolithic model for '$voiceId'"
            }
        } catch (t: Throwable) {
            runCatching { encoderSession?.close() }
            runCatching { decoderSession?.close() }
            runCatching { monolithicSession?.close() }
            if (t.message?.contains("invalid", ignoreCase = true) == true ||
                t.message?.contains("protobuf", ignoreCase = true) == true ||
                t.message?.contains("corrupt", ignoreCase = true) == true
            ) {
                modelManager.invalidateCorruptVoice(voiceId)
            }
            throw IllegalStateException("Failed to load Nara Mini ONNX model for '$voiceId': ${t.message}", t)
        } finally {
            runCatching { opts?.close() }
        }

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
                        lower.contains("mask") -> {
                            val seqLen = alignedAsrTensor?.second?.getOrNull(2)?.toInt() ?: tokenIds.size
                            val t = createMaskTensor(nodeInfo.info as? TensorInfo, seqLen.coerceAtLeast(1))
                            decTensors += t
                            decInputs[inName] = t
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
                lower.contains("mask") -> {
                    createMaskTensor(tensorInfo, tokenIds.size)
                }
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
                lower.contains("speaker") || lower.contains("sid") || lower.contains("voice_id") -> {
                    createScalarIntOrLongTensor(tensorInfo, 0L)
                }
                else -> continue
            }
            tensorsToClose += tensor
            inputs[name] = tensor
        }
        return inputs
    }

    private fun createMaskTensor(info: TensorInfo?, seqLen: Int): OnnxTensor {
        val safeLen = seqLen.coerceAtLeast(1)
        val rank = info?.shape?.size ?: 2
        val shape = if (rank == 1) longArrayOf(safeLen.toLong()) else longArrayOf(1L, safeLen.toLong())
        return when (info?.type) {
            OnnxJavaType.BOOL -> {
                if (rank == 1) {
                    OnnxTensor.createTensor(env, BooleanArray(safeLen) { true })
                } else {
                    OnnxTensor.createTensor(env, arrayOf(BooleanArray(safeLen) { true }))
                }
            }
            OnnxJavaType.FLOAT -> {
                OnnxTensor.createTensor(env, FloatBuffer.wrap(FloatArray(safeLen) { 1f }), shape)
            }
            OnnxJavaType.INT32 -> {
                OnnxTensor.createTensor(env, IntBuffer.wrap(IntArray(safeLen) { 1 }), shape)
            }
            else -> {
                OnnxTensor.createTensor(env, LongBuffer.wrap(LongArray(safeLen) { 1L }), shape)
            }
        }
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
        if (dim1 <= 0 || dim2 <= 0) return null
        val durations = readIntDurations(predDur)
        if (durations.isEmpty()) return null

        val rawData = readFloatArray(tEn)
        // Determine whether t_en is [1, C, T] or [1, T, C]
        val isChannelsFirst = dim2 == durations.size && dim1 != durations.size
        val seqLen = if (isChannelsFirst) dim2 else dim1
        val channels = if (isChannelsFirst) dim1 else dim2
        if (seqLen <= 0 || channels <= 0 || rawData.size < channels * seqLen) return null
        val totalFrames = durations.take(seqLen).sum().coerceIn(1, MAX_ALIGNED_FRAMES)
        if (channels.toLong() * totalFrames.toLong() > MAX_ALIGNED_ELEMENTS) return null

        // Kokoro decoder expects ASR as [1, C, totalFrames]
        val aligned = FloatArray(channels * totalFrames)
        var frameIdx = 0
        for (tokenIdx in 0 until minOf(seqLen, durations.size)) {
            val rep = durations[tokenIdx].coerceAtLeast(0)
            repeat(rep) {
                if (frameIdx < totalFrames) {
                    for (c in 0 until channels) {
                        val srcIdx = if (isChannelsFirst) {
                            c * seqLen + tokenIdx
                        } else {
                            tokenIdx * channels + c
                        }
                        if (srcIdx in rawData.indices) {
                            val v = rawData[srcIdx]
                            aligned[c * totalFrames + frameIdx] = if (v.isFinite()) v else 0f
                        }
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
                IntArray(fb.remaining()) {
                    val v = fb.get()
                    if (v.isFinite()) v.roundToInt().coerceIn(0, 200) else 0
                }
            }
        }
    }

    private fun normalizeStyle256(raw: FloatArray): FloatArray {
        val sanitized = FloatArray(256) { idx ->
            val v = raw.getOrElse(idx) { 0f }
            if (v.isFinite()) v else 0f
        }
        return sanitized
    }

    companion object {
        private const val MAX_ALIGNED_FRAMES = 12_000
        private const val MAX_ALIGNED_ELEMENTS = 16_000_000L

        internal fun floatWaveToNormalizedPcm16(wave: FloatArray): ShortArray {
            if (wave.isEmpty()) return ShortArray(0)
            var peak = 0f
            for (sample in wave) {
                if (!sample.isFinite()) continue
                val a = abs(sample)
                if (a > peak) peak = a
            }
            if (peak < 1e-4f || !peak.isFinite()) {
                return ShortArray(0)
            }
            val gain = if (peak > 0.96f) 0.94f / peak else 1.0f
            val pcm = ShortArray(wave.size)
            val fadeSamples = minOf(120, wave.size / 6)
            for (i in wave.indices) {
                val clean = if (wave[i].isFinite()) wave[i] else 0f
                var s = (clean * gain).coerceIn(-1f, 1f)
                if (fadeSamples > 0) {
                    if (i < fadeSamples) s *= (i.toFloat() / fadeSamples.toFloat())
                    val tailIdx = wave.lastIndex - i
                    if (tailIdx < fadeSamples) s *= (tailIdx.toFloat() / fadeSamples.toFloat())
                }
                pcm[i] = (s * 32767f).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            return pcm
        }

        internal fun hasAudiblePcm(pcm: ShortArray): Boolean {
            if (pcm.isEmpty()) return false
            var maxAbs = 0
            for (s in pcm) {
                val a = abs(s.toInt())
                if (a > maxAbs) {
                    maxAbs = a
                    if (maxAbs >= 16) return true
                }
            }
            return false
        }

        internal fun buildReadableFallbackPhonemes(rawText: String): String {
            val letters = rawText.filter { it.isLetterOrDigit() }
            if (letters.isEmpty()) return ""
            return "a " + letters.take(24).map { ch ->
                if (ch in 'a'..'z' || ch in 'A'..'Z') ch.lowercaseChar() else 'a'
            }.joinToString(" ")
        }
    }
}
