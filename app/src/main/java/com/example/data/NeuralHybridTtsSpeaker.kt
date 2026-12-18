package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.util.Log
import com.example.R
import com.example.model.BurmeseVoiceProfile
import com.example.model.NeuralVoiceConfig
import com.example.model.NeuralVoiceEngineType
import com.example.model.TtsPlaybackState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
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
    private val cacheDir = File(appContext.cacheDir, "neural_voice_cache").apply { runCatching { mkdirs() } }
    private val playbackExceptionHandler = CoroutineExceptionHandler { _, t ->
        Log.e(HYBRID_TTS_TAG, "Uncaught playback coroutine error", t)
        _cloudState.value = _cloudState.value.copy(
            isSpeaking = false,
            isLoading = false,
            activeParagraphIndex = null,
            statusNotice = null,
        )
    }
    private val playbackScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + playbackExceptionHandler)

    private val _cloudState = MutableStateFlow(TtsPlaybackState(isReady = true, hasBurmeseVoice = true))
    private var cloudJob: Job? = null
    private val playerLock = Any()
    private var activeMediaPlayer: MediaPlayer? = null
    private var activePlayerToken: Any? = null

    override val state: StateFlow<TtsPlaybackState> = combine(
        fallbackTts.state,
        _cloudState,
        voiceStore.state,
    ) { deviceState, cloudState, voiceCfg ->
        val useCloud = shouldUseCloud(voiceCfg)
        when {
            cloudState.isSpeaking || cloudState.isLoading -> cloudState
            useCloud -> TtsPlaybackState(
                isReady = true,
                isUnavailable = false,
                isSpeaking = false,
                isLoading = false,
                activeParagraphIndex = null,
                totalParagraphs = 0,
                hasBurmeseVoice = true,
                statusNotice = cloudState.statusNotice,
                errorMessage = cloudState.errorMessage,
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
                    it.deviceRateMultiplier == first.deviceRateMultiplier &&
                    it.config.effectiveVoiceId(it.profile) == first.config.effectiveVoiceId(first.profile)
            }
            val needsOfflineMaleOrPersonaDsp = (first.profile == BurmeseVoiceProfile.THIHA && !fallbackTts.hasDistinctGenderVoice(first.profile)) ||
                first.config.effectiveVoiceId(first.profile).contains('#') ||
                kotlin.math.abs(first.devicePitchMultiplier - 1.0f) > 0.015f ||
                kotlin.math.abs(pitchMultiplier - 1.0f) > 0.015f
            if (allSameVoice && !needsOfflineMaleOrPersonaDsp) {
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
                        isLoading = !currentDeferred.isCompleted,
                        activeParagraphIndex = seg.parentParagraphIndex,
                        totalParagraphs = totalParagraphs,
                        hasBurmeseVoice = true,
                        statusNotice = "${seg.config.engine.displayName} • ${seg.voiceLabel} (${idx + 1}/${segments.size})",
                        errorMessage = null,
                    )

                    val nextDeferred = if (idx + 1 < segments.size) {
                        launchPrepare(idx + 1).also { activePrefetches += it }
                    } else {
                        null
                    }

                    val prepared = currentDeferred.await()
                    _cloudState.value = _cloudState.value.copy(isLoading = false)
                    val audioFile = prepared.playableFile
                    if (audioFile != null) {
                        val playError = try {
                            playAudioFileSuspending(audioFile)
                        } finally {
                            runCatching { audioFile.delete() }
                            runCatching { prepared.tempMp3.delete() }
                            runCatching { prepared.tempWav.delete() }
                        }
                        if (playError != null) {
                            anySegmentFailed = true
                            lastErrorMsg = playError
                            Log.w(HYBRID_TTS_TAG, "MediaPlayer skipped failed segment ${idx + 1}/${segments.size}: $playError")
                            break
                        }
                    } else {
                        runCatching { prepared.tempMp3.delete() }
                        runCatching { prepared.tempWav.delete() }
                        anySegmentFailed = true
                        lastErrorMsg = prepared.errorMessage ?: "Neural TTS segment error"
                        Log.w(HYBRID_TTS_TAG, "Segment ${idx + 1}/${segments.size} could not be synthesized: $lastErrorMsg")
                        break
                    }

                    if (nextDeferred != null) {
                        currentDeferred = nextDeferred
                    }
                }

                _cloudState.value = TtsPlaybackState(
                    isReady = true,
                    isSpeaking = false,
                    isLoading = false,
                    activeParagraphIndex = null,
                    hasBurmeseVoice = true,
                    statusNotice = null,
                    errorMessage = if (anySegmentFailed) lastErrorMsg else null,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                val msg = e.message?.takeIf { it.isNotBlank() } ?: appContext.getString(R.string.tts_playback_failed)
                Log.w(HYBRID_TTS_TAG, "speakCastParagraphsTuned aborted: $msg", e)
                _cloudState.value = TtsPlaybackState(
                    isReady = true,
                    isSpeaking = false,
                    isLoading = false,
                    activeParagraphIndex = null,
                    hasBurmeseVoice = true,
                    statusNotice = null,
                    errorMessage = msg,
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

    private data class StrictChunkAudio(
        val file: File,
        val sourceLabel: String,
    )

    /**
     * Uses Microsoft Edge Read Aloud TTS WebSocket (`my-MM-ThihaNeural` / `my-MM-NilarNeural`)
     * to generate audio, automatically falling back on-device to ready Nara Mini offline voice,
     * Free Google Burmese TTS with male/female timbre DSP, or phone Device TTS so playback never dead-ends.
     */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun speakStrictEdgeBurmese(
        paragraphs: List<String>,
        voiceId: String,
        speechRateMultiplier: Float = 1.0f,
        pitchMultiplier: Float = 1.0f,
    ) {
        val trimmedVoice = voiceId.trim()
        val canonicalVoice = EdgeFreeTtsClient.normalizeStrictEdgeVoiceId(trimmedVoice)
        val profile = if (canonicalVoice == "my-MM-NilarNeural") {
            BurmeseVoiceProfile.NILA
        } else {
            BurmeseVoiceProfile.THIHA
        }
        val activeEdgeCfg = NeuralVoiceConfig(
            engine = NeuralVoiceEngineType.EDGE_TTS,
            edgeVoiceName = if (trimmedVoice.startsWith("my-MM", ignoreCase = true)) trimmedVoice else canonicalVoice,
        )
        val chunks = paragraphs
            .flatMap { it.split(Regex("""\r?\n+""")) }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .flatMap { line ->
                EdgeFreeTtsClient.splitTextForFreeTts(line, maxChars = 360).ifEmpty { listOf(line) }
            }
        if (chunks.isEmpty()) return

        stop()
        cloudJob = playbackScope.launch {
            val activePrefetches = mutableListOf<Deferred<Result<StrictChunkAudio>>>()
            try {
                fun launchEdgeOrOfflineChunk(idx: Int): Deferred<Result<StrictChunkAudio>> {
                    val chunkText = chunks[idx]
                    val outMp3 = File(cacheDir, "strict_edge_${idx}_${System.nanoTime()}.mp3")
                    val outWav = File(cacheDir, "strict_nara_${idx}_${System.nanoTime()}.wav")
                    val hasCustomTimbre = trimmedVoice.contains('#')
                    return async(Dispatchers.IO) {
                        var edgeRes: Result<StrictChunkAudio>? = null
                        if (!hasCustomTimbre) {
                            edgeRes = runCatching {
                                val file = neuralEngine.synthesizeStrictEdgeMp3ToFileBlocking(
                                    text = chunkText,
                                    outMp3File = outMp3,
                                    voiceId = canonicalVoice,
                                    speechRate = speechRateMultiplier,
                                    pitch = pitchMultiplier,
                                    cacheDir = cacheDir,
                                )
                                StrictChunkAudio(file = file, sourceLabel = "Microsoft Edge TTS • $canonicalVoice")
                            }
                            if (edgeRes.isSuccess) {
                                return@async edgeRes
                            }
                            runCatching { outMp3.delete() }
                        } else {
                            // Custom persona or cloned voice: run full DSP pipeline so pitch, cadence, warmth & clarity match
                            val clonedOrPersonaRes = runCatching {
                                val file = neuralEngine.synthesizeToWavFileBlocking(
                                    text = chunkText,
                                    outFile = outWav,
                                    config = activeEdgeCfg,
                                    profile = profile,
                                    speechRate = speechRateMultiplier,
                                    pitch = pitchMultiplier,
                                    cacheDir = cacheDir,
                                )
                                StrictChunkAudio(file = file, sourceLabel = "Cloned Voice • ${activeEdgeCfg.activeVoiceLabel(profile)}")
                            }
                            if (clonedOrPersonaRes.isSuccess) {
                                return@async clonedOrPersonaRes
                            }
                            runCatching { outWav.delete() }
                            edgeRes = clonedOrPersonaRes
                        }

                        val readyNaraVoice = neuralEngine.findReadyNaraVoiceForProfile(profile)
                        if (readyNaraVoice != null) {
                            val naraRes = runCatching {
                                val file = neuralEngine.synthesizeToWavFileBlocking(
                                    text = chunkText,
                                    outFile = outWav,
                                    config = NeuralVoiceConfig(
                                        engine = NeuralVoiceEngineType.NARA_MINI,
                                        naraVoiceId = readyNaraVoice,
                                        readyNaraVoices = setOf(readyNaraVoice),
                                    ),
                                    profile = profile,
                                    speechRate = speechRateMultiplier,
                                    pitch = pitchMultiplier,
                                    cacheDir = cacheDir,
                                )
                                StrictChunkAudio(
                                    file = file,
                                    sourceLabel = appContext.getString(R.string.nv_nara_offline_fallback_notice, readyNaraVoice),
                                )
                            }
                            if (naraRes.isSuccess) {
                                return@async naraRes
                            }
                            runCatching { outWav.delete() }
                        }

                        // Fallback 2: Free Edge + Google Burmese TTS with DSP gender/timbre shaping
                        val freeRes = runCatching {
                            val file = neuralEngine.synthesizeToWavFileBlocking(
                                text = chunkText,
                                outFile = outWav,
                                config = activeEdgeCfg,
                                profile = profile,
                                speechRate = speechRateMultiplier,
                                pitch = pitchMultiplier,
                                cacheDir = cacheDir,
                            )
                            StrictChunkAudio(file = file, sourceLabel = "Free Neural TTS • ${activeEdgeCfg.activeVoiceLabel(profile)}")
                        }
                        if (freeRes.isSuccess) {
                            return@async freeRes
                        }
                        runCatching { outWav.delete() }

                        // Fallback 3: Phone built-in Device TTS (always available offline on phone)
                        if (fallbackTts.state.value.hasBurmeseVoice) {
                            val deviceRes = runCatching {
                                val rawWav = fallbackTts.synthesizeCueToWavTuned(
                                    text = chunkText,
                                    utteranceId = "strict_fallback_${idx}_${System.nanoTime()}",
                                    outFile = outWav,
                                    profile = profile,
                                    speechRateMultiplier = speechRateMultiplier,
                                    pitchMultiplier = 1.0f,
                                )
                                val shaped = shapeAndMasterDeviceWav(
                                    wavFile = rawWav,
                                    config = activeEdgeCfg,
                                    profile = profile,
                                    userPitch = pitchMultiplier,
                                    devicePitchMultiplier = 1.0f,
                                ) ?: error("Phone Device TTS output empty")
                                require(shaped.exists() && shaped.length() > 44L) { "Phone Device TTS produced empty WAV" }
                                StrictChunkAudio(file = shaped, sourceLabel = "Phone Voice Fallback • ${profile.shortBurmeseName}")
                            }
                            if (deviceRes.isSuccess) {
                                return@async deviceRes
                            }
                            runCatching { outWav.delete() }
                        }

                        edgeRes
                    }
                }

                var currentDeferred = launchEdgeOrOfflineChunk(0)
                activePrefetches += currentDeferred
                var anyErrorMsg: String? = null

                for (idx in chunks.indices) {
                    _cloudState.value = _cloudState.value.copy(
                        isSpeaking = true,
                        isLoading = !currentDeferred.isCompleted,
                        activeParagraphIndex = idx.coerceAtMost((paragraphs.size - 1).coerceAtLeast(0)),
                        totalParagraphs = paragraphs.size,
                        hasBurmeseVoice = true,
                        statusNotice = "Microsoft Edge TTS • $canonicalVoice (${idx + 1}/${chunks.size})",
                        errorMessage = null,
                    )

                    val nextDeferred = if (idx + 1 < chunks.size) {
                        launchEdgeOrOfflineChunk(idx + 1).also { activePrefetches += it }
                    } else {
                        null
                    }

                    val audioResult = currentDeferred.await()
                    val chunkAudio = audioResult.getOrNull()
                    val audioFile = chunkAudio?.file
                    _cloudState.value = _cloudState.value.copy(
                        isLoading = false,
                        statusNotice = if (chunkAudio != null) {
                            "${chunkAudio.sourceLabel} (${idx + 1}/${chunks.size})"
                        } else {
                            "Microsoft Edge TTS • $canonicalVoice (${idx + 1}/${chunks.size})"
                        },
                    )

                    if (audioFile != null && audioFile.exists() && audioFile.length() > 128L) {
                        val playError = try {
                            playAudioFileSuspending(audioFile)
                        } finally {
                            runCatching { audioFile.delete() }
                        }
                        if (playError != null) {
                            anyErrorMsg = playError
                            break
                        }
                    } else {
                        anyErrorMsg = audioResult.exceptionOrNull()?.message
                            ?: "Microsoft Edge TTS ($canonicalVoice) synthesis failed"
                        Log.w(HYBRID_TTS_TAG, "Strict Edge TTS chunk ${idx + 1}/${chunks.size} failed: $anyErrorMsg")
                        break
                    }

                    if (nextDeferred != null) {
                        currentDeferred = nextDeferred
                    }
                }

                _cloudState.value = TtsPlaybackState(
                    isReady = true,
                    isSpeaking = false,
                    isLoading = false,
                    activeParagraphIndex = null,
                    hasBurmeseVoice = true,
                    statusNotice = null,
                    errorMessage = anyErrorMsg,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                val errMsg = e.message?.takeIf { it.isNotBlank() }
                    ?: "Microsoft Edge TTS ($canonicalVoice) synthesis failed"
                Log.w(HYBRID_TTS_TAG, "speakStrictEdgeBurmese aborted: $errMsg", e)
                _cloudState.value = TtsPlaybackState(
                    isReady = true,
                    isSpeaking = false,
                    isLoading = false,
                    activeParagraphIndex = null,
                    hasBurmeseVoice = true,
                    statusNotice = null,
                    errorMessage = errMsg,
                )
            } finally {
                activePrefetches.forEach { deferred ->
                    if (deferred.isCompleted && !deferred.isCancelled) {
                        runCatching { deferred.getCompleted().getOrNull()?.file?.delete() }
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
        val devicePitch = (pitchMultiplier * segment.devicePitchMultiplier).coerceIn(0.55f, 1.45f)

        if (!shouldUseCloud(segment.config)) {
            val deviceWav = runCatching {
                fallbackTts.synthesizeCueToWavTuned(
                    text = segment.text,
                    utteranceId = "synth_live_seg_${segmentIndex}_${System.nanoTime()}",
                    outFile = tempWav,
                    profile = segment.profile,
                    speechRateMultiplier = deviceRate,
                    pitchMultiplier = 1.0f,
                )
            }.getOrNull()
            val mastered = shapeAndMasterDeviceWav(
                wavFile = deviceWav,
                config = segment.config,
                profile = segment.profile,
                userPitch = pitchMultiplier,
                devicePitchMultiplier = segment.devicePitchMultiplier,
            )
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
                    pitchMultiplier = 1.0f,
                )
            }.getOrNull()
            val mastered = shapeAndMasterDeviceWav(
                wavFile = deviceWav,
                config = segment.config,
                profile = segment.profile,
                userPitch = pitchMultiplier,
                devicePitchMultiplier = segment.devicePitchMultiplier,
            )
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
        pitchMultiplier: Float,
    ) {
        speakCueAlignedWithConfig(
            text = text,
            utteranceId = utteranceId,
            profile = profile,
            speechRateOverride = speechRateOverride,
            pitchMultiplier = pitchMultiplier,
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
            fallbackTts.speakCueAligned(cleaned, utteranceId, profile, speechRateOverride, pitchMultiplier)
            return
        }

        stopCloudPlaybackOnly()
        fallbackTts.stop()
        cloudJob = playbackScope.launch {
            try {
                _cloudState.value = _cloudState.value.copy(
                    isSpeaking = true,
                    isLoading = true,
                    activeParagraphIndex = null,
                    hasBurmeseVoice = true,
                    statusNotice = "${config.engine.displayName} • ${config.activeVoiceLabel(profile)}",
                    errorMessage = null,
                )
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
                            pitch = pitchMultiplier,
                            cacheDir = cacheDir,
                        )
                        files.wavFile ?: files.mp3File ?: error("No synthesized cue output")
                    }
                }
                val audioFile = synthResult.getOrNull()
                if (audioFile != null) {
                    _cloudState.value = _cloudState.value.copy(isLoading = false)
                    try {
                        val playError = playAudioFileSuspending(audioFile)
                        if (playError != null) {
                            _cloudState.value = _cloudState.value.copy(
                                isSpeaking = false,
                                statusNotice = null,
                                errorMessage = playError,
                            )
                        } else {
                            _cloudState.value = _cloudState.value.copy(
                                isSpeaking = false,
                                statusNotice = null,
                                errorMessage = null,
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
                    _cloudState.value = _cloudState.value.copy(
                        isSpeaking = false,
                        isLoading = false,
                        statusNotice = null,
                        errorMessage = errMsg,
                    )
                    if (config.autoFallbackToDevice && fallbackTts.state.value.hasBurmeseVoice) {
                        runCatching {
                            fallbackTts.speakCueAligned(cleaned, utteranceId, profile, speechRateOverride, pitchMultiplier)
                        }
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w(HYBRID_TTS_TAG, "speakCueAlignedWithConfig aborted", t)
                _cloudState.value = _cloudState.value.copy(
                    isSpeaking = false,
                    isLoading = false,
                    statusNotice = null,
                    errorMessage = t.message ?: "Neural TTS error",
                )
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
        if (!shouldUseCloud(config)) {
            val deviceWav = fallbackTts.synthesizeCueToWavTuned(
                text = cleaned,
                utteranceId = utteranceId,
                outFile = outFile,
                profile = profile,
                speechRateMultiplier = effectiveDeviceRate,
                pitchMultiplier = 1.0f,
            )
            return shapeAndMasterDeviceWav(
                wavFile = deviceWav,
                config = config,
                profile = profile,
                userPitch = pitchMultiplier,
                devicePitchMultiplier = devicePitchMultiplier,
            )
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
                pitchMultiplier = 1.0f,
            )
            return shapeAndMasterDeviceWav(
                wavFile = fallbackWav,
                config = config,
                profile = profile,
                userPitch = pitchMultiplier,
                devicePitchMultiplier = devicePitchMultiplier,
            )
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
        if (!shouldUseCloud(config)) {
            val wav = fallbackTts.synthesizeCueToWavTuned(
                text = cleaned,
                utteranceId = utteranceId,
                outFile = outWavFile,
                profile = profile,
                speechRateMultiplier = effectiveDeviceRate,
                pitchMultiplier = 1.0f,
            )
            return SynthesizedAudioFiles(
                wavFile = shapeAndMasterDeviceWav(
                    wavFile = wav,
                    config = config,
                    profile = profile,
                    userPitch = pitchMultiplier,
                    devicePitchMultiplier = devicePitchMultiplier,
                ),
                mp3File = null,
            )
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
                pitchMultiplier = 1.0f,
            )
            return SynthesizedAudioFiles(
                wavFile = shapeAndMasterDeviceWav(
                    wavFile = wav,
                    config = config,
                    profile = profile,
                    userPitch = pitchMultiplier,
                    devicePitchMultiplier = devicePitchMultiplier,
                ),
                mp3File = null,
            )
        }
        return SynthesizedAudioFiles(wavFile = null, mp3File = null)
    }

    private fun shapeAndMasterDeviceWav(
        wavFile: File?,
        config: NeuralVoiceConfig,
        profile: BurmeseVoiceProfile,
        userPitch: Float,
        devicePitchMultiplier: Float,
    ): File? {
        if (wavFile == null || !wavFile.exists() || wavFile.length() <= 44L) {
            return wavFile
        }
        runCatching {
            val parsed = PcmWavUtils.parseWavPcm(wavFile.readBytes())
            if (parsed.samplesMono.isNotEmpty()) {
                val personaVoice = config.edgeVoiceName.trim().ifBlank { config.effectiveVoiceId(profile) }
                val timbre = EdgeFreeTtsClient.resolveTimbreForVoice(personaVoice)
                val isFemaleTarget = (profile == BurmeseVoiceProfile.NILA)
                val hasDistinctGender = fallbackTts.hasDistinctGenderVoice(profile)
                val targetPitch = if (!hasDistinctGender) {
                    if (personaVoice.contains('#')) {
                        NeuralVoiceEngine.resolveGoogleFallbackPitch(
                            voiceId = personaVoice,
                            timbre = timbre,
                            userPitch = userPitch,
                            isFemaleTarget = isFemaleTarget,
                        )
                    } else {
                        val baseline = if (isFemaleTarget) 1.00f else 0.70f
                        (baseline * devicePitchMultiplier * userPitch).coerceIn(0.55f, 1.38f)
                    }
                } else {
                    (devicePitchMultiplier * userPitch).coerceIn(0.62f, 1.38f)
                }

                var processed = if (kotlin.math.abs(targetPitch - 1.0f) > 0.015f) {
                    PcmWavUtils.pitchShiftPreserveDurationMono(
                        samples = parsed.samplesMono,
                        sampleRate = parsed.sampleRate,
                        pitchFactor = targetPitch,
                    )
                } else {
                    parsed.samplesMono
                }

                if (timbre.hasCustomEq || personaVoice.contains('#') || !isFemaleTarget) {
                    processed = PcmWavUtils.shapeVoiceCharacterMono(
                        samples = processed,
                        sampleRate = parsed.sampleRate,
                        characterStyle = timbre.characterStyle,
                        warmthDb = if (!isFemaleTarget) timbre.warmthDb.coerceAtLeast(3.0f) else timbre.warmthDb,
                        clarityDb = timbre.clarityDb,
                        isMaleTarget = !isFemaleTarget,
                    )
                }

                if (config.isVoiceMasteringEnabled) {
                    processed = PcmWavUtils.masterVoicePcmMono(
                        samples = processed,
                        sampleRate = parsed.sampleRate,
                        enableDeEsser = config.softDeEsserEnabled,
                        deEsserStrength = config.deEsserStrength,
                        enableCompressor = config.autoLoudnessCompressorEnabled,
                        compressorStrength = config.compressorStrength,
                    )
                }
                PcmWavUtils.writeWavFile(wavFile, processed, parsed.sampleRate)
            }
        }
        return wavFile
    }

    private fun shouldUseCloud(config: NeuralVoiceConfig): Boolean {
        if (config.engine != NeuralVoiceEngineType.DEVICE_TTS) return true
        return !fallbackTts.state.value.hasBurmeseVoice
    }

    private suspend fun playAudioFileSuspending(wavFile: File): String? = suspendCancellableCoroutine { cont ->
        if (!wavFile.exists() || wavFile.length() <= 44L) {
            val msg = "Audio file missing or empty (${wavFile.name})"
            Log.w(HYBRID_TTS_TAG, "Audio file missing or empty: ${wavFile.absolutePath}")
            if (cont.isActive) cont.resume(msg)
            return@suspendCancellableCoroutine
        }
        if (wavFile.extension.equals("wav", ignoreCase = true)) {
            if (!NeuralVoiceEngine.hasAudiblePcmSignal(wavFile)) {
                val msg = "Synthesized WAV audio was silent (${wavFile.name})"
                Log.w(HYBRID_TTS_TAG, msg)
                if (cont.isActive) cont.resume(msg)
                return@suspendCancellableCoroutine
            }
        }

        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val focusAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        val focusRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioManager != null) {
            runCatching {
                android.media.AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(focusAttrs)
                    .setOnAudioFocusChangeListener { }
                    .build()
            }.getOrNull()
        } else {
            null
        }
        if (audioManager != null) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focusRequest != null) {
                    audioManager.requestAudioFocus(focusRequest)
                } else {
                    @Suppress("DEPRECATION")
                    audioManager.requestAudioFocus(
                        null,
                        AudioManager.STREAM_MUSIC,
                        AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK,
                    )
                }
            }
        }

        val player = MediaPlayer()
        val sessionToken = Any()
        var isPrepared = false
        synchronized(playerLock) {
            activeMediaPlayer = player
            activePlayerToken = sessionToken
        }
        val finished = java.util.concurrent.atomic.AtomicBoolean(false)

        fun cleanup(mp: MediaPlayer?) {
            if (audioManager != null) {
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && focusRequest != null) {
                        audioManager.abandonAudioFocusRequest(focusRequest)
                    } else {
                        @Suppress("DEPRECATION")
                        audioManager.abandonAudioFocus(null)
                    }
                }
            }
            if (mp != null) {
                synchronized(playerLock) {
                    if (isPrepared) {
                        runCatching { if (mp.isPlaying) mp.stop() }
                    }
                    runCatching { mp.reset() }
                    runCatching { mp.release() }
                    if (activeMediaPlayer === mp) {
                        activeMediaPlayer = null
                        activePlayerToken = null
                    }
                }
            }
        }

        cont.invokeOnCancellation {
            if (finished.compareAndSet(false, true)) {
                cleanup(player)
            }
        }

        runCatching {
            player.setAudioAttributes(focusAttrs)
            player.setVolume(1.0f, 1.0f)
            player.setDataSource(wavFile.absolutePath)
            player.setOnPreparedListener { mp ->
                val cancelledOrStale = synchronized(playerLock) {
                    finished.get() || !cont.isActive || activePlayerToken !== sessionToken
                }
                if (cancelledOrStale) {
                    cleanup(mp)
                    return@setOnPreparedListener
                }
                isPrepared = true
                runCatching { mp.start() }.onFailure { err ->
                    if (finished.compareAndSet(false, true)) {
                        val msg = "MediaPlayer start failed: ${err.message ?: err.javaClass.simpleName}"
                        Log.w(HYBRID_TTS_TAG, msg)
                        cleanup(mp)
                        if (cont.isActive) cont.resume(msg)
                    }
                }
            }
            player.setOnCompletionListener { mp ->
                if (finished.compareAndSet(false, true)) {
                    cleanup(mp)
                    if (cont.isActive) cont.resume(null)
                }
            }
            player.setOnErrorListener { mp, what, extra ->
                if (finished.compareAndSet(false, true)) {
                    val msg = "MediaPlayer error (what=$what, extra=$extra)"
                    Log.w(HYBRID_TTS_TAG, "$msg file=${wavFile.name}")
                    cleanup(mp)
                    if (cont.isActive) cont.resume(msg)
                }
                true
            }
            player.prepareAsync()
        }.onFailure { e ->
            if (e is CancellationException) throw e
            if (finished.compareAndSet(false, true)) {
                val msg = "MediaPlayer setup failed: ${e.message ?: e.javaClass.simpleName}"
                Log.w(HYBRID_TTS_TAG, msg)
                cleanup(player)
                if (cont.isActive) cont.resume(msg)
            }
        }
    }

    private fun stopCloudPlaybackOnly() {
        cloudJob?.cancel()
        cloudJob = null
        val oldPlayer = synchronized(playerLock) {
            val mp = activeMediaPlayer
            activeMediaPlayer = null
            activePlayerToken = null
            mp
        }
        oldPlayer?.let { player ->
            runCatching {
                runCatching { if (player.isPlaying) player.stop() }
                player.reset()
                player.release()
            }
        }
        _cloudState.value = _cloudState.value.copy(
            isSpeaking = false,
            isLoading = false,
            activeParagraphIndex = null,
            statusNotice = null,
            errorMessage = null,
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
