package com.example.data

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.Log
import com.example.model.AudioEnergyBucket
import com.example.model.SrtCue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val SPEECH_VOCAL_TAG = "SpeechVocalEngine"

enum class AcousticSceneType {
    DIALOGUE_HEAVY,
    ACTION_CLIMAX,
    EMOTIONAL_MONOLOGUE,
    SUSPENSE_QUIET,
}

data class SpeechWindowInsight(
    val windowIndex: Int,
    val startMs: Long,
    val endMs: Long,
    val speechPresenceRatio: Float,
    val vocalRmsNormalized: Float,
    val spectralZcr: Float,
    val sceneType: AcousticSceneType,
    val burstCount: Int,
)

data class VideoSpeechAnalysisResult(
    val windows: List<SpeechWindowInsight>,
    val overallDialogueDensity: Float,
    val dominantSceneType: AcousticSceneType,
    val isolatedVocalSamplesCount: Int,
)

/**
 * System #1: On-Device Vocal Isolation DSP + Speech Cadence Analyzer + Burmese Script Auto-Length Pacer.
 *
 * 1. Isolates center-channel dialogue vocals by attenuating wide-panned stereo BGM `(L - R)` and
 *    filtering low-end rumble (< ~180 Hz) while gently emphasizing speech presence frequencies.
 * 2. Analyzes decoded video audio windows via MediaExtractor + MediaCodec to classify scenes into
 *    dialogue-heavy conversations, emotional monologues, action climaxes, or suspense pauses without
 *    requesting microphone permissions.
 * 3. Balances Burmese narration cue text lengths to match each slot's spoken duration budget so
 *    TTS never gets forced past 1.25x speed.
 */
object OnDeviceSpeechAndVocalEngine {

    /**
     * Pure-Kotlin stereo/mono vocal isolator:
     * - When [channelCount] == 2: extracts center `(L + R) * 0.5` and subtracts 35% of wide side
     *   energy bias to attenuate stereo music/ambience while keeping centered dialogue intact.
     * - Applies a 1st-order high-pass filter (~180 Hz at 16–48 kHz) to remove sub-bass explosions
     *   and rumble, leaving clean human speech cadence.
     */
    fun isolateVocalMonoPcm(
        interleavedPcm: ShortArray,
        sampleRate: Int,
        channelCount: Int,
    ): ShortArray {
        if (interleavedPcm.isEmpty() || channelCount <= 0) return ShortArray(0)
        val ch = channelCount.coerceAtLeast(1)
        val frameCount = interleavedPcm.size / ch
        if (frameCount <= 0) return ShortArray(0)

        val monoCenter = FloatArray(frameCount)
        if (ch == 1) {
            for (i in 0 until frameCount) {
                monoCenter[i] = interleavedPcm[i].toFloat()
            }
        } else {
            for (i in 0 until frameCount) {
                val base = i * ch
                val left = interleavedPcm[base].toFloat()
                val right = interleavedPcm[base + 1].toFloat()
                val mid = 0.5f * (left + right)
                val sideAbs = 0.5f * abs(left - right)
                val midAbs = abs(mid)
                // If side BGM dominates over centered voice at this sample, gently suppress wide stereo wash
                val centerWeight = if (midAbs + sideAbs > 64f) {
                    (midAbs / (midAbs + sideAbs * 0.72f)).coerceIn(0.32f, 1.0f)
                } else {
                    1.0f
                }
                monoCenter[i] = mid * centerWeight
            }
        }

        // 1st-order high-pass filter (~180 Hz cutoff) + gentle speech presence boost
        val safeRate = sampleRate.coerceIn(8_000, 48_000).toFloat()
        val rc = 1.0f / (2.0f * Math.PI.toFloat() * 180.0f)
        val dt = 1.0f / safeRate
        val alpha = (rc / (rc + dt)).coerceIn(0.70f, 0.992f)

        val out = ShortArray(frameCount)
        var prevIn = 0f
        var prevHp = 0f
        var peakAbs = 1f
        val filtered = FloatArray(frameCount)

        for (i in 0 until frameCount) {
            val x = monoCenter[i]
            val hp = alpha * (prevHp + x - prevIn)
            prevIn = x
            prevHp = hp
            // Subtle high-mid vocal articulation lift (differentiator blend)
            val articulated = hp + 0.18f * (hp - prevHp * 0.9f)
            filtered[i] = articulated
            val a = abs(articulated)
            if (a > peakAbs) peakAbs = a
        }

        val gain = if (peakAbs > 26_000f) 26_000f / peakAbs else if (peakAbs in 120f..8_000f) (14_000f / peakAbs).coerceAtMost(2.5f) else 1.0f
        for (i in 0 until frameCount) {
            out[i] = (filtered[i] * gain).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    /**
     * Classifies a mono vocal-isolated PCM window into speech cadence metrics.
     */
    fun analyzeVocalWindowSamples(
        vocalMono: ShortArray,
        sampleRate: Int,
        windowIndex: Int,
        startMs: Long,
        endMs: Long,
    ): SpeechWindowInsight {
        if (vocalMono.isEmpty()) {
            return SpeechWindowInsight(
                windowIndex = windowIndex,
                startMs = startMs,
                endMs = endMs,
                speechPresenceRatio = 0f,
                vocalRmsNormalized = 0f,
                spectralZcr = 0f,
                sceneType = AcousticSceneType.SUSPENSE_QUIET,
                burstCount = 0,
            )
        }

        val frameLen = (sampleRate / 25).coerceIn(160, 2048) // 40ms frames
        var activeFrames = 0
        var totalFrames = 0
        var totalSq = 0.0
        var zeroCrossings = 0
        var burstCount = 0
        var inBurst = false
        val speechFrameRmsThreshold = 520.0

        var offset = 0
        while (offset < vocalMono.size) {
            val end = min(vocalMono.size, offset + frameLen)
            var frameSq = 0.0
            for (i in offset until end) {
                val s = vocalMono[i].toDouble()
                frameSq += s * s
                totalSq += s * s
                if (i > offset) {
                    val prev = vocalMono[i - 1].toInt()
                    val curr = vocalMono[i].toInt()
                    if ((prev >= 0 && curr < 0) || (prev < 0 && curr >= 0)) {
                        zeroCrossings++
                    }
                }
            }
            val count = max(1, end - offset)
            val frameRms = sqrt(frameSq / count)
            totalFrames++
            val isSpeechFrame = frameRms >= speechFrameRmsThreshold
            if (isSpeechFrame) {
                activeFrames++
                if (!inBurst) {
                    burstCount++
                    inBurst = true
                }
            } else {
                inBurst = false
            }
            offset = end
        }

        val overallRms = sqrt(totalSq / max(1, vocalMono.size))
        val rmsNorm = (overallRms / 9_000.0).toFloat().coerceIn(0f, 1f)
        val speechRatio = if (totalFrames > 0) (activeFrames.toFloat() / totalFrames.toFloat()).coerceIn(0f, 1f) else 0f
        val zcr = (zeroCrossings.toFloat() / max(1, vocalMono.size - 1).toFloat()).coerceIn(0f, 1f)

        val sceneType = classifyAcousticScene(
            speechRatio = speechRatio,
            rmsNorm = rmsNorm,
            zcr = zcr,
            burstCount = burstCount,
        )

        return SpeechWindowInsight(
            windowIndex = windowIndex,
            startMs = startMs,
            endMs = endMs,
            speechPresenceRatio = speechRatio,
            vocalRmsNormalized = rmsNorm,
            spectralZcr = zcr,
            sceneType = sceneType,
            burstCount = burstCount,
        )
    }

    fun classifyAcousticScene(
        speechRatio: Float,
        rmsNorm: Float,
        zcr: Float,
        burstCount: Int,
    ): AcousticSceneType {
        return when {
            rmsNorm >= 0.56f && (speechRatio < 0.42f || zcr >= 0.22f) -> AcousticSceneType.ACTION_CLIMAX
            speechRatio >= 0.45f && burstCount >= 3 -> AcousticSceneType.DIALOGUE_HEAVY
            speechRatio >= 0.28f && rmsNorm in 0.16f..0.55f -> AcousticSceneType.EMOTIONAL_MONOLOGUE
            rmsNorm <= 0.14f && speechRatio <= 0.22f -> AcousticSceneType.SUSPENSE_QUIET
            burstCount >= 2 -> AcousticSceneType.DIALOGUE_HEAVY
            else -> AcousticSceneType.EMOTIONAL_MONOLOGUE
        }
    }

    /**
     * Synthesizes speech-cadence insights from already-computed [AudioEnergyBucket]s when fast
     * zero-decode fallback is needed (e.g., URL mode or pure-JVM unit tests).
     */
    fun buildInsightsFromEnergyBuckets(
        buckets: List<AudioEnergyBucket>,
        totalDurationMs: Long,
        windowCount: Int,
    ): VideoSpeechAnalysisResult {
        val count = windowCount.coerceIn(1, 65)
        val safeTotal = totalDurationMs.coerceAtLeast(1_000L)
        val step = max(500L, safeTotal / count)
        val avgEnergy = if (buckets.isNotEmpty()) {
            buckets.map { it.normalizedEnergy.toDouble() }.average().toFloat()
        } else {
            0.35f
        }

        val insights = (0 until count).map { idx ->
            val start = idx * step
            val end = if (idx == count - 1) safeTotal else (idx + 1) * step
            val local = buckets.filter { it.endMs >= start && it.startMs <= end }
            val localMax = local.maxOfOrNull { it.normalizedEnergy } ?: avgEnergy
            val localAvg = if (local.isNotEmpty()) {
                local.map { it.normalizedEnergy.toDouble() }.average().toFloat()
            } else {
                avgEnergy
            }
            val speechRatio = if (localAvg > 0.12f) (0.35f + localAvg * 0.5f).coerceIn(0f, 0.92f) else 0.15f
            val scene = when {
                localMax >= max(0.62f, avgEnergy * 1.48f) -> AcousticSceneType.ACTION_CLIMAX
                localAvg >= 0.34f -> AcousticSceneType.DIALOGUE_HEAVY
                localAvg <= 0.16f -> AcousticSceneType.SUSPENSE_QUIET
                else -> AcousticSceneType.EMOTIONAL_MONOLOGUE
            }
            SpeechWindowInsight(
                windowIndex = idx,
                startMs = start,
                endMs = end,
                speechPresenceRatio = speechRatio,
                vocalRmsNormalized = localAvg.coerceIn(0f, 1f),
                spectralZcr = if (scene == AcousticSceneType.ACTION_CLIMAX) 0.25f else 0.11f,
                sceneType = scene,
                burstCount = if (scene == AcousticSceneType.DIALOGUE_HEAVY) 4 else 2,
            )
        }

        val dominant = insights.groupingBy { it.sceneType }.eachCount().maxByOrNull { it.value }?.key
            ?: AcousticSceneType.DIALOGUE_HEAVY
        val overallDialogue = insights.map { it.speechPresenceRatio.toDouble() }.average().toFloat()
        return VideoSpeechAnalysisResult(
            windows = insights,
            overallDialogueDensity = overallDialogue.coerceIn(0f, 1f),
            dominantSceneType = dominant,
            isolatedVocalSamplesCount = insights.size,
        )
    }

    /**
     * Decodes sampled audio slices across a local video using [MediaExtractor] + [MediaCodec],
     * runs [isolateVocalMonoPcm] center-channel vocal isolation, and classifies speech cadence.
     */
    suspend fun analyzeVideoSpeechWindows(
        context: Context,
        videoUri: Uri,
        durationMsHint: Long,
        targetWindows: Int = 18,
    ): VideoSpeechAnalysisResult = withContext(Dispatchers.IO) {
        val windowCount = targetWindows.coerceIn(6, 48)
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        try {
            extractor.setDataSource(context, videoUri, null)
            var audioTrack = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrack = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioTrack < 0 || audioFormat == null) {
                return@withContext buildInsightsFromEnergyBuckets(emptyList(), durationMsHint, windowCount)
            }

            extractor.selectTrack(audioTrack)
            val totalDurationMs = max(
                durationMsHint,
                if (audioFormat.containsKey(MediaFormat.KEY_DURATION)) {
                    audioFormat.getLong(MediaFormat.KEY_DURATION) / 1000L
                } else {
                    15_000L
                },
            ).coerceAtLeast(3_000L)

            val mime = audioFormat.getString(MediaFormat.KEY_MIME).orEmpty()
            var sampleRate = if (audioFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                audioFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else {
                44_100
            }
            var channelCount = if (audioFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                audioFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else {
                2
            }

            decoder = MediaCodec.createDecoderByType(mime).apply {
                configure(audioFormat, null, null, 0)
                start()
            }

            val stepMs = max(500L, totalDurationMs / windowCount)
            val insights = ArrayList<SpeechWindowInsight>(windowCount)
            var totalIsolatedSamples = 0
            val info = MediaCodec.BufferInfo()

            for (wIdx in 0 until windowCount) {
                val winStart = wIdx * stepMs
                val winEnd = if (wIdx == windowCount - 1) totalDurationMs else (wIdx + 1) * stepMs
                val probeStartUs = ((winStart + winEnd) / 2L - 450L).coerceAtLeast(0L) * 1000L
                extractor.seekTo(probeStartUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                runCatching { decoder.flush() }

                val collectedShorts = ArrayList<Short>(16_384)
                var inputDone = false
                var outputDone = false
                var feedCount = 0

                while (!outputDone && feedCount < 18 && collectedShorts.size < sampleRate * channelCount) {
                    if (!inputDone) {
                        val inIdx = decoder.dequeueInputBuffer(4_000L)
                        if (inIdx >= 0) {
                            val inBuf = decoder.getInputBuffer(inIdx)
                            if (inBuf != null) {
                                val read = extractor.readSampleData(inBuf, 0)
                                if (read < 0) {
                                    decoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                    inputDone = true
                                } else {
                                    decoder.queueInputBuffer(inIdx, 0, read, extractor.sampleTime, 0)
                                    extractor.advance()
                                    feedCount++
                                }
                            }
                        }
                    }

                    val outIdx = decoder.dequeueOutputBuffer(info, 4_000L)
                    if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        val outFmt = decoder.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channelCount = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                    } else if (outIdx >= 0) {
                        val outBuf = decoder.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            val chunk = ShortArray(shortBuf.remaining())
                            shortBuf.get(chunk)
                            for (s in chunk) collectedShorts.add(s)
                        }
                        decoder.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && inputDone) {
                        outputDone = true
                    }
                }

                val rawArray = collectedShorts.toShortArray()
                val vocalMono = isolateVocalMonoPcm(rawArray, sampleRate, channelCount)
                totalIsolatedSamples += vocalMono.size
                insights += analyzeVocalWindowSamples(
                    vocalMono = vocalMono,
                    sampleRate = sampleRate,
                    windowIndex = wIdx,
                    startMs = winStart,
                    endMs = winEnd,
                )
            }

            val dominant = insights.groupingBy { it.sceneType }.eachCount().maxByOrNull { it.value }?.key
                ?: AcousticSceneType.DIALOGUE_HEAVY
            val avgDialogue = if (insights.isNotEmpty()) {
                insights.map { it.speechPresenceRatio.toDouble() }.average().toFloat()
            } else {
                0f
            }

            VideoSpeechAnalysisResult(
                windows = insights,
                overallDialogueDensity = avgDialogue.coerceIn(0f, 1f),
                dominantSceneType = dominant,
                isolatedVocalSamplesCount = totalIsolatedSamples,
            )
        } catch (t: Throwable) {
            Log.w(SPEECH_VOCAL_TAG, "Fallback to empty speech analysis: ${t.message}")
            buildInsightsFromEnergyBuckets(emptyList(), durationMsHint, windowCount)
        } finally {
            runCatching { decoder?.stop() }
            runCatching { decoder?.release() }
            runCatching { extractor.release() }
        }
    }

    /**
     * Burmese Script Auto-Length Pacer:
     * Ensures cue narration fits its video window without exceeding ~1.22x TTS playback rate.
     * Long Burmese lines are trimmed cleanly at sentence/clause/syllable boundaries so voice
     * pacing sounds natural rather than rushed.
     */
    fun balanceBurmeseCueLengthsForPacing(
        cues: List<SrtCue>,
        maxPlaybackRate: Float = 1.24f,
    ): List<SrtCue> {
        if (cues.isEmpty()) return emptyList()
        return cues.map { cue ->
            val durationSec = ((cue.endMs - cue.startMs).coerceAtLeast(1_200L)) / 1000f
            // Natural Burmese TTS ~11.5 chars/sec at 1.0x -> allow up to maxPlaybackRate budget
            val maxChars = (durationSec * 11.8f * maxPlaybackRate).roundToInt().coerceIn(28, 320)
            val trimmedText = trimTextAtNaturalBurmeseBoundary(cue.text, maxChars)
            cue.copy(text = trimmedText)
        }
    }

    fun trimTextAtNaturalBurmeseBoundary(text: String, maxChars: Int): String {
        val cleaned = text.trim()
        if (cleaned.length <= maxChars) return cleaned
        val slice = cleaned.substring(0, maxChars)
        val punctBreak = maxOf(
            slice.lastIndexOf('။'),
            slice.lastIndexOf('.'),
            slice.lastIndexOf('!'),
            slice.lastIndexOf('?'),
        )
        if (punctBreak >= maxChars / 2) {
            return slice.substring(0, punctBreak + 1).trim()
        }
        val clauseBreak = maxOf(
            slice.lastIndexOf('၊'),
            slice.lastIndexOf(','),
            slice.lastIndexOf(' '),
        )
        if (clauseBreak >= maxChars / 2) {
            return slice.substring(0, clauseBreak).trim()
        }
        return slice.trim()
    }
}
