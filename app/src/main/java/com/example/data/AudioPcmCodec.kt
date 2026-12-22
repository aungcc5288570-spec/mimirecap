package com.example.data

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Log
import com.example.model.BgmMixerConfig
import com.example.model.BgmMoodPreset
import com.example.model.OriginalAudioEnvelopeConfig
import com.example.model.SrtCue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val CODEC_TAG = "AudioPcmCodec"
private const val BGM_PREFS = "mini_recap_bgm_prefs"
private const val KEY_ENABLED = "bgm_enabled"
private const val KEY_PRESET = "bgm_preset"
private const val KEY_CUSTOM_PATH = "bgm_custom_path"
private const val KEY_CUSTOM_NAME = "bgm_custom_name"
private const val KEY_VOL = "bgm_volume"
private const val KEY_DUCK_ENABLED = "bgm_duck_enabled"
private const val KEY_DUCK_SCALE = "bgm_duck_scale"
private const val KEY_FADE_IN = "bgm_fade_in_ms"
private const val KEY_FADE_OUT = "bgm_fade_out_ms"
private const val KEY_LOOP = "bgm_loop"
private const val KEY_BGM_PITCH = "bgm_pitch_multiplier"
private const val KEY_BGM_ANTI_EQ = "bgm_anti_fingerprint_eq"
private const val KEY_ORIG_PITCH = "orig_copyright_pitch_shift"
private const val KEY_ORIG_ANTI_EQ = "orig_anti_fingerprint_eq"

interface BgmStore {
    val state: StateFlow<BgmMixerConfig>
    fun update(transform: (BgmMixerConfig) -> BgmMixerConfig)
    fun resetDefault()
    suspend fun importCustomAudioFromUri(uri: Uri): String?
    fun clearCustomAudio()
    fun loadOriginalAudioShield(): Pair<Float, Boolean> = 1.0f to false
    fun saveOriginalAudioShield(pitchShift: Float, antiFingerprintEq: Boolean) {}
}

class SharedPreferencesBgmStore(context: Context) : BgmStore {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(BGM_PREFS, Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(loadInitial())
    override val state: StateFlow<BgmMixerConfig> = _state.asStateFlow()

    override fun update(transform: (BgmMixerConfig) -> BgmMixerConfig) {
        val next = transform(_state.value)
        _state.value = next
        persist(next)
    }

    override fun resetDefault() {
        val defaults = BgmMixerConfig()
        _state.value = defaults
        persist(defaults)
    }

    override suspend fun importCustomAudioFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(appContext.filesDir, "bgm_custom").apply { mkdirs() }
            val displayName = resolveDisplayName(uri) ?: "custom_bgm_${System.currentTimeMillis()}.mp3"
            val ext = displayName.substringAfterLast('.', "audio").take(8)
            val destFile = File(dir, "bgm_custom_track.$ext")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { out ->
                    input.copyTo(out)
                    out.flush()
                }
            } ?: return@withContext null

            if (!destFile.exists() || destFile.length() == 0L) return@withContext null

            update {
                it.copy(
                    enabled = true,
                    moodPreset = BgmMoodPreset.CUSTOM_FILE,
                    customAudioPath = destFile.absolutePath,
                    customAudioDisplayName = displayName,
                )
            }
            displayName
        }.getOrNull()
    }

    override fun clearCustomAudio() {
        runCatching {
            _state.value.customAudioPath?.let { path ->
                File(path).delete()
            }
        }
        update {
            it.copy(
                moodPreset = if (it.moodPreset == BgmMoodPreset.CUSTOM_FILE) {
                    BgmMoodPreset.SUSPENSE_PULSE
                } else {
                    it.moodPreset
                },
                customAudioPath = null,
                customAudioDisplayName = null,
            )
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
    }

    override fun loadOriginalAudioShield(): Pair<Float, Boolean> {
        val pitch = prefs.safeFloat(KEY_ORIG_PITCH, 1.0f).coerceIn(0.92f, 1.08f)
        val eq = prefs.safeBoolean(KEY_ORIG_ANTI_EQ, false)
        return pitch to eq
    }

    override fun saveOriginalAudioShield(pitchShift: Float, antiFingerprintEq: Boolean) {
        prefs.edit()
            .putFloat(KEY_ORIG_PITCH, pitchShift.coerceIn(0.92f, 1.08f))
            .putBoolean(KEY_ORIG_ANTI_EQ, antiFingerprintEq)
            .apply()
    }

    private fun loadInitial(): BgmMixerConfig {
        val presetName = prefs.safeString(KEY_PRESET, BgmMoodPreset.SUSPENSE_PULSE.name)
        val preset = runCatching { BgmMoodPreset.valueOf(presetName.orEmpty()) }
            .getOrDefault(BgmMoodPreset.SUSPENSE_PULSE)
        val savedPath = prefs.safeString(KEY_CUSTOM_PATH, null)?.takeIf { runCatching { File(it).exists() }.getOrDefault(false) }
        val resolvedPreset = if (preset == BgmMoodPreset.CUSTOM_FILE && savedPath == null) {
            BgmMoodPreset.SUSPENSE_PULSE
        } else {
            preset
        }
        return BgmMixerConfig(
            enabled = prefs.safeBoolean(KEY_ENABLED, false),
            moodPreset = resolvedPreset,
            customAudioPath = savedPath,
            customAudioDisplayName = if (savedPath != null) prefs.safeString(KEY_CUSTOM_NAME, null) else null,
            bgmVolume = prefs.safeFloat(KEY_VOL, 0.36f).coerceIn(0f, 1.0f),
            autoDuckEnabled = prefs.safeBoolean(KEY_DUCK_ENABLED, true),
            duckedBgmScale = prefs.safeFloat(KEY_DUCK_SCALE, 0.25f).coerceIn(0.05f, 0.90f),
            fadeInMs = prefs.safeLong(KEY_FADE_IN, 800L).coerceIn(0L, 4_000L),
            fadeOutMs = prefs.safeLong(KEY_FADE_OUT, 1_200L).coerceIn(0L, 5_000L),
            loopToFitVideo = prefs.safeBoolean(KEY_LOOP, true),
            bgmPitchMultiplier = prefs.safeFloat(KEY_BGM_PITCH, 1.0f).coerceIn(0.92f, 1.08f),
            bgmAntiFingerprintEq = prefs.safeBoolean(KEY_BGM_ANTI_EQ, false),
        )
    }

    private fun persist(config: BgmMixerConfig) {
        prefs.edit()
            .putBoolean(KEY_ENABLED, config.enabled)
            .putString(KEY_PRESET, config.moodPreset.name)
            .putString(KEY_CUSTOM_PATH, config.customAudioPath)
            .putString(KEY_CUSTOM_NAME, config.customAudioDisplayName)
            .putFloat(KEY_VOL, config.bgmVolume)
            .putBoolean(KEY_DUCK_ENABLED, config.autoDuckEnabled)
            .putFloat(KEY_DUCK_SCALE, config.duckedBgmScale)
            .putLong(KEY_FADE_IN, config.fadeInMs)
            .putLong(KEY_FADE_OUT, config.fadeOutMs)
            .putBoolean(KEY_LOOP, config.loopToFitVideo)
            .putFloat(KEY_BGM_PITCH, config.bgmPitchMultiplier.coerceIn(0.92f, 1.08f))
            .putBoolean(KEY_BGM_ANTI_EQ, config.bgmAntiFingerprintEq)
            .apply()
    }
}

/**
 * Shared Android MediaExtractor + MediaCodec audio decoder/encoder & BGM video-mix bridge used by both
 * [VideoAudioMuxer] and [TimelineVideoExporter].
 */
object AndroidAudioCodecHelper {

    suspend fun resolvePlayableBgmFile(
        context: Context,
        config: BgmMixerConfig,
    ): File? = withContext(Dispatchers.IO) {
        if (config.moodPreset == BgmMoodPreset.CUSTOM_FILE) {
            val custom = config.customAudioPath?.let(::File)
            return@withContext if (custom != null && custom.exists() && custom.length() > 0L) custom else null
        }

        val cacheDir = File(context.cacheDir, "bgm_mood_wav").apply { mkdirs() }
        val wavFile = File(cacheDir, "mood_v2_${config.moodPreset.name.lowercase()}.wav")
        if (!wavFile.exists() || wavFile.length() < 44L) {
            val pcm = BgmMixerEngine.synthesizeMoodBgmPcm(
                preset = config.moodPreset,
                durationMs = 16_000L,
                sampleRate = PcmWavUtils.TARGET_SAMPLE_RATE,
            )
            PcmWavUtils.writeWavFile(wavFile, pcm, PcmWavUtils.TARGET_SAMPLE_RATE)
        }
        wavFile
    }

    suspend fun loadBgmMonoPcm(
        context: Context,
        config: BgmMixerConfig,
        targetSampleRate: Int,
    ): ShortArray? = withContext(Dispatchers.IO) {
        if (!config.enabled) return@withContext null

        if (config.moodPreset == BgmMoodPreset.CUSTOM_FILE) {
            val path = config.customAudioPath ?: return@withContext null
            val file = File(path)
            if (!file.exists()) return@withContext null
            return@withContext extractAndDecodeAudioToMono(
                context = context,
                sourceUri = Uri.fromFile(file),
                targetSampleRate = targetSampleRate,
            )
        }

        BgmMixerEngine.synthesizeMoodBgmPcm(
            preset = config.moodPreset,
            durationMs = 16_000L,
            sampleRate = targetSampleRate,
        )
    }

    /**
     * Applies original audio ducking/boost-to-end envelope and/or active [bgmConfig] (with speech-window Auto-Ducking)
     * into an already-rendered timeline MP4 file, keeping the video frames lossless and re-muxing the combined audio track into [outputFile].
     */
    suspend fun mixBgmIntoRenderedMp4(
        context: Context,
        renderedVideoFile: File,
        subtitleCues: List<SrtCue>,
        timelineDurationMs: Long,
        bgmConfig: BgmMixerConfig,
        outputFile: File,
        originalAudioEnvelope: OriginalAudioEnvelopeConfig = OriginalAudioEnvelopeConfig(
            duckOriginalAudio = false,
            backgroundBoostEnabled = false,
        ),
        voiceOverWavFile: File? = null,
        climaxRiserIntroMs: Long = 0L,
        voiceOverIncludesClimaxIntro: Boolean = false,
    ): Boolean = withContext(Dispatchers.IO) {
        val needsBgm = bgmConfig.enabled
        val needsOrigEnvelope = originalAudioEnvelope.needsAudioProcessing()
        val hasVoiceFile = voiceOverWavFile != null && voiceOverWavFile.exists() && voiceOverWavFile.length() > 44L
        val hasClimaxRiser = climaxRiserIntroMs > 0L
        if (!needsBgm && !needsOrigEnvelope && !hasVoiceFile && !hasClimaxRiser) return@withContext false

        val targetRate = PcmWavUtils.TARGET_SAMPLE_RATE
        val bgmPcm = if (needsBgm) loadBgmMonoPcm(context, bgmConfig, targetRate) else null

        val voiceOverPcm = if (hasVoiceFile && voiceOverWavFile != null) {
            runCatching {
                val parsed = PcmWavUtils.readWavPcmFromFile(voiceOverWavFile)
                val rawMono = if (parsed.sampleRate != targetRate) {
                    PcmWavUtils.resampleAndTimeScaleMono(
                        samples = parsed.samplesMono,
                        srcRate = parsed.sampleRate,
                        dstRate = targetRate,
                        speedFactor = 1.0f,
                    )
                } else {
                    parsed.samplesMono
                }
                val effectivePadMs = resolveEffectiveVoiceIntroPadMs(
                    rawMonoPcm = rawMono,
                    sampleRate = targetRate,
                    climaxRiserIntroMs = climaxRiserIntroMs,
                    voiceOverIncludesClimaxIntro = voiceOverIncludesClimaxIntro,
                )
                if (effectivePadMs > 0L) {
                    val introPadSamples = AvSyncClock.msToSampleIndex(effectivePadMs, targetRate)
                    ShortArray(introPadSamples + rawMono.size).also { padded ->
                        System.arraycopy(rawMono, 0, padded, introPadSamples, rawMono.size)
                    }
                } else {
                    rawMono
                }
            }.getOrNull()
        } else {
            null
        }

        val originalPcm = extractAndDecodeAudioToMono(
            context = context,
            sourceUri = Uri.fromFile(renderedVideoFile),
            targetSampleRate = targetRate,
            vocalRemoverEnabled = originalAudioEnvelope.vocalRemoverEnabled,
            vocalRemoverStrength = originalAudioEnvelope.vocalRemoverStrength,
        )

        val hasOriginalAudio = originalPcm != null && originalPcm.isNotEmpty()
        val hasBgmAudio = bgmPcm != null && bgmPcm.isNotEmpty()
        val hasVoiceAudio = voiceOverPcm != null && voiceOverPcm.isNotEmpty()
        if (!hasOriginalAudio && !hasBgmAudio && !hasVoiceAudio && !hasClimaxRiser) return@withContext false

        val fallbackOriginalSamples = AvSyncClock.msToSampleIndex(
            timelineDurationMs.coerceAtLeast(1_000L),
            targetRate,
        ).coerceAtLeast(1)
        val normalizedOrig = originalPcm ?: ShortArray(fallbackOriginalSamples)

        val cueWindows = subtitleCues.map { it.startMs..it.endMs }
        val activeSpeechWindows = if (cueWindows.isNotEmpty()) {
            cueWindows
        } else if (hasOriginalAudio) {
            BgmMixerEngine.detectSpeechEnvelopeWindows(normalizedOrig, targetRate)
        } else {
            emptyList()
        }

        val baseMixed = BgmMixerEngine.mixAudioTracksWithBgm(
            primaryAudioPcm = normalizedOrig,
            voiceOverPcm = voiceOverPcm,
            bgmMonoPcm = bgmPcm,
            sampleRate = targetRate,
            activeSpeechWindowsMs = activeSpeechWindows,
            bgmConfig = bgmConfig,
            primaryGain = if (originalAudioEnvelope.backgroundBoostEnabled) {
                originalAudioEnvelope.backgroundBoostGain
            } else {
                1.0f
            },
            duckPrimaryOnVoice = originalAudioEnvelope.duckOriginalAudio || hasVoiceAudio,
            primaryDuckedGain = originalAudioEnvelope.duckedOriginalGain,
            originalEnvelopeConfig = originalAudioEnvelope,
        )
        val mixedPcm = if (hasClimaxRiser) {
            ViralClimaxIntroEngine.overlayWhooshRiserAtStart(
                trackPcm = baseMixed,
                sampleRate = targetRate,
                introDurationMs = climaxRiserIntroMs,
            )
        } else {
            baseMixed
        }

        val renderedVideoDurationMs = runCatching {
            val retriever = android.media.MediaMetadataRetriever()
            try {
                retriever.setDataSource(renderedVideoFile.absolutePath)
                retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()
                    ?.takeIf { it > 0L }
            } finally {
                runCatching { retriever.release() }
            }
        }.getOrNull() ?: timelineDurationMs

        val syncedPcm = if (renderedVideoDurationMs > 0L) {
            normalizePcmLengthToDurationMs(
                pcm = mixedPcm,
                sampleRate = targetRate,
                targetDurationMs = renderedVideoDurationMs,
            )
        } else {
            mixedPcm
        }

        muxLosslessVideoWithMixedPcm(
            sourceVideoFile = renderedVideoFile,
            mixedMonoPcm = syncedPcm,
            sampleRate = targetRate,
            outputFile = outputFile,
        )
        true
    }

    /**
     * Trims excess tail samples or pads trailing silence so mixed PCM audio matches
     * the target video duration exactly, preventing container/track duration drift.
     */
    fun normalizePcmLengthToDurationMs(
        pcm: ShortArray,
        sampleRate: Int,
        targetDurationMs: Long,
    ): ShortArray {
        if (sampleRate <= 0 || targetDurationMs <= 0L) return pcm
        val targetSamples = AvSyncClock.msToSampleIndex(targetDurationMs, sampleRate).coerceAtLeast(1)
        if (pcm.size == targetSamples) return pcm
        val normalized = ShortArray(targetSamples)
        System.arraycopy(pcm, 0, normalized, 0, minOf(pcm.size, targetSamples))
        return normalized
    }

    fun extractAndDecodeAudioToMono(
        context: Context,
        sourceUri: Uri,
        targetSampleRate: Int,
        maxDurationMs: Long = Long.MAX_VALUE,
        vocalRemoverEnabled: Boolean = false,
        vocalRemoverStrength: Float = 0.85f,
    ): ShortArray? {
        val extractor = MediaExtractor()
        return try {
            val filePath = sourceUri.path
            if (sourceUri.scheme == "file" && !filePath.isNullOrBlank()) {
                extractor.setDataSource(filePath)
            } else {
                extractor.setDataSource(context, sourceUri, null)
            }
            val audioTrackIndex = (0 until extractor.trackCount).firstOrNull { idx ->
                extractor.getTrackFormat(idx).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: return null

            extractor.selectTrack(audioTrackIndex)
            val format = extractor.getTrackFormat(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            val inputSampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else {
                targetSampleRate
            }
            var decodedChannels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            } else {
                1
            }
            var pcmEncoding = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && format.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                format.getInteger(MediaFormat.KEY_PCM_ENCODING)
            } else {
                AudioFormat.ENCODING_PCM_16BIT
            }

            val pcmOut = ByteArrayOutputStream()
            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var outputSampleRate = inputSampleRate
            var loopCount = 0
            val maxLoops = 25_000
            var codec: MediaCodec? = null

            fun maxRawBytesForDuration(): Int {
                if (maxDurationMs == Long.MAX_VALUE || maxDurationMs <= 0L) return Int.MAX_VALUE
                val bytesPerSample = if (pcmEncoding == AudioFormat.ENCODING_PCM_FLOAT) 4L else 2L
                val needed = ((maxDurationMs / 1000.0) * outputSampleRate.coerceAtLeast(8_000) * decodedChannels * bytesPerSample).toLong()
                return needed.coerceIn(4_096L, 24L * 1024L * 1024L).toInt()
            }

            try {
                val decoder = MediaCodec.createDecoderByType(mime)
                codec = decoder
                decoder.configure(format, null, null, 0)
                decoder.start()

                while (!outputDone && loopCount++ < maxLoops) {
                    if (!inputDone) {
                        val inIdx = decoder.dequeueInputBuffer(2_000L)
                        if (inIdx >= 0) {
                            val inBuf = decoder.getInputBuffer(inIdx) ?: continue
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0 || pcmOut.size() >= maxRawBytesForDuration()) {
                                decoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                decoder.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }

                    var outIdx = decoder.dequeueOutputBuffer(bufferInfo, 2_000L)
                    while (outIdx >= 0 || outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                            val newFmt = decoder.outputFormat
                            if (newFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                                outputSampleRate = newFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            }
                            if (newFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                                decodedChannels = newFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && newFmt.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                                pcmEncoding = newFmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                            }
                        } else if (outIdx >= 0) {
                            val outBuf = decoder.getOutputBuffer(outIdx)
                            if (outBuf != null && bufferInfo.size > 0) {
                                val cap = maxRawBytesForDuration()
                                val remaining = (cap - pcmOut.size()).coerceAtLeast(0)
                                val toRead = minOf(bufferInfo.size, remaining)
                                if (toRead > 0) {
                                    val chunk = ByteArray(toRead)
                                    outBuf.position(bufferInfo.offset)
                                    outBuf.get(chunk)
                                    pcmOut.write(chunk)
                                }
                            }
                            decoder.releaseOutputBuffer(outIdx, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0 ||
                                pcmOut.size() >= maxRawBytesForDuration()
                            ) {
                                outputDone = true
                                break
                            }
                        }
                        outIdx = decoder.dequeueOutputBuffer(bufferInfo, 0L)
                    }
                }
            } finally {
                runCatching { codec?.stop() }
                runCatching { codec?.release() }
            }

            val bytes = pcmOut.toByteArray()
            val mono = AudioStemSeparatorEngine.decodePcmBytesToMonoOrSfxStem(
                pcmBytes = bytes,
                channels = decodedChannels,
                isFloatPcm = pcmEncoding == AudioFormat.ENCODING_PCM_FLOAT,
                sampleRate = outputSampleRate,
                vocalRemoverEnabled = vocalRemoverEnabled,
                vocalRemoverStrength = vocalRemoverStrength,
            ) ?: return null

            if (outputSampleRate != targetSampleRate) {
                PcmWavUtils.resampleAndTimeScaleMono(mono, outputSampleRate, targetSampleRate, 1.0f)
            } else {
                mono
            }
        } catch (t: Throwable) {
            Log.w(CODEC_TAG, "Failed to decode audio track", t)
            null
        } finally {
            runCatching { extractor.release() }
        }
    }

    fun encodePcmToAac(
        encoder: MediaCodec,
        monoSamples: ShortArray,
        sampleRate: Int,
        onEncodedPacket: (MediaFormat, ByteArray, MediaCodec.BufferInfo) -> Unit,
    ) {
        var sampleCursor = 0
        var samplesFed = 0L
        var inputDone = false
        var outputDone = false
        val outInfo = MediaCodec.BufferInfo()
        var scratchChunk = ByteArray(0)

        while (!outputDone) {
            if (!inputDone) {
                val inIdx = encoder.dequeueInputBuffer(2_000L)
                if (inIdx >= 0) {
                    val inBuf = encoder.getInputBuffer(inIdx) ?: continue
                    inBuf.clear()
                    if (sampleCursor >= monoSamples.size) {
                        val ptsUs = AvSyncClock.sampleIndexToPtsUs(samplesFed, sampleRate)
                        encoder.queueInputBuffer(inIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        inputDone = true
                    } else {
                        val maxSamples = (inBuf.remaining() / 2).coerceAtLeast(1)
                        val count = minOf(maxSamples, monoSamples.size - sampleCursor)
                        val byteLen = count * 2
                        if (scratchChunk.size < byteLen) {
                            scratchChunk = ByteArray(byteLen)
                        }
                        for (i in 0 until count) {
                            val s = monoSamples[sampleCursor + i].toInt()
                            scratchChunk[i * 2] = (s and 0xFF).toByte()
                            scratchChunk[i * 2 + 1] = ((s ushr 8) and 0xFF).toByte()
                        }
                        inBuf.put(scratchChunk, 0, byteLen)
                        val ptsUs = AvSyncClock.sampleIndexToPtsUs(samplesFed, sampleRate)
                        encoder.queueInputBuffer(inIdx, 0, byteLen, ptsUs, 0)
                        sampleCursor += count
                        samplesFed += count
                    }
                }
            }

            var outIdx = encoder.dequeueOutputBuffer(outInfo, 2_000L)
            while (outIdx >= 0) {
                val outBuf = encoder.getOutputBuffer(outIdx)
                if (outBuf != null && outInfo.size > 0) {
                    val packet = ByteArray(outInfo.size)
                    outBuf.position(outInfo.offset)
                    outBuf.get(packet)
                    val clonedInfo = MediaCodec.BufferInfo().apply {
                        set(0, outInfo.size, outInfo.presentationTimeUs, outInfo.flags)
                    }
                    onEncodedPacket(encoder.outputFormat, packet, clonedInfo)
                }
                encoder.releaseOutputBuffer(outIdx, false)
                if ((outInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                    outputDone = true
                    break
                }
                outIdx = encoder.dequeueOutputBuffer(outInfo, 0L)
            }
        }
    }

    private fun muxLosslessVideoWithMixedPcm(
        sourceVideoFile: File,
        mixedMonoPcm: ShortArray,
        sampleRate: Int,
        outputFile: File,
    ) {
        val extractor = MediaExtractor()
        extractor.setDataSource(sourceVideoFile.absolutePath)
        val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var muxerStarted = false

        try {
            val videoTrackIdx = (0 until extractor.trackCount).firstOrNull { idx ->
                extractor.getTrackFormat(idx).getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true
            } ?: error("Rendered video has no video track")

            val sourceVideoFormat = extractor.getTrackFormat(videoTrackIdx)
            if (sourceVideoFormat.containsKey(MediaFormat.KEY_ROTATION)) {
                muxer.setOrientationHint(sourceVideoFormat.getInteger(MediaFormat.KEY_ROTATION))
            }
            val muxVideoTrack = muxer.addTrack(sourceVideoFormat)

            val aacFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 1).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
            }
            val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            encoder.configure(aacFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()

            val encodedPackets = mutableListOf<Pair<ByteArray, MediaCodec.BufferInfo>>()
            var encoderOutputFormat: MediaFormat? = null
            try {
                encodePcmToAac(encoder, mixedMonoPcm, sampleRate) { fmt, bytes, info ->
                    if (encoderOutputFormat == null) encoderOutputFormat = fmt
                    encodedPackets += bytes to info
                }
            } finally {
                runCatching { encoder.stop() }
                runCatching { encoder.release() }
            }

            val muxAudioTrack = muxer.addTrack(encoderOutputFormat ?: aacFormat)
            muxer.start()
            muxerStarted = true

            extractor.selectTrack(videoTrackIdx)
            val maxSampleSize = if (sourceVideoFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                sourceVideoFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceAtLeast(256 * 1024)
            } else {
                1024 * 1024
            }
            val frameDurationUs = AvSyncClock.extractFrameDurationUs(sourceVideoFormat)
            val videoBuf = ByteBuffer.allocateDirect(maxSampleSize)
            val videoInfo = MediaCodec.BufferInfo()
            var firstVideoPtsUs = -1L
            var lastWrittenVideoPtsUs = -1L
            while (true) {
                videoBuf.clear()
                videoInfo.offset = 0
                videoInfo.size = extractor.readSampleData(videoBuf, 0)
                if (videoInfo.size < 0) break
                val rawPtsUs = extractor.sampleTime.coerceAtLeast(0L)
                if (firstVideoPtsUs < 0L) firstVideoPtsUs = rawPtsUs
                val rebasedPts = AvSyncClock.rebasePtsToZero(rawPtsUs, firstVideoPtsUs)
                val safePts = AvSyncClock.computeMonotonicPts(rebasedPts, lastWrittenVideoPtsUs, frameDurationUs)
                videoInfo.presentationTimeUs = safePts
                videoInfo.flags = mapFlags(extractor.sampleFlags)
                videoBuf.limit(videoInfo.size)
                muxer.writeSampleData(muxVideoTrack, videoBuf, videoInfo)
                lastWrittenVideoPtsUs = safePts
                extractor.advance()
            }

            var firstAudioPtsUs = -1L
            var lastWrittenAudioPtsUs = -1L
            encodedPackets.forEach { (bytes, info) ->
                if ((info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && info.size > 0) {
                    val rawPts = info.presentationTimeUs.coerceAtLeast(0L)
                    if (firstAudioPtsUs < 0L) firstAudioPtsUs = rawPts
                    val alignedPts = AvSyncClock.rebasePtsToZero(rawPts, firstAudioPtsUs)
                    val safeAudioPts = if (lastWrittenAudioPtsUs < 0L || alignedPts > lastWrittenAudioPtsUs) {
                        alignedPts
                    } else {
                        lastWrittenAudioPtsUs + 1L
                    }
                    info.presentationTimeUs = safeAudioPts
                    lastWrittenAudioPtsUs = safeAudioPts
                    muxer.writeSampleData(muxAudioTrack, ByteBuffer.wrap(bytes), info)
                }
            }
        } finally {
            if (muxerStarted) {
                runCatching { muxer.stop() }
            }
            runCatching { muxer.release() }
            runCatching { extractor.release() }
        }
    }

    private fun mapFlags(sampleFlags: Int): Int {
        var flags = 0
        if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
            flags = flags or MediaCodec.BUFFER_FLAG_KEY_FRAME
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            (sampleFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME) != 0
        ) {
            flags = flags or MediaCodec.BUFFER_FLAG_PARTIAL_FRAME
        }
        return flags
    }

    /**
     * Returns the leading intro silence pad (in ms) to apply to a voice-over track so
     * AI Hook intros never double-shift audio that already starts after the intro offset.
     */
    internal fun resolveEffectiveVoiceIntroPadMs(
        rawMonoPcm: ShortArray,
        sampleRate: Int,
        climaxRiserIntroMs: Long,
        voiceOverIncludesClimaxIntro: Boolean,
        silenceAmplitudeThreshold: Int = 120,
    ): Long {
        if (climaxRiserIntroMs <= 0L || voiceOverIncludesClimaxIntro || sampleRate <= 0) {
            return 0L
        }
        val minLeadingSilenceMs = (climaxRiserIntroMs * 0.85).toLong().coerceAtLeast(1L)
        val requiredSamples = AvSyncClock.msToSampleIndex(minLeadingSilenceMs, sampleRate)
            .coerceAtLeast(1)
        if (rawMonoPcm.size >= requiredSamples) {
            var allQuiet = true
            for (i in 0 until requiredSamples) {
                val amp = rawMonoPcm[i].toInt()
                if (amp > silenceAmplitudeThreshold || amp < -silenceAmplitudeThreshold) {
                    allQuiet = false
                    break
                }
            }
            if (allQuiet) return 0L
        }
        return climaxRiserIntroMs
    }
}
