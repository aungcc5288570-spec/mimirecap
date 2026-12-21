package com.example.model

import kotlin.math.ceil

enum class VoiceCueGenStatus {
    IDLE,
    GENERATING,
    READY,
    ERROR,
}

data class VoiceCueItemState(
    val index: Int,
    val cue: SrtCue,
    val status: VoiceCueGenStatus = VoiceCueGenStatus.IDLE,
    val audioFilePath: String? = null,
    val mp3FilePath: String? = null,
    val errorMessage: String? = null,
    val durationMs: Long? = null,
    val isUserRecorded: Boolean = false,
) {
    val timeRangeLabel: String
        get() = formatVoiceCueRange(cue.startMs, cue.endMs)

    val isReady: Boolean
        get() = status == VoiceCueGenStatus.READY && !audioFilePath.isNullOrBlank()
}

data class VoiceBatchStudioState(
    val isOpen: Boolean = false,
    val sourceTitle: String = "",
    val voiceLabel: String = "",
    val items: List<VoiceCueItemState> = emptyList(),
    val currentPage: Int = 1,
    val pageSize: Int = DEFAULT_PAGE_SIZE,
    val isGeneratingAll: Boolean = false,
    val activeGeneratingIndex: Int? = null,
    val recordingCueIndex: Int? = null,
    val recordingElapsedSec: Int = 0,
    val playingCueIndex: Int? = null,
    val editingCueIndex: Int? = null,
    val editingDraftText: String = "",
    val isMergingFinalWav: Boolean = false,
    val mergedWavPath: String? = null,
    val mergedMp3Path: String? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val isDubbingMode: Boolean = false,
    val activeVoiceId: String = "",
    val availableClonedVoices: List<ClonedVoiceEntry> = emptyList(),
    val voiceChangedNeedsRegen: Boolean = false,
) {
    val totalCount: Int
        get() = items.size

    val completedCount: Int
        get() = items.count { it.status == VoiceCueGenStatus.READY && !it.audioFilePath.isNullOrBlank() }

    val failedCount: Int
        get() = items.count { it.status == VoiceCueGenStatus.ERROR }

    val safePageSize: Int
        get() = pageSize.coerceAtLeast(1)

    val totalPages: Int
        get() = if (items.isEmpty()) 1 else ceil(items.size.toDouble() / safePageSize.toDouble()).toInt().coerceAtLeast(1)

    val safeCurrentPage: Int
        get() = currentPage.coerceIn(1, totalPages)

    val pageItems: List<VoiceCueItemState>
        get() {
            if (items.isEmpty()) return emptyList()
            val start = (safeCurrentPage - 1) * safePageSize
            if (start >= items.size) return emptyList()
            val end = (start + safePageSize).coerceAtMost(items.size)
            return items.subList(start, end)
        }

    val progressFraction: Float
        get() = if (items.isEmpty()) 0f else (completedCount.toFloat() / items.size.toFloat()).coerceIn(0f, 1f)

    val progressPercent: Int
        get() = (progressFraction * 100f).toInt().coerceIn(0, 100)

    val allCompleted: Boolean
        get() = items.isNotEmpty() && completedCount == items.size

    val hasAnyReady: Boolean
        get() = completedCount > 0

    val firstIncompletePage: Int?
        get() {
            val idx = items.indexOfFirst { it.status != VoiceCueGenStatus.READY || it.audioFilePath.isNullOrBlank() }
            return if (idx >= 0) (idx / safePageSize) + 1 else null
        }

    fun applyCueTextEdit(cueIndex: Int, newText: String): VoiceBatchStudioState {
        val cleaned = newText.trim()
        var textChanged = false
        val updatedItems = items.map { item ->
            if (item.index != cueIndex) {
                item
            } else if (item.cue.text.trim() == cleaned) {
                item
            } else {
                textChanged = true
                item.copy(
                    cue = item.cue.copy(text = cleaned),
                    status = VoiceCueGenStatus.IDLE,
                    audioFilePath = null,
                    mp3FilePath = null,
                    errorMessage = null,
                    durationMs = null,
                    isUserRecorded = false,
                )
            }
        }
        return if (textChanged) {
            copy(
                items = updatedItems,
                mergedWavPath = null,
                mergedMp3Path = null,
                editingCueIndex = null,
                editingDraftText = "",
                statusMessage = null,
                errorMessage = null,
            )
        } else {
            copy(
                editingCueIndex = null,
                editingDraftText = "",
            )
        }
    }

    /**
     * Resets only AI-generated cues so the user can regenerate them with a newly
     * switched cloned voice without losing their own Mic recordings.
     */
    fun resetAiCuesForNewVoice(): VoiceBatchStudioState {
        val updated = items.map { item ->
            if (item.isUserRecorded) {
                item
            } else {
                item.copy(
                    status = VoiceCueGenStatus.IDLE,
                    audioFilePath = null,
                    mp3FilePath = null,
                    errorMessage = null,
                    durationMs = null,
                )
            }
        }
        return copy(
            items = updated,
            mergedWavPath = null,
            mergedMp3Path = null,
            voiceChangedNeedsRegen = false,
            statusMessage = null,
            errorMessage = null,
        )
    }

    companion object {
        const val DEFAULT_PAGE_SIZE = 12
    }
}

fun formatVoiceCueRange(startMs: Long, endMs: Long): String {
    val startText = formatShortCueTimestamp(startMs.coerceAtLeast(0L))
    val endText = formatShortCueTimestamp(endMs.coerceAtLeast(startMs.coerceAtLeast(0L)))
    return "$startText–$endText"
}

private fun formatShortCueTimestamp(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}
