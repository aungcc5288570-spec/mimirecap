package com.example.data

import android.util.Log
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

data class EdgeSynthesisResult(
    val mp3Bytes: ByteArray,
    val usedGoogleFallback: Boolean,
)

data class EdgeSynthesizedFileResult(
    val mp3File: File,
    val usedGoogleFallback: Boolean,
)

/**
 * Zero-API-Key Free Neural TTS client using:
 * 1) Microsoft Edge Read Aloud Neural WebSocket (`my-MM-ThihaNeural`, `my-MM-NilarNeural`, `en-US-*`, `th-TH-*`, `ja-JP-*`, `ko-KR-*`, `zh-CN-*`)
 *    emitting high-quality `audio-24khz-48kbitrate-mono-mp3`.
 * 2) Automatic Google Translate Free TTS MP3 fallback when Edge WebSocket is unreachable or blocked.
 */
class EdgeFreeTtsClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build(),
) {

    fun synthesizeToMp3BytesBlocking(
        text: String,
        voiceName: String = "my-MM-ThihaNeural",
        speechRate: Float = 1.0f,
        pitch: Float = 1.0f,
        strictEdgeOnly: Boolean = false,
        allowNonBurmeseLocale: Boolean = false,
    ): ByteArray {
        return synthesizeWithSourceBlocking(
            text = text,
            voiceName = voiceName,
            speechRate = speechRate,
            pitch = pitch,
            strictEdgeOnly = strictEdgeOnly,
            allowNonBurmeseLocale = allowNonBurmeseLocale,
        ).mp3Bytes
    }

    fun synthesizeWithSourceBlocking(
        text: String,
        voiceName: String = "my-MM-ThihaNeural",
        speechRate: Float = 1.0f,
        pitch: Float = 1.0f,
        strictEdgeOnly: Boolean = false,
        allowNonBurmeseLocale: Boolean = false,
    ): EdgeSynthesisResult {
        val cleaned = text.trim()
        require(cleaned.isNotEmpty()) { "Text must not be empty" }

        val targetIsBurmese = !allowNonBurmeseLocale || voiceName.trim().startsWith("my-MM", ignoreCase = true)
        val spokenText = if (targetIsBurmese) {
            normalizeSpeechTextForNaturalPronunciation(cleaned).ifBlank { cleaned }
        } else {
            cleaned
        }
        val resolvedVoice = if (strictEdgeOnly && !allowNonBurmeseLocale) {
            normalizeStrictEdgeVoiceId(voiceName)
        } else {
            resolveEdgeVoiceForText(
                requestedVoice = voiceName,
                text = spokenText,
                allowNonBurmeseLocale = allowNonBurmeseLocale,
            )
        }
        val presetTimbre = resolveTimbreForVoice(resolvedVoice)
        val basePitch = computeEdgeSsmlPitch(resolvedVoice, pitch)
        val effectiveRate = (speechRate * presetTimbre.rateMultiplier).coerceIn(0.70f, 1.50f)
        val chunks = splitTextForFreeTts(spokenText, maxChars = 360)
        require(chunks.isNotEmpty()) { "Text chunks must not be empty" }
        val combinedMp3 = ByteArrayOutputStream()
        var anyGoogleFallback = false
        var lastError: Throwable? = null

        for ((chunkIndex, chunk) in chunks.withIndex()) {
            var edgeAudio: ByteArray? = null
            var retryWithUpdatedSkew = false
            for (attempt in 1..3) {
                if (attempt > 1) {
                    cancellableSleepMs(200L * attempt)
                }
                val skewBefore = clockSkewSeconds
                val (useV1Token, secVersion, ua) = when {
                    attempt == 1 -> Triple(true, SEC_MS_GEC_VERSION_V1_143, EDGE_USER_AGENT)
                    retryWithUpdatedSkew -> Triple(true, SEC_MS_GEC_VERSION_V1_143, EDGE_USER_AGENT)
                    attempt == 2 -> Triple(false, SEC_MS_GEC_VERSION, EDGE_USER_AGENT)
                    else -> Triple(true, SEC_MS_GEC_VERSION_V1, EDGE_USER_AGENT_V1)
                }
                retryWithUpdatedSkew = false
                edgeAudio = runCatching {
                    synthesizeChunkViaEdgeWebSocket(
                        text = chunk,
                        voiceName = resolvedVoice,
                        speechRate = effectiveRate,
                        pitch = basePitch,
                        useV1Token = useV1Token,
                        secMsGecVersion = secVersion,
                        userAgent = ua,
                    )
                }.onFailure { err ->
                    lastError = err
                    if (clockSkewSeconds == skewBefore && (err.message?.contains("403") == true)) {
                        syncClockSkewFromBingHeadIfStale()
                    }
                    if (clockSkewSeconds != skewBefore) {
                        retryWithUpdatedSkew = true
                    }
                    safeLogW("Edge WSS attempt $attempt ($secVersion) failed for $resolvedVoice (chunk ${chunkIndex + 1}/${chunks.size}): ${err.message}")
                }.getOrNull()
                if (edgeAudio != null && edgeAudio.isNotEmpty()) break
            }

            if (edgeAudio != null && edgeAudio.isNotEmpty()) {
                val cleanEdge = if (combinedMp3.size() > 0) stripLeadingId3v2Header(edgeAudio) else edgeAudio
                combinedMp3.write(cleanEdge)
                continue
            }

            if (strictEdgeOnly) {
                throw IllegalStateException(
                    "Microsoft Edge TTS ($resolvedVoice) failed on chunk ${chunkIndex + 1}/${chunks.size}: ${lastError?.message ?: "Connection failed"}",
                    lastError,
                )
            }

            var googleAudio: ByteArray? = null
            for (attempt in 1..2) {
                if (attempt > 1) {
                    cancellableSleepMs(200L)
                }
                googleAudio = runCatching {
                    synthesizeChunkViaGoogleFreeTts(
                        text = chunk,
                        voiceName = resolvedVoice,
                    )
                }.onFailure { err ->
                    lastError = err
                    safeLogW("Google fallback TTS attempt $attempt failed (chunk ${chunkIndex + 1}/${chunks.size}): ${err.message}")
                }.getOrNull()
                if (googleAudio != null && googleAudio.isNotEmpty()) break
            }

            if (googleAudio != null && googleAudio.isNotEmpty()) {
                anyGoogleFallback = true
                val cleanGoogle = if (combinedMp3.size() > 0) stripLeadingId3v2Header(googleAudio) else googleAudio
                combinedMp3.write(cleanGoogle)
            } else {
                throw IllegalStateException(
                    "TTS dropped chunk ${chunkIndex + 1}/${chunks.size}: ${lastError?.message ?: "No audio returned"}",
                    lastError,
                )
            }
        }

        val finalBytes = combinedMp3.toByteArray()
        if (finalBytes.isEmpty()) {
            throw IllegalStateException(
                lastError?.message ?: "Free Neural TTS could not synthesize audio",
                lastError,
            )
        }
        return EdgeSynthesisResult(
            mp3Bytes = finalBytes,
            usedGoogleFallback = anyGoogleFallback,
        )
    }

    fun synthesizeToMp3FileBlocking(
        text: String,
        outMp3File: File,
        voiceName: String = "my-MM-ThihaNeural",
        speechRate: Float = 1.0f,
        pitch: Float = 1.0f,
        cacheDir: File? = null,
        strictEdgeOnly: Boolean = false,
        allowNonBurmeseLocale: Boolean = false,
    ): File {
        return synthesizeFileWithSourceBlocking(
            text = text,
            outMp3File = outMp3File,
            voiceName = voiceName,
            speechRate = speechRate,
            pitch = pitch,
            cacheDir = cacheDir,
            strictEdgeOnly = strictEdgeOnly,
            allowNonBurmeseLocale = allowNonBurmeseLocale,
        ).mp3File
    }

    fun synthesizeFileWithSourceBlocking(
        text: String,
        outMp3File: File,
        voiceName: String = "my-MM-ThihaNeural",
        speechRate: Float = 1.0f,
        pitch: Float = 1.0f,
        cacheDir: File? = null,
        strictEdgeOnly: Boolean = false,
        allowNonBurmeseLocale: Boolean = false,
    ): EdgeSynthesizedFileResult {
        val cleaned = text.trim()
        require(cleaned.isNotEmpty()) { "Text must not be empty" }

        val targetIsBurmese = !allowNonBurmeseLocale || voiceName.trim().startsWith("my-MM", ignoreCase = true)
        val spokenText = if (targetIsBurmese) {
            normalizeSpeechTextForNaturalPronunciation(cleaned).ifBlank { cleaned }
        } else {
            cleaned
        }
        val resolvedVoice = if (strictEdgeOnly && !allowNonBurmeseLocale) {
            normalizeStrictEdgeVoiceId(voiceName)
        } else {
            resolveEdgeVoiceForText(
                requestedVoice = voiceName,
                text = spokenText,
                allowNonBurmeseLocale = allowNonBurmeseLocale,
            )
        }
        val timbre = resolveTimbreForVoice(resolvedVoice)
        val effectiveCachePitch = computeEdgeSsmlPitch(resolvedVoice, pitch)
        val effectiveCacheRate = (speechRate * timbre.rateMultiplier).coerceIn(0.60f, 1.60f)
        val cacheKey = computeEdgeCacheKey(
            voiceId = resolvedVoice,
            speechRate = effectiveCacheRate,
            pitch = effectiveCachePitch,
            text = spokenText,
        )
        val cachedEdgeWs = cacheDir?.let { File(it, "edgews_v8_$cacheKey.mp3") }
        if (cachedEdgeWs != null && cachedEdgeWs.exists() && cachedEdgeWs.length() > 128L) {
            outMp3File.parentFile?.mkdirs()
            cachedEdgeWs.copyTo(outMp3File, overwrite = true)
            return EdgeSynthesizedFileResult(mp3File = outMp3File, usedGoogleFallback = false)
        }
        val cachedGoogleFallback = if (strictEdgeOnly) {
            null
        } else {
            cacheDir?.let { File(it, "edgegf_v8_$cacheKey.mp3") }
        }
        if (cachedGoogleFallback != null && cachedGoogleFallback.exists() && cachedGoogleFallback.length() > 128L) {
            outMp3File.parentFile?.mkdirs()
            cachedGoogleFallback.copyTo(outMp3File, overwrite = true)
            return EdgeSynthesizedFileResult(mp3File = outMp3File, usedGoogleFallback = true)
        }

        val result = synthesizeWithSourceBlocking(
            text = spokenText,
            voiceName = resolvedVoice,
            speechRate = speechRate,
            pitch = pitch,
            strictEdgeOnly = strictEdgeOnly,
            allowNonBurmeseLocale = allowNonBurmeseLocale,
        )
        outMp3File.parentFile?.mkdirs()
        outMp3File.writeBytes(result.mp3Bytes)

        val targetCache = if (result.usedGoogleFallback) cachedGoogleFallback else cachedEdgeWs
        if (targetCache != null) {
            runCatching {
                cacheDir?.mkdirs()
                outMp3File.copyTo(targetCache, overwrite = true)
            }
        }
        return EdgeSynthesizedFileResult(
            mp3File = outMp3File,
            usedGoogleFallback = result.usedGoogleFallback,
        )
    }

    private fun synthesizeChunkViaEdgeWebSocket(
        text: String,
        voiceName: String,
        speechRate: Float,
        pitch: Float,
        useV1Token: Boolean = true,
        secMsGecVersion: String = SEC_MS_GEC_VERSION_V1_143,
        userAgent: String = EDGE_USER_AGENT,
    ): ByteArray {
        val connectionId = UUID.randomUUID().toString().replace("-", "")
        val requestId = UUID.randomUUID().toString().replace("-", "")
        val correctedEpochSec = (System.currentTimeMillis() / 1000L) + clockSkewSeconds
        val secMsGec = if (useV1Token) {
            generateSecMsGecV1(correctedEpochSec)
        } else {
            generateSecMsGec(correctedEpochSec)
        }
        val wssUrl = "$EDGE_WSS_URL?TrustedClientToken=$TRUSTED_CLIENT_TOKEN" +
            "&Sec-MS-GEC=$secMsGec" +
            "&Sec-MS-GEC-Version=$secMsGecVersion" +
            "&ConnectionId=$connectionId"

        val muid = UUID.randomUUID().toString().replace("-", "").uppercase(Locale.US)
        val request = Request.Builder()
            .url(wssUrl)
            .header("Pragma", "no-cache")
            .header("Cache-Control", "no-cache")
            .header("Origin", EDGE_ORIGIN)
            .header("Cookie", "muid=$muid")
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("User-Agent", userAgent)
            .build()

        val audioStream = ByteArrayOutputStream()
        val latch = CountDownLatch(1)
        val failureRef = java.util.concurrent.atomic.AtomicReference<Throwable?>(null)

        val socket = httpClient.newWebSocket(
            request,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    adjustClockSkewFromHttpDate(response.header("Date"))
                    val timestamp = formatEdgeTimestamp()
                    val configMsg = buildEdgeSpeechConfigMessage(timestamp)
                    val ssmlBody = buildEdgeSsml(
                        text = text,
                        voiceName = voiceName,
                        speechRate = speechRate,
                        pitch = pitch,
                    )
                    val ssmlMsg = buildEdgeSsmlMessage(
                        requestId = requestId,
                        timestamp = timestamp,
                        ssml = ssmlBody,
                    )
                    webSocket.send(configMsg)
                    webSocket.send(ssmlMsg)
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    if (text.contains("Path:turn.end")) {
                        runCatching { webSocket.close(1000, "done") }
                        latch.countDown()
                    }
                }

                override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                    val audioSlice = extractBinaryAudioFromEdgeFrame(bytes.toByteArray())
                    if (audioSlice.isNotEmpty()) {
                        synchronized(audioStream) {
                            audioStream.write(audioSlice)
                        }
                    }
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    runCatching { webSocket.close(1000, null) }
                    latch.countDown()
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    latch.countDown()
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    try {
                        adjustClockSkewFromHttpDate(response?.header("Date"))
                        val httpDetail = response?.let { "HTTP ${it.code} ${it.message}".trim() }
                        val causeDetail = t.message?.takeIf { it.isNotBlank() }
                        val detail = listOfNotNull(httpDetail, causeDetail)
                            .distinct()
                            .joinToString(" — ")
                            .ifBlank { t.javaClass.simpleName }
                        failureRef.compareAndSet(null, IllegalStateException("Edge TTS WebSocket failed ($detail)", t))
                    } finally {
                        runCatching { response?.close() }
                        latch.countDown()
                    }
                }
            },
        )

        val completed = latch.await(35, TimeUnit.SECONDS)
        if (!completed) {
            runCatching { socket.cancel() }
            throw IllegalStateException("Edge TTS timed out waiting for audio")
        }
        val out = synchronized(audioStream) { audioStream.toByteArray() }
        if (out.isEmpty()) {
            throw (failureRef.get() ?: IllegalStateException("Edge TTS returned empty MP3 stream"))
        }
        return out
    }

    private fun syncClockSkewFromBingHeadIfStale() {
        val nowMs = System.currentTimeMillis()
        val prevMs = lastSkewSyncAttemptMs.get()
        if (nowMs - prevMs < 10_000L) return
        if (!lastSkewSyncAttemptMs.compareAndSet(prevMs, nowMs)) return
        for (url in listOf("https://speech.platform.bing.com/", "https://www.bing.com/")) {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", EDGE_USER_AGENT)
                .head()
                .build()
            val synced = runCatching {
                httpClient.newCall(req).execute().use { resp ->
                    val dateHdr = resp.header("Date")
                    if (!dateHdr.isNullOrBlank()) {
                        adjustClockSkewFromHttpDate(dateHdr)
                        true
                    } else {
                        false
                    }
                }
            }.getOrDefault(false)
            if (synced) break
        }
    }

    private fun synthesizeChunkViaGoogleFreeTts(
        text: String,
        voiceName: String,
    ): ByteArray {
        val langCode = mapVoiceToGoogleLang(voiceName, text)
        val maxChunkChars = if (langCode == "my" || containsMyanmarScript(text)) 90 else 160
        val smallChunks = splitTextForFreeTts(text, maxChars = maxChunkChars)
        val combined = ByteArrayOutputStream()
        var lastError: Throwable? = null

        for ((idx, sub) in smallChunks.withIndex()) {
            val encodedQ = URLEncoder.encode(sub, "UTF-8")
            val candidateUrls = listOf(
                "https://translate.google.com/translate_tts?ie=UTF-8&client=tw-ob&tl=$langCode&total=${smallChunks.size}&idx=$idx&textlen=${sub.length}&ttsspeed=0.95&q=$encodedQ",
                "https://translate.googleapis.com/translate_tts?ie=UTF-8&client=gtx&tl=$langCode&total=${smallChunks.size}&idx=$idx&textlen=${sub.length}&ttsspeed=0.95&q=$encodedQ",
            )
            var wrote = false
            retryLoop@ for (round in 1..2) {
                if (round > 1) {
                    cancellableSleepMs(180L)
                }
                for (url in candidateUrls) {
                    val req = Request.Builder()
                        .url(url)
                        .header("User-Agent", GOOGLE_TTS_USER_AGENT)
                        .header("Referer", "https://translate.google.com/")
                        .get()
                        .build()

                    val bytes = runCatching {
                        httpClient.newCall(req).execute().use { resp ->
                            val payload = resp.body?.bytes() ?: ByteArray(0)
                            if (!resp.isSuccessful || payload.isEmpty()) {
                                error("Free TTS fallback failed (${resp.code})")
                            }
                            payload
                        }
                    }.onFailure { err ->
                        lastError = err
                    }.getOrNull()

                    if (bytes != null && bytes.isNotEmpty()) {
                        val cleanSub = if (combined.size() > 0) stripLeadingId3v2Header(bytes) else bytes
                        combined.write(cleanSub)
                        wrote = true
                        break@retryLoop
                    }
                }
            }
            if (!wrote) {
                throw IllegalStateException(
                    "Free Google TTS dropped sub-chunk ${idx + 1}/${smallChunks.size}: ${lastError?.message ?: "Empty response"}",
                    lastError,
                )
            }
        }

        val out = combined.toByteArray()
        if (out.isEmpty()) {
            throw (lastError ?: IllegalStateException("Free Google TTS returned empty audio"))
        }
        return out
    }

    companion object {
        private const val TAG = "EdgeFreeTtsClient"
        const val TRUSTED_CLIENT_TOKEN = "6A5AA1D4EAFF4E9FB37E23D68491D6F4"
        const val SEC_MS_GEC_VERSION = "2-143.0.3650.75"
        const val SEC_MS_GEC_VERSION_V1_143 = "1-143.0.3650.75"
        const val SEC_MS_GEC_VERSION_V1 = "1-130.0.2849.68"
        const val EDGE_WSS_URL = "wss://speech.platform.bing.com/consumer/speech/synthesize/readaloud/edge/v1"
        const val EDGE_OUTPUT_FORMAT = "audio-24khz-48kbitrate-mono-mp3"
        private const val EDGE_ORIGIN = "chrome-extension://jdiccldimpdaibmpdkjnbmckianbfold"
        private const val EDGE_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Safari/537.36 Edg/143.0.0.0"
        private const val EDGE_USER_AGENT_V1 =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0.0.0 Safari/537.36 Edg/130.0.0.0"
        private const val GOOGLE_TTS_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Mobile Safari/537.36"

        private const val WIN_EPOCH_OFFSET_SECONDS = 11_644_473_600L
        private const val U32_MASK = 0xFFFFFFFFL

        private val SHA256_INITIAL = longArrayOf(
            0x6A09E667L, 0xBB67AE85L, 0x3C6EF372L, 0xA54FF53AL,
            0x510E527FL, 0x9B05688CL, 0x1F83D9ABL, 0x5BE0CD19L,
        )
        private val SHA256_STATE = longArrayOf(
            0xFD9FBEA2L, 0x91243CE7L, 0xBE499094L, 0xCD2E1E0AL,
            0x6C006F49L, 0x04BD35ABL, 0xFEB0A7E4L, 0x03EFFBD2L,
        )
        private val SHA256_SCHEDULE = longArrayOf(
            0xEB24BF9EL, 0x1558691FL, 0xA0C09EE2L, 0x0CFA32BAL,
            0xA622EE8CL, 0xD1DD9491L, 0xC0DD25A0L, 0xF9E70AB6L,
            0xF0C31573L, 0x7058CE4EL, 0x7188E606L, 0x00E5AB33L,
            0xD258B060L, 0x72766564L,
        )
        private val SHA256_ROUND_CONSTANTS = longArrayOf(
            0x428A2F98L, 0x71374491L, 0xB5C0FBCFL, 0xE9B5DBA5L, 0x3956C25BL, 0x59F111F1L, 0x923F82A4L, 0xAB1C5ED5L,
            0xD807AA98L, 0x12835B01L, 0x243185BEL, 0x550C7DC3L, 0x72BE5D74L, 0x80DEB1FEL, 0x9BDC06A7L, 0xC19BF174L,
            0xE49B69C1L, 0xEFBE4786L, 0x0FC19DC6L, 0x240CA1CCL, 0x2DE92C6FL, 0x4A7484AAL, 0x5CB0A9DCL, 0x76F988DAL,
            0x983E5152L, 0xA831C66DL, 0xB00327C8L, 0xBF597FC7L, 0xC6E00BF3L, 0xD5A79147L, 0x06CA6351L, 0x14292967L,
            0x27B70A85L, 0x2E1B2138L, 0x4D2C6DFCL, 0x53380D13L, 0x650A7354L, 0x766A0ABBL, 0x81C2C92EL, 0x92722C85L,
            0xA2BFE8A1L, 0xA81A664BL, 0xC24B8B70L, 0xC76C51A3L, 0xD192E819L, 0xD6990624L, 0xF40E3585L, 0x106AA070L,
            0x19A4C116L, 0x1E376C08L, 0x2748774CL, 0x34B0BCB5L, 0x391C0CB3L, 0x4ED8AA4AL, 0x5B9CCA4FL, 0x682E6FF3L,
            0x748F82EEL, 0x78A5636FL, 0x84C87814L, 0x8CC70208L, 0x90BEFFFAL, 0xA4506CEBL, 0xBEF9A3F7L, 0xC67178F2L,
        )
        private const val SHA256_ADJUSTMENT = 0xC9DC06A7L
        private val SHA256_BLOCK_CONSTANTS = LongArray(64) { idx ->
            if (idx == 14) SHA256_ADJUSTMENT else SHA256_ROUND_CONSTANTS[idx]
        }
        private const val SHA256_SIGMA0_ADJUSTMENT = 0x059C0B80L
        private const val SHA256_SIGMA1_ADJUSTMENT = 0x000B92C0L
        private val CS64_COEFFICIENTS = arrayOf(
            0xE82E91B1L to 0xB32700D0L,
            0x44DE24C6L to 0x88DFF51DL,
            0x3BEB65BCL to 0x29514038L,
            0xC89C5933L to 0xB328CBDFL,
            0x8D1EC211L to 0xD405B4D5L,
            0x314EF5D5L to 0x26E55F3CL,
            0xE92491B1L to 0x607801C6L,
            0xF0A5B9D5L to 0x82B2C1FBL,
            0x06064CF3L to 0xFA51A3DAL,
            0xDA79FA60L to 0x207CC464L,
            0xBED20560L to 0x3C3C74F3L,
            0x89F9C9F8L to 0xD2D14B61L,
            0x35FA38C6L to 0xBB04A2C1L,
            0xCB49E3C6L to 0xC5626167L,
        )
        private const val CS64_FACTOR = 0x82893933L
        private const val CS64_ADJUSTMENT0 = 0xF2F90B1AL
        private const val CS64_ADJUSTMENT1 = 0x0B1A0000L

        @Volatile
        private var clockSkewSeconds: Long = 0L

        private val lastSkewSyncAttemptMs = java.util.concurrent.atomic.AtomicLong(0L)

        private fun adjustClockSkewFromHttpDate(dateHeader: String?) {
            if (dateHeader.isNullOrBlank()) return
            runCatching {
                val rfc1123 = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US)
                val serverMs = rfc1123.parse(dateHeader.trim())?.time ?: return
                clockSkewSeconds = (serverMs - System.currentTimeMillis()) / 1000L
            }
        }

        private fun stripLeadingId3v2Header(bytes: ByteArray): ByteArray {
            if (bytes.size > 10 &&
                bytes[0] == 'I'.code.toByte() &&
                bytes[1] == 'D'.code.toByte() &&
                bytes[2] == '3'.code.toByte()
            ) {
                val tagSize = ((bytes[6].toInt() and 0x7F) shl 21) or
                    ((bytes[7].toInt() and 0x7F) shl 14) or
                    ((bytes[8].toInt() and 0x7F) shl 7) or
                    (bytes[9].toInt() and 0x7F)
                val offset = (10 + tagSize).coerceAtMost(bytes.size)
                return bytes.copyOfRange(offset, bytes.size)
            }
            return bytes
        }

        private fun safeLogW(msg: String) {
            try {
                Log.w(TAG, msg)
            } catch (_: Throwable) {
                // Ignored in pure JVM unit tests
            }
        }

        fun formatEdgeTimestamp(date: Date = Date()): String {
            val fmt = SimpleDateFormat("EEE MMM dd yyyy HH:mm:ss 'GMT+0000 (Coordinated Universal Time)'", Locale.US)
            fmt.timeZone = TimeZone.getTimeZone("UTC")
            return fmt.format(date)
        }

        private fun rol16(value: Long): Long {
            val v = value and U32_MASK
            return ((v shl 16) or (v ushr 16)) and U32_MASK
        }

        private fun smallSigma0(value: Long): Long {
            val v = value and U32_MASK
            return ((v ushr 7) xor (v shl 25) xor (v ushr 18) xor (v shl 14) xor (v ushr 3)) and U32_MASK
        }

        private fun smallSigma1(value: Long): Long {
            val v = value and U32_MASK
            return ((v ushr 17) xor (v shl 15) xor (v ushr 19) xor (v shl 13) xor (v ushr 10)) and U32_MASK
        }

        private fun wordsLe4Even(data: ByteArray): LongArray {
            val padLen = (4 - (data.size % 4)) % 4
            val padded = if (padLen == 0) data else data + ByteArray(padLen)
            if (padded.isEmpty()) return LongArray(0)
            val wordCount = padded.size / 4
            val evenCount = if (wordCount % 2 == 1) wordCount + 1 else wordCount
            val out = LongArray(evenCount)
            for (i in 0 until wordCount) {
                val base = i * 4
                val b0 = padded[base].toLong() and 0xFFL
                val b1 = padded[base + 1].toLong() and 0xFFL
                val b2 = padded[base + 2].toLong() and 0xFFL
                val b3 = padded[base + 3].toLong() and 0xFFL
                out[i] = b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
            }
            return out
        }

        private fun expandSha256Schedule(words: LongArray, firstWord: Int = 16) {
            for (index in firstWord until 64) {
                val x = words[index - 2] and U32_MASK
                val y = words[index - 15] and U32_MASK
                val s1 = ((x ushr 17) xor (x shl 15) xor (x ushr 19) xor (x shl 13) xor (x ushr 10)) and U32_MASK
                val s0 = ((y ushr 7) xor (y shl 25) xor (y ushr 18) xor (y shl 14) xor (y ushr 3)) and U32_MASK
                words[index] = (s1 + words[index - 7] + s0 + words[index - 16]) and U32_MASK
            }
        }

        private fun sha256Rounds(state: LongArray, words: LongArray, firstRound: Int = 0): LongArray {
            var a = state[0] and U32_MASK
            var b = state[1] and U32_MASK
            var c = state[2] and U32_MASK
            var d = state[3] and U32_MASK
            var e = state[4] and U32_MASK
            var f = state[5] and U32_MASK
            var g = state[6] and U32_MASK
            var h = state[7] and U32_MASK
            val constants = if (firstRound == 14) SHA256_BLOCK_CONSTANTS else SHA256_ROUND_CONSTANTS

            fun rotr3SumE(v: Long): Long {
                val u = v and U32_MASK
                val dup = (u shl 32) or u
                return ((dup ushr 6) xor (dup ushr 11) xor (dup ushr 25)) and U32_MASK
            }

            fun rotr3SumA(v: Long): Long {
                val u = v and U32_MASK
                val dup = (u shl 32) or u
                return ((dup ushr 2) xor (dup ushr 13) xor (dup ushr 22)) and U32_MASK
            }

            val aligned = minOf(64, ((firstRound + 7) / 8) * 8)
            for (index in firstRound until aligned) {
                val t1 = h + rotr3SumE(e) + (g xor (e and (f xor g))) + constants[index] + words[index]
                val t2 = rotr3SumA(a) + ((a and b) or (c and (a or b)))
                val nextA = (t1 + t2) and U32_MASK
                val nextE = (d + t1) and U32_MASK
                h = g
                g = f
                f = e
                e = nextE
                d = c
                c = b
                b = a
                a = nextA
            }

            var index = aligned
            while (index < 64) {
                var t1 = h + rotr3SumE(e) + (g xor (e and (f xor g))) + constants[index] + words[index]
                d = (d + t1) and U32_MASK
                h = (t1 + rotr3SumA(a) + ((a and b) or (c and (a or b)))) and U32_MASK

                t1 = g + rotr3SumE(d) + (f xor (d and (e xor f))) + constants[index + 1] + words[index + 1]
                c = (c + t1) and U32_MASK
                g = (t1 + rotr3SumA(h) + ((h and a) or (b and (h or a)))) and U32_MASK

                t1 = f + rotr3SumE(c) + (e xor (c and (d xor e))) + constants[index + 2] + words[index + 2]
                b = (b + t1) and U32_MASK
                f = (t1 + rotr3SumA(g) + ((g and h) or (a and (g or h)))) and U32_MASK

                t1 = e + rotr3SumE(b) + (d xor (b and (c xor d))) + constants[index + 3] + words[index + 3]
                a = (a + t1) and U32_MASK
                e = (t1 + rotr3SumA(f) + ((f and g) or (h and (f or g)))) and U32_MASK

                t1 = d + rotr3SumE(a) + (c xor (a and (b xor c))) + constants[index + 4] + words[index + 4]
                h = (h + t1) and U32_MASK
                d = (t1 + rotr3SumA(e) + ((e and f) or (g and (e or f)))) and U32_MASK

                t1 = c + rotr3SumE(h) + (b xor (h and (a xor b))) + constants[index + 5] + words[index + 5]
                g = (g + t1) and U32_MASK
                c = (t1 + rotr3SumA(d) + ((d and e) or (f and (d or e)))) and U32_MASK

                t1 = b + rotr3SumE(g) + (a xor (g and (h xor a))) + constants[index + 6] + words[index + 6]
                f = (f + t1) and U32_MASK
                b = (t1 + rotr3SumA(c) + ((c and d) or (e and (c or d)))) and U32_MASK

                t1 = a + rotr3SumE(f) + (h xor (f and (g xor h))) + constants[index + 7] + words[index + 7]
                e = (e + t1) and U32_MASK
                a = (t1 + rotr3SumA(b) + ((b and c) or (d and (b or c)))) and U32_MASK

                index += 8
            }
            return longArrayOf(a, b, c, d, e, f, g, h)
        }

        private fun sha256InitV2(salt7: ByteArray): LongArray {
            val words = LongArray(64)
            words[14] = ((salt7[0].toLong() and 0xFFL) shl 16) or
                ((salt7[1].toLong() and 0xFFL) shl 8) or
                (salt7[2].toLong() and 0xFFL)
            words[15] = ((salt7[3].toLong() and 0xFFL) shl 24) or
                ((salt7[4].toLong() and 0xFFL) shl 16) or
                ((salt7[5].toLong() and 0xFFL) shl 8) or
                (salt7[6].toLong() and 0xFFL)

            for (index in 16 until 30) {
                var value = SHA256_SCHEDULE[index - 16]
                if (index - 2 >= 14) {
                    value += if (index == 16) {
                        smallSigma1(words[index - 2]) xor SHA256_SIGMA1_ADJUSTMENT
                    } else {
                        smallSigma1(words[index - 2])
                    }
                }
                if (index - 7 >= 14) {
                    value += words[index - 7]
                }
                if (index - 15 >= 14) {
                    value += if (index == 29) {
                        smallSigma0(words[index - 15]) xor SHA256_SIGMA0_ADJUSTMENT
                    } else {
                        smallSigma0(words[index - 15])
                    }
                }
                words[index] = value and U32_MASK
            }
            words[30] = (
                smallSigma1(words[28]) +
                    words[23] +
                    smallSigma0(words[15]) +
                    words[14] +
                    SHA256_ADJUSTMENT -
                    SHA256_ROUND_CONSTANTS[14]
                ) and U32_MASK
            expandSha256Schedule(words, 31)
            val working = sha256Rounds(SHA256_STATE, words, 14)
            return LongArray(8) { i -> (SHA256_INITIAL[i] + working[i]) and U32_MASK }
        }

        private fun sha256DigestV2(data: ByteArray): ByteArray {
            require(data.size >= 7) { "Token payload must contain at least 7 bytes" }
            val totalLength = 57 + data.size
            val zeroPadCount = ((55 - totalLength) % 64 + 64) % 64
            val tailBytes = data.size - 7
            val bitLength = totalLength.toLong() * 8L
            val padded = ByteArray(tailBytes + 1 + zeroPadCount + 8)
            System.arraycopy(data, 7, padded, 0, tailBytes)
            padded[tailBytes] = 0x80.toByte()
            val lenPos = padded.size - 8
            for (i in 0 until 8) {
                padded[lenPos + i] = ((bitLength ushr (56 - i * 8)) and 0xFFL).toByte()
            }

            var state = sha256InitV2(data.copyOfRange(0, 7))
            val words = LongArray(64)
            var offset = 0
            while (offset < padded.size) {
                for (w in 0 until 16) {
                    val b = offset + w * 4
                    words[w] = ((padded[b].toLong() and 0xFFL) shl 24) or
                        ((padded[b + 1].toLong() and 0xFFL) shl 16) or
                        ((padded[b + 2].toLong() and 0xFFL) shl 8) or
                        (padded[b + 3].toLong() and 0xFFL)
                }
                expandSha256Schedule(words, 16)
                val working = sha256Rounds(state, words, 0)
                for (i in 0 until 8) {
                    state[i] = (state[i] + working[i]) and U32_MASK
                }
                offset += 64
            }

            val digest = ByteArray(32)
            for (i in 0 until 8) {
                val word = state[i]
                digest[i * 4] = ((word ushr 24) and 0xFFL).toByte()
                digest[i * 4 + 1] = ((word ushr 16) and 0xFFL).toByte()
                digest[i * 4 + 2] = ((word ushr 8) and 0xFFL).toByte()
                digest[i * 4 + 3] = (word and 0xFFL).toByte()
            }
            return digest
        }

        private fun cs64DigestV2(data: ByteArray, digest: ByteArray): Pair<Long, Long> {
            val keyA = (
                (digest[0].toLong() and 0xFFL) or
                    ((digest[1].toLong() and 0xFFL) shl 8) or
                    ((digest[2].toLong() and 0xFFL) shl 16) or
                    ((digest[3].toLong() and 0xFFL) shl 24)
                ) or 1L
            val keyB = (
                (digest[4].toLong() and 0xFFL) or
                    ((digest[5].toLong() and 0xFFL) shl 8) or
                    ((digest[6].toLong() and 0xFFL) shl 16) or
                    ((digest[7].toLong() and 0xFFL) shl 24)
                ) or 1L

            val factor0 = (keyA * CS64_FACTOR) and U32_MASK
            val factor1 = (keyB * CS64_FACTOR) and U32_MASK

            val dataWithNull = ByteArray(1 + data.size)
            System.arraycopy(data, 0, dataWithNull, 1, data.size)
            val dataWords = wordsLe4Even(dataWithNull)

            val totalLen = CS64_COEFFICIENTS.size + dataWords.size
            val terms = LongArray(totalLen)
            val offsets = LongArray(totalLen)
            for (i in CS64_COEFFICIENTS.indices) {
                val (coeff, off) = CS64_COEFFICIENTS[i]
                terms[i] = (coeff * (if (i % 2 == 0) factor0 else factor1)) and U32_MASK
                offsets[i] = off
            }
            val baseIdx = CS64_COEFFICIENTS.size
            for (i in dataWords.indices) {
                val w = dataWords[i]
                var term = w * (if (i % 2 == 0) keyA else keyB)
                var offset = rol16(w) * (if (i % 2 == 0) 0xEF0569FBL else 0xC31713DBL)
                if (i == 0) {
                    term += CS64_ADJUSTMENT0 * factor0
                    offset += CS64_ADJUSTMENT1
                }
                terms[baseIdx + i] = term and U32_MASK
                offsets[baseIdx + i] = offset and U32_MASK
            }

            var swapAcc = 0L
            var swapLast = 0L
            var state = 0L
            var acc = 0L
            var index = 0
            while (index < totalLen) {
                val x = terms[index]
                val y = terms[index + 1]
                var t = rol16((offsets[index] + x) and U32_MASK)
                var q = (t * 0x76F50F34L) and U32_MASK
                swapAcc += ((rol16(q) * 0xC3EFEA97L + q) and U32_MASK)

                t = rol16((offsets[index + 1] + y) and U32_MASK)
                q = (t * 0x1881CE3CL) and U32_MASK
                swapLast = (rol16(q) * 0x35BD1EC9L + q) and U32_MASK
                swapAcc = (swapAcc + swapLast) and U32_MASK

                state = (state * keyA + x) and U32_MASK
                state = (rol16(state) * 0xCF98B111L) and U32_MASK
                state = (rol16(state) * 0x87085B9FL) and U32_MASK
                state = (rol16(state) * 0x12CEB96DL) and U32_MASK
                state = (rol16(state) * 0x257E1D83L) and U32_MASK
                acc += state

                t = (state * keyB + y) and U32_MASK
                t = (rol16(t) * 0xA27416F5L) and U32_MASK
                t = (rol16(t) * 0xD38396FFL) and U32_MASK
                state = (rol16((rol16(t) * 0x7C932B89L) and U32_MASK) * 0xBFA49F69L) and U32_MASK
                acc = (acc + state) and U32_MASK
                index += 2
            }
            return (swapLast xor state) to (swapAcc xor acc)
        }

        /**
         * Computes Microsoft Edge Read-Aloud `Sec-MS-GEC` v2 (`<16 hex CS64>-<64 hex SHA256>`)
         * token from epoch seconds (Sec-MS-GEC-Version = 2-143.0.3650.75).
         */
        fun generateSecMsGec(epochSeconds: Long = System.currentTimeMillis() / 1000L): String {
            var ticks = epochSeconds + WIN_EPOCH_OFFSET_SECONDS
            ticks -= Math.floorMod(ticks, 300L)
            val fileTimeTicks = ticks * 10_000_000L
            val payloadBytes = "$fileTimeTicks$TRUSTED_CLIENT_TOKEN".toByteArray(Charsets.US_ASCII)
            val digest = sha256DigestV2(payloadBytes)
            val (cs0, cs1) = cs64DigestV2(payloadBytes, digest)
            val csBytes = byteArrayOf(
                (cs0 and 0xFFL).toByte(),
                ((cs0 ushr 8) and 0xFFL).toByte(),
                ((cs0 ushr 16) and 0xFFL).toByte(),
                ((cs0 ushr 24) and 0xFFL).toByte(),
                (cs1 and 0xFFL).toByte(),
                ((cs1 ushr 8) and 0xFFL).toByte(),
                ((cs1 ushr 16) and 0xFFL).toByte(),
                ((cs1 ushr 24) and 0xFFL).toByte(),
            )
            val cs64Hex = csBytes.joinToString("") { "%02X".format(it) }
            val shaHex = digest.joinToString("") { "%02X".format(it) }
            return "$cs64Hex-$shaHex"
        }

        /**
         * Computes classic Edge Read-Aloud `Sec-MS-GEC` v1 standard SHA-256 uppercase hex token
         * from Windows file time rounded down to 5-minute intervals + `TrustedClientToken`.
         */
        fun generateSecMsGecV1(epochSeconds: Long = System.currentTimeMillis() / 1000L): String {
            var ticks = epochSeconds + WIN_EPOCH_OFFSET_SECONDS
            ticks -= Math.floorMod(ticks, 300L)
            val fileTimeTicks = ticks * 10_000_000L
            val strToHash = "$fileTimeTicks$TRUSTED_CLIENT_TOKEN"
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(strToHash.toByteArray(Charsets.US_ASCII))
            return digest.joinToString("") { "%02X".format(it) }
        }

        fun baseVoiceId(voiceName: String): String {
            return voiceName.trim().substringBefore('#').trim()
        }

        private val FREE_CLONE_TIMBRE_REGEX = Regex(
            """#freeclone_p(\d+)_r(\d+)_w(-?\d+)_c(-?\d+)""",
            RegexOption.IGNORE_CASE,
        )

        fun resolveTimbreForVoice(voiceId: String): com.example.model.BurmeseVoiceTimbreProfile {
            val cleaned = voiceId.trim()
            if (cleaned.isEmpty()) return com.example.model.BurmeseVoiceTimbreProfile.NEUTRAL
            com.example.model.NeuralVoicePresets.all.firstOrNull {
                it.voiceIdOrName.equals(cleaned, ignoreCase = true)
            }?.let { return it.timbre }

            val match = FREE_CLONE_TIMBRE_REGEX.find(cleaned)
            if (match != null) {
                val pitch = ((match.groupValues[1].toIntOrNull() ?: 92) / 100f).coerceIn(0.80f, 1.18f)
                val rate = ((match.groupValues[2].toIntOrNull() ?: 98) / 100f).coerceIn(0.82f, 1.25f)
                val warmth = ((match.groupValues[3].toIntOrNull() ?: 20) / 10f).coerceIn(-2.0f, 6.0f)
                val clarity = ((match.groupValues[4].toIntOrNull() ?: 12) / 10f).coerceIn(-2.0f, 6.0f)
                val isFemale = isLikelyFemaleVoiceName(cleaned)
                val googlePitch = if (isFemale) {
                    pitch.coerceIn(0.92f, 1.12f)
                } else {
                    (pitch * 0.75f).coerceIn(0.64f, 0.76f)
                }
                return com.example.model.BurmeseVoiceTimbreProfile(
                    pitchMultiplier = pitch,
                    rateMultiplier = rate,
                    googleFallbackPitch = googlePitch,
                    warmthDb = warmth,
                    clarityDb = clarity,
                )
            }
            return com.example.model.BurmeseVoiceTimbreProfile.NEUTRAL
        }

        /**
         * Computes the SSML pitch multiplier sent to Edge Read-Aloud WebSocket.
         * Base presets (`my-MM-ThihaNeural` at `-8%`, `my-MM-NilarNeural` at `+0%`) keep exact untouched
         * prosody, while `#` character variants stay within natural neural prosody bounds (`0.84f..1.14f`)
         * so [NeuralVoiceEngine] can apply exact residual WSOLA shaping without double-compounding.
         */
        fun computeEdgeSsmlPitch(voiceId: String, userPitch: Float = 1.0f): Float {
            val cleaned = voiceId.trim()
            val timbre = resolveTimbreForVoice(cleaned)
            val rawTarget = (userPitch * timbre.pitchMultiplier)
            return if (!cleaned.contains('#')) {
                rawTarget.coerceIn(0.68f, 1.26f)
            } else {
                rawTarget.coerceIn(0.84f, 1.14f)
            }
        }

        fun formatEdgeRatePercent(speechRate: Float): String {
            val pct = ((speechRate.coerceIn(0.6f, 1.6f) - 1.0f) * 100f).roundToInt()
            return if (pct >= 0) "+$pct%" else "$pct%"
        }

        fun formatEdgePitchPercent(pitch: Float): String {
            val pct = ((pitch.coerceIn(0.50f, 1.50f) - 1.0f) * 100f).roundToInt()
            return if (pct >= 0) "+$pct%" else "$pct%"
        }

        fun formatEdgePitchHz(pitch: Float): String = formatEdgePitchPercent(pitch)

        fun buildEdgeSpeechConfigMessage(timestamp: String = formatEdgeTimestamp()): String {
            return "X-Timestamp:$timestamp\r\n" +
                "Content-Type:application/json; charset=utf-8\r\n" +
                "Path:speech.config\r\n\r\n" +
                """{"context":{"synthesis":{"audio":{"metadataoptions":{"sentenceBoundaryEnabled":"false","wordBoundaryEnabled":"false"},"outputFormat":"$EDGE_OUTPUT_FORMAT"}}}}"""
        }

        fun injectNaturalBurmeseSsmlBreaks(escapedText: String): String {
            return escapedText
                .replace(Regex("။\\s*"), "။<break time='230ms'/> ")
                .replace(Regex("၊\\s*"), "၊<break time='120ms'/> ")
                .replace("…", "<break time='200ms'/> ")
                .trim()
        }

        fun buildEdgeSsml(
            text: String,
            voiceName: String,
            speechRate: Float = 1.0f,
            pitch: Float = 1.0f,
        ): String {
            val rawVoice = baseVoiceId(voiceName)
            val localeTag = extractLocaleTag(rawVoice)
            val rateStr = formatEdgeRatePercent(speechRate)
            val pitchStr = formatEdgePitchPercent(pitch)
            val escaped = escapeXml(text.trim())
            return "<speak version='1.0' xmlns='http://www.w3.org/2001/10/synthesis' xml:lang='$localeTag'>" +
                "<voice name='$rawVoice'>" +
                "<prosody pitch='$pitchStr' rate='$rateStr' volume='+0%'>$escaped</prosody>" +
                "</voice></speak>"
        }

        fun buildEdgeSsmlMessage(
            requestId: String,
            timestamp: String,
            ssml: String,
        ): String {
            return "X-RequestId:$requestId\r\n" +
                "Content-Type:application/ssml+xml\r\n" +
                "X-Timestamp:$timestamp\r\n" +
                "Path:ssml\r\n\r\n" +
                ssml
        }

        fun extractBinaryAudioFromEdgeFrame(frameBytes: ByteArray): ByteArray {
            if (frameBytes.size <= 2) return ByteArray(0)
            val headerLen = ((frameBytes[0].toInt() and 0xFF) shl 8) or (frameBytes[1].toInt() and 0xFF)
            val dataOffset = 2 + headerLen
            if (headerLen > 0 && dataOffset < frameBytes.size) {
                val header = frameBytes.copyOfRange(2, dataOffset).toString(Charsets.UTF_8)
                if (header.contains("Path:audio", ignoreCase = true)) {
                    return frameBytes.copyOfRange(dataOffset, frameBytes.size)
                }
                return ByteArray(0)
            }
            val marker = "Path:audio\r\n".toByteArray(Charsets.US_ASCII)
            val markerIdx = indexOfSubArray(frameBytes, marker)
            return if (markerIdx >= 0 && markerIdx + marker.size < frameBytes.size) {
                frameBytes.copyOfRange(markerIdx + marker.size, frameBytes.size)
            } else {
                ByteArray(0)
            }
        }

        private fun indexOfSubArray(haystack: ByteArray, needle: ByteArray): Int {
            if (needle.isEmpty() || haystack.size < needle.size) return -1
            outer@ for (i in 0..(haystack.size - needle.size)) {
                for (j in needle.indices) {
                    if (haystack[i + j] != needle[j]) continue@outer
                }
                return i
            }
            return -1
        }

        /**
         * Cleans Markdown, stray formatting symbols, and emojis while preserving Burmese
         * Unicode syllables and adding natural pause spacing around `။` and `၊` so TTS
         * pronounces Burmese scripts smoothly without reading raw symbols aloud.
         */
        fun normalizeSpeechTextForNaturalPronunciation(raw: String): String {
            if (raw.isBlank()) return ""
            var text = raw
                .replace("\uFEFF", "")
                .replace("\u200E", "")
                .replace("\u200F", "")
                .replace("\u200B", "")
                .replace("\r\n", "\n")

            // Remove common markdown tokens so TTS does not pronounce "asterisk" or "hashtag"
            text = text
                .replace(Regex("""```[\s\S]*?```"""), " ")
                .replace(Regex("""(?m)^\s{0,3}#{1,6}\s*"""), "")
                .replace(Regex("""(?m)^\s*[-*•▪▸]+\s+"""), "")
                .replace("**", "")
                .replace("__", "")
                .replace("~~", "")
                .replace("`", "")

            // Strip decorative emojis / pictographs / variation selectors without touching Burmese or CJK/Latin
            val sb = StringBuilder(text.length)
            var idx = 0
            while (idx < text.length) {
                val cp = text.codePointAt(idx)
                val charCount = Character.charCount(cp)
                val isEmojiOrSymbol = cp in 0x1F300..0x1FAFF ||
                    cp in 0x2600..0x27BF ||
                    cp == 0xFE0F ||
                    cp == 0xFE0E
                if (!isEmojiOrSymbol) {
                    sb.appendCodePoint(cp)
                }
                idx += charCount
            }
            text = sb.toString()

            // Normalize Burmese punctuation & line breaks for natural breathing pauses
            text = text
                .replace(Regex("""([။၊])([^\s\n”’"')\]])"""), "$1 $2")
                .replace(Regex("""\n{2,}"""), "။ ")
                .replace('\n', ' ')
                .replace(Regex("""[ \t]{2,}"""), " ")
                .trim()

            return text
        }

        private fun isMyanmarCombiningOrBoundChar(ch: Char): Boolean {
            return ch in '\u102B'..'\u103E' || // Dependent vowels, medials, anusvara, virama, asat, visarga
                ch in '\u1056'..'\u1059' ||
                ch in '\u1062'..'\u1064' ||
                ch in '\u1067'..'\u106D' ||
                ch in '\u1071'..'\u1074' ||
                ch in '\u1082'..'\u108D' ||
                ch == '\u109D'
        }

        private fun adjustToSafeMyanmarBoundary(text: String, targetIdx: Int, minIdx: Int): Int {
            var idx = targetIdx.coerceIn(minIdx.coerceAtLeast(1), text.length)
            while (idx > minIdx) {
                val nextCh = if (idx < text.length) text[idx] else '\u0000'
                val prevCh = text[idx - 1]
                // Never split before a combining mark or right after virama (stacked consonant) or opening quote
                if (isMyanmarCombiningOrBoundChar(nextCh) || prevCh == '\u1039') {
                    idx--
                } else {
                    break
                }
            }
            return idx.coerceAtLeast(1)
        }

        fun splitTextForFreeTts(text: String, maxChars: Int = 420): List<String> {
            val cleaned = text.trim()
            if (cleaned.isEmpty()) return emptyList()
            if (cleaned.length <= maxChars) return listOf(cleaned)

            val result = mutableListOf<String>()
            var remaining = cleaned
            while (remaining.length > maxChars) {
                val slice = remaining.substring(0, maxChars)
                val punctOrSpaceIdx = listOf(
                    slice.lastIndexOf('\n'),
                    slice.lastIndexOf('။'),
                    slice.lastIndexOf('.'),
                    slice.lastIndexOf('!'),
                    slice.lastIndexOf('?'),
                    slice.lastIndexOf('၊'),
                    slice.lastIndexOf(','),
                    slice.lastIndexOf(' '),
                ).maxOrNull()?.takeIf { it >= maxChars / 3 }

                val breakIdx = if (punctOrSpaceIdx != null) {
                    // Include trailing Burmese/ASCII sentence delimiter so pauses fall cleanly at chunk end
                    val afterPunct = (punctOrSpaceIdx + 1).coerceAtMost(maxChars)
                    if (remaining[punctOrSpaceIdx] in charArrayOf('။', '.', '!', '?', '၊', ',')) {
                        afterPunct
                    } else {
                        punctOrSpaceIdx
                    }
                } else {
                    adjustToSafeMyanmarBoundary(
                        text = remaining,
                        targetIdx = maxChars,
                        minIdx = (maxChars / 2).coerceAtLeast(1),
                    )
                }

                val part = remaining.substring(0, breakIdx).trim()
                if (part.isNotEmpty()) {
                    result += part
                }
                remaining = remaining.substring(breakIdx).trim()
            }
            if (remaining.isNotEmpty()) {
                result += remaining
            }
            return result
        }

        fun containsMyanmarScript(text: String): Boolean {
            return text.any { it in '\u1000'..'\u109F' || it in '\uAA60'..'\uAA7F' || it in '\uA9E0'..'\uA9FF' }
        }

        fun isLikelyFemaleVoiceName(voiceName: String): Boolean {
            val baseLower = baseVoiceId(voiceName).lowercase(Locale.US)
            if (baseLower == "my-mm-thihaneural") return false
            if (baseLower == "my-mm-nilarneural") return true
            val lower = voiceName.lowercase(Locale.US)
            return lower.contains("nilar") ||
                lower.contains("nila") ||
                lower.contains("shoon") ||
                lower.contains("thazin") ||
                lower.contains("maythu") ||
                lower.contains("sumyat") ||
                lower.contains("hninwai") ||
                lower.contains("zarchi") ||
                lower.contains("mamachill") ||
                lower.contains("female") ||
                lower.contains("ava") ||
                lower.contains("emma") ||
                lower.contains("jenny") ||
                lower.contains("sonia") ||
                lower.contains("premwadee") ||
                lower.contains("nanami") ||
                lower.contains("sunhi") ||
                lower.contains("xiaoxiao") ||
                lower.contains("kore") ||
                lower.contains("zephyr") ||
                lower.contains("aoede") ||
                lower.contains("sulafat") ||
                lower.contains("leda") ||
                lower.contains("gacrux") ||
                lower.contains("despina") ||
                lower.contains("vindemiatrix") ||
                lower.contains("achernar") ||
                lower.contains("autonoe") ||
                lower.contains("callirrhoe") ||
                lower.contains("erinome") ||
                lower.contains("laomedeia") ||
                lower.contains("pulcherrima") ||
                lower.contains("rachel") ||
                lower.contains("sarah") ||
                lower.contains("21m00tcm4tlvdq8ikwam") ||
                lower.contains("exavitqu4vr4xnsdxmal") ||
                lower.contains("54e3a85ac9594ffa83264bc8a42f0651") ||
                lower.contains("nova") ||
                lower.contains("shimmer") ||
                lower.contains("coral") ||
                lower.contains("sage")
        }

        fun normalizeStrictEdgeVoiceId(requestedVoice: String): String {
            val base = baseVoiceId(requestedVoice).lowercase(Locale.US)
            return when {
                base == "my-mm-nilarneural" || isLikelyFemaleVoiceName(requestedVoice) -> "my-MM-NilarNeural"
                else -> "my-MM-ThihaNeural"
            }
        }

        fun resolveEdgeVoiceForText(
            requestedVoice: String,
            text: String,
            preferFemale: Boolean? = null,
            allowNonBurmeseLocale: Boolean = false,
        ): String {
            val cleaned = requestedVoice.trim()
            if (allowNonBurmeseLocale) {
                val lower = cleaned.lowercase(Locale.US)
                if (lower.startsWith("en-") || lower.startsWith("th-") ||
                    lower.startsWith("id-") || lower.startsWith("ja-") ||
                    lower.startsWith("ko-") || lower.startsWith("zh-")
                ) {
                    return baseVoiceId(cleaned)
                }
            }
            val female = preferFemale ?: isLikelyFemaleVoiceName(cleaned)
            if (cleaned.startsWith("my-MM", ignoreCase = true)) {
                val cleanedIsFemale = isLikelyFemaleVoiceName(cleaned)
                return if (cleanedIsFemale == female) {
                    cleaned
                } else {
                    if (female) "my-MM-NilarNeural" else "my-MM-ThihaNeural"
                }
            }
            // Strict Burmese-only output by default: map non-Burmese or empty voice IDs to Burmese neural voices
            return if (female) "my-MM-NilarNeural" else "my-MM-ThihaNeural"
        }

        fun mapVoiceToGoogleLang(voiceId: String, textSample: String = ""): String {
            val lower = baseVoiceId(voiceId).lowercase(Locale.US)
            return when {
                lower.startsWith("my-") || lower.contains("thiha") || lower.contains("nilar") -> "my"
                lower.startsWith("th-") -> "th"
                lower.startsWith("id-") -> "id"
                lower.startsWith("ja-") -> "ja"
                lower.startsWith("ko-") -> "ko"
                lower.startsWith("zh-") -> "zh-CN"
                containsMyanmarScript(textSample) -> "my"
                lower.startsWith("en-") -> "en"
                else -> "my"
            }
        }

        fun extractLocaleTag(voiceName: String): String {
            val parts = baseVoiceId(voiceName).split('-')
            return if (parts.size >= 2) "${parts[0]}-${parts[1]}" else "my-MM"
        }

        private fun escapeXml(raw: String): String {
            return buildString(raw.length + 16) {
                raw.forEach { ch ->
                    when (ch) {
                        '&' -> append("&amp;")
                        '<' -> append("&lt;")
                        '>' -> append("&gt;")
                        '"' -> append("&quot;")
                        '\'' -> append("&apos;")
                        else -> append(ch)
                    }
                }
            }
        }

        fun computeEdgeCacheKey(
            voiceId: String,
            speechRate: Float,
            pitch: Float,
            text: String,
        ): String {
            val raw = "EDGE6|$voiceId|${formatEdgeRatePercent(speechRate)}|${formatEdgePitchPercent(pitch)}|$text"
            val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
            return digest.take(12).joinToString("") { "%02x".format(it) }
        }

        private fun cancellableSleepMs(durationMs: Long) {
            var remainingMs = durationMs
            while (remainingMs > 0L) {
                if (Thread.currentThread().isInterrupted) {
                    throw InterruptedException("Edge TTS retry cancelled")
                }
                val stepMs = minOf(remainingMs, 40L)
                Thread.sleep(stepMs)
                remainingMs -= stepMs
            }
        }
    }
}
