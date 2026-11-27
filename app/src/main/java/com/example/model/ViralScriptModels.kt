package com.example.model

enum class ScriptNarrativeTone(
    val shortLabel: String,
    val burmeseLabel: String,
    val promptDirective: String,
) {
    VIRAL_SUSPENSE(
        shortLabel = "Suspense",
        burmeseLabel = "ရင်ခုန်လျှို့ဝှက်",
        promptDirective = "Write in a gripping, high-retention movie recap voice with rising suspense, mystery tension, and crisp pacing that keeps viewers curious for the next scene.",
    ),
    ACTION_ADRENALINE(
        shortLabel = "Action",
        burmeseLabel = "အက်ရှင်သွက်သွက်",
        promptDirective = "Write in a fast-paced, punchy action recap style using short energetic sentences, urgent verbs, and dynamic beat-to-beat transitions.",
    ),
    EMOTIONAL_DRAMA(
        shortLabel = "Drama",
        burmeseLabel = "ခံစားချက်နက်",
        promptDirective = "Write with deep emotional empathy and character-focused storytelling, highlighting betrayal, sacrifice, and heartfelt turning points.",
    ),
    HORROR_MYSTERY(
        shortLabel = "Horror",
        burmeseLabel = "ထိတ်လန့်ခြောက်",
        promptDirective = "Write in an eerie, chilling suspense tone building dread around clues, unseen threats, and unsettling twists.",
    ),
    COMEDY_ROAST(
        shortLabel = "Roast",
        burmeseLabel = "ဟာသ/စနောက်",
        promptDirective = "Write with witty, entertaining commentary and playful humor pointing out absurd character decisions while staying clear on the plot.",
    ),
    DOCUMENTARY_PRO(
        shortLabel = "Clean Pro",
        burmeseLabel = "သပ်ရပ်တည်ငြိမ်",
        promptDirective = "Write in a clear, authoritative documentary narrator tone with structured facts, smooth transitions, and zero exaggeration.",
    ),
}

data class ViralScriptConfig(
    val narrativeTone: ScriptNarrativeTone = ScriptNarrativeTone.VIRAL_SUSPENSE,
    val enableOpeningHookBoost: Boolean = true,
    val includeCliffhangerOutro: Boolean = true,
    val characterBibleNotes: String = "",
)

enum class HookAngleType(
    val badgeLabel: String,
) {
    MYSTERY_QUESTION("Mystery Question"),
    CLIMAX_FLASHFORWARD("Climax Flash-Forward"),
    TWIST_CONTRADICTION("Twist & Tension"),
}

data class GeneratedViralHook(
    val angle: HookAngleType,
    val hookText: String,
    val retentionReason: String,
)

data class ViralScriptAnalysis(
    val retentionScore: Int,
    val hookStrengthLabel: String,
    val hooks: List<GeneratedViralHook>,
    val cliffhangerOutro: String,
    val detectedCharacters: List<String>,
    val pacingTips: List<String>,
    val toneUsed: ScriptNarrativeTone,
    val isAiGenerated: Boolean,
)

sealed interface ViralScriptUiState {
    data object Idle : ViralScriptUiState
    data class Analyzing(val actionLabel: String) : ViralScriptUiState
    data class Ready(val analysis: ViralScriptAnalysis) : ViralScriptUiState
    data class Error(val message: String) : ViralScriptUiState
}
