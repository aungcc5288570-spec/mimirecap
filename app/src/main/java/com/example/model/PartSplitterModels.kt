package com.example.model

import android.graphics.Bitmap
import android.net.Uri

enum class SplitterSplitMode {
    BY_DURATION,
    BY_PART_COUNT,
}

data class SplitterPreviewTarget(
    val partNumber: Int,
    val title: String,
    val startMs: Long,
    val endMs: Long,
    val exportedFilePath: String? = null,
    val sourceUri: Uri? = null,
    val sourceHeaders: Map<String, String> = emptyMap(),
) {
    val durationMs: Long
        get() = (endMs - startMs).coerceAtLeast(1_000L)
}

data class VideoSplitPart(
    val partNumber: Int,
    val startMs: Long,
    val endMs: Long,
    val label: String,
) {
    val durationMs: Long
        get() = (endMs - startMs).coerceAtLeast(1_000L)
}

data class EpisodeSplitterState(
    val isOpen: Boolean = false,
    val sourceTitle: String = "",
    val sourceVideoUri: Uri? = null,
    val sourceUrl: String = "",
    val playableStreamUrl: String? = null,
    val playableStreamHeaders: Map<String, String> = emptyMap(),
    val videoThumbnailUrl: String? = null,
    val urlSourceKind: UrlSourceKind? = null,
    val isDownloadingSourceVideo: Boolean = false,
    val sourceDownloadProgress: Float = 0f,
    val isFullUrlVideoSavedToPhone: Boolean = false,
    val totalDurationMs: Long = 0L,
    val splitMode: SplitterSplitMode = SplitterSplitMode.BY_DURATION,
    val chunkMinutes: Int = 3,
    val chunkDurationSec: Int = 180,
    val targetPartCount: Int = 50,
    val parts: List<VideoSplitPart> = emptyList(),
    val partThumbnails: Map<Int, Bitmap> = emptyMap(),
    val selectedPartNumbers: Set<Int> = emptySet(),
    val isInspectingSource: Boolean = false,
    val targetLanguage: RecapTargetLanguage = RecapTargetLanguage.MYANMAR,
    val isExportingCutParts: Boolean = false,
    val cutExportProgress: Float = 0f,
    val exportedCutFilePath: String? = null,
    val enableFastKeyframeCut: Boolean = true,
    val usedFastKeyframeCut: Boolean = false,
    val addPartBadgeOverlay: Boolean = true,
    val isBatchExportingSeparate: Boolean = false,
    val batchExportProgress: Float = 0f,
    val batchExportStatusLabel: String = "",
    val batchSeparateParts: List<BatchExportedPartItem> = emptyList(),
    val isSavingBatchGallery: Boolean = false,
    val batchSaveCompletedCount: Int = 0,
    val singlePartActionPartNumber: Int? = null,
    val previewTarget: SplitterPreviewTarget? = null,
    val saveState: DeviceSaveState = DeviceSaveState.Idle,
    val peakCutMoments: List<HighlightMoment> = emptyList(),
    val isScanningPeakCut: Boolean = false,
    val peakCutError: String? = null,
    val autoRunPeakCutPending: Boolean = false,
    val completedPartTools: Map<Int, Set<DashboardTool>> = emptyMap(),
    val savedSessions: List<SavedLongVideoSession> = emptyList(),
    val activeSessionId: String? = null,
    val errorMessage: String? = null,
) {
    val selectedParts: List<VideoSplitPart>
        get() = parts.filter { it.partNumber in selectedPartNumbers }.sortedBy { it.partNumber }

    val selectedTotalDurationMs: Long
        get() = selectedParts.sumOf { it.durationMs }

    val hasPlayableSource: Boolean
        get() = sourceVideoUri != null || !playableStreamUrl.isNullOrBlank()
}

data class SavedLongVideoSession(
    val id: String,
    val title: String,
    val sourceUriString: String? = null,
    val sourceUrl: String = "",
    val playableStreamUrl: String? = null,
    val durationMs: Long = 0L,
    val splitMode: SplitterSplitMode = SplitterSplitMode.BY_DURATION,
    val chunkMinutes: Int = 3,
    val chunkDurationSec: Int = 180,
    val targetPartCount: Int = 50,
    val totalPartsCount: Int = 0,
    val completedPartNumbers: Set<Int> = emptySet(),
    val lastUpdatedMs: Long = 0L,
) {
    val completedPartsCount: Int
        get() = completedPartNumbers.size

    val hasRemainingParts: Boolean
        get() = totalPartsCount > 0 && completedPartNumbers.size < totalPartsCount

    val nextPartNumber: Int
        get() {
            if (totalPartsCount <= 0) return 1
            for (part in 1..totalPartsCount) {
                if (part !in completedPartNumbers) return part
            }
            return totalPartsCount
        }
}

