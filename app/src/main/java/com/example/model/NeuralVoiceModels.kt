package com.example.model

enum class NeuralVoiceEngineType(
    val displayName: String,
    val badge: String,
    val requiresKey: Boolean,
) {
    DEVICE_TTS(
        displayName = "Device TTS",
        badge = "Offline • Free",
        requiresKey = false,
    ),
    AZURE_NEURAL_MM(
        displayName = "Azure Neural MM",
        badge = "မြန်မာ လူသံအစစ်",
        requiresKey = true,
    ),
    ELEVENLABS(
        displayName = "ElevenLabs",
        badge = "Ultra Human + Clone",
        requiresKey = true,
    ),
    FISH_AUDIO(
        displayName = "Fish Audio",
        badge = "Natural + Clone",
        requiresKey = true,
    ),
    OPENAI_TTS(
        displayName = "OpenAI 4o TTS",
        badge = "Acting Emotion",
        requiresKey = true,
    ),
}

enum class ElevenLabsModelOption(
    val modelId: String,
    val displayName: String,
) {
    FLASH_V2_5(
        modelId = "eleven_flash_v2_5",
        displayName = "Flash v2.5 (~75ms Fast)",
    ),
    MULTILINGUAL_V2(
        modelId = "eleven_multilingual_v2",
        displayName = "Multilingual v2 (Rich)",
    ),
}

data class NeuralVoicePreset(
    val id: String,
    val engine: NeuralVoiceEngineType,
    val label: String,
    val subtitle: String,
    val isFemale: Boolean,
    val voiceIdOrName: String,
)

data class ClonedVoiceEntry(
    val voiceId: String,
    val name: String,
    val provider: NeuralVoiceEngineType,
    val createdAtMs: Long = System.currentTimeMillis(),
)

sealed interface VoiceCloneUiState {
    data object Idle : VoiceCloneUiState
    data class Cloning(val statusLabel: String) : VoiceCloneUiState
    data class Success(val entry: ClonedVoiceEntry) : VoiceCloneUiState
    data class Error(val message: String) : VoiceCloneUiState
}

object NeuralVoicePresets {
    val all: List<NeuralVoicePreset> = listOf(
        // Azure Burmese Neural + Multilingual Cinema Narrators
        NeuralVoicePreset(
            id = "azure_mm_thiha",
            engine = NeuralVoiceEngineType.AZURE_NEURAL_MM,
            label = "Thiha Neural (MM)",
            subtitle = "မြန်မာ အမျိုးသား လူသံအစစ်",
            isFemale = false,
            voiceIdOrName = "my-MM-ThihaNeural",
        ),
        NeuralVoicePreset(
            id = "azure_mm_nilar",
            engine = NeuralVoiceEngineType.AZURE_NEURAL_MM,
            label = "Nilar Neural (MM)",
            subtitle = "မြန်မာ အမျိုးသမီး လူသံအစစ်",
            isFemale = true,
            voiceIdOrName = "my-MM-NilarNeural",
        ),
        NeuralVoicePreset(
            id = "azure_en_andrew",
            engine = NeuralVoiceEngineType.AZURE_NEURAL_MM,
            label = "Andrew Multilingual",
            subtitle = "Drama Recap Narrator (Male)",
            isFemale = false,
            voiceIdOrName = "en-US-AndrewMultilingualNeural",
        ),
        NeuralVoicePreset(
            id = "azure_en_ava",
            engine = NeuralVoiceEngineType.AZURE_NEURAL_MM,
            label = "Ava Multilingual",
            subtitle = "Warm Storyteller (Female)",
            isFemale = true,
            voiceIdOrName = "en-US-AvaMultilingualNeural",
        ),

        // ElevenLabs Human Voices
        NeuralVoicePreset(
            id = "el_adam",
            engine = NeuralVoiceEngineType.ELEVENLABS,
            label = "Adam (Cinema)",
            subtitle = "Deep Movie Recap Narrator",
            isFemale = false,
            voiceIdOrName = "pNInz6obpgDQGcFmaJgB",
        ),
        NeuralVoicePreset(
            id = "el_rachel",
            engine = NeuralVoiceEngineType.ELEVENLABS,
            label = "Rachel (Story)",
            subtitle = "Warm Natural Storyteller",
            isFemale = true,
            voiceIdOrName = "21m00Tcm4TlvDq8ikWAM",
        ),
        NeuralVoicePreset(
            id = "el_clyde",
            engine = NeuralVoiceEngineType.ELEVENLABS,
            label = "Clyde (Thriller)",
            subtitle = "Suspense & Mystery Voice",
            isFemale = false,
            voiceIdOrName = "2EiwWnXFnvU5JabPnv8n",
        ),
        NeuralVoicePreset(
            id = "el_sarah",
            engine = NeuralVoiceEngineType.ELEVENLABS,
            label = "Sarah (Soft)",
            subtitle = "Smooth Drama Recap",
            isFemale = true,
            voiceIdOrName = "EXAVITQu4vr4xnSDxMaL",
        ),

        // Fish Audio Presets
        NeuralVoicePreset(
            id = "fish_male_narrator",
            engine = NeuralVoiceEngineType.FISH_AUDIO,
            label = "Fish Narrator (M)",
            subtitle = "Fast Storyteller Voice",
            isFemale = false,
            voiceIdOrName = "7f92f8afb8ec43bf81429cc1c9199cb1",
        ),
        NeuralVoicePreset(
            id = "fish_female_narrator",
            engine = NeuralVoiceEngineType.FISH_AUDIO,
            label = "Fish Storyteller (F)",
            subtitle = "Expressive Female Voice",
            isFemale = true,
            voiceIdOrName = "54e3a85ac9594ffa83264bc8a42f0651",
        ),

        // OpenAI gpt-4o-mini-tts Acting Voices
        NeuralVoicePreset(
            id = "openai_onyx",
            engine = NeuralVoiceEngineType.OPENAI_TTS,
            label = "Onyx (Deep)",
            subtitle = "Cinematic Trailer Voice",
            isFemale = false,
            voiceIdOrName = "onyx",
        ),
        NeuralVoicePreset(
            id = "openai_nova",
            engine = NeuralVoiceEngineType.OPENAI_TTS,
            label = "Nova (Warm)",
            subtitle = "Engaging Recap Voice",
            isFemale = true,
            voiceIdOrName = "nova",
        ),
        NeuralVoicePreset(
            id = "openai_ash",
            engine = NeuralVoiceEngineType.OPENAI_TTS,
            label = "Ash (Dramatic)",
            subtitle = "Suspense Narration",
            isFemale = false,
            voiceIdOrName = "ash",
        ),
        NeuralVoicePreset(
            id = "openai_shimmer",
            engine = NeuralVoiceEngineType.OPENAI_TTS,
            label = "Shimmer (Clear)",
            subtitle = "Smooth Emotional Read",
            isFemale = true,
            voiceIdOrName = "shimmer",
        ),
    )

    fun presetsFor(engine: NeuralVoiceEngineType): List<NeuralVoicePreset> {
        return all.filter { it.engine == engine }
    }
}

data class NeuralVoiceConfig(
    val engine: NeuralVoiceEngineType = NeuralVoiceEngineType.DEVICE_TTS,
    val azureKey: String = "",
    val azureRegion: String = DEFAULT_AZURE_REGION,
    val azureVoiceName: String = DEFAULT_AZURE_VOICE_MALE,
    val elevenLabsKey: String = "",
    val elevenLabsModel: ElevenLabsModelOption = ElevenLabsModelOption.FLASH_V2_5,
    val elevenLabsVoiceId: String = DEFAULT_ELEVENLABS_VOICE_ID,
    val fishAudioKey: String = "",
    val fishReferenceId: String = DEFAULT_FISH_VOICE_ID,
    val openAiKey: String = "",
    val openAiVoice: String = DEFAULT_OPENAI_VOICE,
    val openAiActingStyle: String = DEFAULT_OPENAI_STYLE,
    val clonedVoices: List<ClonedVoiceEntry> = emptyList(),
    val autoFallbackToDevice: Boolean = true,
) {
    val hasAzureKey: Boolean
        get() = azureKey.isNotBlank() && azureRegion.isNotBlank()

    val hasElevenLabsKey: Boolean
        get() = elevenLabsKey.isNotBlank()

    val hasFishKey: Boolean
        get() = fishAudioKey.isNotBlank()

    val hasOpenAiKey: Boolean
        get() = openAiKey.isNotBlank()

    fun isEngineReady(target: NeuralVoiceEngineType): Boolean = when (target) {
        NeuralVoiceEngineType.DEVICE_TTS -> true
        NeuralVoiceEngineType.AZURE_NEURAL_MM -> hasAzureKey
        NeuralVoiceEngineType.ELEVENLABS -> hasElevenLabsKey
        NeuralVoiceEngineType.FISH_AUDIO -> hasFishKey
        NeuralVoiceEngineType.OPENAI_TTS -> hasOpenAiKey
    }

    fun activeVoiceLabel(profile: BurmeseVoiceProfile): String = when (engine) {
        NeuralVoiceEngineType.DEVICE_TTS -> "${profile.shortBurmeseName} (Device)"
        NeuralVoiceEngineType.AZURE_NEURAL_MM -> {
            NeuralVoicePresets.presetsFor(NeuralVoiceEngineType.AZURE_NEURAL_MM)
                .firstOrNull { it.voiceIdOrName == azureVoiceName }?.label ?: azureVoiceName
        }
        NeuralVoiceEngineType.ELEVENLABS -> {
            clonedVoices.firstOrNull { it.voiceId == elevenLabsVoiceId }?.name?.let { "$it (Clone)" }
                ?: NeuralVoicePresets.presetsFor(NeuralVoiceEngineType.ELEVENLABS)
                    .firstOrNull { it.voiceIdOrName == elevenLabsVoiceId }?.label
                ?: "ElevenLabs Voice"
        }
        NeuralVoiceEngineType.FISH_AUDIO -> {
            clonedVoices.firstOrNull { it.voiceId == fishReferenceId }?.name?.let { "$it (Fish Clone)" }
                ?: NeuralVoicePresets.presetsFor(NeuralVoiceEngineType.FISH_AUDIO)
                    .firstOrNull { it.voiceIdOrName == fishReferenceId }?.label
                ?: "Fish Custom Voice"
        }
        NeuralVoiceEngineType.OPENAI_TTS -> {
            NeuralVoicePresets.presetsFor(NeuralVoiceEngineType.OPENAI_TTS)
                .firstOrNull { it.voiceIdOrName == openAiVoice }?.label ?: openAiVoice
        }
    }

    companion object {
        const val DEFAULT_AZURE_REGION = "southeastasia"
        const val DEFAULT_AZURE_VOICE_MALE = "my-MM-ThihaNeural"
        const val DEFAULT_AZURE_VOICE_FEMALE = "my-MM-NilarNeural"
        const val DEFAULT_ELEVENLABS_VOICE_ID = "pNInz6obpgDQGcFmaJgB"
        const val DEFAULT_FISH_VOICE_ID = "7f92f8afb8ec43bf81429cc1c9199cb1"
        const val DEFAULT_OPENAI_VOICE = "onyx"
        const val DEFAULT_OPENAI_STYLE =
            "Speak like an engaging, cinematic movie recap storyteller with clear pacing and dramatic warmth."

        val AZURE_REGIONS: List<String> = listOf(
            "southeastasia",
            "eastasia",
            "eastus",
            "westus2",
            "westeurope",
        )
    }
}
