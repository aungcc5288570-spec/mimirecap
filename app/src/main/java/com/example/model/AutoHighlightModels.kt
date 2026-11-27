package com.example.model

enum class HighlightClipLength(
    val seconds: Int,
    val label: String,
) {
    SHORT_15S(seconds = 15, label = "15s Shorts"),
    REELS_30S(seconds = 30, label = "30s Reels"),
    RECAP_45S(seconds = 45, label = "45s Recap"),
    SCENE_60S(seconds = 60, label = "60s Scene"),
}

enum class HighlightCategory(
    val labelMm: String,
    val badge: String,
) {
    ACTION_PEAK(labelMm = "Action & Peak Audio", badge = "🔥 Action"),
    PLOT_TWIST(labelMm = "Plot Twist / Reveal", badge = "⚡ Twist"),
    OPENING_HOOK(labelMm = "Opening Viral Hook", badge = "🎯 Hook"),
    EMOTIONAL_CLIMAX(labelMm = "Climax Showdown", badge = "💥 Climax"),
    SUSPENSE(labelMm = "High Suspense", badge = "🎭 Suspense"),
}

data class AudioEnergyBucket(
    val startMs: Long,
    val endMs: Long,
    val normalizedEnergy: Float,
)

data class HighlightMoment(
    val id: String,
    val rank: Int,
    val category: HighlightCategory,
    val titleMm: String,
    val reasonMm: String,
    val startMs: Long,
    val endMs: Long,
    val score: Int,
    val audioPeakRatio: Float,
    val matchedCueText: String,
    val isSelected: Boolean = true,
) {
    val durationMs: Long
        get() = (endMs - startMs).coerceAtLeast(1_000L)
}

data class AutoHighlightConfig(
    val clipLength: HighlightClipLength = HighlightClipLength.REELS_30S,
    val maxHighlights: Int = 5,
)

sealed interface AutoHighlightUiState {
    data object Idle : AutoHighlightUiState

    data class Scanning(
        val progress: Float,
        val message: String,
    ) : AutoHighlightUiState

    data class Ready(
        val moments: List<HighlightMoment>,
        val scannedAudioBuckets: Int,
        val usedAudioWaveAnalysis: Boolean,
    ) : AutoHighlightUiState

    data class Error(
        val message: String,
    ) : AutoHighlightUiState
}
