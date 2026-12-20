package com.example.model

/**
 * Action mode selector shown in Step 1 of the 3-step Dubbing wizard.
 */
enum class DubbingActionMode(
    val label: String,
    val subtitleMm: String,
) {
    REAL_DUBBING(
        label = "Real Dubbing",
        subtitleMm = "မူရင်းဗီဒီယိုနဲ့ အသံတိတိကျကျ ထပ်တူကျ အစားထိုးမယ်",
    ),
    FREEZE_FRAME_DUBBING(
        label = "Freeze Frame Dubbing",
        subtitleMm = "ပုံရပ် + Zoom/Pan နဲ့ Copyright ကာကွယ်ပြီး Dubbing လုပ်မယ်",
    ),
}

/**
 * Immutable UI state for the 3-step Dubbing wizard (1/3 Video, 2/3 Language, 3/3 Voice & Style).
 */
data class DubbingWizardState(
    val currentStep: Int = 1,
    val videoTitle: String = "",
    val actionMode: DubbingActionMode = DubbingActionMode.REAL_DUBBING,
    val showLinkSection: Boolean = false,
    val aspectRatio: CanvasAspectRatio = CanvasAspectRatio.ORIGINAL,
    val oneClickCopyrightBypass: Boolean = false,
    val freezeFrameEnabled: Boolean = false,
    val freezeFrameSegmentCount: Int = 8,
    val useOwnAiApp: Boolean = false,
) {
    val safeStep: Int
        get() = currentStep.coerceIn(1, 3)

    companion object {
        val FREEZE_FRAME_COUNT_OPTIONS = listOf(4, 6, 8, 12, 16, 24)
    }
}
