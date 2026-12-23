package com.example.model

data class ChannelVoicePresetConfig(
    val voiceProfile: BurmeseVoiceProfile = BurmeseVoiceProfile.THIHA,
    val neuralEngine: NeuralVoiceEngineType = NeuralVoiceEngineType.EDGE_TTS,
    val selectedVoiceId: String = NeuralVoiceConfig.DEFAULT_EDGE_VOICE_MALE,
    val geminiTtsModel: GeminiTtsModelOption = GeminiTtsModelOption.FLASH_2_5_TTS,
    val speechRate: Float = 1.0f,
    val pitch: Float = 1.0f,
    val voiceVarietyCastEnabled: Boolean = false,
    val autoLoudnessCompressorEnabled: Boolean = true,
    val compressorStrength: Float = 0.65f,
    val softDeEsserEnabled: Boolean = true,
    val deEsserStrength: Float = 0.65f,
)

data class ChannelAudioMixPresetConfig(
    val voiceOverGain: Float = 1.0f,
    val duckOriginalAudio: Boolean = true,
    val duckedOriginalGain: Float = 0.10f,
    val backgroundBoostEnabled: Boolean = true,
    val backgroundBoostGain: Float = 1.0f,
    val originalPitchShift: Float = 1.0f,
    val antiFingerprintEqEnabled: Boolean = false,
)

data class ChannelStylePreset(
    val id: String,
    val name: String,
    val tagline: String = "",
    val isBuiltInStarter: Boolean = false,
    val voice: ChannelVoicePresetConfig = ChannelVoicePresetConfig(),
    val bgm: BgmMixerConfig = BgmMixerConfig(),
    val audioMix: ChannelAudioMixPresetConfig = ChannelAudioMixPresetConfig(),
    val watermark: WatermarkConfig = WatermarkConfig(),
    val subtitleStyle: SubtitleStyleConfig = SubtitleStyleConfig(),
    val copyrightShield: CopyrightShieldConfig = CopyrightShieldConfig(),
    val exportResolutionPreset: ExportResolutionPreset = ExportResolutionPreset.FULL_HD_1080P,
    val updatedAtMs: Long = 0L,
) {
    fun buildFeatureBadges(): List<String> = buildList {
        val voiceLabel = "${voice.voiceProfile.shortBurmeseName} • ${voice.neuralEngine.displayName.substringBefore(" ")}"
        add(voiceLabel)
        if (bgm.enabled) {
            add("BGM: ${bgm.moodPreset.displayName}")
        } else {
            add("BGM Off")
        }
        if (watermark.enabled && watermark.text.isNotBlank()) {
            add("WM: ${watermark.text.take(14)}")
        } else if (watermark.enabled) {
            add("Watermark ON")
        }
        if (subtitleStyle.enabled) {
            add("Sub: ${subtitleStyle.captionAnimation.label}")
        } else {
            add("Sub Off")
        }
        if (copyrightShield.enabled) {
            add("Shield: ${copyrightShield.preset.label}")
        }
    }

    companion object {
        fun resolveActiveVoiceId(
            config: NeuralVoiceConfig,
            profile: BurmeseVoiceProfile,
        ): String {
            return when (config.engine) {
                NeuralVoiceEngineType.EDGE_TTS -> config.edgeVoiceName
                NeuralVoiceEngineType.DEVICE_TTS -> profile.shortBurmeseName
                NeuralVoiceEngineType.GEMINI_TTS -> config.geminiVoiceName
                NeuralVoiceEngineType.AZURE_NEURAL_MM -> config.azureVoiceName
                NeuralVoiceEngineType.ELEVENLABS -> config.elevenLabsVoiceId
                NeuralVoiceEngineType.FISH_AUDIO -> config.fishReferenceId
                NeuralVoiceEngineType.OPENAI_TTS -> config.openAiVoice
                NeuralVoiceEngineType.NARA_MINI -> config.naraVoiceId
            }
        }
    }
}

object BuiltInChannelPresets {
    val all: List<ChannelStylePreset> = listOf(
        ChannelStylePreset(
            id = "starter_cinema_recap",
            name = "Cinema Deep Recap",
            tagline = "သီဟ • Suspense BGM • Cinema Warm Shield",
            isBuiltInStarter = true,
            voice = ChannelVoicePresetConfig(
                voiceProfile = BurmeseVoiceProfile.THIHA,
                neuralEngine = NeuralVoiceEngineType.EDGE_TTS,
                selectedVoiceId = NeuralVoiceConfig.DEFAULT_EDGE_VOICE_MALE,
                speechRate = 1.0f,
                pitch = 1.0f,
                voiceVarietyCastEnabled = false,
                autoLoudnessCompressorEnabled = true,
                compressorStrength = 0.70f,
                softDeEsserEnabled = true,
                deEsserStrength = 0.65f,
            ),
            bgm = BgmMixerConfig(
                enabled = true,
                moodPreset = BgmMoodPreset.SUSPENSE_PULSE,
                bgmVolume = 0.30f,
                autoDuckEnabled = true,
                duckedBgmScale = 0.24f,
            ),
            audioMix = ChannelAudioMixPresetConfig(
                voiceOverGain = 1.05f,
                duckOriginalAudio = true,
                duckedOriginalGain = 0.10f,
                backgroundBoostEnabled = true,
                backgroundBoostGain = 0.90f,
            ),
            watermark = WatermarkConfig(
                enabled = true,
                text = "@CinemaRecapMM",
                position = WatermarkPosition.TOP_RIGHT,
                opacity = 0.80f,
                scale = 1.0f,
            ),
            subtitleStyle = SubtitleStyleConfig(
                enabled = true,
                font = BurmeseSubtitleFont.NOTO_SANS_MYANMAR,
                fontSizeSp = 17f,
                textColorArgb = 0xFFFFFFFFL,
                backgroundColorArgb = 0xC4090711L,
                backgroundCornerRadiusDp = 10f,
                horizontalPositionFraction = 0.50f,
                verticalPositionFraction = 0.78f,
                borderSizePx = 2.6f,
                borderColorArgb = 0xFF000000L,
                captionAnimation = CaptionAnimationStyle.STATIC,
                highlightColorArgb = 0xFFF5C451L,
                phraseGrouping = CaptionPhraseGrouping.FULL_CUE,
            ),
            copyrightShield = CopyrightShieldConfig(
                enabled = true,
                preset = CopyrightShieldPreset.REELS_SAFE,
                mirrorHorizontal = false,
                microZoomScale = 1.06f,
                subtleRotationDeg = 0.0f,
                colorTone = ShieldColorTone.CINEMA_WARM,
                brightnessShift = 0.02f,
                contrastScale = 1.06f,
                vignetteStrength = 0.14f,
                autoSliceEnabled = false,
                sliceIntervalSec = 5,
                bypassSpeedMultiplier = 1.05f,
                alternateSpeedJitter = false,
            ),
        ),
        ChannelStylePreset(
            id = "starter_kdrama_story",
            name = "K-Drama Soft Story",
            tagline = "နီလာ • Romance Piano • Karaoke Glow Sub",
            isBuiltInStarter = true,
            voice = ChannelVoicePresetConfig(
                voiceProfile = BurmeseVoiceProfile.NILA,
                neuralEngine = NeuralVoiceEngineType.EDGE_TTS,
                selectedVoiceId = NeuralVoiceConfig.DEFAULT_EDGE_VOICE_FEMALE,
                speechRate = 0.98f,
                pitch = 1.0f,
                voiceVarietyCastEnabled = false,
                autoLoudnessCompressorEnabled = true,
                compressorStrength = 0.62f,
                softDeEsserEnabled = true,
                deEsserStrength = 0.70f,
            ),
            bgm = BgmMixerConfig(
                enabled = true,
                moodPreset = BgmMoodPreset.ROMANCE_PIANO,
                bgmVolume = 0.28f,
                autoDuckEnabled = true,
                duckedBgmScale = 0.22f,
            ),
            audioMix = ChannelAudioMixPresetConfig(
                voiceOverGain = 1.0f,
                duckOriginalAudio = true,
                duckedOriginalGain = 0.10f,
                backgroundBoostEnabled = true,
                backgroundBoostGain = 0.95f,
            ),
            watermark = WatermarkConfig(
                enabled = true,
                text = "@DramaStoryMM",
                position = WatermarkPosition.TOP_LEFT,
                opacity = 0.78f,
                scale = 0.95f,
            ),
            subtitleStyle = SubtitleStyleConfig(
                enabled = true,
                font = BurmeseSubtitleFont.NOTO_SERIF_MYANMAR,
                fontSizeSp = 17f,
                textColorArgb = 0xFFFFFFFFL,
                backgroundColorArgb = 0xB8140C24L,
                backgroundCornerRadiusDp = 12f,
                horizontalPositionFraction = 0.50f,
                verticalPositionFraction = 0.76f,
                borderSizePx = 2.4f,
                borderColorArgb = 0xFF000000L,
                captionAnimation = CaptionAnimationStyle.KARAOKE_GLOW,
                highlightColorArgb = 0xFFF5C451L,
                phraseGrouping = CaptionPhraseGrouping.FULL_CUE,
            ),
            copyrightShield = CopyrightShieldConfig(
                enabled = true,
                preset = CopyrightShieldPreset.REELS_SAFE,
                mirrorHorizontal = false,
                microZoomScale = 1.06f,
                subtleRotationDeg = 0.0f,
                colorTone = ShieldColorTone.CINEMA_WARM,
                brightnessShift = 0.02f,
                contrastScale = 1.06f,
                vignetteStrength = 0.14f,
                autoSliceEnabled = false,
                sliceIntervalSec = 5,
                bypassSpeedMultiplier = 1.05f,
                alternateSpeedJitter = false,
            ),
        ),
        ChannelStylePreset(
            id = "starter_tiktok_action",
            name = "TikTok Action Reels",
            tagline = "Fast Cast • Action Drive • Hormozi Pop Sub",
            isBuiltInStarter = true,
            voice = ChannelVoicePresetConfig(
                voiceProfile = BurmeseVoiceProfile.THIHA,
                neuralEngine = NeuralVoiceEngineType.EDGE_TTS,
                selectedVoiceId = NeuralVoiceConfig.DEFAULT_EDGE_VOICE_MALE,
                speechRate = 1.08f,
                pitch = 1.0f,
                voiceVarietyCastEnabled = false,
                autoLoudnessCompressorEnabled = true,
                compressorStrength = 0.80f,
                softDeEsserEnabled = true,
                deEsserStrength = 0.65f,
            ),
            bgm = BgmMixerConfig(
                enabled = true,
                moodPreset = BgmMoodPreset.ACTION_DRIVE,
                bgmVolume = 0.34f,
                autoDuckEnabled = true,
                duckedBgmScale = 0.20f,
            ),
            audioMix = ChannelAudioMixPresetConfig(
                voiceOverGain = 1.12f,
                duckOriginalAudio = true,
                duckedOriginalGain = 0.10f,
                backgroundBoostEnabled = true,
                backgroundBoostGain = 0.85f,
            ),
            watermark = WatermarkConfig(
                enabled = true,
                text = "@ActionReelsMM",
                position = WatermarkPosition.TOP_RIGHT,
                opacity = 0.85f,
                scale = 1.05f,
            ),
            subtitleStyle = SubtitleStyleConfig(
                enabled = true,
                font = BurmeseSubtitleFont.MYANMAR_SANS_PRO,
                fontSizeSp = 19f,
                textColorArgb = 0xFFFFFFFFL,
                backgroundColorArgb = 0x99000000L,
                backgroundCornerRadiusDp = 12f,
                horizontalPositionFraction = 0.50f,
                verticalPositionFraction = 0.68f,
                borderSizePx = 3.0f,
                borderColorArgb = 0xFF000000L,
                captionAnimation = CaptionAnimationStyle.HORMOZI_PUNCH,
                highlightColorArgb = 0xFFFFEA00L,
                phraseGrouping = CaptionPhraseGrouping.PUNCH_3_WORDS,
                highlightScaleMultiplier = 1.24f,
                emphasizeUppercaseEnglish = true,
            ),
            copyrightShield = CopyrightShieldConfig(
                enabled = true,
                preset = CopyrightShieldPreset.LIGHT_SHIELD,
                mirrorHorizontal = true,
                microZoomScale = 1.05f,
                subtleRotationDeg = 0.6f,
                colorTone = ShieldColorTone.VIVID_POP,
                brightnessShift = 0.01f,
                contrastScale = 1.05f,
                vignetteStrength = 0.10f,
                autoSliceEnabled = false,
                sliceIntervalSec = 6,
                bypassSpeedMultiplier = 1.04f,
                alternateSpeedJitter = false,
            ),
        ),
        ChannelStylePreset(
            id = "starter_youtube_safe_recap",
            name = "YouTube Safe Recap",
            tagline = "သီဟ • 5s Pacing • Audio Duck + Fair Use",
            isBuiltInStarter = true,
            voice = ChannelVoicePresetConfig(
                voiceProfile = BurmeseVoiceProfile.THIHA,
                neuralEngine = NeuralVoiceEngineType.EDGE_TTS,
                selectedVoiceId = NeuralVoiceConfig.DEFAULT_EDGE_VOICE_MALE,
                speechRate = 1.0f,
                pitch = 1.0f,
                voiceVarietyCastEnabled = false,
                autoLoudnessCompressorEnabled = true,
                compressorStrength = 0.70f,
                softDeEsserEnabled = true,
                deEsserStrength = 0.65f,
            ),
            bgm = BgmMixerConfig(
                enabled = true,
                moodPreset = BgmMoodPreset.SUSPENSE_PULSE,
                bgmVolume = 0.28f,
                autoDuckEnabled = true,
                duckedBgmScale = 0.22f,
                bgmAntiFingerprintEq = true,
            ),
            audioMix = ChannelAudioMixPresetConfig(
                voiceOverGain = 1.10f,
                duckOriginalAudio = true,
                duckedOriginalGain = 0.12f,
                backgroundBoostEnabled = false,
                backgroundBoostGain = 0.40f,
                originalPitchShift = 0.97f,
                antiFingerprintEqEnabled = true,
            ),
            watermark = WatermarkConfig(
                enabled = true,
                text = "@YouTubeRecapMM",
                position = WatermarkPosition.TOP_RIGHT,
                opacity = 0.80f,
                scale = 1.0f,
            ),
            subtitleStyle = SubtitleStyleConfig(
                enabled = true,
                font = BurmeseSubtitleFont.NOTO_SANS_MYANMAR,
                fontSizeSp = 17f,
                textColorArgb = 0xFFFFFFFFL,
                backgroundColorArgb = 0xC8090711L,
                backgroundCornerRadiusDp = 10f,
                horizontalPositionFraction = 0.50f,
                verticalPositionFraction = 0.78f,
                borderSizePx = 2.6f,
                borderColorArgb = 0xFF000000L,
                captionAnimation = CaptionAnimationStyle.STATIC,
                highlightColorArgb = 0xFFFFEA00L,
                phraseGrouping = CaptionPhraseGrouping.FULL_CUE,
            ),
            copyrightShield = CopyrightShieldConfig(
                enabled = true,
                preset = CopyrightShieldPreset.YOUTUBE_SAFE,
                mirrorHorizontal = true,
                microZoomScale = 1.07f,
                subtleRotationDeg = 0.8f,
                colorTone = ShieldColorTone.CINEMA_WARM,
                brightnessShift = 0.02f,
                contrastScale = 1.06f,
                vignetteStrength = 0.14f,
                autoSliceEnabled = true,
                sliceIntervalSec = 5,
                bypassSpeedMultiplier = 1.04f,
                alternateSpeedJitter = true,
                bloodFilterEnabled = true,
                bloodFilterStrength = 0.72f,
                cinemaParallaxEnabled = true,
                cinemaParallaxStrength = 0.55f,
            ),
        ),
    )
}
