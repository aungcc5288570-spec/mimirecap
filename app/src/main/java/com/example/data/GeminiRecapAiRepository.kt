package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.model.DashboardTool
import com.example.model.GeminiTextGenerationStyle
import com.example.model.MAX_RECAP_DURATION_MS
import com.example.model.MAX_VIDEO_DURATION_MS
import com.example.model.ProcessingStage
import com.example.model.RECAP_15_MIN_LIMIT_WARNING_MM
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
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

private const val GEMINI_TAG = "GeminiRecapAiRepo"

internal class GeminiApiHttpException(
    val httpCode: Int,
    val apiStatus: String,
    message: String,
) : IllegalStateException(message)

/**
 * Gemini API-powered implementation of [RecapAiRepository].
 * Supports 7-slot Gemini API key round-robin rotation & automatic failover for chunked long-form
 * translation/recap and text tools, plus 6-slot AssemblyAI round-robin & failover transcription.
 */
class GeminiRecapAiRepository(
    private val context: Context?,
    private val apiKeyProvider: () -> String = { "" },
    private val modelProvider: () -> GeminiModelOption = { GeminiModelOption.FLASH_2_5 },
    private val assemblyKeyProvider: () -> String = { "" },
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .build(),
    private val assemblyFailoverCandidatesProvider: () -> List<Pair<Int, String>> = {
        assemblyKeyProvider().trim().takeIf { it.isNotEmpty() }?.let { listOf(0 to it) } ?: emptyList()
    },
    private val assemblyPeekProvider: () -> List<Pair<Int, String>> = assemblyFailoverCandidatesProvider,
    private val onAssemblySlotLimitReached: (Int) -> Unit = {},
    private val geminiFailoverCandidatesProvider: () -> List<Pair<Int, String>> = {
        apiKeyProvider().trim().takeIf { GeminiApiKeyValidator.isValid(it) }
            ?.let { listOf(0 to it) }
            ?: emptyList()
    },
    private val onGeminiSlotLimitReached: (Int) -> Unit = {},
    private val onGeminiKeySwitched: (fromSlot: Int, toSlot: Int) -> Unit = { _, _ -> },
    private val customTextGenerator: (suspend (apiKey: String, modelId: String, prompt: String) -> String)? = null,
    private val quotaSaverEnabledProvider: () -> Boolean = { true },
    private val firebaseAiAvailableProvider: () -> Boolean = { false },
    private val firebaseAiTextGenerator: (suspend (
        prompt: String,
        visualFrames: List<LongFormRecapEngine.VideoSceneFrame>,
        inlineAudioWavBytes: ByteArray?,
    ) -> String)? = null,
    private val customRelayUrlProvider: () -> String = { "" },
    private val autoRelayOnGeoBlockProvider: () -> Boolean = { true },
    private val preferRelayFirstProvider: () -> Boolean = { false },
    private val localLlmEndpointProvider: () -> String = { "" },
) : RecapAiRepository {

    private fun hasFirebaseAiFallback(): Boolean =
        firebaseAiAvailableProvider() && firebaseAiTextGenerator != null

    private fun hasLocalLlmFallback(): Boolean =
        GeminiRelayRouter.normalizeLocalLlmEndpoint(localLlmEndpointProvider()).isNotEmpty()


    internal var nowMsProvider: () -> Long = { System.currentTimeMillis() }
    internal var allowPassRetryInTests: Boolean = false

    private val responseCacheLock = Any()
    private val responseCache = object : LinkedHashMap<String, String>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean {
            return size > MAX_RESPONSE_CACHE_ENTRIES
        }
    }
    private val workingModelByPreferred = ConcurrentHashMap<String, String>()
    private val overloadedModelCooldownUntilMs = ConcurrentHashMap<String, Long>()
    private val transientCooldownUntilMs = ConcurrentHashMap<Int, Long>()
    private val lastKeyRequestMs = ConcurrentHashMap<Int, Long>()

    private fun callGeminiGenerateContentRest(
        apiKey: String,
        modelId: String,
        prompt: String,
        visualFrames: List<LongFormRecapEngine.VideoSceneFrame> = emptyList(),
        inlineAudioWavBytes: ByteArray? = null,
    ): String {
        val activeKey = apiKey.trim()
        require(GeminiApiKeyValidator.isValid(activeKey)) {
            ApiKeyConfigState.MISSING_GEMINI_KEY_PROMPT
        }
        val cleanModel = modelId.trim().removePrefix("models/")
            .ifBlank { GeminiModelOption.FLASH_2_5.modelId }
        val encodedKey = URLEncoder.encode(activeKey, "UTF-8")
        val payloadJson = buildMultimodalGenerateContentJsonPayload(prompt, visualFrames, inlineAudioWavBytes)
        val routes = GeminiRelayRouter.resolveCandidateBaseUrls(
            customRelayUrl = customRelayUrlProvider(),
            autoRelayOnGeoBlock = autoRelayOnGeoBlockProvider(),
            preferRelayFirst = preferRelayFirstProvider(),
        )

        var lastRouteError: Exception? = null
        for ((rIdx, route) in routes.withIndex()) {
            val (baseUrl, routeMode) = route
            val url = "${baseUrl.trimEnd('/')}/$cleanModel:generateContent?key=$encodedKey"
            val request = Request.Builder()
                .url(url)
                .header("Content-Type", "application/json")
                .post(payloadJson.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            try {
                httpClient.newCall(request).execute().use { response ->
                    val rawBody = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw parseGeminiErrorResponseSafely(response.code, rawBody)
                    }
                    return parseGeminiGenerateContentTextSafely(rawBody)
                }
            } catch (e: Exception) {
                lastRouteError = e
                val hasNextRoute = rIdx < routes.lastIndex
                val shouldFailoverRoute = hasNextRoute && (
                    isGeoLocationBlockedError(e) ||
                        e is java.io.IOException ||
                        isModelOverloadedOrUnavailableError(e)
                    )
                if (shouldFailoverRoute) {
                    logWarn("Route ${routeMode.displayLabel} failed (${e.message}); switching to ${routes[rIdx + 1].second.displayLabel}")
                    continue
                }
                throw e
            }
        }
        throw (lastRouteError ?: IllegalStateException("All Gemini routes failed"))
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

        // Ensure at least one valid user Gemini key, Built-in Firebase AI Logic, or Local LLM endpoint is available
        val initialGeminiCandidates = geminiFailoverCandidatesProvider()
            .map { it.first to it.second.trim() }
            .filter { GeminiApiKeyValidator.isValid(it.second) }
        if (initialGeminiCandidates.isEmpty() && !hasFirebaseAiFallback() && !hasLocalLlmFallback()) {
            throw IllegalStateException(ApiKeyConfigState.MISSING_GEMINI_KEY_PROMPT)
        }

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
        val cappedPlan = LongFormRecapEngine.buildCappedRecapPlan(
            originalDurationMs = durationMs,
            windowMinutes = windowMinutes,
            selectedWindows = customWindows,
            maxRecapDurationMs = MAX_RECAP_DURATION_MS,
        )
        val baseWindows = cappedPlan.windows
        val effectiveDurationMs = cappedPlan.effectiveDurationMs
        val turboConfig = VadAudioTrimmer.extractConfig(request)
        val windows = if (
            customWindows.isEmpty() &&
            baseWindows.size <= 1 &&
            effectiveDurationMs >= 165_000L &&
            turboConfig.isParallelEnabled
        ) {
            val autoWindowCount = kotlin.math.ceil(effectiveDurationMs.toDouble() / 105_000.0)
                .toInt()
                .coerceIn(2, 5)
            (0 until autoWindowCount).map { idx ->
                val start = (effectiveDurationMs * idx) / autoWindowCount
                val end = (effectiveDurationMs * (idx + 1)) / autoWindowCount
                RecapTimeWindow(
                    chunkIndex = idx,
                    totalChunks = autoWindowCount,
                    startMs = start,
                    endMs = kotlin.math.max(start + 1_000L, end),
                    label = "${SrtFormatter.formatDurationReadable(start)} – ${SrtFormatter.formatDurationReadable(end)}",
                )
            }
        } else {
            baseWindows
        }
        val wasTruncatedTo15Min = cappedPlan.wasTruncatedTo15Min
        val limitNotice = if (wasTruncatedTo15Min) RECAP_15_MIN_LIMIT_WARNING_MM else null

        if (wasTruncatedTo15Min) {
            onProgressDetail(ProcessingStage.EXTRACTING_AUDIO, 0.14f, RECAP_15_MIN_LIMIT_WARNING_MM)
        }

        val rawTextInput = LongFormRecapEngine.sliceTextToRecapCap(
            rawText = (request as? RecapRequest.TextInput)?.text?.trim().orEmpty(),
            originalDurationMs = cappedPlan.originalDurationMs,
            effectiveDurationMs = effectiveDurationMs,
            maxRecapDurationMs = MAX_RECAP_DURATION_MS,
        )
        val urlBodyRaw = urlMeta?.captionText?.takeIf { it.isNotBlank() }
            ?: urlMeta?.description?.takeIf { it.isNotBlank() }
            ?: ""
        val urlBodyText = LongFormRecapEngine.sliceTextToRecapCap(
            rawText = urlBodyRaw,
            originalDurationMs = cappedPlan.originalDurationMs,
            effectiveDurationMs = effectiveDurationMs,
            maxRecapDurationMs = MAX_RECAP_DURATION_MS,
        )

        val maxCharsPerChunk = if (quotaSaverEnabledProvider()) 8_500 else 4_200

        val urlWindowTexts = if (urlMeta != null && urlMeta.captionCues.isNotEmpty() && (windows.size > 1 || customWindows.isNotEmpty())) {
            val mapped = UrlMetadataAndCaptionExtractor.partitionCuesIntoWindows(urlMeta.captionCues, windows)
            if (mapped.any { it.isNotBlank() }) mapped else emptyList()
        } else if (urlBodyText.isNotBlank()) {
            LongFormRecapEngine.splitLongTranscriptIntoChunks(urlBodyText, maxCharsPerChunk = maxCharsPerChunk)
                .take(windows.size.coerceAtLeast(1).coerceAtMost(90))
        } else {
            emptyList()
        }

        val textChunks = when {
            rawTextInput.isNotEmpty() -> LongFormRecapEngine.splitLongTranscriptIntoChunks(rawTextInput, maxCharsPerChunk = maxCharsPerChunk)
                .take(windows.size.coerceAtLeast(1).coerceAtMost(90))
            urlWindowTexts.isNotEmpty() -> urlWindowTexts
            else -> emptyList()
        }

        val totalSteps = if (customWindows.isNotEmpty()) windows.size else maxOf(windows.size, textChunks.size).coerceAtLeast(1)
        val viralConfig = ViralHookScriptEngine.extractConfig(request)
        val hasAnyAssemblyKey = assemblyPeekProvider().any { it.second.isNotBlank() }

        val perChunkParagraphs = mutableListOf<List<String>>()
        var priorSummary = ""
        var successfulChunks = 0
        var lastError: Exception? = null

        val quotaSaverOn = quotaSaverEnabledProvider()
        val framesPerWindow = if (totalSteps == 1 && effectiveDurationMs >= 150_000L) {
            (effectiveDurationMs / 28_000L).toInt().coerceIn(if (quotaSaverOn) 6 else 8, 11)
        } else {
            if (quotaSaverOn) 6 else 8
        }
        val frameMaxPx = if (quotaSaverOn) 448 else 512

        if (totalSteps == 1) {
            val singleWindow = windows.first()
            onProgressDetail(
                ProcessingStage.TRANSCRIBING,
                0.35f,
                if (request is RecapRequest.LocalVideo) {
                    "Watching scenes & analyzing ${singleWindow.label}…"
                } else {
                    "Preparing ${singleWindow.label} (${targetLang.label})…"
                },
            )
            var localTranscript: String? = null
            if (request is RecapRequest.LocalVideo && hasAnyAssemblyKey && context != null) {
                onProgressDetail(
                    ProcessingStage.TRANSCRIBING,
                    0.38f,
                    "AssemblyAI Speech-to-Text • ${singleWindow.label} စကားပြောကို စာသားပြောင်းနေသည်…",
                )
                val wav = LongFormRecapEngine.extractWindowedMonoWav(
                    context = context,
                    videoUri = request.info.uri,
                    startMs = singleWindow.startMs,
                    endMs = singleWindow.endMs,
                    applyVadSilenceTrim = turboConfig.enableVadSilenceSkip,
                )
                if (wav != null) {
                    localTranscript = transcribeWindowWithFailover(wav) { switchMsg ->
                        onProgressDetail(ProcessingStage.TRANSCRIBING, 0.50f, switchMsg)
                    }
                    runCatching { wav.delete() }
                }
            }
            val singleWindowFrames = if (request is RecapRequest.LocalVideo && context != null) {
                LongFormRecapEngine.extractWindowedKeyframesJpeg(
                    context = context,
                    videoUri = request.info.uri,
                    startMs = singleWindow.startMs,
                    endMs = singleWindow.endMs,
                    frameCount = framesPerWindow,
                    maxDimensionPx = frameMaxPx,
                )
            } else {
                emptyList()
            }

            val singleWindowAudioBytes = if (
                request is RecapRequest.LocalVideo &&
                context != null &&
                localTranscript.isNullOrBlank()
            ) {
                extractBoundedInlineWavBytes(
                    context = context,
                    videoUri = request.info.uri,
                    startMs = singleWindow.startMs,
                    endMs = singleWindow.endMs,
                    visualFramesBytes = singleWindowFrames.sumOf { it.jpegBytes.size },
                )
            } else {
                null
            }

            onProgressDetail(
                ProcessingStage.WRITING_BURMESE_SCRIPT,
                0.72f,
                when {
                    !localTranscript.isNullOrBlank() ->
                        "AssemblyAI စာသားပြောင်းပြီး ✓ • writing ${viralConfig.narrativeTone.shortLabel} recap in ${targetLang.label}…"
                    singleWindowFrames.isNotEmpty() && singleWindowAudioBytes != null ->
                        "Watching ${singleWindowFrames.size} scenes & listening to audio (${viralConfig.narrativeTone.shortLabel}) → ${targetLang.label}…"
                    singleWindowFrames.isNotEmpty() ->
                        "Watching ${singleWindowFrames.size} scenes & writing ${viralConfig.narrativeTone.shortLabel} recap in ${targetLang.label}…"
                    singleWindowAudioBytes != null ->
                        "Listening to audio & writing ${viralConfig.narrativeTone.shortLabel} recap in ${targetLang.label}…"
                    else ->
                        "Writing ${viralConfig.narrativeTone.shortLabel} script in ${targetLang.label}…"
                },
            )
            val prompt = buildChunkPrompt(
                request = request,
                sourceTitle = sourceTitle,
                durationMs = effectiveDurationMs,
                toolUsed = toolUsed,
                targetLang = targetLang,
                window = singleWindow,
                chunkTextOverride = localTranscript ?: textChunks.firstOrNull(),
                previousContext = "",
                hasVisualFrames = singleWindowFrames.isNotEmpty(),
                hasInlineAudio = singleWindowAudioBytes != null,
            )
            val paragraphs = generateParagraphsWithFailover(
                prompt = prompt,
                workerIndex = 0,
                visualFrames = singleWindowFrames,
                inlineAudioWavBytes = singleWindowAudioBytes,
            ) { switchMsg ->
                onProgressDetail(ProcessingStage.WRITING_BURMESE_SCRIPT, 0.76f, switchMsg)
            }
            perChunkParagraphs += paragraphs
        } else {
            // Multi-window pipeline scaled cleanly up to 3 hours (10,800 seconds)
            val effectiveWindows = if (windows.size == totalSteps) {
                windows
            } else {
                LongFormRecapEngine.buildTimeWindows(
                    totalDurationMs = effectiveDurationMs,
                    windowMinutes = (effectiveDurationMs / 60_000L / totalSteps).toInt().coerceAtLeast(3),
                    maxDurationMs = MAX_RECAP_DURATION_MS,
                ).let { built ->
                    if (built.size == totalSteps) built else (0 until totalSteps).map { idx ->
                        val start = (effectiveDurationMs * idx) / totalSteps
                        val end = (effectiveDurationMs * (idx + 1)) / totalSteps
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

            val workers = if (totalSteps > 1) {
                turboConfig.speedPreset.maxParallelWorkers.coerceIn(1, totalSteps)
            } else {
                1
            }

            // Stage A: Parallel Audio Window Extract + VAD Silence Trim + AssemblyAI 6-Key Round-Robin Transcription
            val stageATranscripts = arrayOfNulls<String>(totalSteps)
            for (idx in 0 until totalSteps) {
                stageATranscripts[idx] = textChunks.getOrNull(idx)
            }

            val hasAssemblyKeys = request is RecapRequest.LocalVideo &&
                context != null &&
                hasAnyAssemblyKey

            if (hasAssemblyKeys && request is RecapRequest.LocalVideo && context != null) {
                val asrSemaphore = Semaphore(workers)
                val asrCompleted = AtomicInteger(0)
                val speedLabel = if (workers > 1) "${workers}x Turbo" else "1x Safe"
                val vadLabel = if (turboConfig.enableVadSilenceSkip) " • VAD Trim" else ""
                onProgressDetail(
                    ProcessingStage.TRANSCRIBING,
                    0.20f,
                    "AssemblyAI Speech-to-Text • $totalSteps ပိုင်း ($speedLabel$vadLabel)…",
                )
                coroutineScope {
                    (0 until totalSteps).map { idx ->
                        async {
                            asrSemaphore.withPermit {
                                val window = effectiveWindows.getOrElse(idx) { effectiveWindows.last() }
                                val wav = LongFormRecapEngine.extractWindowedMonoWav(
                                    context = context,
                                    videoUri = request.info.uri,
                                    startMs = window.startMs,
                                    endMs = window.endMs,
                                    applyVadSilenceTrim = turboConfig.enableVadSilenceSkip,
                                )
                                if (wav != null) {
                                    stageATranscripts[idx] = transcribeWindowWithFailover(
                                        wav = wav,
                                        workerIndex = idx,
                                    ) { switchMsg ->
                                        val pct = 0.20f + ((asrCompleted.get().toFloat() / totalSteps.toFloat()) * 0.35f)
                                        onProgressDetail(ProcessingStage.TRANSCRIBING, pct, switchMsg)
                                    }
                                    runCatching { wav.delete() }
                                }
                                    val done = asrCompleted.incrementAndGet()
                                    val pct = 0.20f + ((done.toFloat() / totalSteps.toFloat()) * 0.35f)
                                    onProgressDetail(
                                        ProcessingStage.TRANSCRIBING,
                                        pct,
                                        ChunkProgressAndSpeakerEngine.formatStructuredChunkMarker(
                                            completedChunks = done,
                                            totalChunks = totalSteps,
                                            currentChunkIndex = done.coerceAtMost(totalSteps - 1),
                                            cleanDetail = "Transcribed $done/$totalSteps parts ($speedLabel$vadLabel)…",
                                        ),
                                    )
                                }
                            }
                        }.awaitAll()
                    }
                }

            // Stage B: Script Translation & Generation with 7-Key Gemini Round-Robin + Auto-Failover
            val scriptResults = Array<List<String>?>(totalSteps) { null }
            val startBProgress = if (hasAssemblyKeys) 0.56f else 0.22f
            val spanBProgress = 0.89f - startBProgress

            suspend fun writeSingleChunk(idx: Int, continuity: String): List<String> {
                val window = effectiveWindows.getOrElse(idx) { effectiveWindows.last() }
                val windowFrames = if (request is RecapRequest.LocalVideo && context != null) {
                    LongFormRecapEngine.extractWindowedKeyframesJpeg(
                        context = context,
                        videoUri = request.info.uri,
                        startMs = window.startMs,
                        endMs = window.endMs,
                        frameCount = if (quotaSaverOn) 5 else 7,
                        maxDimensionPx = frameMaxPx,
                    )
                } else {
                    emptyList()
                }
                val windowAudioBytes = if (
                    request is RecapRequest.LocalVideo &&
                    context != null &&
                    stageATranscripts[idx].isNullOrBlank()
                ) {
                    extractBoundedInlineWavBytes(
                        context = context,
                        videoUri = request.info.uri,
                        startMs = window.startMs,
                        endMs = window.endMs,
                        visualFramesBytes = windowFrames.sumOf { it.jpegBytes.size },
                    )
                } else {
                    null
                }
                val prompt = buildChunkPrompt(
                    request = request,
                    sourceTitle = sourceTitle,
                    durationMs = effectiveDurationMs,
                    toolUsed = toolUsed,
                    targetLang = targetLang,
                    window = window,
                    chunkTextOverride = stageATranscripts[idx],
                    previousContext = continuity,
                    hasVisualFrames = windowFrames.isNotEmpty(),
                    hasInlineAudio = windowAudioBytes != null,
                )
                return try {
                    generateParagraphsWithFailover(
                        prompt = prompt,
                        workerIndex = idx,
                        visualFrames = windowFrames,
                        inlineAudioWavBytes = windowAudioBytes,
                    ) { switchMsg ->
                        val stepProgress = startBProgress + ((idx.toFloat() / totalSteps.toFloat()) * spanBProgress)
                        onProgressDetail(ProcessingStage.WRITING_BURMESE_SCRIPT, stepProgress.coerceAtMost(0.89f), switchMsg)
                    }.also { successfulChunks++ }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastError = e
                    logWarn("Gemini chunk generation failed for ${window.label}", e)
                    if (isGeoLocationBlockedError(e)) {
                        throw e
                    }
                    if (successfulChunks == 0 && (idx >= 1 || isGeminiKeyLimitOrAuthError(e))) {
                        throw e
                    }
                    fallbackParagraphs(sourceTitle, targetLang, window)
                }
            }

            if (workers <= 1 || totalSteps <= 1) {
                for (idx in 0 until totalSteps) {
                    val window = effectiveWindows.getOrElse(idx) { effectiveWindows.last() }
                    val stepProgress = startBProgress + ((idx.toFloat() / totalSteps.toFloat()) * spanBProgress)
                    onProgressDetail(
                        ProcessingStage.WRITING_BURMESE_SCRIPT,
                        stepProgress.coerceAtMost(0.89f),
                        ChunkProgressAndSpeakerEngine.formatStructuredChunkMarker(
                            completedChunks = idx,
                            totalChunks = totalSteps,
                            currentChunkIndex = idx,
                            cleanDetail = "Writing Part ${idx + 1}/$totalSteps (${viralConfig.narrativeTone.shortLabel}) → ${targetLang.code}…",
                        ),
                    )
                    val chunkParagraphs = writeSingleChunk(idx, priorSummary)
                    scriptResults[idx] = chunkParagraphs
                    priorSummary = ViralHookScriptEngine.extractContinuityMemory(
                        previousMemory = priorSummary,
                        chunkParagraphs = chunkParagraphs,
                        userBibleNotes = viralConfig.characterBibleNotes,
                    )
                }
                onProgressDetail(
                    ProcessingStage.WRITING_BURMESE_SCRIPT,
                    0.89f,
                    ChunkProgressAndSpeakerEngine.formatStructuredChunkMarker(
                        completedChunks = totalSteps,
                        totalChunks = totalSteps,
                        currentChunkIndex = totalSteps - 1,
                        cleanDetail = "Completed $totalSteps/$totalSteps parts → ${targetLang.code}",
                    ),
                )
            } else {
                // Turbo Parallel Stage B: anchor Part 1 for character/tone continuity, then run remaining parts concurrently across Gemini keys
                onProgressDetail(
                    ProcessingStage.WRITING_BURMESE_SCRIPT,
                    startBProgress,
                    ChunkProgressAndSpeakerEngine.formatStructuredChunkMarker(
                        completedChunks = 0,
                        totalChunks = totalSteps,
                        currentChunkIndex = 0,
                        cleanDetail = "Anchoring Part 1/$totalSteps (${workers}x Turbo)…",
                    ),
                )
                val firstParagraphs = writeSingleChunk(0, priorSummary)
                scriptResults[0] = firstParagraphs
                val anchorContext = ViralHookScriptEngine.extractContinuityMemory(
                    previousMemory = priorSummary,
                    chunkParagraphs = firstParagraphs,
                    userBibleNotes = viralConfig.characterBibleNotes,
                )

                val scriptSemaphore = Semaphore(workers)
                val writtenCount = AtomicInteger(1)
                val successCounter = AtomicInteger(successfulChunks)
                coroutineScope {
                    (1 until totalSteps).map { idx ->
                        async {
                            scriptSemaphore.withPermit {
                                val window = effectiveWindows.getOrElse(idx) { effectiveWindows.last() }
                                val windowFrames = if (request is RecapRequest.LocalVideo && context != null) {
                                    LongFormRecapEngine.extractWindowedKeyframesJpeg(
                                        context = context,
                                        videoUri = request.info.uri,
                                        startMs = window.startMs,
                                        endMs = window.endMs,
                                        frameCount = if (quotaSaverOn) 5 else 7,
                                        maxDimensionPx = frameMaxPx,
                                    )
                                } else {
                                    emptyList()
                                }
                                val windowAudioBytes = if (
                                    request is RecapRequest.LocalVideo &&
                                    context != null &&
                                    stageATranscripts[idx].isNullOrBlank()
                                ) {
                                    extractBoundedInlineWavBytes(
                                        context = context,
                                        videoUri = request.info.uri,
                                        startMs = window.startMs,
                                        endMs = window.endMs,
                                        visualFramesBytes = windowFrames.sumOf { it.jpegBytes.size },
                                    )
                                } else {
                                    null
                                }
                                val prompt = buildChunkPrompt(
                                    request = request,
                                    sourceTitle = sourceTitle,
                                    durationMs = effectiveDurationMs,
                                    toolUsed = toolUsed,
                                    targetLang = targetLang,
                                    window = window,
                                    chunkTextOverride = stageATranscripts[idx],
                                    previousContext = anchorContext,
                                    hasVisualFrames = windowFrames.isNotEmpty(),
                                    hasInlineAudio = windowAudioBytes != null,
                                )
                                val chunkParagraphs = try {
                                    generateParagraphsWithFailover(
                                        prompt = prompt,
                                        workerIndex = idx,
                                        visualFrames = windowFrames,
                                        inlineAudioWavBytes = windowAudioBytes,
                                    ) { switchMsg ->
                                        val pct = startBProgress + ((writtenCount.get().toFloat() / totalSteps.toFloat()) * spanBProgress)
                                        onProgressDetail(ProcessingStage.WRITING_BURMESE_SCRIPT, pct.coerceAtMost(0.89f), switchMsg)
                                    }.also {
                                        successCounter.incrementAndGet()
                                    }
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    lastError = e
                                    logWarn("Gemini parallel chunk generation failed for ${window.label}", e)
                                    if (isGeoLocationBlockedError(e)) {
                                        throw e
                                    }
                                    if (isGeminiKeyLimitOrAuthError(e) && successCounter.get() == 0) {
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
                                    ChunkProgressAndSpeakerEngine.formatStructuredChunkMarker(
                                        completedChunks = done,
                                        totalChunks = totalSteps,
                                        currentChunkIndex = done.coerceAtMost(totalSteps - 1),
                                        cleanDetail = "Turbo Script $done/$totalSteps (${viralConfig.narrativeTone.shortLabel}) → ${targetLang.code}…",
                                    ),
                                )
                            }
                        }
                    }.awaitAll()
                }
                successfulChunks = successCounter.get()
            }

            for (idx in 0 until totalSteps) {
                perChunkParagraphs += (scriptResults[idx] ?: fallbackParagraphs(sourceTitle, targetLang, effectiveWindows.getOrElse(idx) { effectiveWindows.last() }))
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
                isTruncatedAtMaxLimit = wasTruncatedTo15Min,
                sourceOriginalDurationMs = cappedPlan.originalDurationMs,
                limitNoticeMessage = limitNotice,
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
            isTruncatedAtMaxLimit = wasTruncatedTo15Min,
            sourceOriginalDurationMs = cappedPlan.originalDurationMs,
            limitNoticeMessage = limitNotice,
        )
    }

    private suspend fun generateParagraphsWithFailover(
        prompt: String,
        workerIndex: Int = 0,
        visualFrames: List<LongFormRecapEngine.VideoSceneFrame> = emptyList(),
        inlineAudioWavBytes: ByteArray? = null,
        onKeySwitchedMessage: ((String) -> Unit)? = null,
    ): List<String> {
        val text = generateTextWithGeminiFailover(
            prompt = prompt,
            workerIndex = workerIndex,
            visualFrames = visualFrames,
            inlineAudioWavBytes = inlineAudioWavBytes,
            onKeySwitchedMessage = onKeySwitchedMessage,
        )
        return parseParagraphs(text)
    }

    internal suspend fun generateTextWithGeminiFailover(
        prompt: String,
        workerIndex: Int = 0,
        visualFrames: List<LongFormRecapEngine.VideoSceneFrame> = emptyList(),
        inlineAudioWavBytes: ByteArray? = null,
        onKeySwitchedMessage: ((String) -> Unit)? = null,
    ): String {
        val rawCandidates = geminiFailoverCandidatesProvider()
            .map { it.first to it.second.trim() }
            .filter { GeminiApiKeyValidator.isValid(it.second) }
        val quotaSaverOn = quotaSaverEnabledProvider()
        val frameTag = if (visualFrames.isEmpty()) "" else "frames=${visualFrames.size}:${visualFrames.first().timestampMs}-${visualFrames.last().timestampMs}\u0000"

        if (rawCandidates.isEmpty()) {
            val firebaseGenerator = firebaseAiTextGenerator
            if (firebaseAiAvailableProvider() && firebaseGenerator != null) {
                val firebaseCacheKey = "firebase-ai-logic\u0000$frameTag$prompt"
                if (quotaSaverOn && inlineAudioWavBytes == null) {
                    synchronized(responseCacheLock) { responseCache[firebaseCacheKey] }?.let { cached ->
                        if (cached.isNotBlank()) return cached
                    }
                }
                val generated = firebaseGenerator.invoke(prompt, visualFrames, inlineAudioWavBytes).trim()
                if (generated.isBlank()) {
                    throw IllegalStateException("Built-in Gemini AI returned an empty response")
                }
                if (quotaSaverOn && inlineAudioWavBytes == null) {
                    synchronized(responseCacheLock) {
                        responseCache[firebaseCacheKey] = generated
                    }
                }
                return generated
            }
            val localEndpoint = GeminiRelayRouter.normalizeLocalLlmEndpoint(localLlmEndpointProvider())
            if (localEndpoint.isNotEmpty()) {
                onKeySwitchedMessage?.invoke("No Gemini Key — routing story synthesis to Local Story LLM…")
                return LocalLlmStoryBridge.generateViaLocalEndpointBlocking(
                    httpClient = httpClient,
                    endpointUrl = localEndpoint,
                    prompt = prompt,
                )
            }
            throw IllegalStateException(ApiKeyConfigState.MISSING_GEMINI_KEY_PROMPT)
        }
        val preferredModelId = modelProvider().modelId
        val cacheKey = "$preferredModelId\u0000$frameTag$prompt"
        if (quotaSaverOn && inlineAudioWavBytes == null) {
            synchronized(responseCacheLock) { responseCache[cacheKey] }?.let { cached ->
                if (cached.isNotBlank()) return cached
            }
        }

        val offset = workerIndex.mod(rawCandidates.size)
        val rotatedCandidates = if (offset == 0) {
            rawCandidates
        } else {
            rawCandidates.drop(offset) + rawCandidates.take(offset)
        }
        val nowMs = nowMsProvider()
        val orderedCandidates = if (quotaSaverOn) {
            val nonCooling = rotatedCandidates.filter { (slot, _) ->
                (transientCooldownUntilMs[slot] ?: 0L) <= nowMs
            }
            nonCooling.ifEmpty { rotatedCandidates }
        } else {
            rotatedCandidates
        }

        val effectivePreferredModel = if (quotaSaverOn) {
            workingModelByPreferred[preferredModelId] ?: preferredModelId
        } else {
            preferredModelId
        }
        val baseModelChain = buildModelFallbackSequence(effectivePreferredModel)
        val nonOverloadedModels = baseModelChain.filter { modelId ->
            (overloadedModelCooldownUntilMs[modelId] ?: 0L) <= nowMs
        }
        val modelChain = if (nonOverloadedModels.isNotEmpty()) {
            // Put ready models first while keeping congested ones as a final safety net
            nonOverloadedModels + baseModelChain.filterNot { it in nonOverloadedModels }
        } else {
            baseModelChain
        }

        val maxPasses = if (customTextGenerator == null || allowPassRetryInTests) 2 else 1
        var lastError: Exception? = null

        for (pass in 0 until maxPasses) {
            if (pass > 0) {
                val shouldRetryTransient = lastError != null && (
                    isModelOverloadedOrUnavailableError(lastError) ||
                        isTransientRateLimitError(lastError) ||
                        lastError is java.io.IOException
                    )
                if (!shouldRetryTransient) break
                if (customTextGenerator == null) {
                    kotlinx.coroutines.delay(CONGESTION_RETRY_BACKOFF_MS)
                }
            }

            for ((pos, candidate) in orderedCandidates.withIndex()) {
                val (slotIndex, rawApiKey) = candidate
                val apiKey = rawApiKey.trim()
                var failedOnlyWith404 = false
                var failedOnlyWithModelCongestion = false
                var saw404BeforeSuccess = false

                for ((mIdx, activeModelId) in modelChain.withIndex()) {
                    try {
                        if (quotaSaverOn && customTextGenerator == null) {
                            val prevRequestMs = lastKeyRequestMs[slotIndex]
                            if (prevRequestMs != null) {
                                val elapsed = nowMsProvider() - prevRequestMs
                                if (elapsed in 0 until MIN_KEY_SPACING_MS) {
                                    kotlinx.coroutines.delay(MIN_KEY_SPACING_MS - elapsed)
                                }
                            }
                            lastKeyRequestMs[slotIndex] = nowMsProvider()
                        }
                        val text = if (customTextGenerator != null) {
                            customTextGenerator.invoke(apiKey, activeModelId, prompt)
                        } else {
                            callGeminiGenerateContentRest(
                                apiKey = apiKey,
                                modelId = activeModelId,
                                prompt = prompt,
                                visualFrames = visualFrames,
                                inlineAudioWavBytes = inlineAudioWavBytes,
                            )
                        }.trim()
                        if (text.isBlank()) {
                            throw IllegalStateException("Gemini returned an empty response")
                        }
                        transientCooldownUntilMs.remove(slotIndex)
                        overloadedModelCooldownUntilMs.remove(activeModelId)
                        if (quotaSaverOn) {
                            if (saw404BeforeSuccess && activeModelId != preferredModelId) {
                                workingModelByPreferred[preferredModelId] = activeModelId
                            }
                            synchronized(responseCacheLock) {
                                responseCache[cacheKey] = text
                            }
                        }
                        return text
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        lastError = e
                        if (isGeoLocationBlockedError(e)) {
                            val localEndpoint = GeminiRelayRouter.normalizeLocalLlmEndpoint(localLlmEndpointProvider())
                            if (localEndpoint.isNotEmpty()) {
                                runCatching {
                                    onKeySwitchedMessage?.invoke("Geo-blocked — failing over to Local Story LLM…")
                                    LocalLlmStoryBridge.generateViaLocalEndpointBlocking(
                                        httpClient = httpClient,
                                        endpointUrl = localEndpoint,
                                        prompt = prompt,
                                    )
                                }.getOrNull()?.takeIf { it.isNotBlank() }?.let { recovered ->
                                    return recovered
                                }
                            }
                            logWarn(
                                "Gemini API rejected request due to unsupported user location/region ($activeModelId); aborting failover cleanly without penalizing keys",
                                e,
                            )
                            throw e
                        }
                        if (isModelNotFoundError(e) && mIdx < modelChain.lastIndex) {
                            saw404BeforeSuccess = true
                            logWarn(
                                "Gemini model $activeModelId returned 404/NOT_FOUND on Key #${if (slotIndex >= 0) slotIndex + 1 else 0}; trying ${modelChain[mIdx + 1]} without marking key limited",
                                e,
                            )
                            continue
                        }
                        if (isModelNotFoundError(e)) {
                            failedOnlyWith404 = true
                            logWarn(
                                "All fallback Gemini models returned 404 on Key #${if (slotIndex >= 0) slotIndex + 1 else 0}; preserving key quota",
                                e,
                            )
                            break
                        }
                        if (isModelOverloadedOrUnavailableError(e)) {
                            overloadedModelCooldownUntilMs[activeModelId] =
                                nowMsProvider() + MODEL_CONGESTION_COOLDOWN_MS
                            if (mIdx < modelChain.lastIndex) {
                                logWarn(
                                    "Gemini model $activeModelId returned 503/high-demand on Key #${if (slotIndex >= 0) slotIndex + 1 else 0}; falling back to ${modelChain[mIdx + 1]} without penalizing key",
                                    e,
                                )
                                continue
                            }
                            failedOnlyWithModelCongestion = true
                            logWarn(
                                "All fallback Gemini models returned 503/unavailable on Key #${if (slotIndex >= 0) slotIndex + 1 else 0}; preserving key quota",
                                e,
                            )
                            break
                        }
                        logWarn(
                            "Gemini request failed on Key #${if (slotIndex >= 0) slotIndex + 1 else 0} ($activeModelId): ${e.message}",
                            e,
                        )
                        if (quotaSaverOn && isTransientRateLimitError(e)) {
                            transientCooldownUntilMs[slotIndex] = nowMsProvider() + TRANSIENT_COOLDOWN_MS
                        } else if (isGeminiKeyLimitOrAuthError(e) && slotIndex >= 0) {
                            onGeminiSlotLimitReached(slotIndex)
                        }
                        break
                    }
                }

                if (!failedOnlyWith404) {
                    val nextCandidate = orderedCandidates.getOrNull(pos + 1)
                    if (nextCandidate != null) {
                        val fromLabel = if (slotIndex >= 0) "Key #${slotIndex + 1}" else "Env Key"
                        val toLabel = if (nextCandidate.first >= 0) "Key #${nextCandidate.first + 1}" else "Backup Key"
                        onKeySwitchedMessage?.invoke(
                            if (failedOnlyWithModelCongestion) {
                                "Gemini $fromLabel model busy (503) — trying $toLabel…"
                            } else {
                                "Gemini $fromLabel failed/limited — auto-switching to $toLabel…"
                            }
                        )
                        if (slotIndex >= 0 && nextCandidate.first >= 0) {
                            onGeminiKeySwitched(slotIndex, nextCandidate.first)
                        }
                    }
                }
            }
        }

        val firebaseGenerator = firebaseAiTextGenerator
        if (firebaseAiAvailableProvider() && firebaseGenerator != null) {
            runCatching {
                onKeySwitchedMessage?.invoke("User Gemini keys busy — switching to Built-in Gemini AI…")
                firebaseGenerator.invoke(prompt, visualFrames, inlineAudioWavBytes).trim()
            }.getOrNull()?.takeIf { it.isNotBlank() }?.let { recovered ->
                if (quotaSaverOn && inlineAudioWavBytes == null) {
                    synchronized(responseCacheLock) {
                        responseCache[cacheKey] = recovered
                    }
                }
                return recovered
            }
        }

        val localEndpoint = GeminiRelayRouter.normalizeLocalLlmEndpoint(localLlmEndpointProvider())
        if (localEndpoint.isNotEmpty()) {
            runCatching {
                onKeySwitchedMessage?.invoke("Gemini unavailable — switching to Local Story LLM…")
                LocalLlmStoryBridge.generateViaLocalEndpointBlocking(
                    httpClient = httpClient,
                    endpointUrl = localEndpoint,
                    prompt = prompt,
                )
            }.getOrNull()?.takeIf { it.isNotBlank() }?.let { recovered ->
                if (quotaSaverOn && inlineAudioWavBytes == null) {
                    synchronized(responseCacheLock) {
                        responseCache[cacheKey] = recovered
                    }
                }
                return recovered
            }
        }

        throw (lastError ?: IllegalStateException("All configured Gemini API keys failed"))
    }

    private fun parseParagraphs(rawText: String): List<String> {
        val text = rawText.trim()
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

    /**
     * Generates custom Burmese text output directly via Google Gemini using round-robin &
     * automatic failover across all valid configured Gemini keys.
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

        generateTextWithGeminiFailover(prompt = fullPrompt, workerIndex = 0)
    }

    suspend fun generateRawText(prompt: String): String = withContext(Dispatchers.IO) {
        generateTextWithGeminiFailover(prompt = prompt, workerIndex = 0)
    }

    internal fun buildChunkPrompt(
        request: RecapRequest,
        sourceTitle: String,
        durationMs: Long,
        toolUsed: DashboardTool,
        targetLang: RecapTargetLanguage,
        window: RecapTimeWindow,
        chunkTextOverride: String?,
        previousContext: String,
        hasVisualFrames: Boolean = false,
        hasInlineAudio: Boolean = false,
    ): String {
        val rawInputText = chunkTextOverride?.trim().orEmpty()
            .ifBlank { (request as? RecapRequest.TextInput)?.text?.trim().orEmpty() }
        val urlRequest = request as? RecapRequest.VideoUrl
        val rawUrl = urlRequest?.url?.trim().orEmpty()
        val urlMeta = urlRequest?.extractedMetadata
        val localInfo = (request as? RecapRequest.LocalVideo)?.info
        val isMultiPart = window.totalChunks > 1
        val viralConfig = ViralHookScriptEngine.extractConfig(request)
        val viralDirective = ViralHookScriptEngine.buildScriptDirective(
            config = viralConfig,
            targetLanguage = targetLang,
            isFirstChunk = window.chunkIndex == 0,
            isLastChunk = window.chunkIndex >= (window.totalChunks - 1).coerceAtLeast(0),
        )

        return buildString {
            append(
                if (toolUsed == DashboardTool.ORIGINAL_TO_RECAP) {
                    "You are Mini Recap's expert Original-Video-to-Story-Recap narrator (converting raw original movie/drama/series footage & dialogue directly into an engaging third-person storytelling recap, NOT remixing an existing recap). "
                } else {
                    "You are Mini Recap's expert translator and viral movie recap scriptwriter. "
                }
            )
            append("Target output language: ${targetLang.promptName}. ")
            append(targetLang.spokenRule)
            append(" ")
            append(viralDirective)
            append(" Source: \"$sourceTitle\" (total duration: ${SrtFormatter.formatDurationReadable(durationMs)}). ")
            val w = localInfo?.width ?: 0
            val h = localInfo?.height ?: 0
            if (w > 0 && h > 0) {
                append("Original video spec: ${w}x${h}. ")
            }
            if (!urlMeta?.authorOrSite.isNullOrBlank()) {
                append("Creator/Publisher: \"${urlMeta?.authorOrSite}\". ")
            }
            if (isMultiPart) {
                append("You are processing Part ${window.chunkIndex + 1} of ${window.totalChunks} covering timeline window ${window.label}. ")
            }
            if (hasVisualFrames && hasInlineAudio) {
                append(
                    "DUAL MULTIMODAL INPUT (VISUAL SCENE FRAMES + AUDIO CLIP) ARE ATTACHED across ${window.label}. Watch every chronological scene frame for silent action, facial emotions, settings, props, and on-screen cues WHILE listening to the audio clip for spoken dialogue, tone, male/female voices, and dramatic beats—fuse both signals seamlessly into an accurate recap without inventing unseen plot details. "
                )
            } else {
                if (hasVisualFrames) {
                    append(
                        "CHRONOLOGICAL VISUAL FRAMES ARE ATTACHED across ${window.label}. Watch every attached scene frame carefully in order—observe what characters are doing, their expressions, settings, action beats, subtitles/text on screen, and plot progression—and narrate what actually happens on screen accurately without inventing unrelated events. "
                    )
                }
                if (hasInlineAudio && rawInputText.isBlank()) {
                    append(
                        "AN AUDIO CLIP OF THIS SEGMENT IS ATTACHED. Listen closely to the spoken dialogue, distinct speakers (male vs female dialogue/characters), emotion, and background events, then narrate/translate accurately. "
                    )
                }
            }
            if (previousContext.isNotBlank()) {
                append("Continuity & Character Memory from previous part: \"$previousContext\". Continue smoothly without repeating the intro and keep character names identical. ")
            }
            val speakerAnalysis = ChunkProgressAndSpeakerEngine.analyzeSpeakerContext(
                rawTexts = listOfNotNull(rawInputText.takeIf { it.isNotBlank() }, urlMeta?.description),
                characterBibleNotes = viralConfig.characterBibleNotes,
            )
            if (speakerAnalysis.hasSpeakerContext) {
                append("${speakerAnalysis.promptDirective} ")
            }
            if (rawInputText.isNotBlank()) {
                append("\n\nExtracted Transcript / Source text for this part:\n\"\"\"\n${rawInputText.take(9000)}\n\"\"\"\n")
            } else if (rawUrl.isNotBlank()) {
                append("\n\nSource URL: $rawUrl\n")
                if (!urlMeta?.description.isNullOrBlank()) {
                    append("Extracted description/context:\n\"\"\"\n${urlMeta?.description?.take(2500)}\n\"\"\"\n")
                }
            }
            val windowSpanMs = (window.endMs - window.startMs).coerceAtLeast(15_000L)
            val paraTarget = when {
                isMultiPart && windowSpanMs >= 150_000L -> "5 to 7 crisp"
                isMultiPart -> "4 to 5 crisp"
                windowSpanMs >= 240_000L -> "10 to 14"
                windowSpanMs >= 150_000L -> "7 to 10"
                else -> "5 to 8"
            }
            append(
                when (toolUsed) {
                    DashboardTool.NEWS_VIDEO -> "Adapt into $paraTarget spoken news-style paragraphs in ${targetLang.promptName}."
                    DashboardTool.RECAP_TO_RECAP -> "Rewrite and remix into $paraTarget punchy narrative paragraphs in ${targetLang.promptName}."
                    DashboardTool.ORIGINAL_TO_RECAP ->
                        "Transform this raw original video into $paraTarget chronological third-person storytelling recap paragraphs in ${targetLang.promptName}: clearly introduce each character when they appear, turn raw dialogue and visual scenes into natural voice-over narrative (never literal line-by-line screenplay/subtitles), connect cause-and-effect plot beats smoothly, and build toward key turning points."
                    DashboardTool.DUBBING -> "Adapt into $paraTarget rhythmic voice-over dubbing lines in ${targetLang.promptName}."
                    DashboardTool.SUBTITLES, DashboardTool.SRT -> "Create $paraTarget concise subtitle-ready paragraphs in ${targetLang.promptName}."
                    else -> "Summarize and narrate the full scene-by-scene events into $paraTarget vivid spoken recap paragraphs in ${targetLang.promptName}."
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

    private fun transcribeWindowWithFailover(
        wav: java.io.File,
        workerIndex: Int = 0,
        onKeySwitchedMessage: (String) -> Unit,
    ): String? {
        val rawCandidates = assemblyFailoverCandidatesProvider()
            .filter { it.second.isNotBlank() }
        if (rawCandidates.isEmpty()) return null

        val offset = workerIndex.mod(rawCandidates.size)
        val candidates = if (offset == 0) {
            rawCandidates
        } else {
            rawCandidates.drop(offset) + rawCandidates.take(offset)
        }

        return runCatching {
            LongFormRecapEngine.transcribeWithAssemblyAiFailover(
                wavFile = wav,
                candidateKeys = candidates,
                httpClient = httpClient,
                onKeyLimitReached = { limitedSlot, _ ->
                    onAssemblySlotLimitReached(limitedSlot)
                    val nextSlot = assemblyPeekProvider()
                        .firstOrNull { it.first != limitedSlot && it.second.isNotBlank() }
                        ?.first
                    if (nextSlot != null && limitedSlot >= 0) {
                        val nextLabel = if (nextSlot >= 0) "Key #${nextSlot + 1}" else "Backup Env Key"
                        onKeySwitchedMessage(
                            "Assembly Key #${limitedSlot + 1} limit reached — auto-switching to $nextLabel…"
                        )
                    }
                },
            )
        }.onFailure { e ->
            if (e is CancellationException) throw e
            logWarn("AssemblyAI failover transcription failed", e)
        }.getOrNull()
    }

    private fun logWarn(msg: String, tr: Throwable? = null) {
        runCatching { Log.w(GEMINI_TAG, msg, tr) }
    }

    companion object {
        const val GEMINI_REST_BASE = "https://generativelanguage.googleapis.com/v1beta/models"
        const val PRIMARY_FLASH_MODEL_ID = "gemini-3.8-flash"
        internal const val MAX_RESPONSE_CACHE_ENTRIES = 32
        internal const val TRANSIENT_COOLDOWN_MS = 60_000L
        internal const val MODEL_CONGESTION_COOLDOWN_MS = 60_000L
        internal const val MIN_KEY_SPACING_MS = 450L
        internal const val CONGESTION_RETRY_BACKOFF_MS = 1_200L

        fun buildModelFallbackSequence(preferredModelId: String): List<String> {
            return listOf(
                preferredModelId.trim().removePrefix("models/"),
                PRIMARY_FLASH_MODEL_ID,
                "gemini-2.5-flash",
                "gemini-2.5-flash-lite",
                "gemini-2.0-flash",
                "gemini-flash-latest",
            ).filter { it.isNotEmpty() }.distinct()
        }

        fun buildGenerateContentJsonPayload(prompt: String): String {
            val escaped = NeuralVoiceEngine.escapeJsonString(prompt)
            return """{"contents":[{"parts":[{"text":"$escaped"}]}],"generationConfig":{"temperature":0.7,"topP":0.95,"maxOutputTokens":4096}}"""
        }

        private fun extractBoundedInlineWavBytes(
            context: Context,
            videoUri: Uri,
            startMs: Long,
            endMs: Long,
            visualFramesBytes: Int = 0,
        ): ByteArray? {
            val remainingInlineBudget = (9_500_000 - visualFramesBytes.coerceAtLeast(0))
                .coerceIn(1_500_000, 6_000_000)
            return LongFormRecapEngine.extractCompactBoundedWavBytes(
                context = context,
                videoUri = videoUri,
                startMs = startMs,
                endMs = endMs,
                maxInlineBytes = remainingInlineBudget,
            )
        }

        fun buildMultimodalGenerateContentJsonPayload(
            prompt: String,
            visualFrames: List<LongFormRecapEngine.VideoSceneFrame>,
            inlineAudioWavBytes: ByteArray? = null,
        ): String {
            if (visualFrames.isEmpty() && (inlineAudioWavBytes == null || inlineAudioWavBytes.isEmpty())) {
                return buildGenerateContentJsonPayload(prompt)
            }
            val partsBuilder = StringBuilder()
            partsBuilder.append("""{"text":"${NeuralVoiceEngine.escapeJsonString(prompt)}"}""")
            visualFrames.forEach { frame ->
                if (frame.jpegBytes.isNotEmpty()) {
                    val labelEscaped = NeuralVoiceEngine.escapeJsonString("[Scene Frame @ ${frame.timestampLabel}]")
                    val b64 = encodeBase64PureKotlin(frame.jpegBytes)
                    partsBuilder.append(""",{"text":"$labelEscaped"}""")
                    partsBuilder.append(""",{"inlineData":{"mimeType":"image/jpeg","data":"$b64"}}""")
                }
            }
            if (inlineAudioWavBytes != null && inlineAudioWavBytes.isNotEmpty()) {
                val audioB64 = encodeBase64PureKotlin(inlineAudioWavBytes)
                partsBuilder.append(""",{"inlineData":{"mimeType":"audio/wav","data":"$audioB64"}}""")
            }
            return """{"contents":[{"parts":[$partsBuilder]}],"generationConfig":{"temperature":0.65,"topP":0.95,"maxOutputTokens":4096}}"""
        }

        private const val B64_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

        fun encodeBase64PureKotlin(bytes: ByteArray): String {
            if (bytes.isEmpty()) return ""
            val sb = StringBuilder(((bytes.size + 2) / 3) * 4)
            var i = 0
            while (i < bytes.size) {
                val b0 = bytes[i].toInt() and 0xFF
                val hasB1 = i + 1 < bytes.size
                val hasB2 = i + 2 < bytes.size
                val b1 = if (hasB1) bytes[i + 1].toInt() and 0xFF else 0
                val b2 = if (hasB2) bytes[i + 2].toInt() and 0xFF else 0
                val triple = (b0 shl 16) or (b1 shl 8) or b2
                sb.append(B64_ALPHABET[(triple ushr 18) and 0x3F])
                sb.append(B64_ALPHABET[(triple ushr 12) and 0x3F])
                sb.append(if (hasB1) B64_ALPHABET[(triple ushr 6) and 0x3F] else '=')
                sb.append(if (hasB2) B64_ALPHABET[triple and 0x3F] else '=')
                i += 3
            }
            return sb.toString()
        }

        internal fun parseGeminiGenerateContentTextSafely(rawBody: String): String {
            if (rawBody.isBlank()) return ""
            val orgJsonText = runCatching {
                val root = JSONObject(rawBody)
                val candidates = root.optJSONArray("candidates") ?: return@runCatching ""
                if (candidates.length() == 0) return@runCatching ""
                val firstCandidate = candidates.optJSONObject(0) ?: return@runCatching ""
                val content = firstCandidate.optJSONObject("content") ?: return@runCatching ""
                val parts = content.optJSONArray("parts") ?: return@runCatching ""
                buildString {
                    for (i in 0 until parts.length()) {
                        val partText = parts.optJSONObject(i)?.optString("text", "").orEmpty()
                        if (partText.isNotEmpty()) {
                            if (isNotEmpty()) append('\n')
                            append(partText)
                        }
                    }
                }.trim()
            }.getOrNull()
            if (!orgJsonText.isNullOrEmpty()) return orgJsonText

            // Pure-Kotlin fallback parser (handles escaped quotes/newlines safely without org.json dependency)
            val textFieldRegex = Regex(""""text"\s*:\s*"((?:\\.|[^"\\])*)"""")
            return textFieldRegex.findAll(rawBody)
                .map { unescapeJsonString(it.groupValues[1]) }
                .filter { it.isNotBlank() }
                .joinToString("\n")
                .trim()
        }

        internal fun parseGeminiErrorResponseSafely(
            httpCode: Int,
            rawBody: String,
        ): GeminiApiHttpException {
            val orgJsonParsed = runCatching {
                val root = JSONObject(rawBody)
                val errObj = root.optJSONObject("error") ?: root
                val code = errObj.optInt("code", httpCode)
                val status = errObj.optString("status", "").trim()
                val msg = errObj.optString("message", "").trim()
                val detailsHint = errObj.optJSONArray("details")?.let { arr ->
                    (0 until arr.length()).mapNotNull { idx ->
                        arr.optJSONObject(idx)?.optString("reason")?.takeIf { it.isNotBlank() }
                    }.joinToString(", ")
                }.orEmpty()
                val composed = buildString {
                    append("HTTP ").append(code)
                    if (status.isNotEmpty()) append(" ").append(status)
                    if (msg.isNotEmpty()) append(": ").append(msg)
                    if (detailsHint.isNotEmpty()) append(" [").append(detailsHint).append("]")
                }
                GeminiApiHttpException(
                    httpCode = code,
                    apiStatus = status,
                    message = composed.ifBlank { "HTTP $httpCode Gemini API error" },
                )
            }.getOrNull()
            if (orgJsonParsed != null) return orgJsonParsed

            val parsedCode = Regex(""""code"\s*:\s*(\d+)""").find(rawBody)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: httpCode
            val parsedStatus = Regex(""""status"\s*:\s*"((?:\\.|[^"\\])*)"""").find(rawBody)?.groupValues?.getOrNull(1)
                ?.let { unescapeJsonString(it).trim() }.orEmpty()
                .ifEmpty { if (parsedCode == 404) "NOT_FOUND" else "" }
            val parsedMsg = Regex(""""message"\s*:\s*"((?:\\.|[^"\\])*)"""").find(rawBody)?.groupValues?.getOrNull(1)
                ?.let { unescapeJsonString(it).trim() }.orEmpty()
            val message = buildString {
                append("HTTP ").append(parsedCode)
                if (parsedStatus.isNotEmpty()) append(" ").append(parsedStatus)
                if (parsedMsg.isNotEmpty()) append(": ").append(parsedMsg)
            }.ifBlank {
                "HTTP $httpCode: ${rawBody.replace('\n', ' ').trim().take(240).ifEmpty { "Gemini request failed" }}"
            }
            return GeminiApiHttpException(
                httpCode = parsedCode,
                apiStatus = parsedStatus,
                message = message,
            )
        }

        private fun unescapeJsonString(raw: String): String {
            if (!raw.contains('\\')) return raw
            val sb = StringBuilder(raw.length)
            var i = 0
            while (i < raw.length) {
                val ch = raw[i]
                if (ch == '\\' && i + 1 < raw.length) {
                    val next = raw[i + 1]
                    when (next) {
                        '"' -> { sb.append('"'); i += 2 }
                        '\\' -> { sb.append('\\'); i += 2 }
                        '/' -> { sb.append('/'); i += 2 }
                        'b' -> { sb.append('\b'); i += 2 }
                        'n' -> { sb.append('\n'); i += 2 }
                        'r' -> { sb.append('\r'); i += 2 }
                        't' -> { sb.append('\t'); i += 2 }
                        'u' -> {
                            if (i + 5 < raw.length) {
                                val hex = raw.substring(i + 2, i + 6).toIntOrNull(16)
                                if (hex != null) {
                                    sb.append(hex.toChar())
                                    i += 6
                                    continue
                                }
                            }
                            sb.append(next)
                            i += 2
                        }
                        else -> { sb.append(next); i += 2 }
                    }
                } else {
                    sb.append(ch)
                    i++
                }
            }
            return sb.toString()
        }

        internal fun isGeoLocationBlockedError(e: Throwable): Boolean {
            val sequence = generateSequence(e) { it.cause }.toList()
            val msg = sequence.mapNotNull { it.message }
                .joinToString(" | ")
                .lowercase()
            val hasGeoKeywords = msg.contains("location is not supported") ||
                msg.contains("not supported for the api use") ||
                msg.contains("user location") ||
                msg.contains("unsupported region") ||
                msg.contains("country is not supported") ||
                msg.contains("region is not supported")
            if (hasGeoKeywords) return true
            val hasHttpPrecondition = sequence.any {
                it is GeminiApiHttpException &&
                    it.httpCode in setOf(400, 403) &&
                    it.apiStatus.equals("FAILED_PRECONDITION", ignoreCase = true)
            }
            return hasHttpPrecondition && (
                msg.contains("location") ||
                    msg.contains("country") ||
                    msg.contains("region")
                )
        }

        internal fun isModelNotFoundError(e: Throwable): Boolean {
            if (isGeoLocationBlockedError(e)) return false
            val sequence = generateSequence(e) { it.cause }.toList()
            if (sequence.any { it is GeminiApiHttpException && (it.httpCode == 404 || it.apiStatus.equals("NOT_FOUND", ignoreCase = true)) }) {
                return true
            }
            val msg = sequence.mapNotNull { it.message }
                .joinToString(" | ")
                .lowercase()
            return msg.contains("http 404") ||
                msg.contains(" 404 ") ||
                msg.startsWith("404 ") ||
                msg.contains("not_found") ||
                msg.contains("is not found") ||
                (msg.contains("models/") && msg.contains("not found")) ||
                (msg.contains("details") && msg.contains("googleclouderror"))
        }

        internal fun isModelOverloadedOrUnavailableError(e: Throwable): Boolean {
            if (isGeoLocationBlockedError(e) || isModelNotFoundError(e)) return false
            val sequence = generateSequence(e) { it.cause }.toList()
            val msg = sequence.mapNotNull { it.message }
                .joinToString(" | ")
                .lowercase()
            val isHardQuotaOrAuth = msg.contains("quota") ||
                msg.contains("daily") ||
                msg.contains("limit: 0") ||
                msg.contains("billing") ||
                msg.contains("api key") ||
                msg.contains("api_key") ||
                msg.contains("permission") ||
                msg.contains("unauthorized") ||
                msg.contains("unauthenticated") ||
                msg.contains("401") ||
                msg.contains("403") ||
                msg.contains("leaked") ||
                msg.contains("suspended")
            if (isHardQuotaOrAuth) return false
            if (sequence.any {
                    it is GeminiApiHttpException && (
                        it.httpCode in setOf(500, 502, 503, 504) ||
                            it.apiStatus.equals("UNAVAILABLE", ignoreCase = true) ||
                            it.apiStatus.equals("INTERNAL", ignoreCase = true)
                        )
                }
            ) {
                return true
            }
            return msg.contains("503") ||
                msg.contains("502") ||
                msg.contains("504") ||
                msg.contains("unavailable") ||
                msg.contains("high demand") ||
                msg.contains("spikes in demand") ||
                msg.contains("overloaded") ||
                msg.contains("try again later")
        }

        internal fun isTransientRateLimitError(e: Throwable): Boolean {
            if (isGeoLocationBlockedError(e) || isModelNotFoundError(e) || isModelOverloadedOrUnavailableError(e)) return false
            val msg = generateSequence(e) { it.cause }
                .mapNotNull { it.message }
                .joinToString(" | ")
                .lowercase()
            val isHardQuotaOrAuth = msg.contains("quota") ||
                msg.contains("daily") ||
                msg.contains("limit: 0") ||
                msg.contains("billing") ||
                msg.contains("api key") ||
                msg.contains("api_key") ||
                msg.contains("permission") ||
                msg.contains("unauthorized") ||
                msg.contains("unauthenticated") ||
                msg.contains("401") ||
                msg.contains("403") ||
                msg.contains("leaked") ||
                msg.contains("suspended")
            if (isHardQuotaOrAuth) return false
            return msg.contains("429") ||
                msg.contains("rate limit") ||
                msg.contains("rate_limit") ||
                msg.contains("too many requests") ||
                msg.contains("resource_exhausted") ||
                msg.contains("resource exhausted") ||
                msg.contains("retry in")
        }

        internal fun isGeminiKeyLimitOrAuthError(e: Throwable): Boolean {
            if (isGeoLocationBlockedError(e) || isModelNotFoundError(e)) return false
            val msg = generateSequence(e) { it.cause }
                .mapNotNull { it.message }
                .joinToString(" | ")
                .lowercase()
            return msg.contains("api key") ||
                msg.contains("api_key") ||
                msg.contains("permission") ||
                msg.contains("unauthorized") ||
                msg.contains("unauthenticated") ||
                msg.contains("401") ||
                msg.contains("403") ||
                msg.contains("429") ||
                msg.contains("quota") ||
                msg.contains("rate limit") ||
                msg.contains("rate_limit") ||
                msg.contains("resource_exhausted") ||
                msg.contains("resource exhausted") ||
                msg.contains("exceeded") ||
                msg.contains("leaked") ||
                msg.contains("suspended")
        }
    }
}
