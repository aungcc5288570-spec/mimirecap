package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Matrix
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.view.Surface as AndroidSurface
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoAwesomeMotion
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BrandingWatermark
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.runtime.rememberUpdatedState
import com.example.R
import com.example.data.AndroidAudioCodecHelper
import com.example.data.AnimatedCaptionEngine
import com.example.data.AutoHardsubScanState
import com.example.data.BatchSplitExportPlanner
import com.example.data.BgmMixerEngine
import com.example.data.CanvasLayoutMath
import com.example.data.CopyrightShieldEngine
import com.example.data.HardsubMaskPreset
import com.example.data.KenBurnsMotionEngine
import com.example.data.NormalizedCanvasLayout
import com.example.data.SrtFormatter
import com.example.data.TimelineEditorEngine
import com.example.data.UrlVideoDownloader
import com.example.model.AutoColorPaletteMode
import com.example.model.AutoDisclaimerConfig
import com.example.model.BgmMixerConfig
import com.example.model.BurmeseSubtitleFont
import com.example.model.CanvasAspectRatio
import com.example.model.CanvasBackgroundStyle
import com.example.model.CopyrightShieldConfig
import com.example.model.CopyrightShieldPreset
import com.example.model.DeviceSaveState
import com.example.model.HardsubMaskConfig
import com.example.model.KenBurnsMotionConfig
import com.example.model.KenBurnsMotionPreset
import com.example.model.OriginalAudioEnvelopeConfig
import com.example.model.ShieldColorTone
import com.example.model.SocialSafeZonePreset
import com.example.model.SplitExportDurationPreset
import com.example.model.SrtCue
import com.example.model.ExportResolutionPreset
import com.example.model.SubtitleLanguageMode
import com.example.model.SubtitleStyleConfig
import com.example.model.TimelineClip
import com.example.model.TimelineEditorState
import com.example.model.TimelineToolPanel
import com.example.model.VideoScaleMode
import com.example.model.WatermarkConfig
import com.example.model.WatermarkPosition
import com.example.ui.theme.CrimsonErrorDark
import com.example.ui.theme.CrimsonTintDark
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.EmeraldTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.GoldTintDark
import com.example.ui.theme.Obsidian800
import com.example.ui.theme.Obsidian900
import com.example.ui.theme.Obsidian950
import com.example.ui.theme.PureWhite
import com.example.ui.theme.PurpleAccent300
import com.example.ui.theme.PurpleAccent400
import com.example.ui.theme.PurpleBorder
import com.example.ui.theme.PurpleCardElevated
import com.example.ui.theme.PurpleCardSurface
import com.example.ui.theme.PurpleDeepBgBottom
import com.example.ui.theme.PurpleDeepBgMid
import com.example.ui.theme.PurpleDeepBgTop
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun VideoTimelineEditorScreen(
    state: TimelineEditorState,
    videoThumbnail: Bitmap? = null,
    onClose: () -> Unit,
    onSelectToolPanel: (TimelineToolPanel) -> Unit,
    onSelectClip: (String) -> Unit,
    onPlayheadChange: (Long) -> Unit,
    onTogglePlay: (Boolean) -> Unit,
    onSplitAtPlayhead: () -> Unit,
    onDeleteSelectedClip: () -> Unit,
    onSelectedClipSpeedChange: (Float) -> Unit,
    onUpdateSubtitleStyle: ((SubtitleStyleConfig) -> SubtitleStyleConfig) -> Unit,
    onDragSubtitle: (Float, Float) -> Unit = { _, _ -> },
    onSelectCanvasRatio: (CanvasAspectRatio) -> Unit,
    onSelectScaleMode: (VideoScaleMode) -> Unit = {},
    onSelectBackgroundStyle: (CanvasBackgroundStyle) -> Unit = {},
    onSelectCanvasBgColor: (Long) -> Unit,
    onResolvedSourceDimensions: (Int, Int) -> Unit = { _, _ -> },
    onApplyCropPreset: (String, Float?) -> Unit,
    onAdjustCropBounds: (Float, Float, Float) -> Unit,
    onResetCrop: () -> Unit,
    onExportVideo: () -> Unit,
    onSelectExportResolution: (ExportResolutionPreset) -> Unit = {},
    onSaveExportedVideo: () -> Unit,
    onSaveExportedToGallery: () -> Unit = {},
    onToggleDisclaimer: (Boolean) -> Unit = {},
    onUpdateDisclaimerText: (String) -> Unit = {},
    onResetDisclaimer: () -> Unit = {},
    onUpdateWatermark: ((WatermarkConfig) -> WatermarkConfig) -> Unit = {},
    onPickWatermarkLogo: () -> Unit = {},
    onClearWatermarkLogo: () -> Unit = {},
    onUpdateHardsubMask: ((HardsubMaskConfig) -> HardsubMaskConfig) -> Unit = {},
    onDragHardsubMask: (Float, Float) -> Unit = { _, _ -> },
    onApplyHardsubMaskPreset: (HardsubMaskPreset) -> Unit = {},
    onResetHardsubMask: () -> Unit = {},
    autoHardsubScanState: AutoHardsubScanState = AutoHardsubScanState.Idle,
    onAutoDetectHardsubMask: () -> Unit = {},
    onUpdateBgm: ((BgmMixerConfig) -> BgmMixerConfig) -> Unit = {},
    onPickBgmFile: () -> Unit = {},
    onClearBgmFile: () -> Unit = {},
    onResetBgm: () -> Unit = {},
    onUseCreatorSampleBgm: (() -> Unit)? = null,
    onUpdateOriginalAudioEnvelope: ((OriginalAudioEnvelopeConfig) -> OriginalAudioEnvelopeConfig) -> Unit = {},
    onUpdateKenBurnsConfig: ((KenBurnsMotionConfig) -> KenBurnsMotionConfig) -> Unit = {},
    onApplyKenBurnsPreset: (KenBurnsMotionPreset) -> Unit = {},
    onRefreshKenBurnsBeats: () -> Unit = {},
    onResetKenBurns: () -> Unit = {},
    onUpdateCopyrightShield: ((CopyrightShieldConfig) -> CopyrightShieldConfig) -> Unit = {},
    onApplyCopyrightShieldPreset: (CopyrightShieldPreset) -> Unit = {},
    onSliceTimelineWithShield: () -> Unit = {},
    onResetCopyrightShield: () -> Unit = {},
    onOpenThumbnailMaker: (Long) -> Unit = {},
    smartFairUseScore: Int? = null,
    onAutoFixSmartFairUse: (() -> Unit)? = null,
    onCancelExport: () -> Unit = {},
    onSelectBatchPreset: (SplitExportDurationPreset) -> Unit = {},
    onToggleBatchPartBadge: (Boolean) -> Unit = {},
    onExportBatchSplitParts: () -> Unit = {},
    onSaveAllBatchPartsToGallery: () -> Unit = {},
    onSaveSingleBatchPartToGallery: (Int) -> Unit = {},
    onToggleFastProxy: () -> Unit = {},
    onSelectSafeZonePreset: (SocialSafeZonePreset) -> Unit = {},
    onCycleSafeZonePreset: () -> Unit = {},
    onSnapSubtitleToSafeZone: () -> Unit = {},
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onDismissRetentionBanner: () -> Unit = {},
    onOpenExportComplete: () -> Unit = {},
    onFreezeFrameAtPlayhead: () -> Unit = {},
    onApplyAiHook: () -> Unit = {},
    onRemoveAiHook: () -> Unit = {},
    onTranslateSubtitlesToEnglish: () -> Unit = {},
    onUpdateSubtitleCueText: (Int, String, String) -> Unit = { _, _, _ -> },
) {
    BackHandler(onBack = onClose)

    var showFullscreenPreview by remember { mutableStateOf(false) }

    val context = LocalContext.current
    var showExportResolutionModal by remember { mutableStateOf(false) }
    val startSingleExportWithPermission = rememberBackgroundExportStarter(onLaunchExport = onExportVideo)
    val totalMs = state.totalDurationMs.coerceAtLeast(1_000L)
    val selectedClip = state.clips.firstOrNull { it.id == state.selectedClipId } ?: state.clips.firstOrNull()
    val ranges = remember(state.clips) { TimelineEditorEngine.computeClipRanges(state.clips) }
    val activeCue = remember(state.subtitleCues, state.playheadMs) {
        state.subtitleCues.firstOrNull { state.playheadMs in it.startMs..it.endMs }
    }
    val mergedSpeechWindows = remember(state.subtitleCues) {
        BgmMixerEngine.mergeAndPadWindows(
            windows = state.subtitleCues.map { it.startMs..it.endMs },
            padMs = 60L,
        )
    }

    var videoPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlayerPrepared by remember { mutableStateOf(false) }
    var bgmPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isBgmPrepared by remember { mutableStateOf(false) }
    val bgmGen = remember { AtomicInteger(0) }

    val latestBgmConfig by rememberUpdatedState(state.bgmConfig)
    val latestOriginalEnvelope by rememberUpdatedState(state.originalAudioEnvelope)
    val latestMergedWindows by rememberUpdatedState(mergedSpeechWindows)
    val latestIsPlaying by rememberUpdatedState(state.isPlaying)

    val mappedPos = remember(state.clips, state.playheadMs) {
        TimelineEditorEngine.mapTimelineMsToSourceMs(state.clips, state.playheadMs)
    }

    LaunchedEffect(
        state.isOpen,
        state.bgmConfig.enabled,
        state.bgmConfig.moodPreset,
        state.bgmConfig.customAudioPath,
    ) {
        val myGen = bgmGen.incrementAndGet()
        val oldBgm = bgmPlayer
        bgmPlayer = null
        isBgmPrepared = false
        runCatching {
            if (oldBgm?.isPlaying == true) oldBgm.stop()
        }
        runCatching { oldBgm?.release() }

        if (!state.isOpen || !state.bgmConfig.enabled) return@LaunchedEffect

        val file = AndroidAudioCodecHelper.resolvePlayableBgmFile(context, state.bgmConfig)
            ?: return@LaunchedEffect
        val mp = MediaPlayer()
        bgmPlayer = mp
        runCatching {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.setDataSource(context, Uri.fromFile(file))
            mp.isLooping = state.bgmConfig.loopToFitVideo
            val initVol = state.bgmConfig.bgmVolume.coerceIn(0f, 1f)
            mp.setVolume(initVol, initVol)
            mp.setOnPreparedListener { preparedMp ->
                if (bgmGen.get() != myGen || bgmPlayer !== preparedMp) {
                    runCatching { preparedMp.release() }
                    return@setOnPreparedListener
                }
                isBgmPrepared = true
                if (latestIsPlaying) {
                    runCatching { preparedMp.start() }
                }
            }
            mp.setOnErrorListener { _, _, _ ->
                if (bgmGen.get() == myGen) {
                    isBgmPrepared = false
                }
                true
            }
            mp.prepareAsync()
        }.onFailure {
            if (bgmPlayer === mp) bgmPlayer = null
            runCatching { mp.release() }
        }
    }

    DisposableEffect(state.isOpen) {
        onDispose {
            bgmGen.incrementAndGet()
            isPlayerPrepared = false
            isBgmPrepared = false
            val vp = videoPlayer
            val bp = bgmPlayer
            videoPlayer = null
            bgmPlayer = null
            runCatching {
                if (vp?.isPlaying == true) vp.stop()
            }
            runCatching { vp?.release() }
            runCatching {
                if (bp?.isPlaying == true) bp.stop()
            }
            runCatching { bp?.release() }
        }
    }

    // Drive timeline playback across split & speed-scaled clips + live BGM auto-ducking
    LaunchedEffect(state.isPlaying, state.clips, totalMs, isPlayerPrepared, isBgmPrepared) {
        if (state.isPlaying) {
            var cursor = state.playheadMs
            var lastAppliedSpeed = Float.NaN
            var lastAppliedOrigPitch = Float.NaN
            var lastAppliedBgmPitch = Float.NaN
            runCatching {
                if (isBgmPrepared && bgmPlayer?.isPlaying == false) {
                    val dur = bgmPlayer?.duration ?: 0
                    if (dur > 0) {
                        val targetBgmMs = if (latestBgmConfig.loopToFitVideo) {
                            (cursor % dur).toInt()
                        } else {
                            cursor.toInt().coerceIn(0, dur)
                        }
                        bgmPlayer?.seekTo(targetBgmMs)
                    }
                    bgmPlayer?.start()
                }
            }
            while (state.isPlaying) {
                val mapped = TimelineEditorEngine.mapTimelineMsToSourceMs(state.clips, cursor)
                val activeClip = mapped?.clip
                videoPlayer?.let { vp ->
                    if (activeClip?.isFreezeFrame == true) {
                        runCatching { if (vp.isPlaying) vp.pause() }
                    } else if (isPlayerPrepared && activeClip?.sourceUri != null) {
                        runCatching {
                            if (!vp.isPlaying) {
                                vp.seekTo(mapped.sourcePositionMs.toInt())
                                vp.start()
                            } else {
                                val delta = abs(vp.currentPosition.toLong() - mapped.sourcePositionMs)
                                if (delta > 320L) {
                                    vp.seekTo(mapped.sourcePositionMs.toInt())
                                }
                            }
                            val targetSpeed = activeClip.speed.coerceIn(0.5f, 2.0f)
                            val targetPitch = latestOriginalEnvelope.originalPitchShift.coerceIn(0.92f, 1.08f)
                            if (lastAppliedSpeed.isNaN() ||
                                abs(targetSpeed - lastAppliedSpeed) > 0.01f ||
                                lastAppliedOrigPitch.isNaN() ||
                                abs(targetPitch - lastAppliedOrigPitch) > 0.01f
                            ) {
                                vp.playbackParams = PlaybackParams().setSpeed(targetSpeed).setPitch(targetPitch)
                                lastAppliedSpeed = targetSpeed
                                lastAppliedOrigPitch = targetPitch
                            }
                        }
                    }
                }
                val origGain = BgmMixerEngine.computeOriginalBackgroundGainAtMs(
                    positionMs = cursor,
                    mergedSpeechWindowsMs = latestMergedWindows,
                    config = latestOriginalEnvelope,
                )
                runCatching {
                    if (isPlayerPrepared) {
                        videoPlayer?.setVolume(origGain, origGain)
                    }
                }
                if (isBgmPrepared && bgmPlayer != null) {
                    val targetVol = BgmMixerEngine.computeBgmGainAtMs(
                        positionMs = cursor,
                        totalDurationMs = totalMs,
                        mergedSpeechWindowsMs = latestMergedWindows,
                        config = latestBgmConfig,
                    )
                    runCatching {
                        bgmPlayer?.setVolume(targetVol, targetVol)
                        val targetBgmPitch = latestBgmConfig.bgmPitchMultiplier.coerceIn(0.92f, 1.08f)
                        if (lastAppliedBgmPitch.isNaN() || abs(targetBgmPitch - lastAppliedBgmPitch) > 0.01f) {
                            bgmPlayer?.playbackParams = PlaybackParams().setPitch(targetBgmPitch)
                            lastAppliedBgmPitch = targetBgmPitch
                        }
                    }
                }
                delay(33L)
                cursor += 33L
                if (cursor >= totalMs) {
                    onPlayheadChange(0L)
                    onTogglePlay(false)
                    runCatching { if (isPlayerPrepared && videoPlayer?.isPlaying == true) videoPlayer?.pause() }
                    runCatching { if (isBgmPrepared && bgmPlayer?.isPlaying == true) bgmPlayer?.pause() }
                    break
                } else {
                    onPlayheadChange(cursor)
                }
            }
        } else {
            runCatching {
                if (isPlayerPrepared && videoPlayer?.isPlaying == true) videoPlayer?.pause()
                if (isBgmPrepared && bgmPlayer?.isPlaying == true) bgmPlayer?.pause()
            }
        }
    }

    // Sync seek when scrubbed while paused
    LaunchedEffect(state.playheadMs, state.isPlaying, isPlayerPrepared) {
        if (!state.isPlaying && isPlayerPrepared) {
            val targetMs = mappedPos?.sourcePositionMs ?: state.playheadMs
            runCatching { videoPlayer?.seekTo(targetMs.toInt()) }
        }
    }

    // Sync original background & BGM envelope volumes immediately on pause/scrub/slider changes
    LaunchedEffect(
        state.playheadMs,
        state.isPlaying,
        isPlayerPrepared,
        isBgmPrepared,
        state.originalAudioEnvelope,
        state.bgmConfig,
        mergedSpeechWindows,
    ) {
        if (!state.isPlaying) {
            val origGain = BgmMixerEngine.computeOriginalBackgroundGainAtMs(
                positionMs = state.playheadMs,
                mergedSpeechWindowsMs = mergedSpeechWindows,
                config = state.originalAudioEnvelope,
            )
            runCatching {
                if (isPlayerPrepared) {
                    videoPlayer?.setVolume(origGain, origGain)
                }
            }
            if (isBgmPrepared && bgmPlayer != null) {
                val targetVol = BgmMixerEngine.computeBgmGainAtMs(
                    positionMs = state.playheadMs,
                    totalDurationMs = totalMs,
                    mergedSpeechWindowsMs = mergedSpeechWindows,
                    config = state.bgmConfig,
                )
                runCatching { bgmPlayer?.setVolume(targetVol, targetVol) }
            }
        }
    }

    Surface(
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(PurpleDeepBgTop, PurpleDeepBgMid, PurpleDeepBgBottom)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("video_timeline_editor_screen"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            if (showExportResolutionModal) {
                ExportResolutionModalDialog(
                    durationMs = totalMs,
                    canvasRatioLabel = state.canvasRatio.label,
                    selectedPreset = state.exportResolutionPreset,
                    onSelectPreset = onSelectExportResolution,
                    onConfirmExport = {
                        showExportResolutionModal = false
                        startSingleExportWithPermission()
                    },
                    onSaveDraftOnly = {
                        showExportResolutionModal = false
                    },
                    onDismiss = { showExportResolutionModal = false },
                )
            }

            // Top Studio Header
            TimelineTopBar(
                state = state,
                onClose = onClose,
                onToggleFastProxy = onToggleFastProxy,
                onExportVideo = { showExportResolutionModal = true },
                onSaveExportedVideo = onSaveExportedVideo,
            )

            // Dismissible 6-hour project retention reminder banner
            if (!state.retentionBannerDismissed) {
                Surface(
                    color = GoldTintDark.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("timeline_retention_banner"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HourglassBottom,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.timeline_retention_banner),
                            style = MaterialTheme.typography.labelSmall,
                            color = Gold300,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onDismissRetentionBanner,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("timeline_retention_banner_dismiss"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss",
                                tint = Gold300,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // Export status banner
            if (state.isExporting) {
                BackgroundExportProgressBanner(
                    title = "Rendering Edited MP4",
                    detail = "Rendering MP4 ${(state.exportProgress * 100).roundToInt()}%…",
                    progress = state.exportProgress,
                    onCancelExport = onCancelExport,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            } else if (!state.exportedFilePath.isNullOrBlank()) {
                val isSavingDevice = state.saveState is DeviceSaveState.Saving
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = EmeraldTintDark,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("timeline_export_ready_banner"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.timeline_export_done),
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldSuccessDark,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = onSaveExportedToGallery,
                                    enabled = !isSavingDevice,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldSuccessDark,
                                        contentColor = Obsidian950,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("timeline_save_gallery_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoLibrary,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.save_to_gallery_btn),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                }
                                OutlinedButton(
                                    onClick = onSaveExportedVideo,
                                    enabled = !isSavingDevice,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("timeline_save_files_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SaveAlt,
                                        contentDescription = null,
                                        tint = Gold300,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.save_to_files_btn),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Gold300,
                                        maxLines = 1,
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = onOpenExportComplete,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Gold400.copy(alpha = 0.75f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("timeline_open_export_complete_btn"),
                            ) {
                                Text(
                                    text = stringResource(R.string.timeline_open_export_screen_btn),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Gold300,
                                )
                            }
                        }
                    }

                    DeviceSaveProgressBanner(saveState = state.saveState)
                }
            } else if (!state.exportError.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = state.exportError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }

            // Live Canvas + Crop + Mask + Animated Subtitle + Watermark Viewport
            TimelinePreviewViewport(
                state = state,
                videoThumbnail = videoThumbnail,
                activeCue = activeCue,
                selectedClip = selectedClip,
                onDragHardsubMask = onDragHardsubMask,
                onDragSubtitle = onDragSubtitle,
                onResolvedSourceDimensions = onResolvedSourceDimensions,
                onBindVideoPlayer = { mp, prepared ->
                    videoPlayer = mp
                    isPlayerPrepared = prepared
                },
            )

            // Live Safe-Zone Warning / Auto-Snap Status Bar (strictly preview-only)
            if (state.safeZonePreset != SocialSafeZonePreset.OFF) {
                val isSubSafe = state.safeZonePreset.isSubtitlePositionSafe(
                    xFraction = state.subtitleStyle.horizontalPositionFraction,
                    yFraction = state.subtitleStyle.verticalPositionFraction,
                )
                Surface(
                    color = if (isSubSafe) EmeraldTintDark else CrimsonTintDark,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isSubSafe) EmeraldSuccessDark.copy(alpha = 0.65f) else CrimsonErrorDark.copy(alpha = 0.7f),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("timeline_safe_zone_status_banner"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (isSubSafe) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (isSubSafe) EmeraldSuccessDark else Gold400,
                            modifier = Modifier.size(18.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${state.safeZonePreset.label} • ${
                                    if (isSubSafe) stringResource(R.string.safe_zone_status_ok)
                                    else stringResource(R.string.safe_zone_status_warn)
                                }",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                            )
                        }
                        if (!isSubSafe && state.subtitleStyle.enabled) {
                            OutlinedButton(
                                onClick = onSnapSubtitleToSafeZone,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Gold400),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("timeline_safe_zone_snap_btn"),
                            ) {
                                Text(
                                    text = stringResource(R.string.safe_zone_auto_snap_btn),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Gold300,
                                )
                            }
                        }
                    }
                }
            }

            // Transport & Quick Actions Row (Undo, Redo, Play, Timecode, Fullscreen)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(
                        onClick = onUndo,
                        enabled = state.canUndo,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("timeline_undo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = stringResource(R.string.timeline_undo_cd),
                            tint = if (state.canUndo) PureWhite else Slate400.copy(alpha = 0.4f),
                        )
                    }
                    IconButton(
                        onClick = onRedo,
                        enabled = state.canRedo,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("timeline_redo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Redo,
                            contentDescription = stringResource(R.string.timeline_redo_cd),
                            tint = if (state.canRedo) PureWhite else Slate400.copy(alpha = 0.4f),
                        )
                    }
                    IconButton(
                        onClick = { onTogglePlay(!state.isPlaying) },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Gold400)
                            .testTag("timeline_play_pause_button"),
                    ) {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (state.isPlaying) "Pause" else "Play",
                            tint = Obsidian950,
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 6.dp),
                ) {
                    Text(
                        text = "${formatTimecodeTenths(state.playheadMs)} / ${formatTimecodeTenths(totalMs)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        maxLines = 1,
                        modifier = Modifier.testTag("timeline_timecode_label"),
                    )
                    Text(
                        text = "${state.clips.size} clip(s) • ${state.canvasRatio.label} • ${state.scaleMode.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Slate400,
                        maxLines = 1,
                    )
                }

                IconButton(
                    onClick = { showFullscreenPreview = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("timeline_fullscreen_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fullscreen,
                        contentDescription = stringResource(R.string.timeline_fullscreen_cd),
                        tint = PureWhite,
                    )
                }
            }

            // Secondary Quick Tools Strip (Safe Zone, Cover Frame, Split, Delete)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                    val safeZoneActive = state.safeZonePreset != SocialSafeZonePreset.OFF
                    OutlinedButton(
                        onClick = onCycleSafeZonePreset,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (safeZoneActive) EmeraldSuccessDark else PurpleBorder,
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (safeZoneActive) EmeraldTintDark.copy(alpha = 0.7f) else Color.Transparent,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .testTag("timeline_safe_zone_quick_toggle"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GridOn,
                            contentDescription = stringResource(R.string.safe_zone_chip_short),
                            tint = if (safeZoneActive) EmeraldSuccessDark else Slate200,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (safeZoneActive) state.safeZonePreset.label else stringResource(R.string.safe_zone_chip_short),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (safeZoneActive) EmeraldSuccessDark else Slate200,
                            maxLines = 1,
                        )
                    }
                    OutlinedButton(
                        onClick = { onOpenThumbnailMaker(state.playheadMs) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .testTag("timeline_open_thumbnail_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = "Create cover from frame",
                            tint = Gold400,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    OutlinedButton(
                        onClick = onSplitAtPlayhead,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .testTag("timeline_split_quick_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCut,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.timeline_action_split),
                            style = MaterialTheme.typography.labelSmall,
                            color = Gold300,
                        )
                    }
                    OutlinedButton(
                        onClick = onFreezeFrameAtPlayhead,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, PurpleAccent300.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .testTag("timeline_freeze_quick_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PauseCircle,
                            contentDescription = stringResource(R.string.timeline_action_freeze),
                            tint = PurpleAccent300,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.timeline_action_freeze),
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                            maxLines = 1,
                        )
                    }
                    val hasAiHook = remember(state.clips) {
                        state.clips.any { it.id == com.example.data.ViralClimaxIntroEngine.CLIMAX_INTRO_CLIP_ID }
                    }
                    OutlinedButton(
                        onClick = if (hasAiHook) onRemoveAiHook else onApplyAiHook,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (hasAiHook) CrimsonErrorDark.copy(alpha = 0.75f)
                            else EmeraldSuccessDark.copy(alpha = 0.7f),
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (hasAiHook) CrimsonTintDark.copy(alpha = 0.5f)
                            else EmeraldTintDark.copy(alpha = 0.45f),
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .testTag(if (hasAiHook) "timeline_remove_hook_quick_button" else "timeline_ai_hook_quick_button"),
                    ) {
                        Icon(
                            imageVector = if (hasAiHook) Icons.Rounded.Close else Icons.Rounded.AutoAwesome,
                            contentDescription = stringResource(
                                if (hasAiHook) R.string.timeline_action_remove_hook
                                else R.string.timeline_action_ai_hook
                            ),
                            tint = if (hasAiHook) CrimsonErrorDark else EmeraldSuccessDark,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(
                                if (hasAiHook) R.string.timeline_action_remove_hook
                                else R.string.timeline_action_ai_hook
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasAiHook) CrimsonErrorDark else EmeraldSuccessDark,
                            maxLines = 1,
                        )
                    }
                    OutlinedButton(
                        onClick = onDeleteSelectedClip,
                        enabled = state.clips.size > 1,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (state.clips.size > 1) PurpleAccent300.copy(alpha = 0.7f) else PurpleBorder
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .testTag("timeline_delete_quick_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = if (state.clips.size > 1) PurpleAccent300 else Slate400,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }

            // Proportional Multi-Clip Timeline Track + Subtitle Track + Scrubber
            TimelineTracksStrip(
                state = state,
                totalMs = totalMs,
                ranges = ranges,
                onSelectClip = onSelectClip,
                onPlayheadChange = onPlayheadChange,
            )

            // 4-Tab Tool Strip (Clips, Text Style, Canvas, Crop)
            TimelineToolSelectorBar(
                activePanel = state.activeToolPanel,
                onSelectPanel = onSelectToolPanel,
            )

            // Active Tool Control Panel
            Surface(
                color = PurpleCardSurface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, PurpleBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when (state.activeToolPanel) {
                        TimelineToolPanel.CLIPS -> {
                            ClipToolsPanel(
                                selectedClip = selectedClip,
                                clipCount = state.clips.size,
                                onSplit = onSplitAtPlayhead,
                                onDelete = onDeleteSelectedClip,
                                onSpeedChange = onSelectedClipSpeedChange,
                            )
                            HorizontalDivider(color = PurpleBorder.copy(alpha = 0.65f))
                            TimelineBatchSplitExportCard(
                                state = state,
                                onSelectPreset = onSelectBatchPreset,
                                onTogglePartBadge = onToggleBatchPartBadge,
                                onExportBatchSplit = onExportBatchSplitParts,
                                onSaveAllToGallery = onSaveAllBatchPartsToGallery,
                                onSaveSinglePartToGallery = onSaveSingleBatchPartToGallery,
                                onCancelExport = onCancelExport,
                            )
                        }
                        TimelineToolPanel.SUBTITLE_STYLE -> SubtitleStylePanel(
                            style = state.subtitleStyle,
                            activeCue = activeCue ?: state.subtitleCues.firstOrNull(),
                            hasSubtitleCues = state.subtitleCues.isNotEmpty(),
                            isTranslatingSubtitles = state.isTranslatingSubtitles,
                            hardsubMask = state.hardsubMask,
                            disclaimerConfig = state.disclaimerConfig,
                            safeZonePreset = state.safeZonePreset,
                            onSelectSafeZonePreset = onSelectSafeZonePreset,
                            onSnapSubtitleToSafeZone = onSnapSubtitleToSafeZone,
                            onUpdateStyle = onUpdateSubtitleStyle,
                            onTranslateSubtitlesToEnglish = onTranslateSubtitlesToEnglish,
                            onUpdateSubtitleCueText = onUpdateSubtitleCueText,
                            onUpdateHardsubMask = onUpdateHardsubMask,
                            onToggleDisclaimer = onToggleDisclaimer,
                            onUpdateDisclaimerText = onUpdateDisclaimerText,
                            onResetDisclaimer = onResetDisclaimer,
                        )
                        TimelineToolPanel.CANVAS -> CanvasAspectPanel(
                            selectedRatio = state.canvasRatio,
                            safeZonePreset = state.safeZonePreset,
                            scaleMode = state.scaleMode,
                            backgroundStyle = state.backgroundStyle,
                            selectedBgArgb = state.cropSpec.canvasBackgroundArgb,
                            sourceWidthPx = state.sourceWidthPx,
                            sourceHeightPx = state.sourceHeightPx,
                            onSelectRatio = onSelectCanvasRatio,
                            onSelectSafeZonePreset = onSelectSafeZonePreset,
                            onSnapSubtitleToSafeZone = onSnapSubtitleToSafeZone,
                            onSelectScaleMode = onSelectScaleMode,
                            onSelectBackgroundStyle = onSelectBackgroundStyle,
                            onSelectBgColor = onSelectCanvasBgColor,
                        )
                        TimelineToolPanel.CROP -> CropToolsPanel(
                            cropSpec = state.cropSpec,
                            scaleMode = state.scaleMode,
                            onSelectScaleMode = onSelectScaleMode,
                            onApplyPreset = onApplyCropPreset,
                            onAdjustBounds = onAdjustCropBounds,
                            onResetCrop = onResetCrop,
                        )
                        TimelineToolPanel.WATERMARK -> WatermarkToolsPanel(
                            config = state.watermarkConfig,
                            onUpdateWatermark = onUpdateWatermark,
                            onPickLogoClick = onPickWatermarkLogo,
                            onClearLogoClick = onClearWatermarkLogo,
                        )
                        TimelineToolPanel.MASK -> HardsubMaskToolsPanel(
                            config = state.hardsubMask,
                            autoScanState = autoHardsubScanState,
                            onAutoDetectMask = onAutoDetectHardsubMask,
                            onUpdateMask = onUpdateHardsubMask,
                            onApplyPreset = onApplyHardsubMaskPreset,
                            onResetMask = onResetHardsubMask,
                        )
                        TimelineToolPanel.BGM -> {
                            OriginalAudioEnvelopeCard(
                                envelope = state.originalAudioEnvelope,
                                onUpdateEnvelope = onUpdateOriginalAudioEnvelope,
                                testTagPrefix = "timeline",
                            )
                            HorizontalDivider(color = PurpleBorder.copy(alpha = 0.65f))
                            BgmMixerControlPanel(
                                config = state.bgmConfig,
                                onUpdateBgm = onUpdateBgm,
                                onPickCustomBgmFile = onPickBgmFile,
                                onClearCustomBgmFile = onClearBgmFile,
                                onResetBgm = onResetBgm,
                                onUseCreatorSampleBgm = onUseCreatorSampleBgm,
                            )
                        }
                        TimelineToolPanel.MOTION -> TimelineKenBurnsPanel(
                            config = state.kenBurnsConfig,
                            beatPeakCount = state.kenBurnsBeatPeaksMs.size,
                            onUpdateConfig = onUpdateKenBurnsConfig,
                            onApplyPreset = onApplyKenBurnsPreset,
                            onRefreshBeatPeaks = onRefreshKenBurnsBeats,
                            onResetConfig = onResetKenBurns,
                        )
                        TimelineToolPanel.SHIELD -> TimelineCopyrightShieldPanel(
                            config = state.copyrightShield,
                            onUpdateShield = onUpdateCopyrightShield,
                            onApplyPreset = onApplyCopyrightShieldPreset,
                            onSliceTimelineClips = onSliceTimelineWithShield,
                            onResetShield = onResetCopyrightShield,
                            smartFairUseScore = smartFairUseScore,
                            onAutoFixSmartFairUse = onAutoFixSmartFairUse,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showFullscreenPreview) {
        TimelineFullscreenPreviewDialog(
            state = state,
            videoThumbnail = videoThumbnail,
            activeCue = activeCue,
            totalMs = totalMs,
            onTogglePlay = { onTogglePlay(!state.isPlaying) },
            onDismiss = { showFullscreenPreview = false },
        )
    }
}

@Composable
private fun TimelineTopBar(
    state: TimelineEditorState,
    onClose: () -> Unit,
    onToggleFastProxy: () -> Unit,
    onExportVideo: () -> Unit,
    onSaveExportedVideo: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("timeline_close_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Gold300,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.timeline_editor_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = state.sourceTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (state.clips.any { it.sourceUri != null }) {
                val proxyActive = state.fastProxyEnabled && state.proxyVideoUri != null
                Surface(
                    color = when {
                        state.isGeneratingProxy -> GoldTintDark
                        proxyActive -> EmeraldTintDark
                        else -> PurpleCardElevated
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        when {
                            state.isGeneratingProxy -> Gold400.copy(alpha = 0.7f)
                            proxyActive -> EmeraldSuccessDark.copy(alpha = 0.7f)
                            else -> PurpleBorder
                        },
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onToggleFastProxy)
                        .testTag("timeline_fast_proxy_toggle"),
                ) {
                    Text(
                        text = when {
                            state.isGeneratingProxy && state.fastProxyEnabled -> stringResource(
                                R.string.timeline_proxy_building,
                                (state.proxyProgress * 100f).roundToInt().coerceIn(0, 99),
                            )
                            state.fastProxyEnabled -> stringResource(R.string.timeline_proxy_toggle_on)
                            else -> stringResource(R.string.timeline_proxy_toggle_off)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            state.isGeneratingProxy -> Gold300
                            proxyActive -> EmeraldSuccessDark
                            else -> Slate200
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                    )
                }
            }

            val hasExport = !state.exportedFilePath.isNullOrBlank()
            Button(
                onClick = if (hasExport) onSaveExportedVideo else onExportVideo,
                enabled = !state.isExporting && !state.isBatchExporting,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (hasExport) EmeraldSuccessDark else Gold400,
                    contentColor = Obsidian950,
                ),
                modifier = Modifier
                    .height(42.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("timeline_export_button"),
            ) {
                Icon(
                    imageVector = if (hasExport) Icons.Rounded.SaveAlt else Icons.Rounded.MovieCreation,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (hasExport) {
                        stringResource(R.string.timeline_save_btn)
                    } else {
                        stringResource(R.string.timeline_export_btn)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun TimelinePreviewViewport(
    state: TimelineEditorState,
    videoThumbnail: Bitmap?,
    activeCue: SrtCue?,
    selectedClip: TimelineClip?,
    onDragHardsubMask: (Float, Float) -> Unit,
    onDragSubtitle: (Float, Float) -> Unit,
    onResolvedSourceDimensions: (Int, Int) -> Unit,
    onBindVideoPlayer: (MediaPlayer?, Boolean) -> Unit,
) {
    val context = LocalContext.current
    val firstUri = state.clips.firstOrNull { it.sourceUri != null }?.sourceUri
    val previewPlaybackUri = if (state.fastProxyEnabled && state.proxyVideoUri != null) {
        state.proxyVideoUri
    } else {
        firstUri
    }
    val fontFamily = remember(state.subtitleStyle.font) {
        FontFamily(Font(state.subtitleStyle.font.fontResId))
    }
    val crop = state.cropSpec
    val shield = state.copyrightShield

    val exportSize = remember(state.canvasRatio, state.sourceWidthPx, state.sourceHeightPx) {
        CanvasLayoutMath.computeExportDimensions(
            canvasRatio = state.canvasRatio,
            sourceWidth = state.sourceWidthPx,
            sourceHeight = state.sourceHeightPx,
        )
    }
    val canvasAspect = exportSize.aspectRatio
    val canvasLayout = remember(
        state.sourceWidthPx,
        state.sourceHeightPx,
        exportSize.width,
        exportSize.height,
        state.scaleMode,
        crop,
    ) {
        CanvasLayoutMath.computeNormalizedLayout(
            sourceWidth = state.sourceWidthPx,
            sourceHeight = state.sourceHeightPx,
            targetWidth = exportSize.width,
            targetHeight = exportSize.height,
            scaleMode = state.scaleMode,
            cropSpec = crop,
        )
    }

    val blurredBackdrop by produceState<Bitmap?>(
        initialValue = null,
        key1 = videoThumbnail,
        key2 = firstUri,
        key3 = state.backgroundStyle,
    ) {
        if (state.backgroundStyle != CanvasBackgroundStyle.BLUR_BACKGROUND) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            val baseBmp = videoThumbnail ?: if (firstUri != null) {
                val retriever = MediaMetadataRetriever()
                try {
                    val isRemote = firstUri.scheme?.startsWith("http", ignoreCase = true) == true
                    val cached = if (isRemote) {
                        UrlVideoDownloader.cacheFileForUrl(context, firstUri.toString())
                            .takeIf { UrlVideoDownloader.isLikelyValidCachedVideoFile(it) }
                    } else {
                        null
                    }
                    if (cached != null) {
                        retriever.setDataSource(cached.absolutePath)
                    } else if (isRemote) {
                        retriever.setDataSource(firstUri.toString(), mapOf("User-Agent" to UrlVideoDownloader.DEFAULT_VIDEO_UA))
                    } else {
                        retriever.setDataSource(context, firstUri)
                    }
                    val rw = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()
                    val rh = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()
                    val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
                    if (rw != null && rw > 0 && rh != null && rh > 0) {
                        val (dw, dh) = CanvasLayoutMath.computeDisplayDimensions(rw, rh, rot)
                        withContext(Dispatchers.Main) {
                            onResolvedSourceDimensions(dw, dh)
                        }
                    }
                    retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                } catch (_: Throwable) {
                    null
                } finally {
                    runCatching { retriever.release() }
                }
            } else {
                null
            }
            baseBmp?.let { createFastBlurredBitmap(it, radius = 8) }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(248.dp)
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Obsidian950)
            .border(1.dp, PurpleBorder, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center,
    ) {
        val availW = maxWidth
        val availH = maxHeight
        val targetCanvasW = if (availW / availH > canvasAspect) availH * canvasAspect else availW
        val targetCanvasH = targetCanvasW / canvasAspect

        val canvasBgColor = when (state.backgroundStyle) {
            CanvasBackgroundStyle.BLACK_BARS,
            CanvasBackgroundStyle.BLUR_BACKGROUND -> Color.Black
            CanvasBackgroundStyle.CUSTOM_COLOR -> Color(crop.canvasBackgroundArgb)
        }

        // Exact Canvas Container matching Export Aspect Ratio (Never clamped or stretched)
        Box(
            modifier = Modifier
                .size(targetCanvasW, targetCanvasH)
                .background(canvasBgColor)
                .clipToBounds()
                .testTag("timeline_canvas_preview"),
            contentAlignment = Alignment.Center,
        ) {
            // Optional Blurred Backdrop Layer when FIT + BLUR_BACKGROUND is active
            if (state.scaleMode == VideoScaleMode.FIT &&
                state.backgroundStyle == CanvasBackgroundStyle.BLUR_BACKGROUND
            ) {
                val blurBmp = blurredBackdrop
                if (blurBmp != null) {
                    Image(
                        bitmap = blurBmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.34f)),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(PurpleCardElevated.copy(alpha = 0.7f), Obsidian950),
                                )
                            ),
                    )
                }
            }

            // Proportional Foreground Frame matching CanvasLayoutMath + Ken Burns & Shield Motion
            val fgW = targetCanvasW * canvasLayout.dstWidthFraction
            val fgH = targetCanvasH * canvasLayout.dstHeightFraction
            val shieldZoom = if (shield.enabled || shield.cinemaParallaxEnabled) {
                CopyrightShieldEngine.computeEffectiveScale(shield)
            } else {
                1f
            }
            val shieldMirror = if (shield.enabled && shield.mirrorHorizontal) -1f else 1f
            val shieldTiltDeg = if (shield.enabled) shield.subtleRotationDeg else 0f
            val parallaxTimeSec = state.playheadMs.coerceAtLeast(0L) / 1000.0
            val parallaxZoom = if (shield.cinemaParallaxEnabled) {
                1f + (0.025 * shield.cinemaParallaxStrength * kotlin.math.sin(parallaxTimeSec * 0.90)).toFloat()
            } else {
                1f
            }
            val parallaxPanX = if (shield.cinemaParallaxEnabled) {
                (kotlin.math.sin(parallaxTimeSec * 1.15) * 0.014 * shield.cinemaParallaxStrength).toFloat()
            } else {
                0f
            }
            val parallaxPanY = if (shield.cinemaParallaxEnabled) {
                (kotlin.math.cos(parallaxTimeSec * 0.85) * 0.009 * shield.cinemaParallaxStrength).toFloat()
            } else {
                0f
            }
            val kbTransform = KenBurnsMotionEngine.evaluateMotionAt(
                timeMs = state.playheadMs,
                config = state.kenBurnsConfig,
                beatPeakTimesMs = state.kenBurnsBeatPeaksMs,
            )

            val latestLayout by rememberUpdatedState(canvasLayout)

            Box(
                modifier = Modifier
                    .size(fgW, fgH)
                    .clipToBounds()
                    .graphicsLayer {
                        val combinedScaleX = shieldZoom * parallaxZoom * kbTransform.scale * shieldMirror
                        val combinedScaleY = shieldZoom * parallaxZoom * kbTransform.scale
                        scaleX = combinedScaleX
                        scaleY = combinedScaleY
                        translationX = -(kbTransform.panXNormalized + parallaxPanX) * size.width * combinedScaleX
                        translationY = (kbTransform.panYNormalized + parallaxPanY) * size.height * combinedScaleY
                        rotationZ = shieldTiltDeg
                    },
                contentAlignment = Alignment.Center,
            ) {
                val activePlaybackClip = remember(state.clips, state.playheadMs) {
                    TimelineEditorEngine.mapTimelineMsToSourceMs(state.clips, state.playheadMs)?.clip
                }
                val freezeUriForPreview = activePlaybackClip
                    ?.takeIf { it.isFreezeFrame }
                    ?.freezeFrameImageUri
                var freezeBitmap by remember(freezeUriForPreview) { mutableStateOf<Bitmap?>(null) }
                LaunchedEffect(freezeUriForPreview) {
                    freezeBitmap = if (freezeUriForPreview != null) {
                        withContext(Dispatchers.IO) {
                            decodeDownsampledFreezeBitmap(
                                context = context,
                                uri = freezeUriForPreview,
                                maxDimensionPx = 1080,
                            )
                        }
                    } else {
                        null
                    }
                }

                if (previewPlaybackUri != null) {
                    val videoScope = androidx.compose.runtime.rememberCoroutineScope()
                    val videoDisposed = remember(previewPlaybackUri) { AtomicBoolean(false) }
                    var attachedPlayer by remember(previewPlaybackUri) { mutableStateOf<MediaPlayer?>(null) }
                    var attachedSurface by remember(previewPlaybackUri) { mutableStateOf<AndroidSurface?>(null) }

                    fun releaseVideoTexturePlayer() {
                        videoDisposed.set(true)
                        val oldPlayer = attachedPlayer
                        val oldSurface = attachedSurface
                        attachedPlayer = null
                        attachedSurface = null
                        onBindVideoPlayer(null, false)
                        runCatching {
                            if (oldPlayer?.isPlaying == true) oldPlayer.stop()
                        }
                        runCatching { oldPlayer?.release() }
                        runCatching { oldSurface?.release() }
                    }

                    DisposableEffect(previewPlaybackUri) {
                        onDispose {
                            releaseVideoTexturePlayer()
                        }
                    }

                    key(previewPlaybackUri) {
                        AndroidView(
                            factory = { ctx ->
                                TextureView(ctx).apply {
                                    isOpaque = false
                                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                        override fun onSurfaceTextureAvailable(
                                            surfaceTexture: android.graphics.SurfaceTexture,
                                            width: Int,
                                            height: Int,
                                        ) {
                                            videoDisposed.set(false)
                                            applyProportionalTextureTransform(this@apply, width, height, latestLayout)
                                            val surface = AndroidSurface(surfaceTexture)
                                            attachedSurface = surface
                                            val mp = MediaPlayer()
                                            attachedPlayer = mp
                                            onBindVideoPlayer(mp, false)
                                            mp.setAudioAttributes(
                                                AudioAttributes.Builder()
                                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                                                    .build()
                                            )
                                            mp.setOnPreparedListener { preparedMp ->
                                                if (videoDisposed.get() || attachedPlayer !== preparedMp) {
                                                    runCatching { preparedMp.release() }
                                                    return@setOnPreparedListener
                                                }
                                                applyProportionalTextureTransform(this@apply, width, height, latestLayout)
                                                onBindVideoPlayer(preparedMp, true)
                                            }
                                            mp.setOnErrorListener { _, _, _ ->
                                                if (!videoDisposed.get()) {
                                                    onBindVideoPlayer(null, false)
                                                }
                                                true
                                            }
                                            videoScope.launch {
                                                val configured = withContext(Dispatchers.IO) {
                                                    if (videoDisposed.get()) return@withContext false
                                                    val isRemote = previewPlaybackUri.scheme?.startsWith("http", ignoreCase = true) == true
                                                    val cached = if (isRemote) {
                                                        UrlVideoDownloader.cacheFileForUrl(ctx, previewPlaybackUri.toString())
                                                            .takeIf { UrlVideoDownloader.isLikelyValidCachedVideoFile(it) }
                                                    } else {
                                                        null
                                                    }
                                                    val effectiveUri = cached?.let { Uri.fromFile(it) } ?: previewPlaybackUri
                                                    val effectiveHttp = effectiveUri.scheme?.startsWith("http", ignoreCase = true) == true
                                                    runCatching {
                                                        if (effectiveHttp) {
                                                            mp.setDataSource(
                                                                ctx,
                                                                effectiveUri,
                                                                mapOf("User-Agent" to UrlVideoDownloader.DEFAULT_VIDEO_UA),
                                                            )
                                                        } else {
                                                            mp.setDataSource(ctx, effectiveUri)
                                                        }
                                                        mp.setSurface(surface)
                                                        if (videoDisposed.get()) return@withContext false
                                                        mp.prepareAsync()
                                                        true
                                                    }.getOrDefault(false)
                                                }
                                                if (!configured || videoDisposed.get()) {
                                                    runCatching { mp.release() }
                                                    if (attachedPlayer === mp) attachedPlayer = null
                                                    if (!videoDisposed.get() && !configured) {
                                                        runCatching { surface.release() }
                                                        if (attachedSurface === surface) attachedSurface = null
                                                        onBindVideoPlayer(null, false)
                                                    }
                                                }
                                            }
                                        }

                                        override fun onSurfaceTextureSizeChanged(
                                            surfaceTexture: android.graphics.SurfaceTexture,
                                            width: Int,
                                            height: Int,
                                        ) {
                                            applyProportionalTextureTransform(this@apply, width, height, latestLayout)
                                        }

                                        override fun onSurfaceTextureDestroyed(
                                            surfaceTexture: android.graphics.SurfaceTexture,
                                        ): Boolean {
                                            releaseVideoTexturePlayer()
                                            return true
                                        }

                                        override fun onSurfaceTextureUpdated(
                                            surfaceTexture: android.graphics.SurfaceTexture,
                                        ) = Unit
                                    }
                                }
                            },
                            update = { tv ->
                                if (tv.width > 0 && tv.height > 0) {
                                    applyProportionalTextureTransform(tv, tv.width, tv.height, canvasLayout)
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                } else {
                    // Rich visual stage preview when no local video is attached
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(PurpleCardElevated, Obsidian900)
                                )
                            )
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MovieCreation,
                            contentDescription = null,
                            tint = Gold400.copy(alpha = 0.7f),
                            modifier = Modifier.size(30.dp),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = selectedClip?.label ?: "Clip 1",
                            style = MaterialTheme.typography.labelMedium,
                            color = Gold300,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${exportSize.width}×${exportSize.height} • ${state.canvasRatio.label} • ${state.scaleMode.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                        )
                    }
                }

                if (activePlaybackClip?.isFreezeFrame == true) {
                    val bmp = freezeBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Freeze Frame",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Surface(
                        color = Obsidian950.copy(alpha = 0.78f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, PurpleAccent300),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .testTag("timeline_freeze_preview_badge"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PauseCircle,
                                contentDescription = null,
                                tint = PurpleAccent300,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = stringResource(
                                    R.string.timeline_freeze_preview_badge,
                                    activePlaybackClip.effectiveDurationMs / 1000f,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                            )
                        }
                    }
                }
            }

            // Live Shield Color LUT Tint, Brightness, Vignette & Blood/Gore Filter Preview
            if (shield.enabled) {
                val toneOverlay = when (shield.colorTone) {
                    ShieldColorTone.ORIGINAL -> Color.Transparent
                    ShieldColorTone.CINEMA_WARM -> Color(0x1CFF9B3D)
                    ShieldColorTone.COOL_NOIR -> Color(0x1C38BDF8)
                    ShieldColorTone.VIVID_POP -> Color(0x10FFFFFF)
                }
                if (toneOverlay != Color.Transparent) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(toneOverlay),
                    )
                }
                if (kotlin.math.abs(shield.brightnessShift) > 0.005f) {
                    val shiftColor = if (shield.brightnessShift > 0f) {
                        Color.White.copy(alpha = (shield.brightnessShift * 0.9f).coerceIn(0f, 0.22f))
                    } else {
                        Color.Black.copy(alpha = (-shield.brightnessShift * 0.9f).coerceIn(0f, 0.22f))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(shiftColor),
                    )
                }
                if (shield.vignetteStrength > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = (shield.vignetteStrength * 0.85f).coerceIn(0f, 0.75f)),
                                    ),
                                )
                            ),
                    )
                }
            }
            if (shield.bloodFilterEnabled && shield.bloodFilterStrength > 0.02f) {
                // Subtle cool neutral overlay reflecting red-channel attenuation + live badge
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF475569).copy(alpha = (shield.bloodFilterStrength * 0.14f).coerceIn(0f, 0.14f))),
                )
            }
            if (shield.bloodFilterEnabled || shield.cinemaParallaxEnabled) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (shield.bloodFilterEnabled) {
                        Surface(
                            color = Obsidian950.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.6f)),
                        ) {
                            Text(
                                text = "Gore-Safe",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSuccessDark,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (shield.cinemaParallaxEnabled) {
                        Surface(
                            color = Obsidian950.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, Gold400.copy(alpha = 0.6f)),
                        ) {
                            Text(
                                text = "Parallax",
                                style = MaterialTheme.typography.labelSmall,
                                color = Gold300,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }

            // Rule-of-thirds visual crop grid while in Crop panel
            if (state.activeToolPanel == TimelineToolPanel.CROP) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = (crop.left * 36).dp,
                            top = (crop.top * 36).dp,
                            end = ((1f - crop.right) * 36).dp,
                            bottom = ((1f - crop.bottom) * 36).dp,
                        )
                        .border(1.5.dp, Gold400.copy(alpha = 0.85f), RoundedCornerShape(4.dp)),
                )
            }

            // Original Hardsub Cover / Blur Mask Box (placed below watermark & Burmese subs)
            LiveHardsubMaskOverlay(
                config = state.hardsubMask,
                isEditable = state.activeToolPanel == TimelineToolPanel.MASK,
                onDragDeltaFraction = onDragHardsubMask,
            )

            // Live Watermark Overlay (corner-anchored)
            val wmAlignment = when (state.watermarkConfig.position) {
                WatermarkPosition.TOP_LEFT -> Alignment.TopStart
                WatermarkPosition.TOP_RIGHT -> Alignment.TopEnd
                WatermarkPosition.BOTTOM_LEFT -> Alignment.BottomStart
                WatermarkPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
            }
            LiveWatermarkOverlayPreview(
                config = state.watermarkConfig,
                modifier = Modifier.align(wmAlignment),
            )

            // Live Auto-Generated "PART 1 / N" Cover Badge Preview
            if (state.partBadge.enabled || state.batchIncludePartBadge) {
                val previewTotal = BatchSplitExportPlanner.estimatePartCount(
                    totalDurationMs = state.totalDurationMs.coerceAtLeast(1_000L),
                    partDurationSec = state.batchSplitDurationPreset.durationSec,
                ).coerceAtLeast(1)
                val badgeAlign = if (state.partBadge.topRight) Alignment.TopEnd else Alignment.TopStart
                PartBadgeLivePreviewPill(
                    partNumber = state.partBadge.partNumber.coerceAtLeast(1),
                    totalParts = previewTotal,
                    modifier = Modifier
                        .align(badgeAlign)
                        .padding(8.dp),
                )
            }

            // Live Reels / TikTok Animated Burmese Subtitle Overlay (Draggable X/Y via pointerInput)
            if (state.subtitleStyle.enabled) {
                val density = LocalDensity.current
                val canvasWidthPx = with(density) { targetCanvasW.toPx() }.coerceAtLeast(1f)
                val canvasHeightPx = with(density) { targetCanvasH.toPx() }.coerceAtLeast(1f)
                var isDraggingSubtitle by remember { mutableStateOf(false) }

                val displayCue = activeCue ?: state.subtitleCues.firstOrNull()
                val fallbackSubtitle = "မြန်မာစာတန်း နမူနာ (Burmese Subtitle Preview)"
                val (xBias, yBias) = AnimatedCaptionEngine.computeSubtitleBiasAlignment(state.subtitleStyle)
                LiveAnimatedCaptionPreview(
                    cue = displayCue,
                    fallbackText = fallbackSubtitle,
                    playheadMs = state.playheadMs,
                    style = state.subtitleStyle,
                    fontFamily = fontFamily,
                    isDragHighlighted = isDraggingSubtitle || state.activeToolPanel == TimelineToolPanel.SUBTITLE_STYLE,
                    modifier = Modifier
                        .align(BiasAlignment(xBias, yBias))
                        .pointerInput(canvasWidthPx, canvasHeightPx) {
                            detectDragGestures(
                                onDragStart = { isDraggingSubtitle = true },
                                onDragEnd = { isDraggingSubtitle = false },
                                onDragCancel = { isDraggingSubtitle = false },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    onDragSubtitle(
                                        0f,
                                        dragAmount.y / canvasHeightPx,
                                    )
                                },
                            )
                        },
                )
            }

            // Live Social Platform Safe-Zone Guide Overlay (strictly preview-only, never burned into export)
            if (state.safeZonePreset != SocialSafeZonePreset.OFF) {
                TimelineSafeZoneOverlay(
                    preset = state.safeZonePreset,
                    isSubtitleSafe = state.safeZonePreset.isSubtitlePositionSafe(
                        xFraction = state.subtitleStyle.horizontalPositionFraction,
                        yFraction = state.subtitleStyle.verticalPositionFraction,
                    ),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Live Original Audio Ducking / Background Boost envelope HUD badge
        val envSpeechWindows = remember(state.subtitleCues) {
            BgmMixerEngine.mergeAndPadWindows(
                windows = state.subtitleCues.map { it.startMs..it.endMs },
                padMs = 60L,
            )
        }
        val liveOrigGain = BgmMixerEngine.computeOriginalBackgroundGainAtMs(
            positionMs = state.playheadMs,
            mergedSpeechWindowsMs = envSpeechWindows,
            config = state.originalAudioEnvelope,
        )
        val env = state.originalAudioEnvelope
        val isDucked = env.duckOriginalAudio && activeCue != null
        val isBoosted = !isDucked && env.backgroundBoostEnabled &&
            (env.duckOriginalAudio || kotlin.math.abs(env.backgroundBoostGain - 1f) > 0.01f)
        if (isDucked || isBoosted) {
            val badgeColor = if (isDucked) Gold400 else EmeraldSuccessDark
            val badgeTextColor = if (isDucked) Gold300 else EmeraldSuccessDark
            val gainPct = (liveOrigGain.coerceIn(0f, 1f) * 100f).roundToInt()
            Surface(
                color = Obsidian950.copy(alpha = 0.84f),
                shape = CircleShape,
                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.72f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .testTag("timeline_live_envelope_badge"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (isDucked) {
                            Icons.AutoMirrored.Rounded.VolumeDown
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        },
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = if (isDucked) "Duck $gainPct%" else "BG Boost $gainPct%",
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeTextColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineTracksStrip(
    state: TimelineEditorState,
    totalMs: Long,
    ranges: List<com.example.model.TimelineClipRange>,
    onSelectClip: (String) -> Unit,
    onPlayheadChange: (Long) -> Unit,
) {
    Surface(
        color = Obsidian900,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val activeClipLabel = ranges.firstOrNull { it.clip.id == state.selectedClipId }?.clip?.label
                ?: state.clips.firstOrNull()?.label
                ?: "Clip 1"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.timeline_clip_track_label, activeClipLabel),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Slate200,
                )
                Text(
                    text = formatTimecodeTenths(totalMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                )
            }

            // Time Ruler (00:00.0 ticks)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val ticks = 4
                for (i in 0 until ticks) {
                    val tickMs = (totalMs * i) / (ticks - 1).coerceAtLeast(1)
                    Text(
                        text = formatTimecodeTenths(tickMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Slate400,
                    )
                }
            }

            // Clip Track Row + Vertical Playhead Needle
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Obsidian950)
                    .padding(4.dp)
                    .testTag("timeline_clip_track"),
            ) {
                val trackWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ranges.forEach { range ->
                        val weight = (range.clip.effectiveDurationMs.toFloat() / totalMs.toFloat())
                            .coerceAtLeast(0.08f)
                        val isSelected = range.clip.id == state.selectedClipId
                        Surface(
                            color = if (isSelected) GoldTintDark else PurpleCardElevated,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                width = if (isSelected) 1.6.dp else 1.dp,
                                color = if (isSelected) PureWhite else PurpleBorder,
                            ),
                            modifier = Modifier
                                .weight(weight)
                                .fillMaxHeight()
                                .clickable { onSelectClip(range.clip.id) }
                                .testTag("timeline_clip_item_${range.clip.id}"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = range.clip.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) PureWhite else Slate200,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${SrtFormatter.formatDurationMmSs(range.clip.effectiveDurationMs)} • ${String.format(Locale.US, "%.2gx", range.clip.speed)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (isSelected) Gold300 else Slate400,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Vertical White/Gold Playhead Line
                val playheadFraction = (state.playheadMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .offset { IntOffset((playheadFraction * (trackWidthPx - 4f)).roundToInt(), 0) }
                        .width(3.dp)
                        .fillMaxHeight()
                        .background(Gold400, CircleShape),
                )
            }

            // Voice Track Bar (green dubbed voice track matching screenshot)
            val hasVoiceTrack = !state.voiceOverWavPath.isNullOrBlank() || state.subtitleCues.isNotEmpty()
            if (hasVoiceTrack) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(EmeraldSuccessDark.copy(alpha = if (!state.voiceOverWavPath.isNullOrBlank()) 0.85f else 0.42f))
                        .testTag("timeline_voice_track"),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = stringResource(R.string.timeline_voice_track_label),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Obsidian950,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    val playheadFraction = (state.playheadMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                    val trackWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                    Box(
                        modifier = Modifier
                            .offset { IntOffset((playheadFraction * (trackWidthPx - 3f)).roundToInt(), 0) }
                            .width(2.5.dp)
                            .fillMaxHeight()
                            .background(PureWhite),
                    )
                }
            }

            // Subtitle Cue Strip (purple blocks matching screenshot)
            if (state.subtitleCues.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    state.subtitleCues.forEach { cue ->
                        val active = state.playheadMs in cue.startMs..cue.endMs
                        Surface(
                            color = if (active) PurpleAccent400 else PurpleAccent400.copy(alpha = 0.62f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(
                                1.dp,
                                if (active) Gold400 else PurpleAccent300.copy(alpha = 0.45f),
                            ),
                            modifier = Modifier.clickable { onPlayheadChange(cue.startMs) },
                        ) {
                            Text(
                                text = cue.text,
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .width(124.dp)
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }

            // Scrubbable Playhead Slider
            Slider(
                value = state.playheadMs.toFloat().coerceIn(0f, totalMs.toFloat()),
                onValueChange = { onPlayheadChange(it.toLong()) },
                valueRange = 0f..totalMs.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = Gold400,
                    activeTrackColor = Gold400,
                    inactiveTrackColor = PurpleBorder,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("timeline_playhead_slider"),
            )

            // Bottom playhead / duration readout
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatTimecodeTenths(state.playheadMs),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                )
                Text(
                    text = formatTimecodeTenths(totalMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                )
            }
        }
    }
}

private fun formatTimecodeTenths(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val totalTenths = safe / 100L
    val tenths = (totalTenths % 10L).toInt()
    val totalSeconds = totalTenths / 10L
    val seconds = (totalSeconds % 60L).toInt()
    val totalMinutes = totalSeconds / 60L
    val minutes = (totalMinutes % 60L).toInt()
    val hours = (totalMinutes / 60L).toInt()
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d.%d", hours, minutes, seconds, tenths)
    } else {
        String.format(Locale.US, "%02d:%02d.%d", minutes, seconds, tenths)
    }
}

@Composable
private fun TimelineFullscreenPreviewDialog(
    state: TimelineEditorState,
    videoThumbnail: Bitmap?,
    activeCue: SrtCue?,
    totalMs: Long,
    onTogglePlay: () -> Unit,
    onDismiss: () -> Unit,
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = Obsidian950,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("timeline_fullscreen_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = state.sourceTitle.ifBlank { stringResource(R.string.timeline_editor_title) },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = PureWhite,
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black)
                        .border(1.dp, Gold400.copy(alpha = 0.6f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (videoThumbnail != null) {
                        Image(
                            bitmap = videoThumbnail.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    if (state.subtitleStyle.enabled && activeCue != null) {
                        Text(
                            text = activeCue.text,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 20.dp, vertical = 28.dp)
                                .background(
                                    Color.Black.copy(alpha = 0.65f),
                                    RoundedCornerShape(8.dp),
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onTogglePlay,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Gold400),
                    ) {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (state.isPlaying) "Pause" else "Play",
                            tint = Obsidian950,
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "${formatTimecodeTenths(state.playheadMs)} / ${formatTimecodeTenths(totalMs)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                }
            }
        }
    }
}

@Composable
private fun TimelineToolSelectorBar(
    activePanel: TimelineToolPanel,
    onSelectPanel: (TimelineToolPanel) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val chipWidthModifier = Modifier.width(66.dp)
        ToolPanelTabChip(
            label = stringResource(R.string.timeline_tab_clips),
            icon = Icons.Rounded.VideoLibrary,
            selected = activePanel == TimelineToolPanel.CLIPS,
            onClick = { onSelectPanel(TimelineToolPanel.CLIPS) },
            modifier = chipWidthModifier.testTag("timeline_tab_clips"),
        )
        ToolPanelTabChip(
            label = stringResource(R.string.timeline_tab_text),
            icon = Icons.Rounded.FontDownload,
            selected = activePanel == TimelineToolPanel.SUBTITLE_STYLE,
            onClick = { onSelectPanel(TimelineToolPanel.SUBTITLE_STYLE) },
            modifier = chipWidthModifier.testTag("timeline_tab_text"),
        )
        ToolPanelTabChip(
            label = stringResource(R.string.timeline_tab_mask),
            icon = Icons.Rounded.BlurOn,
            selected = activePanel == TimelineToolPanel.MASK,
            onClick = { onSelectPanel(TimelineToolPanel.MASK) },
            modifier = chipWidthModifier.testTag("timeline_tab_mask"),
        )
        ToolPanelTabChip(
            label = stringResource(R.string.timeline_tab_canvas),
            icon = Icons.Rounded.AspectRatio,
            selected = activePanel == TimelineToolPanel.CANVAS,
            onClick = { onSelectPanel(TimelineToolPanel.CANVAS) },
            modifier = chipWidthModifier.testTag("timeline_tab_canvas"),
        )
        ToolPanelTabChip(
            label = stringResource(R.string.timeline_tab_crop),
            icon = Icons.Rounded.Crop,
            selected = activePanel == TimelineToolPanel.CROP,
            onClick = { onSelectPanel(TimelineToolPanel.CROP) },
            modifier = chipWidthModifier.testTag("timeline_tab_crop"),
        )
        ToolPanelTabChip(
            label = stringResource(R.string.timeline_tab_watermark),
            icon = Icons.Rounded.BrandingWatermark,
            selected = activePanel == TimelineToolPanel.WATERMARK,
            onClick = { onSelectPanel(TimelineToolPanel.WATERMARK) },
            modifier = chipWidthModifier.testTag("timeline_tab_watermark"),
        )
        ToolPanelTabChip(
            label = stringResource(R.string.timeline_tab_audio_bgm),
            icon = Icons.Rounded.LibraryMusic,
            selected = activePanel == TimelineToolPanel.BGM,
            onClick = { onSelectPanel(TimelineToolPanel.BGM) },
            modifier = chipWidthModifier.testTag("timeline_tab_bgm"),
        )
        ToolPanelTabChip(
            label = stringResource(R.string.timeline_tab_motion),
            icon = Icons.Rounded.AutoAwesomeMotion,
            selected = activePanel == TimelineToolPanel.MOTION,
            onClick = { onSelectPanel(TimelineToolPanel.MOTION) },
            modifier = chipWidthModifier.testTag("timeline_tab_motion"),
        )
        ToolPanelTabChip(
            label = stringResource(R.string.timeline_tab_shield),
            icon = Icons.Rounded.Security,
            selected = activePanel == TimelineToolPanel.SHIELD,
            onClick = { onSelectPanel(TimelineToolPanel.SHIELD) },
            modifier = chipWidthModifier.testTag("timeline_tab_shield"),
        )
    }
}

@Composable
private fun ToolPanelTabChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = if (selected) GoldTintDark else PurpleCardSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Gold400 else Slate400,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Gold300 else Slate200,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClipToolsPanel(
    selectedClip: TimelineClip?,
    clipCount: Int,
    onSplit: () -> Unit,
    onDelete: () -> Unit,
    onSpeedChange: (Float) -> Unit,
) {
    Text(
        text = "Selected: ${selectedClip?.label ?: "Clip 1"} (${SrtFormatter.formatDurationMmSs(selectedClip?.effectiveDurationMs ?: 0L)})",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = PureWhite,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Button(
            onClick = onSplit,
            shape = MaterialTheme.shapes.small,
            colors = ButtonDefaults.buttonColors(
                containerColor = Gold400,
                contentColor = Obsidian950,
            ),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .minimumInteractiveComponentSize()
                .testTag("timeline_split_button"),
        ) {
            Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.timeline_action_split),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }

        OutlinedButton(
            onClick = onDelete,
            enabled = clipCount > 1,
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(
                1.dp,
                if (clipCount > 1) PurpleAccent300 else PurpleBorder,
            ),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .minimumInteractiveComponentSize()
                .testTag("timeline_delete_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = null,
                tint = if (clipCount > 1) PurpleAccent300 else Slate400,
                modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.timeline_action_delete),
                style = MaterialTheme.typography.labelLarge,
                color = if (clipCount > 1) PureWhite else Slate400,
            )
        }
    }

    val currentSpeed = selectedClip?.speed ?: 1.0f
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.Speed, contentDescription = null, tint = Gold400, modifier = Modifier.size(16.dp))
                Text(
                    text = stringResource(R.string.timeline_action_speed),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Slate200,
                )
            }
            Text(
                text = String.format(Locale.US, "%.2fx", currentSpeed),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Gold300,
                modifier = Modifier.testTag("timeline_speed_value"),
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speedPreset ->
                val isSelected = kotlin.math.abs(currentSpeed - speedPreset) < 0.04f
                Surface(
                    color = if (isSelected) GoldTintDark else Obsidian950,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (isSelected) Gold400 else PurpleBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSpeedChange(speedPreset) }
                        .testTag("timeline_speed_preset_${speedPreset}"),
                ) {
                    Text(
                        text = "${speedPreset}x",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) Gold300 else Slate200,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }

        Slider(
            value = currentSpeed.coerceIn(0.5f, 2.0f),
            onValueChange = onSpeedChange,
            valueRange = 0.5f..2.0f,
            colors = SliderDefaults.colors(
                thumbColor = Gold400,
                activeTrackColor = Gold400,
                inactiveTrackColor = Obsidian800,
            ),
            modifier = Modifier.testTag("timeline_speed_slider"),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubtitleStylePanel(
    style: SubtitleStyleConfig,
    activeCue: SrtCue? = null,
    hasSubtitleCues: Boolean = false,
    isTranslatingSubtitles: Boolean = false,
    hardsubMask: HardsubMaskConfig,
    disclaimerConfig: AutoDisclaimerConfig,
    safeZonePreset: SocialSafeZonePreset,
    onSelectSafeZonePreset: (SocialSafeZonePreset) -> Unit,
    onSnapSubtitleToSafeZone: () -> Unit,
    onUpdateStyle: ((SubtitleStyleConfig) -> SubtitleStyleConfig) -> Unit,
    onTranslateSubtitlesToEnglish: () -> Unit = {},
    onUpdateSubtitleCueText: (Int, String, String) -> Unit = { _, _, _ -> },
    onUpdateHardsubMask: ((HardsubMaskConfig) -> HardsubMaskConfig) -> Unit,
    onToggleDisclaimer: (Boolean) -> Unit,
    onUpdateDisclaimerText: (String) -> Unit,
    onResetDisclaimer: () -> Unit,
) {
    var showFontSizeSheet by remember { mutableStateOf(false) }
    var showEditCueDialog by remember { mutableStateOf(false) }
    val selectedFontFamily = remember(style.font) {
        FontFamily(Font(style.font.fontResId))
    }

    // 1. "Recap Video ထဲ စာတန်းထိုး ဖွင့်/ပိတ်" Master Toggle + Drag-to-Move Hint
    Surface(
        color = Obsidian950,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (style.enabled) Gold400.copy(alpha = 0.6f) else PurpleBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Subtitles,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.subtitle_enable_recap_label),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = stringResource(R.string.subtitle_enable_recap_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (style.enabled) Gold300 else Slate400,
                        )
                    }
                }
                Switch(
                    checked = style.enabled,
                    onCheckedChange = { enabled -> onUpdateStyle { it.copy(enabled = enabled) } },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Obsidian950,
                        checkedTrackColor = Gold400,
                        uncheckedTrackColor = Obsidian800,
                    ),
                    modifier = Modifier.testTag("timeline_subtitle_enabled_switch"),
                )
            }
        }
    }

    // 1B. Bilingual MM + ENG Controls + AI EN Translation + Manual Cue Editor
    Surface(
        color = Obsidian950,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Translate,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.subtitle_lang_mode_label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Slate200,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val modes = listOf(
                    SubtitleLanguageMode.MYANMAR_ONLY to R.string.subtitle_lang_mm,
                    SubtitleLanguageMode.ENGLISH_ONLY to R.string.subtitle_lang_en,
                    SubtitleLanguageMode.BILINGUAL_MM_ENG to R.string.subtitle_lang_bilingual,
                )
                modes.forEach { (mode, labelRes) ->
                    val selected = style.languageMode == mode
                    Surface(
                        color = if (selected) GoldTintDark else PurpleCardSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.2.dp, if (selected) Gold400 else PurpleBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onUpdateStyle { it.copy(languageMode = mode, enabled = true) }
                            }
                            .testTag("timeline_subtitle_lang_${mode.name}"),
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Gold300 else Slate200,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            if (style.languageMode == SubtitleLanguageMode.BILINGUAL_MM_ENG) {
                Surface(
                    color = PurpleTintDark,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, PurpleAccent300.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            onUpdateStyle { it.copy(secondaryLineOnTop = !it.secondaryLineOnTop) }
                        }
                        .testTag("timeline_subtitle_swap_order_btn"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = null,
                            tint = Gold300,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (style.secondaryLineOnTop) R.string.subtitle_swap_order_eng_top
                                else R.string.subtitle_swap_order_mm_top
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onTranslateSubtitlesToEnglish,
                    enabled = hasSubtitleCues && !isTranslatingSubtitles,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PurpleAccent400,
                        contentColor = PureWhite,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("timeline_subtitle_translate_en_btn"),
                ) {
                    if (isTranslatingSubtitles) {
                        CircularProgressIndicator(
                            color = Gold400,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.subtitle_translate_en_btn),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = { showEditCueDialog = true },
                    enabled = activeCue != null,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("timeline_subtitle_edit_cue_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = Gold300,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.subtitle_edit_cue_btn),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    // 1C. Auto 6-Color Palette (ဝါ • စိမ်း • နီ • ပြာ • အညို • ပန်းရောင်)
    Surface(
        color = Obsidian950,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.subtitle_auto_color_label),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Slate200,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    AnimatedCaptionEngine.AUTO_RAINBOW_PALETTE.forEach { argb ->
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(0.6.dp, PureWhite.copy(alpha = 0.6f), CircleShape),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val colorModes = listOf(
                    AutoColorPaletteMode.SINGLE_COLOR to R.string.subtitle_color_mode_single,
                    AutoColorPaletteMode.AUTO_RAINBOW_WORDS to R.string.subtitle_color_mode_words,
                    AutoColorPaletteMode.AUTO_RAINBOW_LINES to R.string.subtitle_color_mode_lines,
                )
                colorModes.forEach { (mode, labelRes) ->
                    val selected = style.autoColorMode == mode
                    Surface(
                        color = if (selected) GoldTintDark else PurpleCardSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.2.dp, if (selected) Gold400 else PurpleBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onUpdateStyle { it.copy(autoColorMode = mode, enabled = true) }
                            }
                            .testTag("timeline_subtitle_auto_color_${mode.name}"),
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Gold300 else Slate200,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }
    }

    // 1D. Custom Variety Controls (Box / Shadow / Bold + Secondary Color/Size + Spacing/Gap)
    Surface(
        color = Obsidian950,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.subtitle_custom_variety_label),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Gold300,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val toggles = listOf(
                    Triple(
                        R.string.subtitle_bg_box_toggle,
                        style.showBackgroundBox,
                        "timeline_subtitle_toggle_bg_box",
                    ) to { onUpdateStyle { it.copy(showBackgroundBox = !it.showBackgroundBox) } },
                    Triple(
                        R.string.subtitle_shadow_toggle,
                        style.shadowEnabled,
                        "timeline_subtitle_toggle_shadow",
                    ) to { onUpdateStyle { it.copy(shadowEnabled = !it.shadowEnabled) } },
                    Triple(
                        R.string.subtitle_bold_toggle,
                        style.boldText,
                        "timeline_subtitle_toggle_bold",
                    ) to { onUpdateStyle { it.copy(boldText = !it.boldText) } },
                )
                toggles.forEach { (meta, onToggle) ->
                    val (labelRes, isOn, tag) = meta
                    Surface(
                        color = if (isOn) GoldTintDark else PurpleCardSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (isOn) Gold400 else PurpleBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggle)
                            .testTag(tag),
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isOn) FontWeight.Bold else FontWeight.Medium,
                            color = if (isOn) Gold300 else Slate400,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            if (style.languageMode != SubtitleLanguageMode.MYANMAR_ONLY) {
                SubtitleColorPickerRow(
                    title = stringResource(R.string.subtitle_secondary_color_label),
                    selectedArgb = style.secondaryTextColorArgb,
                    testTagPrefix = "timeline_secondary_color",
                    onSelectColor = { argb -> onUpdateStyle { it.copy(secondaryTextColorArgb = argb) } },
                )
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.subtitle_secondary_size_label),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Slate200,
                        )
                        Text(
                            text = "${(style.secondaryFontSizeScale * 100f).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                        )
                    }
                    Slider(
                        value = style.secondaryFontSizeScale.coerceIn(0.60f, 1.0f),
                        onValueChange = { s -> onUpdateStyle { it.copy(secondaryFontSizeScale = s) } },
                        valueRange = 0.60f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = Gold400,
                            activeTrackColor = Gold400,
                            inactiveTrackColor = Obsidian800,
                        ),
                        modifier = Modifier.testTag("timeline_secondary_size_slider"),
                    )
                }
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.subtitle_line_gap_label),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Slate200,
                        )
                        Text(
                            text = "${String.format(Locale.US, "%.1f", style.lineGapDp)} dp",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                        )
                    }
                    Slider(
                        value = style.lineGapDp.coerceIn(0f, 8f),
                        onValueChange = { gap -> onUpdateStyle { it.copy(lineGapDp = gap) } },
                        valueRange = 0f..8f,
                        colors = SliderDefaults.colors(
                            thumbColor = Gold400,
                            activeTrackColor = Gold400,
                            inactiveTrackColor = Obsidian800,
                        ),
                        modifier = Modifier.testTag("timeline_line_gap_slider"),
                    )
                }
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.subtitle_letter_spacing_label),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Slate200,
                    )
                    Text(
                        text = "${String.format(Locale.US, "%.1f", style.letterSpacingSp)} sp",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                    )
                }
                Slider(
                    value = style.letterSpacingSp.coerceIn(0f, 4f),
                    onValueChange = { sp -> onUpdateStyle { it.copy(letterSpacingSp = sp) } },
                    valueRange = 0f..4f,
                    colors = SliderDefaults.colors(
                        thumbColor = Gold400,
                        activeTrackColor = Gold400,
                        inactiveTrackColor = Obsidian800,
                    ),
                    modifier = Modifier.testTag("timeline_letter_spacing_slider"),
                )
            }
        }
    }

    if (showEditCueDialog && activeCue != null) {
        val pair = remember(activeCue) { AnimatedCaptionEngine.extractBilingualPair(activeCue) }
        var mmDraft by remember(activeCue.index, pair.first) { mutableStateOf(pair.first) }
        var enDraft by remember(activeCue.index, pair.second) { mutableStateOf(pair.second.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showEditCueDialog = false },
            containerColor = PurpleCardSurface,
            title = {
                Text(
                    text = stringResource(R.string.subtitle_edit_dialog_title, activeCue.index + 1),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = mmDraft,
                        onValueChange = { mmDraft = it },
                        label = { Text(stringResource(R.string.subtitle_edit_mm_label)) },
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Gold400,
                            unfocusedBorderColor = PurpleBorder,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite,
                            focusedLabelColor = Gold300,
                            unfocusedLabelColor = Slate400,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("subtitle_edit_mm_input"),
                    )
                    OutlinedTextField(
                        value = enDraft,
                        onValueChange = { enDraft = it },
                        label = { Text(stringResource(R.string.subtitle_edit_en_label)) },
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Gold400,
                            unfocusedBorderColor = PurpleBorder,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite,
                            focusedLabelColor = Gold300,
                            unfocusedLabelColor = Slate400,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("subtitle_edit_en_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSubtitleCueText(activeCue.index, mmDraft, enDraft)
                        showEditCueDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Gold400, contentColor = Obsidian950),
                    modifier = Modifier.testTag("subtitle_edit_save_btn"),
                ) {
                    Text(stringResource(R.string.inline_editor_time_dialog_apply), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEditCueDialog = false },
                    modifier = Modifier.testTag("subtitle_edit_cancel_btn"),
                ) {
                    Text(stringResource(R.string.inline_editor_time_dialog_cancel), color = Slate200)
                }
            },
        )
    }

    // 2. CapCut / Reels Word-by-Word Animated Subtitles (Templates, Live Stage, Grouping & Style)
    CaptionAnimationControls(
        style = style,
        onUpdateStyle = onUpdateStyle,
    )

    HorizontalDivider(color = PurpleBorder)

    // 3. "ဖောင့်" Burmese Font Picker
    Text(
        text = stringResource(R.string.subtitle_font_label),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = Slate200,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BurmeseSubtitleFont.entries.forEach { fontOption ->
            val selected = style.font == fontOption
            Surface(
                color = if (selected) GoldTintDark else Obsidian950,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, if (selected) Gold400 else PurpleBorder),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .minimumInteractiveComponentSize()
                    .clickable { onUpdateStyle { it.copy(font = fontOption) } }
                    .testTag("timeline_font_${fontOption.name}"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "မင်္ဂလာပါ",
                        fontFamily = FontFamily(Font(fontOption.fontResId)),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (selected) Gold300 else PureWhite,
                    )
                    Text(
                        text = fontOption.displayName,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (selected) Gold400 else Slate400,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    // 3. "ဖောင့် အရွယ်" (12px - 28px BottomSheet Picker) + "Border အရွယ်"
    Surface(
        color = Obsidian950,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .minimumInteractiveComponentSize()
            .clickable { showFontSizeSheet = true }
            .testTag("timeline_font_size_picker_btn"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.FontDownload,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier.size(17.dp),
                )
                Text(
                    text = stringResource(R.string.subtitle_font_size_label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Slate200,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    color = GoldTintDark,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Gold400),
                ) {
                    Text(
                        text = "${style.fontSizeSp.roundToInt()} px",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Gold300,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("timeline_font_size_value"),
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Choose font size",
                    tint = Gold300,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }

    // Quick Size Presets (သေး / လတ် / ကြီး / အကြီး) matching screenshot 17-57-01
    val sizePresets = listOf(
        14f to R.string.subtitle_size_preset_small,
        18f to R.string.subtitle_size_preset_medium,
        23f to R.string.subtitle_size_preset_large,
        28f to R.string.subtitle_size_preset_xlarge,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        sizePresets.forEach { (presetSize, labelRes) ->
            val selected = abs(style.fontSizeSp - presetSize) <= 1.5f
            Surface(
                color = if (selected) GoldTintDark else Obsidian950,
                shape = CircleShape,
                border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { onUpdateStyle { it.copy(fontSizeSp = presetSize) } }
                    .testTag("timeline_font_size_preset_${presetSize.toInt()}"),
            ) {
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) Gold300 else Slate200,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }

    // Subtitle Position Presets (အောက်ဘက် / အလယ် / အပေါ်ဘက်) matching screenshot 17-57-01
    Text(
        text = stringResource(R.string.subtitle_pos_label),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = Slate200,
    )
    val positionPresets = listOf(
        0.78f to R.string.subtitle_pos_bottom,
        0.50f to R.string.subtitle_pos_center,
        0.18f to R.string.subtitle_pos_top,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        positionPresets.forEach { (yFrac, labelRes) ->
            val selected = abs(style.verticalPositionFraction - yFrac) <= 0.12f
            Surface(
                color = if (selected) PurpleTintDark else Obsidian950,
                shape = CircleShape,
                border = BorderStroke(1.dp, if (selected) PurpleAccent400 else PurpleBorder),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { onUpdateStyle { it.copy(verticalPositionFraction = yFrac) } }
                    .testTag("timeline_subtitle_pos_${(yFrac * 100).toInt()}"),
            ) {
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) PureWhite else Slate200,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }

    if (showFontSizeSheet) {
        SubtitleFontSizePickerSheet(
            selectedSizePx = style.fontSizeSp.roundToInt().coerceIn(12, 28),
            fontFamily = selectedFontFamily,
            onSelectSizePx = { px ->
                onUpdateStyle { it.copy(fontSizeSp = px.toFloat()) }
            },
            onDismiss = { showFontSizeSheet = false },
        )
    }

    // "Border အရွယ်" Slider
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.subtitle_border_size_label),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Slate200,
            )
            Text(
                text = "${String.format(Locale.US, "%.1f", style.borderSizePx)} px",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Gold300,
                modifier = Modifier.testTag("timeline_border_size_value"),
            )
        }
        Slider(
            value = style.borderSizePx.coerceIn(0f, 6f),
            onValueChange = { borderPx -> onUpdateStyle { it.copy(borderSizePx = borderPx) } },
            valueRange = 0f..6f,
            colors = SliderDefaults.colors(
                thumbColor = Gold400,
                activeTrackColor = Gold400,
                inactiveTrackColor = Obsidian800,
            ),
            modifier = Modifier.testTag("timeline_border_size_slider"),
        )
    }

    // 4. "ဖောင့် အရောင်" & "Border အရောင်" (White, Yellow, Sky, Mint, Coral, Black + Hex Input)
    SubtitleColorPickerRow(
        title = stringResource(R.string.subtitle_font_color_label),
        selectedArgb = style.textColorArgb,
        testTagPrefix = "timeline_text_color",
        onSelectColor = { argb -> onUpdateStyle { it.copy(textColorArgb = argb) } },
    )

    SubtitleColorPickerRow(
        title = stringResource(R.string.subtitle_border_color_label),
        selectedArgb = style.borderColorArgb,
        testTagPrefix = "timeline_border_color",
        onSelectColor = { argb -> onUpdateStyle { it.copy(borderColorArgb = argb) } },
    )

    // 5. "စာတန်းထိုး နေရာ" Slider + Quick Top/Mid/Bottom & Center X
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.subtitle_position_label),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Slate200,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "X:${(style.horizontalPositionFraction * 100).roundToInt()}% • Y:${(style.verticalPositionFraction * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Gold300,
                    modifier = Modifier.testTag("timeline_subtitle_pos_value"),
                )
                if (abs(style.horizontalPositionFraction - 0.50f) > 0.02f) {
                    Surface(
                        color = PurpleTintDark,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, PurpleAccent300),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onUpdateStyle { it.copy(horizontalPositionFraction = 0.50f) }
                            }
                            .testTag("timeline_subtitle_center_x_btn"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CenterFocusStrong,
                                contentDescription = null,
                                tint = Gold300,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = stringResource(R.string.subtitle_pos_reset_btn),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = Gold300,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
        Slider(
            value = style.verticalPositionFraction.coerceIn(0.08f, 0.92f),
            onValueChange = { y -> onUpdateStyle { it.copy(verticalPositionFraction = y) } },
            valueRange = 0.08f..0.92f,
            colors = SliderDefaults.colors(
                thumbColor = Gold400,
                activeTrackColor = Gold400,
                inactiveTrackColor = Obsidian800,
            ),
            modifier = Modifier.testTag("timeline_subtitle_pos_y_slider"),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                "Top" to 0.16f,
                "Mid" to 0.50f,
                "Bottom" to 0.75f,
            ).forEach { (label, frac) ->
                val selected = abs(style.verticalPositionFraction - frac) < 0.08f
                Surface(
                    color = if (selected) GoldTintDark else Obsidian950,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .minimumInteractiveComponentSize()
                        .clickable { onUpdateStyle { it.copy(verticalPositionFraction = frac) } },
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) Gold300 else Slate200,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 10.dp),
                    )
                }
            }
        }

        SafeZoneSelectorSection(
            selectedPreset = safeZonePreset,
            onSelectPreset = onSelectSafeZonePreset,
            onSnapSubtitle = onSnapSubtitleToSafeZone,
        )
    }

    HorizontalDivider(color = PurpleBorder)

    // 6. "နောက်ခံ Blur" Toggle + "Blur နေရာ", "Blur အကျယ်", "Blur အမြင့်" Sliders
    Surface(
        color = Obsidian950,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (hardsubMask.enabled) Gold400.copy(alpha = 0.65f) else PurpleBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BlurOn,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.subtitle_blur_toggle),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = stringResource(R.string.subtitle_blur_section_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                        )
                    }
                }
                Switch(
                    checked = hardsubMask.enabled,
                    onCheckedChange = { enabled ->
                        onUpdateHardsubMask { it.copy(enabled = enabled) }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Obsidian950,
                        checkedTrackColor = Gold400,
                        uncheckedTrackColor = Obsidian800,
                    ),
                    modifier = Modifier.testTag("timeline_subtitle_blur_switch"),
                )
            }

            // Blur နေရာ (Vertical Position)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.subtitle_blur_pos_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate200,
                )
                Text(
                    text = "${(hardsubMask.centerYFraction * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Gold300,
                )
            }
            Slider(
                value = hardsubMask.centerYFraction.coerceIn(0.08f, 0.94f),
                onValueChange = { y ->
                    onUpdateHardsubMask { it.copy(enabled = true, centerYFraction = y) }
                },
                valueRange = 0.08f..0.94f,
                colors = SliderDefaults.colors(
                    thumbColor = Gold400,
                    activeTrackColor = Gold400,
                    inactiveTrackColor = Obsidian800,
                ),
                modifier = Modifier.testTag("timeline_subtitle_blur_pos_slider"),
            )

            // Blur အကျယ် (Width)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.subtitle_blur_width_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate200,
                )
                Text(
                    text = "${(hardsubMask.widthFraction * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Gold300,
                )
            }
            Slider(
                value = hardsubMask.widthFraction.coerceIn(0.25f, 1.0f),
                onValueChange = { w ->
                    onUpdateHardsubMask { it.copy(enabled = true, widthFraction = w) }
                },
                valueRange = 0.25f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = Gold400,
                    activeTrackColor = Gold400,
                    inactiveTrackColor = Obsidian800,
                ),
                modifier = Modifier.testTag("timeline_subtitle_blur_width_slider"),
            )

            // Blur အမြင့် (Height)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.subtitle_blur_height_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate200,
                )
                Text(
                    text = "${(hardsubMask.heightFraction * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = PurpleAccent300,
                )
            }
            Slider(
                value = hardsubMask.heightFraction.coerceIn(0.06f, 0.36f),
                onValueChange = { h ->
                    onUpdateHardsubMask { it.copy(enabled = true, heightFraction = h) }
                },
                valueRange = 0.06f..0.36f,
                colors = SliderDefaults.colors(
                    thumbColor = PurpleAccent300,
                    activeTrackColor = PurpleAccent400,
                    inactiveTrackColor = Obsidian800,
                ),
                modifier = Modifier.testTag("timeline_subtitle_blur_height_slider"),
            )
        }
    }

    HorizontalDivider(color = PurpleBorder)

    // 7. Background Pill Color
    Text(
        text = stringResource(R.string.subtitle_bg_color_label),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = Slate200,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val bgSwatches = listOf(
            "none" to 0x00000000L,
            "black" to 0xB8000000L,
            "obsidian" to 0xCC090711L,
            "purple" to 0xCC3B1E6DL,
            "gold" to 0xCC78350FL,
            "crimson" to 0xCC7F1D1DL,
        )
        bgSwatches.forEach { (key, argb) ->
            ColorSwatchDot(
                color = if (argb == 0x00000000L) Obsidian900 else Color(argb),
                selected = style.backgroundColorArgb == argb,
                isTransparent = argb == 0x00000000L,
                contentDesc = "Background color $key",
                onClick = { onUpdateStyle { it.copy(backgroundColorArgb = argb) } },
                modifier = Modifier.testTag("timeline_bg_color_$key"),
            )
        }
    }

    HorizontalDivider(color = PurpleBorder)

    // 6. Auto Disclaimer Banner & End Card
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Gavel,
                contentDescription = null,
                tint = Gold400,
                modifier = Modifier.size(17.dp),
            )
            Column {
                Text(
                    text = stringResource(R.string.disclaimer_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                )
                Text(
                    text = "Burned-in watermark & closing .srt cue",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                )
            }
        }
        Switch(
            checked = disclaimerConfig.enabled,
            onCheckedChange = onToggleDisclaimer,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Obsidian950,
                checkedTrackColor = Gold400,
                uncheckedTrackColor = Obsidian800,
            ),
            modifier = Modifier.testTag("timeline_disclaimer_switch"),
        )
    }

    if (disclaimerConfig.enabled) {
        OutlinedTextField(
            value = disclaimerConfig.text,
            onValueChange = onUpdateDisclaimerText,
            minLines = 2,
            maxLines = 3,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Gold400,
                unfocusedBorderColor = PurpleBorder,
                focusedTextColor = PureWhite,
                unfocusedTextColor = PureWhite,
                cursorColor = Gold400,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("timeline_disclaimer_input"),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = onResetDisclaimer) {
                Text(
                    text = stringResource(R.string.disclaimer_reset_default),
                    style = MaterialTheme.typography.labelSmall,
                    color = Gold300,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CanvasAspectPanel(
    selectedRatio: CanvasAspectRatio,
    safeZonePreset: SocialSafeZonePreset,
    scaleMode: VideoScaleMode,
    backgroundStyle: CanvasBackgroundStyle,
    selectedBgArgb: Long,
    sourceWidthPx: Int,
    sourceHeightPx: Int,
    onSelectRatio: (CanvasAspectRatio) -> Unit,
    onSelectSafeZonePreset: (SocialSafeZonePreset) -> Unit,
    onSnapSubtitleToSafeZone: () -> Unit,
    onSelectScaleMode: (VideoScaleMode) -> Unit,
    onSelectBackgroundStyle: (CanvasBackgroundStyle) -> Unit,
    onSelectBgColor: (Long) -> Unit,
) {
    val activeExportSize = CanvasLayoutMath.computeExportDimensions(
        canvasRatio = selectedRatio,
        sourceWidth = sourceWidthPx,
        sourceHeight = sourceHeightPx,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.canvas_ratio_title),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Slate200,
        )
        Surface(
            color = PurpleTintDark,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, Gold400.copy(alpha = 0.45f)),
            modifier = Modifier.testTag("timeline_export_resolution_badge"),
        ) {
            Text(
                text = "${activeExportSize.width}×${activeExportSize.height}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Gold300,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CanvasAspectRatio.entries.forEach { ratio ->
            val selected = selectedRatio == ratio
            val ratioSize = CanvasLayoutMath.computeExportDimensions(ratio, sourceWidthPx, sourceHeightPx)
            Surface(
                color = if (selected) GoldTintDark else Obsidian950,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, if (selected) Gold400 else PurpleBorder),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .minimumInteractiveComponentSize()
                    .clickable { onSelectRatio(ratio) }
                    .testTag("timeline_canvas_${ratio.name}"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = ratio.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Gold300 else PureWhite,
                        maxLines = 1,
                    )
                    Text(
                        text = "${ratioSize.width}×${ratioSize.height}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = if (selected) Gold400 else Slate400,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    Text(
        text = stringResource(R.string.canvas_scale_mode_title),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = Slate200,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        VideoScaleMode.entries.forEach { mode ->
            val selected = scaleMode == mode
            Surface(
                color = if (selected) GoldTintDark else Obsidian950,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, if (selected) Gold400 else PurpleBorder),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .minimumInteractiveComponentSize()
                    .clickable { onSelectScaleMode(mode) }
                    .testTag("timeline_scale_mode_${mode.name}"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (mode == VideoScaleMode.FIT) Icons.Rounded.FitScreen else Icons.Rounded.Crop,
                            contentDescription = null,
                            tint = if (selected) Gold300 else Slate400,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (mode == VideoScaleMode.FIT) {
                                stringResource(R.string.canvas_scale_fit_title)
                            } else {
                                stringResource(R.string.canvas_scale_crop_title)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Gold300 else PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = if (mode == VideoScaleMode.FIT) {
                            stringResource(R.string.canvas_scale_fit_desc)
                        } else {
                            stringResource(R.string.canvas_scale_crop_desc)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (selected) Gold400 else Slate400,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    if (scaleMode == VideoScaleMode.FIT) {
        Text(
            text = stringResource(R.string.canvas_bg_style_title),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Slate200,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CanvasBackgroundStyle.entries.forEach { bgStyle ->
                val selected = backgroundStyle == bgStyle
                Surface(
                    color = if (selected) PurpleTintDark else Obsidian950,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, if (selected) Gold400 else PurpleBorder),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .minimumInteractiveComponentSize()
                        .clickable { onSelectBackgroundStyle(bgStyle) }
                        .testTag("timeline_bg_style_${bgStyle.name}"),
                ) {
                    Text(
                        text = when (bgStyle) {
                            CanvasBackgroundStyle.BLUR_BACKGROUND -> stringResource(R.string.canvas_bg_blur)
                            CanvasBackgroundStyle.BLACK_BARS -> stringResource(R.string.canvas_bg_black)
                            CanvasBackgroundStyle.CUSTOM_COLOR -> stringResource(R.string.canvas_bg_color)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) Gold300 else Slate200,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                    )
                }
            }
        }

        if (backgroundStyle == CanvasBackgroundStyle.CUSTOM_COLOR) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val canvasBgs = listOf(
                    "obsidian" to 0xFF090711L,
                    "black" to 0xFF000000L,
                    "plum" to 0xFF23133AL,
                    "indigo" to 0xFF1E1B4BL,
                    "slate" to 0xFF1E293BL,
                )
                canvasBgs.forEach { (key, argb) ->
                    ColorSwatchDot(
                        color = Color(argb),
                        selected = selectedBgArgb == argb,
                        contentDesc = "Canvas background $key",
                        onClick = { onSelectBgColor(argb) },
                        modifier = Modifier.testTag("timeline_canvas_bg_$key"),
                    )
                }
            }
        }
    }

    HorizontalDivider(color = PurpleBorder)

    SafeZoneSelectorSection(
        selectedPreset = safeZonePreset,
        onSelectPreset = onSelectSafeZonePreset,
        onSnapSubtitle = onSnapSubtitleToSafeZone,
    )
}

@Composable
private fun SafeZoneSelectorSection(
    selectedPreset: SocialSafeZonePreset,
    onSelectPreset: (SocialSafeZonePreset) -> Unit,
    onSnapSubtitle: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.GridOn,
                contentDescription = null,
                tint = EmeraldSuccessDark,
                modifier = Modifier.size(16.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.safe_zone_title),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                )
                Text(
                    text = stringResource(R.string.safe_zone_subtitle),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Slate400,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SocialSafeZonePreset.entries.forEach { preset ->
                val selected = selectedPreset == preset
                Surface(
                    color = when {
                        selected && preset == SocialSafeZonePreset.OFF -> PurpleTintDark
                        selected -> EmeraldTintDark
                        else -> Obsidian950
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.2.dp,
                        when {
                            selected && preset == SocialSafeZonePreset.OFF -> PurpleAccent400
                            selected -> EmeraldSuccessDark
                            else -> PurpleBorder
                        },
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .minimumInteractiveComponentSize()
                        .clickable { onSelectPreset(preset) }
                        .testTag("timeline_safe_zone_preset_${preset.name}"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) PureWhite else Slate200,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = preset.badge,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = if (selected) EmeraldSuccessDark else Slate400,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        if (selectedPreset != SocialSafeZonePreset.OFF) {
            OutlinedButton(
                onClick = onSnapSubtitle,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Gold400.copy(alpha = 0.75f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("timeline_safe_zone_panel_snap_btn"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CenterFocusStrong,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.safe_zone_auto_snap_btn),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Gold300,
                )
            }
        }
    }
}

@Composable
private fun TimelineSafeZoneOverlay(
    preset: SocialSafeZonePreset,
    isSubtitleSafe: Boolean,
    modifier: Modifier = Modifier,
) {
    val safeColor = if (isSubtitleSafe) EmeraldSuccessDark else Gold400
    val dangerFill = CrimsonErrorDark.copy(alpha = 0.24f)
    val dangerStroke = CrimsonErrorDark.copy(alpha = 0.65f)

    Box(
        modifier = modifier.testTag("timeline_safe_zone_overlay_${preset.name}"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val topH = h * preset.topUnsafeFraction
            val bottomH = h * preset.bottomUnsafeFraction
            val leftW = w * preset.leftUnsafeFraction
            val rightW = w * preset.rightUnsafeFraction

            // Top UI hazard band
            if (topH > 0f) {
                drawRect(color = dangerFill, topLeft = Offset.Zero, size = Size(w, topH))
            }
            // Bottom caption / scrubber hazard band
            if (bottomH > 0f) {
                drawRect(color = dangerFill, topLeft = Offset(0f, h - bottomH), size = Size(w, bottomH))
            }
            // Left hazard edge
            if (leftW > 0f) {
                drawRect(
                    color = dangerFill.copy(alpha = 0.16f),
                    topLeft = Offset(0f, topH),
                    size = Size(leftW, (h - topH - bottomH).coerceAtLeast(0f)),
                )
            }
            // Right action buttons rail (TikTok / Reels)
            if (rightW > 0f) {
                val midH = (h - topH - bottomH).coerceAtLeast(0f)
                drawRect(
                    color = dangerFill,
                    topLeft = Offset(w - rightW, topH),
                    size = Size(rightW, midH),
                )
                if (preset == SocialSafeZonePreset.TIKTOK || preset == SocialSafeZonePreset.REELS_SHORTS) {
                    val cx = w - rightW * 0.5f
                    val dotRadius = (rightW * 0.24f).coerceIn(3f, 8f)
                    listOf(0.50f, 0.60f, 0.70f, 0.80f).forEach { yFrac ->
                        drawCircle(
                            color = PureWhite.copy(alpha = 0.42f),
                            radius = dotRadius,
                            center = Offset(cx, h * yFrac),
                        )
                    }
                }
            }

            // Inner Safe Zone Dashed Rectangle
            val safeW = (w - leftW - rightW).coerceAtLeast(1f)
            val safeH = (h - topH - bottomH).coerceAtLeast(1f)
            drawRect(
                color = safeColor,
                topLeft = Offset(leftW, topH),
                size = Size(safeW, safeH),
                style = Stroke(
                    width = 2.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
                ),
            )
            // Outer hazard edge line
            drawLine(
                color = dangerStroke,
                start = Offset(0f, h - bottomH),
                end = Offset(w, h - bottomH),
                strokeWidth = 1.5f,
            )
        }

        // Top UI Label
        Surface(
            color = Obsidian950.copy(alpha = 0.78f),
            shape = CircleShape,
            border = BorderStroke(1.dp, safeColor.copy(alpha = 0.7f)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp),
        ) {
            Text(
                text = "${preset.label} Safe",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                fontWeight = FontWeight.Bold,
                color = safeColor,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }

        // Bottom Hazard Label
        Text(
            text = stringResource(R.string.safe_zone_bottom_caption_label),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
            fontWeight = FontWeight.SemiBold,
            color = PureWhite.copy(alpha = 0.75f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 8.dp, bottom = 4.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CropToolsPanel(
    cropSpec: com.example.model.CropSpec,
    scaleMode: VideoScaleMode,
    onSelectScaleMode: (VideoScaleMode) -> Unit,
    onApplyPreset: (String, Float?) -> Unit,
    onAdjustBounds: (Float, Float, Float) -> Unit,
    onResetCrop: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "Crop Framing (${cropSpec.presetLabel})",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Slate200,
        )
        TextButton(
            onClick = onResetCrop,
            modifier = Modifier.testTag("timeline_crop_reset_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.RestartAlt,
                contentDescription = null,
                tint = Gold400,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "Reset",
                style = MaterialTheme.typography.labelSmall,
                color = Gold300,
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        VideoScaleMode.entries.forEach { mode ->
            val selected = scaleMode == mode
            Surface(
                color = if (selected) GoldTintDark else Obsidian950,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .minimumInteractiveComponentSize()
                    .clickable { onSelectScaleMode(mode) }
                    .testTag("timeline_crop_scale_${mode.name}"),
            ) {
                Text(
                    text = if (mode == VideoScaleMode.FIT) {
                        stringResource(R.string.canvas_scale_fit_title)
                    } else {
                        stringResource(R.string.canvas_scale_crop_title)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = if (selected) Gold300 else Slate200,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                )
            }
        }
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val presets = listOf<Pair<String, Float?>>(
            "Original" to null,
            "16:9" to 16f / 9f,
            "9:16" to 9f / 16f,
            "1:1" to 1f,
            "4:5" to 4f / 5f,
        )
        presets.forEach { (label, ratio) ->
            val selected = cropSpec.presetLabel == label
            Surface(
                color = if (selected) GoldTintDark else Obsidian950,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onApplyPreset(label, ratio) }
                    .testTag("timeline_crop_preset_$label"),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = if (selected) Gold300 else Slate200,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }
    }

    val hInset = cropSpec.left.coerceIn(0f, 0.35f)
    val vInset = cropSpec.top.coerceIn(0f, 0.35f)

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Horizontal Inset Trim",
                style = MaterialTheme.typography.labelSmall,
                color = Slate400,
            )
            Text(
                text = "${(hInset * 200).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = Gold300,
                fontWeight = FontWeight.Bold,
            )
        }
        Slider(
            value = hInset,
            onValueChange = { onAdjustBounds(it, vInset, cropSpec.zoomScale) },
            valueRange = 0f..0.35f,
            colors = SliderDefaults.colors(
                thumbColor = Gold400,
                activeTrackColor = Gold400,
                inactiveTrackColor = Obsidian800,
            ),
            modifier = Modifier.testTag("timeline_crop_horizontal_slider"),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Vertical Inset Trim",
                style = MaterialTheme.typography.labelSmall,
                color = Slate400,
            )
            Text(
                text = "${(vInset * 200).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall,
                color = Gold300,
                fontWeight = FontWeight.Bold,
            )
        }
        Slider(
            value = vInset,
            onValueChange = { onAdjustBounds(hInset, it, cropSpec.zoomScale) },
            valueRange = 0f..0.35f,
            colors = SliderDefaults.colors(
                thumbColor = Gold400,
                activeTrackColor = Gold400,
                inactiveTrackColor = Obsidian800,
            ),
            modifier = Modifier.testTag("timeline_crop_vertical_slider"),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Zoom Scale",
                style = MaterialTheme.typography.labelSmall,
                color = Slate400,
            )
            Text(
                text = String.format(Locale.US, "%.2fx", cropSpec.zoomScale),
                style = MaterialTheme.typography.labelSmall,
                color = Gold300,
                fontWeight = FontWeight.Bold,
            )
        }
        Slider(
            value = cropSpec.zoomScale.coerceIn(1f, 2.5f),
            onValueChange = { onAdjustBounds(hInset, vInset, it) },
            valueRange = 1f..2.5f,
            colors = SliderDefaults.colors(
                thumbColor = PurpleAccent300,
                activeTrackColor = PurpleAccent400,
                inactiveTrackColor = Obsidian800,
            ),
            modifier = Modifier.testTag("timeline_crop_zoom_slider"),
        )
    }
}

@Composable
private fun ColorSwatchDot(
    color: Color,
    selected: Boolean,
    contentDesc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isTransparent: Boolean = false,
) {
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) Gold400 else PurpleBorder,
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (isTransparent) {
            Text(
                text = "∅",
                style = MaterialTheme.typography.labelMedium,
                color = Slate400,
            )
        }
    }
}

private fun applyProportionalTextureTransform(
    textureView: TextureView,
    viewWidth: Int,
    viewHeight: Int,
    layout: NormalizedCanvasLayout,
) {
    if (viewWidth <= 0 || viewHeight <= 0) return
    val spanX = (layout.fgSrcRight - layout.fgSrcLeft).coerceIn(0.05f, 1f)
    val spanY = (layout.fgSrcBottom - layout.fgSrcTop).coerceIn(0.05f, 1f)
    val scaleX = 1f / spanX
    val scaleY = 1f / spanY
    val transX = -layout.fgSrcLeft * viewWidth * scaleX
    val transY = -layout.fgSrcTop * viewHeight * scaleY

    val matrix = Matrix().apply {
        setScale(scaleX, scaleY)
        postTranslate(transX, transY)
    }
    textureView.setTransform(matrix)
}

private fun createFastBlurredBitmap(source: Bitmap, radius: Int = 8): Bitmap {
    val maxDim = 72
    val srcW = source.width.coerceAtLeast(1)
    val srcH = source.height.coerceAtLeast(1)
    val scale = maxDim.toFloat() / max(srcW, srcH).toFloat()
    val w = (srcW * scale).roundToInt().coerceAtLeast(8)
    val h = (srcH * scale).roundToInt().coerceAtLeast(8)
    val small = Bitmap.createScaledBitmap(source, w, h, true)
    val copy = small.copy(Bitmap.Config.ARGB_8888, true)
    if (small != source && small != copy) small.recycle()

    val r = radius.coerceIn(2, 12)
    val pixels = IntArray(w * h)
    val temp = IntArray(w * h)
    copy.getPixels(pixels, 0, w, 0, 0, w, h)

    // 2-pass separable box blur (fast ~0.3ms for 72px texture, works on API 24+)
    repeat(2) {
        // Horizontal pass
        for (y in 0 until h) {
            val rowOff = y * w
            for (x in 0 until w) {
                var rr = 0
                var gg = 0
                var bb = 0
                var count = 0
                for (dx in -r..r) {
                    val sx = min(w - 1, max(0, x + dx))
                    val c = pixels[rowOff + sx]
                    rr += (c shr 16) and 0xFF
                    gg += (c shr 8) and 0xFF
                    bb += c and 0xFF
                    count++
                }
                temp[rowOff + x] = (0xFF shl 24) or ((rr / count) shl 16) or ((gg / count) shl 8) or (bb / count)
            }
        }
        // Vertical pass
        for (x in 0 until w) {
            for (y in 0 until h) {
                var rr = 0
                var gg = 0
                var bb = 0
                var count = 0
                for (dy in -r..r) {
                    val sy = min(h - 1, max(0, y + dy))
                    val c = temp[sy * w + x]
                    rr += (c shr 16) and 0xFF
                    gg += (c shr 8) and 0xFF
                    bb += c and 0xFF
                    count++
                }
                pixels[y * w + x] = (0xFF shl 24) or ((rr / count) shl 16) or ((gg / count) shl 8) or (bb / count)
            }
        }
    }

    copy.setPixels(pixels, 0, w, 0, 0, w, h)
    return copy
}

@Composable
private fun ExportResolutionModalDialog(
    durationMs: Long,
    canvasRatioLabel: String,
    selectedPreset: ExportResolutionPreset,
    onSelectPreset: (ExportResolutionPreset) -> Unit,
    onConfirmExport: () -> Unit,
    onSaveDraftOnly: () -> Unit,
    onDismiss: () -> Unit,
) {
    val durText = SrtFormatter.formatDurationReadable(durationMs)
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PurpleCardElevated,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.export_modal_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                )
                Text(
                    text = "$durText · ${canvasRatioLabel.lowercase()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Slate400,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.export_modal_resolution_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Slate200,
                )

                val presets = ExportResolutionPreset.entries
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (rowStart in 0 until presets.size step 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            presets.subList(rowStart, minOf(rowStart + 2, presets.size)).forEach { preset ->
                                val selected = preset == selectedPreset
                                Surface(
                                    color = if (selected) GoldTintDark else Obsidian950,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) Gold400 else PurpleBorder,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSelectPreset(preset) }
                                        .testTag("export_res_chip_${preset.name}"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) Gold300 else PureWhite,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Surface(
                    color = Obsidian950,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, PurpleBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = selectedPreset.detailMm,
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate200,
                        modifier = Modifier.padding(12.dp),
                    )
                }

                val hwGpuLabel = remember {
                    com.example.data.AvSyncClock.formatFriendlyGpuLabel(
                        com.example.data.AvSyncClock.detectHardwareVideoEncoderName()
                    )
                }
                Surface(
                    color = EmeraldTintDark.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.50f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_gpu_sync_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = EmeraldSuccessDark,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.gpu_sync_detail_mm, hwGpuLabel),
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSuccessDark,
                        )
                    }
                }

                Button(
                    onClick = onConfirmExport,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Gold400,
                        contentColor = Obsidian950,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("export_modal_start_btn"),
                ) {
                    Text(
                        text = stringResource(R.string.export_modal_start_btn),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }

                OutlinedButton(
                    onClick = onSaveDraftOnly,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, PurpleBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("export_modal_save_draft_btn"),
                ) {
                    Text(
                        text = stringResource(R.string.export_modal_save_draft_btn),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = PureWhite,
                    )
                }
            }
        },
        confirmButton = {},
    )
}

private fun decodeDownsampledFreezeBitmap(
    context: android.content.Context,
    uri: android.net.Uri,
    maxDimensionPx: Int = 1080,
): Bitmap? = runCatching {
    val filePath = uri.path?.takeIf { uri.scheme == "file" && it.isNotBlank() }
    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    if (filePath != null) {
        android.graphics.BitmapFactory.decodeFile(filePath, bounds)
    } else {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            android.graphics.BitmapFactory.decodeStream(stream, null, bounds)
        }
    }
    var sampleSize = 1
    val rawMax = maxOf(bounds.outWidth, bounds.outHeight)
    if (rawMax > maxDimensionPx && maxDimensionPx > 0) {
        while (rawMax / (sampleSize * 2) >= maxDimensionPx) {
            sampleSize *= 2
        }
        if (rawMax / sampleSize > maxDimensionPx) {
            sampleSize *= 2
        }
    }
    val decodeOpts = android.graphics.BitmapFactory.Options().apply {
        inSampleSize = sampleSize.coerceAtLeast(1)
        inPreferredConfig = Bitmap.Config.RGB_565
    }
    if (filePath != null) {
        android.graphics.BitmapFactory.decodeFile(filePath, decodeOpts)
    } else {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            android.graphics.BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }
}.getOrNull()



