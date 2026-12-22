package com.example.data

import com.example.model.AudioVideoSyncConfig
import com.example.model.SrtCue
import com.example.model.SyncedSegmentPlan
import com.example.model.VoiceCharacterStyle
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

data class PcmAudioData(
    val samplesMono: ShortArray,
    val sampleRate: Int,
) {
    val durationMs: Long
        get() = if (sampleRate <= 0) 0L else (samplesMono.size * 1000L) / sampleRate
}

object PcmWavUtils {

    const val TARGET_SAMPLE_RATE = 44_100

    /**
     * Parses a standard 16-bit PCM WAV file into mono samples + sampleRate.
     * Supports arbitrary RIFF chunks before `fmt ` and `data`, and downmixes stereo to mono cleanly.
     */
    fun parseWavPcm(wavBytes: ByteArray): PcmAudioData {
        require(wavBytes.size >= 44) { "Invalid WAV header" }
        val buffer = ByteBuffer.wrap(wavBytes).order(ByteOrder.LITTLE_ENDIAN)

        val riff = ByteArray(4).also { buffer.get(it) }
        require(String(riff, Charsets.US_ASCII) == "RIFF") { "Missing RIFF header" }
        buffer.int // file size
        val wave = ByteArray(4).also { buffer.get(it) }
        require(String(wave, Charsets.US_ASCII) == "WAVE") { "Missing WAVE signature" }

        var sampleRate = TARGET_SAMPLE_RATE
        var channels = 1
        var bitsPerSample = 16
        var pcmBytes: ByteArray? = null

        while (buffer.remaining() >= 8) {
            val chunkIdBytes = ByteArray(4).also { buffer.get(it) }
            val chunkId = String(chunkIdBytes, Charsets.US_ASCII)
            val chunkSize = buffer.int.coerceAtLeast(0)
            val safeSize = min(chunkSize, buffer.remaining())

            when (chunkId) {
                "fmt " -> {
                    if (safeSize >= 16) {
                        val audioFormat = buffer.short.toInt() and 0xFFFF
                        require(audioFormat == 1) { "Only uncompressed PCM WAV is supported (format=$audioFormat)" }
                        channels = (buffer.short.toInt() and 0xFFFF).coerceAtLeast(1)
                        sampleRate = buffer.int.coerceAtLeast(8_000)
                        buffer.int // byteRate
                        buffer.short // blockAlign
                        bitsPerSample = (buffer.short.toInt() and 0xFFFF).coerceAtLeast(8)
                        val consumed = 16
                        if (safeSize > consumed) {
                            buffer.position(buffer.position() + (safeSize - consumed))
                        }
                    } else {
                        buffer.position(buffer.position() + safeSize)
                    }
                }
                "data" -> {
                    pcmBytes = ByteArray(safeSize).also { buffer.get(it) }
                }
                else -> {
                    buffer.position(buffer.position() + safeSize)
                }
            }
            if (chunkSize % 2 == 1 && buffer.hasRemaining()) {
                buffer.get()
            }
        }

        val rawData = pcmBytes ?: ByteArray(0)
        require(bitsPerSample == 16) { "Only 16-bit PCM WAV is supported (bits=$bitsPerSample)" }

        val shortCount = rawData.size / 2
        val rawBuffer = ByteBuffer.wrap(rawData).order(ByteOrder.LITTLE_ENDIAN)
        val mono = if (channels == 1) {
            ShortArray(shortCount) { rawBuffer.short }
        } else {
            val frames = shortCount / channels
            ShortArray(frames) {
                var sum = 0
                for (c in 0 until channels) {
                    sum += rawBuffer.short.toInt()
                }
                (sum / channels).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        return PcmAudioData(samplesMono = mono, sampleRate = sampleRate)
    }

    /**
     * Streams a 16-bit PCM WAV file directly from disk into a mono [ShortArray], skipping
     * non-data chunks without reading them into RAM so long recaps cut peak heap usage roughly in half.
     */
    fun readWavPcmFromFile(file: File): PcmAudioData {
        require(file.exists() && file.length() >= 44L) { "Invalid WAV file: ${file.name}" }
        var sampleRate = TARGET_SAMPLE_RATE
        var channels = 1
        var bitsPerSample = 16
        var mono: ShortArray? = null

        java.io.BufferedInputStream(java.io.FileInputStream(file), 64 * 1024).use { input ->
            fun readExact(target: ByteArray, offset: Int = 0, len: Int = target.size): Boolean {
                var readTotal = 0
                while (readTotal < len) {
                    val n = input.read(target, offset + readTotal, len - readTotal)
                    if (n < 0) return false
                    readTotal += n
                }
                return true
            }

            fun skipFully(bytes: Long) {
                var remaining = bytes
                while (remaining > 0L) {
                    val skipped = input.skip(remaining)
                    if (skipped > 0L) {
                        remaining -= skipped
                    } else {
                        if (input.read() < 0) break
                        remaining -= 1L
                    }
                }
            }

            val riffHeader = ByteArray(12)
            require(readExact(riffHeader)) { "Truncated WAV header" }
            val headerBuf = ByteBuffer.wrap(riffHeader).order(ByteOrder.LITTLE_ENDIAN)
            val riff = ByteArray(4).also { headerBuf.get(it) }
            require(String(riff, Charsets.US_ASCII) == "RIFF") { "Missing RIFF header" }
            headerBuf.int // file size
            val wave = ByteArray(4).also { headerBuf.get(it) }
            require(String(wave, Charsets.US_ASCII) == "WAVE") { "Missing WAVE signature" }

            val chunkHeader = ByteArray(8)
            val ioBuf = ByteArray(64 * 1024)
            while (readExact(chunkHeader)) {
                val cb = ByteBuffer.wrap(chunkHeader).order(ByteOrder.LITTLE_ENDIAN)
                val chunkId = String(ByteArray(4).also { cb.get(it) }, Charsets.US_ASCII)
                val chunkSize = cb.int.toLong() and 0xFFFFFFFFL

                when (chunkId) {
                    "fmt " -> {
                        if (chunkSize >= 16L) {
                            val fmtBytes = ByteArray(16)
                            require(readExact(fmtBytes)) { "Truncated fmt chunk" }
                            val fb = ByteBuffer.wrap(fmtBytes).order(ByteOrder.LITTLE_ENDIAN)
                            val audioFormat = fb.short.toInt() and 0xFFFF
                            require(audioFormat == 1) { "Only uncompressed PCM WAV is supported (format=$audioFormat)" }
                            channels = (fb.short.toInt() and 0xFFFF).coerceAtLeast(1)
                            sampleRate = fb.int.coerceAtLeast(8_000)
                            fb.int // byteRate
                            fb.short // blockAlign
                            bitsPerSample = (fb.short.toInt() and 0xFFFF).coerceAtLeast(8)
                            if (chunkSize > 16L) skipFully(chunkSize - 16L)
                        } else {
                            skipFully(chunkSize)
                        }
                    }
                    "data" -> {
                        require(bitsPerSample == 16) { "Only 16-bit PCM WAV is supported (bits=$bitsPerSample)" }
                        val frameBytes = 2L * channels
                        val totalFrames = (chunkSize / frameBytes).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                        val out = ShortArray(totalFrames)
                        var outIdx = 0
                        var leftover = 0
                        var remaining = chunkSize
                        while (remaining > 0L && outIdx < totalFrames) {
                            val maxRead = remaining.coerceAtMost((ioBuf.size - leftover).toLong()).toInt()
                            val n = input.read(ioBuf, leftover, maxRead)
                            if (n < 0) break
                            remaining -= n.toLong()
                            val available = leftover + n
                            val framesHere = (available / (2 * channels))
                            val bytesUsed = framesHere * 2 * channels
                            var pos = 0
                            if (channels == 1) {
                                var f = 0
                                while (f < framesHere && outIdx < totalFrames) {
                                    val lo = ioBuf[pos].toInt() and 0xFF
                                    val hi = ioBuf[pos + 1].toInt()
                                    out[outIdx++] = ((hi shl 8) or lo).toShort()
                                    pos += 2
                                    f++
                                }
                            } else {
                                var f = 0
                                while (f < framesHere && outIdx < totalFrames) {
                                    var sum = 0
                                    for (c in 0 until channels) {
                                        val lo = ioBuf[pos].toInt() and 0xFF
                                        val hi = ioBuf[pos + 1].toInt()
                                        sum += ((hi shl 8) or lo).toShort().toInt()
                                        pos += 2
                                    }
                                    out[outIdx++] = (sum / channels)
                                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                                        .toShort()
                                    f++
                                }
                            }
                            leftover = available - bytesUsed
                            if (leftover > 0) {
                                System.arraycopy(ioBuf, bytesUsed, ioBuf, 0, leftover)
                            }
                        }
                        if (remaining > 0L) skipFully(remaining)
                        mono = if (outIdx == out.size) out else out.copyOf(outIdx)
                    }
                    else -> {
                        skipFully(chunkSize)
                    }
                }
                if ((chunkSize and 1L) == 1L) {
                    input.read()
                }
            }
        }

        require(bitsPerSample == 16) { "Only 16-bit PCM WAV is supported (bits=$bitsPerSample)" }
        return PcmAudioData(samplesMono = mono ?: ShortArray(0), sampleRate = sampleRate)
    }

    /**
     * Reads WAV duration from the RIFF header & chunk sizes in O(1) memory without loading PCM samples.
     */
    fun readWavDurationMs(file: File): Long? {
        if (!file.exists() || file.length() < 44L) return null
        return runCatching {
            var sampleRate = 0
            var channels = 0
            var bitsPerSample = 0
            var dataBytes = -1L

            java.io.BufferedInputStream(java.io.FileInputStream(file), 4 * 1024).use { input ->
                fun readExact(target: ByteArray): Boolean {
                    var readTotal = 0
                    while (readTotal < target.size) {
                        val n = input.read(target, readTotal, target.size - readTotal)
                        if (n < 0) return false
                        readTotal += n
                    }
                    return true
                }

                fun skipFully(bytes: Long) {
                    var remaining = bytes
                    while (remaining > 0L) {
                        val skipped = input.skip(remaining)
                        if (skipped > 0L) {
                            remaining -= skipped
                        } else {
                            if (input.read() < 0) break
                            remaining -= 1L
                        }
                    }
                }

                val riffHeader = ByteArray(12)
                if (!readExact(riffHeader)) return@runCatching null
                val hb = ByteBuffer.wrap(riffHeader).order(ByteOrder.LITTLE_ENDIAN)
                val riff = ByteArray(4).also { hb.get(it) }
                if (String(riff, Charsets.US_ASCII) != "RIFF") return@runCatching null
                hb.int
                val wave = ByteArray(4).also { hb.get(it) }
                if (String(wave, Charsets.US_ASCII) != "WAVE") return@runCatching null

                val chunkHeader = ByteArray(8)
                while (readExact(chunkHeader)) {
                    val cb = ByteBuffer.wrap(chunkHeader).order(ByteOrder.LITTLE_ENDIAN)
                    val chunkId = String(ByteArray(4).also { cb.get(it) }, Charsets.US_ASCII)
                    val chunkSize = cb.int.toLong() and 0xFFFFFFFFL
                    when (chunkId) {
                        "fmt " -> {
                            if (chunkSize >= 16L) {
                                val fmt = ByteArray(16)
                                if (!readExact(fmt)) return@runCatching null
                                val fb = ByteBuffer.wrap(fmt).order(ByteOrder.LITTLE_ENDIAN)
                                val audioFormat = fb.short.toInt() and 0xFFFF
                                if (audioFormat != 1) return@runCatching null
                                channels = (fb.short.toInt() and 0xFFFF).coerceAtLeast(1)
                                sampleRate = fb.int.coerceAtLeast(1)
                                fb.int // byteRate
                                fb.short // blockAlign
                                bitsPerSample = (fb.short.toInt() and 0xFFFF).coerceAtLeast(8)
                                if (chunkSize > 16L) skipFully(chunkSize - 16L)
                            } else {
                                skipFully(chunkSize)
                            }
                        }
                        "data" -> {
                            dataBytes = chunkSize
                            break
                        }
                        else -> skipFully(chunkSize)
                    }
                    if ((chunkSize and 1L) == 1L) {
                        input.read()
                    }
                }
            }

            if (sampleRate <= 0 || channels <= 0 || bitsPerSample <= 0 || dataBytes < 0L) {
                null
            } else {
                val bytesPerFrame = channels.toLong() * (bitsPerSample / 8).coerceAtLeast(1).toLong()
                val totalFrames = dataBytes / bytesPerFrame
                (totalFrames * 1000L) / sampleRate.toLong()
            }
        }.getOrNull()
    }

    fun writeWavFile(
        file: File,
        monoSamples: ShortArray,
        sampleRate: Int = TARGET_SAMPLE_RATE,
    ) {
        val dataBytes = monoSamples.size * 2
        val totalSize = 36 + dataBytes
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM fmt chunk size
            putShort(1) // PCM format
            putShort(1) // mono
            putInt(sampleRate)
            putInt(sampleRate * 2) // byteRate
            putShort(2) // blockAlign
            putShort(16) // bitsPerSample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes)
        }.array()

        val pcmBuffer = ByteBuffer.allocate(dataBytes).order(ByteOrder.LITTLE_ENDIAN)
        monoSamples.forEach { pcmBuffer.putShort(it) }

        file.parentFile?.mkdirs()
        FileOutputStream(file).use { out ->
            out.write(header)
            out.write(pcmBuffer.array())
            out.flush()
        }
    }

    fun writeWavPcmBytes(
        file: File,
        pcmLeBytes: ByteArray,
        sampleRate: Int = TARGET_SAMPLE_RATE,
    ) {
        val dataBytes = pcmLeBytes.size
        val totalSize = 36 + dataBytes
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes)
        }.array()

        file.parentFile?.mkdirs()
        FileOutputStream(file).use { out ->
            out.write(header)
            out.write(pcmLeBytes)
            out.flush()
        }
    }

    data class WavConcatResult(
        val totalSamples: Long,
        val sampleRate: Int,
    )

    /**
     * Streams multiple WAV segment files into a single mono 16-bit PCM WAV file on disk,
     * resampling individual segments only if needed and patching the 44-byte RIFF header at the end
     * so multi-minute recaps never exhaust heap RAM.
     */
    fun concatenateMonoWavFiles(
        wavFiles: List<File>,
        pauseMs: Int = 200,
        targetSampleRate: Int? = null,
        outWavFile: File,
    ): WavConcatResult {
        require(wavFiles.isNotEmpty()) { "wavFiles cannot be empty" }
        var resolvedRate = targetSampleRate
        var totalSamplesWritten = 0L
        outWavFile.parentFile?.mkdirs()

        val placeholderHeader = ByteArray(44)
        var dataBytesWritten = 0L

        java.io.BufferedOutputStream(FileOutputStream(outWavFile), 32 * 1024).use { out ->
            out.write(placeholderHeader)

            for ((idx, wavFile) in wavFiles.withIndex()) {
                val parsed = readWavPcmFromFile(wavFile)
                val segRate = resolvedRate ?: parsed.sampleRate.also { resolvedRate = it }
                val mono = if (parsed.sampleRate != segRate) {
                    resampleAndTimeScaleMono(
                        samples = parsed.samplesMono,
                        srcRate = parsed.sampleRate,
                        dstRate = segRate,
                        speedFactor = 1.0f,
                    )
                } else {
                    parsed.samplesMono
                }

                if (mono.isNotEmpty()) {
                    val buf = ByteArray(mono.size * 2)
                    for (i in mono.indices) {
                        val s = mono[i].toInt()
                        buf[i * 2] = (s and 0xFF).toByte()
                        buf[i * 2 + 1] = ((s ushr 8) and 0xFF).toByte()
                    }
                    out.write(buf)
                    dataBytesWritten += buf.size
                    totalSamplesWritten += mono.size
                }

                if (pauseMs > 0 && idx < wavFiles.lastIndex) {
                    val pauseSamples = ((segRate * pauseMs.toLong()) / 1000L).toInt().coerceAtLeast(0)
                    if (pauseSamples > 0) {
                        val pauseBytes = ByteArray(pauseSamples * 2)
                        out.write(pauseBytes)
                        dataBytesWritten += pauseBytes.size
                        totalSamplesWritten += pauseSamples
                    }
                }
            }
            out.flush()
        }

        val finalRate = resolvedRate ?: TARGET_SAMPLE_RATE
        val safeDataSize = dataBytesWritten.coerceAtMost(Int.MAX_VALUE.toLong() - 36L).toInt()
        val finalHeader = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + safeDataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(finalRate)
            putInt(finalRate * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(safeDataSize)
        }.array()

        java.io.RandomAccessFile(outWavFile, "rw").use { raf ->
            raf.seek(0L)
            raf.write(finalHeader)
        }
        return WavConcatResult(totalSamples = totalSamplesWritten, sampleRate = finalRate)
    }

    /**
     * Streams per-cue WAV files into a single uniform-rate mono 16-bit PCM WAV aligned to
     * each cue's `.srt` start timestamp with silence padding. Same-timestamp cues are placed
     * sequentially with a short breathing gap so dialogue never talks over itself.
     */
    fun buildSrtAlignedVoiceTrackFromWavFiles(
        entries: List<Pair<SrtCue, File>>,
        totalDurationMs: Long = 0L,
        targetSampleRate: Int = 24_000,
        overlapGapMs: Int = 60,
        outWavFile: File,
    ): WavConcatResult {
        require(entries.isNotEmpty()) { "entries cannot be empty" }
        val safeRate = targetSampleRate.coerceAtLeast(8_000)
        val sorted = entries.sortedWith(compareBy<Pair<SrtCue, File>>({ it.first.startMs.coerceAtLeast(0L) }, { it.first.index }))
        val fadeSamples = (safeRate * 0.010).roundToInt().coerceAtLeast(1)
        val overlapGapSamples = ((safeRate * overlapGapMs.toLong()) / 1000L).coerceAtLeast(0L)
        val silenceChunk = ByteArray(16 * 1024) // 8192 mono 16-bit samples

        outWavFile.parentFile?.mkdirs()
        var cursorSamples = 0L
        var dataBytesWritten = 0L

        fun writeSilence(out: java.io.OutputStream, sampleCount: Long) {
            var remainingBytes = sampleCount * 2L
            while (remainingBytes > 0L) {
                val toWrite = remainingBytes.coerceAtMost(silenceChunk.size.toLong()).toInt()
                out.write(silenceChunk, 0, toWrite)
                remainingBytes -= toWrite
            }
            cursorSamples += sampleCount
            dataBytesWritten += sampleCount * 2L
        }

        java.io.BufferedOutputStream(FileOutputStream(outWavFile), 32 * 1024).use { out ->
            out.write(ByteArray(44)) // placeholder RIFF header

            for ((idx, pair) in sorted.withIndex()) {
                val (cue, wavFile) = pair
                if (!wavFile.exists() || wavFile.length() <= 44L) continue
                val parsed = readWavPcmFromFile(wavFile)
                val mono = if (parsed.sampleRate != safeRate) {
                    resampleAndTimeScaleMono(
                        samples = parsed.samplesMono,
                        srcRate = parsed.sampleRate,
                        dstRate = safeRate,
                        speedFactor = 1.0f,
                    )
                } else {
                    parsed.samplesMono
                }
                if (mono.isEmpty()) continue

                val desiredStartSample = ((cue.startMs.coerceAtLeast(0L) * safeRate.toLong()) / 1000L)
                if (desiredStartSample > cursorSamples) {
                    writeSilence(out, desiredStartSample - cursorSamples)
                } else if (idx > 0 && overlapGapSamples > 0L && cursorSamples > 0L) {
                    writeSilence(out, overlapGapSamples)
                }

                val buf = ByteArray(mono.size * 2)
                for (i in mono.indices) {
                    var gain = 1.0
                    if (i < fadeSamples) {
                        gain = i.toDouble() / fadeSamples
                    } else if (i >= mono.size - fadeSamples) {
                        gain = (mono.size - 1 - i).coerceAtLeast(0).toDouble() / fadeSamples
                    }
                    val s = (mono[i] * gain).roundToInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    buf[i * 2] = (s and 0xFF).toByte()
                    buf[i * 2 + 1] = ((s ushr 8) and 0xFF).toByte()
                }
                out.write(buf)
                cursorSamples += mono.size
                dataBytesWritten += buf.size
            }

            val maxCueEndMs = sorted.maxOfOrNull { it.first.endMs.coerceAtLeast(0L) } ?: 0L
            val finalTargetMs = maxOf(totalDurationMs.coerceAtLeast(0L), maxCueEndMs)
            val finalTargetSamples = (finalTargetMs * safeRate.toLong()) / 1000L
            if (finalTargetSamples > cursorSamples) {
                writeSilence(out, finalTargetSamples - cursorSamples)
            }
            out.flush()
        }

        val safeDataSize = dataBytesWritten.coerceAtMost(Int.MAX_VALUE.toLong() - 36L).toInt()
        val finalHeader = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + safeDataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(safeRate)
            putInt(safeRate * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(safeDataSize)
        }.array()

        java.io.RandomAccessFile(outWavFile, "rw").use { raf ->
            raf.seek(0L)
            raf.write(finalHeader)
        }
        return WavConcatResult(totalSamples = cursorSamples, sampleRate = safeRate)
    }

    private fun catmullRomSample(samples: ShortArray, pos: Double): Double {
        val last = samples.lastIndex
        val i1 = pos.toInt().coerceIn(0, last)
        val t = (pos - i1).coerceIn(0.0, 1.0)
        val p0 = samples[(i1 - 1).coerceIn(0, last)].toDouble()
        val p1 = samples[i1].toDouble()
        val p2 = samples[(i1 + 1).coerceIn(0, last)].toDouble()
        val p3 = samples[(i1 + 2).coerceIn(0, last)].toDouble()
        val t2 = t * t
        val t3 = t2 * t
        return 0.5 * (
            (2.0 * p1) +
                (-p0 + p2) * t +
                (2.0 * p0 - 5.0 * p1 + 4.0 * p2 - p3) * t2 +
                (-p0 + 3.0 * p1 - 3.0 * p2 + p3) * t3
            )
    }

    /**
     * Converts sample rate and applies playback speed time-scaling via 4-point Catmull-Rom cubic interpolation
     * to prevent high-frequency aliasing or robotic shimmer.
     */
    fun resampleAndTimeScaleMono(
        samples: ShortArray,
        srcRate: Int,
        dstRate: Int,
        speedFactor: Float,
    ): ShortArray {
        if (samples.isEmpty()) return ShortArray(0)
        val safeRateRatio = dstRate.toDouble() / max(1, srcRate).toDouble()
        val safeSpeed = speedFactor.coerceIn(0.5f, 2.0f).toDouble()
        val effectiveScale = safeRateRatio / safeSpeed
        val outLength = max(1, (samples.size * effectiveScale).roundToInt())

        val step = (samples.size - 1).toDouble() / max(1, outLength - 1).toDouble()
        return ShortArray(outLength) { idx ->
            catmullRomSample(samples, idx * step)
                .roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    /**
     * Smooth WSOLA + 4-point cubic pitch shifter that adjusts vocal pitch by [pitchFactor]
     * while preserving exact input duration and smooth vocal vowel formants for human-like speech.
     */
    fun pitchShiftPreserveDurationMono(
        samples: ShortArray,
        sampleRate: Int,
        pitchFactor: Float,
    ): ShortArray {
        if (samples.size < 256 || abs(pitchFactor - 1.0f) < 0.015f) {
            return samples.copyOf()
        }
        val clampedPitch = pitchFactor.coerceIn(0.55f, 1.42f).toDouble()
        val safeSr = sampleRate.coerceIn(8_000, 96_000)

        // Step 1: Smooth 50%-overlap 36ms Hann WSOLA so intermediate duration = N * pitchFactor
        val rawWin = (safeSr * 0.036).roundToInt().coerceIn(256, min(2048, samples.size))
        val winSize = (rawWin / 2) * 2
        val halfWin = max(1, winSize / 2)
        if (samples.size <= winSize + 4) {
            return samples.copyOf()
        }

        val hann = DoubleArray(winSize) { k ->
            0.5 * (1.0 - cos((2.0 * PI * k) / winSize))
        }
        val searchRadius = (safeSr * 0.014).roundToInt().coerceIn(32, halfWin)
        val synthesisHop = halfWin
        val analysisHop = synthesisHop / clampedPitch

        val scaledLen = max(winSize, (samples.size * clampedPitch).roundToInt())
        val outAcc = DoubleArray(scaledLen + winSize)
        val weightAcc = DoubleArray(scaledLen + winSize)

        for (k in 0 until winSize) {
            outAcc[k] += samples[k].toDouble() * hann[k]
            weightAcc[k] += hann[k]
        }

        var outPos = synthesisHop
        var frameIdx = 1
        while (outPos < scaledLen) {
            val nominalSrc = (frameIdx * analysisHop).roundToInt()
            val maxStart = samples.size - winSize
            if (nominalSrc > maxStart) break

            val minCand = max(0, nominalSrc - searchRadius)
            val maxCand = min(maxStart, nominalSrc + searchRadius)
            var bestCand = nominalSrc.coerceIn(minCand, maxCand)
            var bestScore = Double.NEGATIVE_INFINITY

            // Normalized cross-correlation across overlap tail (stride 2)
            var cand = minCand
            while (cand <= maxCand) {
                var dot = 0.0
                var normOut = 0.0
                var normCand = 0.0
                var i = 0
                while (i < halfWin) {
                    val oVal = outAcc[outPos + i]
                    val cVal = samples[cand + i].toDouble()
                    dot += oVal * cVal
                    normOut += oVal * oVal
                    normCand += cVal * cVal
                    i += 2
                }
                val denom = sqrt(normOut * normCand) + 1e-6
                val score = dot / denom
                if (score > bestScore) {
                    bestScore = score
                    bestCand = cand
                }
                cand += 2
            }

            for (k in 0 until winSize) {
                outAcc[outPos + k] += samples[bestCand + k].toDouble() * hann[k]
                weightAcc[outPos + k] += hann[k]
            }
            outPos += synthesisHop
            frameIdx++
        }

        val timeScaled = ShortArray(scaledLen) { idx ->
            val w = weightAcc[idx]
            val v = if (w > 1e-6) outAcc[idx] / w else 0.0
            v.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }

        // Step 2: 4-point cubic resample back to exact original samples.size (zero linear-aliasing metallic sheen)
        val step = (timeScaled.size - 1).toDouble() / max(1, samples.size - 1).toDouble()
        return ShortArray(samples.size) { idx ->
            catmullRomSample(timeScaled, idx * step)
                .roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    /**
     * Shapes vocal timbre with sub-70Hz DC/rumble cleanup, natural chest warmth (~190Hz),
     * and crisp speech presence (~2.8kHz) while preserving human clarity and headroom.
     */
    fun shapeVoiceTimbreMono(
        samples: ShortArray,
        sampleRate: Int,
        warmthDb: Float = 0.0f,
        clarityDb: Float = 0.0f,
        isMaleTarget: Boolean = false,
    ): ShortArray {
        if (samples.isEmpty()) return ShortArray(0)
        val clampedWarmth = warmthDb.coerceIn(-5.0f, 6.0f)
        val clampedClarity = clarityDb.coerceIn(-5.0f, 6.0f)
        if (!isMaleTarget && abs(clampedWarmth) < 0.25f && abs(clampedClarity) < 0.25f) {
            return samples.copyOf()
        }

        val sr = sampleRate.coerceIn(8_000, 96_000).toDouble()
        val rumbleCutoff = 70.0
        val lowCutoff = 195.0
        val highCutoff = 2_800.0
        val rumbleAlpha = (2.0 * PI * rumbleCutoff) / (2.0 * PI * rumbleCutoff + sr)
        val lowAlpha = (2.0 * PI * lowCutoff) / (2.0 * PI * lowCutoff + sr)
        val highAlpha = (2.0 * PI * highCutoff) / (2.0 * PI * highCutoff + sr)

        val lowGain = java.lang.Math.pow(10.0, clampedWarmth / 20.0) - 1.0
        val effectiveHighDb = if (isMaleTarget) (clampedClarity + 0.35f).coerceAtMost(6.0f) else clampedClarity
        val highGain = java.lang.Math.pow(10.0, effectiveHighDb / 20.0) - 1.0

        var rumbleState = 0.0
        var lowState = 0.0
        var highLowpassState = 0.0
        val floatOut = DoubleArray(samples.size)
        var peak = 1.0

        for (i in samples.indices) {
            val raw = samples[i].toDouble()
            rumbleState += rumbleAlpha * (raw - rumbleState)
            val x = raw - rumbleState
            lowState += lowAlpha * (x - lowState)
            highLowpassState += highAlpha * (x - highLowpassState)
            val highBand = x - highLowpassState
            val shaped = x + (lowState * lowGain) + (highBand * highGain)
            floatOut[i] = shaped
            val a = abs(shaped)
            if (a > peak) peak = a
        }

        val normScale = if (peak > 31_000.0) 31_000.0 / peak else 1.0
        return ShortArray(samples.size) { i ->
            (floatOut[i] * normScale).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    private data class PeakingBand(
        val freqHz: Double,
        val q: Double,
        val gainDb: Float,
    )

    private class BiquadFilter(
        private val b0: Double,
        private val b1: Double,
        private val b2: Double,
        private val a1: Double,
        private val a2: Double,
    ) {
        private var z1 = 0.0
        private var z2 = 0.0

        fun process(x: Double): Double {
            val y = b0 * x + z1
            z1 = b1 * x - a1 * y + z2
            z2 = b2 * x - a2 * y
            return y
        }

        companion object {
            fun peaking(sampleRate: Double, freqHz: Double, q: Double, gainDb: Double): BiquadFilter {
                val safeFreq = freqHz.coerceIn(40.0, sampleRate * 0.44)
                val safeQ = q.coerceIn(0.4, 4.0)
                val a = 10.0.pow(gainDb / 40.0)
                val w0 = 2.0 * PI * safeFreq / sampleRate
                val alpha = sin(w0) / (2.0 * safeQ)
                val cosW0 = cos(w0)

                val b0 = 1.0 + alpha * a
                val b1 = -2.0 * cosW0
                val b2 = 1.0 - alpha * a
                val a0 = 1.0 + alpha / a
                val a1 = -2.0 * cosW0
                val a2 = 1.0 - alpha / a

                return BiquadFilter(
                    b0 = b0 / a0,
                    b1 = b1 / a0,
                    b2 = b2 / a0,
                    a1 = a1 / a0,
                    a2 = a2 / a0,
                )
            }

            fun highPass(sampleRate: Double, freqHz: Double, q: Double = 0.7071): BiquadFilter {
                val safeFreq = freqHz.coerceIn(30.0, sampleRate * 0.40)
                val safeQ = q.coerceIn(0.4, 2.0)
                val w0 = 2.0 * PI * safeFreq / sampleRate
                val cosW0 = cos(w0)
                val alpha = sin(w0) / (2.0 * safeQ)

                val b0 = (1.0 + cosW0) * 0.5
                val b1 = -(1.0 + cosW0)
                val b2 = (1.0 + cosW0) * 0.5
                val a0 = 1.0 + alpha
                val a1 = -2.0 * cosW0
                val a2 = 1.0 - alpha

                return BiquadFilter(
                    b0 = b0 / a0,
                    b1 = b1 / a0,
                    b2 = b2 / a0,
                    a1 = a1 / a0,
                    a2 = a2 / a0,
                )
            }

            fun highShelf(sampleRate: Double, freqHz: Double, gainDb: Double): BiquadFilter {
                val safeFreq = freqHz.coerceIn(1_200.0, sampleRate * 0.42)
                val a = 10.0.pow(gainDb / 40.0)
                val sqrtA = sqrt(a)
                val w0 = 2.0 * PI * safeFreq / sampleRate
                val cosW0 = cos(w0)
                // Butterworth shelf slope S = 1.0 for smooth, musical air without ringing
                val alpha = sin(w0) * 0.7071067811865476

                val b0 = a * ((a + 1.0) + (a - 1.0) * cosW0 + 2.0 * sqrtA * alpha)
                val b1 = -2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0)
                val b2 = a * ((a + 1.0) + (a - 1.0) * cosW0 - 2.0 * sqrtA * alpha)
                val a0 = (a + 1.0) - (a - 1.0) * cosW0 + 2.0 * sqrtA * alpha
                val a1 = 2.0 * ((a - 1.0) - (a + 1.0) * cosW0)
                val a2 = (a + 1.0) - (a - 1.0) * cosW0 - 2.0 * sqrtA * alpha

                return BiquadFilter(
                    b0 = b0 / a0,
                    b1 = b1 / a0,
                    b2 = b2 / a0,
                    a1 = a1 / a0,
                    a2 = a2 / a0,
                )
            }
        }
    }

    /**
     * Shapes vocal formant resonances & character tone using cascaded RBJ 2nd-order biquad filters
     * on top of [shapeVoiceTimbreMono], making every Burmese voice persona distinctly recognizable
     * (deep trailer bass, dark thriller, mature elder, cozy storyteller, sweet girl, crisp news, etc.).
     */
    fun shapeVoiceCharacterMono(
        samples: ShortArray,
        sampleRate: Int,
        characterStyle: VoiceCharacterStyle,
        warmthDb: Float = 0.0f,
        clarityDb: Float = 0.0f,
        isMaleTarget: Boolean = false,
    ): ShortArray {
        if (samples.isEmpty()) return ShortArray(0)
        val baseTimbre = shapeVoiceTimbreMono(
            samples = samples,
            sampleRate = sampleRate,
            warmthDb = warmthDb,
            clarityDb = clarityDb,
            isMaleTarget = isMaleTarget,
        )
        if (characterStyle == VoiceCharacterStyle.NEUTRAL) {
            return baseTimbre
        }

        val bands: List<PeakingBand> = when (characterStyle) {
            VoiceCharacterStyle.NEUTRAL -> emptyList()
            VoiceCharacterStyle.STORY_WARM -> listOf(
                PeakingBand(175.0, 0.85, 3.4f),
                PeakingBand(1_350.0, 1.1, -1.6f),
                PeakingBand(3_250.0, 1.0, 1.6f),
                PeakingBand(4_800.0, 0.9, -1.2f),
            )
            VoiceCharacterStyle.CINEMA_BASS -> listOf(
                PeakingBand(130.0, 0.85, 4.4f),
                PeakingBand(460.0, 1.2, -2.6f),
                PeakingBand(2_650.0, 1.0, 2.5f),
                PeakingBand(5_400.0, 0.9, -1.0f),
            )
            VoiceCharacterStyle.VILLAIN_DARK -> listOf(
                PeakingBand(115.0, 0.85, 4.2f),
                PeakingBand(920.0, 1.5, 3.2f),
                PeakingBand(3_100.0, 1.0, 1.4f),
                PeakingBand(4_500.0, 0.95, -1.8f),
            )
            VoiceCharacterStyle.ELDER_WARM -> listOf(
                PeakingBand(95.0, 0.8, -2.8f),
                PeakingBand(380.0, 1.25, 3.8f),
                PeakingBand(2_650.0, 1.0, 1.4f),
                PeakingBand(4_200.0, 0.9, -1.5f),
            )
            VoiceCharacterStyle.YOUTH_HERO -> listOf(
                PeakingBand(145.0, 0.85, -2.4f),
                PeakingBand(1_900.0, 1.1, 3.6f),
                PeakingBand(4_400.0, 1.0, 2.8f),
            )
            VoiceCharacterStyle.NEWS_CRISP -> listOf(
                PeakingBand(135.0, 0.85, -3.2f),
                PeakingBand(2_750.0, 1.2, 4.2f),
                PeakingBand(5_200.0, 1.0, 2.6f),
            )
            VoiceCharacterStyle.SWEET_BRIGHT -> listOf(
                PeakingBand(180.0, 0.9, -1.6f),
                PeakingBand(2_250.0, 1.15, 3.4f),
                PeakingBand(5_400.0, 1.0, 3.2f),
            )
            VoiceCharacterStyle.DRAMA_SOUL -> listOf(
                PeakingBand(245.0, 0.95, 3.4f),
                PeakingBand(2_050.0, 1.0, -2.2f),
                PeakingBand(3_400.0, 1.0, 1.3f),
                PeakingBand(4_800.0, 0.9, -1.2f),
            )
            VoiceCharacterStyle.LIVELY_POP -> listOf(
                PeakingBand(300.0, 1.1, -2.0f),
                PeakingBand(2_950.0, 1.05, 4.0f),
                PeakingBand(5_800.0, 1.0, 3.4f),
            )
        }

        val sr = sampleRate.coerceIn(8_000, 96_000).toDouble()
        val filters = bands.map { band ->
            BiquadFilter.peaking(sr, band.freqHz, band.q, band.gainDb.toDouble())
        }
        val addSoftGrit = (characterStyle == VoiceCharacterStyle.VILLAIN_DARK)
        val buffer = DoubleArray(baseTimbre.size)
        var peak = 1.0

        for (i in baseTimbre.indices) {
            var x = baseTimbre[i].toDouble() / 32768.0
            for (f in filters) {
                x = f.process(x)
            }
            if (addSoftGrit) {
                x = tanh(x * 1.22) * 0.90
            }
            val scaled = x * 32768.0
            buffer[i] = scaled
            val mag = abs(scaled)
            if (mag > peak) peak = mag
        }

        val normScale = if (peak > 31_000.0) 31_000.0 / peak else 1.0
        return ShortArray(buffer.size) { i ->
            (buffer[i] * normScale).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    /**
     * Places each synced voice-over segment onto a single timeline buffer aligned with `.srt` cues.
     * Applies smooth fade-in/out edges and hard-caps segment duration inside its synced cue window.
     */
    fun buildSyncedVoiceTrack(
        totalDurationMs: Long,
        sampleRate: Int,
        segmentBuffers: List<Pair<SyncedSegmentPlan, ShortArray>>,
    ): ShortArray {
        val totalSamples = max(1, AvSyncClock.msToSampleIndex(totalDurationMs, sampleRate))
        val output = IntArray(totalSamples)
        val fadeSamples = (sampleRate * 0.025).roundToInt().coerceAtLeast(1)

        segmentBuffers.forEach { (plan, rawSegment) ->
            if (rawSegment.isEmpty()) return@forEach
            val startSample = AvSyncClock.msToSampleIndex(plan.syncedStartMs, sampleRate).coerceIn(0, totalSamples - 1)
            val slotEndSample = AvSyncClock.msToSampleIndex(plan.syncedEndMs, sampleRate).coerceIn(startSample + 1, totalSamples)
            val maxWriteSamples = min(rawSegment.size, slotEndSample - startSample)

            for (i in 0 until maxWriteSamples) {
                var gain = 1.0
                if (i < fadeSamples) {
                    gain = i.toDouble() / fadeSamples
                } else if (i >= maxWriteSamples - fadeSamples) {
                    val remaining = (maxWriteSamples - 1 - i).coerceAtLeast(0)
                    gain = remaining.toDouble() / fadeSamples
                }
                val dstIdx = startSample + i
                output[dstIdx] += (rawSegment[i] * gain).roundToInt()
            }
        }

        return ShortArray(totalSamples) { i ->
            output[i].coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    /**
     * Mixes the original video's mono PCM audio with the synced Burmese voice-over track.
     * Applies smooth raised-cosine transitions over [AudioVideoSyncConfig.envelopeFadeMs] between
     * [AudioVideoSyncConfig.duckedOriginalGain] during speech and [AudioVideoSyncConfig.backgroundBoostGain]
     * during silent gaps and through the end of the video.
     */
    fun mixWithDucking(
        originalMonoPcm: ShortArray?,
        voiceOverMonoPcm: ShortArray,
        sampleRate: Int,
        activeWindowsMs: List<LongRange>,
        config: AudioVideoSyncConfig,
    ): ShortArray {
        val outLen = max(originalMonoPcm?.size ?: 0, voiceOverMonoPcm.size).coerceAtLeast(1)
        val env = config.toOriginalAudioEnvelopeConfig()
        val rampSamples = ((env.fadeTransitionMs.coerceIn(60L, 1_500L) / 1000.0) * sampleRate)
            .roundToInt()
            .coerceAtLeast(1)

        val nonSpeechGain = when {
            !env.duckOriginalAudio && env.backgroundBoostEnabled -> env.backgroundBoostGain.coerceIn(0f, 1.5f)
            !env.duckOriginalAudio && !env.backgroundBoostEnabled -> config.originalAudioGain.coerceIn(0f, 1.5f)
            env.backgroundBoostEnabled -> env.backgroundBoostGain.coerceIn(0f, 1.5f)
            else -> env.duckedOriginalGain.coerceIn(0f, 1.0f)
        }
        val speechGain = if (env.duckOriginalAudio) {
            min(env.duckedOriginalGain.coerceIn(0f, 1.0f), nonSpeechGain)
        } else {
            nonSpeechGain
        }
        val voiceGain = config.voiceOverGain.coerceIn(0f, 1.5f)

        val mergedWindows = BgmMixerEngine.mergeAndPadWindows(activeWindowsMs, padMs = 0L)
        val windowSamples = mergedWindows.map { range ->
            val s = ((range.first / 1000.0) * sampleRate).roundToInt().coerceIn(0, outLen)
            val e = ((range.last / 1000.0) * sampleRate).roundToInt().coerceIn(s, outLen)
            s..e
        }

        val processedOriginalPcm = BgmMixerEngine.applyCopyrightSafeAudioShift(
            pcm = originalMonoPcm,
            sampleRate = sampleRate,
            pitchFactor = env.originalPitchShift,
            antiFingerprintEq = env.antiFingerprintEqEnabled,
        )

        return ShortArray(outLen) { idx ->
            val origSample = if (processedOriginalPcm != null && idx < processedOriginalPcm.size) {
                processedOriginalPcm[idx].toFloat()
            } else {
                0f
            }
            val voiceSample = if (idx < voiceOverMonoPcm.size) {
                voiceOverMonoPcm[idx].toFloat()
            } else {
                0f
            }

            val origGain = if (!env.duckOriginalAudio || windowSamples.isEmpty() || nonSpeechGain == speechGain) {
                nonSpeechGain
            } else {
                BgmMixerEngine.computeSmoothDuckGain(
                    sampleIndex = idx,
                    windowSamples = windowSamples,
                    rampSamples = rampSamples,
                    baseGain = nonSpeechGain,
                    duckedGain = speechGain,
                )
            }

            val mixed = (origSample * origGain) + (voiceSample * voiceGain)
            mixed.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    /**
     * Studio Vocal Clarity EQ:
     * 1) Clean 80 Hz high-pass rumble cut so phone speakers never sound boomy or muddy.
     * 2) Gentle 285 Hz low-mid boxiness cut to unclutter nasal/low vowels.
     * 3) Subtle 1.45 kHz warmth-bridge polish for natural human pleasantness.
     * 4) Crisp 3.25 kHz presence/articulation boost so Burmese & English consonants pop cleanly.
     * 5) Silky 8.8 kHz condenser-mic air shelf (only on wideband >= 22.05 kHz streams).
     */
    fun applyStudioVocalClarityEqMono(
        samples: ShortArray,
        sampleRate: Int,
        strength: Float = 0.65f,
    ): ShortArray {
        val clamped = strength.coerceIn(0f, 1f)
        if (samples.size < 64 || clamped <= 0.02f) {
            return samples.copyOf()
        }
        val sr = sampleRate.coerceIn(8_000, 96_000).toDouble()
        val filters = buildList {
            add(BiquadFilter.highPass(sr, freqHz = 80.0, q = 0.7071))
            add(BiquadFilter.peaking(sr, freqHz = 285.0, q = 1.05, gainDb = -1.8 * clamped))
            add(BiquadFilter.peaking(sr, freqHz = 1_450.0, q = 1.20, gainDb = 0.65 * clamped))
            add(BiquadFilter.peaking(sr, freqHz = min(3_250.0, sr * 0.34), q = 0.95, gainDb = 2.65 * clamped))
            if (sr >= 22_050.0) {
                add(BiquadFilter.highShelf(sr, freqHz = min(8_800.0, sr * 0.38), gainDb = 1.45 * clamped))
            }
        }
        val buffer = DoubleArray(samples.size)
        var peak = 1.0
        for (i in samples.indices) {
            var x = samples[i].toDouble() / 32768.0
            for (f in filters) {
                x = f.process(x)
            }
            val scaled = x * 32768.0
            buffer[i] = scaled
            val mag = abs(scaled)
            if (mag > peak) peak = mag
        }
        val normScale = if (peak > 31_000.0) 31_000.0 / peak else 1.0
        return ShortArray(buffer.size) { i ->
            (buffer[i] * normScale).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    /**
     * Mode 3: Split-band Soft De-Esser (`5.15 kHz+`).
     * Smoothly attenuates harsh piercing sibilants ("စ / ဆ / ရှ / s / sh") dynamically while
     * leaving fundamental vocal vowels, chest warmth, and 3.2 kHz articulation intact.
     */
    fun applySoftDeEsserMono(
        samples: ShortArray,
        sampleRate: Int,
        strength: Float = 0.65f,
    ): ShortArray {
        val clampedStrength = strength.coerceIn(0f, 1f)
        if (samples.size < 64 || clampedStrength <= 0.02f) {
            return samples.copyOf()
        }

        val sr = sampleRate.coerceIn(8_000, 96_000).toDouble()
        // Complementary 2-stage crossover around 5.15 kHz preserves 3–4.5 kHz clarity while catching harsh sibilance
        val crossoverHz = min(5_150.0, sr * 0.36)
        val cascadedCutoffHz = crossoverHz * 1.55377
        val lpfAlpha = (2.0 * PI * cascadedCutoffHz) / (2.0 * PI * cascadedCutoffHz + sr)

        val bodyAttack = 1.0 - exp(-1.0 / max(1.0, sr * 0.012))
        val bodyRelease = 1.0 - exp(-1.0 / max(1.0, sr * 0.048))
        val sibAttack = 1.0 - exp(-1.0 / max(1.0, sr * 0.002))
        val sibRelease = 1.0 - exp(-1.0 / max(1.0, sr * 0.030))
        val gainAttack = 1.0 - exp(-1.0 / max(1.0, sr * 0.0018))
        val gainRelease = 1.0 - exp(-1.0 / max(1.0, sr * 0.036))

        val ratioTrigger = 0.50 - (0.22 * clampedStrength) // 0.50 .. 0.28
        val absThresh = 0.115 - (0.055 * clampedStrength)    // 0.115 .. 0.060
        val minBandGain = 1.0 - (0.68 * clampedStrength)     // max ~-10 dB cut at full strength
        val slope = 0.85 + (1.55 * clampedStrength)

        var lp1 = 0.0
        var lp2 = 0.0
        var bodyEnv = 0.0
        var sibEnv = 0.0
        var smoothGain = 1.0

        return ShortArray(samples.size) { i ->
            val x = samples[i].toDouble() / 32768.0
            lp1 += lpfAlpha * (x - lp1)
            lp2 += lpfAlpha * (lp1 - lp2)
            val lowMid = lp2
            val sibBand = x - lowMid

            val bodyMag = abs(lowMid)
            val sibMag = abs(sibBand)
            bodyEnv += (if (bodyMag > bodyEnv) bodyAttack else bodyRelease) * (bodyMag - bodyEnv)
            sibEnv += (if (sibMag > sibEnv) sibAttack else sibRelease) * (sibMag - sibEnv)

            val relExcess = if (sibEnv > 0.010) {
                sibEnv / max(bodyEnv * ratioTrigger, 0.008)
            } else {
                0.0
            }
            val absExcess = sibEnv / absThresh
            val excess = max(relExcess, absExcess)

            val targetGain = if (sibEnv > 0.012 && excess > 1.0) {
                (1.0 / (1.0 + (excess - 1.0) * slope)).coerceIn(minBandGain, 1.0)
            } else {
                1.0
            }
            val gAlpha = if (targetGain < smoothGain) gainAttack else gainRelease
            smoothGain += gAlpha * (targetGain - smoothGain)

            val outSample = (lowMid + (sibBand * smoothGain)) * 32768.0
            outSample.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    /**
     * Mode 2: Auto Loudness & Broadcast Voice Compressor.
     * Cleans sub-65Hz rumble, applies soft-knee RMS dynamic compression so trailing words stay
     * clearly audible over movie/BGM tracks, normalizes active speech RMS to broadcast volume,
     * and applies a smooth soft-ceiling limiter to prevent digital clipping.
     */
    fun applyVoiceCompressorAndNormalizeMono(
        samples: ShortArray,
        sampleRate: Int,
        strength: Float = 0.65f,
    ): ShortArray {
        val clampedStrength = strength.coerceIn(0f, 1f)
        if (samples.size < 64) return samples.copyOf()

        val sr = sampleRate.coerceIn(8_000, 96_000).toDouble()
        val dcCutoffHz = 78.0
        val dcAlpha = (2.0 * PI * dcCutoffHz) / (2.0 * PI * dcCutoffHz + sr)

        // Stage 1: Remove DC offset / sub-65Hz rumble & measure active speech RMS (ignoring silent pauses)
        val clean = DoubleArray(samples.size)
        var dcState = 0.0
        val blockLen = max(1, (sr * 0.020).roundToInt())
        var activeSqSum = 0.0
        var activeSampleCount = 0
        var overallSqSum = 0.0

        var idx = 0
        while (idx < samples.size) {
            val end = min(samples.size, idx + blockLen)
            var blockSq = 0.0
            for (k in idx until end) {
                val raw = samples[k].toDouble() / 32768.0
                dcState += dcAlpha * (raw - dcState)
                val x = raw - dcState
                clean[k] = x
                blockSq += x * x
            }
            val count = end - idx
            val blockRms = sqrt(blockSq / count)
            overallSqSum += blockSq
            if (blockRms > 0.008) {
                activeSqSum += blockSq
                activeSampleCount += count
            }
            idx = end
        }

        val overallRms = sqrt(overallSqSum / samples.size)
        val activeRms = if (activeSampleCount > 0) sqrt(activeSqSum / activeSampleCount) else overallRms
        if (activeRms < 0.002) {
            // Pure silence / noise floor — return clean high-passed audio without boosting hiss
            return ShortArray(samples.size) { i ->
                (clean[i] * 32768.0).roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
        }

        // Stage 2: Speech-gated Slow Auto-Leveler + Fast Soft-Knee Broadcast Compressor
        // Quiet spoken words smoothly ride up without boosting silent pauses; loud shouts compress smoothly down.
        val slowAttack = 1.0 - exp(-1.0 / max(1.0, sr * 0.110))
        val slowRelease = 1.0 - exp(-1.0 / max(1.0, sr * 0.160))
        val slowTargetRms = 0.16
        val maxAgcBoost = 2.0 + (2.0 * clampedStrength) // up to 3.5x..4.0x on quiet speech
        val minAgcCut = 0.30

        val threshDb = -20.0 + (1.0 - clampedStrength) * 5.0 // -15 dB .. -20 dB
        val kneeDb = 6.0
        val halfKnee = kneeDb * 0.5
        val ratio = 2.6 + (2.8 * clampedStrength) // 2.6:1 .. 5.4:1
        val invSlope = 1.0 - (1.0 / ratio)

        val rmsAttack = 1.0 - exp(-1.0 / max(1.0, sr * 0.008))
        val rmsRelease = 1.0 - exp(-1.0 / max(1.0, sr * 0.105))

        val compressed = DoubleArray(samples.size)
        var slowEnvSq = (activeRms * activeRms).coerceAtLeast(0.01 * 0.01)
        var fastEnvSq = 0.0
        for (i in clean.indices) {
            val rawX = clean[i]
            val rawSq = rawX * rawX
            // Gate slow RMS tracking so silent pauses never pull gain up into background hiss
            val rawMag = abs(rawX)
            if (rawMag > 0.012 || slowEnvSq > 0.0004) {
                val slowAlpha = if (rawSq > slowEnvSq) slowAttack else slowRelease
                slowEnvSq += slowAlpha * (rawSq - slowEnvSq)
            }
            val slowEnv = sqrt(max(slowEnvSq, 1e-8))
            val agcGain = if (slowEnv > 0.012) {
                (slowTargetRms / slowEnv).coerceIn(minAgcCut, maxAgcBoost)
            } else {
                1.0
            }

            val leveled = rawX * agcGain
            val leveledSq = leveled * leveled
            val fastAlpha = if (leveledSq > fastEnvSq) rmsAttack else rmsRelease
            fastEnvSq += fastAlpha * (leveledSq - fastEnvSq)
            val env = sqrt(max(fastEnvSq, 1e-12))
            val envDb = 20.0 * log10(env)

            val overDb = envDb - threshDb
            val grDb = when {
                overDb <= -halfKnee -> 0.0
                overDb >= halfKnee -> -overDb * invSlope
                else -> {
                    val delta = overDb + halfKnee
                    -(invSlope * delta * delta) / (2.0 * kneeDb)
                }
            }
            val compGain = 10.0.pow(grDb / 20.0)
            compressed[i] = leveled * compGain
        }

        // Stage 3: Active speech auto-loudness match to broadcast vocal target (~ -14.2 dBFS RMS)
        var compActiveSqSum = 0.0
        var compActiveCount = 0
        var compOverallSqSum = 0.0
        idx = 0
        while (idx < compressed.size) {
            val end = min(compressed.size, idx + blockLen)
            var blockSq = 0.0
            for (k in idx until end) {
                val v = compressed[k]
                blockSq += v * v
            }
            val count = end - idx
            val blockRms = sqrt(blockSq / count)
            compOverallSqSum += blockSq
            if (blockRms > 0.008) {
                compActiveSqSum += blockSq
                compActiveCount += count
            }
            idx = end
        }
        val compRms = if (compActiveCount > 0) {
            sqrt(compActiveSqSum / compActiveCount)
        } else {
            sqrt(compOverallSqSum / compressed.size)
        }
        val targetRms = 0.180 + (0.042 * clampedStrength) // ~0.207 at 0.65 strength
        val makeupGain = if (compRms > 1e-5) (targetRms / compRms).coerceIn(0.65, 2.8) else 1.0

        // Stage 4: Soft-knee ceiling limiter above 0.86 FS so peaks stay punchy and never hard-clip
        val ceilingKnee = 0.86
        val ceilingHeadroom = 0.08 // asymptotes cleanly at 0.94 FS (~30,800)
        return ShortArray(compressed.size) { i ->
            val v = compressed[i] * makeupGain
            val mag = abs(v)
            val limited = if (mag <= ceilingKnee) {
                v
            } else {
                val excess = (mag - ceilingKnee) / ceilingHeadroom
                val shapedMag = ceilingKnee + ceilingHeadroom * tanh(excess)
                if (v >= 0.0) shapedMag else -shapedMag
            }
            (limited * 32768.0).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }

    /**
     * Applies enabled Studio Voice Mastering chain:
     * 1) Studio Vocal Clarity EQ (80 Hz rumble cut, 285 Hz mud cut, 3.25 kHz presence, 8.8 kHz air)
     * 2) Mode 3 (Soft De-Esser, 5.15 kHz+) so sharp sibilants stay silky and never pump the compressor
     * 3) Mode 2 (Auto Loudness & Soft-Knee Voice Compressor + Limiter) for crisp broadcast balance.
     */
    fun masterVoicePcmMono(
        samples: ShortArray,
        sampleRate: Int,
        enableDeEsser: Boolean,
        deEsserStrength: Float = 0.65f,
        enableCompressor: Boolean,
        compressorStrength: Float = 0.65f,
        enableClarityEq: Boolean = true,
        clarityStrength: Float = (if (enableCompressor) compressorStrength else 0.55f).coerceIn(0.35f, 1.0f),
    ): ShortArray {
        if (samples.isEmpty() || (!enableDeEsser && !enableCompressor)) {
            return samples
        }
        var current = samples
        if (enableClarityEq) {
            current = applyStudioVocalClarityEqMono(
                samples = current,
                sampleRate = sampleRate,
                strength = clarityStrength,
            )
        }
        if (enableDeEsser) {
            current = applySoftDeEsserMono(
                samples = current,
                sampleRate = sampleRate,
                strength = deEsserStrength,
            )
        }
        if (enableCompressor) {
            current = applyVoiceCompressorAndNormalizeMono(
                samples = current,
                sampleRate = sampleRate,
                strength = compressorStrength,
            )
        }
        return current
    }
}
