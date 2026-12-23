package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import com.example.model.LONG_FORM_THRESHOLD_MS
import com.example.model.MAX_RECAP_DURATION_MS
import com.example.model.MAX_VIDEO_DURATION_MS
import com.example.model.RecapTimeWindow
import com.example.model.SrtCue
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteOrder
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val LONG_FORM_TAG = "LongFormRecapEngine"

/**
 * Core engine for translating and recapping long-form media up to 3 full hours ([MAX_VIDEO_DURATION_MS]).
 * Handles:
 * 1. Sequential time-window planning (4–15 min windows up to 180 minutes / 90 chunks).
 * 2. MediaExtractor + MediaCodec windowed audio extraction per time slice.
 * 3. Long transcript / .srt text chunking with sentence & subtitle-block awareness.
 * 4. Optional AssemblyAI speech-to-text transcription when `ASSEMBLY_API_KEY` is saved locally.
 * 5. Multi-window time-aligned .srt cue assembly across the full 3-hour timeline.
 */
object LongFormRecapEngine {

    private val srtTimestampRegex = Regex("""(\d{2}):(\d{2}):(\d{2})[,.](\d{3})""")

    data class CappedRecapWindowPlan(
        val windows: List<RecapTimeWindow>,
        val effectiveDurationMs: Long,
        val originalDurationMs: Long,
        val wasTruncatedTo15Min: Boolean,
    )

    fun buildCappedRecapPlan(
        originalDurationMs: Long,
        windowMinutes: Int = 10,
        selectedWindows: List<RecapTimeWindow> = emptyList(),
        maxRecapDurationMs: Long = MAX_RECAP_DURATION_MS,
    ): CappedRecapWindowPlan {
        val safeMaxMs = maxRecapDurationMs.coerceAtLeast(1_000L)
        if (selectedWindows.isEmpty()) {
            val safeOrig = originalDurationMs.coerceAtLeast(1_000L)
            val truncated = safeOrig > safeMaxMs
            val effectiveDuration = min(safeOrig, safeMaxMs)
            val windows = buildTimeWindows(
                totalDurationMs = effectiveDuration,
                windowMinutes = windowMinutes,
                maxDurationMs = safeMaxMs,
            )
            return CappedRecapWindowPlan(
                windows = windows,
                effectiveDurationMs = effectiveDuration,
                originalDurationMs = safeOrig,
                wasTruncatedTo15Min = truncated,
            )
        }

        val totalSelectedSpanMs = selectedWindows.sumOf { (it.endMs - it.startMs).coerceAtLeast(1_000L) }
        val keptWindows = mutableListOf<RecapTimeWindow>()
        var remainingBudgetMs = safeMaxMs
        var truncated = totalSelectedSpanMs > safeMaxMs

        for (w in selectedWindows) {
            if (remainingBudgetMs <= 0L) {
                truncated = true
                break
            }
            val rawSpan = (w.endMs - w.startMs).coerceAtLeast(1_000L)
            if (rawSpan <= remainingBudgetMs) {
                keptWindows += w
                remainingBudgetMs -= rawSpan
            } else {
                truncated = true
                if (remainingBudgetMs >= 1_000L) {
                    val trimmedEnd = w.startMs + remainingBudgetMs
                    keptWindows += w.copy(
                        endMs = trimmedEnd,
                        label = "${SrtFormatter.formatDurationReadable(w.startMs)} – ${SrtFormatter.formatDurationReadable(trimmedEnd)}",
                    )
                    remainingBudgetMs = 0L
                }
                break
            }
        }

        val normalizedWindows = keptWindows.mapIndexed { idx, w ->
            w.copy(
                chunkIndex = idx,
                totalChunks = keptWindows.size,
            )
        }
        val effectiveDuration = normalizedWindows.sumOf { (it.endMs - it.startMs).coerceAtLeast(1_000L) }
            .coerceIn(1_000L, safeMaxMs)
        return CappedRecapWindowPlan(
            windows = normalizedWindows,
            effectiveDurationMs = effectiveDuration,
            originalDurationMs = totalSelectedSpanMs.coerceAtLeast(1_000L),
            wasTruncatedTo15Min = truncated,
        )
    }

    fun sliceTextToRecapCap(
        rawText: String,
        originalDurationMs: Long,
        effectiveDurationMs: Long,
        maxRecapDurationMs: Long = MAX_RECAP_DURATION_MS,
    ): String {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty() || originalDurationMs <= maxRecapDurationMs || originalDurationMs <= effectiveDurationMs) {
            return trimmed
        }
        val ratio = (effectiveDurationMs.toDouble() / originalDurationMs.toDouble()).coerceIn(0.05, 1.0)
        val targetChars = (trimmed.length * ratio).toInt().coerceIn(200, trimmed.length)
        if (targetChars >= trimmed.length) return trimmed
        val candidate = trimmed.substring(0, targetChars)
        val cleanBreak = candidate.lastIndexOf("\n\n").takeIf { it > targetChars / 2 }
            ?: candidate.lastIndexOf('\n').takeIf { it > targetChars / 2 }
            ?: candidate.lastIndexOf(' ').takeIf { it > targetChars / 2 }
            ?: targetChars
        return trimmed.substring(0, cleanBreak).trim()
    }

    fun buildTimeWindows(
        totalDurationMs: Long,
        windowMinutes: Int = 10,
        maxDurationMs: Long = MAX_RECAP_DURATION_MS,
    ): List<RecapTimeWindow> {
        val clampedDuration = totalDurationMs.coerceIn(1_000L, maxDurationMs.coerceAtLeast(1_000L))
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

        val effectiveMinutes = windowMinutes.coerceIn(1, 30)
        val chunkMs = effectiveMinutes * 60_000L
        val chunkCount = ceil(clampedDuration.toDouble() / chunkMs.toDouble()).toInt().coerceIn(1, 90)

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
     * Supports full 3-hour videos by seeking to each slice boundary cleanly with bounded RAM.
     */
    fun extractWindowedMonoWav(
        context: Context,
        videoUri: Uri,
        startMs: Long,
        endMs: Long,
        targetSampleRate: Int = 12_000,
        applyVadSilenceTrim: Boolean = false,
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
                val outFile = File(context.cacheDir, "chunk_${startMs}_${endMs}_${System.nanoTime()}.wav")
                PcmWavUtils.writeWavFile(outFile, resampled, targetSampleRate)
                if (applyVadSilenceTrim) {
                    VadAudioTrimmer.trimSilenceWavFileInPlace(outFile)
                }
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
     * Extracts a compact 8 kHz mono VAD-trimmed WAV byte payload bounded safely under [maxInlineBytes]
     * so multimodal Gemini / Firebase AI Logic can hear spoken dialogue *alongside* chronological scene frames
     * even when no AssemblyAI speech-to-text key is configured.
     */
    fun extractCompactBoundedWavBytes(
        context: Context,
        videoUri: Uri,
        startMs: Long,
        endMs: Long,
        maxInlineBytes: Int = 5_500_000,
    ): ByteArray? {
        val wavFile = extractWindowedMonoWav(
            context = context,
            videoUri = videoUri,
            startMs = startMs,
            endMs = endMs,
            targetSampleRate = 8_000,
            applyVadSilenceTrim = true,
        ) ?: return null
        return try {
            if (!wavFile.exists() || wavFile.length() <= 128L) return null
            fitWavFileToBudget(wavFile, maxInlineBytes)
        } catch (e: Throwable) {
            Log.w(LONG_FORM_TAG, "Compact inline WAV extraction failed $startMs..$endMs", e)
            null
        } finally {
            runCatching { wavFile.delete() }
        }
    }

    /**
     * Streams chronological speech windows directly from a mono 16-bit PCM WAV file on disk
     * without loading the entire file into RAM (protects low-memory devices on long movies).
     */
    internal fun fitWavFileToBudget(
        wavFile: File,
        maxBytes: Int = 5_500_000,
    ): ByteArray? {
        if (!wavFile.exists() || wavFile.length() <= 44L || maxBytes <= 1024) return null
        if (wavFile.length() <= maxBytes.toLong()) {
            return wavFile.inputStream().buffered(16 * 1024).use { input ->
                val out = java.io.ByteArrayOutputStream(wavFile.length().toInt())
                input.copyTo(out, bufferSize = 16 * 1024)
                out.toByteArray()
            }
        }
        return runCatching {
            java.io.RandomAccessFile(wavFile, "r").use { raf ->
                val fileLen = raf.length()
                val riff = ByteArray(12)
                raf.readFully(riff)
                if (String(riff, 0, 4, Charsets.US_ASCII) != "RIFF" ||
                    String(riff, 8, 4, Charsets.US_ASCII) != "WAVE"
                ) {
                    return null
                }
                var sampleRate = 8_000
                var dataOffset = -1L
                var dataSize = 0L
                val hdr = ByteArray(8)
                while (raf.filePointer + 8L <= fileLen) {
                    raf.readFully(hdr)
                    val id = String(hdr, 0, 4, Charsets.US_ASCII)
                    val chunkSize = ((hdr[4].toInt() and 0xFF) or
                        ((hdr[5].toInt() and 0xFF) shl 8) or
                        ((hdr[6].toInt() and 0xFF) shl 16) or
                        ((hdr[7].toInt() and 0xFF) shl 24)).toLong().coerceAtLeast(0L)
                    if (id == "fmt " && chunkSize >= 16L && raf.filePointer + 16L <= fileLen) {
                        val fmt = ByteArray(16)
                        raf.readFully(fmt)
                        val sr = ((fmt[4].toInt() and 0xFF) or
                            ((fmt[5].toInt() and 0xFF) shl 8) or
                            ((fmt[6].toInt() and 0xFF) shl 16) or
                            ((fmt[7].toInt() and 0xFF) shl 24))
                        if (sr in 4_000..96_000) sampleRate = sr
                        val skip = chunkSize - 16L + (chunkSize and 1L)
                        if (skip > 0L) raf.seek((raf.filePointer + skip).coerceAtMost(fileLen))
                    } else if (id == "data") {
                        dataOffset = raf.filePointer
                        dataSize = min(chunkSize, (fileLen - dataOffset).coerceAtLeast(0L))
                        break
                    } else {
                        val skip = chunkSize + (chunkSize and 1L)
                        raf.seek((raf.filePointer + skip).coerceAtMost(fileLen))
                    }
                }
                if (dataOffset < 0L || dataSize < 4L) return null
                val totalSamples = (dataSize / 2L).toInt()
                val maxSampleCount = ((maxBytes - 44) / 2).coerceAtLeast(800)
                if (totalSamples <= maxSampleCount) {
                    val outBytes = ByteArray(44 + totalSamples * 2)
                    val bb = java.nio.ByteBuffer.wrap(outBytes).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                    bb.put("RIFF".toByteArray(Charsets.US_ASCII))
                    bb.putInt(36 + totalSamples * 2)
                    bb.put("WAVE".toByteArray(Charsets.US_ASCII))
                    bb.put("fmt ".toByteArray(Charsets.US_ASCII))
                    bb.putInt(16)
                    bb.putShort(1)
                    bb.putShort(1)
                    bb.putInt(sampleRate)
                    bb.putInt(sampleRate * 2)
                    bb.putShort(2)
                    bb.putShort(16)
                    bb.put("data".toByteArray(Charsets.US_ASCII))
                    bb.putInt(totalSamples * 2)
                    raf.seek(dataOffset)
                    raf.readFully(outBytes, 44, totalSamples * 2)
                    return outBytes
                }

                val bucketCount = 6
                val perBucketSamples = (maxSampleCount / bucketCount).coerceAtLeast(256)
                val outDataBytes = perBucketSamples * bucketCount * 2
                val out = ByteArray(44 + outDataBytes)
                val bb = java.nio.ByteBuffer.wrap(out).order(java.nio.ByteOrder.LITTLE_ENDIAN)
                bb.put("RIFF".toByteArray(Charsets.US_ASCII))
                bb.putInt(36 + outDataBytes)
                bb.put("WAVE".toByteArray(Charsets.US_ASCII))
                bb.put("fmt ".toByteArray(Charsets.US_ASCII))
                bb.putInt(16)
                bb.putShort(1)
                bb.putShort(1)
                bb.putInt(sampleRate)
                bb.putInt(sampleRate * 2)
                bb.putShort(2)
                bb.putShort(16)
                bb.put("data".toByteArray(Charsets.US_ASCII))
                bb.putInt(outDataBytes)

                val stride = totalSamples.toDouble() / bucketCount.toDouble()
                for (b in 0 until bucketCount) {
                    val srcStartSample = (b * stride).roundToInt().coerceIn(0, max(0, totalSamples - perBucketSamples))
                    raf.seek(dataOffset + srcStartSample.toLong() * 2L)
                    raf.readFully(out, 44 + b * perBucketSamples * 2, perBucketSamples * 2)
                }
                out
            }
        }.getOrNull()
    }

    /**
     * If a WAV exceeds [maxBytes], evenly preserves chronological speech windows across the timeline
     * (opening, midpoint, climax, ending) and rewrites a clean PCM WAV header so audio stays under budget.
     */
    internal fun fitWavBytesToBudget(
        rawWavBytes: ByteArray,
        maxBytes: Int = 5_500_000,
    ): ByteArray? {
        if (rawWavBytes.size <= 44 || maxBytes <= 1024) return null
        if (rawWavBytes.size <= maxBytes) return rawWavBytes

        val parsed = runCatching { PcmWavUtils.parseWavPcm(rawWavBytes) }.getOrNull() ?: return null
        val samples = parsed.samplesMono
        if (samples.isEmpty()) return null

        val maxSampleCount = ((maxBytes - 44) / 2).coerceAtLeast(800)
        if (samples.size <= maxSampleCount) return rawWavBytes

        val bucketCount = 6
        val perBucketSamples = (maxSampleCount / bucketCount).coerceAtLeast(256)
        val trimmed = ShortArray(perBucketSamples * bucketCount)
        val stride = samples.size.toDouble() / bucketCount.toDouble()
        for (b in 0 until bucketCount) {
            val srcStart = (b * stride).roundToInt().coerceIn(0, max(0, samples.size - perBucketSamples))
            val dstStart = b * perBucketSamples
            System.arraycopy(samples, srcStart, trimmed, dstStart, perBucketSamples)
        }

        val dataBytes = trimmed.size * 2
        val totalSize = 36 + dataBytes
        val out = ByteArray(44 + dataBytes)
        val bb = java.nio.ByteBuffer.wrap(out).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        bb.put("RIFF".toByteArray(Charsets.US_ASCII))
        bb.putInt(totalSize)
        bb.put("WAVE".toByteArray(Charsets.US_ASCII))
        bb.put("fmt ".toByteArray(Charsets.US_ASCII))
        bb.putInt(16)
        bb.putShort(1)
        bb.putShort(1)
        bb.putInt(parsed.sampleRate)
        bb.putInt(parsed.sampleRate * 2)
        bb.putShort(2)
        bb.putShort(16)
        bb.put("data".toByteArray(Charsets.US_ASCII))
        bb.putInt(dataBytes)
        trimmed.forEach { bb.putShort(it) }
        return out
    }

    data class VideoSceneFrame(
        val timestampLabel: String,
        val timestampMs: Long,
        val jpegBytes: ByteArray,
    )

    /**
     * Samples chronological keyframes across `[startMs..endMs]` for a local video so Gemini can
     * visually watch every scene across the timeline (even without an AssemblyAI speech key).
     */
    fun extractWindowedKeyframesJpeg(
        context: Context,
        videoUri: Uri,
        startMs: Long,
        endMs: Long,
        frameCount: Int = 6,
        maxDimensionPx: Int = 512,
        jpegQuality: Int = 65,
    ): List<VideoSceneFrame> {
        val safeCount = frameCount.coerceIn(1, 14)
        val safeStart = max(0L, startMs)
        val safeEnd = max(safeStart + 1_000L, endMs)
        val spanMs = safeEnd - safeStart
        val safeMaxDim = maxDimensionPx.coerceIn(160, 1024)
        val safeQuality = jpegQuality.coerceIn(35, 92)

        return runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, videoUri)
                val outFrames = ArrayList<VideoSceneFrame>(safeCount)
                for (i in 0 until safeCount) {
                    val fraction = (i + 0.5) / safeCount.toDouble()
                    val sampleMs = (safeStart + (spanMs * fraction).roundToInt()).coerceIn(safeStart, safeEnd)
                    val rawBmp = retriever.getFrameAtTime(
                        sampleMs * 1_000L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    ) ?: continue

                    var scaledBmp: Bitmap? = null
                    try {
                        val w = rawBmp.width.coerceAtLeast(1)
                        val h = rawBmp.height.coerceAtLeast(1)
                        val longest = max(w, h)
                        val bmpToCompress = if (longest > safeMaxDim) {
                            val ratio = safeMaxDim.toFloat() / longest.toFloat()
                            val dstW = (w * ratio).roundToInt().coerceAtLeast(32)
                            val dstH = (h * ratio).roundToInt().coerceAtLeast(32)
                            Bitmap.createScaledBitmap(rawBmp, dstW, dstH, true).also { scaledBmp = it }
                        } else {
                            rawBmp
                        }
                        val baos = ByteArrayOutputStream(24_000)
                        if (bmpToCompress.compress(Bitmap.CompressFormat.JPEG, safeQuality, baos)) {
                            val bytes = baos.toByteArray()
                            if (bytes.isNotEmpty()) {
                                outFrames += VideoSceneFrame(
                                    timestampLabel = SrtFormatter.formatDurationReadable(sampleMs),
                                    timestampMs = sampleMs,
                                    jpegBytes = bytes,
                                )
                            }
                        }
                    } finally {
                        if (scaledBmp != null && scaledBmp !== rawBmp) {
                            runCatching { scaledBmp?.recycle() }
                        }
                        runCatching { rawBmp.recycle() }
                    }
                }
                outFrames
            } finally {
                runCatching { retriever.release() }
            }
        }.onFailure { e ->
            Log.w(LONG_FORM_TAG, "Failed extracting video keyframes $startMs..$endMs", e)
        }.getOrDefault(emptyList())
    }

    class AssemblyAiHttpException(
        val httpCode: Int?,
        override val message: String,
    ) : IllegalStateException(message)

    fun isAssemblyKeyLimitOrAuthError(
        httpCode: Int?,
        message: String?,
    ): Boolean {
        if (httpCode in setOf(401, 402, 403, 429)) return true
        val lower = message.orEmpty().lowercase()
        val keywords = listOf(
            "limit",
            "quota",
            "credit",
            "balance",
            "insufficient",
            "payment",
            "billing",
            "exceeded",
            "rate limit",
            "too many",
            "unauthorized",
            "invalid api",
            "authentication",
            "free tier",
            "max hours",
            "hours remaining",
            "exhausted",
        )
        return keywords.any { lower.contains(it) }
    }

    /**
     * Transcribes [wavFile] across candidate AssemblyAI keys (`slotIndex` to `apiKey`).
     * Whenever the current key hits a quota/credit/rate limit or auth error, marks that slot limited
     * and automatically retries the exact same audio chunk with the next ready key.
     */
    fun transcribeWithAssemblyAiFailover(
        wavFile: File,
        candidateKeys: List<Pair<Int, String>>,
        httpClient: OkHttpClient,
        baseUrl: String = "https://api.assemblyai.com/v2",
        pollIntervalMs: Long = 2_000L,
        onKeyLimitReached: (slotIndex: Int, reason: String) -> Unit = { _, _ -> },
        onKeyActivated: (slotIndex: Int) -> Unit = {},
    ): String {
        val uniqueCandidates = buildList {
            val seen = mutableSetOf<String>()
            for ((slotIdx, rawKey) in candidateKeys) {
                val cleaned = rawKey.trim()
                if (cleaned.isNotEmpty() && seen.add(cleaned)) {
                    add(slotIdx to cleaned)
                }
            }
        }
        if (uniqueCandidates.isEmpty()) {
            throw AssemblyAiHttpException(null, "No AssemblyAI API keys configured")
        }

        var lastError: Throwable? = null
        for ((index, candidate) in uniqueCandidates.withIndex()) {
            val (slotIdx, key) = candidate
            onKeyActivated(slotIdx)
            try {
                return transcribeWithAssemblyAi(
                    wavFile = wavFile,
                    apiKey = key,
                    httpClient = httpClient,
                    baseUrl = baseUrl,
                    pollIntervalMs = pollIntervalMs,
                )
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                lastError = e
                val httpCode = (e as? AssemblyAiHttpException)?.httpCode
                if (isAssemblyKeyLimitOrAuthError(httpCode, e.message)) {
                    runCatching {
                        Log.w(
                            LONG_FORM_TAG,
                            "AssemblyAI Key #${slotIdx + 1} hit limit/auth ($httpCode): ${e.message}",
                        )
                    }
                    onKeyLimitReached(slotIdx, e.message.orEmpty())
                    continue
                }
                if (index < uniqueCandidates.lastIndex) {
                    runCatching {
                        Log.w(
                            LONG_FORM_TAG,
                            "AssemblyAI Key #${slotIdx + 1} failed (${e.message}), trying next backup key",
                        )
                    }
                    continue
                }
                throw e
            }
        }
        throw (lastError ?: AssemblyAiHttpException(null, "All AssemblyAI keys exhausted"))
    }

    /**
     * Optional speech transcription via AssemblyAI when user has saved `ASSEMBLY_API_KEY`.
     * Enables full verbatim transcription on long local videos before Gemini translates & recaps.
     */
    fun transcribeWithAssemblyAi(
        wavFile: File,
        apiKey: String,
        httpClient: OkHttpClient,
        baseUrl: String = "https://api.assemblyai.com/v2",
        pollIntervalMs: Long = 2_000L,
    ): String {
        val uploadReq = Request.Builder()
            .url("$baseUrl/upload")
            .addHeader("Authorization", apiKey)
            .post(wavFile.asRequestBody("application/octet-stream".toMediaType()))
            .build()

        val uploadUrl = httpClient.newCall(uploadReq).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw AssemblyAiHttpException(resp.code, "AssemblyAI upload failed (${resp.code}): $raw")
            }
            extractJsonStringField(raw, "upload_url").ifBlank {
                throw AssemblyAiHttpException(null, "AssemblyAI upload response missing upload_url")
            }
        }

        val transcriptReqBody = buildAssemblyAiTranscriptRequestBody(
            uploadUrl = uploadUrl,
            enableLanguageDetection = true,
        ).toRequestBody("application/json; charset=utf-8".toMediaType())

        val createReq = Request.Builder()
            .url("$baseUrl/transcript")
            .addHeader("Authorization", apiKey)
            .post(transcriptReqBody)
            .build()

        val transcriptId = httpClient.newCall(createReq).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw AssemblyAiHttpException(resp.code, "AssemblyAI transcript request failed (${resp.code}): $raw")
            }
            extractJsonStringField(raw, "id").ifBlank {
                throw AssemblyAiHttpException(null, "AssemblyAI transcript response missing id")
            }
        }

        repeat(90) {
            if (pollIntervalMs > 0L) {
                var remainingMs = pollIntervalMs
                while (remainingMs > 0L) {
                    if (Thread.currentThread().isInterrupted) {
                        throw InterruptedException("AssemblyAI polling cancelled")
                    }
                    val stepMs = minOf(remainingMs, 50L)
                    Thread.sleep(stepMs)
                    remainingMs -= stepMs
                }
            }
            val pollReq = Request.Builder()
                .url("$baseUrl/transcript/$transcriptId")
                .addHeader("Authorization", apiKey)
                .get()
                .build()

            httpClient.newCall(pollReq).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    throw AssemblyAiHttpException(resp.code, "AssemblyAI polling failed (${resp.code}): $raw")
                }
                when (extractJsonStringField(raw, "status")) {
                    "completed" -> return extractJsonStringField(raw, "text").trim()
                    "error" -> throw AssemblyAiHttpException(
                        httpCode = null,
                        message = "AssemblyAI error: ${extractJsonStringField(raw, "error")}",
                    )
                }
            }
        }
        throw AssemblyAiHttpException(null, "AssemblyAI transcription timed out")
    }

    internal fun buildAssemblyAiTranscriptRequestBody(
        uploadUrl: String,
        enableLanguageDetection: Boolean = true,
    ): String {
        val langField = if (enableLanguageDetection) ""","language_detection":true""" else ""
        return """{"audio_url":${jsonEscape(uploadUrl)},"speech_models":["universal-2"]$langField}"""
    }

    private fun jsonEscape(value: String): String = buildString(value.length + 2) {
        append('"')
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
        append('"')
    }

    private fun extractJsonStringField(rawJson: String, fieldName: String): String {
        return runCatching {
            JSONObject(rawJson).optString(fieldName, "")
        }.getOrElse {
            val pattern = Regex(""""${Regex.escape(fieldName)}"\s*:\s*"((?:\\.|[^"\\])*)"""")
            pattern.find(rawJson)?.groupValues?.getOrNull(1).orEmpty()
                .replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replace("\\n", "\n")
                .replace("\\r", "\r")
                .replace("\\t", "\t")
        }
    }
}
