package com.example.model

enum class BatchQueueItemStatus {
    PENDING,
    PROCESSING,
    COMPLETED,
    FAILED,
    CANCELLED,
}

enum class BatchQueueSourceKind {
    LOCAL_VIDEO,
    VIDEO_URL,
}

data class BatchQueueItem(
    val id: String,
    val title: String,
    val sourceKind: BatchQueueSourceKind,
    val videoInfo: SelectedVideoInfo? = null,
    val videoUrl: String? = null,
    val durationMs: Long = 0L,
    val status: BatchQueueItemStatus = BatchQueueItemStatus.PENDING,
    val progress: Float = 0f,
    val stageLabel: String = "Queued",
    val exportedMp4Path: String? = null,
    val voiceWavPath: String? = null,
    val savedToGallery: Boolean = false,
    val errorMessage: String? = null,
    val cueCount: Int = 0,
    val recapResult: RecapResult? = null,
    val thumbnailPath: String? = null,
    val thumbnailSavedToGallery: Boolean = false,
    val socialKitCopyText: String? = null,
    val splitPartCount: Int = 0,
    val attachedSrtContent: String? = null,
) {
    val isFinished: Boolean
        get() = status == BatchQueueItemStatus.COMPLETED || status == BatchQueueItemStatus.FAILED

    val hasAttachedScript: Boolean
        get() = !attachedSrtContent.isNullOrBlank()
}

data class BatchQueueConfig(
    val zeroQuotaOfflineMode: Boolean = true,
    val autoRetryTransientOnce: Boolean = true,
    val autoClimaxIntro: Boolean = true,
    val autoKenBurnsZoom: Boolean = true,
    val autoDetectHardsub: Boolean = true,
    val burnKaraokeSubtitles: Boolean = true,
    val karaokePreset: CapCutCaptionPreset = CapCutCaptionPreset.VIRAL_KARAOKE_PILL,
    val autoSaveToGallery: Boolean = true,
    val thermalSafeInterJobCooldown: Boolean = true,
    val autoExportThumbnailCover: Boolean = true,
    val autoGenerateSocialKit: Boolean = true,
    val autoSplitPartsEnabled: Boolean = false,
    val splitPartDurationSec: Int = 180,
)

data class BatchAutoQueueState(
    val isOpen: Boolean = false,
    val items: List<BatchQueueItem> = emptyList(),
    val config: BatchQueueConfig = BatchQueueConfig(),
    val isRunning: Boolean = false,
    val currentItemIndex: Int = 0,
    val overallProgress: Float = 0f,
    val statusSummary: String = "",
    val lastCompletedSummary: String? = null,
    val lastError: String? = null,
    val thermalGuardBadge: String = "",
    val cooldownRemainingSec: Int = 0,
    val cooldownBannerMessage: String? = null,
) {
    val totalCount: Int
        get() = items.size

    val pendingCount: Int
        get() = items.count { it.status == BatchQueueItemStatus.PENDING }

    val completedCount: Int
        get() = items.count { it.status == BatchQueueItemStatus.COMPLETED }

    val failedCount: Int
        get() = items.count { it.status == BatchQueueItemStatus.FAILED }
}
