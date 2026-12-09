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
    ): ByteArray {
        return synthesizeWithSourceBlocking(
            text = text,
            voiceName = voiceName,
            speechRate = speechRate,
            pitch = pitch,
            strictEdgeOnly = strictEdgeOnly,
        ).mp3Bytes
    }

    fun synthesizeWithSourceBlocking(
        text: String,
        voiceName: String = "my-MM-ThihaNeural",
        speechRate: Float = 1.0f,
        pitch: Float = 1.0f,
        strictEdgeOnly: Boolean = false,
    ): EdgeSynthesisResult {
        val cleaned = text.trim()
        require(cleaned.isNotEmpty()) { "Text must not be empty" }

        val spokenText = normalizeSpeechTextForNaturalPronunciation(cleaned).ifBlank { cleaned }
        val resolvedVoice = if (strictEdgeOnly) {
            normalizeStrictEdgeVoiceId(voiceName)
        } else {
            resolveEdgeVoiceForText(voiceName, spokenText)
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
            for (attempt in 1..3) {
                if (attempt > 1) {
                    runCatching { Thread.sleep(220L * attempt) }
                }
                edgeAudio = runCatching {
                    synthesizeChunkViaEdgeWebSocket(
                        text = chunk,
                        voiceName = resolvedVoice,
                        speechRate = effectiveRate,
                        pitch = basePitch,
                    )
                }.onFailure { err ->
                    lastError = err
                    safeLogW("Edge WSS attempt $attempt failed for $resolvedVoice (chunk ${chunkIndex + 1}/${chunks.size}): ${err.message}")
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
                    runCatching { Thread.sleep(200L) }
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
    ): File {
        return synthesizeFileWithSourceBlocking(
            text = text,
            outMp3File = outMp3File,
            voiceName = voiceName,
            speechRate = speechRate,
            pitch = pitch,
            cacheDir = cacheDir,
            strictEdgeOnly = strictEdgeOnly,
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
    ): EdgeSynthesizedFileResult {
        val cleaned = text.trim()
        require(cleaned.isNotEmpty()) { "Text must not be empty" }

        val spokenText = normalizeSpeechTextForNaturalPronunciation(cleaned).ifBlank { cleaned }
        val resolvedVoice = if (strictEdgeOnly) {
            normalizeStrictEdgeVoiceId(voiceName)
        } else {
            resolveEdgeVoiceForText(voiceName, spokenText)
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
        val cachedEdgeWs = cacheDir?.let { File(it, "edgews_v7_$cacheKey.mp3") }
        if (cachedEdgeWs != null && cachedEdgeWs.exists() && cachedEdgeWs.length() > 128L) {
            outMp3File.parentFile?.mkdirs()
            cachedEdgeWs.copyTo(outMp3File, overwrite = true)
            return EdgeSynthesizedFileResult(mp3File = outMp3File, usedGoogleFallback = false)
        }
        val cachedGoogleFallback = if (strictEdgeOnly) {
            null
        } else {
            cacheDir?.let { File(it, "edgegf_v7_$cacheKey.mp3") }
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
    ): ByteArray {
        val connectionId = UUID.randomUUID().toString().replace("-", "")
        val requestId = UUID.randomUUID().toString().replace("-", "")
        val correctedEpochSec = (System.currentTimeMillis() / 1000L) + clockSkewSeconds
        val secMsGec = generateSecMsGec(correctedEpochSec)
        val wssUrl = "$EDGE_WSS_URL?TrustedClientToken=$TRUSTED_CLIENT_TOKEN" +
            "&Sec-MS-GEC=$secMsGec" +
            "&Sec-MS-GEC-Version=$SEC_MS_GEC_VERSION" +
            "&ConnectionId=$connectionId"

        val muid = UUID.randomUUID().toString().replace("-", "").uppercase(Locale.US)
        val request = Request.Builder()
            .url(wssUrl)
            .header("Pragma", "no-cache")
            .header("Cache-Control", "no-cache")
            .header("Origin", EDGE_ORIGIN)
            .header("Cookie", "muid=$muid;")
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("User-Agent", EDGE_USER_AGENT)
            .build()

        val audioStream = ByteArrayOutputStream()
        val latch = CountDownLatch(1)
        var failure: Throwable? = null

        val socket = httpClient.newWebSocket(
            request,
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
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
                        webSocket.close(1000, "done")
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
                    webSocket.close(1000, null)
                    latch.countDown()
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    latch.countDown()
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    adjustClockSkewFromHttpDate(response?.header("Date"))
                    val detail = response?.let { "HTTP ${it.code} ${it.message}" } ?: (t.message ?: "WebSocket error")
                    failure = IllegalStateException("Edge TTS failed ($detail)", t)
                    latch.countDown()
                }
            },
        )

        val completed = latch.await(35, TimeUnit.SECONDS)
        if (!completed) {
            socket.cancel()
            throw IllegalStateException("Edge TTS timed out waiting for audio")
        }
        val out = synchronized(audioStream) { audioStream.toByteArray() }
        if (out.isEmpty()) {
            throw (failure ?: IllegalStateException("Edge TTS returned empty MP3 stream"))
        }
        return out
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
                    runCatching { Thread.sleep(180L) }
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
        const val SEC_MS_GEC_VERSION = "1-143.0.3650.75"
        const val EDGE_WSS_URL = "wss://speech.platform.bing.com/consumer/speech/synthesize/readaloud/edge/v1"
        const val EDGE_OUTPUT_FORMAT = "audio-24khz-48kbitrate-mono-mp3"
        private const val EDGE_ORIGIN = "chrome-extension://jdiccldimpdaibmpdkjnbmckianbfold"
        private const val EDGE_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Safari/537.36 Edg/143.0.0.0"
        private const val GOOGLE_TTS_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Mobile Safari/537.36"

        private const val WIN_EPOCH_OFFSET_SECONDS = 11_644_473_600L

        @Volatile
        private var clockSkewSeconds: Long = 0L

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

        /**
         * Computes Microsoft Edge Read-Aloud `Sec-MS-GEC` SHA-256 token from epoch seconds.
         */
        fun generateSecMsGec(epochSeconds: Long = System.currentTimeMillis() / 1000L): String {
            var ticks = epochSeconds + WIN_EPOCH_OFFSET_SECONDS
            ticks -= ticks % 300L
            val fileTimeTicks = ticks * 10_000_000L
            val payload = "$fileTimeTicks$TRUSTED_CLIENT_TOKEN"
            val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.US_ASCII))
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
        ): String {
            val cleaned = requestedVoice.trim()
            val female = preferFemale ?: isLikelyFemaleVoiceName(cleaned)
            if (cleaned.startsWith("my-MM", ignoreCase = true)) {
                val cleanedIsFemale = isLikelyFemaleVoiceName(cleaned)
                return if (cleanedIsFemale == female) {
                    cleaned
                } else {
                    if (female) "my-MM-NilarNeural" else "my-MM-ThihaNeural"
                }
            }
            // Strict Burmese-only output: always map non-Burmese or empty voice IDs to Burmese neural voices
            return if (female) "my-MM-NilarNeural" else "my-MM-ThihaNeural"
        }

        fun mapVoiceToGoogleLang(voiceId: String, textSample: String = ""): String {
            val lower = baseVoiceId(voiceId).lowercase(Locale.US)
            return when {
                lower.startsWith("my-") || lower.contains("thiha") || lower.contains("nilar") -> "my"
                lower.startsWith("th-") -> "th"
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
            val raw = "EDGE5|$voiceId|${formatEdgeRatePercent(speechRate)}|${formatEdgePitchPercent(pitch)}|$text"
            val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
            return digest.take(12).joinToString("") { "%02x".format(it) }
        }
    }
}
