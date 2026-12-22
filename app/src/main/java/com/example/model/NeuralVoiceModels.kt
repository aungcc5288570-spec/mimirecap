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
    NARA_MINI(
        displayName = "Nara Mini v1",
        badge = "Offline AI • မြန်မာ 4 Voices",
        requiresKey = false,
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

enum class SceneEmotion(
    val labelMm: String,
    val actingCueEn: String,
    val rateMult: Float,
    val pitchMult: Float,
    val pauseMsAfter: Int,
) {
    NARRATION(
        labelMm = "Storyteller",
        actingCueEn = "Warm, poised cinematic movie-recap narration with steady storytelling rhythm.",
        rateMult = 1.00f,
        pitchMult = 1.00f,
        pauseMsAfter = 90,
    ),
    SUSPENSE(
        labelMm = "Suspense",
        actingCueEn = "Tense, hushed thriller undertone, slower deliberate cadence, subtle breath before reveals.",
        rateMult = 0.94f,
        pitchMult = 0.97f,
        pauseMsAfter = 170,
    ),
    ACTION(
        labelMm = "Action",
        actingCueEn = "Energetic, urgent high-stakes movie recap delivery with crisp punch and momentum.",
        rateMult = 1.07f,
        pitchMult = 1.04f,
        pauseMsAfter = 65,
    ),
    SAD(
        labelMm = "Emotional",
        actingCueEn = "Heartfelt, tender, bittersweet emotional tone with soft breathing and gentle pauses.",
        rateMult = 0.92f,
        pitchMult = 0.96f,
        pauseMsAfter = 210,
    ),
    PLOT_TWIST(
        labelMm = "Plot Twist",
        actingCueEn = "Dramatic astonishment and sharp intrigue, emphasizing shocking revelation.",
        rateMult = 0.97f,
        pitchMult = 1.05f,
        pauseMsAfter = 190,
    ),
    ROMANCE_CALM(
        labelMm = "Warm Calm",
        actingCueEn = "Gentle, intimate, comforting warmth with smooth melodic phrasing.",
        rateMult = 0.95f,
        pitchMult = 1.01f,
        pauseMsAfter = 135,
    ),
}

enum class EmotionRealityPreset(
    val labelMm: String,
    val descriptionMm: String,
) {
    AUTO_SCENE_AWARE(
        labelMm = "Auto Scene",
        descriptionMm = "စာသား/ဇာတ်ကွက်အလိုက် Suspense / Action / Emotional အလိုအလျောက်ပြောင်းမည်",
    ),
    SUSPENSE_THRILLER(
        labelMm = "Suspense",
        descriptionMm = "လျှို့ဝှက်သည်းထိတ်ရင်ဖို Thriller အသံအနေအထား",
    ),
    HEARTFELT_DRAMA(
        labelMm = "Drama",
        descriptionMm = "ဝမ်းနည်းကြေကွဲ ခံစားချက်အပြည့် Drama အသံအနေအထား",
    ),
    HYPE_ACTION(
        labelMm = "Hype Action",
        descriptionMm = "တက်ကြွမြန်ဆန် Fight & Trailer အသံအနေအထား",
    ),
}

enum class ElevenLabsModelOption(
    val modelId: String,
    val displayName: String,
    val supportsBurmese: Boolean = false,
) {
    ELEVEN_V4(
        modelId = "eleven_v4",
        displayName = "Eleven v4 (Burmese • 90+ Langs)",
        supportsBurmese = true,
    ),
    ELEVEN_V4_TURBO(
        modelId = "eleven_v4_turbo",
        displayName = "Eleven v4 Turbo (Fast Burmese)",
        supportsBurmese = true,
    ),
    FLASH_V2_5(
        modelId = "eleven_flash_v2_5",
        displayName = "Flash v2.5 (~75ms Fast)",
        supportsBurmese = false,
    ),
    MULTILINGUAL_V2(
        modelId = "eleven_multilingual_v2",
        displayName = "Multilingual v2 (Rich)",
        supportsBurmese = false,
    ),
}

enum class VoiceGender(
    val burmeseLabel: String,
    val badge: String,
) {
    MALE(
        burmeseLabel = "အမျိုးသားအသံ (Male)",
        badge = "♂ Male",
    ),
    FEMALE(
        burmeseLabel = "အမျိုးသမီးအသံ (Female)",
        badge = "♀ Female",
    ),
    ;

    companion object {
        fun fromProfile(profile: BurmeseVoiceProfile): VoiceGender = when (profile) {
            BurmeseVoiceProfile.THIHA -> MALE
            BurmeseVoiceProfile.NILA -> FEMALE
        }
    }
}

enum class VoiceCharacterStyle {
    NEUTRAL,
    STORY_WARM,
    CINEMA_BASS,
    VILLAIN_DARK,
    ELDER_WARM,
    YOUTH_HERO,
    NEWS_CRISP,
    SWEET_BRIGHT,
    DRAMA_SOUL,
    LIVELY_POP,
}

data class BurmeseVoiceTimbreProfile(
    val pitchMultiplier: Float = 1.0f,
    val rateMultiplier: Float = 1.0f,
    val googleFallbackPitch: Float = 1.0f,
    val warmthDb: Float = 0.0f,
    val clarityDb: Float = 0.0f,
    val characterStyle: VoiceCharacterStyle = VoiceCharacterStyle.NEUTRAL,
) {
    val hasCustomEq: Boolean
        get() = characterStyle != VoiceCharacterStyle.NEUTRAL ||
            kotlin.math.abs(warmthDb) > 0.25f ||
            kotlin.math.abs(clarityDb) > 0.25f

    companion object {
        val NEUTRAL = BurmeseVoiceTimbreProfile()
    }
}

data class NeuralVoicePreset(
    val id: String,
    val engine: NeuralVoiceEngineType,
    val label: String,
    val subtitle: String,
    val isFemale: Boolean,
    val voiceIdOrName: String,
    val isBurmeseNative: Boolean = false,
    val timbre: BurmeseVoiceTimbreProfile = BurmeseVoiceTimbreProfile.NEUTRAL,
) {
    val gender: VoiceGender
        get() = if (isFemale) VoiceGender.FEMALE else VoiceGender.MALE
}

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
        // =========================================================================
        // Nara Mini v1 (`YeeNyunn/nara-mini-v1`) — Offline Burmese + English Kokoro
        // =========================================================================
        NeuralVoicePreset(
            id = "nara_shoon",
            engine = NeuralVoiceEngineType.NARA_MINI,
            label = "ရွှန်း Nara ♀",
            subtitle = "Nara Mini v1 Offline AI — ကြည်လင်သဘာဝကျ Female",
            isFemale = true,
            voiceIdOrName = "shoon",
            isBurmeseNative = true,
            timbre = BurmeseVoiceTimbreProfile(
                pitchMultiplier = 1.00f,
                rateMultiplier = 1.00f,
                warmthDb = 1.0f,
                clarityDb = 1.2f,
                characterStyle = VoiceCharacterStyle.NEUTRAL,
            ),
        ),
        NeuralVoicePreset(
            id = "nara_thazin",
            engine = NeuralVoiceEngineType.NARA_MINI,
            label = "သဇင် Nara ♀",
            subtitle = "Nara Mini v1 Offline AI — ချိုသာနူးညံ့ Story & Drama",
            isFemale = true,
            voiceIdOrName = "thazin",
            isBurmeseNative = true,
            timbre = BurmeseVoiceTimbreProfile(
                pitchMultiplier = 1.02f,
                rateMultiplier = 0.96f,
                warmthDb = 2.4f,
                clarityDb = 0.6f,
                characterStyle = VoiceCharacterStyle.SWEET_BRIGHT,
            ),
        ),
        NeuralVoicePreset(
            id = "nara_ko_banyar",
            engine = NeuralVoiceEngineType.NARA_MINI,
            label = "ကိုဗညား Nara ♂",
            subtitle = "Nara Mini v1 Offline AI — ရင့်ကျက်နွေးထွေး Storyteller",
            isFemale = false,
            voiceIdOrName = "ko-banyar",
            isBurmeseNative = true,
            timbre = BurmeseVoiceTimbreProfile(
                pitchMultiplier = 0.98f,
                rateMultiplier = 0.96f,
                warmthDb = 2.6f,
                clarityDb = 0.8f,
                characterStyle = VoiceCharacterStyle.STORY_WARM,
            ),
        ),
        NeuralVoicePreset(
            id = "nara_htet_myat",
            engine = NeuralVoiceEngineType.NARA_MINI,
            label = "ထက်မြတ် Nara ♂",
            subtitle = "Nara Mini v1 Offline AI — တက်ကြွပြတ်သား Action & Recap",
            isFemale = false,
            voiceIdOrName = "htet-myat",
            isBurmeseNative = true,
            timbre = BurmeseVoiceTimbreProfile(
                pitchMultiplier = 1.02f,
                rateMultiplier = 1.03f,
                warmthDb = 0.8f,
                clarityDb = 2.2f,
                characterStyle = VoiceCharacterStyle.YOUTH_HERO,
            ),
        ),

        // =========================================================================
        // Edge Free Neural Voices — Burmese Male Personas (Zero API Key Free!)
        // =========================================================================
        NeuralVoicePreset(
            id = "edge_mm_thiha",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "သီဟ Natural (မြန်မာ ♂)",
            subtitle = "မြန်မာ အမျိုးသား လူသံအစစ် — တည်ငြိမ်သဘာဝကျ (Free)",
            isFemale = false,
            voiceIdOrName = "my-MM-ThihaNeural",
            isBurmeseNative = true,
            timbre = BurmeseVoiceTimbreProfile(
                pitchMultiplier = 0.92f,
                rateMultiplier = 1.00f,
                googleFallbackPitch = 0.69f,
                warmthDb = 0.0f,
                clarityDb = 0.0f,
                characterStyle = VoiceCharacterStyle.NEUTRAL,
            ),
        ),
        NeuralVoicePreset(
            id = "edge_mm_chan",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "ချမ်း Story (မြန်မာ ♂)",
            subtitle = "ချမ်း (Chan) ပုံပြော/Recap အသံစတိုင် — နွေးထွေးညှင်းသာ Narrative (Free)",
            isFemale = false,
            voiceIdOrName = "my-MM-ThihaNeural#chan",
            isBurmeseNative = true,
            timbre = BurmeseVoiceTimbreProfile(
                pitchMultiplier = 0.85f,
                rateMultiplier = 0.90f,
                googleFallbackPitch = 0.67f,
                warmthDb = 4.4f,
                clarityDb = -0.5f,
                characterStyle = VoiceCharacterStyle.STORY_WARM,
            ),
        ),
        NeuralVoicePreset(
            id = "edge_mm_minkhant",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "မင်းခန့် Deep (မြန်မာ ♂)",
            subtitle = "မြန်မာ အမျိုးသား ဘေ့စ်အသံဩဩ — Cinema Trailer Bass (Free)",
            isFemale = false,
            voiceIdOrName = "my-MM-ThihaNeural#minkhant",
            isBurmeseNative = true,
            timbre = BurmeseVoiceTimbreProfile(
                pitchMultiplier = 0.74f,
                rateMultiplier = 0.88f,
                googleFallbackPitch = 0.65f,
                warmthDb = 5.6f,
                clarityDb = -1.2f,
                characterStyle = VoiceCharacterStyle.CINEMA_BASS,
            ),
        ),
        NeuralVoicePreset(
            id = "edge_mm_villain",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "ဗီလိန် Dark (မြန်မာ ♂)",
            subtitle = "Thriller & Mystery လူကြမ်း/လျှို့ဝှက် ဘေ့စ်သံမာမာ (Free)",
            isFemale = false,
            voiceIdOrName = "my-MM-ThihaNeural#villain",
            isBurmeseNative = true,
            timbre = BurmeseVoiceTimbreProfile(
                pitchMultiplier = 0.68f,
                rateMultiplier = 0.84f,
                googleFallbackPitch = 0.64f,
                warmthDb = 5.2f,
                clarityDb = 0.9f,
                characterStyle = VoiceCharacterStyle.VILLAIN_DARK,
            ),
        ),
        NeuralVoicePreset(
            id = "edge_mm_elder",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "ဦးကြီး Elder (မြန်မာ ♂)",
            subtitle = "လူကြီးသံ/ပုံပြောဆရာ အသံတည်ငြိမ် ရင့်ကျက် (Free)",
            isFemale = false,
            voiceIdOrName = "my-MM-ThihaNeural#elder",
            isBurmeseNative = true,
            timbre = BurmeseVoiceTimbreProfile(
                pitchMultiplier = 0.79f,
                rateMultiplier = 0.83f,
                googleFallbackPitch = 0.66f,
                warmthDb = 3.9f,
                clarityDb = -1.8f,
                characterStyle = VoiceCharacterStyle.ELDER_WARM,
            ),
        ),
        NeuralVoicePreset(
            id = "edge_mm_kyawzin",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "ကျော်ဇင် Action (မြန်မာ ♂)",
            subtitle = "လူငယ် Action & Anime အသံသွက်သွက် မြင့်မြင့် (Free)",
            isFemale = false,
            voiceIdOrName = "my-MM-ThihaNeural#kyawzin",
            isBurmeseNative = true,
            timbre = BurmeseVoiceTimbreProfile(
                pitchMultiplier = 1.12f,
                rateMultiplier = 1.15f,
                googleFallbackPitch = 0.76f,
                warmthDb = 0.0f,
                clarityDb = 4.6f,
                characterStyle = VoiceCharacterStyle.YOUTH_HERO,
            ),
        ),
        NeuralVoicePreset(
            id = "edge_mm_kohtet",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "ကိုထက် Soft (မြန်မာ ♂)",
            subtitle = "မြန်မာ အမျိုးသားအသံ — ညှင်းညှင်းသာသာ Drama ခံစားချက် (Free)",
            isFemale = false,
            voiceIdOrName = "my-MM-ThihaNeural#kohtet",
            isBurmeseNative = true,
            timbre = BurmeseVoiceTimbreProfile(
                pitchMultiplier = 0.83f,
                rateMultiplier = 0.89f,
                googleFallbackPitch = 0.66f,
                warmthDb = 4.0f,
                clarityDb = -0.8f,
                characterStyle = VoiceCharacterStyle.DRAMA_SOUL,
            ),
        ),
        NeuralVoicePreset(
            id = "edge_mm_aungmyo",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "အောင်မျိုး News (မြန်မာ ♂)",
            subtitle = "မြန်မာ အမျိုးသားအသံ — သတင်းနှင့် Documentary ကြည်လင်ပြတ်သား (Free)",
            isFemale = false,
            voiceIdOrName = "my-MM-ThihaNeural#aungmyo",
            isBurmeseNative = true,
            timbre = BurmeseVoiceTimbreProfile(
                pitchMultiplier = 1.02f,
                rateMultiplier = 1.08f,
                googleFallbackPitch = 0.73f,
                warmthDb = -0.6f,
                clarityDb = 4.8f,
                characterStyle = VoiceCharacterStyle.NEWS_CRISP,
            ),
        ),

        // =========================================================================
        // Edge Free Neural Voices — Burmese Female Personas (Zero API Key Free!)
        // =========================================================================
        NeuralVoicePreset(
            id = "edge_mm_nilar",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "နီလာ Natural (မြန်မာ ♀)",
            subtitle = "မြန်မာ အမျိုးသမီး လူသံအစစ် — ကြည်လင်သဘာဝကျ (Free)",
            isFemale = true,
            voiceIdOrName = "my-MM-NilarNeural",
            isBurmeseNative = true,
            timbre = BurmeseVoiceTimbreProfile(
                pitchMultiplier = 1.00f,
                rateMultiplier = 1.00f,
                googleFallbackPitch = 1.00f,
                warmthDb = 0.0f,
                clarityDb = 0.0f,
                characterStyle = VoiceCharacterStyle.NEUTRAL,
            ),
        ),
        NeuralVoicePreset(
            id = "edge_mm_maythu",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "မေသူ Sweet (မြန်မာ ♀)",
            subtitle = "မြန်မာ အမျိုးသမီးအသံ — နူးညံ့ချိုသာ K-Drama (Free)",
            isFemale = true,
            voiceIdOrName = "my-MM-NilarNeural#maythu",
            isBurmeseNative = true,
            timbre = BurmeseVoiceTimbreProfile(
                pitchMultiplier = 1.15f,
                rateMultiplier = 1.06f,
                googleFallbackPitch = 1.14f,
                warmthDb = -0.5f,
                clarityDb = 4.2f,
                characterStyle = VoiceCharacterStyle.SWEET_BRIGHT,
            ),
        ),
        NeuralVoicePreset(
            id = "edge_mm_sumyat",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "စုမြတ် Drama (မြန်မာ ♀)",
            subtitle = "မြန်မာ အမျိုးသမီးအသံ — အသံဩနွေး ခံစားချက်အပြည့် (Free)",
            isFemale = true,
            voiceIdOrName = "my-MM-NilarNeural#sumyat",
            isBurmeseNative = true,
            timbre = BurmeseVoiceTimbreProfile(
                pitchMultiplier = 0.82f,
                rateMultiplier = 0.87f,
                googleFallbackPitch = 0.95f,
                warmthDb = 4.5f,
                clarityDb = -1.0f,
                characterStyle = VoiceCharacterStyle.DRAMA_SOUL,
            ),
        ),
        NeuralVoicePreset(
            id = "edge_mm_mamachill",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "မမ Chill (မြန်မာ ♀)",
            subtitle = "ညဘက် Storyteller & Lifestyle နွေးထွေးအေးဆေးသံ (Free)",
            isFemale = true,
            voiceIdOrName = "my-MM-NilarNeural#mamachill",
            isBurmeseNative = true,
            timbre = BurmeseVoiceTimbreProfile(
                pitchMultiplier = 0.90f,
                rateMultiplier = 0.89f,
                googleFallbackPitch = 0.96f,
                warmthDb = 3.8f,
                clarityDb = 0.2f,
                characterStyle = VoiceCharacterStyle.STORY_WARM,
            ),
        ),
        NeuralVoicePreset(
            id = "edge_mm_hninwai",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "နှင်းဝေ News (မြန်မာ ♀)",
            subtitle = "မြန်မာ အမျိုးသမီးအသံ — ကြည်လင်ပြတ်သား သတင်းလေသံ (Free)",
            isFemale = true,
            voiceIdOrName = "my-MM-NilarNeural#hninwai",
            isBurmeseNative = true,
            timbre = BurmeseVoiceTimbreProfile(
                pitchMultiplier = 1.06f,
                rateMultiplier = 1.08f,
                googleFallbackPitch = 1.06f,
                warmthDb = -1.2f,
                clarityDb = 5.0f,
                characterStyle = VoiceCharacterStyle.NEWS_CRISP,
            ),
        ),
        NeuralVoicePreset(
            id = "edge_mm_zarchi",
            engine = NeuralVoiceEngineType.EDGE_TTS,
            label = "ဇာခြည် Lively (မြန်မာ ♀)",
            subtitle = "မြန်မာ အမျိုးသမီးအသံ — Reels / TikTok သွက်သွက်လက်လက် (Free)",
            isFemale = true,
            voiceIdOrName = "my-MM-NilarNeural#zarchi",
            isBurmeseNative = true,
            timbre = BurmeseVoiceTimbreProfile(
                pitchMultiplier = 1.22f,
                rateMultiplier = 1.16f,
                googleFallbackPitch = 1.20f,
                warmthDb = -1.2f,
                clarityDb = 4.8f,
                characterStyle = VoiceCharacterStyle.LIVELY_POP,
            ),
        ),

        // =========================================================================
        // Gemini Native AI Voices (2.5 Flash / Pro TTS — Burmese Capable Studio)
        // =========================================================================
        NeuralVoicePreset(
            id = "gemini_charon",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Charon (Cinema)",
            subtitle = "မြန်မာ Thriller & Cinema အမျိုးသားအသံ",
            isFemale = false,
            voiceIdOrName = "Charon",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_enceladus",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Enceladus (Drama)",
            subtitle = "မြန်မာ Drama နူးညံ့ခံစားချက် အမျိုးသားအသံ",
            isFemale = false,
            voiceIdOrName = "Enceladus",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_fenrir",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Fenrir (Action)",
            subtitle = "မြန်မာ Action & Anime အမျိုးသားအသံ",
            isFemale = false,
            voiceIdOrName = "Fenrir",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_puck",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Puck (Upbeat)",
            subtitle = "မြန်မာ ခပ်သွက်သွက် Hook အမျိုးသားအသံ",
            isFemale = false,
            voiceIdOrName = "Puck",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_kore",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Kore (Firm Female)",
            subtitle = "မြန်မာ ကြည်လင်တည်ငြိမ် အမျိုးသမီးအသံ",
            isFemale = true,
            voiceIdOrName = "Kore",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_zephyr",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Zephyr (Bright)",
            subtitle = "မြန်မာ K-Drama & Series အမျိုးသမီးအသံ",
            isFemale = true,
            voiceIdOrName = "Zephyr",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_aoede",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Aoede (Warm)",
            subtitle = "မြန်မာ နွေးထွေးပြေပြစ် အမျိုးသမီးအသံ",
            isFemale = true,
            voiceIdOrName = "Aoede",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_sulafat",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Sulafat (Emotion)",
            subtitle = "မြန်မာ Romance ခံစားချက် အမျိုးသမီးအသံ",
            isFemale = true,
            voiceIdOrName = "Sulafat",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_algenib",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Algenib (Horror)",
            subtitle = "မြန်မာ Mystery & Horror အမျိုးသားအသံ",
            isFemale = false,
            voiceIdOrName = "Algenib",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_orus",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Orus (Crime)",
            subtitle = "မြန်မာ Detective & Crime အမျိုးသားအသံ",
            isFemale = false,
            voiceIdOrName = "Orus",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_alnilam",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Alnilam (Sci-Fi)",
            subtitle = "မြန်မာ Trailer ခပ်မိုက်မိုက် အမျိုးသားအသံ",
            isFemale = false,
            voiceIdOrName = "Alnilam",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_umbriel",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Umbriel (Chill)",
            subtitle = "မြန်မာ ဇာတ်လမ်းရှည် အေးဆေး အမျိုးသားအသံ",
            isFemale = false,
            voiceIdOrName = "Umbriel",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_algieba",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Algieba (Smooth)",
            subtitle = "မြန်မာ ဘေ့စ်ချောမွေ့ အမျိုးသားအသံ",
            isFemale = false,
            voiceIdOrName = "Algieba",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_rasalgethi",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Rasalgethi (Doc)",
            subtitle = "မြန်မာ Documentary ရှင်းလင်း အမျိုးသားအသံ",
            isFemale = false,
            voiceIdOrName = "Rasalgethi",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_iapetus",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Iapetus (Clear Male)",
            subtitle = "မြန်မာ ကြည်လင်တိကျ အမျိုးသားအသံ (New)",
            isFemale = false,
            voiceIdOrName = "Iapetus",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_schedar",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Schedar (Steady Male)",
            subtitle = "မြန်မာ တည်ငြိမ်လေးနက် အမျိုးသားအသံ (New)",
            isFemale = false,
            voiceIdOrName = "Schedar",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_achird",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Achird (Friendly Male)",
            subtitle = "မြန်မာ ဖော်ရွေရင်းနှီး အမျိုးသားအသံ (New)",
            isFemale = false,
            voiceIdOrName = "Achird",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_sadachbia",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Sadachbia (Lively Male)",
            subtitle = "မြန်မာ တက်ကြွသွက်လက် အမျိုးသားအသံ (New)",
            isFemale = false,
            voiceIdOrName = "Sadachbia",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_sadaltager",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Sadaltager (Deep Male)",
            subtitle = "မြန်မာ ဗဟုသုတ Documentary အမျိုးသားအသံ (New)",
            isFemale = false,
            voiceIdOrName = "Sadaltager",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_leda",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Leda (Anime)",
            subtitle = "မြန်မာ Anime & Youth အမျိုးသမီးအသံ",
            isFemale = true,
            voiceIdOrName = "Leda",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_gacrux",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Gacrux (Mature)",
            subtitle = "မြန်မာ တည်ငြိမ်ရင့်ကျက် အမျိုးသမီးအသံ",
            isFemale = true,
            voiceIdOrName = "Gacrux",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_despina",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Despina (Romance)",
            subtitle = "မြန်မာ ချိုသာပျော့ပျောင်း အမျိုးသမီးအသံ",
            isFemale = true,
            voiceIdOrName = "Despina",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_vindemiatrix",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Vindemiatrix (Gentle)",
            subtitle = "မြန်မာ ညှင်းသာ Drama အမျိုးသမီးအသံ",
            isFemale = true,
            voiceIdOrName = "Vindemiatrix",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_achernar",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Achernar (Soft Female)",
            subtitle = "မြန်မာ နူးညံ့သာယာ အမျိုးသမီးအသံ (New)",
            isFemale = true,
            voiceIdOrName = "Achernar",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_callirrhoe",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Callirrhoe (Calm Female)",
            subtitle = "မြန်မာ အေးဆေးသက်သာ အမျိုးသမီးအသံ (New)",
            isFemale = true,
            voiceIdOrName = "Callirrhoe",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_autonoe",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Autonoe (Bright Female)",
            subtitle = "မြန်မာ ရွှင်လန်းတက်ကြွ အမျိုးသမီးအသံ (New)",
            isFemale = true,
            voiceIdOrName = "Autonoe",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_erinome",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Erinome (Clear Female)",
            subtitle = "မြန်မာ ကြည်လင်ပြတ်သား အမျိုးသမီးအသံ (New)",
            isFemale = true,
            voiceIdOrName = "Erinome",
            isBurmeseNative = true,
        ),
        NeuralVoicePreset(
            id = "gemini_pulcherrima",
            engine = NeuralVoiceEngineType.GEMINI_TTS,
            label = "Pulcherrima (Story Female)",
            subtitle = "မြန်မာ ပုံပြောဆွဲဆောင် အမျိုးသမီးအသံ (New)",
            isFemale = true,
            voiceIdOrName = "Pulcherrima",
            isBurmeseNative = true,
        ),

        // =========================================================================
        // Azure Burmese Neural + Burmese Persona Variants (Burmese Only)
        // =========================================================================
        NeuralVoicePreset(
            id = "azure_mm_thiha",
            engine = NeuralVoiceEngineType.AZURE_NEURAL_MM,
            label = "သီဟ Neural (Azure MM ♂)",
            subtitle = "မြန်မာ အမျိုးသား လူသံအစစ်",
            isFemale = false,
            voiceIdOrName = "my-MM-ThihaNeural",
            isBurmeseNative = true,
            timbre = BurmeseVoiceTimbreProfile(pitchMultiplier = 0.98f, warmthDb = 1.8f),
        ),
        NeuralVoicePreset(
            id = "azure_mm_minkhant",
            engine = NeuralVoiceEngineType.AZURE_NEURAL_MM,
            label = "မင်းခန့် Deep (Azure MM ♂)",
            subtitle = "မြန်မာ အမျိုးသား ဘေ့စ်အသံဩဩ (Cinema)",
            isFemale = false,
            voiceIdOrName = "my-MM-ThihaNeural#minkhant",
            isBurmeseNative = true,
            timbre = BurmeseVoiceTimbreProfile(pitchMultiplier = 0.91f, rateMultiplier = 0.95f, warmthDb = 3.2f),
        ),
        NeuralVoicePreset(
            id = "azure_mm_kyawzin",
            engine = NeuralVoiceEngineType.AZURE_NEURAL_MM,
            label = "ကျော်ဇင် Action (Azure MM ♂)",
            subtitle = "မြန်မာ အမျိုးသား Action သွက်သွက်လက်လက်",
            isFemale = false,
            voiceIdOrName = "my-MM-ThihaNeural#kyawzin",
            isBurmeseNative = true,
            timbre = BurmeseVoiceTimbreProfile(pitchMultiplier = 0.99f, rateMultiplier = 1.05f, clarityDb = 2.4f),
        ),
        NeuralVoicePreset(
            id = "azure_mm_nilar",
            engine = NeuralVoiceEngineType.AZURE_NEURAL_MM,
            label = "နီလာ Neural (Azure MM ♀)",
            subtitle = "မြန်မာ အမျိုးသမီး လူသံအစစ်",
            isFemale = true,
            voiceIdOrName = "my-MM-NilarNeural",
            isBurmeseNative = true,
            timbre = BurmeseVoiceTimbreProfile(pitchMultiplier = 1.00f, clarityDb = 1.5f),
        ),
        NeuralVoicePreset(
            id = "azure_mm_maythu",
            engine = NeuralVoiceEngineType.AZURE_NEURAL_MM,
            label = "မေသူ Sweet (Azure MM ♀)",
            subtitle = "မြန်မာ အမျိုးသမီး ချိုသာ K-Drama",
            isFemale = true,
            voiceIdOrName = "my-MM-NilarNeural#maythu",
            isBurmeseNative = true,
            timbre = BurmeseVoiceTimbreProfile(pitchMultiplier = 1.04f, rateMultiplier = 1.01f, clarityDb = 2.2f),
        ),
        NeuralVoicePreset(
            id = "azure_mm_sumyat",
            engine = NeuralVoiceEngineType.AZURE_NEURAL_MM,
            label = "စုမြတ် Drama (Azure MM ♀)",
            subtitle = "မြန်မာ အမျိုးသမီး ခံစားချက် Drama",
            isFemale = true,
            voiceIdOrName = "my-MM-NilarNeural#sumyat",
            isBurmeseNative = true,
            timbre = BurmeseVoiceTimbreProfile(pitchMultiplier = 0.97f, rateMultiplier = 0.94f, warmthDb = 2.2f),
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
            label = "Onyx (Deep Male)",
            subtitle = "Cinematic Trailer Voice",
            isFemale = false,
            voiceIdOrName = "onyx",
        ),
        NeuralVoicePreset(
            id = "openai_nova",
            engine = NeuralVoiceEngineType.OPENAI_TTS,
            label = "Nova (Warm Female)",
            subtitle = "Engaging Recap Voice",
            isFemale = true,
            voiceIdOrName = "nova",
        ),
        NeuralVoicePreset(
            id = "openai_ash",
            engine = NeuralVoiceEngineType.OPENAI_TTS,
            label = "Ash (Dramatic Male)",
            subtitle = "Suspense Narration",
            isFemale = false,
            voiceIdOrName = "ash",
        ),
        NeuralVoicePreset(
            id = "openai_echo",
            engine = NeuralVoiceEngineType.OPENAI_TTS,
            label = "Echo (Smooth Male)",
            subtitle = "Balanced Storyteller",
            isFemale = false,
            voiceIdOrName = "echo",
        ),
        NeuralVoicePreset(
            id = "openai_shimmer",
            engine = NeuralVoiceEngineType.OPENAI_TTS,
            label = "Shimmer (Clear Female)",
            subtitle = "Smooth Emotional Read",
            isFemale = true,
            voiceIdOrName = "shimmer",
        ),
        NeuralVoicePreset(
            id = "openai_coral",
            engine = NeuralVoiceEngineType.OPENAI_TTS,
            label = "Coral (Bright Female)",
            subtitle = "Expressive Storytelling",
            isFemale = true,
            voiceIdOrName = "coral",
        ),
    )

    fun presetsFor(engine: NeuralVoiceEngineType): List<NeuralVoicePreset> {
        return all.filter { it.engine == engine }
    }

    /**
     * Engines that actually work reliably right now for the current configuration.
     * Excludes geo-blocked [NeuralVoiceEngineType.GEMINI_TTS], robotic [NeuralVoiceEngineType.DEVICE_TTS],
     * un-downloaded offline packs, and paid engines without a configured key.
     */
    fun selectableEnginesFor(config: NeuralVoiceConfig): List<NeuralVoiceEngineType> {
        return buildList {
            add(NeuralVoiceEngineType.EDGE_TTS)
            add(NeuralVoiceEngineType.NARA_MINI)
            if (config.hasElevenLabsKey) {
                add(NeuralVoiceEngineType.ELEVENLABS)
            }
            if (config.hasAzureKey) {
                add(NeuralVoiceEngineType.AZURE_NEURAL_MM)
            }
            if (config.hasFishKey) {
                add(NeuralVoiceEngineType.FISH_AUDIO)
            }
            if (config.hasOpenAiKey) {
                add(NeuralVoiceEngineType.OPENAI_TTS)
            }
        }
    }

    /**
     * Clean, high-clarity voices for UI pickers. For [NeuralVoiceEngineType.EDGE_TTS], exposes
     * only the authentic native Microsoft Burmese voices (`my-MM-ThihaNeural` & `my-MM-NilarNeural`)
     * without heavy WSOLA pitch-shifted clones.
     */
    fun uiSelectablePresetsFor(engine: NeuralVoiceEngineType): List<NeuralVoicePreset> {
        return when (engine) {
            NeuralVoiceEngineType.EDGE_TTS -> all.filter {
                it.engine == NeuralVoiceEngineType.EDGE_TTS &&
                    (it.voiceIdOrName == NeuralVoiceConfig.DEFAULT_EDGE_VOICE_MALE ||
                        it.voiceIdOrName == NeuralVoiceConfig.DEFAULT_EDGE_VOICE_FEMALE)
            }
            NeuralVoiceEngineType.GEMINI_TTS -> emptyList()
            else -> presetsFor(engine)
        }
    }

    fun presetsForGender(
        engine: NeuralVoiceEngineType,
        gender: VoiceGender,
        burmeseOnly: Boolean = false,
    ): List<NeuralVoicePreset> {
        val wantFemale = gender == VoiceGender.FEMALE
        return all.filter {
            it.engine == engine &&
                it.isFemale == wantFemale &&
                (!burmeseOnly || it.isBurmeseNative)
        }
    }

    fun findPreset(
        engine: NeuralVoiceEngineType,
        voiceIdOrName: String,
    ): NeuralVoicePreset? {
        val cleaned = voiceIdOrName.trim()
        if (cleaned.isEmpty()) return null
        return all.firstOrNull {
            it.engine == engine && it.voiceIdOrName.equals(cleaned, ignoreCase = true)
        }
    }

    fun isFemaleVoice(
        engine: NeuralVoiceEngineType,
        voiceIdOrName: String,
        fallbackIsFemale: Boolean = false,
    ): Boolean {
        val cleaned = voiceIdOrName.trim()
        if (cleaned.isEmpty()) return fallbackIsFemale
        val matched = findPreset(engine, cleaned)
        if (matched != null) return matched.isFemale
        val baseLower = com.example.data.EdgeFreeTtsClient.baseVoiceId(cleaned).lowercase(java.util.Locale.US)
        if (baseLower == "my-mm-thihaneural") return false
        if (baseLower == "my-mm-nilarneural") return true
        val lower = cleaned.lowercase(java.util.Locale.US)
        return when {
            lower.contains("shoon") || lower.contains("thazin") -> true
            lower.contains("banyar") || lower.contains("htet-myat") -> false
            lower.contains("nilar") || lower.contains("maythu") || lower.contains("sumyat") ||
                lower.contains("hninwai") || lower.contains("zarchi") || lower.contains("mamachill") -> true
            lower.contains("thiha") || lower.contains("minkhant") || lower.contains("kyawzin") ||
                lower.contains("kohtet") || lower.contains("aungmyo") || lower.contains("villain") ||
                lower.contains("elder") || lower.contains("chan") || lower.contains("creator_story") -> false
            else -> com.example.data.EdgeFreeTtsClient.isLikelyFemaleVoiceName(cleaned)
        }
    }

    fun defaultVoiceFor(
        engine: NeuralVoiceEngineType,
        profile: BurmeseVoiceProfile,
    ): String {
        val wantFemale = profile == BurmeseVoiceProfile.NILA
        return when (engine) {
            NeuralVoiceEngineType.EDGE_TTS -> if (wantFemale) {
                NeuralVoiceConfig.DEFAULT_EDGE_VOICE_FEMALE
            } else {
                NeuralVoiceConfig.DEFAULT_EDGE_VOICE_MALE
            }
            NeuralVoiceEngineType.DEVICE_TTS -> profile.name
            NeuralVoiceEngineType.GEMINI_TTS -> if (wantFemale) {
                NeuralVoiceConfig.DEFAULT_GEMINI_VOICE_FEMALE
            } else {
                NeuralVoiceConfig.DEFAULT_GEMINI_VOICE
            }
            NeuralVoiceEngineType.AZURE_NEURAL_MM -> if (wantFemale) {
                NeuralVoiceConfig.DEFAULT_AZURE_VOICE_FEMALE
            } else {
                NeuralVoiceConfig.DEFAULT_AZURE_VOICE_MALE
            }
            NeuralVoiceEngineType.ELEVENLABS -> presetsForGender(engine, VoiceGender.fromProfile(profile))
                .firstOrNull()?.voiceIdOrName ?: NeuralVoiceConfig.DEFAULT_ELEVENLABS_VOICE_ID
            NeuralVoiceEngineType.FISH_AUDIO -> presetsForGender(engine, VoiceGender.fromProfile(profile))
                .firstOrNull()?.voiceIdOrName ?: NeuralVoiceConfig.DEFAULT_FISH_VOICE_ID
            NeuralVoiceEngineType.OPENAI_TTS -> presetsForGender(engine, VoiceGender.fromProfile(profile))
                .firstOrNull()?.voiceIdOrName ?: NeuralVoiceConfig.DEFAULT_OPENAI_VOICE
            NeuralVoiceEngineType.NARA_MINI -> if (wantFemale) {
                NeuralVoiceConfig.DEFAULT_NARA_VOICE_FEMALE
            } else {
                NeuralVoiceConfig.DEFAULT_NARA_VOICE_MALE
            }
        }
    }
}

data class NeuralVoiceConfig(
    val engine: NeuralVoiceEngineType = NeuralVoiceEngineType.EDGE_TTS,
    val edgeVoiceName: String = DEFAULT_EDGE_VOICE_MALE,
    val naraVoiceId: String = DEFAULT_NARA_VOICE_FEMALE,
    val readyNaraVoices: Set<String> = emptySet(),
    val geminiApiKey: String = "",
    val geminiTtsModel: GeminiTtsModelOption = GeminiTtsModelOption.FLASH_2_5_TTS,
    val geminiVoiceName: String = DEFAULT_GEMINI_VOICE,
    val geminiActingStyle: String = DEFAULT_GEMINI_STYLE,
    val azureKey: String = "",
    val azureRegion: String = DEFAULT_AZURE_REGION,
    val azureVoiceName: String = DEFAULT_AZURE_VOICE_MALE,
    val elevenLabsKey: String = "",
    val elevenLabsModel: ElevenLabsModelOption = ElevenLabsModelOption.ELEVEN_V4,
    val elevenLabsVoiceId: String = DEFAULT_ELEVENLABS_VOICE_ID,
    val fishAudioKey: String = "",
    val fishReferenceId: String = DEFAULT_FISH_VOICE_ID,
    val openAiKey: String = "",
    val openAiVoice: String = DEFAULT_OPENAI_VOICE,
    val openAiActingStyle: String = DEFAULT_OPENAI_STYLE,
    val clonedVoices: List<ClonedVoiceEntry> = emptyList(),
    val autoFallbackToDevice: Boolean = true,
    val autoLoudnessCompressorEnabled: Boolean = true,
    val compressorStrength: Float = 0.65f,
    val softDeEsserEnabled: Boolean = true,
    val deEsserStrength: Float = 0.65f,
    val voiceRealityEnabled: Boolean = true,
    val breathingRealism: Float = 0.55f,
    val emotionExpressiveness: Float = 0.70f,
    val emotionPreset: EmotionRealityPreset = EmotionRealityPreset.AUTO_SCENE_AWARE,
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

    val isVoiceMasteringEnabled: Boolean
        get() = autoLoudnessCompressorEnabled || softDeEsserEnabled || voiceRealityEnabled

    val masteringCacheKeySuffix: String
        get() {
            val compCode = if (autoLoudnessCompressorEnabled) {
                "c${(compressorStrength.coerceIn(0f, 1f) * 100f).toInt()}"
            } else {
                "c0"
            }
            val deEssCode = if (softDeEsserEnabled) {
                "d${(deEsserStrength.coerceIn(0f, 1f) * 100f).toInt()}"
            } else {
                "d0"
            }
            val emoCode = if (voiceRealityEnabled) {
                "e${emotionPreset.ordinal}_${(emotionExpressiveness.coerceIn(0f, 1f) * 100f).toInt()}_${(breathingRealism.coerceIn(0f, 1f) * 100f).toInt()}"
            } else {
                "e0"
            }
            return "$compCode|$deEssCode|$emoCode"
        }

    fun isNaraVoiceReady(voiceId: String): Boolean =
        readyNaraVoices.any { it.equals(voiceId.trim(), ignoreCase = true) }

    fun isEngineReady(target: NeuralVoiceEngineType): Boolean = when (target) {
        NeuralVoiceEngineType.EDGE_TTS -> true
        NeuralVoiceEngineType.DEVICE_TTS -> true
        NeuralVoiceEngineType.GEMINI_TTS -> hasGeminiKey
        NeuralVoiceEngineType.AZURE_NEURAL_MM -> hasAzureKey
        NeuralVoiceEngineType.ELEVENLABS -> hasElevenLabsKey
        NeuralVoiceEngineType.FISH_AUDIO -> hasFishKey
        NeuralVoiceEngineType.OPENAI_TTS -> hasOpenAiKey
        NeuralVoiceEngineType.NARA_MINI -> isNaraVoiceReady(naraVoiceId) || readyNaraVoices.isNotEmpty()
    }

    /**
     * Resolves the active voice ID strictly honoring [profile] gender (`THIHA` = Male ONLY,
     * `NILA` = Female ONLY). If the configured voice contradicts the requested gender,
     * switches deterministically to the matching gendered voice so wrong-gender audio never plays.
     */
    fun effectiveVoiceId(profile: BurmeseVoiceProfile): String {
        val wantFemale = profile == BurmeseVoiceProfile.NILA
        return when (engine) {
            NeuralVoiceEngineType.EDGE_TTS -> {
                val raw = edgeVoiceName.trim().ifBlank { NeuralVoicePresets.defaultVoiceFor(engine, profile) }
                if (NeuralVoicePresets.isFemaleVoice(engine, raw, wantFemale) != wantFemale) {
                    NeuralVoicePresets.defaultVoiceFor(engine, profile)
                } else {
                    raw
                }
            }
            NeuralVoiceEngineType.DEVICE_TTS -> profile.name
            NeuralVoiceEngineType.GEMINI_TTS -> {
                val raw = geminiVoiceName.trim().ifBlank { NeuralVoicePresets.defaultVoiceFor(engine, profile) }
                if (NeuralVoicePresets.isFemaleVoice(engine, raw, wantFemale) != wantFemale) {
                    NeuralVoicePresets.defaultVoiceFor(engine, profile)
                } else {
                    raw
                }
            }
            NeuralVoiceEngineType.AZURE_NEURAL_MM -> {
                val raw = azureVoiceName.trim().ifBlank { NeuralVoicePresets.defaultVoiceFor(engine, profile) }
                if (NeuralVoicePresets.isFemaleVoice(engine, raw, wantFemale) != wantFemale) {
                    NeuralVoicePresets.defaultVoiceFor(engine, profile)
                } else {
                    raw
                }
            }
            NeuralVoiceEngineType.ELEVENLABS -> {
                val raw = elevenLabsVoiceId.trim().ifBlank { DEFAULT_ELEVENLABS_VOICE_ID }
                val isClone = clonedVoices.any { it.voiceId == raw && it.provider == engine }
                if (!isClone && NeuralVoicePresets.findPreset(engine, raw)?.isFemale?.let { it != wantFemale } == true) {
                    NeuralVoicePresets.defaultVoiceFor(engine, profile)
                } else {
                    raw
                }
            }
            NeuralVoiceEngineType.FISH_AUDIO -> {
                val raw = fishReferenceId.trim().ifBlank { DEFAULT_FISH_VOICE_ID }
                val isClone = clonedVoices.any { it.voiceId == raw && it.provider == engine }
                if (!isClone && NeuralVoicePresets.findPreset(engine, raw)?.isFemale?.let { it != wantFemale } == true) {
                    NeuralVoicePresets.defaultVoiceFor(engine, profile)
                } else {
                    raw
                }
            }
            NeuralVoiceEngineType.OPENAI_TTS -> {
                val raw = openAiVoice.trim().ifBlank { NeuralVoicePresets.defaultVoiceFor(engine, profile) }
                if (NeuralVoicePresets.isFemaleVoice(engine, raw, wantFemale) != wantFemale) {
                    NeuralVoicePresets.defaultVoiceFor(engine, profile)
                } else {
                    raw
                }
            }
            NeuralVoiceEngineType.NARA_MINI -> {
                val raw = naraVoiceId.trim().ifBlank { NeuralVoicePresets.defaultVoiceFor(engine, profile) }
                val readySameGender = readyNaraVoices.firstOrNull { candidate ->
                    NeuralVoicePresets.isFemaleVoice(engine, candidate, wantFemale) == wantFemale
                }
                if (NeuralVoicePresets.isFemaleVoice(engine, raw, wantFemale) != wantFemale) {
                    readySameGender ?: NeuralVoicePresets.defaultVoiceFor(engine, profile)
                } else if (isNaraVoiceReady(raw) || readySameGender == null) {
                    raw
                } else {
                    readySameGender
                }
            }
        }
    }

    fun activeVoiceLabel(profile: BurmeseVoiceProfile): String {
        val effectiveId = effectiveVoiceId(profile)
        return when (engine) {
            NeuralVoiceEngineType.EDGE_TTS -> {
                clonedVoices.firstOrNull { it.voiceId == effectiveId && it.provider == NeuralVoiceEngineType.EDGE_TTS }
                    ?.name?.let { "$it (Free Clone)" }
                    ?: NeuralVoicePresets.findPreset(NeuralVoiceEngineType.EDGE_TTS, effectiveId)?.label
                    ?: effectiveId
            }
            NeuralVoiceEngineType.DEVICE_TTS -> "${profile.shortBurmeseName} (Device)"
            NeuralVoiceEngineType.GEMINI_TTS -> {
                NeuralVoicePresets.findPreset(NeuralVoiceEngineType.GEMINI_TTS, effectiveId)?.label ?: effectiveId
            }
            NeuralVoiceEngineType.AZURE_NEURAL_MM -> {
                NeuralVoicePresets.findPreset(NeuralVoiceEngineType.AZURE_NEURAL_MM, effectiveId)?.label ?: effectiveId
            }
            NeuralVoiceEngineType.ELEVENLABS -> {
                clonedVoices.firstOrNull { it.voiceId == effectiveId }?.name?.let { "$it (Clone)" }
                    ?: NeuralVoicePresets.findPreset(NeuralVoiceEngineType.ELEVENLABS, effectiveId)?.label
                    ?: "ElevenLabs Voice"
            }
            NeuralVoiceEngineType.FISH_AUDIO -> {
                clonedVoices.firstOrNull { it.voiceId == effectiveId }?.name?.let { "$it (Fish Clone)" }
                    ?: NeuralVoicePresets.findPreset(NeuralVoiceEngineType.FISH_AUDIO, effectiveId)?.label
                    ?: "Fish Custom Voice"
            }
            NeuralVoiceEngineType.OPENAI_TTS -> {
                NeuralVoicePresets.findPreset(NeuralVoiceEngineType.OPENAI_TTS, effectiveId)?.label ?: effectiveId
            }
            NeuralVoiceEngineType.NARA_MINI -> {
                NeuralVoicePresets.findPreset(NeuralVoiceEngineType.NARA_MINI, effectiveId)?.label ?: effectiveId
            }
        }
    }

    companion object {
        const val DEFAULT_EDGE_VOICE_MALE = "my-MM-ThihaNeural"
        const val DEFAULT_EDGE_VOICE_FEMALE = "my-MM-NilarNeural"
        const val DEFAULT_NARA_VOICE_MALE = "ko-banyar"
        const val DEFAULT_NARA_VOICE_FEMALE = "shoon"
        const val DEFAULT_GEMINI_VOICE = "Charon"
        const val DEFAULT_GEMINI_VOICE_FEMALE = "Kore"
        const val DEFAULT_GEMINI_STYLE =
            "Read aloud with crystal-clear studio pronunciation, crisp consonants, natural tone, and warm close-mic movie recap clarity."
        const val DEFAULT_AZURE_REGION = "southeastasia"
        const val DEFAULT_AZURE_VOICE_MALE = "my-MM-ThihaNeural"
        const val DEFAULT_AZURE_VOICE_FEMALE = "my-MM-NilarNeural"
        const val DEFAULT_ELEVENLABS_VOICE_ID = "pNInz6obpgDQGcFmaJgB"
        const val DEFAULT_FISH_VOICE_ID = "7f92f8afb8ec43bf81429cc1c9199cb1"
        const val DEFAULT_OPENAI_VOICE = "onyx"
        const val DEFAULT_OPENAI_STYLE =
            "Speak like a warm, engaging close-mic studio movie recap narrator with crystal-clear articulation, crisp consonants, natural phrasing, and balanced pacing."

        val AZURE_REGIONS: List<String> = listOf(
            "southeastasia",
            "eastasia",
            "eastus",
            "westus2",
            "westeurope",
        )
    }
}
