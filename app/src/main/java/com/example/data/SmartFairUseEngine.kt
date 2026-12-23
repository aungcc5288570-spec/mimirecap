package com.example.data

import android.content.Context
import com.example.model.AudioVideoSyncConfig
import com.example.model.AutoDisclaimerConfig
import com.example.model.CopyrightShieldConfig
import com.example.model.CopyrightShieldPreset
import com.example.model.FairUseAuditCriterion
import com.example.model.FairUseCheckStatus
import com.example.model.FairUsePlatformTarget
import com.example.model.RecapResult
import com.example.model.SmartFairUseConfig
import com.example.model.SmartFairUseReport
import com.example.model.TimelineClip
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.min

data class SmartFairUseOptimizationPlan(
    val disclaimerConfig: AutoDisclaimerConfig,
    val shieldConfig: CopyrightShieldConfig,
    val syncConfig: AudioVideoSyncConfig,
    val slicedClips: List<TimelineClip>,
)

/**
 * Evaluates transformative Fair Use readiness across script originality, clip pacing,
 * audio mix dominance, visual transformation, and legal attribution, and generates
 * platform-ready disclaimers, description credits, and Content-ID dispute statements.
 */
object SmartFairUseEngine {

    fun evaluateReport(
        config: SmartFairUseConfig,
        recapResult: RecapResult?,
        disclaimerConfig: AutoDisclaimerConfig,
        syncConfig: AudioVideoSyncConfig,
        shieldConfig: CopyrightShieldConfig,
        timelineClips: List<TimelineClip> = emptyList(),
        watermarkEnabled: Boolean = false,
        hardsubMaskEnabled: Boolean = false,
    ): SmartFairUseReport {
        val safeMaxSec = config.platform.maxSafeClipSeconds
        val effectiveTitle = config.originalWorkTitle.trim()
            .ifBlank { recapResult?.sourceTitle?.trim().orEmpty() }
            .ifBlank { "Original Video / Film" }
        val effectiveCreator = config.originalCreatorOrStudio.trim()

        val criteria = buildList {
            // 1. Transformative Commentary & Script Depth (25 pts)
            val paraCount = recapResult?.paragraphs?.size ?: 0
            val totalChars = recapResult?.paragraphs?.sumOf { it.trim().length } ?: 0
            val scriptCriterion = when {
                paraCount >= 3 && totalChars >= 160 -> FairUseAuditCriterion(
                    id = "commentary",
                    titleMm = "Transformative Commentary ($paraCount ပိုဒ်)",
                    detail = "မူရင်းအသံအစား ကိုယ်ပိုင်သုံးသပ်ချက် ဇာတ်ညွှန်း ပြည့်စုံစွာ ပါဝင်သည်",
                    status = FairUseCheckStatus.PASS,
                    pointsEarned = 25,
                    maxPoints = 25,
                )
                paraCount >= 1 && totalChars >= 30 -> FairUseAuditCriterion(
                    id = "commentary",
                    titleMm = "Commentary Script ($paraCount ပိုဒ်)",
                    detail = "ဇာတ်ညွှန်း ၃ ပိုဒ်နှင့်အထက် ထည့်လျှင် Transformative Value ပိုမြင့်မည်",
                    status = FairUseCheckStatus.WARNING,
                    pointsEarned = 15,
                    maxPoints = 25,
                )
                else -> FairUseAuditCriterion(
                    id = "commentary",
                    titleMm = "Original Commentary မရှိသေးပါ",
                    detail = "Recap ဇာတ်ညွှန်းထုတ်ပြီး အသံပြန်ထည့်မှ Fair Use အကျုံးဝင်မည်",
                    status = FairUseCheckStatus.RISK,
                    pointsEarned = 4,
                    maxPoints = 25,
                )
            }
            add(scriptCriterion)

            // 2. Clip Duration & Scene Slicing Discipline (25 pts)
            val maxClipSec = timelineClips.maxOfOrNull { (it.rawDurationMs / 1000.0) }
            val shieldSlicesSafe = shieldConfig.enabled &&
                shieldConfig.autoSliceEnabled &&
                shieldConfig.sliceIntervalSec <= safeMaxSec
            val clipsCriterion = when {
                timelineClips.isNotEmpty() && maxClipSec != null && maxClipSec <= safeMaxSec + 0.5 -> FairUseAuditCriterion(
                    id = "clip_length",
                    titleMm = "Short Clips Ready (<= ${safeMaxSec}s)",
                    detail = "${config.platform.label} အတွက် Clip တစ်ခုချင်းစီ အချိန်တို ဖြတ်တောက်ပြီးဖြစ်သည်",
                    status = FairUseCheckStatus.PASS,
                    pointsEarned = 25,
                    maxPoints = 25,
                )
                shieldSlicesSafe -> FairUseAuditCriterion(
                    id = "clip_length",
                    titleMm = "Auto-Slice ${shieldConfig.sliceIntervalSec}s Active",
                    detail = "Export ထုတ်ချိန်တွင် ${shieldConfig.sliceIntervalSec}s စီ အလိုအလျောက် ဖြတ်ပေးမည်",
                    status = FairUseCheckStatus.PASS,
                    pointsEarned = 25,
                    maxPoints = 25,
                )
                config.autoSliceShortClips -> FairUseAuditCriterion(
                    id = "clip_length",
                    titleMm = "Clip ရှည်နေနိုင်သည် (Auto-Fix သုံးပါ)",
                    detail = "Auto-Fix နှိပ်ပါက ${safeMaxSec}s စီ အလိုအလျောက် ဖြတ်စီပေးမည်",
                    status = FairUseCheckStatus.WARNING,
                    pointsEarned = 12,
                    maxPoints = 25,
                )
                else -> FairUseAuditCriterion(
                    id = "clip_length",
                    titleMm = "Raw Clip ရှည်လွန်းနိုင်သည် (> ${safeMaxSec}s)",
                    detail = "မူရင်း Scene ရှည်များကို ${safeMaxSec}s ထက်တိုအောင် ဖြတ်မှ Content ID လွတ်မည်",
                    status = FairUseCheckStatus.RISK,
                    pointsEarned = 5,
                    maxPoints = 25,
                )
            }
            add(clipsCriterion)

            // 3. Audio Transformation & Voice Dominance (20 pts)
            val hasPitchShield = syncConfig.hasAudioFingerprintShield()
            val audioCriterion = when {
                syncConfig.duckOriginalAudio &&
                    syncConfig.duckedOriginalGain <= 0.25f &&
                    syncConfig.voiceOverGain >= 0.9f -> FairUseAuditCriterion(
                    id = "audio_mix",
                    titleMm = if (hasPitchShield) {
                        "Voice Dominance + Audio Pitch Shield Active"
                    } else {
                        "Voice-Over Dominance (Raw Audio Ducked)"
                    },
                    detail = if (hasPitchShield) {
                        "မူရင်းအသံ Pitch/EQ ပြောင်းလဲကာကွယ်ထားပြီး Narrator အသံကို ဦးစားပေးထားသည်"
                    } else {
                        "နောက်ခံမူရင်းအသံ လျှော့ချပြီး Narrator အသံကို ဦးစားပေးထားသည်"
                    },
                    status = FairUseCheckStatus.PASS,
                    pointsEarned = 20,
                    maxPoints = 20,
                )
                syncConfig.duckOriginalAudio || hasPitchShield -> FairUseAuditCriterion(
                    id = "audio_mix",
                    titleMm = if (hasPitchShield) "Audio Pitch Shield On (Ducking Moderate)" else "Audio Ducking Moderate",
                    detail = "မူရင်း Background အသံကို 15% အောက်ထပ်လျှော့ပါက ပိုလုံခြုံမည်",
                    status = FairUseCheckStatus.WARNING,
                    pointsEarned = if (syncConfig.duckOriginalAudio && hasPitchShield) 16 else 12,
                    maxPoints = 20,
                )
                else -> FairUseAuditCriterion(
                    id = "audio_mix",
                    titleMm = "Original Audio Ducking ပိတ်ထားသည်",
                    detail = "မူရင်းအသံအပြည့်ပါနေလျှင် Audio Copyright Claim ထိနိုင်သည်",
                    status = FairUseCheckStatus.RISK,
                    pointsEarned = 4,
                    maxPoints = 20,
                )
            }
            add(audioCriterion)

            // 4. Visual Transform & Creator Identity (15 pts)
            val shieldScore = CopyrightShieldEngine.estimateProtectionScore(shieldConfig)
            val visualCriterion = when {
                shieldConfig.enabled && shieldScore >= 30 -> FairUseAuditCriterion(
                    id = "visual_transform",
                    titleMm = "Visual Transform Active (Shield $shieldScore%)",
                    detail = "Micro-Zoom / Color LUT / Frame Transform ဖြင့် မူရင်းနှင့် ကွဲပြားအောင် ပြင်ထားသည်",
                    status = FairUseCheckStatus.PASS,
                    pointsEarned = 15,
                    maxPoints = 15,
                )
                shieldConfig.enabled || watermarkEnabled || hardsubMaskEnabled -> FairUseAuditCriterion(
                    id = "visual_transform",
                    titleMm = "Light Visual Identity",
                    detail = "Copyright Shield Preset ဖွင့်ထားပါက Visual Fingerprint ပိုကင်းရှင်းမည်",
                    status = FairUseCheckStatus.WARNING,
                    pointsEarned = 9,
                    maxPoints = 15,
                )
                else -> FairUseAuditCriterion(
                    id = "visual_transform",
                    titleMm = "Visual Transform မဖွင့်ရသေးပါ",
                    detail = "Reels Safe Shield သို့မဟုတ် Channel Watermark ထည့်သင့်သည်",
                    status = FairUseCheckStatus.RISK,
                    pointsEarned = 2,
                    maxPoints = 15,
                )
            }
            add(visualCriterion)

            // 5. Legal Attribution & Fair Use Disclaimer (15 pts)
            val hasCustomCredit = effectiveCreator.isNotBlank() || config.originalWorkTitle.isNotBlank()
            val legalCriterion = when {
                disclaimerConfig.enabled && disclaimerConfig.text.isNotBlank() && hasCustomCredit -> FairUseAuditCriterion(
                    id = "legal_credit",
                    titleMm = "Fair Use Notice + Source Credit",
                    detail = "မူရင်းဖန်တီးသူ Credit နှင့် Section 107 Fair Use စာတန်း ပါဝင်ပြီးဖြစ်သည်",
                    status = FairUseCheckStatus.PASS,
                    pointsEarned = 15,
                    maxPoints = 15,
                )
                disclaimerConfig.enabled && disclaimerConfig.text.isNotBlank() -> FairUseAuditCriterion(
                    id = "legal_credit",
                    titleMm = "Disclaimer On (Creator Credit ထည့်နိုင်သည်)",
                    detail = "Studio / မူရင်းဖန်တီးသူ နာမည်ထည့်ပါက ခိုင်မာမှု ၁၀၀% ပြည့်မည်",
                    status = FairUseCheckStatus.WARNING,
                    pointsEarned = 11,
                    maxPoints = 15,
                )
                else -> FairUseAuditCriterion(
                    id = "legal_credit",
                    titleMm = "Fair Use Disclaimer ပိတ်ထားသည်",
                    detail = "ဗီဒီယိုအဆုံးနှင့် Description တွင် Fair Use ရှင်းလင်းချက် ထည့်ပေးသင့်သည်",
                    status = FairUseCheckStatus.RISK,
                    pointsEarned = 0,
                    maxPoints = 15,
                )
            }
            add(legalCriterion)
        }

        val overallScore = criteria.sumOf { it.pointsEarned }.coerceIn(0, 100)
        val (tierMm, tierBadge) = when {
            overallScore >= 80 -> "ဘေးကင်း (Safe Transformative)" to "Safe Fair Use"
            overallScore >= 55 -> "အသင့်အတင့် (Needs Boost)" to "Moderate"
            else -> "Claim ထိနိုင်ခြေမြင့် (High Risk)" to "High Risk"
        }

        val videoCardText = buildVideoCardDisclaimer(
            workTitle = effectiveTitle,
            creator = effectiveCreator,
            platform = config.platform,
        )
        val descriptionBlock = buildDescriptionCreditBlock(
            workTitle = effectiveTitle,
            creator = effectiveCreator,
            platform = config.platform,
            recapResult = recapResult,
        )
        val youtubePackage = buildYouTubeUploadPackage(
            workTitle = effectiveTitle,
            creator = effectiveCreator,
            recapResult = recapResult,
        )
        val disputeText = buildDisputeAppealStatement(
            workTitle = effectiveTitle,
            creator = effectiveCreator,
            platform = config.platform,
            maxClipSec = safeMaxSec,
        )

        return SmartFairUseReport(
            overallScore = overallScore,
            riskTierLabelMm = tierMm,
            riskTierBadge = tierBadge,
            recommendedMaxClipSeconds = safeMaxSec,
            criteria = criteria,
            videoCardDisclaimerText = videoCardText,
            descriptionCreditBlock = descriptionBlock,
            youtubeUploadPackage = youtubePackage,
            disputeAppealStatement = disputeText,
            canAutoFix = overallScore < 90,
        )
    }

    fun buildVideoCardDisclaimer(
        workTitle: String,
        creator: String,
        platform: FairUsePlatformTarget,
    ): String {
        val creditPart = if (creator.isNotBlank()) " (Credit: $creator)" else ""
        return "Fair Use Disclaimer (17 U.S.C. § 107): \"$workTitle\"$creditPart ကို ${platform.label} အတွက် ဝေဖန်သုံးသပ်ချက်၊ ပညာပေးနှင့် မြန်မာဘာသာ ဇာတ်လမ်းအနှစ်ချုပ် (Transformative Recap) အဖြစ်သာ ပြန်လည်တင်ဆက်ထားပါသည်။"
    }

    fun buildDescriptionCreditBlock(
        workTitle: String,
        creator: String,
        platform: FairUsePlatformTarget,
        recapResult: RecapResult?,
    ): String = buildString {
        append("🎬 Featured Work: $workTitle\n")
        if (creator.isNotBlank()) {
            append("©️ Original Rights Holder / Studio: $creator\n")
        }
        append("📱 Format: ${platform.label} Transformative Burmese Recap & Commentary\n\n")
        append("⚖️ Copyright Disclaimer Under Section 107 of the Copyright Act 1976 (17 U.S.C. § 107):\n")
        append("Allowance is made for \"fair use\" for purposes such as criticism, comment, news reporting, teaching, scholarship, and research. ")
        append("This video features original Burmese narration, analytical commentary, brief edited visual excerpts, and educational subtitles and does not substitute for the original work.\n\n")
        if (recapResult != null) {
            append("🗣️ ဤဗီဒီယိုသည် မူရင်းဖန်တီးမှုကို မြန်မာစကားပြေ ဝေဖန်သုံးသပ်ချက်ဖြင့်သာ ပြန်လည်တင်ဆက်ထားခြင်း ဖြစ်ပါသည်။")
        }
    }.trim()

    fun buildDisputeAppealStatement(
        workTitle: String,
        creator: String,
        platform: FairUsePlatformTarget,
        maxClipSec: Int,
    ): String {
        val holderRef = if (creator.isNotBlank()) " owned by $creator" else ""
        return "Dispute Reason: Fair Use (17 U.S.C. § 107) — Transformative Review & Commentary.\n" +
            "This ${platform.label} upload is an original Burmese-language critique and narrative recap of \"$workTitle\"$holderRef. " +
            "It uses only brief, non-sequential visual excerpts (<= ${maxClipSec}s per segment) paired with original voice-over commentary, ducked background audio, custom transformative framing, and translated educational subtitles. " +
            "The work adds new expression and commentary without acting as a market replacement for the original media."
    }

    internal fun formatChapterTimestamp(timeMs: Long): String {
        val totalSec = (timeMs.coerceAtLeast(0L) / 1000L)
        val hrs = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return if (hrs > 0L) {
            String.format(java.util.Locale.US, "%d:%02d:%02d", hrs, mins, secs)
        } else {
            String.format(java.util.Locale.US, "%02d:%02d", mins, secs)
        }
    }

    private fun compactChapterLabel(raw: String, fallback: String): String {
        val cleaned = raw
            .replace(Regex("""\s+"""), " ")
            .trim()
            .trim('။', '၊', '.', ',', '!', '?')
        if (cleaned.isEmpty()) return fallback
        return if (cleaned.length <= 36) cleaned else cleaned.take(35).trimEnd() + "…"
    }

    fun buildYouTubeChaptersBlock(recapResult: RecapResult?): String {
        if (recapResult == null) {
            return "00:00 အဖွင့်နှင့် အဓိကမိတ်ဆက်\n00:30 ဇာတ်လမ်းအကျဉ်းချုပ်နှင့် သုံးသပ်ချက်\n01:00 နောက်ဆုံးအလှည့်အပြောင်းနှင့် နိဂုံး"
        }
        val durationMs = recapResult.durationMs.coerceAtLeast(30_000L)
        val cues = recapResult.srtCues.filter { it.text.isNotBlank() }
        val paragraphs = recapResult.paragraphs.filter { it.isNotBlank() }
        val targetChapters = when {
            durationMs >= 300_000L -> 6
            durationMs >= 150_000L -> 5
            durationMs >= 60_000L -> 4
            else -> 3
        }

        val lines = mutableListOf<String>()
        if (cues.size >= targetChapters) {
            val step = cues.size.toDouble() / targetChapters.toDouble()
            var lastSec = -1L
            for (i in 0 until targetChapters) {
                val cue = cues[(i * step).toInt().coerceIn(0, cues.lastIndex)]
                val rawSec = if (i == 0) 0L else (cue.startMs.coerceAtLeast(0L) / 1000L)
                val sec = if (i == 0) 0L else maxOf(rawSec, lastSec + 10L)
                lastSec = sec
                val fallback = if (i == 0) "အဖွင့်မိတ်ဆက်" else "အပိုင်း ${i + 1}"
                lines += "${formatChapterTimestamp(sec * 1000L)} ${compactChapterLabel(cue.text, fallback)}"
            }
        } else if (paragraphs.size >= 3) {
            val count = min(paragraphs.size, targetChapters)
            val strideMs = (durationMs / count.toLong()).coerceAtLeast(10_000L)
            for (i in 0 until count) {
                val ms = if (i == 0) 0L else i * strideMs
                val fallback = if (i == 0) "အဖွင့်မိတ်ဆက်" else "အပိုင်း ${i + 1}"
                lines += "${formatChapterTimestamp(ms)} ${compactChapterLabel(paragraphs[i], fallback)}"
            }
        } else {
            val strideMs = (durationMs / 3L).coerceAtLeast(10_000L)
            lines += "00:00 အဖွင့်မိတ်ဆက်"
            lines += "${formatChapterTimestamp(strideMs)} ဇာတ်လမ်းအဓိကအပိုင်း"
            lines += "${formatChapterTimestamp(strideMs * 2L)} နိဂုံးနှင့် သုံးသပ်ချက်"
        }
        return lines.joinToString("\n")
    }

    fun buildYouTubeUploadPackage(
        workTitle: String,
        creator: String,
        recapResult: RecapResult?,
    ): String {
        val chapters = buildYouTubeChaptersBlock(recapResult)
        val creditBlock = buildDescriptionCreditBlock(
            workTitle = workTitle,
            creator = creator,
            platform = FairUsePlatformTarget.YOUTUBE,
            recapResult = recapResult,
        )
        return buildString {
            append("⏱️ YouTube Chapters:\n")
            append(chapters)
            append("\n\n")
            append(creditBlock)
            append("\n\n#MovieRecap #MyanmarRecap #FairUse #FilmReview #ဇာတ်လမ်းအကျဉ်းချုပ်")
        }.trim()
    }

    fun buildAutoFixPlan(
        config: SmartFairUseConfig,
        currentShield: CopyrightShieldConfig,
        currentSyncConfig: AudioVideoSyncConfig,
        currentClips: List<TimelineClip>,
        recapResult: RecapResult?,
    ): SmartFairUseOptimizationPlan {
        val safeMaxSec = config.platform.maxSafeClipSeconds.coerceIn(3, 12)
        val effectiveTitle = config.originalWorkTitle.trim()
            .ifBlank { recapResult?.sourceTitle?.trim().orEmpty() }
            .ifBlank { "Original Video / Film" }
        val effectiveCreator = config.originalCreatorOrStudio.trim()

        val disclaimerText = buildVideoCardDisclaimer(
            workTitle = effectiveTitle,
            creator = effectiveCreator,
            platform = config.platform,
        )

        val isYouTube = config.platform == FairUsePlatformTarget.YOUTUBE
        val baseShield = if (currentShield.enabled) {
            currentShield
        } else if (isYouTube) {
            CopyrightShieldEngine.applyPreset(CopyrightShieldPreset.YOUTUBE_SAFE)
        } else {
            CopyrightShieldEngine.applyPreset(CopyrightShieldPreset.REELS_SAFE)
        }
        val effectiveSliceCap = if (isYouTube) min(safeMaxSec, 5) else safeMaxSec
        val nextShield = CopyrightShieldEngine.sanitizeConfig(
            baseShield.copy(
                enabled = true,
                autoSliceEnabled = config.autoSliceShortClips,
                sliceIntervalSec = min(baseShield.sliceIntervalSec, effectiveSliceCap).coerceIn(3, 12),
                bypassSpeedMultiplier = baseShield.bypassSpeedMultiplier.coerceAtLeast(1.04f),
                bloodFilterEnabled = if (isYouTube) true else baseShield.bloodFilterEnabled,
            )
        )

        val nextSync = currentSyncConfig.copy(
            duckOriginalAudio = true,
            duckedOriginalGain = if (config.lowerRawMovieAudio) {
                min(currentSyncConfig.duckedOriginalGain, 0.14f).coerceIn(0.0f, 0.25f)
            } else {
                currentSyncConfig.duckedOriginalGain
            },
            originalAudioGain = if (config.lowerRawMovieAudio) {
                min(currentSyncConfig.originalAudioGain, 0.45f).coerceIn(0.0f, 1.0f)
            } else {
                currentSyncConfig.originalAudioGain
            },
            backgroundBoostGain = if (config.lowerRawMovieAudio) {
                min(currentSyncConfig.backgroundBoostGain, 0.45f).coerceIn(0.0f, 1.0f)
            } else {
                currentSyncConfig.backgroundBoostGain
            },
            voiceOverGain = currentSyncConfig.voiceOverGain.coerceAtLeast(1.05f),
            originalPitchShift = if (kotlin.math.abs(currentSyncConfig.originalPitchShift - 1.0f) >= 0.015f) {
                currentSyncConfig.originalPitchShift
            } else {
                0.97f
            },
            antiFingerprintEqEnabled = true,
        )

        val slicedClips = if (currentClips.isNotEmpty() && config.autoSliceShortClips) {
            CopyrightShieldEngine.sliceClipsForCopyrightBypass(
                clips = currentClips,
                intervalSec = nextShield.sliceIntervalSec,
                baseSpeed = nextShield.bypassSpeedMultiplier,
                alternateJitter = nextShield.alternateSpeedJitter,
            )
        } else {
            currentClips
        }

        return SmartFairUseOptimizationPlan(
            disclaimerConfig = AutoDisclaimerConfig(
                enabled = true,
                text = disclaimerText,
            ),
            shieldConfig = nextShield,
            syncConfig = nextSync,
            slicedClips = slicedClips,
        )
    }
}

interface SmartFairUseStore {
    val state: StateFlow<SmartFairUseConfig>
    fun update(transform: (SmartFairUseConfig) -> SmartFairUseConfig)
}

class SharedPreferencesSmartFairUseStore(
    context: Context,
) : SmartFairUseStore {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE,
    )

    private val _state = MutableStateFlow(loadState())
    override val state: StateFlow<SmartFairUseConfig> = _state.asStateFlow()

    override fun update(transform: (SmartFairUseConfig) -> SmartFairUseConfig) {
        val next = transform(_state.value)
        persist(next)
        _state.value = next
    }

    private fun persist(config: SmartFairUseConfig) {
        prefs.edit()
            .putBoolean(KEY_ENABLED, config.enabled)
            .putString(KEY_PLATFORM, config.platform.name)
            .putString(KEY_WORK_TITLE, config.originalWorkTitle)
            .putString(KEY_CREATOR, config.originalCreatorOrStudio)
            .putBoolean(KEY_AUTO_SLICE, config.autoSliceShortClips)
            .putBoolean(KEY_LOWER_AUDIO, config.lowerRawMovieAudio)
            .apply()
    }

    private fun loadState(): SmartFairUseConfig {
        val platformName = prefs.safeString(KEY_PLATFORM, FairUsePlatformTarget.YOUTUBE.name)
        val platform = FairUsePlatformTarget.entries.firstOrNull { it.name == platformName }
            ?: FairUsePlatformTarget.YOUTUBE
        return SmartFairUseConfig(
            enabled = prefs.safeBoolean(KEY_ENABLED, true),
            platform = platform,
            originalWorkTitle = prefs.safeString(KEY_WORK_TITLE, "").orEmpty(),
            originalCreatorOrStudio = prefs.safeString(KEY_CREATOR, "").orEmpty(),
            autoSliceShortClips = prefs.safeBoolean(KEY_AUTO_SLICE, true),
            lowerRawMovieAudio = prefs.safeBoolean(KEY_LOWER_AUDIO, true),
        )
    }

    companion object {
        private const val PREFS_NAME = "mini_recap_smart_fair_use_prefs"
        private const val KEY_ENABLED = "fair_use_enabled"
        private const val KEY_PLATFORM = "fair_use_platform"
        private const val KEY_WORK_TITLE = "fair_use_work_title"
        private const val KEY_CREATOR = "fair_use_creator"
        private const val KEY_AUTO_SLICE = "fair_use_auto_slice"
        private const val KEY_LOWER_AUDIO = "fair_use_lower_audio"
    }
}
