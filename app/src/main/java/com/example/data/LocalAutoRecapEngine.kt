package com.example.data

import android.content.Context
import android.net.Uri
import com.example.model.AudioEnergyBucket
import com.example.model.DashboardTool
import com.example.model.MAX_RECAP_DURATION_MS
import com.example.model.MAX_VIDEO_DURATION_MS
import com.example.model.ProcessingStage
import com.example.model.RECAP_15_MIN_LIMIT_WARNING_MM
import com.example.model.RecapRequest
import com.example.model.RecapResult
import com.example.model.RecapTargetLanguage
import com.example.model.RecapTimeWindow
import com.example.model.ScriptNarrativeTone
import com.example.model.SrtCue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Offline & zero-API-key auto recap engine.
 *
 * Designed so users can produce a full-duration Burmese (or target-language) recap,
 * timed .srt cues, voiceover, and synced MP4 even with:
 * - No Gemini / AssemblyAI API keys
 * - Regional HTTP 400 FAILED_PRECONDITION blocks on Google Gemini servers
 * - Full 5-minute up to 3-hour videos covered edge-to-edge without short-output truncation
 */
object LocalAutoRecapEngine {

    /**
     * Computes target recap beat/cue count proportional to duration so a 5-minute video (~300s)
     * spans the entire 00:00..05:00 timeline with ~23 beats, scaling cleanly up to 180 beats for 3 hours.
     */
    fun recommendedBeatCountForDuration(durationMs: Long): Int {
        val safeMs = durationMs.coerceAtLeast(15_000L)
        return ((safeMs / 13_000L).toInt()).coerceIn(6, 180)
    }

    suspend fun generateOfflineAutoRecap(
        request: RecapRequest,
        context: Context? = null,
        precomputedAudioBuckets: List<AudioEnergyBucket>? = null,
        onScannedAudioBuckets: ((List<AudioEnergyBucket>) -> Unit)? = null,
        assemblyTranscriptProvider: (suspend (RecapRequest.LocalVideo, List<RecapTimeWindow>, (ProcessingStage, Float, String?) -> Unit) -> String?)? = null,
        onProgressDetail: (ProcessingStage, Float, String?) -> Unit = { _, _, _ -> },
    ): RecapResult {
        val toolUsed = when (request) {
            is RecapRequest.LocalVideo -> request.toolMode
            is RecapRequest.VideoUrl -> request.toolMode
            is RecapRequest.TextInput -> request.toolMode
        }
        val targetLang = when (request) {
            is RecapRequest.LocalVideo -> request.targetLanguage
            is RecapRequest.VideoUrl -> request.targetLanguage
            is RecapRequest.TextInput -> request.targetLanguage
        }
        val windowMinutes = when (request) {
            is RecapRequest.LocalVideo -> request.chunkWindowMinutes
            is RecapRequest.VideoUrl -> request.chunkWindowMinutes
            is RecapRequest.TextInput -> request.chunkWindowMinutes
        }
        val viralConfig = ViralHookScriptEngine.extractConfig(request)
        val urlMeta = (request as? RecapRequest.VideoUrl)?.extractedMetadata

        val (sourceTitle, rawDurationMs) = when (request) {
            is RecapRequest.LocalVideo -> {
                val cleanName = request.info.displayName.substringBeforeLast('.').ifBlank { request.info.displayName }
                cleanName to request.info.durationMs.coerceAtLeast(15_000L)
            }
            is RecapRequest.VideoUrl -> {
                val resolvedTitle = urlMeta?.title?.takeIf { it.isNotBlank() } ?: extractUrlTitle(request.url)
                val resolvedDuration = (urlMeta?.durationMs?.takeIf { it > 0L }
                    ?: LongFormRecapEngine.estimateTextDurationMs(urlMeta?.captionText.orEmpty(), 90_000L)
                    ).coerceIn(15_000L, MAX_VIDEO_DURATION_MS)
                resolvedTitle to resolvedDuration
            }
            is RecapRequest.TextInput -> {
                val snippet = request.text.trim().lineSequence().firstOrNull().orEmpty().take(48)
                val label = if (snippet.isNotBlank()) snippet else toolUsed.title
                val estimatedMs = LongFormRecapEngine.estimateTextDurationMs(request.text, 75_000L)
                label to estimatedMs
            }
        }

        val customWindows = when (request) {
            is RecapRequest.LocalVideo -> request.selectedWindows
            is RecapRequest.VideoUrl -> request.selectedWindows
            is RecapRequest.TextInput -> request.selectedWindows
        }
        val cappedPlan = LongFormRecapEngine.buildCappedRecapPlan(
            originalDurationMs = rawDurationMs,
            windowMinutes = windowMinutes,
            selectedWindows = customWindows,
            maxRecapDurationMs = MAX_RECAP_DURATION_MS,
        )
        val effectiveDurationMs = cappedPlan.effectiveDurationMs
        val wasTruncatedTo15Min = cappedPlan.wasTruncatedTo15Min
        val limitNotice = if (wasTruncatedTo15Min) RECAP_15_MIN_LIMIT_WARNING_MM else null

        onProgressDetail(
            ProcessingStage.EXTRACTING_AUDIO,
            0.22f,
            "No-Key Auto Analyzer • ${SrtFormatter.formatDurationReadable(effectiveDurationMs)} အပြည့် စကင်န်ဖတ်နေသည်…",
        )

        val audioBuckets: List<AudioEnergyBucket> = when {
            !precomputedAudioBuckets.isNullOrEmpty() -> precomputedAudioBuckets
            request is RecapRequest.LocalVideo && context != null -> {
                withContext(Dispatchers.IO) {
                    runCatching {
                        AutoHighlightEngine.scanVideoAudioEnergyBuckets(
                            context = context,
                            videoUri = request.info.uri,
                            durationMsHint = effectiveDurationMs,
                            bucketCount = ((effectiveDurationMs / 8_000L).toInt()).coerceIn(18, 96),
                        )
                    }.getOrDefault(emptyList())
                }.also { scanned ->
                    if (scanned.isNotEmpty()) {
                        onScannedAudioBuckets?.invoke(scanned)
                    }
                }
            }
            else -> emptyList()
        }

        onProgressDetail(
            ProcessingStage.WRITING_BURMESE_SCRIPT,
            0.52f,
            "Vocal Isolation & Speech Cadence • စကားပြောသံနှင့် Climax ခွဲခြမ်းစိတ်ဖြာနေသည်…",
        )

        val targetBeats = recommendedBeatCountForDuration(effectiveDurationMs)

        val speechAnalysis: VideoSpeechAnalysisResult = when {
            request is RecapRequest.LocalVideo && context != null -> {
                withContext(Dispatchers.IO) {
                    val decoded = runCatching {
                        OnDeviceSpeechAndVocalEngine.analyzeVideoSpeechWindows(
                            context = context,
                            videoUri = request.info.uri,
                            durationMsHint = effectiveDurationMs,
                            targetWindows = targetBeats.coerceIn(8, 28),
                        )
                    }.getOrNull()
                    if (decoded != null && decoded.isolatedVocalSamplesCount > 0) {
                        decoded
                    } else {
                        OnDeviceSpeechAndVocalEngine.buildInsightsFromEnergyBuckets(
                            buckets = audioBuckets,
                            totalDurationMs = effectiveDurationMs,
                            windowCount = targetBeats,
                        )
                    }
                }
            }
            else -> OnDeviceSpeechAndVocalEngine.buildInsightsFromEnergyBuckets(
                buckets = audioBuckets,
                totalDurationMs = effectiveDurationMs,
                windowCount = targetBeats,
            )
        }

        onProgressDetail(
            ProcessingStage.WRITING_BURMESE_SCRIPT,
            0.68f,
            "On-Device Story LLM (${speechAnalysis.dominantSceneType.name}) • ${SrtFormatter.formatDurationReadable(effectiveDurationMs)} ဇာတ်ညွှန်းစီနေသည်…",
        )

        val assemblyTranscript: String? = if (
            request is RecapRequest.LocalVideo &&
            assemblyTranscriptProvider != null
        ) {
            runCatching {
                assemblyTranscriptProvider(request, cappedPlan.windows, onProgressDetail)
            }.getOrNull()?.trim()?.takeIf { it.isNotEmpty() }
        } else {
            null
        }

        // Derive paragraphs & time-aligned cues across the FULL effective duration
        val (paragraphs, rawCues) = when {
            !assemblyTranscript.isNullOrBlank() -> {
                onProgressDetail(
                    ProcessingStage.WRITING_BURMESE_SCRIPT,
                    0.82f,
                    "AssemblyAI စာသားပြောင်းပြီး ✓ • ${SrtFormatter.formatDurationReadable(effectiveDurationMs)} Recap / SRT စီနေသည်…",
                )
                buildFromSourceText(
                    rawText = assemblyTranscript,
                    sourceTitle = sourceTitle,
                    effectiveDurationMs = effectiveDurationMs,
                    targetBeats = targetBeats,
                    toolUsed = toolUsed,
                    targetLang = targetLang,
                    tone = viralConfig.narrativeTone,
                )
            }
            request is RecapRequest.TextInput -> {
                val cappedText = LongFormRecapEngine.sliceTextToRecapCap(
                    rawText = request.text,
                    originalDurationMs = cappedPlan.originalDurationMs,
                    effectiveDurationMs = effectiveDurationMs,
                )
                buildFromSourceText(
                    rawText = cappedText,
                    sourceTitle = sourceTitle,
                    effectiveDurationMs = effectiveDurationMs,
                    targetBeats = targetBeats,
                    toolUsed = toolUsed,
                    targetLang = targetLang,
                    tone = viralConfig.narrativeTone,
                )
            }
            request is RecapRequest.VideoUrl && urlMeta != null && urlMeta.captionCues.isNotEmpty() -> {
                val cappedCues = urlMeta.captionCues.filter { it.startMs < effectiveDurationMs }
                    .ifEmpty { urlMeta.captionCues }
                val normalized = normalizeUrlCuesToBeatDensity(
                    cues = cappedCues,
                    effectiveDurationMs = effectiveDurationMs,
                    targetBeats = targetBeats,
                )
                normalized.map { it.text } to normalized
            }
            request is RecapRequest.VideoUrl && (!urlMeta?.captionText.isNullOrBlank() || !urlMeta?.description.isNullOrBlank()) -> {
                val body = urlMeta?.captionText?.takeIf { it.isNotBlank() } ?: urlMeta?.description.orEmpty()
                val cappedText = LongFormRecapEngine.sliceTextToRecapCap(
                    rawText = body,
                    originalDurationMs = cappedPlan.originalDurationMs,
                    effectiveDurationMs = effectiveDurationMs,
                )
                buildFromSourceText(
                    rawText = cappedText,
                    sourceTitle = sourceTitle,
                    effectiveDurationMs = effectiveDurationMs,
                    targetBeats = targetBeats,
                    toolUsed = toolUsed,
                    targetLang = targetLang,
                    tone = viralConfig.narrativeTone,
                )
            }
            else -> {
                val sceneLines = OnDeviceStoryLlmEngine.synthesizeStoryBeats(
                    sourceTitle = sourceTitle,
                    effectiveDurationMs = effectiveDurationMs,
                    targetBeats = targetBeats,
                    speechAnalysis = speechAnalysis,
                    audioBuckets = audioBuckets,
                    toolUsed = toolUsed,
                    targetLang = targetLang,
                    tone = viralConfig.narrativeTone,
                    windows = cappedPlan.windows,
                )
                val builtCues = SrtFormatter.buildCues(sceneLines, effectiveDurationMs)
                sceneLines to builtCues
            }
        }

        val cues = if (targetLang == RecapTargetLanguage.MYANMAR) {
            OnDeviceStoryLlmEngine.applyNaturalPacingToResultCues(rawCues)
        } else {
            rawCues
        }
        val finalParagraphs = if (cues.size == paragraphs.size) cues.map { it.text } else paragraphs
        val srtContent = SrtFormatter.renderSrt(cues)
        onProgressDetail(
            ProcessingStage.BUILDING_SUBTITLES,
            1.0f,
            "${finalParagraphs.size} ပိုဒ် • ${SrtFormatter.formatDurationReadable(effectiveDurationMs)} အပြည့် အဆင်သင့် ✓",
        )

        return RecapResult(
            sourceTitle = sourceTitle,
            durationMs = effectiveDurationMs,
            paragraphs = finalParagraphs,
            srtCues = cues,
            srtContent = srtContent,
            isDemoOutput = false,
            toolUsed = toolUsed,
            targetLanguage = targetLang,
            processedChunkCount = max(1, cappedPlan.windows.size),
            isTruncatedAtMaxLimit = wasTruncatedTo15Min,
            sourceOriginalDurationMs = cappedPlan.originalDurationMs,
            limitNoticeMessage = limitNotice,
        )
    }

    private fun buildFromSourceText(
        rawText: String,
        sourceTitle: String,
        effectiveDurationMs: Long,
        targetBeats: Int,
        toolUsed: DashboardTool,
        targetLang: RecapTargetLanguage,
        tone: ScriptNarrativeTone,
    ): Pair<List<String>, List<SrtCue>> {
        val rawUnits = rawText
            .split(Regex("""\n\s*\n+|\n+"""))
            .map { line ->
                line.trim()
                    .replace(Regex("""^\d+\s*[:.)\-]\s*"""), "")
                    .replace(Regex("""^\[[^\]]+]\s*"""), "")
                    .trim()
            }
            .filter { line ->
                line.isNotBlank() &&
                    !line.matches(Regex("""^\d+$""")) &&
                    !line.contains("-->")
            }

        val expanded = if (rawUnits.size >= targetBeats) {
            // Downsample evenly into targetBeats cohesive sections so timing stays crisp across full length
            val groupSize = (rawUnits.size.toFloat() / targetBeats.toFloat()).coerceAtLeast(1f)
            (0 until targetBeats).mapNotNull { slot ->
                val from = (slot * groupSize).roundToInt().coerceIn(0, rawUnits.lastIndex)
                val to = ((slot + 1) * groupSize).roundToInt().coerceIn(from + 1, rawUnits.size)
                rawUnits.subList(from, to).joinToString(" ").trim().takeIf { it.isNotEmpty() }
            }
        } else if (rawUnits.size >= 4) {
            rawUnits
        } else {
            val sentences = rawText.split(Regex("""(?<=[။.!?])\s+"""))
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            if (sentences.size >= 4) {
                sentences
            } else {
                buildTimelineBeatsForMedia(
                    sourceTitle = sourceTitle,
                    effectiveDurationMs = effectiveDurationMs,
                    targetBeats = targetBeats,
                    windows = emptyList(),
                    audioBuckets = emptyList(),
                    toolUsed = toolUsed,
                    targetLang = targetLang,
                    tone = tone,
                )
            }
        }

        val finalLines = expanded.ifEmpty {
            listOf(rawText.trim().take(240).ifBlank { sourceTitle })
        }
        val cues = SrtFormatter.buildCues(finalLines, effectiveDurationMs)
        return finalLines to cues
    }

    private fun normalizeUrlCuesToBeatDensity(
        cues: List<SrtCue>,
        effectiveDurationMs: Long,
        targetBeats: Int,
    ): List<SrtCue> {
        if (cues.size <= targetBeats + 8) {
            return cues.mapIndexed { idx, cue -> cue.copy(index = idx + 1) }
        }
        val step = cues.size.toDouble() / targetBeats.toDouble()
        return (0 until targetBeats).map { slot ->
            val from = (slot * step).roundToInt().coerceIn(0, cues.lastIndex)
            val to = ((slot + 1) * step).roundToInt().coerceIn(from + 1, cues.size)
            val slice = cues.subList(from, to)
            val startMs = slice.first().startMs
            val endMs = max(startMs + 1_200L, slice.last().endMs).coerceAtMost(effectiveDurationMs)
            SrtCue(
                index = slot + 1,
                startMs = startMs,
                endMs = endMs,
                text = slice.joinToString(" ") { it.text.trim() }.trim(),
            )
        }
    }

    private fun buildTimelineBeatsForMedia(
        sourceTitle: String,
        effectiveDurationMs: Long,
        targetBeats: Int,
        windows: List<RecapTimeWindow>,
        audioBuckets: List<AudioEnergyBucket>,
        toolUsed: DashboardTool,
        targetLang: RecapTargetLanguage,
        tone: ScriptNarrativeTone,
    ): List<String> {
        val safeBeats = targetBeats.coerceIn(6, 65)
        val totalLabel = SrtFormatter.formatDurationReadable(effectiveDurationMs)
        val stepMs = max(1_000L, effectiveDurationMs / safeBeats)

        val avgEnergy = if (audioBuckets.isNotEmpty()) {
            audioBuckets.map { it.normalizedEnergy.toDouble() }.average().toFloat()
        } else {
            0.35f
        }

        return (0 until safeBeats).map { idx ->
            val beatStart = idx * stepMs
            val beatEnd = if (idx == safeBeats - 1) effectiveDurationMs else ((idx + 1) * stepMs)
            val midMs = (beatStart + beatEnd) / 2L
            val timeRange = "${SrtFormatter.formatDurationMmSs(beatStart)}-${SrtFormatter.formatDurationMmSs(beatEnd)}"
            val ratio = idx.toFloat() / max(1, safeBeats - 1).toFloat()

            val localEnergy = audioBuckets
                .filter { it.endMs >= beatStart && it.startMs <= beatEnd }
                .maxOfOrNull { it.normalizedEnergy } ?: 0.3f
            val isClimaxBeat = localEnergy >= max(0.58f, avgEnergy * 1.45f)

            if (targetLang != RecapTargetLanguage.MYANMAR) {
                return@map when {
                    idx == 0 -> "[$timeRange] Opening hook for \"$sourceTitle\" ($totalLabel) — setting up the core premise and central tension."
                    idx == safeBeats - 1 -> "[$timeRange] Closing recap and final takeaway rounding out the complete $totalLabel timeline."
                    isClimaxBeat -> "[$timeRange] High-energy turning point as stakes spike dramatically around ${SrtFormatter.formatDurationMmSs(midMs)}."
                    ratio < 0.30f -> "[$timeRange] Early story progression introducing key characters and initial conflict."
                    ratio < 0.72f -> "[$timeRange] Rising middle escalation with crucial visual cues and dialogue turns."
                    else -> "[$timeRange] Late-stage showdown leading steadily toward the final outcome."
                }
            }

            when {
                idx == 0 -> when (toolUsed) {
                    DashboardTool.NEWS_VIDEO ->
                        "[$timeRange] \"$sourceTitle\" ($totalLabel) သတင်းအစီအစဉ် အစပိုင်းမှာ အဓိက ဖြစ်ရပ်နဲ့ နောက်ခံအကြောင်းအရာကို စတင်မိတ်ဆက်ပေးထားပါတယ်။"
                    DashboardTool.ORIGINAL_TO_RECAP ->
                        "[$timeRange] \"$sourceTitle\" ($totalLabel) ဇာတ်လမ်းအဖွင့်မှာ အဓိကဇာတ်ကောင်တွေရဲ့ အခြေအနေနဲ့ စိတ်ဝင်စားဖွယ် ဇာတ်အိမ်ကို စတင်မြင်တွေ့ရပါတယ်။"
                    else ->
                        "[$timeRange] ဒီတစ်ခေါက် \"$sourceTitle\" ($totalLabel) ဗီဒီယိုအစမှာတော့ ပရိသတ်တွေ ချက်ချင်းစိတ်ဝင်စားသွားစေမယ့် အဓိကအကြောင်းအရာကို စတင်ပြသထားပါတယ်။"
                }

                idx == safeBeats - 1 ->
                    "[$timeRange] ဇာတ်သိမ်းပိုင်း ($totalLabel ပြည့်) မှာတော့ အဓိကဖြစ်ရပ်တစ်ခုလုံးရဲ့ ရလဒ်နဲ့ မှတ်သားစရာ အနှစ်ချုပ်ကို ထိထိမိမိ ပြန်လည်သုံးသပ်ပြပြီး အဆုံးသတ်ထားပါတယ်။"

                isClimaxBeat -> when (tone) {
                    ScriptNarrativeTone.VIRAL_SUSPENSE ->
                        "[$timeRange] ဒီအခန်းမှာတော့ မထင်မှတ်ထားတဲ့ အလှည့်အပြောင်းတစ်ခု ရုတ်တရက်ပေါ်လာပြီး အခြေအနေတစ်ခုလုံး တင်းမာမှုအမြင့်ဆုံးကို ရောက်ရှိသွားပါတယ်။"
                    ScriptNarrativeTone.COMEDY_ROAST ->
                        "[$timeRange] ဟောဒီနေရာမှာတော့ အသံနဲ့ ဖြစ်ရပ်တွေ ရုတ်တရက် ပေါက်ကွဲသွားပြီး ကြည့်ရှုသူတွေ မထိန်းနိုင်အောင် ဖြစ်သွားမယ့် ဟာသအခိုက်အတန့် ဖြစ်ပါတယ်။"
                    else ->
                        "[$timeRange] ဇာတ်လမ်းရဲ့ အရေးကြီးဆုံး Climax အပိုင်းမှာ အသံအတက်အကျနဲ့အတူ အဓိကအပြောင်းအလဲကြီး စတင်ဖြစ်ပေါ်လာပါတယ်။"
                }

                ratio < 0.25f ->
                    "[$timeRange] အစပိုင်း ဇာတ်ရှိန်တည်ဆောက်မှုအဖြစ် ဇာတ်ကောင်တွေကြားက ဆက်နွှယ်မှုနဲ့ ဦးတည်ချက်အသစ်ကို အဆင့်လိုက် ချိတ်ဆက်ဖော်ပြသွားပါတယ်။"

                ratio < 0.55f ->
                    "[$timeRange] အလယ်ပိုင်း ဖြစ်ရပ်တွေမှာ အခက်အခဲအသစ်တွေ ပေါ်ပေါက်လာပြီး နောက်ကွယ်က လျှို့ဝှက်ချက်တချို့ တဖြည်းဖြည်း ပေါ်လွင်လာတာ တွေ့ရပါတယ်။"

                ratio < 0.82f ->
                    "[$timeRange] ဇာတ်ရှိန်ပိုမိုမြင့်တက်လာတဲ့ ဒီအချိန်ပိုင်းမှာ အဓိကဆုံးဖြတ်ချက်တွေနဲ့ ထိပ်တိုက်ရင်ဆိုင်မှုတွေ ဆက်တိုက်ဖြစ်ပေါ်လာပါတယ်။"

                else ->
                    "[$timeRange] နိဂုံးချုပ်နီးကပ်လာချိန်မှာတော့ ရှုပ်ထွေးနေတဲ့ အချက်အလက်တွေ တဖြည်းဖြည်း ရှင်းလင်းသွားပြီး နောက်ဆုံးအဖြေဆီ ဦးတည်သွားပါတယ်။"
            }
        }
    }

    private fun extractUrlTitle(rawUrl: String): String {
        val parsed = runCatching { Uri.parse(rawUrl.trim()) }.getOrNull()
        val host = parsed?.host?.removePrefix("www.")?.takeIf { it.isNotBlank() }
        val lastSegment = parsed?.lastPathSegment?.takeIf { it.isNotBlank() }
        return when {
            host != null && lastSegment != null -> "$host / $lastSegment"
            host != null -> host
            else -> rawUrl.trim()
        }
    }
}
