package com.example.model

enum class BgmMoodPreset(
    val displayName: String,
    val badge: String,
    val bpm: Int,
) {
    CUSTOM_FILE("Custom Audio", "MP3/WAV", 0),
    SUSPENSE_PULSE("Suspense Pulse", "Mystery", 96),
    LOFI_CHILL("Lo-Fi Chill", "Storytime", 78),
    EPIC_DRAMA("Epic Drama", "Cinema", 72),
    ACTION_DRIVE("Action Drive", "Fast Cut", 124),
    ROMANCE_PIANO("Romance Soft", "Sweet", 76),
    HORROR_DARK("Horror Dark", "Creepy", 84),
    MYSTERY_DOC("Doc Reveal", "Recap", 92),
    COMEDY_QUIRKY("Comedy Bounce", "Upbeat", 112),
}

data class BgmMixerConfig(
    val enabled: Boolean = false,
    val moodPreset: BgmMoodPreset = BgmMoodPreset.SUSPENSE_PULSE,
    val customAudioPath: String? = null,
    val customAudioDisplayName: String? = null,
    val bgmVolume: Float = 0.36f,
    val autoDuckEnabled: Boolean = true,
    val duckedBgmScale: Float = 0.25f,
    val fadeInMs: Long = 800L,
    val fadeOutMs: Long = 1_200L,
    val loopToFitVideo: Boolean = true,
    val duckRampMs: Long = 180L,
    val bgmPitchMultiplier: Float = 1.0f,
    val bgmAntiFingerprintEq: Boolean = false,
) {
    fun hasBgmPitchOrEq(): Boolean {
        return kotlin.math.abs(bgmPitchMultiplier - 1.0f) >= 0.015f || bgmAntiFingerprintEq
    }
}
