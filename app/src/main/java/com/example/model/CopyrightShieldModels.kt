package com.example.model

enum class CopyrightShieldPreset(
    val label: String,
    val badge: String,
) {
    OFF("Off", "မူလ"),
    REELS_SAFE("Reels Safe", "Zoom+Warm"),
    LIGHT_SHIELD("Light Shield", "Mirror+5%"),
    STRONG_SHIELD("Strong Shield", "Max Bypass"),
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
)
