package com.example.model

enum class NeuralVoiceEngineType(
    val displayName: String,
    val badge: String,
    val requiresKey: Boolean,
) {
    EDGE_TTS(
        displayName = "Edge Free Neural",
        badge = "Free • No API Key",
        requiresKey = false,
    ),
    DEVICE_TTS(
        displayName = "Device TTS",
        badge = "Offline • Free",
        requiresKey = false,
    ),
    GEMINI_TTS(
        displayName = "Gemini Native AI",
        badge = "Expressive • Uses Gemini Key",
        requiresKey = true,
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

enum class GeminiTtsModelOption(
    val modelId: String,
    val displayName: String,
) {
    FLASH_2_5_TTS(
        modelId = "gemini-2.5-flash-preview-tts",
        displayName = "Gemini 2.5 Flash TTS (Fast)",
    ),
    PRO_2_5_TTS(
        modelId = "gemini-2.5-pro-preview-tts",
        displayName = "Gemini 2.5 Pro TTS (Studio)",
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
        // Edge Free Neural Voices (Zero API Key Required — Burmese + Global Voices)
        NeuralVoicePreset(
            id = "edge_mm_thiha",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "Thiha Neural (MM Free)",
            subtitle = "မြန်မာ အမျိုးသား Neural အသံ (Free)",
            isFemale = false,
            voiceIdOrName = "my-MM-ThihaNeural",
        ),
        NeuralVoicePreset(
            id = "edge_mm_nilar",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "Nilar Neural (MM Free)",
            subtitle = "မြန်မာ အမျိုးသမီး Neural အသံ (Free)",
            isFemale = true,
            voiceIdOrName = "my-MM-NilarNeural",
        ),
        NeuralVoicePreset(
            id = "edge_en_andrew",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "Andrew Multilingual",
            subtitle = "Warm Cinema Recap (Free)",
            isFemale = false,
            voiceIdOrName = "en-US-AndrewMultilingualNeural",
        ),
        NeuralVoicePreset(
            id = "edge_en_ava",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "Ava Multilingual",
            subtitle = "Expressive Storyteller (Free)",
            isFemale = true,
            voiceIdOrName = "en-US-AvaMultilingualNeural",
        ),
        NeuralVoicePreset(
            id = "edge_en_brian",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "Brian Multilingual",
            subtitle = "Deep Documentary & Trailer (Free)",
            isFemale = false,
            voiceIdOrName = "en-US-BrianMultilingualNeural",
        ),
        NeuralVoicePreset(
            id = "edge_en_emma",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "Emma Multilingual",
            subtitle = "Smooth Bright Narrator (Free)",
            isFemale = true,
            voiceIdOrName = "en-US-EmmaMultilingualNeural",
        ),
        NeuralVoicePreset(
            id = "edge_en_guy",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "Guy (US Male)",
            subtitle = "Punchy News & Recap (Free)",
            isFemale = false,
            voiceIdOrName = "en-US-GuyNeural",
        ),
        NeuralVoicePreset(
            id = "edge_en_jenny",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "Jenny (US Female)",
            subtitle = "Clear Conversational (Free)",
            isFemale = true,
            voiceIdOrName = "en-US-JennyNeural",
        ),
        NeuralVoicePreset(
            id = "edge_gb_ryan",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "Ryan (UK Male)",
            subtitle = "Crisp British Narrator (Free)",
            isFemale = false,
            voiceIdOrName = "en-GB-RyanNeural",
        ),
        NeuralVoicePreset(
            id = "edge_gb_sonia",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "Sonia (UK Female)",
            subtitle = "Smooth British Storyteller (Free)",
            isFemale = true,
            voiceIdOrName = "en-GB-SoniaNeural",
        ),
        NeuralVoicePreset(
            id = "edge_th_niwat",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "Niwat (Thai M)",
            subtitle = "Thai Drama Recap (Free)",
            isFemale = false,
            voiceIdOrName = "th-TH-NiwatNeural",
        ),
        NeuralVoicePreset(
            id = "edge_th_premwadee",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "Premwadee (Thai F)",
            subtitle = "Thai Soft Narrator (Free)",
            isFemale = true,
            voiceIdOrName = "th-TH-PremwadeeNeural",
        ),
        NeuralVoicePreset(
            id = "edge_ja_keita",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "Keita (Japanese M)",
            subtitle = "Anime & J-Drama Recap (Free)",
            isFemale = false,
            voiceIdOrName = "ja-JP-KeitaNeural",
        ),
        NeuralVoicePreset(
            id = "edge_ja_nanami",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "Nanami (Japanese F)",
            subtitle = "Bright Anime Storyteller (Free)",
            isFemale = true,
            voiceIdOrName = "ja-JP-NanamiNeural",
        ),
        NeuralVoicePreset(
            id = "edge_ko_injoon",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "InJoon (Korean M)",
            subtitle = "K-Drama Thriller Voice (Free)",
            isFemale = false,
            voiceIdOrName = "ko-KR-InJoonNeural",
        ),
        NeuralVoicePreset(
            id = "edge_ko_sunhi",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "SunHi (Korean F)",
            subtitle = "Warm K-Drama Narrator (Free)",
            isFemale = true,
            voiceIdOrName = "ko-KR-SunHiNeural",
        ),
        NeuralVoicePreset(
            id = "edge_zh_yunxi",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "Yunxi (Chinese M)",
            subtitle = "C-Drama Recap Voice (Free)",
            isFemale = false,
            voiceIdOrName = "zh-CN-YunxiNeural",
        ),
        NeuralVoicePreset(
            id = "edge_zh_xiaoxiao",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "Xiaoxiao (Chinese F)",
            subtitle = "Expressive C-Drama (Free)",
            isFemale = true,
            voiceIdOrName = "zh-CN-XiaoxiaoNeural",
        ),

        // Gemini Native AI Voices (2.5 Flash / Pro TTS)
        NeuralVoicePreset(
            id = "gemini_charon",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Charon (Cinema)",
            subtitle = "Deep Informative Thriller Narrator",
            isFemale = false,
            voiceIdOrName = "Charon",
        ),
        NeuralVoicePreset(
            id = "gemini_enceladus",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Enceladus (Drama)",
            subtitle = "Breathy Intense Storyteller",
            isFemale = false,
            voiceIdOrName = "Enceladus",
        ),
        NeuralVoicePreset(
            id = "gemini_fenrir",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Fenrir (Action)",
            subtitle = "Bold Punchy Action & Anime Recap",
            isFemale = false,
            voiceIdOrName = "Fenrir",
        ),
        NeuralVoicePreset(
            id = "gemini_puck",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Puck (Upbeat)",
            subtitle = "Lively Energetic Hook Narrator",
            isFemale = false,
            voiceIdOrName = "Puck",
        ),
        NeuralVoicePreset(
            id = "gemini_kore",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Kore (Firm Female)",
            subtitle = "Clear Confident Recap Narrator",
            isFemale = true,
            voiceIdOrName = "Kore",
        ),
        NeuralVoicePreset(
            id = "gemini_zephyr",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Zephyr (Bright)",
            subtitle = "Modern K-Drama & Series Voice",
            isFemale = true,
            voiceIdOrName = "Zephyr",
        ),
        NeuralVoicePreset(
            id = "gemini_aoede",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Aoede (Warm)",
            subtitle = "Smooth Conversational Storyteller",
            isFemale = true,
            voiceIdOrName = "Aoede",
        ),
        NeuralVoicePreset(
            id = "gemini_sulafat",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Sulafat (Emotion)",
            subtitle = "Rich Emotional Romance Voice",
            isFemale = true,
            voiceIdOrName = "Sulafat",
        ),
        NeuralVoicePreset(
            id = "gemini_algenib",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Algenib (Horror)",
            subtitle = "Gravelly Thriller & Mystery",
            isFemale = false,
            voiceIdOrName = "Algenib",
        ),
        NeuralVoicePreset(
            id = "gemini_orus",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Orus (Crime)",
            subtitle = "Firm Detective & Suspense",
            isFemale = false,
            voiceIdOrName = "Orus",
        ),
        NeuralVoicePreset(
            id = "gemini_alnilam",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Alnilam (Sci-Fi)",
            subtitle = "Bold Trailer & Action Voice",
            isFemale = false,
            voiceIdOrName = "Alnilam",
        ),
        NeuralVoicePreset(
            id = "gemini_umbriel",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Umbriel (Chill)",
            subtitle = "Easy-Going Long Story",
            isFemale = false,
            voiceIdOrName = "Umbriel",
        ),
        NeuralVoicePreset(
            id = "gemini_algieba",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Algieba (Smooth)",
            subtitle = "Deep Smooth Narrator",
            isFemale = false,
            voiceIdOrName = "Algieba",
        ),
        NeuralVoicePreset(
            id = "gemini_rasalgethi",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Rasalgethi (Doc)",
            subtitle = "Clear Documentary Recap",
            isFemale = false,
            voiceIdOrName = "Rasalgethi",
        ),
        NeuralVoicePreset(
            id = "gemini_leda",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Leda (Anime)",
            subtitle = "Youthful Lively Voice",
            isFemale = true,
            voiceIdOrName = "Leda",
        ),
        NeuralVoicePreset(
            id = "gemini_gacrux",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Gacrux (Mature)",
            subtitle = "Steady Family & K-Drama",
            isFemale = true,
            voiceIdOrName = "Gacrux",
        ),
        NeuralVoicePreset(
            id = "gemini_despina",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Despina (Romance)",
            subtitle = "Soft Smooth Storyteller",
            isFemale = true,
            voiceIdOrName = "Despina",
        ),
        NeuralVoicePreset(
            id = "gemini_vindemiatrix",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Vindemiatrix (Gentle)",
            subtitle = "Emotional Drama Voice",
            isFemale = true,
            voiceIdOrName = "Vindemiatrix",
        ),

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
    val engine: NeuralVoiceEngineType = NeuralVoiceEngineType.EDGE_TTS,
    val edgeVoiceName: String = DEFAULT_EDGE_VOICE_MALE,
    val geminiApiKey: String = "",
    val geminiTtsModel: GeminiTtsModelOption = GeminiTtsModelOption.FLASH_2_5_TTS,
    val geminiVoiceName: String = DEFAULT_GEMINI_VOICE,
    val geminiActingStyle: String = DEFAULT_GEMINI_STYLE,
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
    val hasGeminiKey: Boolean
        get() = geminiApiKey.isNotBlank()

    val hasAzureKey: Boolean
        get() = azureKey.isNotBlank() && azureRegion.isNotBlank()

    val hasElevenLabsKey: Boolean
        get() = elevenLabsKey.isNotBlank()

    val hasFishKey: Boolean
        get() = fishAudioKey.isNotBlank()

    val hasOpenAiKey: Boolean
        get() = openAiKey.isNotBlank()

    fun isEngineReady(target: NeuralVoiceEngineType): Boolean = when (target) {
        NeuralVoiceEngineType.EDGE_TTS -> true
        NeuralVoiceEngineType.DEVICE_TTS -> true
        NeuralVoiceEngineType.GEMINI_TTS -> hasGeminiKey
        NeuralVoiceEngineType.AZURE_NEURAL_MM -> hasAzureKey
        NeuralVoiceEngineType.ELEVENLABS -> hasElevenLabsKey
        NeuralVoiceEngineType.FISH_AUDIO -> hasFishKey
        NeuralVoiceEngineType.OPENAI_TTS -> hasOpenAiKey
    }

    fun activeVoiceLabel(profile: BurmeseVoiceProfile): String = when (engine) {
        NeuralVoiceEngineType.EDGE_TTS -> {
            NeuralVoicePresets.presetsFor(NeuralVoiceEngineType.EDGE_TTS)
                .firstOrNull { it.voiceIdOrName == edgeVoiceName }?.label ?: edgeVoiceName
        }
        NeuralVoiceEngineType.DEVICE_TTS -> "${profile.shortBurmeseName} (Device)"
        NeuralVoiceEngineType.GEMINI_TTS -> {
            NeuralVoicePresets.presetsFor(NeuralVoiceEngineType.GEMINI_TTS)
                .firstOrNull { it.voiceIdOrName == geminiVoiceName }?.label ?: geminiVoiceName
        }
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
        const val DEFAULT_EDGE_VOICE_MALE = "my-MM-ThihaNeural"
        const val DEFAULT_EDGE_VOICE_FEMALE = "my-MM-NilarNeural"
        const val DEFAULT_GEMINI_VOICE = "Charon"
        const val DEFAULT_GEMINI_VOICE_FEMALE = "Kore"
        const val DEFAULT_GEMINI_STYLE =
            "Narrate in natural, expressive Burmese movie recap style with engaging pacing and clear emotion."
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
