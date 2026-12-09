package com.example.data

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import com.example.model.TimelineClip
import com.example.model.TimelineEditorState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import kotlin.coroutines.coroutineContext
import kotlin.math.abs
import kotlin.math.max

/**
 * Zero-reencode MP4 cutter using MediaExtractor + MediaMuxer binary sample copy.
 * Copies H.264/H.265/AAC compressed frames at keyframe boundaries without decoding pixels,
 * completing multi-minute clip cuts in ~1-3 seconds instead of full Media3 transcode.
 */
object FastMp4KeyframeCutter {

    fun canFastCutParts(
        clipCount: Int,
        allSameUri: Boolean,
        allNormalSpeed: Boolean,
        hasSubtitles: Boolean,
        disclaimerEnabled: Boolean,
        watermarkEnabled: Boolean,
        hardsubMaskEnabled: Boolean,
        bgmEnabled: Boolean,
        shieldEnabled: Boolean,
        hasCropOrZoom: Boolean,
        hasCanvasReframe: Boolean = false,
        hasOriginalAudioEnvelope: Boolean = false,
        kenBurnsEnabled: Boolean = false,
    ): Boolean {
        return clipCount > 0 &&
            allSameUri &&
            allNormalSpeed &&
            !hasSubtitles &&
            !disclaimerEnabled &&
            !watermarkEnabled &&
            !hardsubMaskEnabled &&
            !bgmEnabled &&
            !shieldEnabled &&
            !hasCropOrZoom &&
            !hasCanvasReframe &&
            !hasOriginalAudioEnvelope &&
            !kenBurnsEnabled
    }

    fun shouldUseFastCopyCut(state: TimelineEditorState): Boolean {
        val validClips = state.clips.filter { it.sourceUri != null }
        val allSameUri = validClips.isNotEmpty() &&
            validClips.size == state.clips.size &&
            validClips.map { it.sourceUri.toString() }.distinct().size == 1
        val allNormalSpeed = state.clips.all { abs(it.speed - 1.0f) < 0.01f }
        val crop = state.cropSpec
        val hasCropOrZoom = crop.left > 0.005f ||
            crop.top > 0.005f ||
            crop.right < 0.995f ||
            crop.bottom < 0.995f ||
            abs(crop.zoomScale - 1.0f) > 0.01f

        return canFastCutParts(
            clipCount = state.clips.size,
            allSameUri = allSameUri,
            allNormalSpeed = allNormalSpeed,
            hasSubtitles = state.subtitleStyle.enabled && state.subtitleCues.isNotEmpty(),
            disclaimerEnabled = state.disclaimerConfig.enabled && state.disclaimerConfig.text.isNotBlank(),
            watermarkEnabled = state.watermarkConfig.enabled,
            hardsubMaskEnabled = state.hardsubMask.enabled,
            bgmEnabled = state.bgmConfig.enabled,
            shieldEnabled = state.copyrightShield.enabled,
            hasCropOrZoom = hasCropOrZoom,
            hasCanvasReframe = state.canvasRatio != com.example.model.CanvasAspectRatio.ORIGINAL,
            hasOriginalAudioEnvelope = state.originalAudioEnvelope.needsAudioProcessing(),
            kenBurnsEnabled = state.kenBurnsConfig.enabled,
        )
    }

    suspend fun fastCutPartsToMp4(
        context: Context,
        sourceUri: Uri,
        clips: List<TimelineClip>,
        onProgress: (Float) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        require(clips.isNotEmpty()) { "No clips provided for fast MP4 cut" }

        val exportDir = File(context.cacheDir, "timeline_exports").apply { mkdirs() }
        val outputFile = File(exportDir, "mini_recap_fastcut_${System.currentTimeMillis()}.mp4")
        if (outputFile.exists()) outputFile.delete()

        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        try {
            extractor.setDataSource(context, sourceUri, null)

            var srcVideoTrack = -1
            var srcAudioTrack = -1
            var videoFormat: MediaFormat? = null
            var audioFormat: MediaFormat? = null

            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (srcVideoTrack < 0 && mime.startsWith("video/")) {
                    srcVideoTrack = i
                    videoFormat = fmt
                } else if (srcAudioTrack < 0 && mime.startsWith("audio/")) {
                    srcAudioTrack = i
                    audioFormat = fmt
                }
            }

            require(srcVideoTrack >= 0 && videoFormat != null) {
                "Source video track missing for fast keyframe cut"
            }

            val createdMuxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            muxer = createdMuxer

            if (videoFormat.containsKey(MediaFormat.KEY_ROTATION)) {
                createdMuxer.setOrientationHint(videoFormat.getInteger(MediaFormat.KEY_ROTATION))
            }

            val dstVideoTrack = createdMuxer.addTrack(videoFormat)
            val dstAudioTrack = if (audioFormat != null) createdMuxer.addTrack(audioFormat) else -1

            createdMuxer.start()
            muxerStarted = true

            extractor.selectTrack(srcVideoTrack)
            if (srcAudioTrack >= 0) {
                extractor.selectTrack(srcAudioTrack)
            }

            val maxInputBytes = listOfNotNull(
                videoFormat.takeIf { it.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE) }
                    ?.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE),
                audioFormat?.takeIf { it.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE) }
                    ?.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE),
            ).maxOrNull()?.coerceAtLeast(512 * 1024) ?: (2 * 1024 * 1024)

            val buffer = ByteBuffer.allocateDirect(maxInputBytes)
            val bufferInfo = MediaCodec.BufferInfo()

            val totalPlannedMs = clips.sumOf { it.rawDurationMs }.coerceAtLeast(1_000L)
            var processedClipMs = 0L

            var timelineOffsetUs = 0L
            var lastVideoPtsUs = -1L
            var lastAudioPtsUs = -1L

            for ((clipIdx, clip) in clips.withIndex()) {
                coroutineContext.ensureActive()
                val clipStartUs = max(0L, clip.sourceStartMs * 1_000L)
                val clipEndUs = max(clipStartUs + 250_000L, clip.sourceEndMs * 1_000L)

                extractor.seekTo(clipStartUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)

                var clipBasePtsUs = -1L
                var maxClipRelPtsUs = 0L
                var sawVideoKeyframe = false

                while (true) {
                    coroutineContext.ensureActive()
                    val trackIdx = extractor.sampleTrackIndex
                    if (trackIdx < 0) break

                    buffer.clear()
                    val sampleSize = extractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) break

                    val samplePtsUs = extractor.sampleTime
                    if (samplePtsUs < 0L) {
                        extractor.advance()
                        continue
                    }

                    if (samplePtsUs > clipEndUs && trackIdx == srcVideoTrack) {
                        break
                    }

                    if (trackIdx != srcVideoTrack && trackIdx != srcAudioTrack) {
                        extractor.advance()
                        continue
                    }

                    val isKeyFrame = (extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0
                    if (!sawVideoKeyframe) {
                        if (trackIdx == srcVideoTrack && isKeyFrame) {
                            sawVideoKeyframe = true
                            clipBasePtsUs = samplePtsUs
                        } else {
                            extractor.advance()
                            continue
                        }
                    }

                    if (samplePtsUs > clipEndUs) {
                        extractor.advance()
                        continue
                    }

                    val relPtsUs = max(0L, samplePtsUs - clipBasePtsUs)
                    maxClipRelPtsUs = max(maxClipRelPtsUs, relPtsUs)

                    val dstTrack = if (trackIdx == srcVideoTrack) dstVideoTrack else dstAudioTrack
                    if (dstTrack >= 0) {
                        var outPtsUs = timelineOffsetUs + relPtsUs
                        if (trackIdx == srcVideoTrack) {
                            if (outPtsUs <= lastVideoPtsUs) {
                                outPtsUs = lastVideoPtsUs + 1_000L
                            }
                            lastVideoPtsUs = outPtsUs
                        } else {
                            if (outPtsUs <= lastAudioPtsUs) {
                                outPtsUs = lastAudioPtsUs + 1_000L
                            }
                            lastAudioPtsUs = outPtsUs
                        }

                        bufferInfo.offset = 0
                        bufferInfo.size = sampleSize
                        bufferInfo.presentationTimeUs = outPtsUs
                        @Suppress("WrongConstant")
                        bufferInfo.flags = extractor.sampleFlags

                        buffer.position(0)
                        buffer.limit(sampleSize)
                        createdMuxer.writeSampleData(dstTrack, buffer, bufferInfo)
                    }

                    val clipFrac = ((samplePtsUs - clipBasePtsUs).toFloat() / (clipEndUs - clipStartUs).toFloat())
                        .coerceIn(0f, 1f)
                    val overall = ((processedClipMs + (clip.rawDurationMs * clipFrac)) / totalPlannedMs.toFloat())
                        .coerceIn(0.05f, 0.96f)
                    onProgress(overall)

                    extractor.advance()
                }

                processedClipMs += clip.rawDurationMs
                timelineOffsetUs = max(timelineOffsetUs + maxClipRelPtsUs + 33_333L, max(lastVideoPtsUs, lastAudioPtsUs) + 33_333L)
                onProgress(((clipIdx + 1).toFloat() / clips.size.toFloat()).coerceIn(0.1f, 0.98f))
            }

            require(lastVideoPtsUs >= 0L && outputFile.exists() && outputFile.length() > 1024L) {
                "Fast keyframe cut produced no video frames"
            }

            onProgress(1f)
            outputFile
        } catch (t: Throwable) {
            runCatching { outputFile.delete() }
            throw t
        } finally {
            runCatching {
                if (muxerStarted) {
                    muxer?.stop()
                }
            }
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }
}
