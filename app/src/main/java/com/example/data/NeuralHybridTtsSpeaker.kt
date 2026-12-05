package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import com.example.R
import com.example.model.BurmeseVoiceProfile
import com.example.model.NeuralVoiceConfig
import com.example.model.NeuralVoiceEngineType
import com.example.model.TtsPlaybackState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

private const val HYBRID_TTS_TAG = "NeuralHybridTts"

/**
 * Decorator around [TtsSpeaker] that upgrades live speech playback, WAV generation,
 * and Video-Audio Sync muxing to Neural AI Human Voices (Azure Burmese Neural, ElevenLabs + Cloned,
 * Fish Audio, OpenAI gpt-4o-mini-tts) while gracefully falling back to Android device TTS when offline.
 */
class NeuralHybridTtsSpeaker(
    context: Context,
    private val fallbackTts: TtsSpeaker,
    private val voiceStore: NeuralVoiceStore,
    private val neuralEngine: NeuralVoiceEngine = NeuralVoiceEngine(context = context.applicationContext),
) : TtsSpeaker {

    private val appContext = context.applicationContext
    private val cacheDir = File(appContext.cacheDir, "neural_voice_cache").apply { mkdirs() }
    private val playbackScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _cloudState = MutableStateFlow(TtsPlaybackState(isReady = true, hasBurmeseVoice = true))
    private var cloudJob: Job? = null
    private var activeMediaPlayer: MediaPlayer? = null

    override val state: StateFlow<TtsPlaybackState> = combine(
        fallbackTts.state,
        _cloudState,
        voiceStore.state,
    ) { deviceState, cloudState, voiceCfg ->
        val useCloud = shouldUseCloud(voiceCfg)
        when {
            cloudState.isSpeaking -> cloudState
            useCloud -> TtsPlaybackState(
                isReady = true,
                isUnavailable = false,
                isSpeaking = false,
                activeParagraphIndex = null,
                totalParagraphs = 0,
                hasBurmeseVoice = true,
                statusNotice = cloudState.statusNotice,
            )
            else -> deviceState
        }
    }.stateIn(
        scope = playbackScope,
        started = SharingStarted.Eagerly,
        initialValue = fallbackTts.state.value,
    )

    override fun speakParagraphs(paragraphs: List<String>, profile: BurmeseVoiceProfile) {
        speakParagraphsTuned(paragraphs, profile, speechRateMultiplier = 1.0f, pitchMultiplier = 1.0f)
    }

    private data class PlaybackSegment(
        val parentParagraphIndex: Int,
        val text: String,
        val config: NeuralVoiceConfig,
        val profile: BurmeseVoiceProfile,
        val voiceLabel: String,
        val devicePitchMultiplier: Float = 1.0f,
        val deviceRateMultiplier: Float = 1.0f,
    )

    private data class PreparedAudioSegment(
        val tempMp3: File,
        val tempWav: File,
        val playableFile: File?,
        val errorMessage: String?,
    )

    override fun speakParagraphsTuned(
        paragraphs: List<String>,
        profile: BurmeseVoiceProfile,
        speechRateMultiplier: Float,
        pitchMultiplier: Float,
    ) {
        val cleaned = paragraphs.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) return
        val baseConfig = voiceStore.state.value
        val singleCast = cleaned.mapIndexed { idx, para ->
            CastParagraphAssignment(
                paragraphIndex = idx,
                text = para,
                role = VoiceCastRole.NARRATOR_BASE,
                config = baseConfig,
                profile = profile,
            )
        }
        speakCastParagraphsTuned(
            assignments = singleCast,
            speechRateMultiplier = speechRateMultiplier,
            pitchMultiplier = pitchMultiplier,
        )
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun speakCastParagraphsTuned(
        assignments: List<CastParagraphAssignment>,
        speechRateMultiplier: Float = 1.0f,
        pitchMultiplier: Float = 1.0f,
    ) {
        val validAssignments = assignments.filter { it.text.isNotBlank() }
        if (validAssignments.isEmpty()) return

        val allNonCloud = validAssignments.all { !shouldUseCloud(it.config) }
        if (allNonCloud) {
            val first = validAssignments.first()
            val allSameVoice = validAssignments.all {
                it.profile == first.profile &&
                    it.devicePitchMultiplier == first.devicePitchMultiplier &&
                    it.deviceRateMultiplier == first.deviceRateMultiplier
            }
            if (allSameVoice) {
                stopCloudPlaybackOnly()
                fallbackTts.speakParagraphsTuned(
                    paragraphs = validAssignments.map { it.text },
                    profile = first.profile,
                    speechRateMultiplier = speechRateMultiplier * first.deviceRateMultiplier,
                    pitchMultiplier = pitchMultiplier * first.devicePitchMultiplier,
                )
                return
            }
        }

        val segments = mutableListOf<PlaybackSegment>()
        validAssignments.forEach { item ->
            val subChunks = EdgeFreeTtsClient.splitTextForFreeTts(item.text, maxChars = 360)
                .ifEmpty { listOf(item.text.trim()) }
            val label = item.config.activeVoiceLabel(item.profile)
            subChunks.forEach { sub ->
                segments += PlaybackSegment(
                    parentParagraphIndex = item.paragraphIndex,
                    text = sub,
                    config = item.config,
                    profile = item.profile,
                    voiceLabel = label,
                    devicePitchMultiplier = item.devicePitchMultiplier,
                    deviceRateMultiplier = item.deviceRateMultiplier,
                )
            }
        }
        if (segments.isEmpty()) return

        stop()
        val totalParagraphs = validAssignments.size
        cloudJob = playbackScope.launch {
            val activePrefetches = mutableListOf<Deferred<PreparedAudioSegment>>()
            try {
                fun launchPrepare(segIdx: Int): Deferred<PreparedAudioSegment> {
                    val seg = segments[segIdx]
                    return async(Dispatchers.IO) {
                        prepareSegmentWithRetryAndFallback(
                            segmentIndex = segIdx,
                            segment = seg,
                            speechRateMultiplier = speechRateMultiplier,
                            pitchMultiplier = pitchMultiplier,
                        )
                    }
                }

                var currentDeferred = launchPrepare(0)
                activePrefetches += currentDeferred
                var anySegmentFailed = false
                var lastErrorMsg: String? = null

                for (idx in segments.indices) {
                    val seg = segments[idx]
                    _cloudState.value = _cloudState.value.copy(
                        isSpeaking = true,
                        activeParagraphIndex = seg.parentParagraphIndex,
                        totalParagraphs = totalParagraphs,
                        hasBurmeseVoice = true,
                        statusNotice = "${seg.config.engine.displayName} • ${seg.voiceLabel} (${idx + 1}/${segments.size})",
                    )

                    val nextDeferred = if (idx + 1 < segments.size) {
                        launchPrepare(idx + 1).also { activePrefetches += it }
                    } else {
                        null
                    }

                    val prepared = currentDeferred.await()
                    val audioFile = prepared.playableFile
                    if (audioFile != null) {
                        val playedOk = try {
                            playWavFileSuspending(audioFile)
                        } finally {
                            runCatching { audioFile.delete() }
                            runCatching { prepared.tempMp3.delete() }
                            runCatching { prepared.tempWav.delete() }
                        }
                        if (!playedOk) {
                            anySegmentFailed = true
                            lastErrorMsg = appContext.getString(R.string.tts_playback_failed)
                            Log.w(HYBRID_TTS_TAG, "MediaPlayer skipped failed segment ${idx + 1}/${segments.size}")
                        }
                    } else {
                        runCatching { prepared.tempMp3.delete() }
                        runCatching { prepared.tempWav.delete() }
                        anySegmentFailed = true
                        lastErrorMsg = prepared.errorMessage ?: "Neural TTS segment error"
                        Log.w(HYBRID_TTS_TAG, "Segment ${idx + 1}/${segments.size} could not be synthesized: $lastErrorMsg")
                    }

                    if (nextDeferred != null) {
                        currentDeferred = nextDeferred
                    }
                }

                _cloudState.value = TtsPlaybackState(
                    isReady = true,
                    isSpeaking = false,
                    activeParagraphIndex = null,
                    statusNotice = if (anySegmentFailed) lastErrorMsg else null,
                )
            } finally {
                activePrefetches.forEach { deferred ->
                    if (deferred.isCompleted && !deferred.isCancelled) {
                        runCatching {
                            val res = deferred.getCompleted()
                            res.playableFile?.delete()
                            res.tempMp3.delete()
                            res.tempWav.delete()
                        }
                    } else {
                        deferred.cancel()
                    }
                }
            }
        }
    }

    private suspend fun prepareSegmentWithRetryAndFallback(
        segmentIndex: Int,
        segment: PlaybackSegment,
        speechRateMultiplier: Float,
        pitchMultiplier: Float,
    ): PreparedAudioSegment {
        val tempMp3 = File(cacheDir, "live_seg_${segmentIndex}_${System.nanoTime()}.mp3")
        val tempWav = File(cacheDir, "live_seg_${segmentIndex}_${System.nanoTime()}.wav")
        val deviceRate = (speechRateMultiplier * segment.deviceRateMultiplier).coerceIn(0.60f, 1.65f)
        val devicePitch = (pitchMultiplier * segment.devicePitchMultiplier).coerceIn(0.60f, 1.50f)

        if (!shouldUseCloud(segment.config)) {
            val deviceWav = runCatching {
                fallbackTts.synthesizeCueToWavTuned(
                    text = segment.text,
                    utteranceId = "synth_live_seg_${segmentIndex}_${System.nanoTime()}",
                    outFile = tempWav,
                    profile = segment.profile,
                    speechRateMultiplier = deviceRate,
                    pitchMultiplier = devicePitch,
                )
            }.getOrNull()
            val mastered = masterDeviceWavIfNeeded(deviceWav, segment.config)
            if (mastered != null && mastered.exists() && mastered.length() > 44L) {
                return PreparedAudioSegment(tempMp3, tempWav, mastered, null)
            }
            return PreparedAudioSegment(tempMp3, tempWav, null, "Device TTS synthesis unavailable")
        }

        var lastError: Throwable? = null

        for (attempt in 1..2) {
            if (attempt > 1) delay(200L)
            val attemptResult = runCatching {
                val files = neuralEngine.synthesizeToAudioFilesBlocking(
                    text = segment.text,
                    outWavFile = tempWav,
                    outMp3File = tempMp3,
                    config = segment.config,
                    profile = segment.profile,
                    speechRate = speechRateMultiplier,
                    pitch = pitchMultiplier,
                    cacheDir = cacheDir,
                )
                val out = files.wavFile ?: files.mp3File ?: error("No synthesized audio output")
                require(out.exists() && out.length() > 44L) { "Empty synthesized segment" }
                out
            }
            val file = attemptResult.getOrNull()
            if (file != null) {
                return PreparedAudioSegment(tempMp3, tempWav, file, null)
            }
            lastError = attemptResult.exceptionOrNull()
        }

        // Per-segment Device TTS fallback (so a transient network drop never aborts remaining paragraphs)
        if (segment.config.autoFallbackToDevice && fallbackTts.state.value.hasBurmeseVoice) {
            val deviceWav = runCatching {
                fallbackTts.synthesizeCueToWavTuned(
                    text = segment.text,
                    utteranceId = "synth_live_seg_${segmentIndex}_${System.nanoTime()}",
                    outFile = tempWav,
                    profile = segment.profile,
                    speechRateMultiplier = deviceRate,
                    pitchMultiplier = devicePitch,
                )
            }.getOrNull()
            val mastered = masterDeviceWavIfNeeded(deviceWav, segment.config)
            if (mastered != null && mastered.exists() && mastered.length() > 44L) {
                return PreparedAudioSegment(tempMp3, tempWav, mastered, null)
            }
        }

        return PreparedAudioSegment(
            tempMp3 = tempMp3,
            tempWav = tempWav,
            playableFile = null,
            errorMessage = lastError?.message,
        )
    }

    override fun speakCueAligned(
        text: String,
        utteranceId: String,
        profile: BurmeseVoiceProfile,
        speechRateOverride: Float?,
    ) {
        speakCueAlignedWithConfig(
            text = text,
            utteranceId = utteranceId,
            profile = profile,
            speechRateOverride = speechRateOverride,
            pitchMultiplier = 1.0f,
            configOverride = null,
        )
    }

    fun speakCueAlignedWithConfig(
        text: String,
        utteranceId: String,
        profile: BurmeseVoiceProfile,
        speechRateOverride: Float? = null,
        pitchMultiplier: Float = 1.0f,
        configOverride: NeuralVoiceConfig? = null,
    ) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        val config = configOverride ?: voiceStore.state.value
        if (!shouldUseCloud(config)) {
            fallbackTts.speakCueAligned(cleaned, utteranceId, profile, speechRateOverride)
            return
        }

        stopCloudPlaybackOnly()
        fallbackTts.stop()
        cloudJob = playbackScope.launch {
            val rate = speechRateOverride ?: 1.0f
            val tempMp3 = File(cacheDir, "cue_${System.nanoTime()}.mp3")
            val tempWav = File(cacheDir, "cue_${System.nanoTime()}.wav")
            val synthResult = withContext(Dispatchers.IO) {
                runCatching {
                    val files = neuralEngine.synthesizeToAudioFilesBlocking(
                        text = cleaned,
                        outWavFile = tempWav,
                        outMp3File = tempMp3,
                        config = config,
                        profile = profile,
                        speechRate = rate,
                        pitch = 1.0f,
                        cacheDir = cacheDir,
                    )
                    files.wavFile ?: files.mp3File ?: error("No synthesized cue output")
                }
            }
            val audioFile = synthResult.getOrNull()
            if (audioFile != null) {
                try {
                    val playedOk = playWavFileSuspending(audioFile)
                    if (!playedOk) {
                        _cloudState.value = _cloudState.value.copy(
                            statusNotice = appContext.getString(R.string.tts_playback_failed),
                        )
                    }
                } finally {
                    runCatching { audioFile.delete() }
                    runCatching { tempMp3.delete() }
                    runCatching { tempWav.delete() }
                }
            } else {
                runCatching { tempMp3.delete() }
                runCatching { tempWav.delete() }
                val errMsg = synthResult.exceptionOrNull()?.message ?: "Neural TTS error"
                if (config.autoFallbackToDevice && fallbackTts.state.value.hasBurmeseVoice) {
                    fallbackTts.speakCueAligned(cleaned, utteranceId, profile, speechRateOverride)
                } else {
                    _cloudState.value = _cloudState.value.copy(statusNotice = errMsg)
                }
            }
        }
    }

    override suspend fun synthesizeCueToWav(
        text: String,
        utteranceId: String,
        outFile: File,
        profile: BurmeseVoiceProfile,
    ): File? = synthesizeCueToWavTuned(
        text = text,
        utteranceId = utteranceId,
        outFile = outFile,
        profile = profile,
        speechRateMultiplier = 1.0f,
        pitchMultiplier = 1.0f,
    )

    override suspend fun synthesizeCueToWavTuned(
        text: String,
        utteranceId: String,
        outFile: File,
        profile: BurmeseVoiceProfile,
        speechRateMultiplier: Float,
        pitchMultiplier: Float,
    ): File? = synthesizeCueToWavWithConfig(
        text = text,
        utteranceId = utteranceId,
        outFile = outFile,
        profile = profile,
        speechRateMultiplier = speechRateMultiplier,
        pitchMultiplier = pitchMultiplier,
        configOverride = null,
    )

    suspend fun synthesizeCueToWavWithConfig(
        text: String,
        utteranceId: String,
        outFile: File,
        profile: BurmeseVoiceProfile,
        speechRateMultiplier: Float = 1.0f,
        pitchMultiplier: Float = 1.0f,
        configOverride: NeuralVoiceConfig? = null,
        devicePitchMultiplier: Float = 1.0f,
        deviceRateMultiplier: Float = 1.0f,
    ): File? {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return null

        val config = configOverride ?: voiceStore.state.value
        val effectiveDeviceRate = (speechRateMultiplier * deviceRateMultiplier).coerceIn(0.60f, 1.65f)
        val effectiveDevicePitch = (pitchMultiplier * devicePitchMultiplier).coerceIn(0.60f, 1.50f)
        if (!shouldUseCloud(config)) {
            val deviceWav = fallbackTts.synthesizeCueToWavTuned(
                text = cleaned,
                utteranceId = utteranceId,
                outFile = outFile,
                profile = profile,
                speechRateMultiplier = effectiveDeviceRate,
                pitchMultiplier = effectiveDevicePitch,
            )
            return masterDeviceWavIfNeeded(deviceWav, config)
        }

        val cloudResult = withContext(Dispatchers.IO) {
            runCatching {
                neuralEngine.synthesizeToWavFileBlocking(
                    text = cleaned,
                    outFile = outFile,
                    config = config,
                    profile = profile,
                    speechRate = speechRateMultiplier,
                    pitch = pitchMultiplier,
                    cacheDir = cacheDir,
                )
            }
        }

        val file = cloudResult.getOrNull()
        if (file != null && file.exists() && file.length() > 44L) {
            return file
        }

        val err = cloudResult.exceptionOrNull()?.message ?: "Cloud synthesis failed"
        Log.w(HYBRID_TTS_TAG, "synthesizeCueToWavTuned failed ($err)")
        if (config.autoFallbackToDevice && fallbackTts.state.value.hasBurmeseVoice) {
            _cloudState.value = _cloudState.value.copy(
                statusNotice = appContext.getString(R.string.nv_fallback_notice, err)
            )
            val fallbackWav = fallbackTts.synthesizeCueToWavTuned(
                text = cleaned,
                utteranceId = utteranceId,
                outFile = outFile,
                profile = profile,
                speechRateMultiplier = effectiveDeviceRate,
                pitchMultiplier = effectiveDevicePitch,
            )
            return masterDeviceWavIfNeeded(fallbackWav, config)
        }
        return null
    }

    suspend fun synthesizeCueToMp3AndWav(
        text: String,
        utteranceId: String,
        outWavFile: File,
        outMp3File: File,
        profile: BurmeseVoiceProfile,
        speechRateMultiplier: Float,
        pitchMultiplier: Float,
        configOverride: NeuralVoiceConfig? = null,
        devicePitchMultiplier: Float = 1.0f,
        deviceRateMultiplier: Float = 1.0f,
    ): SynthesizedAudioFiles {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return SynthesizedAudioFiles(null, null)

        val config = configOverride ?: voiceStore.state.value
        val effectiveDeviceRate = (speechRateMultiplier * deviceRateMultiplier).coerceIn(0.60f, 1.65f)
        val effectiveDevicePitch = (pitchMultiplier * devicePitchMultiplier).coerceIn(0.60f, 1.50f)
        if (!shouldUseCloud(config)) {
            val wav = fallbackTts.synthesizeCueToWavTuned(
                text = cleaned,
                utteranceId = utteranceId,
                outFile = outWavFile,
                profile = profile,
                speechRateMultiplier = effectiveDeviceRate,
                pitchMultiplier = effectiveDevicePitch,
            )
            return SynthesizedAudioFiles(wavFile = masterDeviceWavIfNeeded(wav, config), mp3File = null)
        }

        val cloudResult = withContext(Dispatchers.IO) {
            runCatching {
                neuralEngine.synthesizeToAudioFilesBlocking(
                    text = cleaned,
                    outWavFile = outWavFile,
                    outMp3File = outMp3File,
                    config = config,
                    profile = profile,
                    speechRate = speechRateMultiplier,
                    pitch = pitchMultiplier,
                    cacheDir = cacheDir,
                )
            }
        }

        val files = cloudResult.getOrNull()
        if (files?.wavFile != null && files.wavFile.exists() && files.wavFile.length() > 44L) {
            return files
        }

        val err = cloudResult.exceptionOrNull()?.message ?: "Cloud synthesis failed"
        Log.w(HYBRID_TTS_TAG, "synthesizeCueToMp3AndWav failed ($err)")
        if (config.autoFallbackToDevice && fallbackTts.state.value.hasBurmeseVoice) {
            _cloudState.value = _cloudState.value.copy(
                statusNotice = appContext.getString(R.string.nv_fallback_notice, err)
            )
            val wav = fallbackTts.synthesizeCueToWavTuned(
                text = cleaned,
                utteranceId = utteranceId,
                outFile = outWavFile,
                profile = profile,
                speechRateMultiplier = effectiveDeviceRate,
                pitchMultiplier = effectiveDevicePitch,
            )
            return SynthesizedAudioFiles(wavFile = masterDeviceWavIfNeeded(wav, config), mp3File = null)
        }
        return SynthesizedAudioFiles(wavFile = null, mp3File = null)
    }

    private fun masterDeviceWavIfNeeded(
        wavFile: File?,
        config: NeuralVoiceConfig,
    ): File? {
        if (wavFile == null || !wavFile.exists() || wavFile.length() <= 44L || !config.isVoiceMasteringEnabled) {
            return wavFile
        }
        runCatching {
            val parsed = PcmWavUtils.parseWavPcm(wavFile.readBytes())
            if (parsed.samplesMono.isNotEmpty()) {
                val mastered = PcmWavUtils.masterVoicePcmMono(
                    samples = parsed.samplesMono,
                    sampleRate = parsed.sampleRate,
                    enableDeEsser = config.softDeEsserEnabled,
                    deEsserStrength = config.deEsserStrength,
                    enableCompressor = config.autoLoudnessCompressorEnabled,
                    compressorStrength = config.compressorStrength,
                )
                PcmWavUtils.writeWavFile(wavFile, mastered, parsed.sampleRate)
            }
        }
        return wavFile
    }

    private fun shouldUseCloud(config: NeuralVoiceConfig): Boolean {
        if (config.engine != NeuralVoiceEngineType.DEVICE_TTS) return true
        return !fallbackTts.state.value.hasBurmeseVoice
    }

    private suspend fun playWavFileSuspending(wavFile: File): Boolean = suspendCancellableCoroutine { cont ->
        if (!wavFile.exists() || wavFile.length() <= 32L) {
            Log.w(HYBRID_TTS_TAG, "Audio file missing or empty: ${wavFile.absolutePath}")
            if (cont.isActive) cont.resume(false)
            return@suspendCancellableCoroutine
        }
        val player = MediaPlayer()
        activeMediaPlayer = player
        cont.invokeOnCancellation {
            runCatching {
                if (player.isPlaying) player.stop()
                player.reset()
                player.release()
            }
            if (activeMediaPlayer === player) {
                activeMediaPlayer = null
            }
        }

        runCatching {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            player.setDataSource(wavFile.absolutePath)
            player.setOnPreparedListener { mp ->
                runCatching { mp.start() }.onFailure { err ->
                    Log.w(HYBRID_TTS_TAG, "MediaPlayer start failed: ${err.message}")
                    runCatching { mp.release() }
                    if (activeMediaPlayer === mp) activeMediaPlayer = null
                    if (cont.isActive) cont.resume(false)
                }
            }
            player.setOnCompletionListener {
                runCatching { it.release() }
                if (activeMediaPlayer === it) activeMediaPlayer = null
                if (cont.isActive) cont.resume(true)
            }
            player.setOnErrorListener { mp, what, extra ->
                Log.w(HYBRID_TTS_TAG, "MediaPlayer error what=$what extra=$extra file=${wavFile.name}")
                runCatching { mp.release() }
                if (activeMediaPlayer === mp) activeMediaPlayer = null
                if (cont.isActive) cont.resume(false)
                true
            }
            player.prepareAsync()
        }.onFailure { e ->
            if (e is CancellationException) throw e
            Log.w(HYBRID_TTS_TAG, "MediaPlayer setup failed: ${e.message}")
            runCatching { player.release() }
            if (activeMediaPlayer === player) activeMediaPlayer = null
            if (cont.isActive) cont.resume(false)
        }
    }

    private fun stopCloudPlaybackOnly() {
        cloudJob?.cancel()
        cloudJob = null
        activeMediaPlayer?.let { player ->
            runCatching {
                if (player.isPlaying) player.stop()
                player.reset()
                player.release()
            }
        }
        activeMediaPlayer = null
        _cloudState.value = _cloudState.value.copy(
            isSpeaking = false,
            activeParagraphIndex = null,
        )
    }

    override fun stop() {
        stopCloudPlaybackOnly()
        fallbackTts.stop()
    }

    override fun shutdown() {
        stopCloudPlaybackOnly()
        playbackScope.cancel()
        fallbackTts.shutdown()
    }
}
