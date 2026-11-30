package com.example.model

import android.graphics.Bitmap
import android.net.Uri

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
    val totalDurationMs: Long = 0L,
    val chunkMinutes: Int = 5,
    val chunkDurationSec: Int = 300,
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
    val saveState: DeviceSaveState = DeviceSaveState.Idle,
    val errorMessage: String? = null,
) {
    val selectedParts: List<VideoSplitPart>
        get() = parts.filter { it.partNumber in selectedPartNumbers }.sortedBy { it.partNumber }

    val selectedTotalDurationMs: Long
        get() = selectedParts.sumOf { it.durationMs }
}
