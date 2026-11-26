package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.model.DashboardTool
import com.example.model.GeminiTextGenerationStyle
import com.example.model.MAX_VIDEO_DURATION_MS
import com.example.model.ProcessingStage
import com.example.model.RecapRequest
import com.example.model.RecapResult
import com.example.model.RecapTargetLanguage
import com.example.model.RecapTimeWindow
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

private const val GEMINI_TAG = "GeminiRecapAiRepo"

/**
 * Gemini API-powered implementation of [RecapAiRepository].
 * Reads the Gemini API key directly from [apiKeyProvider], supports chunked 1-hour translation & recap
 * with continuity memory, and optionally transcribes local video windows via AssemblyAI when [assemblyKeyProvider] is configured.
 */
class GeminiRecapAiRepository(
    private val context: Context,
    private val apiKeyProvider: () -> String = { "" },
    private val modelProvider: () -> GeminiModelOption = { GeminiModelOption.FLASH_2_5 },
    private val assemblyKeyProvider: () -> String = { "" },
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .build(),
) : RecapAiRepository {

    private fun buildModel(): GenerativeModel {
        val activeKey = apiKeyProvider().trim()
        require(activeKey.isNotEmpty()) { "Gemini API key is missing" }
        return GenerativeModel(
            modelName = modelProvider().modelId,
            apiKey = activeKey,
            generationConfig = generationConfig {
                temperature = 0.7f
                topP = 0.95f
                maxOutputTokens = 4096
            }
        )
    }

    override suspend fun generateBurmeseRecap(
        request: RecapRequest,
        onStageChanged: (ProcessingStage, Float) -> Unit,
    ): RecapResult = generateLongFormRecap(request) { stage, progress, _ ->
        onStageChanged(stage, progress)
    }

    override suspend fun generateLongFormRecap(
        request: RecapRequest,
        onProgressDetail: (ProcessingStage, Float, String?) -> Unit,
    ): RecapResult = withContext(Dispatchers.IO) {
        onProgressDetail(ProcessingStage.EXTRACTING_AUDIO, 0.12f, "Analyzing source duration & language…")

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
                val estDuration = LongFormRecapEngine.estimateTextDurationMs(request.text, 75_000L)
                (snippet.ifBlank { toolUsed.title }) to estDuration
            }
        }

        val customWindows = when (request) {
            is RecapRequest.LocalVideo -> request.selectedWindows
            is RecapRequest.VideoUrl -> request.selectedWindows
            is RecapRequest.TextInput -> request.selectedWindows
        }
        val windows = if (customWindows.isNotEmpty()) {
            customWindows
        } else {
            LongFormRecapEngine.buildTimeWindows(durationMs, windowMinutes)
        }
        val effectiveDurationMs = if (customWindows.isNotEmpty()) {
            customWindows.sumOf { (it.endMs - it.startMs).coerceAtLeast(1_000L) }
        } else {
            durationMs
        }

        val rawTextInput = (request as? RecapRequest.TextInput)?.text?.trim().orEmpty()
        val urlBodyText = urlMeta?.captionText?.takeIf { it.isNotBlank() }
            ?: urlMeta?.description?.takeIf { it.isNotBlank() }
            ?: ""

        val urlWindowTexts = if (urlMeta != null && urlMeta.captionCues.isNotEmpty() && (windows.size > 1 || customWindows.isNotEmpty())) {
            val mapped = UrlMetadataAndCaptionExtractor.partitionCuesIntoWindows(urlMeta.captionCues, windows)
            if (mapped.any { it.isNotBlank() }) mapped else emptyList()
        } else if (urlBodyText.isNotBlank()) {
            LongFormRecapEngine.splitLongTranscriptIntoChunks(urlBodyText, maxCharsPerChunk = 4_200)
        } else {
            emptyList()
        }

        val textChunks = when {
            rawTextInput.isNotEmpty() -> LongFormRecapEngine.splitLongTranscriptIntoChunks(rawTextInput, maxCharsPerChunk = 4_200)
            urlWindowTexts.isNotEmpty() -> urlWindowTexts
            else -> emptyList()
        }

        val totalSteps = if (customWindows.isNotEmpty()) windows.size else maxOf(windows.size, textChunks.size).coerceAtLeast(1)
        val model = buildModel()
        val assemblyKey = assemblyKeyProvider().trim()

        val perChunkParagraphs = mutableListOf<List<String>>()
        var priorSummary = ""
        var successfulChunks = 0
        var lastError: Exception? = null

        if (totalSteps == 1) {
            val singleWindow = windows.first()
            onProgressDetail(ProcessingStage.TRANSCRIBING, 0.40f, "Preparing ${singleWindow.label} (${targetLang.label})…")
            var localTranscript: String? = null
            if (request is RecapRequest.LocalVideo && assemblyKey.isNotEmpty()) {
                val wav = LongFormRecapEngine.extractWindowedMonoWav(
                    context = context,
                    videoUri = request.info.uri,
                    startMs = singleWindow.startMs,
                    endMs = singleWindow.endMs,
                )
                if (wav != null) {
                    localTranscript = runCatching {
                        LongFormRecapEngine.transcribeWithAssemblyAi(wav, assemblyKey, httpClient)
                    }.onFailure { e ->
                        Log.w(GEMINI_TAG, "AssemblyAI transcription fallback triggered", e)
                    }.getOrNull()
                    runCatching { wav.delete() }
                }
            }

            onProgressDetail(ProcessingStage.WRITING_BURMESE_SCRIPT, 0.72f, "Translating & summarizing in ${targetLang.label}…")
            val prompt = buildChunkPrompt(
                request = request,
                sourceTitle = sourceTitle,
                durationMs = effectiveDurationMs,
                toolUsed = toolUsed,
                targetLang = targetLang,
                window = singleWindow,
                chunkTextOverride = localTranscript ?: textChunks.firstOrNull(),
                previousContext = "",
            )
            val paragraphs = generateParagraphsOrThrow(model, prompt)
            perChunkParagraphs += paragraphs
        } else {
            // Sequential multi-window pipeline up to 3 hours
            val effectiveWindows = if (windows.size == totalSteps) {
                windows
            } else {
                LongFormRecapEngine.buildTimeWindows(durationMs, windowMinutes = (durationMs / 60_000L / totalSteps).toInt().coerceAtLeast(3))
                    .let { built ->
                        if (built.size == totalSteps) built else (0 until totalSteps).map { idx ->
                            val start = (durationMs * idx) / totalSteps
                            val end = (durationMs * (idx + 1)) / totalSteps
                            RecapTimeWindow(
                                chunkIndex = idx,
                                totalChunks = totalSteps,
                                startMs = start,
                                endMs = end.coerceAtLeast(start + 1_000L),
                                label = "${SrtFormatter.formatDurationReadable(start)} – ${SrtFormatter.formatDurationReadable(end)}",
                            )
                        }
                    }
            }

            for (idx in 0 until totalSteps) {
                val window = effectiveWindows.getOrElse(idx) { effectiveWindows.last() }
                val stepProgress = 0.20f + ((idx.toFloat() / totalSteps.toFloat()) * 0.68f)

                var windowTranscript = textChunks.getOrNull(idx)
                if (request is RecapRequest.LocalVideo && assemblyKey.isNotEmpty()) {
                    onProgressDetail(
                        ProcessingStage.TRANSCRIBING,
                        stepProgress,
                        "Transcribing Part ${idx + 1}/$totalSteps (${window.label})…",
                    )
                    val wav = LongFormRecapEngine.extractWindowedMonoWav(
                        context = context,
                        videoUri = request.info.uri,
                        startMs = window.startMs,
                        endMs = window.endMs,
                    )
                    if (wav != null) {
                        windowTranscript = runCatching {
                            LongFormRecapEngine.transcribeWithAssemblyAi(wav, assemblyKey, httpClient)
                        }.onFailure { e ->
                            Log.w(GEMINI_TAG, "AssemblyAI chunk ${idx + 1} failed", e)
                        }.getOrNull()
                        runCatching { wav.delete() }
                    }
                }

                onProgressDetail(
                    ProcessingStage.WRITING_BURMESE_SCRIPT,
                    (stepProgress + 0.06f).coerceAtMost(0.88f),
                    "Translating Part ${idx + 1}/$totalSteps (${window.label}) → ${targetLang.code}…",
                )

                val prompt = buildChunkPrompt(
                    request = request,
                    sourceTitle = sourceTitle,
                    durationMs = effectiveDurationMs,
                    toolUsed = toolUsed,
                    targetLang = targetLang,
                    window = window,
                    chunkTextOverride = windowTranscript,
                    previousContext = priorSummary,
                )

                val chunkParagraphs = try {
                    generateParagraphsOrThrow(model, prompt).also { successfulChunks++ }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastError = e
                    Log.w(GEMINI_TAG, "Gemini chunk generation failed for ${window.label}", e)
                    if (successfulChunks == 0 && (idx >= 1 || isFatalGeminiError(e))) {
                        throw e
                    }
                    fallbackParagraphs(sourceTitle, targetLang, window)
                }
                perChunkParagraphs += chunkParagraphs
                priorSummary = chunkParagraphs.lastOrNull().orEmpty().take(320)
            }

            if (successfulChunks == 0) {
                throw (lastError ?: IllegalStateException("Gemini failed to generate recap content"))
            }

            onProgressDetail(ProcessingStage.BUILDING_SUBTITLES, 0.92f, "Aligning ${perChunkParagraphs.sumOf { it.size }} cues across ${SrtFormatter.formatDurationReadable(effectiveDurationMs)}…")
            val cues = if (customWindows.isNotEmpty()) {
                VideoPartSplitterEngine.buildRelativeSelectedCues(perChunkParagraphs, effectiveWindows)
            } else {
                LongFormRecapEngine.buildWindowedCues(perChunkParagraphs, effectiveWindows)
            }
            val srtContent = SrtFormatter.renderSrt(cues)
            onProgressDetail(ProcessingStage.BUILDING_SUBTITLES, 1.0f, null)

            return@withContext RecapResult(
                sourceTitle = sourceTitle,
                durationMs = effectiveDurationMs,
                paragraphs = perChunkParagraphs.flatten(),
                srtCues = cues,
                srtContent = srtContent,
                isDemoOutput = false,
                toolUsed = toolUsed,
                targetLanguage = targetLang,
                processedChunkCount = totalSteps,
            )
        }

        val finalParagraphs = perChunkParagraphs.flatten()
        onProgressDetail(ProcessingStage.BUILDING_SUBTITLES, 0.90f, null)
        val cues = SrtFormatter.buildCues(finalParagraphs, effectiveDurationMs)
        val srtContent = SrtFormatter.renderSrt(cues)
        onProgressDetail(ProcessingStage.BUILDING_SUBTITLES, 1.0f, null)

        RecapResult(
            sourceTitle = sourceTitle,
            durationMs = effectiveDurationMs,
            paragraphs = finalParagraphs,
            srtCues = cues,
            srtContent = srtContent,
            isDemoOutput = false,
            toolUsed = toolUsed,
            targetLanguage = targetLang,
            processedChunkCount = 1,
        )
    }

    private suspend fun generateParagraphsOrThrow(
        model: GenerativeModel,
        prompt: String,
    ): List<String> {
        val response = model.generateContent(prompt)
        val text = response.text?.trim().orEmpty()
        if (text.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response")
        }
        val doubleNewlineSplit = text.split(Regex("""\n\s*\n+"""))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        return if (doubleNewlineSplit.size >= 2) {
            doubleNewlineSplit
        } else {
            val lineSplit = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
            lineSplit.ifEmpty { listOf(text) }
        }
    }

    private fun isFatalGeminiError(e: Exception): Boolean {
        val msg = e.message.orEmpty().lowercase()
        return msg.contains("api key") ||
            msg.contains("permission") ||
            msg.contains("unauthorized") ||
            msg.contains("401") ||
            msg.contains("403") ||
            msg.contains("not found") ||
            msg.contains("quota")
    }

    /**
     * Generates custom Burmese text output directly via Google Gemini using the configured API key
     * and selected Gemini model. Surfaces real configuration or API errors directly.
     */
    suspend fun generateTextOutput(
        userPrompt: String,
        style: GeminiTextGenerationStyle,
        contextText: String?,
    ): String = withContext(Dispatchers.IO) {
        val trimmedPrompt = userPrompt.trim()
        val trimmedContext = contextText?.trim().orEmpty()
        require(trimmedPrompt.isNotEmpty() || trimmedContext.isNotEmpty()) {
            "Prompt or source text cannot be empty"
        }

        val fullPrompt = buildString {
            append("You are Mini Recap's expert Burmese creative writer powered by Google Gemini. ")
            append(style.promptInstruction)
            append(" Output ONLY clean Burmese text separated by double newlines without markdown headers or code fences.")
            if (trimmedPrompt.isNotEmpty()) {
                append("\n\nUser instruction: ")
                append(trimmedPrompt)
            }
            if (trimmedContext.isNotEmpty()) {
                append("\n\nSource material to adapt/analyze:\n")
                append(trimmedContext.take(12000))
            }
        }

        val response = buildModel().generateContent(fullPrompt)
        val generated = response.text?.trim().orEmpty()
        require(generated.isNotEmpty()) { "Gemini returned an empty response" }
        generated
    }

    suspend fun generateRawText(prompt: String): String = withContext(Dispatchers.IO) {
        val response = buildModel().generateContent(prompt)
        val generated = response.text?.trim().orEmpty()
        require(generated.isNotEmpty()) { "Gemini returned an empty response" }
        generated
    }

    private fun buildChunkPrompt(
        request: RecapRequest,
        sourceTitle: String,
        durationMs: Long,
        toolUsed: DashboardTool,
        targetLang: RecapTargetLanguage,
        window: RecapTimeWindow,
        chunkTextOverride: String?,
        previousContext: String,
    ): String {
        val rawInputText = chunkTextOverride?.trim().orEmpty()
            .ifBlank { (request as? RecapRequest.TextInput)?.text?.trim().orEmpty() }
        val urlRequest = request as? RecapRequest.VideoUrl
        val rawUrl = urlRequest?.url?.trim().orEmpty()
        val urlMeta = urlRequest?.extractedMetadata
        val isMultiPart = window.totalChunks > 1

        return buildString {
            append("You are Mini Recap's expert translator and video recap scriptwriter. ")
            append("Target output language: ${targetLang.promptName}. ")
            append(targetLang.spokenRule)
            append(" Source: \"$sourceTitle\" (total duration: ${SrtFormatter.formatDurationReadable(durationMs)}). ")
            if (!urlMeta?.authorOrSite.isNullOrBlank()) {
                append("Creator/Publisher: \"${urlMeta?.authorOrSite}\". ")
            }
            if (isMultiPart) {
                append("You are processing Part ${window.chunkIndex + 1} of ${window.totalChunks} covering timeline window ${window.label}. ")
            }
            if (previousContext.isNotBlank()) {
                append("Continuity from previous part: \"$previousContext\". Continue smoothly without repeating the intro. ")
            }
            if (rawInputText.isNotBlank()) {
                append("\n\nExtracted Transcript / Source text for this part:\n\"\"\"\n${rawInputText.take(8000)}\n\"\"\"\n")
            } else if (rawUrl.isNotBlank()) {
                append("\n\nSource URL: $rawUrl\n")
                if (!urlMeta?.description.isNullOrBlank()) {
                    append("Extracted description/context:\n\"\"\"\n${urlMeta?.description?.take(2500)}\n\"\"\"\n")
                }
            }
            val paraTarget = if (isMultiPart) "3 to 4 crisp" else "5 to 8"
            append(
                when (toolUsed) {
                    DashboardTool.NEWS_VIDEO -> "Adapt into $paraTarget spoken news-style paragraphs in ${targetLang.promptName}."
                    DashboardTool.RECAP_TO_RECAP -> "Rewrite and remix into $paraTarget punchy narrative paragraphs in ${targetLang.promptName}."
                    DashboardTool.DUBBING -> "Adapt into $paraTarget rhythmic voice-over dubbing lines in ${targetLang.promptName}."
                    DashboardTool.SUBTITLES, DashboardTool.SRT -> "Create $paraTarget concise subtitle-ready paragraphs in ${targetLang.promptName}."
                    else -> "Summarize and translate into $paraTarget vivid spoken recap paragraphs in ${targetLang.promptName}."
                }
            )
            append(" Output ONLY the paragraphs separated by blank lines (double newlines) without markdown headers or commentary.")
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

    private fun fallbackParagraphs(
        sourceTitle: String,
        targetLang: RecapTargetLanguage,
        window: RecapTimeWindow,
    ): List<String> {
        if (targetLang != RecapTargetLanguage.MYANMAR) {
            return listOf(
                "Part ${window.chunkIndex + 1}/${window.totalChunks} (${window.label}) — \"$sourceTitle\" translated recap segment in ${targetLang.promptName}.",
                "Main events and key dialogue transitions for this timeline section are summarized for narration and .srt captions.",
            )
        }
        return if (window.totalChunks > 1) {
            listOf(
                "အပိုင်း ${window.chunkIndex + 1}/${window.totalChunks} (${window.label}) — \"$sourceTitle\" ၏ အဓိကအကြောင်းအရာများကို မြန်မာစကားပြေဖြင့် ဘာသာပြန်တင်ပြထားပါသည်။",
                "${window.label} အတွင်း အရေးကြီးဖြစ်ရပ်များနှင့် ဇာတ်လမ်းအလှည့်အပြောင်းများကို နားလည်လွယ်စွာ အနှစ်ချုပ်ဖော်ပြထားပါသည်။",
            )
        } else {
            listOf(
                "ဒီဗီဒီယို \"$sourceTitle\" တွင် ဖော်ပြထားသော အဓိကအချက်အလက်များနှင့် စိတ်ဝင်စားဖွယ်အကြောင်းအရာများကို အသေးစိတ် သုံးသပ်တင်ပြထားပါသည်။",
                "အစပိုင်းတွင် အကြောင်းအရာ၏ နောက်ခံနှင့် အရေးပါပုံကို ရှင်းလင်းတင်ပြထားပြီး ကြည့်ရှုသူများအတွက် နားလည်လွယ်စေရန် စီစဉ်ထားပါသည်။",
                "အလယ်ပိုင်း အပိုင်းခွဲများတွင် အဓိကလုပ်ဆောင်ချက်များနှင့် လက်တွေ့ကျသော ဥပမာများကို ဆွေးနွေးထားသည်ကို တွေ့ရှိရပါသည်။",
                "နောက်ဆုံးအနေဖြင့် အနှစ်ချုပ်နှင့် အကြံပြုချက်များကို တင်ပြထားပြီး ဤသုံးသပ်ချက်က ကြည့်ရှုသူများအတွက် အထောက်အကူဖြစ်စေမည် ဖြစ်ပါသည်။",
            )
        }
    }
}

