package com.example.data

import android.net.Uri
import com.example.model.DashboardTool
import com.example.model.LONG_FORM_THRESHOLD_MS
import com.example.model.MAX_RECAP_DURATION_MS
import com.example.model.MAX_VIDEO_DURATION_MS
import com.example.model.ProcessingStage
import com.example.model.RECAP_15_MIN_LIMIT_WARNING_MM
import com.example.model.RecapRequest
import com.example.model.RecapResult
import com.example.model.RecapTargetLanguage
import kotlinx.coroutines.delay

/**
 * Single abstraction for video transcription, script remixing, news video generation,
 * and translated long-form (up to 1 hour) recap/SRT generation.
 */
interface RecapAiRepository {
    suspend fun generateBurmeseRecap(
        request: RecapRequest,
        onStageChanged: (ProcessingStage, Float) -> Unit,
    ): RecapResult

    suspend fun generateLongFormRecap(
        request: RecapRequest,
        onProgressDetail: (ProcessingStage, Float, String?) -> Unit,
    ): RecapResult = generateBurmeseRecap(request) { stage, progress ->
        onProgressDetail(stage, progress, null)
    }
}

/**
 * Placeholder implementation used when no API key is configured.
 * Supports multi-window preview output up to 1 hour so users can test timeline & chunk splitting.
 */
class PlaceholderRecapAiRepository : RecapAiRepository {

    override suspend fun generateBurmeseRecap(
        request: RecapRequest,
        onStageChanged: (ProcessingStage, Float) -> Unit,
    ): RecapResult = generateLongFormRecap(request) { stage, progress, _ ->
        onStageChanged(stage, progress)
    }

    override suspend fun generateLongFormRecap(
        request: RecapRequest,
        onProgressDetail: (ProcessingStage, Float, String?) -> Unit,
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

        val urlMeta = (request as? RecapRequest.VideoUrl)?.extractedMetadata
        val (sourceTitle, durationMs) = when (request) {
            is RecapRequest.LocalVideo -> request.info.displayName to request.info.durationMs
            is RecapRequest.VideoUrl -> {
                val resolvedTitle = urlMeta?.title?.takeIf { it.isNotBlank() } ?: extractUrlTitle(request.url)
                val resolvedDuration = (urlMeta?.durationMs?.takeIf { it > 0L }
                    ?: LongFormRecapEngine.estimateTextDurationMs(urlMeta?.captionText.orEmpty(), 90_000L)
                    ).coerceIn(15_000L, MAX_VIDEO_DURATION_MS)
                resolvedTitle to resolvedDuration
            }
            is RecapRequest.TextInput -> {
                val snippet = request.text.trim().lineSequence().firstOrNull().orEmpty().take(42)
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
            originalDurationMs = durationMs,
            windowMinutes = windowMinutes,
            selectedWindows = customWindows,
            maxRecapDurationMs = MAX_RECAP_DURATION_MS,
        )
        val windows = cappedPlan.windows
        val effectiveResultDurationMs = cappedPlan.effectiveDurationMs
        val wasTruncatedTo15Min = cappedPlan.wasTruncatedTo15Min
        val limitNotice = if (wasTruncatedTo15Min) RECAP_15_MIN_LIMIT_WARNING_MM else null

        onProgressDetail(
            ProcessingStage.EXTRACTING_AUDIO,
            0.18f,
            if (wasTruncatedTo15Min) {
                RECAP_15_MIN_LIMIT_WARNING_MM
            } else {
                "Scanning ${SrtFormatter.formatDurationReadable(effectiveResultDurationMs)} (${windows.size} part(s))…"
            },
        )
        delay(300L)

        onProgressDetail(ProcessingStage.TRANSCRIBING, 0.44f, "${windows.size} window(s) • ${targetLang.label}")
        delay(350L)

        if (customWindows.isEmpty() && windows.size <= 1 && effectiveResultDurationMs <= LONG_FORM_THRESHOLD_MS) {
            onProgressDetail(ProcessingStage.WRITING_BURMESE_SCRIPT, 0.78f, null)
            delay(350L)
            val paragraphs = buildSampleParagraphs(sourceTitle, request, toolUsed, targetLang)
            val cues = SrtFormatter.buildCues(paragraphs, effectiveResultDurationMs)
            val srtContent = SrtFormatter.renderSrt(cues)
            onProgressDetail(ProcessingStage.BUILDING_SUBTITLES, 1.0f, null)

            return RecapResult(
                sourceTitle = sourceTitle,
                durationMs = effectiveResultDurationMs,
                paragraphs = paragraphs,
                srtCues = cues,
                srtContent = srtContent,
                isDemoOutput = true,
                toolUsed = toolUsed,
                targetLanguage = targetLang,
                processedChunkCount = 1,
                isTruncatedAtMaxLimit = wasTruncatedTo15Min,
                sourceOriginalDurationMs = cappedPlan.originalDurationMs,
                limitNoticeMessage = limitNotice,
            )
        }

        val perWindowParagraphs = mutableListOf<List<String>>()
        windows.forEachIndexed { idx, w ->
            val progress = 0.50f + ((idx + 1).toFloat() / windows.size.toFloat()) * 0.36f
            onProgressDetail(
                ProcessingStage.WRITING_BURMESE_SCRIPT,
                progress,
                ChunkProgressAndSpeakerEngine.formatStructuredChunkMarker(
                    completedChunks = idx,
                    totalChunks = windows.size,
                    currentChunkIndex = idx,
                    cleanDetail = "Part ${idx + 1}/${windows.size} (${w.label}) • ${targetLang.label}",
                ),
            )
            delay(180L)
            perWindowParagraphs += buildWindowDemoParagraphs(sourceTitle, w.chunkIndex + 1, w.totalChunks, w.label, targetLang)
        }

        val allParagraphs = perWindowParagraphs.flatten()
        val cues = if (customWindows.isNotEmpty()) {
            VideoPartSplitterEngine.buildRelativeSelectedCues(perWindowParagraphs, windows)
        } else {
            LongFormRecapEngine.buildWindowedCues(perWindowParagraphs, windows)
        }
        val srtContent = SrtFormatter.renderSrt(cues)
        onProgressDetail(
            ProcessingStage.BUILDING_SUBTITLES,
            1.0f,
            ChunkProgressAndSpeakerEngine.formatStructuredChunkMarker(
                completedChunks = windows.size,
                totalChunks = windows.size,
                currentChunkIndex = (windows.size - 1).coerceAtLeast(0),
                cleanDetail = "${windows.size} part(s) aligned",
            ),
        )

        return RecapResult(
            sourceTitle = sourceTitle,
            durationMs = effectiveResultDurationMs,
            paragraphs = allParagraphs,
            srtCues = cues,
            srtContent = srtContent,
            isDemoOutput = true,
            toolUsed = toolUsed,
            targetLanguage = targetLang,
            processedChunkCount = windows.size,
            isTruncatedAtMaxLimit = wasTruncatedTo15Min,
            sourceOriginalDurationMs = cappedPlan.originalDurationMs,
            limitNoticeMessage = limitNotice,
        )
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

    private fun buildWindowDemoParagraphs(
        sourceTitle: String,
        partNum: Int,
        totalParts: Int,
        windowLabel: String,
        targetLanguage: RecapTargetLanguage,
    ): List<String> = when (targetLanguage) {
        RecapTargetLanguage.ENGLISH -> listOf(
            "Part $partNum/$totalParts ($windowLabel) — Translated summary for \"$sourceTitle\" focusing on key developments in this chapter.",
            "Core dialogue and plot progression during $windowLabel are condensed cleanly for voice-over narration and timed captions.",
        )
        else -> listOf(
            "အပိုင်း $partNum / $totalParts ($windowLabel) — \"$sourceTitle\" ၏ ဤအချိန်ပိုင်းအတွင်း အဓိကဖြစ်ရပ်များကို ဘာသာပြန် အနှစ်ချုပ်တင်ပြထားပါသည်။",
            "$windowLabel အတွင်း ဇာတ်လမ်းအလှည့်အပြောင်းနှင့် အရေးကြီးစကားပြောခန်းများကို စကားပြေပုံစံဖြင့် စီစဉ်ဖော်ပြထားပါသည်။",
        )
    }

    private fun buildSampleParagraphs(
        sourceTitle: String,
        request: RecapRequest,
        toolUsed: DashboardTool,
        targetLanguage: RecapTargetLanguage,
    ): List<String> {
        val durationLabel = when (request) {
            is RecapRequest.LocalVideo -> SrtFormatter.formatDurationReadable(request.info.durationMs)
            is RecapRequest.VideoUrl -> SrtFormatter.formatDurationReadable(
                (request.extractedMetadata?.durationMs ?: 90_000L).coerceIn(15_000L, MAX_VIDEO_DURATION_MS)
            )
            is RecapRequest.TextInput -> SrtFormatter.formatDurationReadable(
                LongFormRecapEngine.estimateTextDurationMs(request.text, 75_000L)
            )
        }

        if (targetLanguage != RecapTargetLanguage.MYANMAR) {
            return listOf(
                "[$sourceTitle • $durationLabel] Translated Recap (${targetLanguage.promptName}) — Opening summary and central premise.",
                "Key middle developments, turning points, and important dialogue highlights translated smoothly for narration.",
                "Main analytical takeaways and concluding summary structured sequentially for .srt timing.",
                "Core thematic highlight and closing callout aligned cleanly with timestamps.",
                "Note: Demo translation preview generated without an active Gemini API key.",
            )
        }

        return when (toolUsed) {
            DashboardTool.NEWS_VIDEO -> listOf(
                "မင်္ဂလာပါ — ဒီနေ့အတွက် \"$sourceTitle\" ($durationLabel) သတင်းအကြောင်းအရာကို မြန်မာ သတင်းဗီဒီယို စကားပြေပုံစံဖြင့် တင်ဆက်ပေးလိုက်ပါတယ်။",
                "သတင်းအစပိုင်းမှာ အဓိကဖြစ်ပွားခဲ့တဲ့ အခြေအနေနဲ့ နောက်ခံအကြောင်းအရာကို ကြည့်ရှုသူတွေ နားလည်လွယ်အောင် အကျဉ်းချုပ် ဖော်ပြထားပါတယ်။",
                "အရေးကြီးဆုံး အချက်အလက်တွေနဲ့ ဆက်စပ်ပြောင်းလဲမှုတွေကို အဆင့်လိုက် ရှင်းလင်းတင်ပြထားပြီး စိတ်ဝင်စားဖွယ် အသေးစိတ်တွေကို ထည့်သွင်းထားပါတယ်။",
                "သက်ဆိုင်ရာ လေ့လာသုံးသပ်ချက်တွေအရ ဒီအဖြစ်အပျက်ဟာ လာမယ့်ရက်ပိုင်းအတွင်း ဆက်လက်စောင့်ကြည့်ရမယ့် အကြောင်းအရာတစ်ခု ဖြစ်ပါတယ်။",
                "နောက်ဆုံးအနေနဲ့ အနှစ်ချုပ်သတင်းစကားကို ပြန်လည်သုံးသပ်ပြပြီး ကြည့်ရှုပေးကြတဲ့ ပရိသတ်အားလုံးကို ကျေးဇူးတင်ကြောင်း ပြောကြားလိုပါတယ်။",
                "မှတ်ချက် — ဤစာသားသည် Gemini API Key မချိတ်ဆက်ရသေးမီ ပြသထားသော နမူနာ (Demo) မြန်မာ သတင်းဗီဒီယို Script ဖြစ်ပါသည်။"
            )
            DashboardTool.RECAP_TO_RECAP -> listOf(
                "မူရင်း Recap ဖြစ်တဲ့ \"$sourceTitle\" ($durationLabel) ကို ပိုမိုသွက်လက်ပြီး စိတ်ဝင်စားဖွယ်ကောင်းတဲ့ စကားပြေအသစ်အဖြစ် ပြန်လည်ဖန်တီးထားပါတယ်။",
                "အစပိုင်း ဇာတ်လမ်းမိတ်ဆက်ကို ကြည့်ရှုသူတွေ ချက်ချင်းစိတ်ဝင်စားသွားစေမယ့် Hook စာကြောင်းနဲ့ စတင်ပြင်ဆင်ထားပါတယ်။",
                "အလယ်ပိုင်း အဓိကအလှည့်အပြောင်းတွေကို ပိုမိုတိုတောင်းထိမိတဲ့ ဝါကျတွေနဲ့ ပြန်လည်စီစဉ်ပေးထားပါတယ်။",
                "ဇာတ်ကောင်တွေရဲ့ ခံစားချက်နဲ့ အရေးကြီးအခန်းကဏ္ဍတွေကို မြန်မာအသုံးအနှုန်း သဘာဝကျကျ ပေါ်လွင်အောင် ချယ်မှုန်းထားပါတယ်။",
                "နိဂုံးပိုင်းမှာတော့ ဇာတ်လမ်းတစ်ခုလုံးရဲ့ အနှစ်သာရကို ထိထိမိမိ ပြန်ချုပ်ပြပြီး နောက်ထပ်ကြည့်ချင်စိတ်ဖြစ်အောင် အဆုံးသတ်ထားပါတယ်။",
                "မှတ်ချက် — ဤစာသားသည် Gemini API Key မချိတ်ဆက်ရသေးမီ ပြသထားသော နမူနာ (Demo) Recap to Recap ရလဒ် ဖြစ်ပါသည်။"
            )
            DashboardTool.ORIGINAL_TO_RECAP -> listOf(
                "မူရင်းဗီဒီယို \"$sourceTitle\" ($durationLabel) ကို အစမှအဆုံး ဇာတ်ကြောင်းပြန်ပြောပြတဲ့ Original-to-Recap Storytelling ပုံစံဖြင့် တင်ဆက်ပေးလိုက်ပါတယ်။",
                "ဇာတ်လမ်းအစပိုင်းမှာတော့ အဓိကဇာတ်ကောင်တွေရဲ့ နေထိုင်မှုဘဝနဲ့ ဇာတ်အိမ်တည်ဆောက်ပုံကို စိတ်ဝင်စားဖွယ် စတင်မိတ်ဆက်ပြသထားပါတယ်။",
                "မူရင်းစကားပြောခန်းတွေကနေ ပေါ်ထွက်လာတဲ့ အဓိကပဋိပက္ခနဲ့ ဇာတ်ကောင်တွေကြားက တင်းမာမှုအလှည့်အပြောင်းတွေကို အဆင့်လိုက် ချိတ်ဆက်ပြောပြထားပါတယ်။",
                "အရေးကြီးဆုံး Climax အခန်းမှာတော့ ဇာတ်ကောင်တွေရဲ့ ဆုံးဖြတ်ချက်က ဇာတ်လမ်းတစ်ခုလုံးကို မထင်မှတ်ထားတဲ့ လမ်းကြောင်းဆီ ပြောင်းလဲသွားစေပါတယ်။",
                "နောက်ဆုံးအနေနဲ့ မူရင်းဗီဒီယိုထဲက ဇာတ်သိမ်းပိုင်းနဲ့ ကြည့်ရှုသူတွေ ရင်ထဲကျန်နေစေမယ့် အနှစ်သာရကို ထိထိမိမိ အဆုံးသတ်ပြောပြထားပါတယ်။",
                "မှတ်ချက် — ဤစာသားသည် Gemini API Key မချိတ်ဆက်ရသေးမီ ပြသထားသော နမူနာ (Demo) Original Video -> Recap ရလဒ် ဖြစ်ပါသည်။"
            )
            else -> listOf(
                "ဒီတစ်ခေါက် ကြည့်ရှုထားတဲ့ \"$sourceTitle\" ($durationLabel) ဗီဒီယိုလေးထဲမှာ အဓိကအကြောင်းအရာကို စိတ်ဝင်စားဖွယ် စတင်မိတ်ဆက်ထားပါတယ်။",
                "ဗီဒီယိုအစပိုင်းမှာတော့ နေ့စဉ်ကြုံတွေ့ရတတ်တဲ့ ပြဿနာတစ်ခုကို ရိုးရှင်းပြီး နားလည်လွယ်တဲ့ ဥပမာတစ်ခုနဲ့ ရှင်းပြထားတာ တွေ့ရပါတယ်။",
                "အလယ်ပိုင်းမှာတော့ အရေးကြီးဆုံး အချက်အလက်တွေကို အဆင့်လိုက် ခွဲခြမ်းပြသထားပြီး အချိန်တိုအတွင်း အဓိကသဘောတရားကို မြင်သာစေပါတယ်။",
                "ဒီနည်းလမ်းကို လက်တွေ့အသုံးချတဲ့အခါ သတိထားသင့်တဲ့ အသေးစိတ်အချက်လေးတွေကိုလည်း စကားပြေလိုမျိုး ပေါ့ပေါ့ပါးပါး ထည့်သွင်းပြောကြားသွားပါတယ်။",
                "နောက်ဆုံးပိုင်းမှာတော့ အဓိက မှတ်သားစရာ အနှစ်ချုပ်ကို ပြန်လည်သုံးသပ်ပြပြီး ကြည့်ရှုသူတွေ ချက်ချင်းစမ်းသပ်ကြည့်နိုင်မယ့် အကြံပြုချက်နဲ့ အဆုံးသတ်ထားပါတယ်။",
                "မှတ်ချက် — ဤစာသားသည် Gemini API Key မချိတ်ဆက်ရသေးမီ ပြသထားသော နမူနာ (Demo) မြန်မာ Recap ဖြစ်ပါသည်။"
            )
        }
    }
}
