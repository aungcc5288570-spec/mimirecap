package com.example.model

enum class PacingMismatchStrategy {
    FIT_TO_TIMELINE,
    EXPAND_SUBTITLES,
    TRIM_PAUSE,
}

enum class SegmentSyncStatus {
    ALIGNED,
    PADDED,
    SPEED_SCALED,
    CUE_RETIMED,
    FADE_CAPPED,
}

data class OriginalAudioEnvelopeConfig(
    val duckOriginalAudio: Boolean = true,
    val duckedOriginalGain: Float = 0.10f,
    val backgroundBoostEnabled: Boolean = true,
    val backgroundBoostGain: Float = 1.0f,
    val fadeTransitionMs: Long = 320L,
    val originalPitchShift: Float = 1.0f,
    val antiFingerprintEqEnabled: Boolean = false,
    val vocalRemoverEnabled: Boolean = false,
    val vocalRemoverStrength: Float = 0.85f,
) {
    fun hasAudioFingerprintShield(): Boolean {
        return kotlin.math.abs(originalPitchShift - 1.0f) >= 0.015f || antiFingerprintEqEnabled
    }

    fun needsAudioProcessing(): Boolean {
        if (duckOriginalAudio) return true
        if (vocalRemoverEnabled) return true
        if (hasAudioFingerprintShield()) return true
        val targetGain = if (backgroundBoostEnabled) backgroundBoostGain.coerceIn(0f, 1.5f) else 1.0f
        return kotlin.math.abs(targetGain - 1.0f) > 0.01f
    }
}

data class AudioVideoSyncConfig(
    val voiceProfile: BurmeseVoiceProfile = BurmeseVoiceProfile.THIHA,
    val pacingStrategy: PacingMismatchStrategy = PacingMismatchStrategy.FIT_TO_TIMELINE,
    val duckOriginalAudio: Boolean = true,
    val originalAudioGain: Float = 1.0f,
    val duckedOriginalGain: Float = 0.10f,
    val voiceOverGain: Float = 1.0f,
    val timelineOffsetMs: Long = 0L,
    val includeSubtitleTrack: Boolean = true,
    val bgmConfig: BgmMixerConfig = BgmMixerConfig(),
    val backgroundBoostEnabled: Boolean = true,
    val backgroundBoostGain: Float = 1.0f,
    val envelopeFadeMs: Long = 320L,
    val originalPitchShift: Float = 1.0f,
    val antiFingerprintEqEnabled: Boolean = false,
    val burnKaraokeSubtitlesInMp4: Boolean = false,
    val vocalRemoverEnabled: Boolean = false,
    val vocalRemoverStrength: Float = 0.85f,
) {
    fun hasAudioFingerprintShield(): Boolean {
        return kotlin.math.abs(originalPitchShift - 1.0f) >= 0.015f || antiFingerprintEqEnabled
    }

    fun toOriginalAudioEnvelopeConfig(): OriginalAudioEnvelopeConfig {
        val nonSpeechTarget = if (backgroundBoostEnabled) {
            backgroundBoostGain.coerceIn(0f, 1.0f)
        } else if (duckOriginalAudio) {
            duckedOriginalGain.coerceIn(0f, 1.0f)
        } else {
            originalAudioGain.coerceIn(0f, 1.5f)
        }
        return OriginalAudioEnvelopeConfig(
            duckOriginalAudio = duckOriginalAudio,
            duckedOriginalGain = duckedOriginalGain.coerceIn(0f, 1.0f),
            backgroundBoostEnabled = backgroundBoostEnabled,
            backgroundBoostGain = nonSpeechTarget,
            fadeTransitionMs = envelopeFadeMs.coerceIn(80L, 1_500L),
            originalPitchShift = originalPitchShift.coerceIn(0.92f, 1.08f),
            antiFingerprintEqEnabled = antiFingerprintEqEnabled,
            vocalRemoverEnabled = vocalRemoverEnabled,
            vocalRemoverStrength = vocalRemoverStrength.coerceIn(0.20f, 1.0f),
        )
    }
}

data class SyncedSegmentPlan(
    val cueIndex: Int,
    val text: String,
    val targetStartMs: Long,
    val targetEndMs: Long,
    val syncedStartMs: Long,
    val syncedEndMs: Long,
    val measuredSpeechMs: Long,
    val appliedPlaybackRate: Float,
    val silencePadMs: Long,
    val driftDeltaMs: Long,
    val status: SegmentSyncStatus,
)

data class SyncTimelineReport(
    val segments: List<SyncedSegmentPlan>,
    val syncedCues: List<SrtCue>,
    val syncedSrtContent: String,
    val totalTimelineMs: Long,
    val maxDriftMs: Long,
    val mismatchedCount: Int,
)

sealed interface MuxExportState {
    data object Idle : MuxExportState
    data class Preparing(
        val stepLabel: String,
        val progress: Float,
    ) : MuxExportState

    data class Muxing(
        val stepLabel: String,
        val progress: Float,
    ) : MuxExportState

    data class Ready(
        val outputFilePath: String,
        val syncedSrtContent: String,
        val report: SyncTimelineReport,
        val hasSubtitleTrackInMp4: Boolean,
    ) : MuxExportState

    data class Error(val message: String) : MuxExportState
}
