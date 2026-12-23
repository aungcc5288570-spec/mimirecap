package com.example.model

enum class FairUsePlatformTarget(
    val label: String,
    val badge: String,
    val maxSafeClipSeconds: Int,
) {
    YOUTUBE("YouTube", "Recap • <=6s", 6),
    FACEBOOK_REELS("FB Reels", "Page • <=5s", 5),
    TIKTOK("TikTok", "Short • <=4s", 4),
    GENERAL("All Platforms", "Universal • <=5s", 5),
}

enum class FairUseCheckStatus {
    PASS,
    WARNING,
    RISK,
}

enum class FairUseCopyTab(val label: String) {
    ON_VIDEO_CARD("Video Card"),
    DESCRIPTION_CREDIT("Description"),
    YOUTUBE_CHAPTERS("YT Chapters"),
    DISPUTE_APPEAL("Claim Dispute"),
}

data class FairUseAuditCriterion(
    val id: String,
    val titleMm: String,
    val detail: String,
    val status: FairUseCheckStatus,
    val pointsEarned: Int,
    val maxPoints: Int,
)

data class SmartFairUseConfig(
    val enabled: Boolean = true,
    val platform: FairUsePlatformTarget = FairUsePlatformTarget.YOUTUBE,
    val originalWorkTitle: String = "",
    val originalCreatorOrStudio: String = "",
    val autoSliceShortClips: Boolean = true,
    val lowerRawMovieAudio: Boolean = true,
)

data class SmartFairUseReport(
    val overallScore: Int = 0,
    val riskTierLabelMm: String = "",
    val riskTierBadge: String = "",
    val recommendedMaxClipSeconds: Int = 6,
    val criteria: List<FairUseAuditCriterion> = emptyList(),
    val videoCardDisclaimerText: String = "",
    val descriptionCreditBlock: String = "",
    val youtubeUploadPackage: String = "",
    val disputeAppealStatement: String = "",
    val canAutoFix: Boolean = true,
)
