package com.example.ui.components

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.view.TextureView
import android.view.Surface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoSettings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.AndroidAudioCodecHelper
import com.example.data.BgmMixerEngine
import com.example.data.SrtFormatter
import com.example.data.UrlVideoDownloader
import com.example.model.AudioVideoSyncConfig
import com.example.model.BgmMixerConfig
import com.example.model.ClimaxIntroPlan
import com.example.model.DeviceSaveState
import com.example.model.MuxExportState
import com.example.model.PacingMismatchStrategy
import com.example.model.RecapResult
import com.example.model.SegmentSyncStatus
import com.example.model.SelectedVideoInfo
import com.example.model.SrtCue
import com.example.model.SyncTimelineReport
import com.example.ui.theme.EmeraldSuccessDark
import com.example.ui.theme.EmeraldTintDark
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400
import com.example.ui.theme.Gold500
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
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AudioVideoSyncPanel(
    result: RecapResult,
    selectedVideo: SelectedVideoInfo?,
    syncConfig: AudioVideoSyncConfig,
    syncReport: SyncTimelineReport?,
    muxExportState: MuxExportState,
    syncedVoiceWavPath: String?,
    playheadMs: Long,
    isTimelinePlaying: Boolean,
    activeSyncedCue: SrtCue?,
    onSelectPacingStrategy: (PacingMismatchStrategy) -> Unit,
    onToggleDucking: (Boolean) -> Unit,
    onDuckedGainChange: (Float) -> Unit,
    onVoiceGainChange: (Float) -> Unit,
    onOffsetChangeMs: (Long) -> Unit,
    onToggleSubtitleTrack: (Boolean) -> Unit,
    onPlayheadChange: (Long) -> Unit,
    onToggleTimelinePlay: (Boolean) -> Unit,
    onTimelineTickCueCheck: (Long) -> Unit,
    onPrepareSyncedVoice: () -> Unit,
    onMuxSyncedMp4: () -> Unit,
    onSaveMuxedMp4: () -> Unit,
    onSaveSyncedSrt: () -> Unit,
    muxSaveState: DeviceSaveState = DeviceSaveState.Idle,
    onSaveMuxedToGallery: () -> Unit = {},
    onOpenTimelineEditor: () -> Unit = {},
    onUpdateBgm: ((BgmMixerConfig) -> BgmMixerConfig) -> Unit = {},
    onPickBgmFile: () -> Unit = {},
    onClearBgmFile: () -> Unit = {},
    onResetBgm: () -> Unit = {},
    onUseCreatorSampleBgm: (() -> Unit)? = null,
    onToggleBackgroundBoost: (Boolean) -> Unit = {},
    onBackgroundBoostGainChange: (Float) -> Unit = {},
    onEnvelopeFadeMsChange: (Long) -> Unit = {},
    onOriginalPitchShiftChange: (Float) -> Unit = {},
    onToggleOriginalAntiFingerprintEq: (Boolean) -> Unit = {},
    onCancelMuxExport: () -> Unit = {},
    activeClimaxIntroPlan: ClimaxIntroPlan? = null,
    onToggleAutoClimaxIntro: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showAlignmentInspector by rememberSaveable { mutableStateOf(false) }
    var showBgmMixerPanel by rememberSaveable { mutableStateOf(syncConfig.bgmConfig.enabled) }
    val startMuxWithPermission = rememberBackgroundExportStarter(onLaunchExport = onMuxSyncedMp4)
    val totalTimelineMs = (syncReport?.totalTimelineMs ?: result.durationMs).coerceAtLeast(1_000L)
    val isBusy = muxExportState is MuxExportState.Preparing || muxExportState is MuxExportState.Muxing

    Surface(
        color = Obsidian900,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, PurpleAccent400.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("audio_video_sync_panel"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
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
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(PurpleTintDark),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.sync_section_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            text = stringResource(R.string.sync_section_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                        )
                    }
                }
            }

            // Timeline Preview (Video + Live SRT Overlay + Voice-Over Lockstep)
            SyncedTimelinePreviewCard(
                selectedVideo = selectedVideo,
                syncedVoiceWavPath = syncedVoiceWavPath,
                syncedCues = syncReport?.syncedCues ?: result.srtCues,
                totalTimelineMs = totalTimelineMs,
                playheadMs = playheadMs,
                isTimelinePlaying = isTimelinePlaying,
                activeCue = activeSyncedCue,
                syncConfig = syncConfig,
                onPlayheadChange = onPlayheadChange,
                onTogglePlay = onToggleTimelinePlay,
                onTickCueCheck = onTimelineTickCueCheck,
            )

            // Pacing Mismatch Resolution Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.sync_pacing_label),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Slate200,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PacingChip(
                        label = stringResource(R.string.sync_pacing_fit),
                        selected = syncConfig.pacingStrategy == PacingMismatchStrategy.FIT_TO_TIMELINE,
                        onClick = { onSelectPacingStrategy(PacingMismatchStrategy.FIT_TO_TIMELINE) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pacing_chip_fit"),
                    )
                    PacingChip(
                        label = stringResource(R.string.sync_pacing_expand),
                        selected = syncConfig.pacingStrategy == PacingMismatchStrategy.EXPAND_SUBTITLES,
                        onClick = { onSelectPacingStrategy(PacingMismatchStrategy.EXPAND_SUBTITLES) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pacing_chip_expand"),
                    )
                    PacingChip(
                        label = stringResource(R.string.sync_pacing_trim),
                        selected = syncConfig.pacingStrategy == PacingMismatchStrategy.TRIM_PAUSE,
                        onClick = { onSelectPacingStrategy(PacingMismatchStrategy.TRIM_PAUSE) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pacing_chip_trim"),
                    )
                }
            }

            // Audio Ducking & Timeline Offset Controls
            Surface(
                color = PurpleCardSurface,
                shape = MaterialTheme.shapes.small,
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.sync_ducking_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                            )
                            Text(
                                text = stringResource(R.string.sync_ducking_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate400,
                            )
                        }
                        Switch(
                            checked = syncConfig.duckOriginalAudio,
                            onCheckedChange = onToggleDucking,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Obsidian950,
                                checkedTrackColor = Gold400,
                                uncheckedTrackColor = Obsidian800,
                            ),
                            modifier = Modifier.testTag("sync_ducking_switch"),
                        )
                    }

                    if (syncConfig.duckOriginalAudio) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(R.string.sync_duck_level_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Slate400,
                                )
                                Text(
                                    text = "${(syncConfig.duckedOriginalGain * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Gold300,
                                )
                            }
                            Slider(
                                value = syncConfig.duckedOriginalGain,
                                onValueChange = onDuckedGainChange,
                                valueRange = 0f..0.60f,
                                colors = SliderDefaults.colors(
                                    thumbColor = Gold400,
                                    activeTrackColor = Gold400,
                                    inactiveTrackColor = Obsidian700Compat,
                                ),
                                modifier = Modifier.testTag("sync_duck_slider"),
                            )
                        }
                    }

                    OriginalBackgroundBoostSection(
                        duckOriginalAudio = syncConfig.duckOriginalAudio,
                        duckedOriginalGain = syncConfig.duckedOriginalGain,
                        backgroundBoostEnabled = syncConfig.backgroundBoostEnabled,
                        backgroundBoostGain = syncConfig.backgroundBoostGain,
                        fadeTransitionMs = syncConfig.envelopeFadeMs,
                        onToggleBackgroundBoost = onToggleBackgroundBoost,
                        onBackgroundBoostGainChange = onBackgroundBoostGainChange,
                        onFadeTransitionMsChange = onEnvelopeFadeMsChange,
                        testTagPrefix = "sync",
                    )

                    CopyrightSafeAudioPitchSection(
                        pitchShift = syncConfig.originalPitchShift,
                        antiFingerprintEq = syncConfig.antiFingerprintEqEnabled,
                        onPitchChange = onOriginalPitchShiftChange,
                        onToggleAntiEq = onToggleOriginalAntiFingerprintEq,
                        titleText = stringResource(R.string.audio_pitch_shield_title),
                        subtitleText = stringResource(R.string.audio_pitch_shield_subtitle),
                        testTagPrefix = "sync_orig_shield",
                    )

                    // Voice-over Gain Slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.sync_voice_gain_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400,
                            )
                            Text(
                                text = "${(syncConfig.voiceOverGain * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PurpleAccent300,
                            )
                        }
                        Slider(
                            value = syncConfig.voiceOverGain,
                            onValueChange = onVoiceGainChange,
                            valueRange = 0.4f..1.4f,
                            colors = SliderDefaults.colors(
                                thumbColor = PurpleAccent300,
                                activeTrackColor = PurpleAccent400,
                                inactiveTrackColor = Obsidian700Compat,
                            ),
                        )
                    }

                    // Timeline Sync Offset (+/- 100ms)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.sync_offset_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = Slate200,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            IconButton(
                                onClick = { onOffsetChangeMs(syncConfig.timelineOffsetMs - 100L) },
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(PurpleCardElevated)
                                    .testTag("sync_offset_minus"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "Delay -100ms",
                                    tint = Gold300,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Text(
                                text = formatOffsetMs(syncConfig.timelineOffsetMs),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Gold300,
                                modifier = Modifier.testTag("sync_offset_value"),
                            )
                            IconButton(
                                onClick = { onOffsetChangeMs(syncConfig.timelineOffsetMs + 100L) },
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(PurpleCardElevated)
                                    .testTag("sync_offset_plus"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Advance +100ms",
                                    tint = Gold300,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    // Subtitle Track Embed toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.sync_include_subs_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = Slate200,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = syncConfig.includeSubtitleTrack,
                            onCheckedChange = onToggleSubtitleTrack,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Obsidian950,
                                checkedTrackColor = PurpleAccent300,
                            ),
                        )
                    }
                }
            }

            // Expandable Background Music (BGM) Mixer & Auto Ducking Card
            Surface(
                color = PurpleCardSurface,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (syncConfig.bgmConfig.enabled) Gold400.copy(alpha = 0.65f) else PurpleBorder,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .minimumInteractiveComponentSize()
                            .clickable { showBgmMixerPanel = !showBgmMixerPanel }
                            .testTag("sync_toggle_bgm_panel_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = if (syncConfig.bgmConfig.enabled) Gold400 else PurpleAccent300,
                                modifier = Modifier.size(18.dp),
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.bgm_section_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite,
                                )
                                Text(
                                    text = if (syncConfig.bgmConfig.enabled) {
                                        val label = syncConfig.bgmConfig.customAudioDisplayName
                                            ?: syncConfig.bgmConfig.moodPreset.displayName
                                        "Active: $label • ${(syncConfig.bgmConfig.bgmVolume * 100).roundToInt()}%"
                                    } else {
                                        stringResource(R.string.bgm_section_subtitle)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (syncConfig.bgmConfig.enabled) Gold300 else Slate400,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Icon(
                            imageVector = if (showBgmMixerPanel) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = Gold400,
                        )
                    }

                    AnimatedVisibility(visible = showBgmMixerPanel) {
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            BgmMixerControlPanel(
                                config = syncConfig.bgmConfig,
                                onUpdateBgm = onUpdateBgm,
                                onPickCustomBgmFile = onPickBgmFile,
                                onClearCustomBgmFile = onClearBgmFile,
                                onResetBgm = onResetBgm,
                                onUseCreatorSampleBgm = onUseCreatorSampleBgm,
                            )
                        }
                    }
                }
            }

            // Progress or Mux Result Status Banner
            when (muxExportState) {
                is MuxExportState.Preparing -> {
                    Surface(
                        color = PurpleTintDark,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = muxExportState.stepLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = Gold300,
                            )
                            LinearProgressIndicator(
                                progress = { muxExportState.progress.coerceIn(0f, 1f) },
                                color = Gold400,
                                trackColor = Obsidian950,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                is MuxExportState.Muxing -> {
                    BackgroundExportProgressBanner(
                        title = "Mini Recap • Synced MP4",
                        detail = muxExportState.stepLabel,
                        progress = muxExportState.progress,
                        onCancelExport = onCancelMuxExport,
                    )
                }
                is MuxExportState.Ready -> {
                    Surface(
                        color = EmeraldTintDark,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mux_ready_banner"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.msg_mux_ready),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccessDark,
                            )
                            Text(
                                text = if (muxExportState.hasSubtitleTrackInMp4) {
                                    "Video + Duck-Mixed Audio (${syncConfig.voiceProfile.shortBurmeseName}) + SubRip Track"
                                } else {
                                    "Video + Duck-Mixed Audio (${syncConfig.voiceProfile.shortBurmeseName}) • Save Synced .srt alongside MP4"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate200,
                            )
                        }
                    }
                }
                is MuxExportState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = muxExportState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
                MuxExportState.Idle -> Unit
            }

            DeviceSaveProgressBanner(saveState = muxSaveState)

            // Primary Sync & Mux Action Buttons
            val isSavingToDevice = muxSaveState is DeviceSaveState.Saving
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onPrepareSyncedVoice,
                    enabled = !isBusy && !isSavingToDevice,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, PurpleAccent300),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("prepare_synced_voice_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = PurpleAccent300,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.sync_prepare_voice_btn),
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (selectedVideo != null) {
                    if (muxExportState is MuxExportState.Ready) {
                        Button(
                            onClick = onSaveMuxedToGallery,
                            enabled = !isBusy && !isSavingToDevice,
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldSuccessDark,
                                contentColor = Obsidian950,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("save_muxed_gallery_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.save_to_gallery_btn),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        Button(
                            onClick = startMuxWithPermission,
                            enabled = !isBusy,
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Gold400,
                                contentColor = Obsidian950,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("mux_or_save_mp4_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MovieCreation,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.sync_mux_video_btn),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (muxExportState is MuxExportState.Ready && selectedVideo != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onSaveMuxedMp4,
                        enabled = !isBusy && !isSavingToDevice,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, EmeraldSuccessDark.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("mux_or_save_mp4_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SaveAlt,
                            contentDescription = null,
                            tint = EmeraldSuccessDark,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.save_to_files_btn),
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldSuccessDark,
                        )
                    }
                    OutlinedButton(
                        onClick = startMuxWithPermission,
                        enabled = !isBusy && !isSavingToDevice,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, Gold400.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                    ) {
                        Text(
                            text = "Re-Mux",
                            style = MaterialTheme.typography.labelMedium,
                            color = Gold300,
                        )
                    }
                    OutlinedButton(
                        onClick = onSaveSyncedSrt,
                        enabled = !isBusy,
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, PurpleAccent300.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("save_synced_srt_button"),
                    ) {
                        Text(
                            text = "Save .srt",
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite,
                        )
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onSaveSyncedSrt,
                    enabled = !isBusy,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(1.dp, Gold400.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("save_synced_srt_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Subtitles,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.sync_save_synced_srt_btn),
                        style = MaterialTheme.typography.labelMedium,
                        color = Gold300,
                    )
                }
            }

            if (selectedVideo != null) {
                Surface(
                    color = if (activeClimaxIntroPlan != null) GoldTintDark else PurpleCardSurface,
                    shape = MaterialTheme.shapes.small,
                    border = BorderStroke(
                        1.dp,
                        if (activeClimaxIntroPlan != null) Gold400 else PurpleBorder,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (activeClimaxIntroPlan != null) {
                            Text(
                                text = activeClimaxIntroPlan.teaserLabelMm,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Gold300,
                            )
                            Text(
                                text = "🔥 ${activeClimaxIntroPlan.hookTitle}",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        OutlinedButton(
                            onClick = onToggleAutoClimaxIntro,
                            enabled = !isBusy,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(
                                1.dp,
                                if (activeClimaxIntroPlan != null) Gold400 else PurpleAccent300,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("apply_climax_intro_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = Gold400,
                                modifier = Modifier.size(17.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    if (activeClimaxIntroPlan != null) {
                                        R.string.climax_intro_remove_btn
                                    } else {
                                        R.string.climax_intro_apply_btn
                                    }
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (activeClimaxIntroPlan != null) Gold300 else PureWhite,
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenTimelineEditor,
                enabled = !isBusy,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, Gold400.copy(alpha = 0.7f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("open_timeline_editor_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.VideoSettings,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.timeline_editor_open_btn),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Gold300,
                )
            }

            // Expandable Per-Segment Sync Alignment Table
            if (syncReport != null && syncReport.segments.isNotEmpty()) {
                TextButton(
                    onClick = { showAlignmentInspector = !showAlignmentInspector },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("toggle_sync_inspector_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.sync_inspector_toggle, syncReport.segments.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = PureWhite,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Icon(
                        imageVector = if (showAlignmentInspector) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = Gold400,
                    )
                }

                AnimatedVisibility(visible = showAlignmentInspector) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("sync_segment_inspector_list"),
                    ) {
                        syncReport.segments.forEach { seg ->
                            Surface(
                                color = PurpleCardSurface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, PurpleBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = "#${seg.cueIndex}  ${SrtFormatter.formatDurationMmSs(seg.syncedStartMs)} → ${SrtFormatter.formatDurationMmSs(seg.syncedEndMs)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Gold300,
                                        )
                                        Text(
                                            text = "Voice: ${formatSec(seg.measuredSpeechMs)} • Speed: ${String.format(Locale.US, "%.2fx", seg.appliedPlaybackRate)} • Pad: ${formatSec(seg.silencePadMs)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Slate400,
                                        )
                                    }
                                    Surface(
                                        color = statusBadgeBg(seg.status),
                                        shape = CircleShape,
                                    ) {
                                        Text(
                                            text = statusLabel(seg.status),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusBadgeFg(seg.status),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncedTimelinePreviewCard(
    selectedVideo: SelectedVideoInfo?,
    syncedVoiceWavPath: String?,
    syncedCues: List<SrtCue>,
    totalTimelineMs: Long,
    playheadMs: Long,
    isTimelinePlaying: Boolean,
    activeCue: SrtCue?,
    syncConfig: AudioVideoSyncConfig,
    onPlayheadChange: (Long) -> Unit,
    onTogglePlay: (Boolean) -> Unit,
    onTickCueCheck: (Long) -> Unit,
) {
    val context = LocalContext.current
    val playerScope = rememberCoroutineScope()
    val videoDisposed = remember(selectedVideo?.uri) { AtomicBoolean(false) }
    var videoPlayer by remember(selectedVideo?.uri) { mutableStateOf<MediaPlayer?>(null) }
    var isVideoPrepared by remember(selectedVideo?.uri) { mutableStateOf(false) }
    var videoSurface by remember(selectedVideo?.uri) { mutableStateOf<Surface?>(null) }
    var voicePlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isVoicePrepared by remember { mutableStateOf(false) }
    val voiceGen = remember { AtomicInteger(0) }
    var bgmPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isBgmPrepared by remember { mutableStateOf(false) }
    val bgmGen = remember { AtomicInteger(0) }

    val mergedSpeechWindows = remember(syncedCues) {
        BgmMixerEngine.mergeAndPadWindows(
            windows = syncedCues.map { it.startMs..it.endMs },
            padMs = 60L,
        )
    }

    val latestPlayheadMs by rememberUpdatedState(playheadMs)
    val latestIsPlaying by rememberUpdatedState(isTimelinePlaying)
    val latestActiveCue by rememberUpdatedState(activeCue)
    val latestSyncConfig by rememberUpdatedState(syncConfig)
    val latestMergedWindows by rememberUpdatedState(mergedSpeechWindows)

    fun releaseVideoPreviewPlayer() {
        videoDisposed.set(true)
        val oldVp = videoPlayer
        val oldSurface = videoSurface
        videoPlayer = null
        videoSurface = null
        isVideoPrepared = false
        runCatching {
            if (oldVp?.isPlaying == true) oldVp.stop()
        }
        runCatching { oldVp?.release() }
        runCatching { oldSurface?.release() }
    }

    // Manage live BGM preview player alongside voice-over & video
    LaunchedEffect(
        syncConfig.bgmConfig.enabled,
        syncConfig.bgmConfig.moodPreset,
        syncConfig.bgmConfig.customAudioPath,
    ) {
        val myGen = bgmGen.incrementAndGet()
        val oldBgm = bgmPlayer
        bgmPlayer = null
        isBgmPrepared = false
        runCatching {
            if (oldBgm?.isPlaying == true) oldBgm.stop()
        }
        runCatching { oldBgm?.release() }

        if (!syncConfig.bgmConfig.enabled) return@LaunchedEffect

        val file = AndroidAudioCodecHelper.resolvePlayableBgmFile(context, syncConfig.bgmConfig)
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
            mp.isLooping = syncConfig.bgmConfig.loopToFitVideo
            val initVol = syncConfig.bgmConfig.bgmVolume.coerceIn(0f, 1f)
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

    // Manage optional synthesized WAV lockstep player
    DisposableEffect(syncedVoiceWavPath) {
        val myGen = voiceGen.incrementAndGet()
        val oldVoice = voicePlayer
        voicePlayer = null
        isVoicePrepared = false
        runCatching {
            if (oldVoice?.isPlaying == true) oldVoice.stop()
        }
        runCatching { oldVoice?.release() }

        val wavFile = syncedVoiceWavPath?.takeIf { it.isNotBlank() }?.let { File(it) }
            ?.takeIf { it.exists() && it.length() > 44L }
        val player = if (wavFile != null) {
            val mp = MediaPlayer()
            val ok = runCatching {
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                mp.setDataSource(wavFile.absolutePath)
                mp.setOnPreparedListener { preparedMp ->
                    if (voiceGen.get() != myGen || voicePlayer !== preparedMp) {
                        runCatching { preparedMp.release() }
                        return@setOnPreparedListener
                    }
                    isVoicePrepared = true
                    val vg = latestSyncConfig.voiceOverGain.coerceIn(0f, 1f)
                    runCatching { preparedMp.setVolume(vg, vg) }
                    if (latestIsPlaying) {
                        val targetMs = latestPlayheadMs.toInt().coerceIn(0, preparedMp.duration.coerceAtLeast(0))
                        runCatching {
                            preparedMp.seekTo(targetMs)
                            preparedMp.start()
                        }
                    }
                }
                mp.setOnErrorListener { _, _, _ ->
                    if (voiceGen.get() == myGen) {
                        isVoicePrepared = false
                    }
                    true
                }
                mp.prepareAsync()
                true
            }.getOrDefault(false)
            if (ok) {
                mp
            } else {
                runCatching { mp.release() }
                null
            }
        } else {
            null
        }
        voicePlayer = player
        onDispose {
            voiceGen.incrementAndGet()
            isVoicePrepared = false
            val toRelease = voicePlayer ?: player
            if (voicePlayer === player) voicePlayer = null
            runCatching {
                if (toRelease?.isPlaying == true) toRelease.stop()
            }
            runCatching { toRelease?.release() }
        }
    }

    // Cleanup video/BGM MediaPlayer and Surface when video changes or screen leaves
    DisposableEffect(selectedVideo?.uri) {
        onDispose {
            bgmGen.incrementAndGet()
            releaseVideoPreviewPlayer()
            val bp = bgmPlayer
            bgmPlayer = null
            isBgmPrepared = false
            runCatching {
                if (bp?.isPlaying == true) bp.stop()
            }
            runCatching { bp?.release() }
        }
    }

    // Play/pause + real-time ducking (original audio + BGM) + playhead clock
    LaunchedEffect(
        isTimelinePlaying,
        selectedVideo?.uri,
        syncedVoiceWavPath,
        totalTimelineMs,
        isVideoPrepared,
        isVoicePrepared,
        isBgmPrepared,
    ) {
        if (isTimelinePlaying) {
            runCatching {
                if (isVideoPrepared) {
                    videoPlayer?.let { vp ->
                        if (!vp.isPlaying) {
                            vp.seekTo(latestPlayheadMs.toInt().coerceIn(0, vp.duration.coerceAtLeast(0)))
                            vp.start()
                        }
                    }
                }
                if (isVoicePrepared) {
                    voicePlayer?.let { ap ->
                        if (!ap.isPlaying) {
                            ap.seekTo(latestPlayheadMs.toInt().coerceIn(0, ap.duration.coerceAtLeast(0)))
                            ap.start()
                        }
                    }
                }
                if (isBgmPrepared) {
                    bgmPlayer?.let { bp ->
                        if (!bp.isPlaying) {
                            val dur = bp.duration.coerceAtLeast(1)
                            val targetPos = if (latestSyncConfig.bgmConfig.loopToFitVideo) {
                                (latestPlayheadMs % dur).toInt()
                            } else {
                                latestPlayheadMs.toInt().coerceIn(0, dur)
                            }
                            bp.seekTo(targetPos)
                            bp.start()
                        }
                    }
                }
            }
            var localCursorMs = latestPlayheadMs
            while (isTimelinePlaying) {
                val playerPosMs = when {
                    isVideoPrepared && videoPlayer != null -> {
                        runCatching {
                            videoPlayer?.let { vp ->
                                if (vp.isPlaying) vp.currentPosition.toLong() else null
                            }
                        }.getOrNull()
                    }
                    isVoicePrepared && voicePlayer != null -> {
                        runCatching {
                            voicePlayer?.let { ap ->
                                if (ap.isPlaying) ap.currentPosition.toLong() else null
                            }
                        }.getOrNull()
                    }
                    else -> null
                }
                val currentPos = playerPosMs ?: (localCursorMs + 33L)
                localCursorMs = currentPos.coerceIn(0L, totalTimelineMs)
                onPlayheadChange(localCursorMs)
                onTickCueCheck(localCursorMs)

                // Live smooth cosine audio envelope on video MediaPlayer + BGM MediaPlayer
                val cfg = latestSyncConfig
                val origGain = BgmMixerEngine.computeOriginalBackgroundGainAtMs(
                    positionMs = localCursorMs,
                    mergedSpeechWindowsMs = latestMergedWindows,
                    config = cfg.toOriginalAudioEnvelopeConfig(),
                    fallbackUnityGain = cfg.originalAudioGain,
                )
                runCatching {
                    if (isVideoPrepared) {
                        videoPlayer?.let { vp ->
                            vp.setVolume(origGain, origGain)
                            val targetPitch = cfg.originalPitchShift.coerceIn(0.92f, 1.08f)
                            val curPitch = vp.playbackParams.pitch
                            if (kotlin.math.abs(curPitch - targetPitch) > 0.01f) {
                                vp.playbackParams = PlaybackParams().setPitch(targetPitch)
                            }
                        }
                    }
                }
                runCatching {
                    if (isVoicePrepared) {
                        val vg = cfg.voiceOverGain.coerceIn(0f, 1f)
                        voicePlayer?.setVolume(vg, vg)
                    }
                }
                runCatching {
                    if (isBgmPrepared) {
                        val bgmGain = BgmMixerEngine.computeBgmGainAtMs(
                            positionMs = localCursorMs,
                            totalDurationMs = totalTimelineMs,
                            mergedSpeechWindowsMs = latestMergedWindows,
                            config = cfg.bgmConfig,
                        )
                        bgmPlayer?.let { bp ->
                            bp.setVolume(bgmGain, bgmGain)
                            val targetBgmPitch = cfg.bgmConfig.bgmPitchMultiplier.coerceIn(0.92f, 1.08f)
                            val curPitch = bp.playbackParams.pitch
                            if (kotlin.math.abs(curPitch - targetBgmPitch) > 0.01f) {
                                bp.playbackParams = PlaybackParams().setPitch(targetBgmPitch)
                            }
                        }
                    }
                }

                if (localCursorMs >= totalTimelineMs) {
                    onTogglePlay(false)
                    break
                }
                delay(33L)
            }
        } else {
            runCatching { if (isVideoPrepared && videoPlayer?.isPlaying == true) videoPlayer?.pause() }
            runCatching { if (isVoicePrepared && voicePlayer?.isPlaying == true) voicePlayer?.pause() }
            runCatching { if (isBgmPrepared && bgmPlayer?.isPlaying == true) bgmPlayer?.pause() }
        }
    }

    // Apply live envelope volumes while scrubbing or adjusting sliders while paused
    LaunchedEffect(
        playheadMs,
        isTimelinePlaying,
        isVideoPrepared,
        isVoicePrepared,
        isBgmPrepared,
        syncConfig,
        mergedSpeechWindows,
    ) {
        if (!isTimelinePlaying) {
            val origGain = BgmMixerEngine.computeOriginalBackgroundGainAtMs(
                positionMs = playheadMs,
                mergedSpeechWindowsMs = mergedSpeechWindows,
                config = syncConfig.toOriginalAudioEnvelopeConfig(),
                fallbackUnityGain = syncConfig.originalAudioGain,
            )
            runCatching {
                if (isVideoPrepared) {
                    videoPlayer?.setVolume(origGain, origGain)
                }
            }
            runCatching {
                if (isVoicePrepared) {
                    val vg = syncConfig.voiceOverGain.coerceIn(0f, 1f)
                    voicePlayer?.setVolume(vg, vg)
                }
            }
            runCatching {
                if (isBgmPrepared) {
                    val bgmGain = BgmMixerEngine.computeBgmGainAtMs(
                        positionMs = playheadMs,
                        totalDurationMs = totalTimelineMs,
                        mergedSpeechWindowsMs = mergedSpeechWindows,
                        config = syncConfig.bgmConfig,
                    )
                    bgmPlayer?.setVolume(bgmGain, bgmGain)
                }
            }
        }
    }

    Surface(
        color = Obsidian950,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, PurpleBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (selectedVideo != null) {
                val srcW = selectedVideo.width?.takeIf { it > 0 } ?: 16
                val srcH = selectedVideo.height?.takeIf { it > 0 } ?: 9
                val displayRatio = (srcW.toFloat() / srcH.toFloat()).coerceIn(0.45f, 2.2f)
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .background(Color.Black),
                    contentAlignment = Alignment.Center,
                ) {
                    val maxW = maxWidth
                    val maxH = maxHeight
                    val targetW = if (maxW / maxH > displayRatio) maxH * displayRatio else maxW
                    val targetH = targetW / displayRatio
                    Box(
                        modifier = Modifier
                            .size(targetW, targetH)
                            .background(Color.Black),
                    ) {
                        key(selectedVideo.uri) {
                            AndroidView(
                                factory = { ctx ->
                                    TextureView(ctx).apply {
                                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                        override fun onSurfaceTextureAvailable(
                                            surfaceTexture: android.graphics.SurfaceTexture,
                                            width: Int,
                                            height: Int,
                                        ) {
                                            videoDisposed.set(false)
                                            val surface = Surface(surfaceTexture)
                                            videoSurface = surface
                                            isVideoPrepared = false
                                            val mp = MediaPlayer()
                                            videoPlayer = mp
                                            mp.setAudioAttributes(
                                                AudioAttributes.Builder()
                                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                                                    .build()
                                            )
                                            mp.setOnPreparedListener { preparedMp ->
                                                if (videoDisposed.get() || videoPlayer !== preparedMp) {
                                                    runCatching { preparedMp.release() }
                                                    return@setOnPreparedListener
                                                }
                                                isVideoPrepared = true
                                                val cfg = latestSyncConfig
                                                val initGain = BgmMixerEngine.computeOriginalBackgroundGainAtMs(
                                                    positionMs = latestPlayheadMs,
                                                    mergedSpeechWindowsMs = latestMergedWindows,
                                                    config = cfg.toOriginalAudioEnvelopeConfig(),
                                                    fallbackUnityGain = cfg.originalAudioGain,
                                                )
                                                runCatching { preparedMp.setVolume(initGain, initGain) }
                                                val targetMs = latestPlayheadMs.toInt().coerceIn(0, preparedMp.duration.coerceAtLeast(0))
                                                runCatching { preparedMp.seekTo(targetMs) }
                                                if (latestIsPlaying && !preparedMp.isPlaying) {
                                                    runCatching { preparedMp.start() }
                                                }
                                            }
                                            mp.setOnErrorListener { _, _, _ ->
                                                if (!videoDisposed.get()) {
                                                    isVideoPrepared = false
                                                }
                                                true
                                            }
                                            playerScope.launch {
                                                val configured = withContext(Dispatchers.IO) {
                                                    if (videoDisposed.get()) return@withContext false
                                                    val rawUri = selectedVideo.uri
                                                    val isRemote = rawUri.scheme?.startsWith("http", ignoreCase = true) == true
                                                    val cached = if (isRemote) {
                                                        UrlVideoDownloader.cacheFileForUrl(ctx, rawUri.toString())
                                                            .takeIf { UrlVideoDownloader.isLikelyValidCachedVideoFile(it) }
                                                    } else {
                                                        null
                                                    }
                                                    val effectiveUri = cached?.let { Uri.fromFile(it) } ?: rawUri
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
                                                    if (videoPlayer === mp) videoPlayer = null
                                                    if (!videoDisposed.get() && !configured) {
                                                        runCatching { surface.release() }
                                                        if (videoSurface === surface) videoSurface = null
                                                    }
                                                }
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
                                            releaseVideoPreviewPlayer()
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
                    }

                    // Live Ducking / Background Boost envelope HUD badge
                    val liveOrigGain = BgmMixerEngine.computeOriginalBackgroundGainAtMs(
                        positionMs = playheadMs,
                        mergedSpeechWindowsMs = mergedSpeechWindows,
                        config = syncConfig.toOriginalAudioEnvelopeConfig(),
                        fallbackUnityGain = syncConfig.originalAudioGain,
                    )
                    val isDucked = syncConfig.duckOriginalAudio && activeCue != null
                    val isBoosted = !isDucked && syncConfig.backgroundBoostEnabled &&
                        (syncConfig.duckOriginalAudio || kotlin.math.abs(syncConfig.backgroundBoostGain - 1f) > 0.01f)
                    if (isDucked || isBoosted) {
                        val badgeColor = if (isDucked) Gold400 else EmeraldSuccessDark
                        val badgeTextColor = if (isDucked) Gold300 else EmeraldSuccessDark
                        val gainPct = (liveOrigGain.coerceIn(0f, 1f) * 100f).roundToInt()
                        Surface(
                            color = Obsidian950.copy(alpha = 0.82f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.72f)),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .testTag("sync_live_envelope_badge"),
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

                    // Live .srt Burmese Subtitle Overlay
                    if (activeCue != null) {
                        Surface(
                            color = Obsidian950.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Gold400.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = activeCue.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            } else {
                // Audio + Subtitle live timeline monitor when URL/Text mode is active
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Surface(
                        color = PurpleCardSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, PurpleBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = activeCue?.text
                                ?: "Press Play to monitor synced ${syncConfig.voiceProfile.shortBurmeseName} cues & .srt timeline",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (activeCue != null) Gold300 else Slate400,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                        )
                    }
                }
            }

            // Timeline Playhead & Scrubber Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = { onTogglePlay(!isTimelinePlaying) },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Gold400)
                        .testTag("sync_play_pause_button"),
                ) {
                    Icon(
                        imageVector = if (isTimelinePlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isTimelinePlaying) "Pause Sync Preview" else "Play Sync Preview",
                        tint = Obsidian950,
                    )
                }

                Slider(
                    value = playheadMs.toFloat().coerceIn(0f, totalTimelineMs.toFloat()),
                    onValueChange = { newPos ->
                        val target = newPos.toLong()
                        onPlayheadChange(target)
                        if (isVideoPrepared) {
                            runCatching { videoPlayer?.seekTo(target.toInt()) }
                        }
                        runCatching { voicePlayer?.seekTo(target.toInt()) }
                    },
                    valueRange = 0f..totalTimelineMs.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = Gold400,
                        activeTrackColor = Gold400,
                        inactiveTrackColor = PurpleBorder,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sync_timeline_slider"),
                )

                Text(
                    text = "${SrtFormatter.formatDurationMmSs(playheadMs)} / ${SrtFormatter.formatDurationMmSs(totalTimelineMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate200,
                )
            }
        }
    }
}

@Composable
private fun PacingChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = if (selected) GoldTintDark else PurpleCardSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) Gold400 else PurpleBorder),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Gold300 else Slate400,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val Obsidian700Compat = Color(0xFF2D214A)

private fun formatOffsetMs(ms: Long): String {
    val prefix = if (ms > 0) "+" else ""
    return "$prefix${ms}ms"
}

private fun formatSec(ms: Long): String {
    return String.format(Locale.US, "%.1fs", ms / 1000.0)
}

private fun statusLabel(status: SegmentSyncStatus): String = when (status) {
    SegmentSyncStatus.ALIGNED -> "Aligned"
    SegmentSyncStatus.PADDED -> "Padded"
    SegmentSyncStatus.SPEED_SCALED -> "Speed Sync"
    SegmentSyncStatus.CUE_RETIMED -> "Retimed"
    SegmentSyncStatus.FADE_CAPPED -> "Capped"
}

private fun statusBadgeBg(status: SegmentSyncStatus): Color = when (status) {
    SegmentSyncStatus.ALIGNED,
    SegmentSyncStatus.PADDED -> EmeraldTintDark
    SegmentSyncStatus.SPEED_SCALED,
    SegmentSyncStatus.CUE_RETIMED -> GoldTintDark
    SegmentSyncStatus.FADE_CAPPED -> PurpleTintDark
}

private fun statusBadgeFg(status: SegmentSyncStatus): Color = when (status) {
    SegmentSyncStatus.ALIGNED,
    SegmentSyncStatus.PADDED -> EmeraldSuccessDark
    SegmentSyncStatus.SPEED_SCALED,
    SegmentSyncStatus.CUE_RETIMED -> Gold300
    SegmentSyncStatus.FADE_CAPPED -> PurpleAccent300
}
