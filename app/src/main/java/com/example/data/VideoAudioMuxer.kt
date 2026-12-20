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
import android.util.Log
import com.example.model.AudioVideoSyncConfig
import com.example.model.ClimaxIntroPlan
import com.example.model.DollarSafeConfig
import com.example.model.NeuralVoiceConfig
import com.example.model.RecapResult
import com.example.model.SrtCue
import com.example.model.SyncTimelineReport
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "VideoAudioMuxer"

data class PreparedVoiceTimeline(
    val wavFile: File?,
    val voiceTrackPcm: ShortArray,
    val sampleRate: Int,
    val report: SyncTimelineReport,
    val synthesizedCueCount: Int,
)

data class MuxOutputResult(
    val mp4File: File,
    val report: SyncTimelineReport,
    val hasSubtitleTrackInMp4: Boolean,
)

class VideoAudioMuxer @JvmOverloads constructor(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val appContext = context.applicationContext

    suspend fun prepareVoiceTimeline(
        result: RecapResult,
        config: AudioVideoSyncConfig,
        ttsSpeaker: TtsSpeaker,
        allowParallelSynthesis: Boolean = false,
        varietyCastEnabled: Boolean = false,
        baseVoiceConfig: NeuralVoiceConfig? = null,
        dollarSafeConfig: DollarSafeConfig = DollarSafeConfig(),
        onProgress: (String, Float) -> Unit,
    ): PreparedVoiceTimeline = withContext(ioDispatcher) {
        val workDir = File(appContext.cacheDir, "sync_audio").apply { mkdirs() }
        val targetRate = if (result.durationMs > 600_000L) 22_050 else PcmWavUtils.TARGET_SAMPLE_RATE
        val rawCuePcms = mutableMapOf<Int, PcmAudioData>()
        val measuredDurations = mutableMapOf<Int, Long>()
        val cues = result.srtCues

        val castByCueIndex: Map<Int, CastParagraphAssignment> = if (varietyCastEnabled && baseVoiceConfig != null && cues.isNotEmpty()) {
            val planned = VoiceCastPlanner.planParagraphCast(
                paragraphs = cues.map { it.text },
                baseConfig = baseVoiceConfig,
                baseProfile = config.voiceProfile,
                varietyCastEnabled = true,
            )
            cues.indices.associate { idx -> cues[idx].index to planned[idx] }
        } else {
            emptyMap()
        }
        val hybridSpeaker = ttsSpeaker as? NeuralHybridTtsSpeaker

        if (allowParallelSynthesis && cues.size > 1) {
            val ttsSemaphore = Semaphore(6)
            val mapMutex = Mutex()
            val doneCounter = AtomicInteger(0)
            onProgress("Synthesizing ${cues.size} cues (6x Parallel Voice)…", 0.04f)
            coroutineScope {
                cues.map { cue ->
                    async {
                        ttsSemaphore.withPermit {
                            val cueAssignment = castByCueIndex[cue.index]
                            val cueProfile = cueAssignment?.profile ?: config.voiceProfile
                            val tempWav = File(workDir, "cue_${cue.index}_${System.nanoTime()}.wav")
                            try {
                                val synthFile = if (hybridSpeaker != null && cueAssignment != null) {
                                    hybridSpeaker.synthesizeCueToWavWithConfig(
                                        text = cue.text,
                                        utteranceId = "synth_cue_${cue.index}_${System.nanoTime()}",
                                        outFile = tempWav,
                                        profile = cueProfile,
                                        configOverride = cueAssignment.config,
                                        devicePitchMultiplier = cueAssignment.devicePitchMultiplier,
                                        deviceRateMultiplier = cueAssignment.deviceRateMultiplier,
                                    )
                                } else {
                                    ttsSpeaker.synthesizeCueToWav(
                                        text = cue.text,
                                        utteranceId = "synth_cue_${cue.index}_${System.nanoTime()}",
                                        outFile = tempWav,
                                        profile = cueProfile,
                                    )
                                }
                                if (synthFile != null && synthFile.exists()) {
                                    runCatching { PcmWavUtils.parseWavPcm(synthFile.readBytes()) }.getOrNull()?.let { pcm ->
                                        mapMutex.withLock {
                                            rawCuePcms[cue.index] = pcm
                                            measuredDurations[cue.index] = pcm.durationMs
                                        }
                                    }
                                }
                            } finally {
                                runCatching { tempWav.delete() }
                            }
                            val done = doneCounter.incrementAndGet()
                            val fraction = (done.toFloat() / max(1, cues.size)) * 0.45f
                            val voiceLabel = cueAssignment?.config?.activeVoiceLabel(cueProfile) ?: cueProfile.shortBurmeseName
                            onProgress("Synthesizing $voiceLabel cue $done/${cues.size} (6x Turbo)", fraction)
                        }
                    }
                }.awaitAll()
            }
        } else {
            cues.forEachIndexed { idx, cue ->
                val cueAssignment = castByCueIndex[cue.index]
                val cueProfile = cueAssignment?.profile ?: config.voiceProfile
                val voiceLabel = cueAssignment?.config?.activeVoiceLabel(cueProfile) ?: cueProfile.shortBurmeseName
                val fraction = (idx.toFloat() / max(1, cues.size)) * 0.45f
                onProgress("Synthesizing $voiceLabel cue ${idx + 1}/${cues.size}", fraction)
                val tempWav = File(workDir, "cue_${cue.index}.wav")
                try {
                    val synthFile = if (hybridSpeaker != null && cueAssignment != null) {
                        hybridSpeaker.synthesizeCueToWavWithConfig(
                            text = cue.text,
                            utteranceId = "synth_cue_${cue.index}_${System.nanoTime()}",
                            outFile = tempWav,
                            profile = cueProfile,
                            configOverride = cueAssignment.config,
                            devicePitchMultiplier = cueAssignment.devicePitchMultiplier,
                            deviceRateMultiplier = cueAssignment.deviceRateMultiplier,
                        )
                    } else {
                        ttsSpeaker.synthesizeCueToWav(
                            text = cue.text,
                            utteranceId = "synth_cue_${cue.index}_${System.nanoTime()}",
                            outFile = tempWav,
                            profile = cueProfile,
                        )
                    }
                    if (synthFile != null && synthFile.exists()) {
                        runCatching { PcmWavUtils.parseWavPcm(synthFile.readBytes()) }.getOrNull()?.let { pcm ->
                            rawCuePcms[cue.index] = pcm
                            measuredDurations[cue.index] = pcm.durationMs
                        }
                    }
                } finally {
                    runCatching { tempWav.delete() }
                }
            }
        }

        val effectiveRawCues = if (dollarSafeConfig.enabled && dollarSafeConfig.censorSubtitles) {
            cues.map { cue -> cue.copy(text = DollarSafeCensorEngine.maskSensitiveText(cue.text)) }
        } else {
            cues
        }

        val rawReport = SyncTimelinePlanner.planTimeline(
            cues = effectiveRawCues,
            measuredDurationsMs = measuredDurations,
            videoDurationMs = result.durationMs,
            config = config,
        )
        val report = if (dollarSafeConfig.enabled && dollarSafeConfig.censorSubtitles) {
            val safeCues = rawReport.syncedCues.map {
                it.copy(text = DollarSafeCensorEngine.maskSensitiveText(it.text))
            }
            rawReport.copy(
                syncedCues = safeCues,
                syncedSrtContent = SrtFormatter.renderSrt(safeCues),
            )
        } else {
            rawReport
        }

        onProgress("Aligning voice segments to .srt timeline", 0.52f)

        val cueByIndex = cues.associateBy { it.index }
        val scaledBuffers = report.segments.mapNotNull { plan ->
            val raw = rawCuePcms[plan.cueIndex] ?: return@mapNotNull null
            val cueText = cueByIndex[plan.cueIndex]?.text.orEmpty()
            val cleanedSamples = if (dollarSafeConfig.enabled && dollarSafeConfig.censorAudioBeep && cueText.isNotBlank()) {
                val normRanges = DollarSafeCensorEngine.findNormalizedMatchRanges(cueText)
                if (normRanges.isNotEmpty()) {
                    val cueDurMs = raw.durationMs.coerceAtLeast(350L)
                    val msRanges = normRanges.map { (startFrac, endFrac) ->
                        val sMs = (startFrac * cueDurMs).toLong().coerceIn(0L, (cueDurMs - 280L).coerceAtLeast(0L))
                        val eMs = maxOf(sMs + 340L, (endFrac * cueDurMs).toLong()).coerceAtMost(cueDurMs)
                        sMs to eMs
                    }
                    DollarSafeCensorEngine.overlayBeepAtRangesMono(
                        samplesMono = raw.samplesMono,
                        sampleRate = raw.sampleRate,
                        rangesMs = msRanges,
                    )
                } else {
                    raw.samplesMono
                }
            } else {
                raw.samplesMono
            }
            val resampled = PcmWavUtils.resampleAndTimeScaleMono(
                samples = cleanedSamples,
                srcRate = raw.sampleRate,
                dstRate = targetRate,
                speedFactor = plan.appliedPlaybackRate,
            )
            plan to resampled
        }
        rawCuePcms.clear()

        val voiceTrackPcm = PcmWavUtils.buildSyncedVoiceTrack(
            totalDurationMs = report.totalTimelineMs,
            sampleRate = targetRate,
            segmentBuffers = scaledBuffers,
        )

        val previewWav = if (scaledBuffers.isNotEmpty()) {
            File(workDir, "synced_voice_${System.currentTimeMillis()}.wav").also { out ->
                PcmWavUtils.writeWavFile(out, voiceTrackPcm, targetRate)
            }
        } else {
            null
        }

        PreparedVoiceTimeline(
            wavFile = previewWav,
            voiceTrackPcm = voiceTrackPcm,
            sampleRate = targetRate,
            report = report,
            synthesizedCueCount = scaledBuffers.size,
        )
    }

    suspend fun muxSyncedVideo(
        sourceVideoUri: Uri,
        result: RecapResult,
        config: AudioVideoSyncConfig,
        ttsSpeaker: TtsSpeaker,
        allowParallelSynthesis: Boolean = false,
        varietyCastEnabled: Boolean = false,
        baseVoiceConfig: NeuralVoiceConfig? = null,
        climaxIntroPlan: ClimaxIntroPlan? = null,
        includeImpactSfx: Boolean = true,
        dollarSafeConfig: DollarSafeConfig = DollarSafeConfig(),
        onProgress: (String, Float) -> Unit,
    ): MuxOutputResult = withContext(ioDispatcher) {
        val effectiveResult = if (climaxIntroPlan != null) {
            val rebasedCues = ViralClimaxIntroEngine.buildRebasedCuesWithClimaxIntro(
                mainCues = result.srtCues,
                introPlan = climaxIntroPlan,
            )
            result.copy(
                srtCues = rebasedCues,
                srtContent = SrtFormatter.renderSrt(rebasedCues),
                durationMs = result.durationMs + climaxIntroPlan.durationMs,
            )
        } else {
            result
        }

        val prepared = prepareVoiceTimeline(
            result = effectiveResult,
            config = config,
            ttsSpeaker = ttsSpeaker,
            allowParallelSynthesis = allowParallelSynthesis,
            varietyCastEnabled = varietyCastEnabled,
            baseVoiceConfig = baseVoiceConfig,
            dollarSafeConfig = dollarSafeConfig,
            onProgress = onProgress,
        )

        muxVideoWithPreparedTimeline(
            sourceVideoUri = sourceVideoUri,
            prepared = prepared,
            config = config,
            climaxIntroPlan = climaxIntroPlan,
            includeImpactSfx = includeImpactSfx,
            onProgress = onProgress,
        )
    }

    suspend fun muxVideoWithExternalVoiceWav(
        sourceVideoUri: Uri,
        voiceWavFile: File,
        cues: List<SrtCue>,
        videoDurationMs: Long,
        config: AudioVideoSyncConfig,
        onProgress: (String, Float) -> Unit,
    ): MuxOutputResult = withContext(ioDispatcher) {
        require(voiceWavFile.exists() && voiceWavFile.length() > 44L) { "Dubbed WAV track is missing" }
        onProgress("Preparing dubbed audio track…", 0.25f)
        val parsed = PcmWavUtils.parseWavPcm(voiceWavFile.readBytes())
        val targetRate = if (videoDurationMs > 600_000L) 22_050 else PcmWavUtils.TARGET_SAMPLE_RATE
        val mono = if (parsed.sampleRate != targetRate) {
            PcmWavUtils.resampleAndTimeScaleMono(
                samples = parsed.samplesMono,
                srcRate = parsed.sampleRate,
                dstRate = targetRate,
                speedFactor = 1.0f,
            )
        } else {
            parsed.samplesMono
        }
        val report = SyncTimelinePlanner.planTimeline(
            cues = cues,
            measuredDurationsMs = emptyMap(),
            videoDurationMs = maxOf(videoDurationMs, parsed.durationMs),
            config = config,
        )
        val prepared = PreparedVoiceTimeline(
            wavFile = voiceWavFile,
            voiceTrackPcm = mono,
            sampleRate = targetRate,
            report = report,
            synthesizedCueCount = cues.size,
        )
        muxVideoWithPreparedTimeline(
            sourceVideoUri = sourceVideoUri,
            prepared = prepared,
            config = config,
            climaxIntroPlan = null,
            includeImpactSfx = false,
            onProgress = onProgress,
        )
    }

    /**
     * Reuses an already-synthesized [PreparedVoiceTimeline] directly for MP4 muxing so the pipeline
     * never pays for duplicate TTS synthesis passes.
     */
    suspend fun muxVideoWithPreparedTimeline(
        sourceVideoUri: Uri,
        prepared: PreparedVoiceTimeline,
        config: AudioVideoSyncConfig,
        climaxIntroPlan: ClimaxIntroPlan? = null,
        includeImpactSfx: Boolean = true,
        onProgress: (String, Float) -> Unit,
    ): MuxOutputResult = withContext(ioDispatcher) {
        val decodedMainAudio = if (!config.duckOriginalAudio && config.originalAudioGain <= 0.01f) {
            null
        } else {
            onProgress(
                if (config.vocalRemoverEnabled) "Removing movie vocals & isolating SFX stem" else "Decoding original video audio track",
                0.58f,
            )
            extractAndDecodeAudioToMono(
                videoUri = sourceVideoUri,
                targetSampleRate = prepared.sampleRate,
                vocalRemoverEnabled = config.vocalRemoverEnabled,
                vocalRemoverStrength = config.vocalRemoverStrength,
            )
        }
        val originalDecoded = if (climaxIntroPlan != null && decodedMainAudio != null) {
            val introPad = ((climaxIntroPlan.durationMs / 1000.0) * prepared.sampleRate).toInt().coerceAtLeast(0)
            ShortArray(introPad + decodedMainAudio.size).also { shifted ->
                val startSample = ((climaxIntroPlan.sourceStartMs / 1000.0) * prepared.sampleRate).toInt()
                    .coerceIn(0, decodedMainAudio.size)
                val copyIntro = minOf(introPad, decodedMainAudio.size - startSample)
                if (copyIntro > 0) {
                    System.arraycopy(decodedMainAudio, startSample, shifted, 0, copyIntro)
                }
                System.arraycopy(decodedMainAudio, 0, shifted, introPad, decodedMainAudio.size)
            }
        } else {
            decodedMainAudio
        }

        val bgmPcm = if (config.bgmConfig.enabled) {
            onProgress("Loading background music & preparing Auto-Ducking", 0.66f)
            AndroidAudioCodecHelper.loadBgmMonoPcm(
                context = appContext,
                config = config.bgmConfig,
                targetSampleRate = prepared.sampleRate,
            )
        } else {
            null
        }

        onProgress("Mixing synced voice-over, BGM & auto-ducking", 0.74f)
        val activeWindows = prepared.report.segments.map { it.syncedStartMs..it.syncedEndMs }
        val baseMixed = if (config.bgmConfig.enabled && bgmPcm != null && bgmPcm.isNotEmpty()) {
            BgmMixerEngine.mixAudioTracksWithBgm(
                primaryAudioPcm = originalDecoded,
                voiceOverPcm = prepared.voiceTrackPcm,
                bgmMonoPcm = bgmPcm,
                sampleRate = prepared.sampleRate,
                activeSpeechWindowsMs = activeWindows,
                bgmConfig = config.bgmConfig,
                primaryGain = config.originalAudioGain,
                duckPrimaryOnVoice = config.duckOriginalAudio,
                primaryDuckedGain = config.duckedOriginalGain,
                voiceGain = config.voiceOverGain,
                originalEnvelopeConfig = config.toOriginalAudioEnvelopeConfig(),
            )
        } else {
            PcmWavUtils.mixWithDucking(
                originalMonoPcm = originalDecoded,
                voiceOverMonoPcm = prepared.voiceTrackPcm,
                sampleRate = prepared.sampleRate,
                activeWindowsMs = activeWindows,
                config = config,
            )
        }

        val mixedPcm = if (climaxIntroPlan != null && includeImpactSfx) {
            ViralClimaxIntroEngine.overlayWhooshRiserAtStart(
                trackPcm = baseMixed,
                sampleRate = prepared.sampleRate,
                introDurationMs = climaxIntroPlan.durationMs,
            )
        } else {
            baseMixed
        }

        onProgress("Encoding synced AAC audio & muxing MP4", 0.85f)
        val outDir = File(appContext.cacheDir, "synced_exports").apply { mkdirs() }
        val outFile = File(outDir, "mini_recap_synced_${System.currentTimeMillis()}.mp4")
        if (outFile.exists()) outFile.delete()

        val hasSubsInMp4 = muxVideoWithMixedAudio(
            sourceVideoUri = sourceVideoUri,
            mixedMonoPcm = mixedPcm,
            sampleRate = prepared.sampleRate,
            report = prepared.report,
            includeSubtitleTrack = config.includeSubtitleTrack,
            outputFile = outFile,
            climaxIntroPlan = climaxIntroPlan,
        )

        onProgress("Mux complete", 1.0f)
        MuxOutputResult(
            mp4File = outFile,
            report = prepared.report,
            hasSubtitleTrackInMp4 = hasSubsInMp4,
        )
    }

    private fun extractAndDecodeAudioToMono(
        videoUri: Uri,
        targetSampleRate: Int,
        vocalRemoverEnabled: Boolean = false,
        vocalRemoverStrength: Float = 0.85f,
    ): ShortArray? {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(appContext, videoUri, null)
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

            val codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val pcmOut = ByteArrayOutputStream()
            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var outputSampleRate = inputSampleRate

            try {
                while (!outputDone) {
                    if (!inputDone) {
                        val inIdx = codec.dequeueInputBuffer(2_000L)
                        if (inIdx >= 0) {
                            val inBuf = codec.getInputBuffer(inIdx) ?: continue
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }

                    var outIdx = codec.dequeueOutputBuffer(bufferInfo, 2_000L)
                    while (outIdx >= 0 || outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                            val newFmt = codec.outputFormat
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
                            val outBuf = codec.getOutputBuffer(outIdx)
                            if (outBuf != null && bufferInfo.size > 0) {
                                val chunk = ByteArray(bufferInfo.size)
                                outBuf.position(bufferInfo.offset)
                                outBuf.get(chunk)
                                pcmOut.write(chunk)
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                outputDone = true
                                break
                            }
                        }
                        outIdx = codec.dequeueOutputBuffer(bufferInfo, 0L)
                    }
                }
            } finally {
                runCatching { codec.stop() }
                runCatching { codec.release() }
            }

            val bytes = pcmOut.toByteArray()
            if (bytes.isEmpty()) return null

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
        } catch (e: Exception) {
            Log.w(TAG, "Original audio extraction skipped", e)
            null
        } finally {
            runCatching { extractor.release() }
        }
    }

    private fun muxVideoWithMixedAudio(
        sourceVideoUri: Uri,
        mixedMonoPcm: ShortArray,
        sampleRate: Int,
        report: SyncTimelineReport,
        includeSubtitleTrack: Boolean,
        outputFile: File,
        climaxIntroPlan: ClimaxIntroPlan? = null,
    ): Boolean {
        val extractor = MediaExtractor()
        extractor.setDataSource(appContext, sourceVideoUri, null)

        val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var muxerStarted = false
        var hasSubtitleTrackInMp4 = false

        try {
            val videoTrackIdx = (0 until extractor.trackCount).firstOrNull { idx ->
                extractor.getTrackFormat(idx).getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true
            } ?: error("Selected file has no video track")

            val sourceVideoFormat = extractor.getTrackFormat(videoTrackIdx)
            if (sourceVideoFormat.containsKey(MediaFormat.KEY_ROTATION)) {
                muxer.setOrientationHint(sourceVideoFormat.getInteger(MediaFormat.KEY_ROTATION))
            }
            val muxVideoTrack = muxer.addTrack(sourceVideoFormat)

            // Configure AAC audio output track
            val aacFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 1).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
            }

            val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            encoder.configure(aacFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()

            // First encode all AAC frames into memory packets so we cleanly acquire encoder outputFormat before muxer.start()
            val encodedAudioPackets = mutableListOf<Pair<ByteArray, MediaCodec.BufferInfo>>()
            var encoderOutputFormat: MediaFormat? = null
            try {
                encodePcmToAac(encoder, mixedMonoPcm, sampleRate) { fmt, bytes, info ->
                    if (encoderOutputFormat == null) encoderOutputFormat = fmt
                    encodedAudioPackets += bytes to info
                }
            } finally {
                runCatching { encoder.stop() }
                runCatching { encoder.release() }
            }

            val finalAudioFormat = encoderOutputFormat ?: aacFormat
            val muxAudioTrack = muxer.addTrack(finalAudioFormat)

            // Try adding SubRip text track if requested; gracefully fall back if OEM muxer rejects text track
            val muxTextTrack = if (includeSubtitleTrack && report.syncedCues.isNotEmpty()) {
                runCatching {
                    val subMime = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        MediaFormat.MIMETYPE_TEXT_SUBRIP
                    } else {
                        "application/x-subrip"
                    }
                    val subFormat = MediaFormat.createSubtitleFormat(subMime, "my")
                    val trackId = muxer.addTrack(subFormat)
                    hasSubtitleTrackInMp4 = true
                    trackId
                }.getOrNull()
            } else {
                null
            }

            muxer.start()
            muxerStarted = true

            // 1. Copy optional 3s Climax Intro video samples + main original video samples losslessly
            extractor.selectTrack(videoTrackIdx)
            val maxSampleSize = if (sourceVideoFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                sourceVideoFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceAtLeast(256 * 1024)
            } else {
                1024 * 1024
            }
            val frameDurationUs = AvSyncClock.extractFrameDurationUs(sourceVideoFormat)
            val videoBuf = ByteBuffer.allocateDirect(maxSampleSize)
            val videoInfo = MediaCodec.BufferInfo()
            var mainOffsetUs = 0L
            var lastWrittenPtsUs = -1L

            if (climaxIntroPlan != null) {
                val introStartUs = climaxIntroPlan.sourceStartMs.coerceAtLeast(0L) * 1_000L
                val introEndUs = introStartUs + climaxIntroPlan.durationMs * 1_000L
                extractor.seekTo(introStartUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                val firstIntroSampleUs = extractor.sampleTime.coerceAtLeast(0L)
                val maxIntroTargetUs = firstIntroSampleUs + (climaxIntroPlan.durationMs * 1_000L)
                while (true) {
                    videoBuf.clear()
                    val sz = extractor.readSampleData(videoBuf, 0)
                    if (sz < 0) break
                    val rawPtsUs = extractor.sampleTime
                    if (rawPtsUs > maxIntroTargetUs && lastWrittenPtsUs >= 0L) break
                    val rebasedPtsUs = AvSyncClock.rebasePtsToZero(rawPtsUs, firstIntroSampleUs)
                    val safePts = AvSyncClock.computeMonotonicPts(rebasedPtsUs, lastWrittenPtsUs, frameDurationUs)
                    videoInfo.offset = 0
                    videoInfo.size = sz
                    videoInfo.presentationTimeUs = safePts
                    videoInfo.flags = mapExtractorFlagsToCodecFlags(extractor.sampleFlags)
                    videoBuf.limit(sz)
                    muxer.writeSampleData(muxVideoTrack, videoBuf, videoInfo)
                    lastWrittenPtsUs = safePts
                    if (!extractor.advance()) break
                    if (rawPtsUs >= introEndUs && lastWrittenPtsUs >= 1_000_000L) break
                }
                mainOffsetUs = max(climaxIntroPlan.durationMs * 1_000L, lastWrittenPtsUs + frameDurationUs)
                extractor.seekTo(0L, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            }

            var firstMainVideoPtsUs = -1L
            while (true) {
                videoBuf.clear()
                videoInfo.offset = 0
                videoInfo.size = extractor.readSampleData(videoBuf, 0)
                if (videoInfo.size < 0) break
                val rawPtsUs = extractor.sampleTime.coerceAtLeast(0L)
                if (firstMainVideoPtsUs < 0L) firstMainVideoPtsUs = rawPtsUs
                val shiftedPts = AvSyncClock.rebasePtsToZero(rawPtsUs, firstMainVideoPtsUs) + mainOffsetUs
                val safePts = AvSyncClock.computeMonotonicPts(shiftedPts, lastWrittenPtsUs, frameDurationUs)
                videoInfo.presentationTimeUs = safePts
                videoInfo.flags = mapExtractorFlagsToCodecFlags(extractor.sampleFlags)
                videoBuf.limit(videoInfo.size)
                muxer.writeSampleData(muxVideoTrack, videoBuf, videoInfo)
                lastWrittenPtsUs = safePts
                extractor.advance()
            }

            // 2. Write mixed synced AAC audio samples rebased to exact 0µs (removes encoder priming delay)
            var firstAudioPtsUs = -1L
            var lastWrittenAudioPtsUs = -1L
            encodedAudioPackets.forEach { (bytes, info) ->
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

            // 3. Write synced SRT cues if MP4 track was accepted
            if (muxTextTrack != null) {
                report.syncedCues.forEach { cue ->
                    val payload = cue.text.toByteArray(Charsets.UTF_8)
                    val cueBuf = ByteBuffer.wrap(payload)
                    val cueInfo = MediaCodec.BufferInfo().apply {
                        offset = 0
                        size = payload.size
                        presentationTimeUs = cue.startMs * 1_000L
                        flags = MediaCodec.BUFFER_FLAG_KEY_FRAME
                    }
                    runCatching { muxer.writeSampleData(muxTextTrack, cueBuf, cueInfo) }
                }
            }

            return hasSubtitleTrackInMp4
        } finally {
            if (muxerStarted) {
                runCatching { muxer.stop() }
            }
            runCatching { muxer.release() }
            runCatching { extractor.release() }
        }
    }

    private fun encodePcmToAac(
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

    internal fun mapExtractorFlagsToCodecFlags(sampleFlags: Int): Int {
        var codecFlags = 0
        if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
            codecFlags = codecFlags or MediaCodec.BUFFER_FLAG_KEY_FRAME
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            (sampleFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME) != 0
        ) {
            codecFlags = codecFlags or MediaCodec.BUFFER_FLAG_PARTIAL_FRAME
        }
        return codecFlags
    }
}
