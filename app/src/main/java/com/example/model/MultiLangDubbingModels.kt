package com.example.model

enum class DubbingLanguage(
    val code: String,
    val displayLabel: String,
    val flagBadge: String,
    val edgeMaleVoice: String,
    val edgeFemaleVoice: String,
    val voiceHint: String,
) {
    BURMESE(
        code = "my",
        displayLabel = "မြန်မာ (Burmese)",
        flagBadge = "🇲🇲 MM",
        edgeMaleVoice = "my-MM-ThihaNeural",
        edgeFemaleVoice = "my-MM-NilarNeural",
        voiceHint = "Active / Cloned Burmese",
    ),
    ENGLISH(
        code = "en",
        displayLabel = "English (US)",
        flagBadge = "🇺🇸 EN",
        edgeMaleVoice = "en-US-AndrewNeural",
        edgeFemaleVoice = "en-US-AvaNeural",
        voiceHint = "Andrew / Ava Neural",
    ),
    THAI(
        code = "th",
        displayLabel = "ไทย (Thai)",
        flagBadge = "🇹🇭 TH",
        edgeMaleVoice = "th-TH-NiwatNeural",
        edgeFemaleVoice = "th-TH-PremwadeeNeural",
        voiceHint = "Niwat / Premwadee",
    ),
    INDONESIAN(
        code = "id",
        displayLabel = "Indonesia (Gaul)",
        flagBadge = "🇮🇩 ID",
        edgeMaleVoice = "id-ID-ArdiNeural",
        edgeFemaleVoice = "id-ID-GadisNeural",
        voiceHint = "Ardi / Gadis Neural",
    ),
    JAPANESE(
        code = "ja",
        displayLabel = "日本語 (JP)",
        flagBadge = "🇯🇵 JP",
        edgeMaleVoice = "ja-JP-KeitaNeural",
        edgeFemaleVoice = "ja-JP-NanamiNeural",
        voiceHint = "Keita / Nanami Neural",
    ),
    ;

    fun edgeVoiceForGender(isFemale: Boolean): String {
        return if (isFemale) edgeFemaleVoice else edgeMaleVoice
    }
}

data class DubbedLanguageOutput(
    val language: DubbingLanguage,
    val translatedScript: String,
    val translatedCues: List<SrtCue>,
    val srtContent: String,
    val wavFilePath: String,
    val durationMs: Long,
    val voiceLabel: String,
    val localizedTitle: String = "",
    val localizedHook: String = "",
    val localizedHashtags: String = "",
) {
    fun viralPackText(): String = buildString {
        if (localizedTitle.isNotBlank()) appendLine(localizedTitle.trim())
        if (localizedHook.isNotBlank()) appendLine(localizedHook.trim())
        if (localizedHashtags.isNotBlank()) appendLine(localizedHashtags.trim())
    }.trim()
}

sealed interface MultiLangDubbingUiState {
    data object Idle : MultiLangDubbingUiState

    data class Generating(
        val currentLanguage: DubbingLanguage,
        val progress: Float,
        val detail: String,
    ) : MultiLangDubbingUiState

    data class Ready(
        val outputs: Map<DubbingLanguage, DubbedLanguageOutput>,
        val playingLanguage: DubbingLanguage? = null,
    ) : MultiLangDubbingUiState

    data class Error(val message: String) : MultiLangDubbingUiState
}
