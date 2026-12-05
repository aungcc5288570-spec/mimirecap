package com.example.model

enum class ManualGeminiValidationStatus {
    EMPTY,
    EXACT_MATCH,
    MISMATCH,
}

data class ManualTranscriptLine(
    val lineNumber: Int,
    val startMs: Long? = null,
    val endMs: Long? = null,
    val timestampLabel: String? = null,
    val text: String,
) {
    val hasTimestamp: Boolean
        get() = !timestampLabel.isNullOrBlank() || (startMs != null && endMs != null)
}

data class ManualGeminiParsedResult(
    val translatedLines: List<String> = emptyList(),
    val extractedTitle: String? = null,
    val extractedCaption: String? = null,
    val extractedHashtags: List<String> = emptyList(),
    val isJsonDetected: Boolean = false,
    val validationStatus: ManualGeminiValidationStatus = ManualGeminiValidationStatus.EMPTY,
    val expectedLineCount: Int = 0,
    val actualLineCount: Int = 0,
) {
    val isPassed: Boolean
        get() = validationStatus == ManualGeminiValidationStatus.EXACT_MATCH && actualLineCount > 0
}

data class ManualGeminiWorkflowState(
    val isOpen: Boolean = false,
    val isPreparingTranscript: Boolean = false,
    val prepareStatusMessage: String? = null,
    val prepareError: String? = null,
    val sourceTitle: String = "",
    val sourceDurationMs: Long = 0L,
    val hasTimestamps: Boolean = false,
    val sourceLines: List<ManualTranscriptLine> = emptyList(),
    val copyPayloadText: String = "",
    val hasCopiedToGemini: Boolean = false,
    val pastedResponseText: String = "",
    val parsedResult: ManualGeminiParsedResult = ManualGeminiParsedResult(),
)
