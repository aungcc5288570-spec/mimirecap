package com.example.data

import android.content.Context
import com.example.model.BurmeseVoiceProfile
import com.example.model.ClonedVoiceEntry
import com.example.model.ElevenLabsModelOption
import com.example.model.EmotionRealityPreset
import com.example.model.GeminiTtsModelOption
import com.example.model.NeuralVoiceConfig
import com.example.model.NeuralVoiceEngineType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface NeuralVoiceStore {
    val state: StateFlow<NeuralVoiceConfig>
    fun selectEngine(engine: NeuralVoiceEngineType)
    fun selectEdgeVoice(voiceName: String)
    fun selectNaraVoice(voiceId: String)
    fun updateReadyNaraVoices(voiceIds: Set<String>)
    fun syncFromProfile(profile: BurmeseVoiceProfile)
    fun syncGeminiApiKey(apiKey: String)
    fun selectGeminiTtsModel(model: GeminiTtsModelOption)
    fun selectGeminiVoice(voiceName: String)
    fun updateGeminiActingStyle(style: String)
    fun saveAzureCredentials(apiKey: String, region: String)
    fun clearAzureCredentials()
    fun selectAzureVoice(voiceName: String)
    fun saveElevenLabsKey(apiKey: String)
    fun clearElevenLabsKey()
    fun selectElevenLabsModel(model: ElevenLabsModelOption)
    fun selectElevenLabsVoice(voiceId: String)
    fun saveFishAudioCredentials(apiKey: String, referenceId: String)
    fun clearFishAudioCredentials()
    fun selectFishReferenceId(referenceId: String)
    fun saveOpenAiKey(apiKey: String)
    fun clearOpenAiKey()
    fun selectOpenAiVoice(voice: String)
    fun updateOpenAiActingStyle(style: String)
    fun addClonedVoice(entry: ClonedVoiceEntry, setActive: Boolean = true)
    fun removeClonedVoice(voiceId: String)
    fun setAutoFallbackToDevice(enabled: Boolean)
    fun setAutoLoudnessCompressorEnabled(enabled: Boolean)
    fun setCompressorStrength(strength: Float)
    fun setSoftDeEsserEnabled(enabled: Boolean)
    fun setDeEsserStrength(strength: Float)
    fun setVoiceRealityEnabled(enabled: Boolean)
    fun setBreathingRealism(realism: Float)
    fun setEmotionExpressiveness(expressiveness: Float)
    fun selectEmotionPreset(preset: EmotionRealityPreset)
}

object ClonedVoiceSerializer {
    fun serialize(entries: List<ClonedVoiceEntry>): String {
        return entries.joinToString(separator = "\n") { entry ->
            val safeName = entry.name.replace("|", " ").replace("\n", " ").trim()
            val safeId = entry.voiceId.replace("|", "").replace("\n", "").trim()
            "${entry.provider.name}|$safeId|$safeName|${entry.createdAtMs}"
        }
    }

    fun deserialize(raw: String): List<ClonedVoiceEntry> {
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { line ->
                val parts = line.split("|")
                if (parts.size < 3) return@mapNotNull null
                val provider = runCatching { NeuralVoiceEngineType.valueOf(parts[0]) }.getOrNull()
                    ?: return@mapNotNull null
                val id = parts[1].trim()
                val name = parts[2].trim()
                if (id.isEmpty() || name.isEmpty()) return@mapNotNull null
                val created = parts.getOrNull(3)?.toLongOrNull() ?: 0L
                ClonedVoiceEntry(
                    voiceId = id,
                    name = name,
                    provider = provider,
                    createdAtMs = created,
                )
            }
            .toList()
    }
}

class SharedPreferencesNeuralVoiceStore(
    context: Context,
) : NeuralVoiceStore {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    private var syncedGeminiApiKey: String = ""
    private var syncedReadyNaraVoices: Set<String> = emptySet()

    private val _state = MutableStateFlow(loadConfig())
    override val state: StateFlow<NeuralVoiceConfig> = _state.asStateFlow()

    override fun selectEngine(engine: NeuralVoiceEngineType) {
        prefs.edit().putString(KEY_ENGINE, engine.name).apply()
        _state.value = loadConfig()
    }

    override fun selectEdgeVoice(voiceName: String) {
        val cleaned = voiceName.trim()
        if (cleaned.isEmpty()) return
        prefs.edit().putString(KEY_EDGE_VOICE, cleaned).apply()
        _state.value = loadConfig()
    }

    override fun selectNaraVoice(voiceId: String) {
        val cleaned = voiceId.trim().lowercase(java.util.Locale.US)
        if (cleaned.isEmpty()) return
        prefs.edit().putString(KEY_NARA_VOICE, cleaned).apply()
        _state.value = loadConfig()
    }

    override fun updateReadyNaraVoices(voiceIds: Set<String>) {
        val cleanSet = voiceIds.map { it.trim().lowercase(java.util.Locale.US) }
            .filter { it.isNotEmpty() }
            .toSet()
        if (cleanSet == syncedReadyNaraVoices) return
        syncedReadyNaraVoices = cleanSet
        _state.value = loadConfig()
    }

    override fun syncFromProfile(profile: BurmeseVoiceProfile) {
        val editor = prefs.edit()
        var changed = false
        val targetFemale = (profile == BurmeseVoiceProfile.NILA)

        fun isVoiceFemale(engine: NeuralVoiceEngineType, voiceId: String): Boolean {
            return com.example.model.NeuralVoicePresets.isFemaleVoice(engine, voiceId, fallbackIsFemale = targetFemale)
        }

        val currentEdge = prefs.safeString(KEY_EDGE_VOICE, NeuralVoiceConfig.DEFAULT_EDGE_VOICE_MALE).orEmpty()
        val isLegacyPersona = currentEdge.contains('#') && !currentEdge.contains("#freeclone_", ignoreCase = true)
        if (currentEdge.isBlank() || isLegacyPersona || isVoiceFemale(NeuralVoiceEngineType.EDGE_TTS, currentEdge) != targetFemale) {
            val mappedEdge = com.example.model.NeuralVoicePresets.defaultVoiceFor(NeuralVoiceEngineType.EDGE_TTS, profile)
            editor.putString(KEY_EDGE_VOICE, mappedEdge)
            changed = true
        }

        val currentAzure = prefs.safeString(KEY_AZURE_VOICE, NeuralVoiceConfig.DEFAULT_AZURE_VOICE_MALE).orEmpty()
        if (currentAzure.isBlank() || isVoiceFemale(NeuralVoiceEngineType.AZURE_NEURAL_MM, currentAzure) != targetFemale) {
            val mappedAzure = com.example.model.NeuralVoicePresets.defaultVoiceFor(NeuralVoiceEngineType.AZURE_NEURAL_MM, profile)
            editor.putString(KEY_AZURE_VOICE, mappedAzure)
            changed = true
        }

        val currentGemini = prefs.safeString(KEY_GEMINI_VOICE, NeuralVoiceConfig.DEFAULT_GEMINI_VOICE).orEmpty()
        if (currentGemini.isBlank() || isVoiceFemale(NeuralVoiceEngineType.GEMINI_TTS, currentGemini) != targetFemale) {
            val mappedGemini = com.example.model.NeuralVoicePresets.defaultVoiceFor(NeuralVoiceEngineType.GEMINI_TTS, profile)
            editor.putString(KEY_GEMINI_VOICE, mappedGemini)
            changed = true
        }

        val currentEleven = prefs.safeString(KEY_ELEVENLABS_VOICE, NeuralVoiceConfig.DEFAULT_ELEVENLABS_VOICE_ID).orEmpty()
        val elevenPreset = com.example.model.NeuralVoicePresets.findPreset(NeuralVoiceEngineType.ELEVENLABS, currentEleven)
        if (elevenPreset != null && elevenPreset.isFemale != targetFemale) {
            val mappedEleven = com.example.model.NeuralVoicePresets.defaultVoiceFor(NeuralVoiceEngineType.ELEVENLABS, profile)
            editor.putString(KEY_ELEVENLABS_VOICE, mappedEleven)
            changed = true
        }

        val currentFish = prefs.safeString(KEY_FISH_REF_ID, NeuralVoiceConfig.DEFAULT_FISH_VOICE_ID).orEmpty()
        val fishPreset = com.example.model.NeuralVoicePresets.findPreset(NeuralVoiceEngineType.FISH_AUDIO, currentFish)
        if (fishPreset != null && fishPreset.isFemale != targetFemale) {
            val mappedFish = com.example.model.NeuralVoicePresets.defaultVoiceFor(NeuralVoiceEngineType.FISH_AUDIO, profile)
            editor.putString(KEY_FISH_REF_ID, mappedFish)
            changed = true
        }

        val currentOpenAi = prefs.safeString(KEY_OPENAI_VOICE, NeuralVoiceConfig.DEFAULT_OPENAI_VOICE).orEmpty()
        if (currentOpenAi.isBlank() || isVoiceFemale(NeuralVoiceEngineType.OPENAI_TTS, currentOpenAi) != targetFemale) {
            val mappedOpenAi = com.example.model.NeuralVoicePresets.defaultVoiceFor(NeuralVoiceEngineType.OPENAI_TTS, profile)
            editor.putString(KEY_OPENAI_VOICE, mappedOpenAi)
            changed = true
        }

        val currentNara = prefs.safeString(KEY_NARA_VOICE, NeuralVoiceConfig.DEFAULT_NARA_VOICE_FEMALE).orEmpty()
        if (currentNara.isBlank() || isVoiceFemale(NeuralVoiceEngineType.NARA_MINI, currentNara) != targetFemale) {
            val mappedNara = com.example.model.NeuralVoicePresets.defaultVoiceFor(NeuralVoiceEngineType.NARA_MINI, profile)
            editor.putString(KEY_NARA_VOICE, mappedNara)
            changed = true
        }

        if (changed) {
            editor.apply()
            _state.value = loadConfig()
        }
    }

    override fun syncGeminiApiKey(apiKey: String) {
        val cleaned = apiKey.trim()
        if (cleaned == syncedGeminiApiKey) return
        syncedGeminiApiKey = cleaned
        _state.value = loadConfig()
    }

    override fun selectGeminiTtsModel(model: GeminiTtsModelOption) {
        prefs.edit().putString(KEY_GEMINI_TTS_MODEL, model.name).apply()
        _state.value = loadConfig()
    }

    override fun selectGeminiVoice(voiceName: String) {
        val cleaned = voiceName.trim()
        if (cleaned.isEmpty()) return
        prefs.edit().putString(KEY_GEMINI_VOICE, cleaned).apply()
        _state.value = loadConfig()
    }

    override fun updateGeminiActingStyle(style: String) {
        prefs.edit().putString(KEY_GEMINI_STYLE, style.trim()).apply()
        _state.value = loadConfig()
    }

    override fun saveAzureCredentials(apiKey: String, region: String) {
        val cleanedKey = apiKey.trim()
        val cleanedRegion = region.trim().ifBlank { NeuralVoiceConfig.DEFAULT_AZURE_REGION }
        prefs.edit()
            .putString(KEY_AZURE_KEY, cleanedKey)
            .putString(KEY_AZURE_REGION, cleanedRegion)
            .apply()
        _state.value = loadConfig()
    }

    override fun clearAzureCredentials() {
        prefs.edit()
            .remove(KEY_AZURE_KEY)
            .apply()
        _state.value = loadConfig()
    }

    override fun selectAzureVoice(voiceName: String) {
        val cleaned = voiceName.trim()
        if (cleaned.isEmpty()) return
        prefs.edit().putString(KEY_AZURE_VOICE, cleaned).apply()
        _state.value = loadConfig()
    }

    override fun saveElevenLabsKey(apiKey: String) {
        val cleaned = apiKey.trim()
        if (cleaned.isEmpty()) {
            clearElevenLabsKey()
            return
        }
        prefs.edit().putString(KEY_ELEVENLABS_KEY, cleaned).apply()
        _state.value = loadConfig()
    }

    override fun clearElevenLabsKey() {
        prefs.edit().remove(KEY_ELEVENLABS_KEY).apply()
        _state.value = loadConfig()
    }

    override fun selectElevenLabsModel(model: ElevenLabsModelOption) {
        prefs.edit().putString(KEY_ELEVENLABS_MODEL, model.name).apply()
        _state.value = loadConfig()
    }

    override fun selectElevenLabsVoice(voiceId: String) {
        val cleaned = voiceId.trim()
        if (cleaned.isEmpty()) return
        prefs.edit().putString(KEY_ELEVENLABS_VOICE, cleaned).apply()
        _state.value = loadConfig()
    }

    override fun saveFishAudioCredentials(apiKey: String, referenceId: String) {
        val cleanedKey = apiKey.trim()
        val cleanedRef = referenceId.trim().ifBlank { NeuralVoiceConfig.DEFAULT_FISH_VOICE_ID }
        prefs.edit()
            .putString(KEY_FISH_KEY, cleanedKey)
            .putString(KEY_FISH_REF_ID, cleanedRef)
            .apply()
        _state.value = loadConfig()
    }

    override fun clearFishAudioCredentials() {
        prefs.edit().remove(KEY_FISH_KEY).apply()
        _state.value = loadConfig()
    }

    override fun selectFishReferenceId(referenceId: String) {
        val cleaned = referenceId.trim().ifBlank { NeuralVoiceConfig.DEFAULT_FISH_VOICE_ID }
        prefs.edit().putString(KEY_FISH_REF_ID, cleaned).apply()
        _state.value = loadConfig()
    }

    override fun saveOpenAiKey(apiKey: String) {
        val cleaned = apiKey.trim()
        if (cleaned.isEmpty()) {
            clearOpenAiKey()
            return
        }
        prefs.edit().putString(KEY_OPENAI_KEY, cleaned).apply()
        _state.value = loadConfig()
    }

    override fun clearOpenAiKey() {
        prefs.edit().remove(KEY_OPENAI_KEY).apply()
        _state.value = loadConfig()
    }

    override fun selectOpenAiVoice(voice: String) {
        val cleaned = voice.trim()
        if (cleaned.isEmpty()) return
        prefs.edit().putString(KEY_OPENAI_VOICE, cleaned).apply()
        _state.value = loadConfig()
    }

    override fun updateOpenAiActingStyle(style: String) {
        prefs.edit().putString(KEY_OPENAI_STYLE, style.trim()).apply()
        _state.value = loadConfig()
    }

    override fun addClonedVoice(entry: ClonedVoiceEntry, setActive: Boolean) {
        val existing = _state.value.clonedVoices.filterNot {
            it.voiceId == entry.voiceId && it.provider == entry.provider
        }
        val updated = listOf(entry) + existing
        val editor = prefs.edit().putString(KEY_CLONED_VOICES, ClonedVoiceSerializer.serialize(updated))
        if (setActive) {
            when (entry.provider) {
                NeuralVoiceEngineType.EDGE_TTS -> {
                    editor.putString(KEY_EDGE_VOICE, entry.voiceId)
                    editor.putString(KEY_ENGINE, NeuralVoiceEngineType.EDGE_TTS.name)
                }
                NeuralVoiceEngineType.ELEVENLABS -> {
                    editor.putString(KEY_ELEVENLABS_VOICE, entry.voiceId)
                    editor.putString(KEY_ENGINE, NeuralVoiceEngineType.ELEVENLABS.name)
                }
                NeuralVoiceEngineType.FISH_AUDIO -> {
                    editor.putString(KEY_FISH_REF_ID, entry.voiceId)
                    editor.putString(KEY_ENGINE, NeuralVoiceEngineType.FISH_AUDIO.name)
                }
                else -> Unit
            }
        }
        editor.apply()
        _state.value = loadConfig()
    }

    override fun removeClonedVoice(voiceId: String) {
        val updated = _state.value.clonedVoices.filterNot { it.voiceId == voiceId }
        val editor = prefs.edit().putString(KEY_CLONED_VOICES, ClonedVoiceSerializer.serialize(updated))
        if (_state.value.edgeVoiceName == voiceId) {
            val fallbackEdge = if (EdgeFreeTtsClient.isLikelyFemaleVoiceName(voiceId)) {
                NeuralVoiceConfig.DEFAULT_EDGE_VOICE_FEMALE
            } else {
                NeuralVoiceConfig.DEFAULT_EDGE_VOICE_MALE
            }
            editor.putString(KEY_EDGE_VOICE, fallbackEdge)
        }
        if (_state.value.elevenLabsVoiceId == voiceId) {
            editor.putString(KEY_ELEVENLABS_VOICE, NeuralVoiceConfig.DEFAULT_ELEVENLABS_VOICE_ID)
        }
        if (_state.value.fishReferenceId == voiceId) {
            editor.putString(KEY_FISH_REF_ID, NeuralVoiceConfig.DEFAULT_FISH_VOICE_ID)
        }
        editor.apply()
        _state.value = loadConfig()
    }

    override fun setAutoFallbackToDevice(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_FALLBACK, enabled).apply()
        _state.value = loadConfig()
    }

    override fun setAutoLoudnessCompressorEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_LOUDNESS_COMPRESSOR, enabled).apply()
        _state.value = loadConfig()
    }

    override fun setCompressorStrength(strength: Float) {
        prefs.edit().putFloat(KEY_COMPRESSOR_STRENGTH, strength.coerceIn(0.15f, 1.0f)).apply()
        _state.value = loadConfig()
    }

    override fun setSoftDeEsserEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOFT_DEESSER, enabled).apply()
        _state.value = loadConfig()
    }

    override fun setDeEsserStrength(strength: Float) {
        prefs.edit().putFloat(KEY_DEESSER_STRENGTH, strength.coerceIn(0.15f, 1.0f)).apply()
        _state.value = loadConfig()
    }

    override fun setVoiceRealityEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VOICE_REALITY, enabled).apply()
        _state.value = loadConfig()
    }

    override fun setBreathingRealism(realism: Float) {
        prefs.edit().putFloat(KEY_BREATHING_REALISM, realism.coerceIn(0f, 1.0f)).apply()
        _state.value = loadConfig()
    }

    override fun setEmotionExpressiveness(expressiveness: Float) {
        prefs.edit().putFloat(KEY_EMOTION_EXPRESSIVENESS, expressiveness.coerceIn(0f, 1.0f)).apply()
        _state.value = loadConfig()
    }

    override fun selectEmotionPreset(preset: EmotionRealityPreset) {
        prefs.edit().putString(KEY_EMOTION_PRESET, preset.name).apply()
        _state.value = loadConfig()
    }

    private fun loadConfig(): NeuralVoiceConfig {
        val rawEngine = prefs.safeString(KEY_ENGINE, null)
            ?.let { runCatching { NeuralVoiceEngineType.valueOf(it) }.getOrNull() }
            ?: NeuralVoiceEngineType.EDGE_TTS

        val geminiModel = prefs.safeString(KEY_GEMINI_TTS_MODEL, null)
            ?.let { runCatching { GeminiTtsModelOption.valueOf(it) }.getOrNull() }
            ?: GeminiTtsModelOption.FLASH_2_5_TTS

        val elevenModel = prefs.safeString(KEY_ELEVENLABS_MODEL, null)
            ?.let { runCatching { ElevenLabsModelOption.valueOf(it) }.getOrNull() }
            ?: ElevenLabsModelOption.ELEVEN_V4

        val savedEdge = prefs.safeString(KEY_EDGE_VOICE, NeuralVoiceConfig.DEFAULT_EDGE_VOICE_MALE)
            .orEmpty().trim()
        val cleanEdge = if (savedEdge.startsWith("my-MM", ignoreCase = true)) {
            savedEdge
        } else if (EdgeFreeTtsClient.isLikelyFemaleVoiceName(savedEdge)) {
            NeuralVoiceConfig.DEFAULT_EDGE_VOICE_FEMALE
        } else {
            NeuralVoiceConfig.DEFAULT_EDGE_VOICE_MALE
        }

        val savedAzure = prefs.safeString(KEY_AZURE_VOICE, NeuralVoiceConfig.DEFAULT_AZURE_VOICE_MALE)
            .orEmpty().trim()
        val cleanAzure = if (savedAzure.startsWith("my-MM", ignoreCase = true)) {
            savedAzure
        } else if (EdgeFreeTtsClient.isLikelyFemaleVoiceName(savedAzure)) {
            NeuralVoiceConfig.DEFAULT_AZURE_VOICE_FEMALE
        } else {
            NeuralVoiceConfig.DEFAULT_AZURE_VOICE_MALE
        }

        val savedGeminiStyle = prefs.safeString(KEY_GEMINI_STYLE, NeuralVoiceConfig.DEFAULT_GEMINI_STYLE)
            .orEmpty().trim()
        val cleanGeminiStyle = if (savedGeminiStyle.equals(
                "Narrate in natural, expressive Burmese movie recap style with engaging pacing and clear emotion.",
                ignoreCase = true,
            )
        ) {
            ""
        } else {
            savedGeminiStyle
        }

        val savedNara = prefs.safeString(KEY_NARA_VOICE, NeuralVoiceConfig.DEFAULT_NARA_VOICE_FEMALE)
            .orEmpty().trim().ifBlank { NeuralVoiceConfig.DEFAULT_NARA_VOICE_FEMALE }

        val azureKey = prefs.safeString(KEY_AZURE_KEY, "").orEmpty().trim()
        val azureRegion = prefs.safeString(KEY_AZURE_REGION, NeuralVoiceConfig.DEFAULT_AZURE_REGION)
            .orEmpty().trim().ifBlank { NeuralVoiceConfig.DEFAULT_AZURE_REGION }
        val elevenKey = prefs.safeString(KEY_ELEVENLABS_KEY, "").orEmpty().trim()
        val fishKey = prefs.safeString(KEY_FISH_KEY, "").orEmpty().trim()
        val openAiKey = prefs.safeString(KEY_OPENAI_KEY, "").orEmpty().trim()

        val engine = when (rawEngine) {
            NeuralVoiceEngineType.EDGE_TTS -> NeuralVoiceEngineType.EDGE_TTS
            NeuralVoiceEngineType.GEMINI_TTS,
            NeuralVoiceEngineType.DEVICE_TTS -> NeuralVoiceEngineType.EDGE_TTS
            NeuralVoiceEngineType.NARA_MINI -> if (syncedReadyNaraVoices.isNotEmpty()) rawEngine else NeuralVoiceEngineType.EDGE_TTS
            NeuralVoiceEngineType.AZURE_NEURAL_MM -> if (azureKey.isNotBlank() && azureRegion.isNotBlank()) rawEngine else NeuralVoiceEngineType.EDGE_TTS
            NeuralVoiceEngineType.ELEVENLABS -> if (elevenKey.isNotBlank()) rawEngine else NeuralVoiceEngineType.EDGE_TTS
            NeuralVoiceEngineType.FISH_AUDIO -> if (fishKey.isNotBlank()) rawEngine else NeuralVoiceEngineType.EDGE_TTS
            NeuralVoiceEngineType.OPENAI_TTS -> if (openAiKey.isNotBlank()) rawEngine else NeuralVoiceEngineType.EDGE_TTS
        }

        return NeuralVoiceConfig(
            engine = engine,
            edgeVoiceName = cleanEdge,
            naraVoiceId = savedNara,
            readyNaraVoices = syncedReadyNaraVoices,
            geminiApiKey = syncedGeminiApiKey,
            geminiTtsModel = geminiModel,
            geminiVoiceName = prefs.safeString(KEY_GEMINI_VOICE, NeuralVoiceConfig.DEFAULT_GEMINI_VOICE)
                .orEmpty().trim().ifBlank { NeuralVoiceConfig.DEFAULT_GEMINI_VOICE },
            geminiActingStyle = cleanGeminiStyle,
            azureKey = azureKey,
            azureRegion = azureRegion,
            azureVoiceName = cleanAzure,
            elevenLabsKey = elevenKey,
            elevenLabsModel = elevenModel,
            elevenLabsVoiceId = prefs.safeString(KEY_ELEVENLABS_VOICE, NeuralVoiceConfig.DEFAULT_ELEVENLABS_VOICE_ID)
                .orEmpty().trim().ifBlank { NeuralVoiceConfig.DEFAULT_ELEVENLABS_VOICE_ID },
            fishAudioKey = fishKey,
            fishReferenceId = prefs.safeString(KEY_FISH_REF_ID, NeuralVoiceConfig.DEFAULT_FISH_VOICE_ID)
                .orEmpty().trim().ifBlank { NeuralVoiceConfig.DEFAULT_FISH_VOICE_ID },
            openAiKey = openAiKey,
            openAiVoice = prefs.safeString(KEY_OPENAI_VOICE, NeuralVoiceConfig.DEFAULT_OPENAI_VOICE)
                .orEmpty().trim().ifBlank { NeuralVoiceConfig.DEFAULT_OPENAI_VOICE },
            openAiActingStyle = prefs.safeString(KEY_OPENAI_STYLE, NeuralVoiceConfig.DEFAULT_OPENAI_STYLE)
                .orEmpty().trim().ifBlank { NeuralVoiceConfig.DEFAULT_OPENAI_STYLE },
            clonedVoices = ClonedVoiceSerializer.deserialize(prefs.safeString(KEY_CLONED_VOICES, "").orEmpty()),
            autoFallbackToDevice = prefs.safeBoolean(KEY_AUTO_FALLBACK, true),
            autoLoudnessCompressorEnabled = prefs.safeBoolean(KEY_AUTO_LOUDNESS_COMPRESSOR, true),
            compressorStrength = prefs.safeFloat(KEY_COMPRESSOR_STRENGTH, 0.65f).coerceIn(0.15f, 1.0f),
            softDeEsserEnabled = prefs.safeBoolean(KEY_SOFT_DEESSER, true),
            deEsserStrength = prefs.safeFloat(KEY_DEESSER_STRENGTH, 0.65f).coerceIn(0.15f, 1.0f),
            voiceRealityEnabled = prefs.safeBoolean(KEY_VOICE_REALITY, true),
            breathingRealism = prefs.safeFloat(KEY_BREATHING_REALISM, 0.55f).coerceIn(0f, 1.0f),
            emotionExpressiveness = prefs.safeFloat(KEY_EMOTION_EXPRESSIVENESS, 0.70f).coerceIn(0f, 1.0f),
            emotionPreset = prefs.safeString(KEY_EMOTION_PRESET, null)
                ?.let { runCatching { EmotionRealityPreset.valueOf(it) }.getOrNull() }
                ?: EmotionRealityPreset.AUTO_SCENE_AWARE,
        )
    }

    companion object {
        private const val PREFS_NAME = "mini_recap_neural_voice_prefs"
        private const val KEY_ENGINE = "nv_engine"
        private const val KEY_EDGE_VOICE = "nv_edge_voice"
        private const val KEY_NARA_VOICE = "nv_nara_voice"
        private const val KEY_GEMINI_TTS_MODEL = "nv_gemini_tts_model"
        private const val KEY_GEMINI_VOICE = "nv_gemini_voice"
        private const val KEY_GEMINI_STYLE = "nv_gemini_style"
        private const val KEY_AZURE_KEY = "nv_azure_key"
        private const val KEY_AZURE_REGION = "nv_azure_region"
        private const val KEY_AZURE_VOICE = "nv_azure_voice"
        private const val KEY_ELEVENLABS_KEY = "nv_el_key"
        private const val KEY_ELEVENLABS_MODEL = "nv_el_model"
        private const val KEY_ELEVENLABS_VOICE = "nv_el_voice"
        private const val KEY_FISH_KEY = "nv_fish_key"
        private const val KEY_FISH_REF_ID = "nv_fish_ref"
        private const val KEY_OPENAI_KEY = "nv_openai_key"
        private const val KEY_OPENAI_VOICE = "nv_openai_voice"
        private const val KEY_OPENAI_STYLE = "nv_openai_style"
        private const val KEY_CLONED_VOICES = "nv_cloned_voices"
        private const val KEY_AUTO_FALLBACK = "nv_auto_fallback"
        private const val KEY_AUTO_LOUDNESS_COMPRESSOR = "nv_auto_loudness_compressor"
        private const val KEY_COMPRESSOR_STRENGTH = "nv_compressor_strength"
        private const val KEY_SOFT_DEESSER = "nv_soft_deesser"
        private const val KEY_DEESSER_STRENGTH = "nv_deesser_strength"
        private const val KEY_VOICE_REALITY = "nv_voice_reality"
        private const val KEY_BREATHING_REALISM = "nv_breathing_realism"
        private const val KEY_EMOTION_EXPRESSIVENESS = "nv_emotion_expressiveness"
        private const val KEY_EMOTION_PRESET = "nv_emotion_preset"
    }
}
