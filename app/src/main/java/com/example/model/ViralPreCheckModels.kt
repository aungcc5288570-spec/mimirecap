package com.example.model

enum class PreCheckPlatform(
    val id: String,
    val label: String,
    val maxTitleChars: Int,
    val idealTitleMinChars: Int,
    val idealTitleMaxChars: Int,
    val maxHashtags: Int,
) {
    YOUTUBE(
        id = "youtube",
        label = "YouTube",
        maxTitleChars = 100,
        idealTitleMinChars = 28,
        idealTitleMaxChars = 70,
        maxHashtags = 8,
    ),
    TIKTOK_REELS(
        id = "tiktok_reels",
        label = "TikTok / Reels",
        maxTitleChars = 150,
        idealTitleMinChars = 18,
        idealTitleMaxChars = 65,
        maxHashtags = 6,
    ),
    FACEBOOK_REELS(
        id = "facebook_reels",
        label = "Facebook / Reels",
        maxTitleChars = 120,
        idealTitleMinChars = 22,
        idealTitleMaxChars = 75,
        maxHashtags = 7,
    ),
}

enum class CopyrightRiskLevel(
    val labelMm: String,
    val labelEn: String,
) {
    LOW("ဘေးကင်း (Low Risk)", "Low Risk"),
    MEDIUM("သတိထားရန် (Medium Risk)", "Medium Risk"),
    HIGH("အန္တရာယ်များ (High Risk)", "High Risk"),
}

enum class PreCheckSeverity {
    PASS,
    INFO,
    WARNING,
    CRITICAL,
}

data class CopyrightPreCheckFlag(
    val title: String,
    val detail: String,
    val severity: PreCheckSeverity,
    val fixHint: String = "",
)

data class ViralTitleSuggestion(
    val styleLabel: String,
    val title: String,
    val estimatedCtrScore: Int,
    val reason: String,
)

data class ViralPreCheckReport(
    val ctrScore: Int,
    val copyrightSafetyScore: Int,
    val overallReadinessLabel: String,
    val riskLevel: CopyrightRiskLevel,
    val hookFeedback: String,
    val titleStrengths: List<String>,
    val titleWarnings: List<String>,
    val copyrightFlags: List<CopyrightPreCheckFlag>,
    val suggestedTitles: List<ViralTitleSuggestion>,
    val suggestedHooks: List<String>,
    val recommendedHashtags: List<String>,
    val safeDescriptionDraft: String,
    val usedAiDeepAnalysis: Boolean = false,
)

data class ViralPreCheckState(
    val isOpen: Boolean = false,
    val platform: PreCheckPlatform = PreCheckPlatform.YOUTUBE,
    val draftTitle: String = "",
    val openingHook: String = "",
    val descriptionOrScript: String = "",
    val hashtags: String = "",
    val durationSec: Int = 180,
    val hasVoiceover: Boolean = true,
    val hasVisualShield: Boolean = true,
    val hasSubtitles: Boolean = true,
    val includeFairUseDisclaimer: Boolean = true,
    val isAnalyzingAi: Boolean = false,
    val errorMessage: String? = null,
    val hasActiveProjectSeed: Boolean = false,
    val report: ViralPreCheckReport? = null,
)
