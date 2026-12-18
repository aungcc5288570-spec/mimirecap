package com.example.data

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import com.example.R
import com.example.model.BurmeseVoiceProfile
import com.example.model.TtsPlaybackState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "RecapTtsController"

data class VoiceDescriptor(
    val name: String,
    val language: String,
    val isNetworkConnectionRequired: Boolean,
    val quality: Int,
    val features: Set<String>,
)

data class SelectedVoiceTuning(
    val voiceName: String?,
    val pitch: Float,
    val speechRate: Float,
    val hasBurmeseVoice: Boolean,
)

object TtsVoiceSelector {
    private val maleTokenRegex = Regex("""(^|[^a-z])(male|man|thiha|masculine|m|sbh)([^a-z]|$)""")
    private val femaleTokenRegex = Regex("""(^|[^a-z])(female|woman|nila|feminine|f|sba)([^a-z]|$)""")

    private fun isBurmeseVoice(voice: VoiceDescriptor): Boolean =
        voice.language.equals("my", ignoreCase = true) ||
            voice.language.equals("mya", ignoreCase = true) ||
            voice.language.equals("bur", ignoreCase = true) ||
            voice.name.startsWith("my-mm", ignoreCase = true) ||
            voice.name.startsWith("my_mm", ignoreCase = true)

    fun selectTuning(
        voices: List<VoiceDescriptor>,
        profile: BurmeseVoiceProfile,
    ): SelectedVoiceTuning {
        val burmeseVoices = voices
            .filter(::isBurmeseVoice)
            .sortedWith(
                compareBy<VoiceDescriptor> { it.isNetworkConnectionRequired }
                    .thenByDescending { it.quality }
                    .thenBy { it.name }
            )

        if (burmeseVoices.isEmpty()) {
            return SelectedVoiceTuning(
                voiceName = null,
                pitch = profile.defaultPitch,
                speechRate = profile.defaultSpeechRate,
                hasBurmeseVoice = false,
            )
        }

        val genderMatch = findGenderMatch(burmeseVoices, profile)
        if (genderMatch != null) {
            val refinedPitch = when (profile) {
                BurmeseVoiceProfile.THIHA -> 0.88f
                BurmeseVoiceProfile.NILA -> 1.04f
            }
            return SelectedVoiceTuning(
                voiceName = genderMatch.name,
                pitch = refinedPitch,
                speechRate = profile.defaultSpeechRate,
                hasBurmeseVoice = true,
            )
        }

        // Unlabeled device Burmese voices (typically female Google system voice on Android):
        // gently tune pitch into natural adult male (0.78f) or natural female (1.06f) range without robot distortion.
        val chosen = if (burmeseVoices.size >= 2) {
            when (profile) {
                BurmeseVoiceProfile.THIHA -> burmeseVoices[0]
                BurmeseVoiceProfile.NILA -> burmeseVoices[1]
            }
        } else {
            burmeseVoices.first()
        }

        return SelectedVoiceTuning(
            voiceName = chosen.name,
            pitch = when (profile) {
                BurmeseVoiceProfile.THIHA -> 0.78f
                BurmeseVoiceProfile.NILA -> 1.06f
            },
            speechRate = profile.defaultSpeechRate,
            hasBurmeseVoice = true,
        )
    }

    private fun findGenderMatch(
        candidates: List<VoiceDescriptor>,
        profile: BurmeseVoiceProfile,
    ): VoiceDescriptor? {
        val targetRegex = when (profile) {
            BurmeseVoiceProfile.THIHA -> maleTokenRegex
            BurmeseVoiceProfile.NILA -> femaleTokenRegex
        }
        val oppositeRegex = when (profile) {
            BurmeseVoiceProfile.THIHA -> femaleTokenRegex
            BurmeseVoiceProfile.NILA -> maleTokenRegex
        }

        return candidates.firstOrNull { voice ->
            val searchable = (voice.name + " " + voice.features.joinToString(" ")).lowercase(Locale.US)
            targetRegex.containsMatchIn(searchable) && !oppositeRegex.containsMatchIn(searchable)
        }
    }

    fun hasExplicitGenderVoice(
        voices: List<VoiceDescriptor>,
        profile: BurmeseVoiceProfile,
    ): Boolean {
        val burmeseVoices = voices.filter(::isBurmeseVoice)
        return findGenderMatch(burmeseVoices, profile) != null
    }
}

interface TtsSpeaker {
    val state: StateFlow<TtsPlaybackState>
    fun speakParagraphs(paragraphs: List<String>, profile: BurmeseVoiceProfile)
    fun speakParagraphsTuned(
        paragraphs: List<String>,
        profile: BurmeseVoiceProfile,
        speechRateMultiplier: Float = 1.0f,
        pitchMultiplier: Float = 1.0f,
    ) {
        speakParagraphs(paragraphs, profile)
    }
    fun speakCueAligned(
        text: String,
        utteranceId: String,
        profile: BurmeseVoiceProfile,
        speechRateOverride: Float? = null,
        pitchMultiplier: Float = 1.0f,
    ) {}
    fun hasDistinctGenderVoice(profile: BurmeseVoiceProfile): Boolean = false
    suspend fun synthesizeCueToWav(
        text: String,
        utteranceId: String,
        outFile: File,
        profile: BurmeseVoiceProfile,
    ): File? = null
    suspend fun synthesizeCueToWavTuned(
        text: String,
        utteranceId: String,
        outFile: File,
        profile: BurmeseVoiceProfile,
        speechRateMultiplier: Float = 1.0f,
        pitchMultiplier: Float = 1.0f,
    ): File? = synthesizeCueToWav(text, utteranceId, outFile, profile)
    fun stop()
    fun shutdown()
}

class RecapTtsController(context: Context) : TtsSpeaker {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(TtsPlaybackState())
    override val state: StateFlow<TtsPlaybackState> = _state.asStateFlow()

    private var tts: TextToSpeech? = null
    private var totalParagraphsCount = 0
    private val pendingSyntheses = ConcurrentHashMap<String, CompletableDeferred<Boolean>>()
    private val synthMutex = Mutex()

    init {
        initializeEngine()
    }

    private fun initializeEngine() {
        try {
            tts = TextToSpeech(appContext) { status ->
                try {
                    if (status == TextToSpeech.SUCCESS) {
                        val engine = tts ?: return@TextToSpeech
                        val myanmarLocale = Locale.Builder().setLanguage("my").setRegion("MM").build()
                        val langResult = runCatching { engine.setLanguage(myanmarLocale) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
                        val engineVoices = runCatching { engine.voices.orEmpty() }.getOrDefault(emptySet())
                        val availableBurmese = if (engineVoices.isNotEmpty()) {
                            hasAnyBurmeseVoice(engine)
                        } else {
                            langResult >= TextToSpeech.LANG_AVAILABLE
                        }

                        runCatching {
                            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                                override fun onStart(utteranceId: String?) {
                                    runCatching {
                                        if (utteranceId != null && utteranceId.startsWith("synth_")) return@runCatching
                                        val idx = parseParagraphIndex(utteranceId)
                                        _state.update {
                                            it.copy(
                                                isSpeaking = true,
                                                activeParagraphIndex = idx,
                                                totalParagraphs = totalParagraphsCount,
                                            )
                                        }
                                    }
                                }

                                override fun onDone(utteranceId: String?) {
                                    runCatching {
                                        if (utteranceId != null) {
                                            pendingSyntheses.remove(utteranceId)?.complete(true)
                                            if (utteranceId.startsWith("synth_")) return@runCatching
                                        }
                                        if (isFinalUtteranceForLastParagraph(utteranceId)) {
                                            _state.update {
                                                it.copy(
                                                    isSpeaking = false,
                                                    activeParagraphIndex = null,
                                                )
                                            }
                                        }
                                    }
                                }

                                @Deprecated("Deprecated in Java")
                                override fun onError(utteranceId: String?) {
                                    runCatching {
                                        if (utteranceId != null) {
                                            pendingSyntheses.remove(utteranceId)?.complete(false)
                                            if (utteranceId.startsWith("synth_")) return@runCatching
                                        }
                                        _state.update {
                                            it.copy(
                                                isSpeaking = false,
                                                activeParagraphIndex = null,
                                                statusNotice = appContext.getString(R.string.tts_unavailable),
                                            )
                                        }
                                    }
                                }

                                override fun onError(utteranceId: String?, errorCode: Int) {
                                    runCatching {
                                        if (utteranceId != null) {
                                            pendingSyntheses.remove(utteranceId)?.complete(false)
                                            if (utteranceId.startsWith("synth_")) return@runCatching
                                        }
                                        _state.update {
                                            it.copy(
                                                isSpeaking = false,
                                                activeParagraphIndex = null,
                                                statusNotice = appContext.getString(R.string.tts_unavailable),
                                            )
                                        }
                                    }
                                }
                            })
                        }

                        _state.update {
                            it.copy(
                                isReady = true,
                                isUnavailable = false,
                                hasBurmeseVoice = availableBurmese,
                                statusNotice = if (!availableBurmese) {
                                    appContext.getString(R.string.tts_no_myanmar_pack)
                                } else {
                                    null
                                },
                            )
                        }
                    } else {
                        Log.w(TAG, "TextToSpeech init failed with status=$status")
                        _state.update {
                            it.copy(
                                isReady = false,
                                isUnavailable = true,
                                statusNotice = appContext.getString(R.string.tts_unavailable),
                            )
                        }
                    }
                } catch (t: Throwable) {
                    Log.e(TAG, "Failed inside TextToSpeech OnInitListener", t)
                    _state.update {
                        it.copy(
                            isReady = false,
                            isUnavailable = true,
                            statusNotice = appContext.getString(R.string.tts_unavailable),
                        )
                    }
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to initialize TextToSpeech", t)
            _state.update {
                it.copy(
                    isReady = false,
                    isUnavailable = true,
                    statusNotice = appContext.getString(R.string.tts_unavailable),
                )
            }
        }
    }

    override fun speakParagraphs(paragraphs: List<String>, profile: BurmeseVoiceProfile) {
        speakParagraphsTuned(paragraphs, profile, speechRateMultiplier = 1.0f, pitchMultiplier = 1.0f)
    }

    override fun speakParagraphsTuned(
        paragraphs: List<String>,
        profile: BurmeseVoiceProfile,
        speechRateMultiplier: Float,
        pitchMultiplier: Float,
    ) {
        val cleaned = paragraphs
            .map { EdgeFreeTtsClient.normalizeSpeechTextForNaturalPronunciation(it).ifBlank { it.trim() } }
            .filter { it.isNotEmpty() }
        if (cleaned.isEmpty()) return

        val engine = tts
        if (engine == null || _state.value.isUnavailable) {
            _state.update {
                it.copy(statusNotice = appContext.getString(R.string.tts_unavailable))
            }
            return
        }
        if (!_state.value.isReady) {
            _state.update {
                it.copy(statusNotice = appContext.getString(R.string.tts_not_ready))
            }
            return
        }

        val engineVoices: Set<Voice> = runCatching { engine.voices.orEmpty() }.getOrDefault(emptySet())
        val descriptors = engineVoices.map { voice ->
            VoiceDescriptor(
                name = voice.name,
                language = voice.locale?.language.orEmpty(),
                isNetworkConnectionRequired = voice.isNetworkConnectionRequired,
                quality = voice.quality,
                features = voice.features.orEmpty(),
            )
        }
        val tuning = TtsVoiceSelector.selectTuning(descriptors, profile)
        if (!tuning.hasBurmeseVoice) {
            engine.stop()
            totalParagraphsCount = 0
            _state.update {
                it.copy(
                    isSpeaking = false,
                    activeParagraphIndex = null,
                    totalParagraphs = 0,
                    hasBurmeseVoice = false,
                    statusNotice = appContext.getString(R.string.tts_no_myanmar_pack),
                )
            }
            return
        }

        runCatching { engine.setLanguage(Locale.Builder().setLanguage("my").setRegion("MM").build()) }
        if (tuning.voiceName != null) {
            val matchedVoice = engineVoices.firstOrNull { it.name == tuning.voiceName }
            if (matchedVoice != null) {
                runCatching { engine.voice = matchedVoice }
            }
        }

        engine.setPitch((tuning.pitch * pitchMultiplier).coerceIn(0.50f, 1.60f))
        engine.setSpeechRate((tuning.speechRate * speechRateMultiplier).coerceIn(0.55f, 1.8f))

        totalParagraphsCount = cleaned.size
        _state.update {
            it.copy(
                isSpeaking = true,
                activeParagraphIndex = 0,
                totalParagraphs = cleaned.size,
                hasBurmeseVoice = true,
                statusNotice = null,
            )
        }

        engine.stop()
        var isFirstUtterance = true
        cleaned.forEachIndexed { index, paragraph ->
            val subChunks = EdgeFreeTtsClient.splitTextForFreeTts(paragraph, maxChars = 360)
                .ifEmpty { listOf(paragraph) }
            subChunks.forEachIndexed { subIdx, subText ->
                val queueMode = if (isFirstUtterance) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                isFirstUtterance = false
                val uttId = if (subChunks.size == 1) {
                    "para_$index"
                } else {
                    "para_${index}_${subIdx}_${subChunks.size}"
                }
                val params = Bundle().apply {
                    putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, uttId)
                }
                engine.speak(subText, queueMode, params, uttId)
            }
        }
    }

    override fun speakCueAligned(
        text: String,
        utteranceId: String,
        profile: BurmeseVoiceProfile,
        speechRateOverride: Float?,
        pitchMultiplier: Float,
    ) {
        val rawCleaned = text.trim()
        if (rawCleaned.isEmpty()) return
        val cleaned = EdgeFreeTtsClient.normalizeSpeechTextForNaturalPronunciation(rawCleaned)
            .ifBlank { rawCleaned }
        val engine = tts ?: return
        if (!_state.value.isReady || _state.value.isUnavailable) return

        val tuning = applyVoiceProfile(engine, profile)
        if (!tuning.hasBurmeseVoice) {
            _state.update {
                it.copy(
                    isSpeaking = false,
                    activeParagraphIndex = null,
                    hasBurmeseVoice = false,
                    statusNotice = appContext.getString(R.string.tts_no_myanmar_pack),
                )
            }
            return
        }
        val rate = (speechRateOverride ?: tuning.speechRate).coerceIn(0.65f, 1.55f)
        engine.setPitch((tuning.pitch * pitchMultiplier).coerceIn(0.50f, 1.60f))
        engine.setSpeechRate(rate)

        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
        }
        engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
    }

    override fun hasDistinctGenderVoice(profile: BurmeseVoiceProfile): Boolean {
        val engine = tts ?: return false
        val engineVoices: Set<Voice> = runCatching { engine.voices.orEmpty() }.getOrDefault(emptySet())
        val descriptors = engineVoices.map { voice ->
            VoiceDescriptor(
                name = voice.name,
                language = voice.locale?.language.orEmpty(),
                isNetworkConnectionRequired = voice.isNetworkConnectionRequired,
                quality = voice.quality,
                features = voice.features.orEmpty(),
            )
        }
        return TtsVoiceSelector.hasExplicitGenderVoice(descriptors, profile)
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
    ): File? = synthMutex.withLock {
        val rawCleaned = text.trim()
        if (rawCleaned.isEmpty()) return@withLock null
        val cleaned = EdgeFreeTtsClient.normalizeSpeechTextForNaturalPronunciation(rawCleaned)
            .ifBlank { rawCleaned }
        val engine = tts ?: return@withLock null
        if (!_state.value.isReady || _state.value.isUnavailable) return@withLock null

        val tuning = applyVoiceProfile(engine, profile)
        if (!tuning.hasBurmeseVoice) {
            _state.update {
                it.copy(
                    hasBurmeseVoice = false,
                    statusNotice = appContext.getString(R.string.tts_no_myanmar_pack),
                )
            }
            return@withLock null
        }
        engine.setPitch((tuning.pitch * pitchMultiplier).coerceIn(0.50f, 1.60f))
        engine.setSpeechRate((tuning.speechRate * speechRateMultiplier).coerceIn(0.55f, 1.8f))

        outFile.parentFile?.mkdirs()
        if (outFile.exists()) outFile.delete()

        val subChunks = EdgeFreeTtsClient.splitTextForFreeTts(cleaned, maxChars = 360)
            .ifEmpty { listOf(cleaned) }

        if (subChunks.size == 1) {
            return@withLock synthesizeSingleUtteranceToWav(
                engine = engine,
                text = subChunks[0],
                utteranceId = utteranceId,
                outFile = outFile,
            )
        }

        val tempParts = mutableListOf<File>()
        try {
            val partSamplesList = mutableListOf<ShortArray>()
            var lockedRate: Int? = null
            for ((idx, subText) in subChunks.withIndex()) {
                val partFile = File(outFile.parentFile ?: appContext.cacheDir, "${outFile.nameWithoutExtension}_p$idx.wav")
                tempParts += partFile
                val okFile = synthesizeSingleUtteranceToWav(
                    engine = engine,
                    text = subText,
                    utteranceId = "${utteranceId}_p$idx",
                    outFile = partFile,
                ) ?: return@withLock null
                val parsed = runCatching { PcmWavUtils.parseWavPcm(okFile.readBytes()) }.getOrNull()
                    ?.takeIf { it.samplesMono.isNotEmpty() } ?: return@withLock null
                val targetRate = lockedRate ?: parsed.sampleRate.also { lockedRate = it }
                val normalized = if (parsed.sampleRate != targetRate) {
                    PcmWavUtils.resampleAndTimeScaleMono(
                        samples = parsed.samplesMono,
                        srcRate = parsed.sampleRate,
                        dstRate = targetRate,
                        speedFactor = 1.0f,
                    )
                } else {
                    parsed.samplesMono
                }
                if (partSamplesList.isNotEmpty()) {
                    partSamplesList += ShortArray((targetRate * 70) / 1000)
                }
                partSamplesList += normalized
            }
            val finalRate = lockedRate ?: return@withLock null
            val merged = ShortArray(partSamplesList.sumOf { it.size })
            var cursor = 0
            partSamplesList.forEach { block ->
                block.copyInto(merged, destinationOffset = cursor)
                cursor += block.size
            }
            PcmWavUtils.writeWavFile(outFile, merged, finalRate)
            return@withLock if (outFile.exists() && outFile.length() > 44L) outFile else null
        } finally {
            tempParts.forEach { runCatching { it.delete() } }
        }
    }

    private suspend fun synthesizeSingleUtteranceToWav(
        engine: TextToSpeech,
        text: String,
        utteranceId: String,
        outFile: File,
    ): File? {
        if (outFile.exists()) outFile.delete()
        val deferred = CompletableDeferred<Boolean>()
        pendingSyntheses[utteranceId] = deferred

        val params = Bundle()
        val enqueueStatus = runCatching {
            engine.synthesizeToFile(text, params, outFile, utteranceId)
        }.getOrDefault(TextToSpeech.ERROR)

        if (enqueueStatus != TextToSpeech.SUCCESS) {
            pendingSyntheses.remove(utteranceId)
            return null
        }

        val completed = withTimeoutOrNull(25_000L) { deferred.await() } ?: false
        pendingSyntheses.remove(utteranceId)
        return if (completed && outFile.exists() && outFile.length() > 44L) outFile else null
    }

    private fun applyVoiceProfile(
        engine: TextToSpeech,
        profile: BurmeseVoiceProfile,
    ): SelectedVoiceTuning {
        val engineVoices: Set<Voice> = runCatching { engine.voices.orEmpty() }.getOrDefault(emptySet())
        val descriptors = engineVoices.map { voice ->
            VoiceDescriptor(
                name = voice.name,
                language = voice.locale?.language.orEmpty(),
                isNetworkConnectionRequired = voice.isNetworkConnectionRequired,
                quality = voice.quality,
                features = voice.features.orEmpty(),
            )
        }
        val tuning = TtsVoiceSelector.selectTuning(descriptors, profile)
        if (!tuning.hasBurmeseVoice) {
            return tuning
        }
        runCatching { engine.setLanguage(Locale.Builder().setLanguage("my").setRegion("MM").build()) }
        if (tuning.voiceName != null) {
            val matchedVoice = engineVoices.firstOrNull { it.name == tuning.voiceName }
            if (matchedVoice != null) {
                runCatching { engine.voice = matchedVoice }
            }
        }
        return tuning
    }

    override fun stop() {
        runCatching { tts?.stop() }
        pendingSyntheses.values.forEach { it.complete(false) }
        pendingSyntheses.clear()
        _state.update {
            it.copy(
                isSpeaking = false,
                activeParagraphIndex = null,
            )
        }
    }

    override fun shutdown() {
        pendingSyntheses.values.forEach { it.complete(false) }
        pendingSyntheses.clear()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }

    private fun hasAnyBurmeseVoice(engine: TextToSpeech): Boolean {
        val voices = runCatching { engine.voices.orEmpty() }.getOrDefault(emptySet())
        return voices.any {
            val lang = it.locale?.language.orEmpty()
            lang.equals("my", ignoreCase = true) ||
                lang.equals("mya", ignoreCase = true) ||
                lang.equals("bur", ignoreCase = true) ||
                it.name.startsWith("my-mm", ignoreCase = true) ||
                it.name.startsWith("my_mm", ignoreCase = true)
        }
    }

    private fun parseParagraphIndex(utteranceId: String?): Int? {
        if (utteranceId == null || !utteranceId.startsWith("para_")) return null
        val rest = utteranceId.removePrefix("para_")
        return rest.substringBefore('_').toIntOrNull()
    }

    private fun isFinalUtteranceForLastParagraph(utteranceId: String?): Boolean {
        if (utteranceId == null || !utteranceId.startsWith("para_")) return false
        val parts = utteranceId.removePrefix("para_").split('_')
        val paraIdx = parts.getOrNull(0)?.toIntOrNull() ?: return false
        if (paraIdx < totalParagraphsCount - 1) return false
        if (parts.size < 3) return true
        val subIdx = parts[1].toIntOrNull() ?: return true
        val subTotal = parts[2].toIntOrNull() ?: return true
        return subIdx >= subTotal - 1
    }
}
