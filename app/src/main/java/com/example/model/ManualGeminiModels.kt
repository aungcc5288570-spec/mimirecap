package com.example.model

enum class ManualGeminiValidationStatus {
    EMPTY,
    EXACT_MATCH,
    MISMATCH,
}

enum class ManualAiPromptPreset(
    val labelMm: String,
    val badgeShort: String,
) {
    RECAP("Recap", "Recap"),
    TRANSLATE("ဘာသာပြန်", "Translate"),
    SUBTITLES("စာတန်းထိုး", "Subtitles"),
    HOOK_TITLES("Hook Title ၃ မျိုး", "3 Hook Titles"),
}

enum class ExternalWebAiTarget(
    val label: String,
    val webUrl: String,
) {
    GEMINI("Gemini", "https://gemini.google.com/"),
    CHATGPT("ChatGPT", "https://chatgpt.com/"),
    WEB_AI("Web AI", "https://www.perplexity.ai/"),
}

data class ManualTranscriptLine(
    val lineNumber: Int,
    val startMs: Long? = null,
    val endMs: Long? = null,
    val timestampLabel: String? = null,
    val text: String,
    val speakerLabel: String? = null,
) {
    val hasTimestamp: Boolean
        get() = !timestampLabel.isNullOrBlank() || (startMs != null && endMs != null)
}

data class ManualGeminiParsedResult(
    val translatedLines: List<String> = emptyList(),
    val extractedTitle: String? = null,
    val extractedTitles: List<String> = emptyList(),
    val extractedCaption: String? = null,
    val extractedHashtags: List<String> = emptyList(),
    val isJsonDetected: Boolean = false,
    val validationStatus: ManualGeminiValidationStatus = ManualGeminiValidationStatus.EMPTY,
    val expectedLineCount: Int = 0,
    val actualLineCount: Int = 0,
    val hookTitlesOnlyAccepted: Boolean = false,
) {
    val isPassed: Boolean
        get() = (validationStatus == ManualGeminiValidationStatus.EXACT_MATCH && actualLineCount > 0) ||
            (hookTitlesOnlyAccepted && extractedTitles.isNotEmpty())

    val canApplyAutoTimedFallback: Boolean
        get() = !isPassed && actualLineCount > 0
}

data class ManualGeminiWorkflowState(
    val isOpen: Boolean = false,
    val isPreparingTranscript: Boolean = false,
    val prepareStatusMessage: String? = null,
    val prepareError: String? = null,
    val sourceTitle: String = "",
    val sourceDurationMs: Long = 0L,
    val hasTimestamps: Boolean = false,
    val speakerContextSummary: String? = null,
    val includeSpeakerContextInPrompt: Boolean = true,
    val selectedPromptPreset: ManualAiPromptPreset = ManualAiPromptPreset.RECAP,
    val selectedWebAiTarget: ExternalWebAiTarget = ExternalWebAiTarget.GEMINI,
    val sourceLines: List<ManualTranscriptLine> = emptyList(),
    val chunkModeEnabled: Boolean = false,
    val chunkSizeLines: Int = 18,
    val currentChunkIndex: Int = 0,
    val totalChunks: Int = 1,
    val completedChunkResponses: Map<Int, List<String>> = emptyMap(),
    val copyPayloadText: String = "",
    val hasCopiedToGemini: Boolean = false,
    val pastedResponseText: String = "",
    val characterGlossaryNotes: String = "",
    val standaloneTopicInput: String = "",
    val parsedResult: ManualGeminiParsedResult = ManualGeminiParsedResult(),
    val isAllPartsCompletedReview: Boolean = false,
    val pendingConfirmedLines: List<String> = emptyList(),
    val pendingConfirmedIsMultiChunk: Boolean = false,
    val pendingConfirmedParsedResult: ManualGeminiParsedResult? = null,
    val isDubbingMode: Boolean = false,
    val showDubbingReadyBanner: Boolean = false,
) {
    val completedChunkCount: Int
        get() = completedChunkResponses.size
}
