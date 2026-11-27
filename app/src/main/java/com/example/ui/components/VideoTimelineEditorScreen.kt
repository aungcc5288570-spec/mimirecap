package com.example.ui.components

import android.media.MediaPlayer
import android.media.PlaybackParams
import android.view.Surface as AndroidSurface
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BrandingWatermark
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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
import androidx.compose.ui.platform.LocalContext
import com.example.R
import com.example.data.AndroidAudioCodecHelper
import com.example.data.CopyrightShieldEngine
import com.example.data.HardsubMaskPreset
import com.example.data.SrtFormatter
import com.example.data.TimelineEditorEngine
import com.example.model.AutoDisclaimerConfig
import com.example.model.BgmMixerConfig
import com.example.model.BurmeseSubtitleFont
import com.example.model.CanvasAspectRatio
import com.example.model.CopyrightShieldConfig
import com.example.model.CopyrightShieldPreset
import com.example.model.DeviceSaveState
import com.example.model.HardsubMaskConfig
import com.example.model.ShieldColorTone
import com.example.model.SrtCue
import com.example.model.SubtitleStyleConfig
import com.example.model.TimelineClip
import com.example.model.TimelineEditorState
import com.example.model.TimelineToolPanel
import com.example.model.WatermarkConfig
import com.example.model.WatermarkPosition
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
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun VideoTimelineEditorScreen(
    state: TimelineEditorState,
    onClose: () -> Unit,
    onSelectToolPanel: (TimelineToolPanel) -> Unit,
    onSelectClip: (String) -> Unit,
    onPlayheadChange: (Long) -> Unit,
    onTogglePlay: (Boolean) -> Unit,
    onSplitAtPlayhead: () -> Unit,
    onDeleteSelectedClip: () -> Unit,
    onSelectedClipSpeedChange: (Float) -> Unit,
    onUpdateSubtitleStyle: ((SubtitleStyleConfig) -> SubtitleStyleConfig) -> Unit,
    onSelectCanvasRatio: (CanvasAspectRatio) -> Unit,
    onSelectCanvasBgColor: (Long) -> Unit,
    onApplyCropPreset: (String, Float?) -> Unit,
    onAdjustCropBounds: (Float, Float, Float) -> Unit,
    onResetCrop: () -> Unit,
    onExportVideo: () -> Unit,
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
    onUpdateBgm: ((BgmMixerConfig) -> BgmMixerConfig) -> Unit = {},
    onPickBgmFile: () -> Unit = {},
    onClearBgmFile: () -> Unit = {},
    onResetBgm: () -> Unit = {},
    onUpdateCopyrightShield: ((CopyrightShieldConfig) -> CopyrightShieldConfig) -> Unit = {},
    onApplyCopyrightShieldPreset: (CopyrightShieldPreset) -> Unit = {},
    onSliceTimelineWithShield: () -> Unit = {},
    onResetCopyrightShield: () -> Unit = {},
    onOpenThumbnailMaker: (Long) -> Unit = {},
    smartFairUseScore: Int? = null,
    onAutoFixSmartFairUse: (() -> Unit)? = null,
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val totalMs = state.totalDurationMs.coerceAtLeast(1_000L)
    val selectedClip = state.clips.firstOrNull { it.id == state.selectedClipId } ?: state.clips.firstOrNull()
    val ranges = remember(state.clips) { TimelineEditorEngine.computeClipRanges(state.clips) }
    val activeCue = remember(state.subtitleCues, state.playheadMs) {
        state.subtitleCues.firstOrNull { state.playheadMs in it.startMs..it.endMs }
    }

    var videoPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlayerPrepared by remember { mutableStateOf(false) }
    var bgmPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isBgmPrepared by remember { mutableStateOf(false) }

    val latestBgmConfig by rememberUpdatedState(state.bgmConfig)
    val latestActiveCue by rememberUpdatedState(activeCue)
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
        runCatching {
            bgmPlayer?.stop()
            bgmPlayer?.release()
        }
        bgmPlayer = null
        isBgmPrepared = false

        if (!state.isOpen || !state.bgmConfig.enabled) return@LaunchedEffect

        val file = AndroidAudioCodecHelper.resolvePlayableBgmFile(context, state.bgmConfig)
            ?: return@LaunchedEffect
        val mp = MediaPlayer()
        runCatching {
            mp.setDataSource(context, android.net.Uri.fromFile(file))
            mp.isLooping = state.bgmConfig.loopToFitVideo
            val initVol = state.bgmConfig.bgmVolume.coerceIn(0f, 1f)
            mp.setVolume(initVol, initVol)
            mp.prepare()
            bgmPlayer = mp
            isBgmPrepared = true
            if (latestIsPlaying) {
                mp.start()
            }
        }.onFailure {
            runCatching { mp.release() }
        }
    }

    DisposableEffect(state.isOpen) {
        onDispose {
            runCatching {
                videoPlayer?.stop()
                videoPlayer?.release()
            }
            runCatching {
                bgmPlayer?.stop()
                bgmPlayer?.release()
            }
            videoPlayer = null
            bgmPlayer = null
        }
    }

    // Drive timeline playback across split & speed-scaled clips + live BGM auto-ducking
    LaunchedEffect(state.isPlaying, state.clips, totalMs, isPlayerPrepared, isBgmPrepared) {
        if (state.isPlaying) {
            var cursor = state.playheadMs
            var lastAppliedSpeed = Float.NaN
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
                    if (isPlayerPrepared && activeClip?.sourceUri != null) {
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
                            if (lastAppliedSpeed.isNaN() || abs(targetSpeed - lastAppliedSpeed) > 0.01f) {
                                vp.playbackParams = PlaybackParams().setSpeed(targetSpeed)
                                lastAppliedSpeed = targetSpeed
                            }
                        }
                    }
                }
                if (isBgmPrepared && bgmPlayer != null) {
                    val bgmCfg = latestBgmConfig
                    val baseVol = bgmCfg.bgmVolume.coerceIn(0f, 1f)
                    val targetVol = if (bgmCfg.autoDuckEnabled && latestActiveCue != null) {
                        (baseVol * bgmCfg.duckedBgmScale.coerceIn(0.05f, 0.9f))
                    } else {
                        baseVol
                    }
                    runCatching { bgmPlayer?.setVolume(targetVol, targetVol) }
                }
                delay(50L)
                cursor += 50L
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
            // Top Studio Header
            TimelineTopBar(
                state = state,
                onClose = onClose,
                onExportVideo = onExportVideo,
                onSaveExportedVideo = onSaveExportedVideo,
            )

            // Export status banner
            if (state.isExporting) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Rendering MP4 ${(state.exportProgress * 100).roundToInt()}%…",
                        style = MaterialTheme.typography.labelSmall,
                        color = Gold300,
                    )
                    LinearProgressIndicator(
                        progress = { state.exportProgress.coerceIn(0f, 1f) },
                        color = Gold400,
                        trackColor = Obsidian950,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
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
                activeCue = activeCue,
                selectedClip = selectedClip,
                onDragHardsubMask = onDragHardsubMask,
                onBindVideoPlayer = { mp, prepared ->
                    videoPlayer = mp
                    isPlayerPrepared = prepared
                },
            )

            // Transport & Quick Actions Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = { onTogglePlay(!state.isPlaying) },
                        modifier = Modifier
                            .size(44.dp)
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
                    Column {
                        Text(
                            text = "${SrtFormatter.formatDurationMmSs(state.playheadMs)} / ${SrtFormatter.formatDurationMmSs(totalMs)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            modifier = Modifier.testTag("timeline_timecode_label"),
                        )
                        Text(
                            text = "${state.clips.size} clip(s) • ${state.canvasRatio.label} • ${state.subtitleStyle.font.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { onOpenThumbnailMaker(state.playheadMs) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                        modifier = Modifier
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
                        onClick = onDeleteSelectedClip,
                        enabled = state.clips.size > 1,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(
                            1.dp,
                            if (state.clips.size > 1) PurpleAccent300.copy(alpha = 0.7f) else PurpleBorder
                        ),
                        modifier = Modifier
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
                        TimelineToolPanel.CLIPS -> ClipToolsPanel(
                            selectedClip = selectedClip,
                            clipCount = state.clips.size,
                            onSplit = onSplitAtPlayhead,
                            onDelete = onDeleteSelectedClip,
                            onSpeedChange = onSelectedClipSpeedChange,
                        )
                        TimelineToolPanel.SUBTITLE_STYLE -> SubtitleStylePanel(
                            style = state.subtitleStyle,
                            disclaimerConfig = state.disclaimerConfig,
                            onUpdateStyle = onUpdateSubtitleStyle,
                            onToggleDisclaimer = onToggleDisclaimer,
                            onUpdateDisclaimerText = onUpdateDisclaimerText,
                            onResetDisclaimer = onResetDisclaimer,
                        )
                        TimelineToolPanel.CANVAS -> CanvasAspectPanel(
                            selectedRatio = state.canvasRatio,
                            selectedBgArgb = state.cropSpec.canvasBackgroundArgb,
                            onSelectRatio = onSelectCanvasRatio,
                            onSelectBgColor = onSelectCanvasBgColor,
                        )
                        TimelineToolPanel.CROP -> CropToolsPanel(
                            cropSpec = state.cropSpec,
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
                            onUpdateMask = onUpdateHardsubMask,
                            onApplyPreset = onApplyHardsubMaskPreset,
                            onResetMask = onResetHardsubMask,
                        )
                        TimelineToolPanel.BGM -> BgmMixerControlPanel(
                            config = state.bgmConfig,
                            onUpdateBgm = onUpdateBgm,
                            onPickCustomBgmFile = onPickBgmFile,
                            onClearCustomBgmFile = onClearBgmFile,
                            onResetBgm = onResetBgm,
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
}

@Composable
private fun TimelineTopBar(
    state: TimelineEditorState,
    onClose: () -> Unit,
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

        val hasExport = !state.exportedFilePath.isNullOrBlank()
        Button(
            onClick = if (hasExport) onSaveExportedVideo else onExportVideo,
            enabled = !state.isExporting,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (hasExport) EmeraldSuccessDark else Gold400,
                contentColor = Obsidian950,
            ),
            modifier = Modifier
                .height(42.dp)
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

@Composable
private fun TimelinePreviewViewport(
    state: TimelineEditorState,
    activeCue: SrtCue?,
    selectedClip: TimelineClip?,
    onDragHardsubMask: (Float, Float) -> Unit,
    onBindVideoPlayer: (MediaPlayer?, Boolean) -> Unit,
) {
    val firstUri = state.clips.firstOrNull { it.sourceUri != null }?.sourceUri
    val fontFamily = remember(state.subtitleStyle.font) {
        FontFamily(Font(state.subtitleStyle.font.fontResId))
    }
    val crop = state.cropSpec

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 195.dp, max = 250.dp)
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Obsidian950)
            .border(1.dp, PurpleBorder, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center,
    ) {
        // Canvas Container matching selected CanvasAspectRatio + Canvas Background Color
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .aspectRatio(state.canvasRatio.ratio, matchHeightConstraintsFirst = true)
                .background(Color(crop.canvasBackgroundArgb))
                .clipToBounds()
                .testTag("timeline_canvas_preview"),
            contentAlignment = Alignment.Center,
        ) {
            // Video or Storyboard Surface with Crop + Zoom + Anti-Copyright Shield transform
            val cropCenterX = (crop.left + crop.right) / 2f
            val cropCenterY = (crop.top + crop.bottom) / 2f
            val cropScale = (1f / crop.widthFraction.coerceAtLeast(0.35f)) * crop.zoomScale
            val shield = state.copyrightShield
            val shieldZoom = if (shield.enabled) CopyrightShieldEngine.computeEffectiveScale(shield) else 1f
            val finalScaleX = cropScale * shieldZoom * (if (shield.enabled && shield.mirrorHorizontal) -1f else 1f)
            val finalScaleY = cropScale * shieldZoom
            val shieldTiltDeg = if (shield.enabled) shield.subtleRotationDeg else 0f

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = finalScaleX
                        scaleY = finalScaleY
                        rotationZ = shieldTiltDeg
                        translationX = (0.5f - cropCenterX) * size.width * cropScale * 0.45f
                        translationY = (0.5f - cropCenterY) * size.height * cropScale * 0.45f
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (firstUri != null) {
                    var attachedPlayer by remember(firstUri) { mutableStateOf<MediaPlayer?>(null) }
                    var attachedSurface by remember(firstUri) { mutableStateOf<AndroidSurface?>(null) }

                    DisposableEffect(firstUri) {
                        onDispose {
                            runCatching {
                                if (attachedPlayer?.isPlaying == true) attachedPlayer?.stop()
                                attachedPlayer?.release()
                            }
                            runCatching { attachedSurface?.release() }
                            attachedPlayer = null
                            attachedSurface = null
                            onBindVideoPlayer(null, false)
                        }
                    }

                    key(firstUri) {
                        AndroidView(
                            factory = { ctx ->
                                TextureView(ctx).apply {
                                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                        override fun onSurfaceTextureAvailable(
                                            surfaceTexture: android.graphics.SurfaceTexture,
                                            width: Int,
                                            height: Int,
                                        ) {
                                            val surface = AndroidSurface(surfaceTexture)
                                            attachedSurface = surface
                                            val mp = MediaPlayer()
                                            val configured = runCatching {
                                                mp.setDataSource(ctx, firstUri)
                                                mp.setSurface(surface)
                                                mp.setOnPreparedListener { preparedMp ->
                                                    onBindVideoPlayer(preparedMp, true)
                                                }
                                                mp.setOnErrorListener { _, _, _ ->
                                                    onBindVideoPlayer(null, false)
                                                    true
                                                }
                                                mp.prepareAsync()
                                            }.isSuccess
                                            if (configured) {
                                                attachedPlayer = mp
                                                onBindVideoPlayer(mp, false)
                                            } else {
                                                runCatching { mp.release() }
                                                runCatching { surface.release() }
                                                attachedSurface = null
                                                onBindVideoPlayer(null, false)
                                            }
                                        }

                                        override fun onSurfaceTextureSizeChanged(
                                            surfaceTexture: android.graphics.SurfaceTexture,
                                            width: Int,
                                            height: Int,
                                        ) = Unit

                                        override fun onSurfaceTextureDestroyed(
                                            surfaceTexture: android.graphics.SurfaceTexture,
                                        ): Boolean {
                                            runCatching {
                                                if (attachedPlayer?.isPlaying == true) attachedPlayer?.stop()
                                                attachedPlayer?.release()
                                            }
                                            runCatching { attachedSurface?.release() }
                                            attachedPlayer = null
                                            attachedSurface = null
                                            onBindVideoPlayer(null, false)
                                            return true
                                        }

                                        override fun onSurfaceTextureUpdated(
                                            surfaceTexture: android.graphics.SurfaceTexture,
                                        ) = Unit
                                    }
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
                            text = "${String.format(Locale.US, "%.2fx", selectedClip?.speed ?: 1f)} • ${state.canvasRatio.label} • Crop: ${crop.presetLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                        )
                    }
                }
            }

            // Live Shield Color LUT Tint & Cinema Vignette (applied above video, below subtitles/watermark)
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

            // Live Reels / TikTok Animated Burmese Subtitle Overlay
            val displayCue = activeCue ?: state.subtitleCues.firstOrNull()
            val fallbackSubtitle = "မြန်မာစာတန်း နမူနာ (Burmese Subtitle Preview)"
            val yBias = (state.subtitleStyle.verticalPositionFraction * 2f - 1f).coerceIn(-0.82f, 0.88f)
            LiveAnimatedCaptionPreview(
                cue = displayCue,
                fallbackText = fallbackSubtitle,
                playheadMs = state.playheadMs,
                style = state.subtitleStyle,
                fontFamily = fontFamily,
                modifier = Modifier.align(BiasAlignment(0f, yBias)),
            )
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
            // Clip Track Row + Vertical Playhead Needle
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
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
                                color = if (isSelected) Gold400 else PurpleBorder,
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
                                    color = if (isSelected) Gold300 else PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${SrtFormatter.formatDurationMmSs(range.clip.effectiveDurationMs)} • ${String.format(Locale.US, "%.2gx", range.clip.speed)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (isSelected) Gold400 else Slate400,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Vertical Golden Playhead Line
                val playheadFraction = (state.playheadMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .offset { IntOffset((playheadFraction * (trackWidthPx - 4f)).roundToInt(), 0) }
                        .width(3.dp)
                        .fillMaxHeight()
                        .background(Gold400, CircleShape),
                )
            }

            // Subtitle Cue Strip (compact horizontal markers)
            if (state.subtitleCues.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    state.subtitleCues.forEach { cue ->
                        val active = state.playheadMs in cue.startMs..cue.endMs
                        Surface(
                            color = if (active) PurpleTintDark else Obsidian950,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(
                                1.dp,
                                if (active) Gold400 else PurpleBorder.copy(alpha = 0.7f),
                            ),
                            modifier = Modifier.clickable { onPlayheadChange(cue.startMs) },
                        ) {
                            Text(
                                text = "T${cue.index}: ${cue.text}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) Gold300 else Slate400,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .width(128.dp)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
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
            label = stringResource(R.string.timeline_tab_bgm),
            icon = Icons.Rounded.LibraryMusic,
            selected = activePanel == TimelineToolPanel.BGM,
            onClick = { onSelectPanel(TimelineToolPanel.BGM) },
            modifier = chipWidthModifier.testTag("timeline_tab_bgm"),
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
    disclaimerConfig: AutoDisclaimerConfig,
    onUpdateStyle: ((SubtitleStyleConfig) -> SubtitleStyleConfig) -> Unit,
    onToggleDisclaimer: (Boolean) -> Unit,
    onUpdateDisclaimerText: (String) -> Unit,
    onResetDisclaimer: () -> Unit,
) {
    CaptionAnimationControls(
        style = style,
        onUpdateStyle = onUpdateStyle,
    )

    HorizontalDivider(color = PurpleBorder)

    // 1. Burmese Font Picker
    Text(
        text = "Burmese Font Family",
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

    // 2. Font Size Slider (12sp..28sp)
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Font Size",
                style = MaterialTheme.typography.labelMedium,
                color = Slate200,
            )
            Text(
                text = "${style.fontSizeSp.roundToInt()} sp",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Gold300,
                modifier = Modifier.testTag("timeline_font_size_value"),
            )
        }
        Slider(
            value = style.fontSizeSp.coerceIn(12f, 28f),
            onValueChange = { size -> onUpdateStyle { it.copy(fontSizeSp = size) } },
            valueRange = 12f..28f,
            colors = SliderDefaults.colors(
                thumbColor = Gold400,
                activeTrackColor = Gold400,
                inactiveTrackColor = Obsidian800,
            ),
            modifier = Modifier.testTag("timeline_font_size_slider"),
        )
    }

    // 3. Text Color Swatches
    Text(
        text = "Text Color",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = Slate200,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val textSwatches = listOf(
            "white" to 0xFFFFFFFFL,
            "gold" to 0xFFF5C451L,
            "yellow" to 0xFFFFEB3BL,
            "cyan" to 0xFF67E8F9L,
            "rose" to 0xFFFDA4AFL,
            "mint" to 0xFF6EE7B7L,
        )
        textSwatches.forEach { (key, argb) ->
            ColorSwatchDot(
                color = Color(argb),
                selected = style.textColorArgb == argb,
                contentDesc = "Text color $key",
                onClick = { onUpdateStyle { it.copy(textColorArgb = argb) } },
                modifier = Modifier.testTag("timeline_text_color_$key"),
            )
        }
    }

    // 4. Background Color Swatches
    Text(
        text = "Subtitle Background Color",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = Slate200,
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        val bgSwatches = listOf(
            "none" to 0x00000000L,
            "obsidian" to 0xCC090711L,
            "black" to 0xE6000000L,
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

    // 5. Subtitle Vertical Position & Corner Radius
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(
            "Top" to 0.16f,
            "Mid" to 0.50f,
            "Bottom" to 0.85f,
        ).forEach { (label, frac) ->
            val selected = kotlin.math.abs(style.verticalPositionFraction - frac) < 0.08f
            Surface(
                color = if (selected) GoldTintDark else Obsidian950,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onUpdateStyle { it.copy(verticalPositionFraction = frac) } },
            ) {
                Text(
                    text = "Pos: $label",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) Gold300 else Slate200,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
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
    selectedBgArgb: Long,
    onSelectRatio: (CanvasAspectRatio) -> Unit,
    onSelectBgColor: (Long) -> Unit,
) {
    Text(
        text = "Canvas Aspect Ratio",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = Slate200,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CanvasAspectRatio.entries.forEach { ratio ->
            val selected = selectedRatio == ratio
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
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = ratio.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Gold300 else PureWhite,
                    )
                    Text(
                        text = ratio.description.substringBefore(" /"),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (selected) Gold400 else Slate400,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }

    Text(
        text = "Canvas Background",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = Slate200,
    )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CropToolsPanel(
    cropSpec: com.example.model.CropSpec,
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
