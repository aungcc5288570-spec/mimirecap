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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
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

    override fun speakParagraphsTuned(
        paragraphs: List<String>,
        profile: BurmeseVoiceProfile,
        speechRateMultiplier: Float,
        pitchMultiplier: Float,
    ) {
        val cleaned = paragraphs.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) return

        val config = voiceStore.state.value
        if (!shouldUseCloud(config)) {
            stopCloudPlaybackOnly()
            fallbackTts.speakParagraphsTuned(cleaned, profile, speechRateMultiplier, pitchMultiplier)
            return
        }

        stop()
        cloudJob = playbackScope.launch {
            _cloudState.value = TtsPlaybackState(
                isReady = true,
                isSpeaking = true,
                activeParagraphIndex = 0,
                totalParagraphs = cleaned.size,
                hasBurmeseVoice = true,
                statusNotice = "${config.engine.displayName} • ${config.activeVoiceLabel(profile)}",
            )

            for (idx in cleaned.indices) {
                val text = cleaned[idx]
                _cloudState.value = _cloudState.value.copy(
                    isSpeaking = true,
                    activeParagraphIndex = idx,
                    totalParagraphs = cleaned.size,
                )

                val tempMp3 = File(cacheDir, "live_para_${idx}_${System.nanoTime()}.mp3")
                val tempWav = File(cacheDir, "live_para_${idx}_${System.nanoTime()}.wav")
                val synthResult = withContext(Dispatchers.IO) {
                    runCatching {
                        val files = neuralEngine.synthesizeToAudioFilesBlocking(
                            text = text,
                            outWavFile = tempWav,
                            outMp3File = tempMp3,
                            config = config,
                            profile = profile,
                            speechRate = speechRateMultiplier,
                            pitch = pitchMultiplier,
                            cacheDir = cacheDir,
                        )
                        files.wavFile ?: files.mp3File ?: error("No synthesized audio output")
                    }
                }

                val audioFile = synthResult.getOrNull()
                if (audioFile == null) {
                    runCatching { tempMp3.delete() }
                    runCatching { tempWav.delete() }
                    val errMsg = synthResult.exceptionOrNull()?.message ?: "Neural TTS error"
                    Log.w(HYBRID_TTS_TAG, "Cloud neural playback failed: $errMsg")
                    val canDeviceFallback = config.autoFallbackToDevice && fallbackTts.state.value.hasBurmeseVoice
                    _cloudState.value = TtsPlaybackState(
                        isReady = true,
                        isSpeaking = false,
                        activeParagraphIndex = null,
                        statusNotice = if (canDeviceFallback) {
                            appContext.getString(R.string.nv_fallback_notice, errMsg)
                        } else {
                            errMsg
                        },
                    )
                    if (canDeviceFallback) {
                        fallbackTts.speakParagraphsTuned(
                            paragraphs = cleaned.drop(idx),
                            profile = profile,
                            speechRateMultiplier = speechRateMultiplier,
                            pitchMultiplier = pitchMultiplier,
                        )
                    }
                    return@launch
                }

                val playedOk = try {
                    playWavFileSuspending(audioFile)
                } finally {
                    runCatching { audioFile.delete() }
                    runCatching { tempMp3.delete() }
                    runCatching { tempWav.delete() }
                }
                if (!playedOk) {
                    _cloudState.value = TtsPlaybackState(
                        isReady = true,
                        isSpeaking = false,
                        activeParagraphIndex = null,
                        statusNotice = appContext.getString(R.string.tts_playback_failed),
                    )
                    return@launch
                }
            }

            _cloudState.value = TtsPlaybackState(
                isReady = true,
                isSpeaking = false,
                activeParagraphIndex = null,
                statusNotice = null,
            )
        }
    }

    override fun speakCueAligned(
        text: String,
        utteranceId: String,
        profile: BurmeseVoiceProfile,
        speechRateOverride: Float?,
    ) {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        val config = voiceStore.state.value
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
    ): File? {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return null

        val config = voiceStore.state.value
        if (!shouldUseCloud(config)) {
            val deviceWav = fallbackTts.synthesizeCueToWavTuned(
                text = cleaned,
                utteranceId = utteranceId,
                outFile = outFile,
                profile = profile,
                speechRateMultiplier = speechRateMultiplier,
                pitchMultiplier = pitchMultiplier,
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
                speechRateMultiplier = speechRateMultiplier,
                pitchMultiplier = pitchMultiplier,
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
    ): SynthesizedAudioFiles {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return SynthesizedAudioFiles(null, null)

        val config = voiceStore.state.value
        if (!shouldUseCloud(config)) {
            val wav = fallbackTts.synthesizeCueToWavTuned(
                text = cleaned,
                utteranceId = utteranceId,
                outFile = outWavFile,
                profile = profile,
                speechRateMultiplier = speechRateMultiplier,
                pitchMultiplier = pitchMultiplier,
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
                speechRateMultiplier = speechRateMultiplier,
                pitchMultiplier = pitchMultiplier,
            )
            return SynthesizedAudioFiles(wavFile = masterDeviceWavIfNeeded(wav, config), mp3File = null)
        }
        return SynthesizedAudioFiles(wavFile = null, mp3File = null)
    }

    private suspend fun masterDeviceWavIfNeeded(
        wavFile: File?,
        config: NeuralVoiceConfig,
    ): File? {
        if (wavFile == null || !wavFile.exists() || wavFile.length() <= 44L || !config.isVoiceMasteringEnabled) {
            return wavFile
        }
        return withContext(Dispatchers.IO) {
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
            wavFile
        }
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
