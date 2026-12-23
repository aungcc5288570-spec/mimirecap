package com.example.model

enum class CopyrightShieldPreset(
    val label: String,
    val badge: String,
) {
    OFF("Off", "မူလ"),
    YOUTUBE_SAFE("YouTube Safe", "5s+FairUse"),
    REELS_SAFE("Reels Safe", "Zoom+Warm"),
    LIGHT_SHIELD("Light Shield", "Mirror+5%"),
    STRONG_SHIELD("Strong Shield", "5s+High Transform"),
}

enum class ShieldColorTone(
    val label: String,
    val badge: String,
) {
    ORIGINAL("Original", "1.0"),
    CINEMA_WARM("Cinema Warm", "Warm"),
    COOL_NOIR("Cool Noir", "Cool"),
    VIVID_POP("Vivid Pop", "Crisp"),
}

enum class VideoUpscaleTarget(
    val label: String,
    val badge: String,
    val targetLongEdgePx: Int,
) {
    NATIVE("Original", "1x", 0),
    FULL_HD_1080P("1080p Crisp", "1080p", 1920),
    QHD_2K("2K Cinema", "2K", 2560),
    UHD_4K("4K Ultra Crisp", "4K", 3840),
}

data class CopyrightShieldConfig(
    val enabled: Boolean = false,
    val preset: CopyrightShieldPreset = CopyrightShieldPreset.OFF,
    val mirrorHorizontal: Boolean = false,
    val microZoomScale: Float = 1.00f,
    val subtleRotationDeg: Float = 0.0f,
    val colorTone: ShieldColorTone = ShieldColorTone.ORIGINAL,
    val brightnessShift: Float = 0.0f,
    val contrastScale: Float = 1.00f,
    val vignetteStrength: Float = 0.0f,
    val autoSliceEnabled: Boolean = false,
    val sliceIntervalSec: Int = 5,
    val bypassSpeedMultiplier: Float = 1.00f,
    val alternateSpeedJitter: Boolean = false,
    val bloodFilterEnabled: Boolean = false,
    val bloodFilterStrength: Float = 0.72f,
    val cinemaParallaxEnabled: Boolean = false,
    val cinemaParallaxStrength: Float = 0.70f,
    val smooth60FpsEnabled: Boolean = false,
    val aiSuperResEnabled: Boolean = false,
    val superResStrength: Float = 0.72f,
    val deblockDenoiseStrength: Float = 0.45f,
    val upscaleTarget: VideoUpscaleTarget = VideoUpscaleTarget.FULL_HD_1080P,
)
