package com.example.data

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.Log
import com.example.model.LONG_FORM_THRESHOLD_MS
import com.example.model.MAX_VIDEO_DURATION_MS
import com.example.model.RecapTimeWindow
import com.example.model.SrtCue
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.nio.ByteOrder
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

private const val LONG_FORM_TAG = "LongFormRecapEngine"

/**
 * Core engine for translating and recapping long-form media up to 1 full hour ([MAX_VIDEO_DURATION_MS]).
 * Handles:
 * 1. Sequential time-window planning (5 min or 10 min windows up to 60 minutes).
 * 2. MediaExtractor + MediaCodec windowed audio extraction per time slice.
 * 3. Long transcript / .srt text chunking with sentence & subtitle-block awareness.
 * 4. Optional AssemblyAI speech-to-text transcription when `ASSEMBLY_API_KEY` is saved locally.
 * 5. Multi-window time-aligned .srt cue assembly across the full 1-hour timeline.
 */
object LongFormRecapEngine {

    private val srtTimestampRegex = Regex("""(\d{2}):(\d{2}):(\d{2})[,.](\d{3})""")

    fun buildTimeWindows(
        totalDurationMs: Long,
        windowMinutes: Int = 10,
    ): List<RecapTimeWindow> {
        val clampedDuration = totalDurationMs.coerceIn(1_000L, MAX_VIDEO_DURATION_MS)
        if (clampedDuration <= LONG_FORM_THRESHOLD_MS) {
            return listOf(
                RecapTimeWindow(
                    chunkIndex = 0,
                    totalChunks = 1,
                    startMs = 0L,
                    endMs = clampedDuration,
                    label = "${SrtFormatter.formatDurationReadable(0L)} – ${SrtFormatter.formatDurationReadable(clampedDuration)}",
                )
            )
        }

        val effectiveMinutes = windowMinutes.coerceIn(3, 15)
        val chunkMs = effectiveMinutes * 60_000L
        val chunkCount = ceil(clampedDuration.toDouble() / chunkMs.toDouble()).toInt().coerceIn(1, 20)

        return (0 until chunkCount).map { idx ->
            val start = idx * chunkMs
            val end = if (idx == chunkCount - 1) clampedDuration else min(clampedDuration, (idx + 1) * chunkMs)
            RecapTimeWindow(
                chunkIndex = idx,
                totalChunks = chunkCount,
                startMs = start,
                endMs = max(start + 1_000L, end),
                label = "${SrtFormatter.formatDurationReadable(start)} – ${SrtFormatter.formatDurationReadable(end)}",
            )
        }
    }

    /**
     * Estimates realistic total duration from raw script or .srt text:
     * - If .srt timestamps exist (up to 01:00:00), uses the final cue timestamp.
     * - Otherwise estimates by word/character pacing capped cleanly at [MAX_VIDEO_DURATION_MS].
     */
    fun estimateTextDurationMs(
        rawText: String,
        fallbackMs: Long = 75_000L,
    ): Long {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return fallbackMs

        val lastTimestampMs = srtTimestampRegex.findAll(trimmed)
            .mapNotNull { match ->
                val h = match.groupValues[1].toLongOrNull() ?: return@mapNotNull null
                val m = match.groupValues[2].toLongOrNull() ?: return@mapNotNull null
                val s = match.groupValues[3].toLongOrNull() ?: return@mapNotNull null
                val ms = match.groupValues[4].toLongOrNull() ?: return@mapNotNull null
                (h * 3_600_000L) + (m * 60_000L) + (s * 1_000L) + ms
            }
            .maxOrNull()

        if (lastTimestampMs != null && lastTimestampMs > 5_000L) {
            return lastTimestampMs.coerceIn(10_000L, MAX_VIDEO_DURATION_MS)
        }

        val charCount = trimmed.length
        return when {
            charCount < 800 -> fallbackMs
            else -> ((charCount.toDouble() / 650.0) * 60_000.0)
                .toLong()
                .coerceIn(fallbackMs, MAX_VIDEO_DURATION_MS)
        }
    }

    /**
     * Splits massive scripts, transcripts, or .srt captions into sequential coherent chunks
     * so 1-hour texts never exceed single-request LLM context limits.
     */
    fun splitLongTranscriptIntoChunks(
        rawText: String,
        maxCharsPerChunk: Int = 4_200,
    ): List<String> {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return emptyList()
        if (trimmed.length <= maxCharsPerChunk) return listOf(trimmed)

        val blocks = trimmed.split(Regex("""\n\s*\n+"""))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val atomicUnits = if (blocks.size >= 2) {
            blocks
        } else {
            trimmed.split(Regex("""(?<=[။.!?])\s+|\n+"""))
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .ifEmpty { listOf(trimmed) }
        }

        val chunks = mutableListOf<String>()
        val current = StringBuilder()

        atomicUnits.forEach { unit ->
            if (unit.length > maxCharsPerChunk) {
                if (current.isNotEmpty()) {
                    chunks.add(current.toString().trim())
                    current.clear()
                }
                var cursor = 0
                while (cursor < unit.length) {
                    val end = min(unit.length, cursor + maxCharsPerChunk)
                    chunks.add(unit.substring(cursor, end).trim())
                    cursor = end
                }
            } else if (current.isNotEmpty() && current.length + unit.length + 2 > maxCharsPerChunk) {
                chunks.add(current.toString().trim())
                current.clear()
                current.append(unit)
            } else {
                if (current.isNotEmpty()) current.append("\n\n")
                current.append(unit)
            }
        }

        if (current.isNotEmpty()) {
            chunks.add(current.toString().trim())
        }

        return chunks.ifEmpty { listOf(trimmed) }
    }

    /**
     * Builds globally ordered .srt cues anchored to each [RecapTimeWindow]'s real video time range.
     */
    fun buildWindowedCues(
        windowParagraphs: List<List<String>>,
        windows: List<RecapTimeWindow>,
    ): List<SrtCue> {
        if (windowParagraphs.isEmpty() || windows.isEmpty()) return emptyList()

        val allCues = mutableListOf<SrtCue>()
        var globalIndex = 1

        windowParagraphs.forEachIndexed { idx, paragraphs ->
            val window = windows.getOrElse(idx) { windows.last() }
            val windowSpanMs = max(2_000L, window.endMs - window.startMs)
            val localCues = SrtFormatter.buildCues(paragraphs, windowSpanMs)
            localCues.forEach { local ->
                val absStart = window.startMs + local.startMs
                val absEnd = max(absStart + 1_000L, min(window.endMs, window.startMs + local.endMs))
                allCues += SrtCue(
                    index = globalIndex++,
                    startMs = absStart,
                    endMs = absEnd,
                    text = local.text,
                )
            }
        }
        return allCues
    }

    /**
     * Extracts compact mono PCM WAV audio for a specific [startMs..endMs] slice of a local video.
     * Supports full 1-hour videos by seeking to each slice boundary cleanly.
     */
    fun extractWindowedMonoWav(
        context: Context,
        videoUri: Uri,
        startMs: Long,
        endMs: Long,
        targetSampleRate: Int = 12_000,
    ): File? {
        return runCatching {
            val extractor = MediaExtractor()
            var codec: MediaCodec? = null
            try {
                extractor.setDataSource(context, videoUri, null)
                var audioTrackIndex = -1
                var audioFormat: MediaFormat? = null
                for (i in 0 until extractor.trackCount) {
                    val fmt = extractor.getTrackFormat(i)
                    val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                    if (mime.startsWith("audio/")) {
                        audioTrackIndex = i
                        audioFormat = fmt
                        break
                    }
                }
                if (audioTrackIndex < 0 || audioFormat == null) {
                    return null
                }

                extractor.selectTrack(audioTrackIndex)
                val startUs = max(0L, startMs * 1_000L)
                val endUs = max(startUs + 1_000_000L, endMs * 1_000L)
                if (startUs > 0L) {
                    extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                }

                val mime = audioFormat.getString(MediaFormat.KEY_MIME).orEmpty()
                val decoder = MediaCodec.createDecoderByType(mime).also { codec = it }
                decoder.configure(audioFormat, null, null, 0)
                decoder.start()

                val windowSeconds = ((endMs - startMs) / 1000L).coerceIn(1L, 900L)
                val decodedShorts = ArrayList<Short>((windowSeconds * targetSampleRate).toInt().coerceAtLeast(32_000))
                var srcSampleRate = if (audioFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                    audioFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8_000)
                } else {
                    44_100
                }
                var channels = if (audioFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                    audioFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                } else {
                    1
                }

                val info = MediaCodec.BufferInfo()
                var inputDone = false
                var outputDone = false
                var maxRawSamples = ((windowSeconds + 5L) * srcSampleRate).toInt()

                while (!outputDone && decodedShorts.size < maxRawSamples) {
                    if (!inputDone) {
                        val inIdx = decoder.dequeueInputBuffer(10_000L)
                        if (inIdx >= 0) {
                            val inBuf = decoder.getInputBuffer(inIdx) ?: continue
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            val ptsUs = extractor.sampleTime
                            if (sampleSize < 0 || (ptsUs >= 0L && ptsUs > endUs)) {
                                decoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                decoder.queueInputBuffer(inIdx, 0, sampleSize, ptsUs, 0)
                                extractor.advance()
                            }
                        }
                    }

                    val outIdx = decoder.dequeueOutputBuffer(info, 10_000L)
                    if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        val outFmt = decoder.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            srcSampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8_000)
                            maxRawSamples = ((windowSeconds + 5L) * srcSampleRate).toInt()
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                        }
                    } else if (outIdx >= 0) {
                        val outBuf = decoder.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0 && info.presentationTimeUs >= startUs - 500_000L) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            val frameCount = shortBuf.remaining() / channels
                            for (f in 0 until frameCount) {
                                var sum = 0
                                for (c in 0 until channels) {
                                    sum += shortBuf.get().toInt()
                                }
                                decodedShorts.add((sum / channels).toShort())
                            }
                        }
                        decoder.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }

                if (decodedShorts.isEmpty()) return null
                val resampled = PcmWavUtils.resampleAndTimeScaleMono(
                    samples = decodedShorts.toShortArray(),
                    srcRate = srcSampleRate,
                    dstRate = targetSampleRate,
                    speedFactor = 1.0f,
                )
                val outFile = File(context.cacheDir, "chunk_${startMs}_${endMs}_${System.currentTimeMillis()}.wav")
                PcmWavUtils.writeWavFile(outFile, resampled, targetSampleRate)
                outFile
            } finally {
                runCatching { codec?.stop() }
                runCatching { codec?.release() }
                runCatching { extractor.release() }
            }
        }.onFailure { e ->
            Log.w(LONG_FORM_TAG, "Failed extracting audio chunk $startMs..$endMs", e)
        }.getOrNull()
    }

    /**
     * Optional speech transcription via AssemblyAI when user has saved `ASSEMBLY_API_KEY`.
     * Enables full verbatim transcription on 1-hour local videos before Gemini translates & recaps.
     */
    fun transcribeWithAssemblyAi(
        wavFile: File,
        apiKey: String,
        httpClient: OkHttpClient,
        baseUrl: String = "https://api.assemblyai.com/v2",
    ): String {
        val uploadReq = Request.Builder()
            .url("$baseUrl/upload")
            .addHeader("Authorization", apiKey)
            .post(wavFile.asRequestBody("application/octet-stream".toMediaType()))
            .build()

        val uploadUrl = httpClient.newCall(uploadReq).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("AssemblyAI upload failed (${resp.code}): $raw")
            JSONObject(raw).getString("upload_url")
        }

        val transcriptReqBody = JSONObject().apply {
            put("audio_url", uploadUrl)
            put("speech_models", org.json.JSONArray().put("universal-2"))
        }.toString().toRequestBody("application/json; charset=utf-8".toMediaType())

        val createReq = Request.Builder()
            .url("$baseUrl/transcript")
            .addHeader("Authorization", apiKey)
            .post(transcriptReqBody)
            .build()

        val transcriptId = httpClient.newCall(createReq).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("AssemblyAI transcript request failed (${resp.code}): $raw")
            JSONObject(raw).getString("id")
        }

        repeat(90) {
            Thread.sleep(2_000L)
            val pollReq = Request.Builder()
                .url("$baseUrl/transcript/$transcriptId")
                .addHeader("Authorization", apiKey)
                .get()
                .build()

            httpClient.newCall(pollReq).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("AssemblyAI polling failed (${resp.code}): $raw")
                val json = JSONObject(raw)
                when (json.optString("status")) {
                    "completed" -> return json.optString("text", "").trim()
                    "error" -> error("AssemblyAI error: ${json.optString("error")}")
                }
            }
        }
        error("AssemblyAI transcription timed out")
    }
}
