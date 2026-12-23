package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.annotation.OptIn
import androidx.core.content.res.ResourcesCompat
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.OverlaySettings
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.example.model.BurmeseSubtitleFont
import com.example.model.CaptionAnimationStyle
import com.example.model.HardsubMaskConfig
import com.example.model.HardsubMaskMode
import com.example.model.PartBadgeOverlayConfig
import com.example.model.SrtCue
import com.example.model.SubtitleStyleConfig
import com.example.model.TimelineEditorState
import com.example.model.WatermarkConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(UnstableApi::class)
class TimelineVideoExporter(
    private val context: Context,
) {
    suspend fun exportTimelineVideo(
        state: TimelineEditorState,
        outputFilePrefix: String = "mini_recap_edited",
        checkpointFingerprint: String? = null,
        strictDurationSync: Boolean = false,
        onSegmentCheckpointSaved: (segmentIndex: Int, totalSegments: Int, file: File) -> Unit = { _, _, _ -> },
        onProgress: (Float) -> Unit,
    ): File = withContext(Dispatchers.Main) {
        val validClips = state.clips.filter { it.sourceUri != null }
        require(validClips.isNotEmpty()) {
            "No local video source available for timeline export"
        }

        val exportDir = File(context.cacheDir, "timeline_exports").apply { mkdirs() }
        val safePrefix = outputFilePrefix.replace(Regex("""[^A-Za-z0-9._-]"""), "_")
            .ifBlank { "mini_recap_edited" }
        val outputFile = File(exportDir, "${safePrefix}_${System.currentTimeMillis()}.mp4")
        if (outputFile.exists()) outputFile.delete()

        val watermarkLogoBitmap: Bitmap? = withContext(Dispatchers.IO) {
            val wm = state.watermarkConfig
            if (wm.enabled && !wm.logoUriString.isNullOrBlank()) {
                SharedPreferencesWatermarkStore.decodeSampledBitmap(
                    context = context,
                    uri = Uri.parse(wm.logoUriString),
                    maxDimPx = 128,
                )
            } else {
                null
            }
        }

        val shield = state.copyrightShield
        val exportClips = if (shield.enabled) {
            val alreadySliced = validClips.all { it.id.startsWith("shield_slice_") }
            when {
                alreadySliced -> validClips
                shield.autoSliceEnabled -> CopyrightShieldEngine.sliceClipsForCopyrightBypass(
                    clips = validClips,
                    intervalSec = shield.sliceIntervalSec,
                    baseSpeed = shield.bypassSpeedMultiplier,
                    alternateJitter = shield.alternateSpeedJitter,
                )
                abs(shield.bypassSpeedMultiplier - 1.0f) > 0.01f -> validClips.map { clip ->
                    clip.copy(speed = (clip.speed * shield.bypassSpeedMultiplier).coerceIn(0.5f, 2.0f))
                }
                else -> validClips
            }
        } else {
            validClips
        }
        val effectiveTotalDurationMs = exportClips.sumOf { it.effectiveDurationMs }
        val effectiveCues = AutoDisclaimerFormatter.appendToCues(
            cues = state.subtitleCues,
            totalDurationMs = effectiveTotalDurationMs,
            config = state.disclaimerConfig,
        )

        val sharedBeatPeaksMs: List<Long> = if (state.kenBurnsConfig.enabled) {
            if (state.kenBurnsBeatPeaksMs.isNotEmpty()) {
                state.kenBurnsBeatPeaksMs
            } else {
                val primaryUri = validClips.firstOrNull()?.sourceUri
                val audioBuckets = if (primaryUri != null && state.kenBurnsConfig.punchZoomOnBeats) {
                    withContext(Dispatchers.IO) {
                        AutoHighlightEngine.scanVideoAudioEnergyBuckets(
                            context = context,
                            videoUri = primaryUri,
                            durationMsHint = effectiveTotalDurationMs,
                            bucketCount = 48,
                        )
                    }
                } else {
                    emptyList()
                }
                KenBurnsMotionEngine.extractBeatPeaks(
                    audioBuckets = audioBuckets,
                    cues = effectiveCues,
                    totalDurationMs = effectiveTotalDurationMs,
                )
            }
        } else {
            emptyList()
        }

        val safetyProfile = DeviceResourceGuard.evaluateRenderSafety(
            context = context,
            totalTimelineDurationMs = effectiveTotalDurationMs,
        )
        val shieldUpscalePx = CopyrightShieldEngine.resolveTargetUpscaleLongEdgePx(shield, safetyProfile)
        val presetLongEdgePx = state.exportResolutionPreset.longEdgePx
        val upscaleTargetPx = if (shield.aiSuperResEnabled && shieldUpscalePx > 0) {
            maxOf(presetLongEdgePx, shieldUpscalePx)
        } else {
            presetLongEdgePx.takeIf { it > 0 } ?: shieldUpscalePx
        }
        val encoderBitrateBps = CopyrightShieldEngine.resolveTargetEncoderBitrateBps(shield)

        val normalizedState = state.copy(
            clips = exportClips,
            subtitleCues = effectiveCues,
            kenBurnsBeatPeaksMs = sharedBeatPeaksMs,
        )

        val voiceOverFile = state.voiceOverWavPath?.takeIf { it.isNotBlank() }?.let { File(it) }
            ?.takeIf { it.exists() && it.length() > 44L }
        val needsAudioEnvelopePass = state.bgmConfig.enabled ||
            state.originalAudioEnvelope.needsAudioProcessing() ||
            voiceOverFile != null ||
            state.climaxRiserIntroMs > 0L

        val hasFreezeFrameClips = exportClips.any { it.isFreezeFrame }
        val useChunkedRender = safetyProfile.useChunkedRendering && !strictDurationSync && !hasFreezeFrameClips
        val videoRenderBudget = if (needsAudioEnvelopePass) 0.78f else 1.0f

        val renderedVideoTemp = if (useChunkedRender) {
            val segments = ChunkedTimelineRenderEngine.splitTimelineIntoSegments(
                state = normalizedState,
                segmentDurationMs = safetyProfile.segmentDurationMs,
                allEffectiveCues = effectiveCues,
            )
            if (segments.size > 1) {
                val segDir = if (!checkpointFingerprint.isNullOrBlank()) {
                    RecapCheckpointEngine.checkpointDirFor(
                        RecapCheckpointEngine.checkpointRootDir(context),
                        checkpointFingerprint,
                    )
                } else {
                    File(exportDir, "chunks_${System.currentTimeMillis()}").apply { mkdirs() }
                }
                val segFiles = ArrayList<File>(segments.size)
                val renderSpan = videoRenderBudget * 0.90f

                try {
                    segments.forEachIndexed { idx, segment ->
                        val segFile = File(segDir, "render_seg_${idx}.mp4")
                        val alreadyValid = !checkpointFingerprint.isNullOrBlank() &&
                            segFile.exists() &&
                            segFile.length() > 4_096L
                        if (!alreadyValid) {
                            if (segFile.exists()) segFile.delete()
                            val segCompo = buildCompositionForState(
                                state = segment.segmentState,
                                effectiveCues = segment.segmentState.subtitleCues,
                                beatPeaksMs = segment.segmentState.kenBurnsBeatPeaksMs,
                                watermarkLogoBitmap = watermarkLogoBitmap,
                                maxLongEdgePx = safetyProfile.maxOutputLongEdgePx,
                                upscaleLongEdgePx = upscaleTargetPx,
                            )
                            runTransformer(
                                composition = segCompo,
                                outputFile = segFile,
                                targetBitrateBps = encoderBitrateBps,
                                targetLongEdgePx = upscaleTargetPx,
                                highFramerate60Fps = shield.smooth60FpsEnabled,
                            ) { segProg ->
                                val overall = ((idx + segProg) / segments.size.toFloat()) * renderSpan
                                onProgress(overall.coerceIn(0f, renderSpan))
                            }
                            onSegmentCheckpointSaved(idx, segments.size, segFile)
                            if (safetyProfile.cooldownPauseMs > 0L && idx < segments.lastIndex) {
                                delay(safetyProfile.cooldownPauseMs)
                            }
                        } else {
                            val overall = ((idx + 1f) / segments.size.toFloat()) * renderSpan
                            onProgress(overall.coerceIn(0f, renderSpan))
                        }
                        segFiles += segFile
                    }

                    val stitchedTarget = if (needsAudioEnvelopePass) {
                        File(exportDir, "tmp_stitched_${System.currentTimeMillis()}.mp4")
                    } else {
                        outputFile
                    }
                    ChunkedTimelineRenderEngine.stitchMp4SegmentsLosslessly(
                        segmentFiles = segFiles,
                        outputFile = stitchedTarget,
                    ) { stitchProg ->
                        val overall = renderSpan + stitchProg * (videoRenderBudget - renderSpan)
                        onProgress(overall.coerceIn(renderSpan, videoRenderBudget))
                    }
                    stitchedTarget
                } finally {
                    if (checkpointFingerprint.isNullOrBlank()) {
                        runCatching { segDir.deleteRecursively() }
                    }
                }
            } else {
                val target = if (needsAudioEnvelopePass) {
                    File(exportDir, "tmp_timeline_${System.currentTimeMillis()}.mp4")
                } else {
                    outputFile
                }
                val compo = buildCompositionForState(
                    state = normalizedState,
                    effectiveCues = effectiveCues,
                    beatPeaksMs = sharedBeatPeaksMs,
                    watermarkLogoBitmap = watermarkLogoBitmap,
                    maxLongEdgePx = safetyProfile.maxOutputLongEdgePx,
                    upscaleLongEdgePx = upscaleTargetPx,
                )
                runTransformer(
                    composition = compo,
                    outputFile = target,
                    targetBitrateBps = encoderBitrateBps,
                    targetLongEdgePx = upscaleTargetPx,
                    highFramerate60Fps = shield.smooth60FpsEnabled,
                ) { p ->
                    onProgress((p * videoRenderBudget).coerceIn(0f, videoRenderBudget))
                }
                target
            }
        } else {
            val target = if (needsAudioEnvelopePass) {
                File(exportDir, "tmp_timeline_${System.currentTimeMillis()}.mp4")
            } else {
                outputFile
            }
            val compo = buildCompositionForState(
                state = normalizedState,
                effectiveCues = effectiveCues,
                beatPeaksMs = sharedBeatPeaksMs,
                watermarkLogoBitmap = watermarkLogoBitmap,
                maxLongEdgePx = safetyProfile.maxOutputLongEdgePx,
                upscaleLongEdgePx = upscaleTargetPx,
                forceContinuousAudioTrack = strictDurationSync || hasFreezeFrameClips,
            )
            runTransformer(
                composition = compo,
                outputFile = target,
                targetBitrateBps = encoderBitrateBps,
                targetLongEdgePx = upscaleTargetPx,
                highFramerate60Fps = if (strictDurationSync) false else shield.smooth60FpsEnabled,
                keyFrameIntervalSec = if (strictDurationSync) 0.5f else 1.0f,
            ) { p ->
                onProgress((p * videoRenderBudget).coerceIn(0f, videoRenderBudget))
            }
            target
        }

        if (!needsAudioEnvelopePass) {
            onProgress(1f)
            outputFile
        } else {
            try {
                onProgress(0.84f)
                val didMix = AndroidAudioCodecHelper.mixBgmIntoRenderedMp4(
                    context = context,
                    renderedVideoFile = renderedVideoTemp,
                    subtitleCues = effectiveCues,
                    timelineDurationMs = effectiveTotalDurationMs,
                    bgmConfig = state.bgmConfig,
                    outputFile = outputFile,
                    originalAudioEnvelope = state.originalAudioEnvelope,
                    voiceOverWavFile = voiceOverFile,
                    climaxRiserIntroMs = state.climaxRiserIntroMs,
                    voiceOverIncludesClimaxIntro = state.voiceOverIncludesClimaxIntro,
                )
                if (!didMix) {
                    renderedVideoTemp.copyTo(outputFile, overwrite = true)
                }
                onProgress(1f)
            } finally {
                if (renderedVideoTemp.absolutePath != outputFile.absolutePath) {
                    runCatching { renderedVideoTemp.delete() }
                }
            }
            outputFile
        }
    }

    private fun buildCompositionForState(
        state: TimelineEditorState,
        effectiveCues: List<SrtCue>,
        beatPeaksMs: List<Long>,
        watermarkLogoBitmap: Bitmap?,
        maxLongEdgePx: Int,
        upscaleLongEdgePx: Int = 0,
        forceContinuousAudioTrack: Boolean = false,
    ): Composition {
        val validClips = state.clips.filter { it.sourceUri != null }
        val effectiveCapPx = maxOf(maxLongEdgePx, upscaleLongEdgePx)
        val boundedW = if (state.sourceWidthPx >= state.sourceHeightPx) {
            state.sourceWidthPx.coerceAtMost(effectiveCapPx)
        } else {
            ((state.sourceWidthPx.toFloat() / state.sourceHeightPx.coerceAtLeast(1)) * effectiveCapPx)
                .roundToInt()
                .coerceAtLeast(360)
        }
        val boundedH = if (state.sourceHeightPx > state.sourceWidthPx) {
            state.sourceHeightPx.coerceAtMost(effectiveCapPx)
        } else {
            ((state.sourceHeightPx.toFloat() / state.sourceWidthPx.coerceAtLeast(1)) * effectiveCapPx)
                .roundToInt()
                .coerceAtLeast(360)
        }

        val canvasFrameEffect = CanvasFrameGlEffect(
            canvasRatio = state.canvasRatio,
            scaleMode = state.scaleMode,
            backgroundStyle = state.backgroundStyle,
            cropSpec = state.cropSpec,
            sourceWidthHint = boundedW,
            sourceHeightHint = boundedH,
            targetLongEdgePx = upscaleLongEdgePx,
        )

        val editedItems = validClips.map { clip ->
            val freezeUri = clip.freezeFrameImageUri
            if (clip.isFreezeFrame && freezeUri != null) {
                val durationMs = clip.effectiveDurationMs.coerceAtLeast(500L)
                val imageItem = MediaItem.Builder()
                    .setUri(freezeUri)
                    .setImageDurationMs(durationMs)
                    .build()
                EditedMediaItem.Builder(imageItem)
                    .setFrameRate(30)
                    .setDurationUs(durationMs * 1_000L)
                    .setEffects(Effects(emptyList(), listOf<Effect>(canvasFrameEffect)))
                    .build()
            } else {
                val mediaItem = MediaItem.Builder()
                    .setUri(clip.sourceUri!!)
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(clip.sourceStartMs.coerceAtLeast(0L))
                            .setEndPositionMs(clip.sourceEndMs.coerceAtLeast(clip.sourceStartMs + 250L))
                            .build()
                    )
                    .build()

                val audioProcessors = mutableListOf<AudioProcessor>()
                val clipVideoEffects = mutableListOf<Effect>(canvasFrameEffect)

                if (abs(clip.speed - 1.0f) > 0.01f) {
                    val speed = clip.speed.coerceIn(0.5f, 2.0f)
                    val speedPair = Effects.createExperimentalSpeedChangingEffect(
                        object : SpeedProvider {
                            override fun getSpeed(presentationTimeUs: Long): Float = speed
                            override fun getNextSpeedChangeTimeUs(presentationTimeUs: Long): Long = C.TIME_UNSET
                        }
                    )
                    audioProcessors.add(speedPair.first)
                    clipVideoEffects.add(speedPair.second)
                }

                EditedMediaItem.Builder(mediaItem)
                    .setEffects(Effects(audioProcessors, clipVideoEffects))
                    .build()
            }
        }

        val compositionVideoEffects = mutableListOf<Effect>()
        if (state.kenBurnsConfig.enabled) {
            compositionVideoEffects.add(
                KenBurnsMotionGlEffect(
                    config = state.kenBurnsConfig,
                    beatPeakTimesMs = beatPeaksMs,
                )
            )
        }
        if (state.copyrightShield.enabled ||
            state.copyrightShield.bloodFilterEnabled ||
            state.copyrightShield.cinemaParallaxEnabled ||
            state.copyrightShield.smooth60FpsEnabled ||
            state.copyrightShield.aiSuperResEnabled
        ) {
            compositionVideoEffects.add(CopyrightShieldGlEffect(state.copyrightShield))
        }
        val mask = state.hardsubMask
        if (mask.enabled && (mask.mode == HardsubMaskMode.BLUR_MASK || mask.mode == HardsubMaskMode.MOSAIC_PIXEL)) {
            compositionVideoEffects.add(HardsubBlurGlEffect(mask))
        }

        val initialExportSize = CanvasLayoutMath.computeExportDimensions(
            canvasRatio = state.canvasRatio,
            sourceWidth = boundedW,
            sourceHeight = boundedH,
            targetLongEdgePx = upscaleLongEdgePx,
        )
        val overlays = mutableListOf<androidx.media3.effect.TextureOverlay>()
        if (mask.enabled && (mask.mode == HardsubMaskMode.SOLID_BAR || mask.mode == HardsubMaskMode.FEATHERED_BAR)) {
            overlays.add(HardsubCoverBitmapOverlay(mask))
        }
        if (state.subtitleStyle.enabled && effectiveCues.isNotEmpty()) {
            overlays.add(
                BurmeseSubtitleBitmapOverlay(
                    context = context,
                    cues = effectiveCues,
                    subtitleStyle = state.subtitleStyle,
                    initialVideoWidth = initialExportSize.width,
                    initialVideoHeight = initialExportSize.height,
                )
            )
        }
        val wm = state.watermarkConfig
        if (wm.enabled && (wm.text.isNotBlank() || watermarkLogoBitmap != null)) {
            overlays.add(
                ChannelWatermarkBitmapOverlay(
                    context = context,
                    config = wm,
                    logoBitmap = watermarkLogoBitmap,
                    font = state.subtitleStyle.font,
                )
            )
        }
        if (state.disclaimerConfig.enabled && state.disclaimerConfig.text.isNotBlank()) {
            overlays.add(
                DisclaimerBannerBitmapOverlay(
                    context = context,
                    text = state.disclaimerConfig.text,
                    font = state.subtitleStyle.font,
                )
            )
        }
        if (state.partBadge.enabled) {
            overlays.add(
                PartBadgeBitmapOverlay(
                    context = context,
                    config = state.partBadge,
                    font = state.subtitleStyle.font,
                )
            )
        }
        if (overlays.isNotEmpty()) {
            compositionVideoEffects.add(OverlayEffect(overlays))
        }

        val sequenceBuilder = EditedMediaItemSequence.Builder(editedItems)
        if (forceContinuousAudioTrack || validClips.any { it.isFreezeFrame }) {
            sequenceBuilder.experimentalSetForceAudioTrack(true)
        }
        val sequence = sequenceBuilder.build()
        return Composition.Builder(listOf(sequence))
            .setEffects(Effects(emptyList(), compositionVideoEffects))
            .build()
    }

    private suspend fun runTransformer(
        composition: Composition,
        outputFile: File,
        targetBitrateBps: Int = 0,
        targetLongEdgePx: Int = 0,
        highFramerate60Fps: Boolean = false,
        keyFrameIntervalSec: Float = 1.0f,
        onProgress: (Float) -> Unit,
    ) = suspendCancellableCoroutine<Unit> { continuation ->
        var progressJob: Job? = null
        val resolvedBitrateBps = when {
            targetBitrateBps > 0 -> targetBitrateBps
            targetLongEdgePx >= 3_840 -> 18_000_000
            targetLongEdgePx >= 2_560 -> 12_000_000
            targetLongEdgePx >= 1_920 -> 8_000_000
            else -> 5_500_000
        }
        val targetFps = if (highFramerate60Fps) 60 else 30
        val videoSettings = VideoEncoderSettings.Builder()
            .setBitrate(resolvedBitrateBps)
            .setiFrameIntervalSeconds(keyFrameIntervalSec.coerceIn(0.5f, 2.0f))
            .setEncoderPerformanceParameters(targetFps, 0)
            .build()
        val encoderFactory = DefaultEncoderFactory.Builder(context)
            .setEnableFallback(true)
            .setRequestedVideoEncoderSettings(videoSettings)
            .build()
        val transformer = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .setEncoderFactory(encoderFactory)
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    progressJob?.cancel()
                    onProgress(1f)
                    if (continuation.isActive) {
                        continuation.resume(Unit)
                    }
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException,
                ) {
                    progressJob?.cancel()
                    if (continuation.isActive) {
                        continuation.resumeWithException(exportException)
                    }
                }
            })
            .build()

        transformer.start(composition, outputFile.absolutePath)

        val holder = ProgressHolder()
        progressJob = CoroutineScope(Dispatchers.Main).launch {
            while (isActive && continuation.isActive) {
                val state = transformer.getProgress(holder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    onProgress((holder.progress / 100f).coerceIn(0f, 0.99f))
                }
                delay(250L)
            }
        }

        continuation.invokeOnCancellation {
            progressJob.cancel()
            transformer.cancel()
        }
    }
}

@OptIn(UnstableApi::class)
private class BurmeseSubtitleBitmapOverlay(
    context: Context,
    private val cues: List<SrtCue>,
    private val subtitleStyle: SubtitleStyleConfig,
    initialVideoWidth: Int = 1280,
    initialVideoHeight: Int = 720,
) : BitmapOverlay() {

    private var videoWidth: Int = initialVideoWidth.coerceAtLeast(64)
    private var videoHeight: Int = initialVideoHeight.coerceAtLeast(64)

    private val typeface: Typeface = runCatching {
        val base = ResourcesCompat.getFont(context, subtitleStyle.font.fontResId)
            ?: Typeface.DEFAULT_BOLD
        Typeface.create(base, Typeface.BOLD)
    }.getOrNull() ?: Typeface.DEFAULT_BOLD

    private val resolvedTypeface: Typeface = runCatching {
        val base = ResourcesCompat.getFont(context, subtitleStyle.font.fontResId)
            ?: Typeface.DEFAULT
        if (subtitleStyle.boldText) Typeface.create(base, Typeface.BOLD) else base
    }.getOrNull() ?: if (subtitleStyle.boldText) Typeface.DEFAULT_BOLD else Typeface.DEFAULT

    private val requiresFakeBold: Boolean = !typeface.isBold

    private val transparentBitmap: Bitmap by lazy {
        Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
    }

    private var cachedKey: String? = null
    private var cachedBitmap: Bitmap? = null

    override fun configure(videoSize: androidx.media3.common.util.Size) {
        super.configure(videoSize)
        val w = videoSize.width.coerceAtLeast(64)
        val h = videoSize.height.coerceAtLeast(64)
        if (w != videoWidth || h != videoHeight) {
            videoWidth = w
            videoHeight = h
            cachedKey = null
            cachedBitmap = null
        }
    }

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        val timeMs = presentationTimeUs / 1000L
        val activeCue = cues.firstOrNull { timeMs in it.startMs..it.endMs }
            ?: return transparentBitmap

        val style = subtitleStyle.captionAnimation
        val bilingual = AnimatedCaptionEngine.resolveCueLinesForDisplay(
            cue = activeCue,
            languageMode = subtitleStyle.languageMode,
            secondaryLineOnTop = subtitleStyle.secondaryLineOnTop,
        )
        val primaryText = if (bilingual.topIsSecondary) {
            bilingual.bottomLine ?: bilingual.topLine
        } else {
            bilingual.topLine
        }
        val secondaryText = if (bilingual.topIsSecondary) {
            bilingual.topLine
        } else {
            bilingual.bottomLine
        }

        if (style == CaptionAnimationStyle.STATIC) {
            val staticKey = buildString {
                append("${videoWidth}x${videoHeight}:STATIC:${activeCue.index}:${subtitleStyle.fontSizeSp}")
                append(":${subtitleStyle.languageMode.name}:${subtitleStyle.autoColorMode.name}")
                append(":${subtitleStyle.showBackgroundBox}:${subtitleStyle.boldText}:${subtitleStyle.shadowEnabled}")
                append(":${subtitleStyle.secondaryLineOnTop}:${subtitleStyle.textColorArgb}:${subtitleStyle.secondaryTextColorArgb}")
                append(":${(subtitleStyle.secondaryFontSizeScale * 100f).roundToInt()}")
                append(":${(subtitleStyle.letterSpacingSp * 10f).roundToInt()}")
                append(":${(subtitleStyle.lineGapDp * 10f).roundToInt()}")
                append(":${primaryText.hashCode()}:${secondaryText.orEmpty().hashCode()}")
            }
            if (cachedKey == staticKey && cachedBitmap != null) {
                return cachedBitmap!!
            }
            val rendered = renderStaticCueBitmap(
                cueIndex = activeCue.index,
                primaryText = primaryText,
                secondaryText = secondaryText,
            )
            cachedKey = staticKey
            cachedBitmap = rendered
            return rendered
        }

        val animCue = activeCue.copy(text = primaryText)
        val frame = AnimatedCaptionEngine.computeCueFrame(
            cue = animCue,
            timeMs = timeMs,
            style = subtitleStyle,
        )
        val key = "${videoWidth}x${videoHeight}:" + AnimatedCaptionEngine.computeExportCacheKey(
            cueIndex = activeCue.index,
            frame = frame,
            style = style,
            phraseGrouping = subtitleStyle.phraseGrouping,
            uppercaseEnglish = subtitleStyle.emphasizeUppercaseEnglish,
            styleConfig = subtitleStyle,
            secondaryText = secondaryText,
        )
        if (cachedKey == key && cachedBitmap != null) {
            return cachedBitmap!!
        }

        val rendered = renderAnimatedCueBitmap(
            cueIndex = activeCue.index,
            frame = frame,
            animationStyle = style,
            secondaryText = secondaryText,
        )
        cachedKey = key
        cachedBitmap = rendered
        return rendered
    }

    override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings {
        val (xBias, yBias) = AnimatedCaptionEngine.computeSubtitleBiasAlignment(subtitleStyle)
        return StaticOverlaySettings.Builder()
            .setOverlayFrameAnchor(xBias, -yBias)
            .setBackgroundFrameAnchor(xBias, -yBias)
            .build()
    }

    private fun renderStaticCueBitmap(
        cueIndex: Int,
        primaryText: String,
        secondaryText: String?,
    ): Bitmap {
        val barWidthPx = (videoWidth * AnimatedCaptionEngine.SUBTITLE_BAR_WIDTH_FRACTION)
            .roundToInt()
            .coerceAtLeast(96)
        val minDim = minOf(videoWidth, videoHeight).toFloat()
        val scaleFactor = (minDim / 420f).coerceIn(1.1f, 3.2f)
        val desiredTextSizePx = (subtitleStyle.fontSizeSp * scaleFactor).coerceIn(22f, 76f)
        val minTextSizePx = (10f * scaleFactor).coerceIn(12f, 28f)
        val borderWidthPx = (subtitleStyle.borderSizePx.coerceIn(0f, 8f) * scaleFactor * 1.35f)
        val strokePad = (borderWidthPx * 0.6f).coerceAtLeast(4f)
        val padH = (barWidthPx * 0.03f).coerceIn(20f, 44f) + strokePad
        val padV = (desiredTextSizePx * 0.34f).coerceIn(14f, 26f) + strokePad
        val maxInnerWidth = (barWidthPx - padH * 2f - borderWidthPx).coerceAtLeast(48f)
        val letterSpacingEm = (subtitleStyle.letterSpacingSp / subtitleStyle.fontSizeSp.coerceAtLeast(10f)).coerceIn(0f, 0.35f)
        val regularTypeface = resolvedTypeface

        val singleLineText = AnimatedCaptionEngine.formatWordForDisplay(
            word = AnimatedCaptionEngine.normalizeSingleLineText(primaryText),
            emphasizeUppercaseEnglish = subtitleStyle.emphasizeUppercaseEnglish,
        )

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AnimatedCaptionEngine.resolveAutoColorArgb(
                mode = subtitleStyle.autoColorMode,
                cueIndex = cueIndex,
                wordIndex = 0,
                fallbackArgb = subtitleStyle.textColorArgb,
            ).toInt()
            textSize = desiredTextSizePx
            typeface = regularTypeface
            isFakeBoldText = subtitleStyle.boldText && requiresFakeBold
            letterSpacing = letterSpacingEm
        }

        val desiredMeasuredW = textPaint.measureText(singleLineText)
        var fittedTextSizePx = AnimatedCaptionEngine.computeAutoFitTextSize(
            desiredSize = desiredTextSizePx,
            minSize = minTextSizePx,
            availableWidth = maxInnerWidth,
            measuredWidthAtDesired = desiredMeasuredW,
        )
        textPaint.textSize = fittedTextSizePx
        while (textPaint.measureText(singleLineText) > maxInnerWidth && textPaint.textSize > minTextSizePx) {
            fittedTextSizePx = (textPaint.textSize * 0.94f).coerceAtLeast(minTextSizePx)
            textPaint.textSize = fittedTextSizePx
            if (fittedTextSizePx <= minTextSizePx) break
        }
        if (subtitleStyle.shadowEnabled) {
            textPaint.setShadowLayer(4f, 0f, 2f, 0xCC000000.toInt())
        } else {
            textPaint.clearShadowLayer()
        }

        val fm = textPaint.fontMetrics
        val primaryLineHeight = (fm.descent - fm.ascent).coerceAtLeast(fittedTextSizePx)

        val cleanSec = secondaryText?.trim()?.takeIf { it.isNotEmpty() }?.let {
            AnimatedCaptionEngine.formatWordForDisplay(
                word = AnimatedCaptionEngine.normalizeSingleLineText(it),
                emphasizeUppercaseEnglish = subtitleStyle.emphasizeUppercaseEnglish,
            )
        }
        val secPaint = if (cleanSec != null) {
            val secDesired = (fittedTextSizePx * subtitleStyle.secondaryFontSizeScale.coerceIn(0.6f, 1.0f)).coerceAtLeast(minTextSizePx * 0.85f)
            TextPaint(textPaint).apply {
                textSize = secDesired
                color = AnimatedCaptionEngine.resolveAutoColorArgb(
                    mode = subtitleStyle.autoColorMode,
                    cueIndex = cueIndex + 2,
                    wordIndex = 0,
                    fallbackArgb = subtitleStyle.secondaryTextColorArgb,
                ).toInt()
                val secW = measureText(cleanSec)
                if (secW > maxInnerWidth && secW > 0f) {
                    textSize = (secDesired * (maxInnerWidth / secW) * 0.96f).coerceAtLeast(minTextSizePx * 0.78f)
                }
            }
        } else {
            null
        }
        val secFm = secPaint?.fontMetrics
        val secLineHeight = if (secFm != null) (secFm.descent - secFm.ascent).coerceAtLeast(12f) else 0f
        val lineGapPx = if (cleanSec != null) (subtitleStyle.lineGapDp.coerceIn(0f, 10f) * scaleFactor) else 0f

        val bmpWidth = barWidthPx
        val totalTextH = primaryLineHeight + (if (cleanSec != null) lineGapPx + secLineHeight else 0f)
        val bmpHeight = (totalTextH + padV * 2f).roundToInt().coerceAtLeast(28)
        val bitmap = Bitmap.createBitmap(bmpWidth, bmpHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgArgb = subtitleStyle.backgroundColorArgb.toInt()
        if (subtitleStyle.showBackgroundBox && Color.alpha(bgArgb) > 0) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = bgArgb
                style = Paint.Style.FILL
            }
            val radius = (subtitleStyle.backgroundCornerRadiusDp * scaleFactor)
                .coerceIn(6f, bmpHeight / 2f)
            canvas.drawRoundRect(
                RectF(0f, 0f, bmpWidth.toFloat(), bmpHeight.toFloat()),
                radius,
                radius,
                bgPaint,
            )
        }

        val topStartY = (bmpHeight - totalTextH) / 2f
        val primaryTopY = if (cleanSec != null && subtitleStyle.secondaryLineOnTop) {
            topStartY + secLineHeight + lineGapPx
        } else {
            topStartY
        }
        val secTopY = if (cleanSec != null && subtitleStyle.secondaryLineOnTop) {
            topStartY
        } else {
            topStartY + primaryLineHeight + lineGapPx
        }

        val primaryBaselineY = primaryTopY - fm.ascent

        if (subtitleStyle.autoColorMode == com.example.model.AutoColorPaletteMode.AUTO_RAINBOW_WORDS) {
            val words = AnimatedCaptionEngine.tokenizeForAnimation(singleLineText)
            val spaceW = textPaint.textSize * 0.25f
            val wordWidths = words.map { textPaint.measureText(it) }
            val totalW = wordWidths.sum() + (words.size - 1).coerceAtLeast(0) * spaceW
            var x = ((bmpWidth - totalW) / 2f).coerceAtLeast(padH)
            words.forEachIndexed { idx, w ->
                if (borderWidthPx > 0.4f) {
                    val strokePaint = TextPaint(textPaint).apply {
                        clearShadowLayer()
                        style = Paint.Style.STROKE
                        strokeWidth = borderWidthPx
                        strokeJoin = Paint.Join.ROUND
                        strokeCap = Paint.Cap.ROUND
                        color = subtitleStyle.borderColorArgb.toInt()
                    }
                    canvas.drawText(w, x, primaryBaselineY, strokePaint)
                }
                textPaint.color = AnimatedCaptionEngine.resolveAutoColorArgb(
                    mode = subtitleStyle.autoColorMode,
                    cueIndex = cueIndex,
                    wordIndex = idx,
                    fallbackArgb = subtitleStyle.textColorArgb,
                ).toInt()
                canvas.drawText(w, x, primaryBaselineY, textPaint)
                x += wordWidths[idx] + spaceW
            }
        } else {
            val measuredW = textPaint.measureText(singleLineText)
            val textX = ((bmpWidth - measuredW) / 2f).coerceAtLeast(padH)
            if (borderWidthPx > 0.4f) {
                val strokePaint = TextPaint(textPaint).apply {
                    clearShadowLayer()
                    style = Paint.Style.STROKE
                    strokeWidth = borderWidthPx
                    strokeJoin = Paint.Join.ROUND
                    strokeCap = Paint.Cap.ROUND
                    color = subtitleStyle.borderColorArgb.toInt()
                }
                canvas.drawText(singleLineText, textX, primaryBaselineY, strokePaint)
            }
            canvas.drawText(singleLineText, textX, primaryBaselineY, textPaint)
        }

        if (cleanSec != null && secPaint != null && secFm != null) {
            val secBaselineY = secTopY - secFm.ascent
            val secX = ((bmpWidth - secPaint.measureText(cleanSec)) / 2f).coerceAtLeast(padH)
            if (borderWidthPx > 0.4f) {
                val secStroke = TextPaint(secPaint).apply {
                    clearShadowLayer()
                    style = Paint.Style.STROKE
                    strokeWidth = (borderWidthPx * 0.85f).coerceAtLeast(0.5f)
                    strokeJoin = Paint.Join.ROUND
                    strokeCap = Paint.Cap.ROUND
                    color = subtitleStyle.borderColorArgb.toInt()
                }
                canvas.drawText(cleanSec, secX, secBaselineY, secStroke)
            }
            canvas.drawText(cleanSec, secX, secBaselineY, secPaint)
        }

        return bitmap
    }

    private data class WordLineToken(
        val globalIndex: Int,
        val word: String,
        val width: Float,
    )

    private fun renderAnimatedCueBitmap(
        cueIndex: Int,
        frame: AnimatedCueFrame,
        animationStyle: CaptionAnimationStyle,
        secondaryText: String?,
    ): Bitmap {
        val barWidthPx = (videoWidth * AnimatedCaptionEngine.SUBTITLE_BAR_WIDTH_FRACTION)
            .roundToInt()
            .coerceAtLeast(96)
        val minDim = minOf(videoWidth, videoHeight).toFloat()
        val scaleFactor = (minDim / 420f).coerceIn(1.1f, 3.2f)
        val desiredTextSizePx = (subtitleStyle.fontSizeSp * scaleFactor).coerceIn(22f, 76f)
        val minTextSizePx = (10f * scaleFactor).coerceIn(12f, 28f)
        val borderWidthPx = (subtitleStyle.borderSizePx.coerceIn(0f, 8f) * scaleFactor * 1.35f)
        val strokePad = (borderWidthPx * 0.6f).coerceAtLeast(4f)
        val padH = (barWidthPx * 0.03f).coerceIn(20f, 44f) + strokePad
        val padV = (desiredTextSizePx * 0.36f).coerceIn(16f, 28f) + strokePad
        val maxInnerWidth = (barWidthPx - padH * 2f - borderWidthPx).coerceAtLeast(48f)
        val letterSpacingEm = (subtitleStyle.letterSpacingSp / subtitleStyle.fontSizeSp.coerceAtLeast(10f)).coerceIn(0f, 0.35f)
        val basePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = desiredTextSizePx
            typeface = resolvedTypeface
            isFakeBoldText = subtitleStyle.boldText && (requiresFakeBold || animationStyle == CaptionAnimationStyle.HORMOZI_PUNCH)
            letterSpacing = letterSpacingEm
        }

        val rawWords = if (animationStyle == CaptionAnimationStyle.WORD_REVEAL) {
            val revealLimit = (frame.visibleActiveWordIndex + 1).coerceIn(1, frame.visibleWords.size.coerceAtLeast(1))
            frame.visibleWords.take(revealLimit)
        } else {
            frame.visibleWords
        }
        val displayWords = rawWords.map {
            AnimatedCaptionEngine.formatWordForDisplay(it, subtitleStyle.emphasizeUppercaseEnglish)
        }

        val wordBoxExtra = if (
            animationStyle == CaptionAnimationStyle.WORD_BOX ||
            animationStyle == CaptionAnimationStyle.KARAOKE_POP_PILL
        ) 24f else 0f
        val bounceExtra = if (
            animationStyle == CaptionAnimationStyle.POP_BOUNCE ||
            animationStyle == CaptionAnimationStyle.HORMOZI_PUNCH ||
            animationStyle == CaptionAnimationStyle.KARAOKE_POP_PILL
        ) {
            maxInnerWidth * 0.06f
        } else {
            0f
        }

        fun measureTokensAtSize(sizePx: Float): Pair<List<WordLineToken>, Float> {
            basePaint.textSize = sizePx
            val spacing = sizePx * 0.25f
            val tokens = displayWords.mapIndexed { idx, word ->
                WordLineToken(idx, word, basePaint.measureText(word).coerceAtLeast(10f))
            }
            val totalW = tokens.sumOf { it.width.toDouble() }.toFloat() +
                (tokens.size - 1).coerceAtLeast(0) * spacing +
                wordBoxExtra +
                bounceExtra
            return tokens to totalW
        }

        val (_, desiredTotalW) = measureTokensAtSize(desiredTextSizePx)
        var fittedSizePx = AnimatedCaptionEngine.computeAutoFitTextSize(
            desiredSize = desiredTextSizePx,
            minSize = minTextSizePx,
            availableWidth = maxInnerWidth,
            measuredWidthAtDesired = desiredTotalW,
        )
        var (lineTokens, totalLineWithExtrasW) = measureTokensAtSize(fittedSizePx)
        while (totalLineWithExtrasW > maxInnerWidth && fittedSizePx > minTextSizePx) {
            fittedSizePx = (fittedSizePx * 0.94f).coerceAtLeast(minTextSizePx)
            val measured = measureTokensAtSize(fittedSizePx)
            lineTokens = measured.first
            totalLineWithExtrasW = measured.second
            if (fittedSizePx <= minTextSizePx) break
        }

        basePaint.textSize = fittedSizePx
        val tokenSpacing = fittedSizePx * 0.25f
        val strokePaint = if (borderWidthPx > 0.4f) {
            TextPaint(basePaint).apply {
                style = Paint.Style.STROKE
                strokeWidth = borderWidthPx
                strokeJoin = Paint.Join.ROUND
                strokeCap = Paint.Cap.ROUND
                color = subtitleStyle.borderColorArgb.toInt()
            }
        } else {
            null
        }

        val fm = basePaint.fontMetrics
        val lineHeight = (fm.descent - fm.ascent) + 16f
        val cleanSec = secondaryText?.trim()?.takeIf { it.isNotEmpty() }?.let {
            AnimatedCaptionEngine.formatWordForDisplay(
                word = AnimatedCaptionEngine.normalizeSingleLineText(it),
                emphasizeUppercaseEnglish = subtitleStyle.emphasizeUppercaseEnglish,
            )
        }
        val secPaint = if (cleanSec != null) {
            val secDesired = (fittedSizePx * subtitleStyle.secondaryFontSizeScale.coerceIn(0.6f, 1.0f)).coerceAtLeast(minTextSizePx * 0.85f)
            TextPaint(basePaint).apply {
                textSize = secDesired
                color = AnimatedCaptionEngine.resolveAutoColorArgb(
                    mode = subtitleStyle.autoColorMode,
                    cueIndex = cueIndex + 2,
                    wordIndex = 0,
                    fallbackArgb = subtitleStyle.secondaryTextColorArgb,
                ).toInt()
                val secW = measureText(cleanSec)
                if (secW > maxInnerWidth && secW > 0f) {
                    textSize = (secDesired * (maxInnerWidth / secW) * 0.96f).coerceAtLeast(minTextSizePx * 0.78f)
                }
                if (subtitleStyle.shadowEnabled) {
                    setShadowLayer(4f, 0f, 2f, 0xCC000000.toInt())
                } else {
                    clearShadowLayer()
                }
            }
        } else {
            null
        }
        val secFm = secPaint?.fontMetrics
        val secLineHeight = if (secFm != null) (secFm.descent - secFm.ascent) + 8f else 0f
        val lineGapPx = if (cleanSec != null) (subtitleStyle.lineGapDp.coerceIn(0f, 10f) * scaleFactor) else 0f

        val totalBlockHeight = lineHeight + (if (cleanSec != null) secLineHeight + lineGapPx else 0f)
        val bmpWidth = barWidthPx
        val bmpHeight = (totalBlockHeight + padV * 2f).roundToInt().coerceAtLeast(28)
        val bitmap = Bitmap.createBitmap(bmpWidth, bmpHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgArgb = subtitleStyle.backgroundColorArgb.toInt()
        if (subtitleStyle.showBackgroundBox && Color.alpha(bgArgb) > 0) {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = bgArgb
                style = Paint.Style.FILL
            }
            val radius = (subtitleStyle.backgroundCornerRadiusDp * scaleFactor)
                .coerceIn(6f, bmpHeight / 2f)
            canvas.drawRoundRect(
                RectF(0f, 0f, bmpWidth.toFloat(), bmpHeight.toFloat()),
                radius,
                radius,
                bgPaint,
            )
        }

        val totalLineW = lineTokens.sumOf { it.width.toDouble() }.toFloat() +
            (lineTokens.size - 1).coerceAtLeast(0) * tokenSpacing
        var cursorX = ((bmpWidth - totalLineW) / 2f).coerceAtLeast(padH)
        val blockTopY = (bmpHeight - totalBlockHeight) / 2f
        val lineTop = if (cleanSec != null && subtitleStyle.secondaryLineOnTop) {
            blockTopY + secLineHeight + lineGapPx
        } else {
            blockTopY
        }
        val baselineY = lineTop + (lineHeight / 2f) - ((fm.ascent + fm.descent) / 2f)
        val animCenterY = lineTop + (lineHeight / 2f)

        lineTokens.forEach { token ->
            val isActive = token.globalIndex == frame.visibleActiveWordIndex
            val isSpoken = token.globalIndex < frame.visibleActiveWordIndex
            val tokenBaseArgb = AnimatedCaptionEngine.resolveAutoColorArgb(
                mode = subtitleStyle.autoColorMode,
                cueIndex = cueIndex,
                wordIndex = token.globalIndex,
                fallbackArgb = subtitleStyle.textColorArgb,
            )
            val tokenHighlightArgb = if (subtitleStyle.autoColorMode == com.example.model.AutoColorPaletteMode.SINGLE_COLOR) {
                subtitleStyle.highlightColorArgb
            } else {
                tokenBaseArgb
            }
            val tokenBaseColor = tokenBaseArgb.toInt()
            val tokenHighlightColor = tokenHighlightArgb.toInt()
            val boxPillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = tokenHighlightColor
                style = Paint.Style.FILL
            }

            when (animationStyle) {
                CaptionAnimationStyle.WORD_BOX -> {
                    if (isActive) {
                        val pillRect = RectF(
                            cursorX - 10f,
                            lineTop + 2f,
                            cursorX + token.width + 10f,
                            lineTop + lineHeight - 4f,
                        )
                        canvas.drawRoundRect(pillRect, 14f, 14f, boxPillPaint)
                        basePaint.clearShadowLayer()
                        basePaint.color = AnimatedCaptionEngine.contrastInkOnColor(tokenHighlightArgb).toInt()
                    } else {
                        strokePaint?.let { canvas.drawText(token.word, cursorX, baselineY, it) }
                        if (subtitleStyle.shadowEnabled) {
                            basePaint.setShadowLayer(4f, 0f, 2f, 0xCC000000.toInt())
                        } else {
                            basePaint.clearShadowLayer()
                        }
                        basePaint.color = tokenBaseColor
                    }
                    canvas.drawText(token.word, cursorX, baselineY, basePaint)
                }

                CaptionAnimationStyle.KARAOKE_GLOW -> {
                    strokePaint?.let { canvas.drawText(token.word, cursorX, baselineY, it) }
                    if (isActive) {
                        basePaint.color = tokenHighlightColor
                        if (subtitleStyle.shadowEnabled) {
                            basePaint.setShadowLayer(14f, 0f, 0f, tokenHighlightColor)
                        } else {
                            basePaint.clearShadowLayer()
                        }
                    } else if (isSpoken) {
                        basePaint.color = tokenHighlightColor
                        if (subtitleStyle.shadowEnabled) {
                            basePaint.setShadowLayer(4f, 0f, 2f, 0xAA000000.toInt())
                        } else {
                            basePaint.clearShadowLayer()
                        }
                    } else {
                        val muted = Color.argb(
                            (Color.alpha(tokenBaseColor) * 0.78f).roundToInt(),
                            Color.red(tokenBaseColor),
                            Color.green(tokenBaseColor),
                            Color.blue(tokenBaseColor),
                        )
                        basePaint.color = muted
                        if (subtitleStyle.shadowEnabled) {
                            basePaint.setShadowLayer(4f, 0f, 2f, 0xAA000000.toInt())
                        } else {
                            basePaint.clearShadowLayer()
                        }
                    }
                    canvas.drawText(token.word, cursorX, baselineY, basePaint)
                }

                CaptionAnimationStyle.POP_BOUNCE -> {
                    if (isActive) {
                        val cx = cursorX + token.width / 2f
                        canvas.save()
                        canvas.scale(frame.bounceScale, frame.bounceScale, cx, animCenterY)
                        strokePaint?.let { canvas.drawText(token.word, cursorX, baselineY, it) }
                        basePaint.color = tokenHighlightColor
                        if (subtitleStyle.shadowEnabled) {
                            basePaint.setShadowLayer(8f, 0f, 3f, 0xDD000000.toInt())
                        } else {
                            basePaint.clearShadowLayer()
                        }
                        canvas.drawText(token.word, cursorX, baselineY, basePaint)
                        canvas.restore()
                    } else {
                        strokePaint?.let { canvas.drawText(token.word, cursorX, baselineY, it) }
                        basePaint.color = tokenBaseColor
                        if (subtitleStyle.shadowEnabled) {
                            basePaint.setShadowLayer(4f, 0f, 2f, 0xAA000000.toInt())
                        } else {
                            basePaint.clearShadowLayer()
                        }
                        canvas.drawText(token.word, cursorX, baselineY, basePaint)
                    }
                }

                CaptionAnimationStyle.HORMOZI_PUNCH,
                CaptionAnimationStyle.WORD_REVEAL -> {
                    if (isActive) {
                        val cx = cursorX + token.width / 2f
                        val slidePx = frame.slideOffsetFraction * (lineHeight * 0.16f)
                        canvas.save()
                        canvas.translate(0f, slidePx)
                        canvas.scale(frame.bounceScale, frame.bounceScale, cx, animCenterY)
                        strokePaint?.let { canvas.drawText(token.word, cursorX, baselineY, it) }
                        basePaint.color = tokenHighlightColor
                        if (subtitleStyle.shadowEnabled) {
                            basePaint.setShadowLayer(10f, 0f, 4f, 0xDD000000.toInt())
                        } else {
                            basePaint.clearShadowLayer()
                        }
                        canvas.drawText(token.word, cursorX, baselineY, basePaint)
                        canvas.restore()
                    } else {
                        val dimFactor = if (isSpoken || animationStyle == CaptionAnimationStyle.WORD_REVEAL) 1.0f else 0.78f
                        val tokenColor = Color.argb(
                            (Color.alpha(tokenBaseColor) * dimFactor).roundToInt(),
                            Color.red(tokenBaseColor),
                            Color.green(tokenBaseColor),
                            Color.blue(tokenBaseColor),
                        )
                        strokePaint?.let { canvas.drawText(token.word, cursorX, baselineY, it) }
                        basePaint.color = tokenColor
                        if (subtitleStyle.shadowEnabled) {
                            basePaint.setShadowLayer(4f, 0f, 2f, 0xAA000000.toInt())
                        } else {
                            basePaint.clearShadowLayer()
                        }
                        canvas.drawText(token.word, cursorX, baselineY, basePaint)
                    }
                }

                CaptionAnimationStyle.KARAOKE_POP_PILL -> {
                    if (isActive) {
                        val cx = cursorX + token.width / 2f
                        val slidePx = frame.slideOffsetFraction * (lineHeight * 0.14f)
                        canvas.save()
                        canvas.translate(0f, slidePx)
                        canvas.scale(frame.bounceScale, frame.bounceScale, cx, animCenterY)
                        val pillRect = RectF(
                            cursorX - 11f,
                            lineTop + 2f,
                            cursorX + token.width + 11f,
                            lineTop + lineHeight - 4f,
                        )
                        canvas.drawRoundRect(pillRect, 15f, 15f, boxPillPaint)
                        basePaint.clearShadowLayer()
                        basePaint.color = AnimatedCaptionEngine.contrastInkOnColor(tokenHighlightArgb).toInt()
                        canvas.drawText(token.word, cursorX, baselineY, basePaint)
                        canvas.restore()
                    } else {
                        val dimFactor = if (isSpoken) 1.0f else 0.72f
                        val tokenColor = Color.argb(
                            (Color.alpha(tokenBaseColor) * dimFactor).roundToInt(),
                            Color.red(tokenBaseColor),
                            Color.green(tokenBaseColor),
                            Color.blue(tokenBaseColor),
                        )
                        strokePaint?.let { canvas.drawText(token.word, cursorX, baselineY, it) }
                        basePaint.color = tokenColor
                        if (subtitleStyle.shadowEnabled) {
                            basePaint.setShadowLayer(4f, 0f, 2f, 0xAA000000.toInt())
                        } else {
                            basePaint.clearShadowLayer()
                        }
                        canvas.drawText(token.word, cursorX, baselineY, basePaint)
                    }
                }

                CaptionAnimationStyle.STATIC -> Unit
            }
            cursorX += token.width + tokenSpacing
        }

        if (cleanSec != null && secPaint != null && secFm != null) {
            val secTopY = if (subtitleStyle.secondaryLineOnTop) {
                blockTopY
            } else {
                blockTopY + lineHeight + lineGapPx
            }
            val secBaselineY = secTopY + (secLineHeight / 2f) - ((secFm.ascent + secFm.descent) / 2f)
            val secX = ((bmpWidth - secPaint.measureText(cleanSec)) / 2f).coerceAtLeast(padH)
            if (borderWidthPx > 0.4f) {
                val secStroke = TextPaint(secPaint).apply {
                    clearShadowLayer()
                    style = Paint.Style.STROKE
                    strokeWidth = (borderWidthPx * 0.85f).coerceAtLeast(0.5f)
                    strokeJoin = Paint.Join.ROUND
                    strokeCap = Paint.Cap.ROUND
                    color = subtitleStyle.borderColorArgb.toInt()
                }
                canvas.drawText(cleanSec, secX, secBaselineY, secStroke)
            }
            canvas.drawText(cleanSec, secX, secBaselineY, secPaint)
        }

        return bitmap
    }
}

@OptIn(UnstableApi::class)
private class ChannelWatermarkBitmapOverlay(
    context: Context,
    private val config: WatermarkConfig,
    private val logoBitmap: Bitmap?,
    font: BurmeseSubtitleFont,
) : BitmapOverlay() {

    private val renderedBitmap: Bitmap by lazy {
        val typeface = runCatching {
            ResourcesCompat.getFont(context, font.fontResId)
        }.getOrNull() ?: Typeface.DEFAULT_BOLD

        val scale = config.scale.coerceIn(0.6f, 1.6f)
        val alphaMultiplier = config.opacity.coerceIn(0.2f, 1.0f)
        val labelText = config.text.trim()

        val logoSize = if (logoBitmap != null) 46f * scale else 0f
        val textGap = if (logoBitmap != null && labelText.isNotEmpty()) 14f * scale else 0f
        val padH = 22f * scale
        val padV = 12f * scale

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb((255 * alphaMultiplier).roundToInt(), 255, 255, 255)
            textSize = 26f * scale
            this.typeface = typeface
        }
        val textW = if (labelText.isNotEmpty()) textPaint.measureText(labelText) else 0f
        val fm = textPaint.fontMetrics
        val textH = if (labelText.isNotEmpty()) (fm.descent - fm.ascent) else 0f

        val contentW = logoSize + textGap + textW
        val contentH = maxOf(logoSize, textH).coerceAtLeast(32f)
        val bmpW = (contentW + padH * 2f).roundToInt().coerceAtLeast(24)
        val bmpH = (contentH + padV * 2f).roundToInt().coerceAtLeast(24)

        Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888).also { bmp ->
            val canvas = Canvas(bmp)
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb((175 * alphaMultiplier).roundToInt(), 11, 8, 20)
                style = Paint.Style.FILL
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb((170 * alphaMultiplier).roundToInt(), 245, 196, 81)
                style = Paint.Style.STROKE
                strokeWidth = 2.2f * scale
            }
            val pillRect = RectF(2f, 2f, bmpW - 2f, bmpH - 2f)
            val cornerR = bmpH / 2f
            canvas.drawRoundRect(pillRect, cornerR, cornerR, bgPaint)
            canvas.drawRoundRect(pillRect, cornerR, cornerR, borderPaint)

            var cursorX = padH
            if (logoBitmap != null && logoSize > 0f) {
                val scaledLogo = Bitmap.createScaledBitmap(
                    logoBitmap,
                    logoSize.roundToInt().coerceAtLeast(16),
                    logoSize.roundToInt().coerceAtLeast(16),
                    true,
                )
                val topY = (bmpH - logoSize) / 2f
                val shaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    alpha = (255 * alphaMultiplier).roundToInt()
                    shader = BitmapShader(scaledLogo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
                }
                canvas.save()
                canvas.translate(cursorX, topY)
                val r = logoSize / 2f
                canvas.drawCircle(r, r, r, shaderPaint)
                canvas.restore()
                cursorX += logoSize + textGap
            }

            if (labelText.isNotEmpty()) {
                val baseline = (bmpH / 2f) - ((fm.ascent + fm.descent) / 2f)
                canvas.drawText(labelText, cursorX, baseline, textPaint)
            }
        }
    }

    override fun getBitmap(presentationTimeUs: Long): Bitmap = renderedBitmap

    override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings {
        val anchor = AnimatedCaptionEngine.computeWatermarkAnchor(config.position)
        return StaticOverlaySettings.Builder()
            .setOverlayFrameAnchor(anchor.overlayAnchorX, anchor.overlayAnchorY)
            .setBackgroundFrameAnchor(anchor.backgroundAnchorX, anchor.backgroundAnchorY)
            .build()
    }
}

@OptIn(UnstableApi::class)
private class DisclaimerBannerBitmapOverlay(
    context: Context,
    private val text: String,
    font: BurmeseSubtitleFont,
) : BitmapOverlay() {

    private val renderedBitmap: Bitmap by lazy {
        val typeface = runCatching {
            ResourcesCompat.getFont(context, font.fontResId)
        }.getOrNull() ?: Typeface.DEFAULT

        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xE6F5C451.toInt()
            textSize = 24f
            this.typeface = typeface
        }
        val maxW = 760
        val snippet = text.trim().take(120)
        val layout = StaticLayout.Builder
            .obtain(snippet, 0, snippet.length, paint, maxW)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(2)
            .build()

        val padH = 22f
        val padV = 10f
        val contentW = (0 until layout.lineCount)
            .maxOfOrNull { layout.getLineWidth(it) }
            ?.coerceAtLeast(180f)
            ?.coerceAtMost(maxW.toFloat())
            ?: 220f

        val w = (contentW + padH * 2f).toInt().coerceAtLeast(16)
        val h = (layout.height + padV * 2f).toInt().coerceAtLeast(16)
        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { bmp ->
            val canvas = Canvas(bmp)
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xAA090711.toInt()
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), 14f, 14f, bgPaint)
            canvas.save()
            canvas.translate((w - maxW) / 2f, padV)
            layout.draw(canvas)
            canvas.restore()
        }
    }

    override fun getBitmap(presentationTimeUs: Long): Bitmap = renderedBitmap

    override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings {
        return StaticOverlaySettings.Builder()
            .setOverlayFrameAnchor(0f, 0f)
            .setBackgroundFrameAnchor(0f, 0.86f)
            .build()
    }
}

@OptIn(UnstableApi::class)
private class HardsubCoverBitmapOverlay(
    private val config: HardsubMaskConfig,
) : BitmapOverlay() {

    private var videoWidth: Int = 1280
    private var videoHeight: Int = 720
    private var cachedKey: String? = null
    private var cachedBitmap: Bitmap? = null

    override fun configure(videoSize: androidx.media3.common.util.Size) {
        super.configure(videoSize)
        videoWidth = videoSize.width.coerceAtLeast(64)
        videoHeight = videoSize.height.coerceAtLeast(64)
    }

    override fun getBitmap(presentationTimeUs: Long): Bitmap {
        val key = "${videoWidth}x${videoHeight}:${config.mode.name}"
        if (cachedKey == key && cachedBitmap != null) {
            return cachedBitmap!!
        }

        val rect = HardsubMaskEngine.computeNormalizedRect(config)
        val bmpW = (videoWidth * rect.width).roundToInt().coerceIn(32, videoWidth)
        val bmpH = (videoHeight * rect.height).roundToInt().coerceIn(24, videoHeight)

        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val baseTint = config.tintColorArgb.toInt()
        val strength = config.intensity.coerceIn(0.3f, 1.0f)
        val alphaInt = (255 * strength).roundToInt().coerceIn(40, 255)
        val fullColor = Color.argb(
            alphaInt,
            Color.red(baseTint),
            Color.green(baseTint),
            Color.blue(baseTint),
        )
        val cornerPx = config.cornerRadiusDp * (videoHeight / 360f).coerceAtLeast(1f)
        val drawRect = RectF(0f, 0f, bmpW.toFloat(), bmpH.toFloat())

        if (config.mode == HardsubMaskMode.FEATHERED_BAR) {
            val transparent = Color.argb(
                0,
                Color.red(baseTint),
                Color.green(baseTint),
                Color.blue(baseTint),
            )
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = android.graphics.LinearGradient(
                    0f,
                    0f,
                    0f,
                    bmpH.toFloat(),
                    intArrayOf(transparent, fullColor, fullColor, transparent),
                    floatArrayOf(0f, 0.24f, 0.76f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRoundRect(drawRect, cornerPx, cornerPx, paint)
        } else {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fullColor
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(drawRect, cornerPx, cornerPx, paint)
        }

        cachedKey = key
        cachedBitmap = bmp
        return bmp
    }

    override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings {
        val (ndcX, ndcY) = HardsubMaskEngine.computeNdcCenter(config)
        return StaticOverlaySettings.Builder()
            .setOverlayFrameAnchor(0f, 0f)
            .setBackgroundFrameAnchor(ndcX, ndcY)
            .build()
    }
}

@OptIn(UnstableApi::class)
private class PartBadgeBitmapOverlay(
    context: Context,
    private val config: PartBadgeOverlayConfig,
    font: BurmeseSubtitleFont,
) : BitmapOverlay() {

    private val renderedBitmap: Bitmap = run {
        val typeface = runCatching {
            ResourcesCompat.getFont(context, font.fontResId)
        }.getOrNull() ?: Typeface.DEFAULT_BOLD

        val label = if (config.totalParts > 1) {
            "${config.prefixLabel} ${config.partNumber} / ${config.totalParts}"
        } else {
            "${config.prefixLabel} ${config.partNumber}"
        }

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF5C451.toInt()
            textSize = 34f
            isFakeBoldText = true
            this.typeface = typeface
        }
        val textW = textPaint.measureText(label)
        val fm = textPaint.fontMetrics
        val textH = (fm.descent - fm.ascent).coerceAtLeast(28f)
        val padH = 26f
        val padV = 14f
        val w = (textW + padH * 2f).toInt().coerceAtLeast(96)
        val h = (textH + padV * 2f).toInt().coerceAtLeast(44)

        Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { bmp ->
            val canvas = Canvas(bmp)
            val rect = RectF(2f, 2f, w - 2f, h - 2f)
            val radius = h / 2f
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xD90E081B.toInt()
                style = Paint.Style.FILL
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFF5C451.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            canvas.drawRoundRect(rect, radius, radius, bgPaint)
            canvas.drawRoundRect(rect, radius, radius, borderPaint)
            val baseline = padV - fm.ascent
            canvas.drawText(label, padH, baseline, textPaint)
        }
    }

    override fun getBitmap(presentationTimeUs: Long): Bitmap = renderedBitmap

    override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings {
        val overlayX = if (config.topRight) 1f else -1f
        val anchorX = if (config.topRight) 0.90f else -0.90f
        return StaticOverlaySettings.Builder()
            .setOverlayFrameAnchor(overlayX, 1f)
            .setBackgroundFrameAnchor(anchorX, 0.88f)
            .build()
    }
}
