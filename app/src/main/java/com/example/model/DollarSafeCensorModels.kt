package com.example.model

data class DollarSafeConfig(
    val enabled: Boolean = false,
    val censorSubtitles: Boolean = true,
    val censorAudioBeep: Boolean = true,
    val bloodFilterEnabled: Boolean = false,
    val bloodFilterStrength: Float = 0.72f,
)

data class DollarSafeCueHit(
    val cueIndex: Int,
    val startMs: Long,
    val endMs: Long,
    val matchedTerms: List<String>,
    val normalizedMatchRanges: List<Pair<Float, Float>>,
)

data class DollarSafeReport(
    val scannedTextLength: Int = 0,
    val totalHitCount: Int = 0,
    val flaggedTerms: List<String> = emptyList(),
    val cueHits: List<DollarSafeCueHit> = emptyList(),
    val censoredScriptPreview: String = "",
) {
    val isClean: Boolean
        get() = totalHitCount == 0
}
