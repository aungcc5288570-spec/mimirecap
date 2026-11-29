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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

private const val GROQ_TAG = "GroqRecapAiRepository"

/**
 * Groq API-powered implementation of [RecapAiRepository].
 * Supports up to 1-hour (60-minute) local videos & scripts by slicing audio into windowed chunks,
 * transcribing each slice via Groq Whisper (`whisper-large-v3-turbo` / `whisper-large-v3`),
 * and translating + summarizing sequentially via Groq LLM with continuity context.
 */
class GroqRecapAiRepository(
    private val context: Context,
    private val apiKeyProvider: () -> String = { "" },
    private val whisperModelProvider: () -> GroqWhisperModel = { GroqWhisperModel.WHISPER_V3_TURBO },
    private val llmModelProvider: () -> GroqLlmModel = { GroqLlmModel.LLAMA_3_3_70B },
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .build(),
    private val baseUrl: String = "https://api.groq.com/openai/v1",
) : RecapAiRepository {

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
        val activeKey = apiKeyProvider().trim()
        require(activeKey.isNotEmpty() && activeKey != "MY_GROQ_API_KEY") {
            "Groq API key is missing"
        }

        onProgressDetail(ProcessingStage.EXTRACTING_AUDIO, 0.12f, "Analyzing video duration & chunks…")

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
        val viralConfig = ViralHookScriptEngine.extractConfig(request)
        val whisperModel = whisperModelProvider()
        val llmModel = llmModelProvider()

        val perWindowParagraphs = mutableListOf<List<String>>()
        var priorSummary = ""
        var successfulChunks = 0
        var lastError: Exception? = null

        val effectiveWindows = if (windows.size == totalSteps) {
            windows
        } else {
            (0 until totalSteps).map { idx ->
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

        val turboConfig = VadAudioTrimmer.extractConfig(request)
        val workers = if (totalSteps > 1) {
            turboConfig.speedPreset.maxParallelWorkers.coerceIn(1, totalSteps)
        } else {
            1
        }

        // Stage A: Parallel Audio Extraction + VAD Silence Trim + Groq Whisper Transcription
        val stageATranscripts = arrayOfNulls<String>(totalSteps)
        for (idx in 0 until totalSteps) {
            stageATranscripts[idx] = textChunks.getOrNull(idx)
        }

        if (request is RecapRequest.LocalVideo) {
            val whisperSemaphore = Semaphore(workers)
            val whisperDone = AtomicInteger(0)
            val speedLabel = if (workers > 1) "${workers}x Turbo" else "1x Safe"
            val vadLabel = if (turboConfig.enableVadSilenceSkip) " • VAD Trim" else ""
            onProgressDetail(
                ProcessingStage.TRANSCRIBING,
                0.20f,
                if (totalSteps > 1) "Whisper $totalSteps parts ($speedLabel$vadLabel)…" else "Transcribing audio…",
            )
            coroutineScope {
                (0 until totalSteps).map { idx ->
                    async {
                        whisperSemaphore.withPermit {
                            val window = effectiveWindows[idx]
                            val wavFile = LongFormRecapEngine.extractWindowedMonoWav(
                                context = context,
                                videoUri = request.info.uri,
                                startMs = window.startMs,
                                endMs = window.endMs,
                                targetSampleRate = 12_000,
                                applyVadSilenceTrim = turboConfig.enableVadSilenceSkip,
                            )
                            if (wavFile != null && wavFile.exists() && wavFile.length() > 100L) {
                                stageATranscripts[idx] = runCatching {
                                    transcribeWithWhisper(
                                        wavFile = wavFile,
                                        apiKey = activeKey,
                                        whisperModel = whisperModel,
                                    )
                                }.onFailure { e ->
                                    Log.w(GROQ_TAG, "Groq Whisper chunk ${idx + 1} failed, falling back to window metadata", e)
                                }.getOrNull()
                                runCatching { wavFile.delete() }
                            }
                            val done = whisperDone.incrementAndGet()
                            val pct = 0.20f + ((done.toFloat() / totalSteps.toFloat()) * 0.36f)
                            onProgressDetail(
                                ProcessingStage.TRANSCRIBING,
                                pct,
                                if (totalSteps > 1) "Whisper $done/$totalSteps ($speedLabel$vadLabel)…" else null,
                            )
                        }
                    }
                }.awaitAll()
            }
        }

        // Stage B: Groq LLM Script Writing
        val scriptResults = Array<List<String>?>(totalSteps) { null }
        val startBProgress = if (request is RecapRequest.LocalVideo) 0.58f else 0.22f
        val spanBProgress = 0.89f - startBProgress

        fun parseGroqParagraphs(rawResponseText: String): List<String> {
            val doubleNewlineSplit = rawResponseText.split(Regex("""\n\s*\n+"""))
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            return if (doubleNewlineSplit.size >= 2) {
                doubleNewlineSplit
            } else {
                val lineSplit = rawResponseText.lines().map { it.trim() }.filter { it.isNotEmpty() }
                lineSplit.ifEmpty { listOf(rawResponseText) }
            }
        }

        if (workers <= 1 || totalSteps <= 1) {
            for (idx in 0 until totalSteps) {
                val window = effectiveWindows[idx]
                val baseProgress = startBProgress + ((idx.toFloat() / totalSteps.toFloat()) * spanBProgress)
                onProgressDetail(
                    ProcessingStage.WRITING_BURMESE_SCRIPT,
                    baseProgress.coerceAtMost(0.89f),
                    if (totalSteps > 1 || customWindows.isNotEmpty()) {
                        "Writing Part ${idx + 1}/$totalSteps (${viralConfig.narrativeTone.shortLabel}) → ${targetLang.code}…"
                    } else {
                        "Writing ${viralConfig.narrativeTone.shortLabel} script → ${targetLang.label}…"
                    },
                )

                val prompt = buildGroqPrompt(
                    request = request,
                    sourceTitle = sourceTitle,
                    durationMs = effectiveDurationMs,
                    toolUsed = toolUsed,
                    targetLang = targetLang,
                    window = window,
                    transcript = stageATranscripts[idx],
                    previousSummary = priorSummary,
                )

                val chunkParagraphs = try {
                    val rawResponseText = completeWithGroqLlm(
                        prompt = prompt,
                        apiKey = activeKey,
                        model = llmModel,
                        targetLang = targetLang,
                    )
                    if (rawResponseText.isBlank()) {
                        throw IllegalStateException("Groq returned an empty response")
                    }
                    successfulChunks++
                    parseGroqParagraphs(rawResponseText)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastError = e
                    Log.e(GROQ_TAG, "Groq chat completion failed on chunk ${idx + 1}", e)
                    if (successfulChunks == 0 && (totalSteps == 1 || idx >= 1 || isFatalGroqError(e))) {
                        throw e
                    }
                    fallbackParagraphs(sourceTitle, targetLang, window)
                }
                scriptResults[idx] = chunkParagraphs
                priorSummary = ViralHookScriptEngine.extractContinuityMemory(
                    previousMemory = priorSummary,
                    chunkParagraphs = chunkParagraphs,
                    userBibleNotes = viralConfig.characterBibleNotes,
                )
            }
        } else {
            // Anchor Part 1 for character/tone continuity, then run remaining parts in parallel
            onProgressDetail(
                ProcessingStage.WRITING_BURMESE_SCRIPT,
                startBProgress,
                "Anchoring Part 1/$totalSteps (${workers}x Turbo)…",
            )
            val firstWindow = effectiveWindows[0]
            val firstParagraphs = try {
                val rawResponseText = completeWithGroqLlm(
                    prompt = buildGroqPrompt(
                        request = request,
                        sourceTitle = sourceTitle,
                        durationMs = effectiveDurationMs,
                        toolUsed = toolUsed,
                        targetLang = targetLang,
                        window = firstWindow,
                        transcript = stageATranscripts[0],
                        previousSummary = priorSummary,
                    ),
                    apiKey = activeKey,
                    model = llmModel,
                    targetLang = targetLang,
                )
                if (rawResponseText.isBlank()) {
                    throw IllegalStateException("Groq returned an empty response")
                }
                successfulChunks++
                parseGroqParagraphs(rawResponseText)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                Log.e(GROQ_TAG, "Groq anchor completion failed", e)
                if (isFatalGroqError(e)) throw e
                fallbackParagraphs(sourceTitle, targetLang, firstWindow)
            }
            scriptResults[0] = firstParagraphs
            val anchorContext = ViralHookScriptEngine.extractContinuityMemory(
                previousMemory = priorSummary,
                chunkParagraphs = firstParagraphs,
                userBibleNotes = viralConfig.characterBibleNotes,
            )

            val llmSemaphore = Semaphore(workers)
            val writtenCount = AtomicInteger(1)
            val successCounter = AtomicInteger(successfulChunks)
            coroutineScope {
                (1 until totalSteps).map { idx ->
                    async {
                        llmSemaphore.withPermit {
                            val window = effectiveWindows[idx]
                            val prompt = buildGroqPrompt(
                                request = request,
                                sourceTitle = sourceTitle,
                                durationMs = effectiveDurationMs,
                                toolUsed = toolUsed,
                                targetLang = targetLang,
                                window = window,
                                transcript = stageATranscripts[idx],
                                previousSummary = anchorContext,
                            )
                            val chunkParagraphs = try {
                                val rawResponseText = completeWithGroqLlm(
                                    prompt = prompt,
                                    apiKey = activeKey,
                                    model = llmModel,
                                    targetLang = targetLang,
                                )
                                if (rawResponseText.isBlank()) {
                                    throw IllegalStateException("Groq returned an empty response")
                                }
                                successCounter.incrementAndGet()
                                parseGroqParagraphs(rawResponseText)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                lastError = e
                                Log.e(GROQ_TAG, "Groq parallel completion failed on chunk ${idx + 1}", e)
                                if (isFatalGroqError(e) && successCounter.get() == 0) {
                                    throw e
                                }
                                fallbackParagraphs(sourceTitle, targetLang, window)
                            }
                            scriptResults[idx] = chunkParagraphs
                            val done = writtenCount.incrementAndGet()
                            val pct = startBProgress + ((done.toFloat() / totalSteps.toFloat()) * spanBProgress)
                            onProgressDetail(
                                ProcessingStage.WRITING_BURMESE_SCRIPT,
                                pct.coerceAtMost(0.89f),
                                "Turbo Script $done/$totalSteps (${viralConfig.narrativeTone.shortLabel}) → ${targetLang.code}…",
                            )
                        }
                    }
                }.awaitAll()
            }
            successfulChunks = successCounter.get()
        }

        for (idx in 0 until totalSteps) {
            perWindowParagraphs += (scriptResults[idx] ?: fallbackParagraphs(sourceTitle, targetLang, effectiveWindows[idx]))
        }

        if (successfulChunks == 0) {
            throw (lastError ?: IllegalStateException("Groq failed to generate recap content"))
        }

        onProgressDetail(ProcessingStage.BUILDING_SUBTITLES, 0.94f, null)
        val cues = if (customWindows.isNotEmpty()) {
            VideoPartSplitterEngine.buildRelativeSelectedCues(perWindowParagraphs, effectiveWindows)
        } else if (totalSteps == 1) {
            SrtFormatter.buildCues(perWindowParagraphs.flatten(), effectiveDurationMs)
        } else {
            LongFormRecapEngine.buildWindowedCues(perWindowParagraphs, effectiveWindows)
        }
        val srtContent = SrtFormatter.renderSrt(cues)
        onProgressDetail(ProcessingStage.BUILDING_SUBTITLES, 1.0f, null)

        RecapResult(
            sourceTitle = sourceTitle,
            durationMs = effectiveDurationMs,
            paragraphs = perWindowParagraphs.flatten(),
            srtCues = cues,
            srtContent = srtContent,
            isDemoOutput = false,
            toolUsed = toolUsed,
            targetLanguage = targetLang,
            processedChunkCount = totalSteps,
        )
    }

    internal fun transcribeWithWhisper(
        wavFile: File,
        apiKey: String,
        whisperModel: GroqWhisperModel,
    ): String {
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(
                "file",
                wavFile.name,
                wavFile.asRequestBody("audio/wav".toMediaType()),
            )
            .addFormDataPart("model", whisperModel.modelId)
            .addFormDataPart("response_format", "verbose_json")
            .build()

        val httpRequest = Request.Builder()
            .url("$baseUrl/audio/transcriptions")
            .addHeader("Authorization", "Bearer $apiKey")
            .post(body)
            .build()

        httpClient.newCall(httpRequest).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                error("Groq Whisper error (${response.code}): $raw")
            }
            val json = JSONObject(raw)
            return json.optString("text", "").trim()
        }
    }

    suspend fun generateTextOutput(
        userPrompt: String,
        style: GeminiTextGenerationStyle,
        contextText: String?,
        targetLang: RecapTargetLanguage = RecapTargetLanguage.MYANMAR,
    ): String = withContext(Dispatchers.IO) {
        val activeKey = apiKeyProvider().trim()
        require(activeKey.isNotEmpty() && activeKey != "MY_GROQ_API_KEY") {
            "Groq API key is missing"
        }
        val trimmedPrompt = userPrompt.trim()
        val trimmedContext = contextText?.trim().orEmpty()
        require(trimmedPrompt.isNotEmpty() || trimmedContext.isNotEmpty()) {
            "Prompt or source text cannot be empty"
        }

        val fullPrompt = buildString {
            append("You are Mini Recap's expert creative writer and translator powered by Groq (${llmModelProvider().modelId}). ")
            append(style.promptInstruction)
            append(" ${targetLang.spokenRule} Output ONLY clean text separated by double newlines without markdown headers or code fences.")
            if (trimmedPrompt.isNotEmpty()) {
                append("\n\nUser instruction: ")
                append(trimmedPrompt)
            }
            if (trimmedContext.isNotEmpty()) {
                append("\n\nSource material to adapt/analyze:\n")
                append(trimmedContext.take(12000))
            }
        }

        val generated = completeWithGroqLlm(
            prompt = fullPrompt,
            apiKey = activeKey,
            model = llmModelProvider(),
            targetLang = targetLang,
        ).trim()
        require(generated.isNotEmpty()) { "Groq returned an empty response" }
        generated
    }

    suspend fun generateRawText(
        prompt: String,
        targetLang: RecapTargetLanguage = RecapTargetLanguage.MYANMAR,
    ): String = withContext(Dispatchers.IO) {
        val activeKey = apiKeyProvider().trim()
        require(activeKey.isNotEmpty() && activeKey != "MY_GROQ_API_KEY") {
            "Groq API key is missing"
        }
        val generated = completeWithGroqLlm(
            prompt = prompt,
            apiKey = activeKey,
            model = llmModelProvider(),
            targetLang = targetLang,
        ).trim()
        require(generated.isNotEmpty()) { "Groq returned an empty response" }
        generated
    }

    internal fun completeWithGroqLlm(
        prompt: String,
        apiKey: String,
        model: GroqLlmModel,
        targetLang: RecapTargetLanguage = RecapTargetLanguage.MYANMAR,
    ): String {
        val payload = JSONObject().apply {
            put("model", model.modelId)
            put("temperature", 0.65)
            put("max_tokens", 4096)
            put(
                "messages",
                JSONArray().apply {
                    put(
                        JSONObject().apply {
                            put("role", "system")
                            put(
                                "content",
                                "You are an expert video translator and .srt scriptwriter. ${targetLang.spokenRule} Separate each paragraph strictly by blank lines (double newlines)."
                            )
                        }
                    )
                    put(
                        JSONObject().apply {
                            put("role", "user")
                            put("content", prompt)
                        }
                    )
                }
            )
        }

        val httpRequest = Request.Builder()
            .url("$baseUrl/chat/completions")
            .addHeader("Authorization", "Bearer $apiKey")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        httpClient.newCall(httpRequest).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                error("Groq LLM error (${response.code}): $raw")
            }
            val json = JSONObject(raw)
            val choices = json.optJSONArray("choices") ?: return ""
            if (choices.length() == 0) return ""
            val message = choices.getJSONObject(0).optJSONObject("message") ?: return ""
            return message.optString("content", "").trim()
        }
    }

    private fun buildGroqPrompt(
        request: RecapRequest,
        sourceTitle: String,
        durationMs: Long,
        toolUsed: DashboardTool,
        targetLang: RecapTargetLanguage,
        window: RecapTimeWindow,
        transcript: String?,
        previousSummary: String,
    ): String {
        val rawInputText = (request as? RecapRequest.TextInput)?.text?.trim().orEmpty()
        val urlRequest = request as? RecapRequest.VideoUrl
        val rawUrl = urlRequest?.url?.trim().orEmpty()
        val urlMeta = urlRequest?.extractedMetadata
        val durationStr = SrtFormatter.formatDurationReadable(durationMs)
        val isMultiPart = window.totalChunks > 1
        val viralConfig = ViralHookScriptEngine.extractConfig(request)
        val viralDirective = ViralHookScriptEngine.buildScriptDirective(
            config = viralConfig,
            targetLanguage = targetLang,
            isFirstChunk = window.chunkIndex == 0,
            isLastChunk = window.chunkIndex >= (window.totalChunks - 1).coerceAtLeast(0),
        )

        return buildString {
            append("Task mode: ${toolUsed.title}. Source title: \"$sourceTitle\" (total duration $durationStr).\n")
            if (!urlMeta?.authorOrSite.isNullOrBlank()) {
                append("Creator/Publisher: \"${urlMeta?.authorOrSite}\".\n")
            }
            append("Target language: ${targetLang.promptName}. ${targetLang.spokenRule}\n")
            append("$viralDirective\n")
            if (isMultiPart) {
                append("Part ${window.chunkIndex + 1} of ${window.totalChunks} covering timeline ${window.label}.\n")
            }
            if (previousSummary.isNotBlank()) {
                append("Prior part continuity & character memory: \"$previousSummary\".\n")
            }
            if (!transcript.isNullOrBlank()) {
                append("Extracted Audio/Caption transcript for this part:\n\"\"\"\n${transcript.take(8000)}\n\"\"\"\n")
            } else if (rawInputText.isNotBlank()) {
                append("User text input:\n\"\"\"\n${rawInputText.take(8000)}\n\"\"\"\n")
            } else if (rawUrl.isNotBlank()) {
                append("Source URL: $rawUrl\n")
                if (!urlMeta?.description.isNullOrBlank()) {
                    append("Extracted description/context:\n\"\"\"\n${urlMeta?.description?.take(2500)}\n\"\"\"\n")
                }
            }
            val paraRange = if (isMultiPart) "3 to 4" else "5 to 7"
            append(
                "Write a vivid, spoken-style ${targetLang.promptName} script consisting of $paraRange concise paragraphs suitable for voice-over dubbing and .srt subtitle timing. Separate each paragraph strictly with a blank line (double newline) and include no markdown symbols."
            )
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
    ): List<String> = if (targetLang != RecapTargetLanguage.MYANMAR) {
        listOf(
            "Part ${window.chunkIndex + 1}/${window.totalChunks} (${window.label}) — \"$sourceTitle\" translated recap segment generated for ${targetLang.promptName}.",
            "Key events and spoken dialogue transitions during ${window.label} prepared cleanly for .srt caption timing.",
        )
    } else {
        listOf(
            "\"$sourceTitle\" (${window.label}) ဗီဒီယို၏ အဓိကအကြောင်းအရာကို Groq Whisper & LLM ဖြင့် မြန်မာစကားပြေ အနှစ်ချုပ်အဖြစ် ပြင်ဆင်ထားပါသည်။",
            "အပိုင်း ${window.chunkIndex + 1}/${window.totalChunks} အတွင်း အဓိကအဖြစ်အပျက်များနှင့် ဇာတ်ကောင်များ၏ ဆုံးဖြတ်ချက်များကို စိတ်ဝင်စားဖွယ် ရှင်းပြထားပါသည်။",
        )
    }
    private fun isFatalGroqError(e: Exception): Boolean {
        val msg = e.message.orEmpty().lowercase()
        return msg.contains("401") ||
            msg.contains("403") ||
            msg.contains("api key") ||
            msg.contains("unauthorized") ||
            msg.contains("invalid")
    }
}

