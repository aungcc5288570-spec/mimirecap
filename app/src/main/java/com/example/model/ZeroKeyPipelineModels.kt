package com.example.model

data class ClimaxIntroPlan(
    val sourceStartMs: Long,
    val sourceEndMs: Long,
    val durationMs: Long,
    val hookTitle: String,
    val teaserLabelMm: String,
    val score: Int,
    val audioPeakRatio: Float = 0f,
)

data class ZeroKeyAutoPipelineConfig(
    val autoClimaxIntro: Boolean = true,
    val autoExportMp4: Boolean = true,
    val includeImpactSfx: Boolean = true,
    val autoKenBurnsZoom: Boolean = true,
    val autoDetectHardsub: Boolean = true,
)

sealed interface ZeroKeyAutoPipelineStatus {
    data object Idle : ZeroKeyAutoPipelineStatus

    data class Running(
        val stepIndex: Int,
        val totalSteps: Int,
        val stageTitle: String,
        val detail: String,
        val progress: Float,
    ) : ZeroKeyAutoPipelineStatus

    data class Completed(
        val summaryMm: String,
        val exportedMp4Path: String? = null,
        val voiceWavPath: String? = null,
        val climaxIntroPlan: ClimaxIntroPlan? = null,
        val isZeroKeyPath: Boolean = true,
    ) : ZeroKeyAutoPipelineStatus

    data class Failed(
        val message: String,
    ) : ZeroKeyAutoPipelineStatus
}

data class ZeroKeyAutoPipelineState(
    val config: ZeroKeyAutoPipelineConfig = ZeroKeyAutoPipelineConfig(),
    val status: ZeroKeyAutoPipelineStatus = ZeroKeyAutoPipelineStatus.Idle,
    val activeClimaxIntro: ClimaxIntroPlan? = null,
    val resumableCheckpointLabel: String? = null,
    val resumableCheckpointStageLabel: String? = null,
    val renderSafetyBadge: String? = null,
) {
    val isRunning: Boolean
        get() = status is ZeroKeyAutoPipelineStatus.Running

    val hasResumableCheckpoint: Boolean
        get() = !resumableCheckpointLabel.isNullOrBlank()
}
