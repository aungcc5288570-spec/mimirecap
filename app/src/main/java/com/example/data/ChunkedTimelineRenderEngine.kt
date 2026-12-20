package com.example.data

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import com.example.model.SrtCue
import com.example.model.TimelineClip
import com.example.model.TimelineEditorState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import kotlin.coroutines.coroutineContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

data class TimelineRenderSegment(
    val segmentIndex: Int,
    val totalSegments: Int,
    val timelineStartMs: Long,
    val timelineEndMs: Long,
    val segmentState: TimelineEditorState,
) {
    val durationMs: Long
        get() = (timelineEndMs - timelineStartMs).coerceAtLeast(250L)
}

/**
 * System #4 (Part B): Chunked Segment Renderer Splitter & Lossless MP4 Stitcher.
 *
 * Splits long multi-minute timelines (with Karaoke subtitles, Ken Burns beats, Hardsub blur, and
 * watermarks) into independent ~45–75s [TimelineRenderSegment] slices so Media3 Transformer stays
 * light on RAM, then losslessly stitches finished MP4 segments via [MediaExtractor] + [MediaMuxer].
 */
object ChunkedTimelineRenderEngine {

    fun splitTimelineIntoSegments(
        state: TimelineEditorState,
        segmentDurationMs: Long = 60_000L,
        allEffectiveCues: List<SrtCue> = state.subtitleCues,
    ): List<TimelineRenderSegment> {
        val validClips = state.clips.filter { it.sourceUri != null }.ifEmpty { state.clips }
        if (validClips.isEmpty()) return emptyList()

        val safeSegMs = segmentDurationMs.coerceIn(15_000L, 180_000L)
        val totalDurationMs = validClips.sumOf { it.effectiveDurationMs }.coerceAtLeast(500L)

        if (totalDurationMs <= safeSegMs) {
            return listOf(
                TimelineRenderSegment(
                    segmentIndex = 0,
                    totalSegments = 1,
                    timelineStartMs = 0L,
                    timelineEndMs = totalDurationMs,
                    segmentState = state.copy(
                        clips = validClips,
                        subtitleCues = allEffectiveCues,
                        voiceOverWavPath = null, // Voice/BGM is mixed once after lossless stitch
                        bgmConfig = state.bgmConfig.copy(enabled = false),
                    ),
                )
            )
        }

        // Compute boundary windows across total timeline
        val boundaries = mutableListOf<Pair<Long, Long>>()
        var cursor = 0L
        while (cursor < totalDurationMs) {
            val next = min(totalDurationMs, cursor + safeSegMs)
            // Avoid tiny <4s trailing tail by merging into previous window
            if (totalDurationMs - next in 1L..3_999L) {
                boundaries += cursor to totalDurationMs
                break
            }
            boundaries += cursor to next
            cursor = next
        }

        // Precompute each source clip's global timeline [startMs, endMs)
        data class PlacedClip(
            val clip: TimelineClip,
            val globalStartMs: Long,
            val globalEndMs: Long,
        )
        val placed = mutableListOf<PlacedClip>()
        var gCursor = 0L
        for (clip in validClips) {
            val eff = clip.effectiveDurationMs.coerceAtLeast(250L)
            placed += PlacedClip(clip, gCursor, gCursor + eff)
            gCursor += eff
        }

        val totalSegs = boundaries.size
        return boundaries.mapIndexed { segIdx, (winStart, winEnd) ->
            val segClips = mutableListOf<TimelineClip>()
            for (pc in placed) {
                val overlapStart = max(winStart, pc.globalStartMs)
                val overlapEnd = min(winEnd, pc.globalEndMs)
                if (overlapEnd <= overlapStart + 50L) continue

                val localStartOffsetMs = overlapStart - pc.globalStartMs
                val localEndOffsetMs = overlapEnd - pc.globalStartMs
                val speed = pc.clip.speed.coerceIn(0.25f, 4.0f)
                val srcStart = pc.clip.sourceStartMs + (localStartOffsetMs * speed).roundToLong()
                val srcEnd = (pc.clip.sourceStartMs + (localEndOffsetMs * speed).roundToLong())
                    .coerceAtMost(pc.clip.sourceEndMs)
                    .coerceAtLeast(srcStart + 250L)

                segClips += pc.clip.copy(
                    id = "${pc.clip.id}_seg_${segIdx}",
                    sourceStartMs = srcStart,
                    sourceEndMs = srcEnd,
                )
            }

            // Rebase subtitle cues overlapping [winStart, winEnd) to segment-local 0-based timestamps
            val segCues = allEffectiveCues.mapNotNull { cue ->
                val cStart = max(winStart, cue.startMs)
                val cEnd = min(winEnd, cue.endMs)
                if (cEnd <= cStart + 40L) return@mapNotNull null
                cue.copy(
                    startMs = (cStart - winStart).coerceAtLeast(0L),
                    endMs = (cEnd - winStart).coerceAtLeast(120L),
                )
            }

            // Rebase Ken Burns beat peaks overlapping [winStart, winEnd)
            val segPeaks = state.kenBurnsBeatPeaksMs.mapNotNull { peak ->
                if (peak in winStart..winEnd) (peak - winStart) else null
            }

            // Disclaimer only needs to be appended on the final stitched cue set (avoid double-appending per segment)
            val segmentState = state.copy(
                clips = segClips,
                subtitleCues = segCues,
                kenBurnsBeatPeaksMs = segPeaks,
                disclaimerConfig = state.disclaimerConfig.copy(
                    enabled = state.disclaimerConfig.enabled && segIdx == 0,
                ),
                voiceOverWavPath = null,
                bgmConfig = state.bgmConfig.copy(enabled = false),
                climaxRiserIntroMs = 0L,
            )

            TimelineRenderSegment(
                segmentIndex = segIdx,
                totalSegments = totalSegs,
                timelineStartMs = winStart,
                timelineEndMs = winEnd,
                segmentState = segmentState,
            )
        }
    }

    /**
     * Losslessly concatenates ordered pre-rendered MP4 segment files (same resolution/codec from
     * Media3 Transformer) into a single continuous [outputFile] using binary sample copy with
     * monotonic PTS offsetting.
     */
    suspend fun stitchMp4SegmentsLosslessly(
        segmentFiles: List<File>,
        outputFile: File,
        onProgress: (Float) -> Unit = {},
    ): File = withContext(Dispatchers.IO) {
        val validFiles = segmentFiles.filter { it.exists() && it.length() > 1024L }
        require(validFiles.isNotEmpty()) { "No valid MP4 segment files to stitch" }
        if (validFiles.size == 1) {
            validFiles.first().copyTo(outputFile, overwrite = true)
            onProgress(1f)
            return@withContext outputFile
        }

        if (outputFile.exists()) outputFile.delete()
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        try {
            val firstExtractor = MediaExtractor()
            var firstVideoFmt: MediaFormat? = null
            var firstAudioFmt: MediaFormat? = null
            try {
                firstExtractor.setDataSource(validFiles.first().absolutePath)
                for (i in 0 until firstExtractor.trackCount) {
                    val fmt = firstExtractor.getTrackFormat(i)
                    val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                    if (firstVideoFmt == null && mime.startsWith("video/")) {
                        firstVideoFmt = fmt
                    } else if (firstAudioFmt == null && mime.startsWith("audio/")) {
                        firstAudioFmt = fmt
                    }
                }
            } finally {
                runCatching { firstExtractor.release() }
            }

            require(firstVideoFmt != null) { "First rendered segment lacks video track" }
            val createdMuxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = createdMuxer

            if (firstVideoFmt.containsKey(MediaFormat.KEY_ROTATION)) {
                createdMuxer.setOrientationHint(firstVideoFmt.getInteger(MediaFormat.KEY_ROTATION))
            }
            val dstVideoTrack = createdMuxer.addTrack(firstVideoFmt)
            val dstAudioTrack = if (firstAudioFmt != null) createdMuxer.addTrack(firstAudioFmt) else -1
            createdMuxer.start()
            muxerStarted = true

            val maxBufSize = listOfNotNull(
                firstVideoFmt.takeIf { it.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE) }
                    ?.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE),
                firstAudioFmt?.takeIf { it.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE) }
                    ?.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE),
            ).maxOrNull()?.coerceAtLeast(512 * 1024) ?: (2 * 1024 * 1024)

            val frameDurationUs = AvSyncClock.extractFrameDurationUs(firstVideoFmt)
            val buffer = ByteBuffer.allocateDirect(maxBufSize)
            val bufferInfo = MediaCodec.BufferInfo()
            var ptsOffsetUs = 0L
            var lastWrittenVideoPtsUs = -1L
            var lastWrittenAudioPtsUs = -1L

            validFiles.forEachIndexed { segIdx, segFile ->
                coroutineContext.ensureActive()
                val extractor = MediaExtractor()
                var maxSegVideoPtsUs = 0L
                var maxSegAudioPtsUs = 0L
                try {
                    extractor.setDataSource(segFile.absolutePath)
                    var srcVideo = -1
                    var srcAudio = -1
                    for (i in 0 until extractor.trackCount) {
                        val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty()
                        if (srcVideo < 0 && mime.startsWith("video/")) srcVideo = i
                        else if (srcAudio < 0 && mime.startsWith("audio/")) srcAudio = i
                    }
                    if (srcVideo >= 0) extractor.selectTrack(srcVideo)
                    if (srcAudio >= 0 && dstAudioTrack >= 0) extractor.selectTrack(srcAudio)

                    var firstVideoPtsUs = -1L
                    var firstAudioPtsUs = -1L
                    while (true) {
                        coroutineContext.ensureActive()
                        buffer.clear()
                        val sampleSize = extractor.readSampleData(buffer, 0)
                        if (sampleSize < 0) break

                        val srcTrack = extractor.sampleTrackIndex
                        val isVideo = srcTrack == srcVideo
                        val isAudio = srcTrack == srcAudio && dstAudioTrack >= 0
                        if (isVideo || isAudio) {
                            val rawPts = extractor.sampleTime.coerceAtLeast(0L)
                            val relPts = if (isVideo) {
                                if (firstVideoPtsUs < 0L) firstVideoPtsUs = rawPts
                                AvSyncClock.rebasePtsToZero(rawPts, firstVideoPtsUs)
                            } else {
                                if (firstAudioPtsUs < 0L) firstAudioPtsUs = rawPts
                                AvSyncClock.rebasePtsToZero(rawPts, firstAudioPtsUs)
                            }
                            val targetTrack = if (isVideo) dstVideoTrack else dstAudioTrack
                            val candidatePts = ptsOffsetUs + relPts
                            val finalPts = if (isVideo) {
                                val monotonic = AvSyncClock.computeMonotonicPts(candidatePts, lastWrittenVideoPtsUs, frameDurationUs)
                                lastWrittenVideoPtsUs = monotonic
                                if (relPts > maxSegVideoPtsUs) maxSegVideoPtsUs = relPts
                                monotonic
                            } else {
                                val monotonic = if (lastWrittenAudioPtsUs < 0L || candidatePts > lastWrittenAudioPtsUs) {
                                    candidatePts
                                } else {
                                    lastWrittenAudioPtsUs + 1L
                                }
                                lastWrittenAudioPtsUs = monotonic
                                if (relPts > maxSegAudioPtsUs) maxSegAudioPtsUs = relPts
                                monotonic
                            }

                            bufferInfo.offset = 0
                            bufferInfo.size = sampleSize
                            bufferInfo.presentationTimeUs = finalPts
                            bufferInfo.flags = mapExtractorFlagsToCodecFlags(extractor.sampleFlags)
                            buffer.limit(sampleSize)
                            createdMuxer.writeSampleData(targetTrack, buffer, bufferInfo)
                        }
                        extractor.advance()
                    }
                    // Advance unified offset by longest track duration + exact 1-frame step (zero cumulative chunk drift)
                    ptsOffsetUs += AvSyncClock.computeSegmentAdvanceUs(
                        maxVideoPtsUs = maxSegVideoPtsUs,
                        maxAudioPtsUs = maxSegAudioPtsUs,
                        frameDurationUs = frameDurationUs,
                    )
                } finally {
                    runCatching { extractor.release() }
                }
                onProgress(((segIdx + 1).toFloat() / validFiles.size.toFloat()).coerceIn(0f, 1f))
            }

            outputFile
        } finally {
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
        }
    }

    internal fun mapExtractorFlagsToCodecFlags(
        sampleFlags: Int,
        sdkInt: Int = Build.VERSION.SDK_INT,
    ): Int {
        var codecFlags = 0
        if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
            codecFlags = codecFlags or MediaCodec.BUFFER_FLAG_KEY_FRAME
        }
        if (sdkInt >= Build.VERSION_CODES.O &&
            (sampleFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME) != 0
        ) {
            codecFlags = codecFlags or MediaCodec.BUFFER_FLAG_PARTIAL_FRAME
        }
        return codecFlags
    }
}
