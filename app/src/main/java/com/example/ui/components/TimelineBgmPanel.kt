package com.example.ui.components

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AndroidAudioCodecHelper
import com.example.model.BgmMixerConfig
import com.example.model.BgmMoodPreset
import com.example.model.OriginalAudioEnvelopeConfig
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
import com.example.ui.theme.PurpleTintDark
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate400
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.roundToInt

@Composable
fun BgmMixerControlPanel(
    config: BgmMixerConfig,
    onUpdateBgm: ((BgmMixerConfig) -> BgmMixerConfig) -> Unit,
    onPickCustomBgmFile: () -> Unit,
    onClearCustomBgmFile: () -> Unit,
    onResetBgm: () -> Unit,
    onUseCreatorSampleBgm: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isAuditionPlaying by remember { mutableStateOf(false) }
    var auditionPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    val auditionGen = remember { AtomicInteger(0) }

    fun stopAudition() {
        auditionGen.incrementAndGet()
        val old = auditionPlayer
        auditionPlayer = null
        isAuditionPlaying = false
        runCatching {
            if (old?.isPlaying == true) old.stop()
        }
        runCatching { old?.release() }
    }

    DisposableEffect(Unit) {
        onDispose { stopAudition() }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Header + Master Enable Switch
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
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
                        imageVector = Icons.Rounded.LibraryMusic,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.bgm_section_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    Text(
                        text = stringResource(R.string.bgm_section_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                    )
                }
            }
            Switch(
                checked = config.enabled,
                onCheckedChange = { checked ->
                    if (!checked) stopAudition()
                    onUpdateBgm { it.copy(enabled = checked) }
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Obsidian950,
                    checkedTrackColor = Gold400,
                    uncheckedTrackColor = Obsidian800,
                ),
                modifier = Modifier.testTag("bgm_enable_switch"),
            )
        }

        // Studio Mood Presets & Custom Audio Picker
        Text(
            text = stringResource(R.string.bgm_mood_label),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Slate200,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BgmMoodPreset.entries.forEach { preset ->
                val selected = config.moodPreset == preset
                val isClickable = preset != BgmMoodPreset.CUSTOM_FILE || !config.customAudioPath.isNullOrBlank()
                Surface(
                    color = if (selected) GoldTintDark else Obsidian900,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) Gold400 else PurpleBorder,
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .minimumInteractiveComponentSize()
                        .clickable {
                            stopAudition()
                            if (preset == BgmMoodPreset.CUSTOM_FILE && config.customAudioPath.isNullOrBlank()) {
                                onPickCustomBgmFile()
                            } else {
                                onUpdateBgm { it.copy(enabled = true, moodPreset = preset) }
                            }
                        }
                        .testTag("bgm_preset_${preset.name}"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = preset.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Gold300 else PureWhite,
                        )
                        Text(
                            text = if (preset.bpm > 0) "${preset.badge} • ${preset.bpm} BPM" else preset.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) Gold400 else if (isClickable) Slate400 else PurpleAccent300,
                        )
                    }
                }
            }
        }

        // Custom Audio Picker + Preview Audition Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = {
                    stopAudition()
                    onPickCustomBgmFile()
                },
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, PurpleAccent400.copy(alpha = 0.75f)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1.2f)
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("bgm_pick_file_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AudioFile,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.bgm_pick_file_btn),
                    style = MaterialTheme.typography.labelMedium,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            OutlinedButton(
                onClick = {
                    if (isAuditionPlaying) {
                        stopAudition()
                    } else {
                        scope.launch {
                            val file = AndroidAudioCodecHelper.resolvePlayableBgmFile(context, config)
                            if (file == null) {
                                onPickCustomBgmFile()
                                return@launch
                            }
                            stopAudition()
                            val myGen = auditionGen.incrementAndGet()
                            val mp = MediaPlayer()
                            auditionPlayer = mp
                            runCatching {
                                mp.setAudioAttributes(
                                    AudioAttributes.Builder()
                                        .setUsage(AudioAttributes.USAGE_MEDIA)
                                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                        .build()
                                )
                                mp.setDataSource(context, Uri.fromFile(file))
                                mp.isLooping = true
                                val vol = config.bgmVolume.coerceIn(0.05f, 1.0f)
                                mp.setVolume(vol, vol)
                                mp.setOnPreparedListener { preparedMp ->
                                    if (auditionGen.get() != myGen || auditionPlayer !== preparedMp) {
                                        runCatching { preparedMp.release() }
                                        return@setOnPreparedListener
                                    }
                                    val targetPitch = config.bgmPitchMultiplier.coerceIn(0.92f, 1.08f)
                                    if (kotlin.math.abs(targetPitch - 1.0f) >= 0.015f) {
                                        runCatching {
                                            preparedMp.playbackParams = PlaybackParams().setPitch(targetPitch)
                                        }
                                    }
                                    runCatching {
                                        preparedMp.start()
                                        isAuditionPlaying = true
                                    }.onFailure {
                                        stopAudition()
                                    }
                                }
                                mp.setOnErrorListener { _, _, _ ->
                                    if (auditionGen.get() == myGen) {
                                        stopAudition()
                                    }
                                    true
                                }
                                mp.prepareAsync()
                            }.onFailure {
                                if (auditionGen.get() == myGen) {
                                    stopAudition()
                                } else {
                                    runCatching { mp.release() }
                                }
                            }
                        }
                    }
                },
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(
                    1.dp,
                    if (isAuditionPlaying) EmeraldSuccessDark else Gold400.copy(alpha = 0.75f),
                ),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (isAuditionPlaying) EmeraldTintDark else PurpleCardElevated,
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("bgm_preview_audition_button"),
            ) {
                Icon(
                    imageVector = if (isAuditionPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = if (isAuditionPlaying) EmeraldSuccessDark else Gold400,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (isAuditionPlaying) {
                        stringResource(R.string.bgm_preview_stop_btn)
                    } else {
                        stringResource(R.string.bgm_preview_play_btn)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isAuditionPlaying) EmeraldSuccessDark else Gold300,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }

        if (onUseCreatorSampleBgm != null) {
            OutlinedButton(
                onClick = {
                    stopAudition()
                    onUseCreatorSampleBgm()
                },
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, Gold400.copy(alpha = 0.65f)),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = GoldTintDark.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("bgm_creator_sample_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = Gold400,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.nv_creator_sample_bgm_btn),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Gold300,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (!config.customAudioDisplayName.isNullOrBlank()) {
            Surface(
                color = PurpleTintDark.copy(alpha = 0.65f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, PurpleAccent400.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = Gold400,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.bgm_picked_file_label, config.customAudioDisplayName),
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = {
                            stopAudition()
                            onClearCustomBgmFile()
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear custom audio",
                            tint = Slate400,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        // BGM Normal Loudness Slider
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.bgm_volume_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = Slate200,
                )
                Text(
                    text = "${(config.bgmVolume * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Gold300,
                )
            }
            Slider(
                value = config.bgmVolume,
                onValueChange = { vol ->
                    val clamped = vol.coerceIn(0f, 1.0f)
                    auditionPlayer?.let { mp ->
                        runCatching { mp.setVolume(clamped, clamped) }
                    }
                    onUpdateBgm { it.copy(bgmVolume = clamped) }
                },
                valueRange = 0.05f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = Gold400,
                    activeTrackColor = Gold400,
                    inactiveTrackColor = Obsidian950,
                ),
                modifier = Modifier.testTag("bgm_volume_slider"),
            )
        }

        // Auto-Ducking Control Card
        Surface(
            color = Obsidian900,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(
                width = 1.dp,
                color = if (config.autoDuckEnabled) Gold400.copy(alpha = 0.5f) else PurpleBorder,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = if (config.autoDuckEnabled) Gold400 else Slate400,
                            modifier = Modifier.size(18.dp),
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.bgm_auto_duck_title),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                            )
                            Text(
                                text = stringResource(R.string.bgm_auto_duck_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate400,
                            )
                        }
                    }
                    Switch(
                        checked = config.autoDuckEnabled,
                        onCheckedChange = { duck -> onUpdateBgm { it.copy(autoDuckEnabled = duck) } },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Obsidian950,
                            checkedTrackColor = Gold400,
                            uncheckedTrackColor = Obsidian800,
                        ),
                        modifier = Modifier.testTag("bgm_auto_duck_switch"),
                    )
                }

                if (config.autoDuckEnabled) {
                    val effectiveDuckPct = (config.bgmVolume * config.duckedBgmScale * 100f).roundToInt()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.bgm_duck_scale_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate400,
                        )
                        Text(
                            text = "${(config.duckedBgmScale * 100).roundToInt()}% of BGM (Effective $effectiveDuckPct%)",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = PurpleAccent300,
                        )
                    }
                    Slider(
                        value = config.duckedBgmScale,
                        onValueChange = { scale ->
                            onUpdateBgm { it.copy(duckedBgmScale = scale.coerceIn(0.05f, 0.85f)) }
                        },
                        valueRange = 0.05f..0.85f,
                        colors = SliderDefaults.colors(
                            thumbColor = PurpleAccent300,
                            activeTrackColor = PurpleAccent400,
                            inactiveTrackColor = Obsidian950,
                        ),
                        modifier = Modifier.testTag("bgm_duck_scale_slider"),
                    )
                }
            }
        }

        // Fade-In & Fade-Out + Loop Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${stringResource(R.string.bgm_fade_in_label)} (${String.format(Locale.US, "%.1fs", config.fadeInMs / 1000f)})",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                )
                Slider(
                    value = config.fadeInMs.toFloat(),
                    onValueChange = { ms -> onUpdateBgm { it.copy(fadeInMs = ms.roundToInt().toLong()) } },
                    valueRange = 0f..3_000f,
                    colors = SliderDefaults.colors(
                        thumbColor = Gold400,
                        activeTrackColor = Gold400,
                        inactiveTrackColor = Obsidian950,
                    ),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${stringResource(R.string.bgm_fade_out_label)} (${String.format(Locale.US, "%.1fs", config.fadeOutMs / 1000f)})",
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                )
                Slider(
                    value = config.fadeOutMs.toFloat(),
                    onValueChange = { ms -> onUpdateBgm { it.copy(fadeOutMs = ms.roundToInt().toLong()) } },
                    valueRange = 0f..4_000f,
                    colors = SliderDefaults.colors(
                        thumbColor = Gold400,
                        activeTrackColor = Gold400,
                        inactiveTrackColor = Obsidian950,
                    ),
                )
            }
        }

        // Copyright-Safe BGM Pitch & Spectral Shield
        CopyrightSafeAudioPitchSection(
            pitchShift = config.bgmPitchMultiplier,
            antiFingerprintEq = config.bgmAntiFingerprintEq,
            onPitchChange = { nextPitch ->
                auditionPlayer?.let { mp ->
                    runCatching {
                        if (isAuditionPlaying) {
                            mp.playbackParams = PlaybackParams().setPitch(nextPitch.coerceIn(0.92f, 1.08f))
                        }
                    }
                }
                onUpdateBgm { it.copy(bgmPitchMultiplier = nextPitch) }
            },
            onToggleAntiEq = { enabled ->
                onUpdateBgm { it.copy(bgmAntiFingerprintEq = enabled) }
            },
            titleText = stringResource(R.string.bgm_pitch_shield_title),
            subtitleText = stringResource(R.string.bgm_pitch_shield_subtitle),
            testTagPrefix = "bgm_shield",
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Switch(
                    checked = config.loopToFitVideo,
                    onCheckedChange = { loop -> onUpdateBgm { it.copy(loopToFitVideo = loop) } },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Obsidian950,
                        checkedTrackColor = Gold400,
                        uncheckedTrackColor = Obsidian800,
                    ),
                )
                Text(
                    text = stringResource(R.string.bgm_loop_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = Slate200,
                )
            }

            TextButton(
                onClick = {
                    stopAudition()
                    onResetBgm()
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("bgm_reset_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    tint = Slate400,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.bgm_reset_btn),
                    style = MaterialTheme.typography.labelMedium,
                    color = Slate400,
                )
            }
        }
    }
}

@Composable
fun OriginalAudioEnvelopeCard(
    envelope: OriginalAudioEnvelopeConfig,
    onUpdateEnvelope: ((OriginalAudioEnvelopeConfig) -> OriginalAudioEnvelopeConfig) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "timeline",
) {
    Surface(
        color = Obsidian900,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (envelope.duckOriginalAudio || envelope.backgroundBoostEnabled || envelope.hasAudioFingerprintShield()) {
                Gold400.copy(alpha = 0.55f)
            } else {
                PurpleBorder
            },
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_orig_envelope_card"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = Gold400,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.orig_env_section_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    Text(
                        text = stringResource(R.string.orig_env_section_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                    )
                }
            }

            // Original Audio Ducking toggle + level
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.sync_ducking_title),
                        style = MaterialTheme.typography.labelLarge,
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
                    checked = envelope.duckOriginalAudio,
                    onCheckedChange = { duck ->
                        onUpdateEnvelope { it.copy(duckOriginalAudio = duck) }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Obsidian950,
                        checkedTrackColor = Gold400,
                        uncheckedTrackColor = Obsidian800,
                    ),
                    modifier = Modifier.testTag("${testTagPrefix}_orig_duck_switch"),
                )
            }

            if (envelope.duckOriginalAudio) {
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
                            text = "${(envelope.duckedOriginalGain * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Gold300,
                        )
                    }
                    Slider(
                        value = envelope.duckedOriginalGain.coerceIn(0f, 0.60f),
                        onValueChange = { gain ->
                            onUpdateEnvelope { it.copy(duckedOriginalGain = gain.coerceIn(0f, 0.60f)) }
                        },
                        valueRange = 0f..0.60f,
                        colors = SliderDefaults.colors(
                            thumbColor = Gold400,
                            activeTrackColor = Gold400,
                            inactiveTrackColor = Obsidian950,
                        ),
                        modifier = Modifier.testTag("${testTagPrefix}_orig_duck_slider"),
                    )
                }
            }

            HorizontalDivider(color = PurpleBorder.copy(alpha = 0.65f))

            OriginalBackgroundBoostSection(
                duckOriginalAudio = envelope.duckOriginalAudio,
                duckedOriginalGain = envelope.duckedOriginalGain,
                backgroundBoostEnabled = envelope.backgroundBoostEnabled,
                backgroundBoostGain = envelope.backgroundBoostGain,
                fadeTransitionMs = envelope.fadeTransitionMs,
                onToggleBackgroundBoost = { enabled ->
                    onUpdateEnvelope { it.copy(backgroundBoostEnabled = enabled) }
                },
                onBackgroundBoostGainChange = { gain ->
                    onUpdateEnvelope { it.copy(backgroundBoostGain = gain.coerceIn(0f, 1.0f)) }
                },
                onFadeTransitionMsChange = { ms ->
                    onUpdateEnvelope { it.copy(fadeTransitionMs = ms.coerceIn(100L, 1_000L)) }
                },
                testTagPrefix = testTagPrefix,
            )

            CopyrightSafeAudioPitchSection(
                pitchShift = envelope.originalPitchShift,
                antiFingerprintEq = envelope.antiFingerprintEqEnabled,
                onPitchChange = { nextPitch ->
                    onUpdateEnvelope { it.copy(originalPitchShift = nextPitch) }
                },
                onToggleAntiEq = { enabled ->
                    onUpdateEnvelope { it.copy(antiFingerprintEqEnabled = enabled) }
                },
                titleText = stringResource(R.string.audio_pitch_shield_title),
                subtitleText = stringResource(R.string.audio_pitch_shield_subtitle),
                testTagPrefix = "${testTagPrefix}_orig_shield",
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OriginalBackgroundBoostSection(
    duckOriginalAudio: Boolean,
    duckedOriginalGain: Float,
    backgroundBoostEnabled: Boolean,
    backgroundBoostGain: Float,
    fadeTransitionMs: Long,
    onToggleBackgroundBoost: (Boolean) -> Unit,
    onBackgroundBoostGainChange: (Float) -> Unit,
    onFadeTransitionMsChange: (Long) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "sync",
) {
    val speechPct = if (duckOriginalAudio) {
        (duckedOriginalGain.coerceIn(0f, 1f) * 100f).roundToInt()
    } else if (backgroundBoostEnabled) {
        (backgroundBoostGain.coerceIn(0f, 1f) * 100f).roundToInt()
    } else {
        100
    }
    val boostPct = if (backgroundBoostEnabled) {
        (backgroundBoostGain.coerceIn(0f, 1f) * 100f).roundToInt()
    } else {
        speechPct
    }
    val isEnvelopeActive = duckOriginalAudio && backgroundBoostEnabled && boostPct > speechPct

    Surface(
        color = Obsidian900.copy(alpha = 0.85f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (backgroundBoostEnabled) EmeraldSuccessDark.copy(alpha = 0.55f) else PurpleBorder,
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_bg_boost_container"),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.bg_boost_title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (backgroundBoostEnabled) EmeraldSuccessDark else PureWhite,
                    )
                    Text(
                        text = stringResource(R.string.bg_boost_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                    )
                }
                Switch(
                    checked = backgroundBoostEnabled,
                    onCheckedChange = onToggleBackgroundBoost,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Obsidian950,
                        checkedTrackColor = EmeraldSuccessDark,
                        uncheckedTrackColor = Obsidian800,
                    ),
                    modifier = Modifier.testTag("${testTagPrefix}_bg_boost_switch"),
                )
            }

            if (backgroundBoostEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.bg_boost_volume_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = Slate200,
                        )
                        Text(
                            text = "${(backgroundBoostGain.coerceIn(0f, 1f) * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldSuccessDark,
                        )
                    }
                    Slider(
                        value = backgroundBoostGain.coerceIn(0f, 1.0f),
                        onValueChange = { value ->
                            onBackgroundBoostGainChange(value.coerceIn(0f, 1.0f))
                        },
                        valueRange = 0f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = EmeraldSuccessDark,
                            activeTrackColor = EmeraldSuccessDark,
                            inactiveTrackColor = Obsidian950,
                        ),
                        modifier = Modifier.testTag("${testTagPrefix}_bg_boost_slider"),
                    )

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(0f, 0.50f, 0.80f, 0.90f, 1.0f).forEach { presetGain ->
                            val presetPct = (presetGain * 100f).roundToInt()
                            val selected = kotlin.math.abs(backgroundBoostGain - presetGain) < 0.03f
                            Surface(
                                color = if (selected) EmeraldTintDark else PurpleCardElevated,
                                shape = CircleShape,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) EmeraldSuccessDark else PurpleBorder,
                                ),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .minimumInteractiveComponentSize()
                                    .clickable { onBackgroundBoostGainChange(presetGain) }
                                    .testTag("${testTagPrefix}_bg_boost_preset_$presetPct"),
                            ) {
                                Text(
                                    text = "$presetPct%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) EmeraldSuccessDark else Slate200,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }

                if (duckOriginalAudio) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.bg_boost_fade_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate400,
                            )
                            Text(
                                text = "${fadeTransitionMs.coerceIn(100L, 1_000L)} ms (${String.format(Locale.US, "%.2fs", fadeTransitionMs / 1000f)})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PurpleAccent300,
                            )
                        }
                        Slider(
                            value = fadeTransitionMs.coerceIn(100L, 1_000L).toFloat(),
                            onValueChange = { ms ->
                                onFadeTransitionMsChange(ms.roundToInt().toLong().coerceIn(100L, 1_000L))
                            },
                            valueRange = 100f..1_000f,
                            colors = SliderDefaults.colors(
                                thumbColor = PurpleAccent300,
                                activeTrackColor = PurpleAccent400,
                                inactiveTrackColor = Obsidian950,
                            ),
                            modifier = Modifier.testTag("${testTagPrefix}_bg_fade_slider"),
                        )
                    }
                }
            }

            // Live Envelope Status Pill
            Surface(
                color = if (isEnvelopeActive) EmeraldTintDark.copy(alpha = 0.7f) else PurpleTintDark.copy(alpha = 0.65f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (isEnvelopeActive) {
                        val fadeStr = String.format(Locale.US, "%.2fs", fadeTransitionMs / 1000f)
                        stringResource(R.string.bg_boost_summary_active, speechPct, fadeStr, boostPct)
                    } else {
                        stringResource(R.string.bg_boost_summary_flat, boostPct)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isEnvelopeActive) EmeraldSuccessDark else Gold300,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CopyrightSafeAudioPitchSection(
    pitchShift: Float,
    antiFingerprintEq: Boolean,
    onPitchChange: (Float) -> Unit,
    onToggleAntiEq: (Boolean) -> Unit,
    titleText: String,
    subtitleText: String,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "audio_shield",
) {
    val safePitch = pitchShift.coerceIn(0.92f, 1.08f)
    val isPitchActive = kotlin.math.abs(safePitch - 1.0f) >= 0.015f
    val isShieldActive = isPitchActive || antiFingerprintEq
    val pctDelta = ((safePitch - 1.0f) * 100f).roundToInt()
    val pitchBadgeText = when {
        !isPitchActive && !antiFingerprintEq -> "OFF"
        !isPitchActive && antiFingerprintEq -> "EQ Shield ✓"
        pctDelta > 0 -> "+${pctDelta}% Key ✓"
        else -> "${pctDelta}% Key ✓"
    }

    val presets = listOf(
        0.96f to "-4%",
        0.97f to "-3%",
        1.00f to stringResource(R.string.audio_pitch_off),
        1.03f to "+3%",
        1.04f to "+4%",
    )

    Surface(
        color = Obsidian900.copy(alpha = 0.90f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isShieldActive) Gold400.copy(alpha = 0.60f) else PurpleBorder,
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card"),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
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
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = if (isShieldActive) Gold400 else Slate400,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isShieldActive) Gold300 else PureWhite,
                        )
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodySmall,
                            color = Slate400,
                        )
                    }
                }
                Surface(
                    color = if (isShieldActive) EmeraldTintDark else Obsidian950,
                    shape = CircleShape,
                    border = BorderStroke(
                        1.dp,
                        if (isShieldActive) EmeraldSuccessDark.copy(alpha = 0.65f) else PurpleBorder,
                    ),
                ) {
                    Text(
                        text = pitchBadgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isShieldActive) EmeraldSuccessDark else Slate400,
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("${testTagPrefix}_status_badge"),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.audio_pitch_shift_label),
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate200,
                )
                Text(
                    text = if (isPitchActive) {
                        val sign = if (pctDelta > 0) "+" else ""
                        "$sign$pctDelta% (${String.format(Locale.US, "%.2fx", safePitch)})"
                    } else {
                        "0% (1.00x)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isPitchActive) Gold300 else Slate400,
                )
            }

            Slider(
                value = safePitch,
                onValueChange = { raw ->
                    val normalized = if (kotlin.math.abs(raw - 1.0f) < 0.015f) 1.0f else raw.coerceIn(0.92f, 1.08f)
                    onPitchChange(normalized)
                },
                valueRange = 0.92f..1.08f,
                colors = SliderDefaults.colors(
                    thumbColor = Gold400,
                    activeTrackColor = Gold400,
                    inactiveTrackColor = Obsidian950,
                ),
                modifier = Modifier.testTag("${testTagPrefix}_pitch_slider"),
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                presets.forEach { (factor, label) ->
                    val selected = if (factor == 1.0f) {
                        !isPitchActive
                    } else {
                        kotlin.math.abs(safePitch - factor) < 0.008f
                    }
                    Surface(
                        color = if (selected) GoldTintDark else PurpleCardElevated,
                        shape = CircleShape,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (selected) Gold400 else PurpleBorder,
                        ),
                        modifier = Modifier
                            .clip(CircleShape)
                            .minimumInteractiveComponentSize()
                            .clickable { onPitchChange(factor) }
                            .testTag("${testTagPrefix}_preset_${(factor * 100).roundToInt()}"),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Gold300 else Slate200,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.audio_anti_eq_title),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    Text(
                        text = stringResource(R.string.audio_anti_eq_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate400,
                    )
                }
                Switch(
                    checked = antiFingerprintEq,
                    onCheckedChange = onToggleAntiEq,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Obsidian950,
                        checkedTrackColor = Gold400,
                        uncheckedTrackColor = Obsidian800,
                    ),
                    modifier = Modifier.testTag("${testTagPrefix}_anti_eq_switch"),
                )
            }
        }
    }
}
