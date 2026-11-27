package com.example.model

enum class RecapSpeedPreset(
    val label: String,
    val badge: String,
    val maxParallelWorkers: Int,
) {
    BALANCED(
        label = "Balanced",
        badge = "1x Continuity",
        maxParallelWorkers = 1,
    ),
    TURBO_3X(
        label = "Turbo 3x",
        badge = "3x Parallel",
        maxParallelWorkers = 3,
    ),
    ULTRA_4X(
        label = "Ultra 4x",
        badge = "4x Max Speed",
        maxParallelWorkers = 4,
    ),
}

data class VadTrimStats(
    val originalDurationMs: Long,
    val keptDurationMs: Long,
    val savedPercent: Int,
    val trimmedSilenceRegions: Int = 0,
)

data class TurboPipelineConfig(
    val speedPreset: RecapSpeedPreset = RecapSpeedPreset.TURBO_3X,
    val enableVadSilenceSkip: Boolean = true,
    val enableFastKeyframeCut: Boolean = true,
    val enableParallelNeuralTts: Boolean = true,
) {
    val isParallelEnabled: Boolean
        get() = speedPreset.maxParallelWorkers > 1
}
